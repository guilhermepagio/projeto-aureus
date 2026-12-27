# Dimensionamento Numérico, Containerização e Operação na Hostinger KVM1

Companion normativo de [SPEC.md](SPEC.md) (`CAP-1`, `CAP-5`). Fecha os itens `Deferred` de `ARCHITECTURE-SPINE.md` (`C-2`, `C-3`, `AD-4`, `AD-16`, `AD-28`) para a Story `13.1`: orçamento numérico exato de memória/JVM/PostgreSQL/logs na KVM1 (`1 vCPU`, `4 GB RAM`, `50 GB NVMe`, Ubuntu `24.04` LTS), contrato de `docker-compose.prod.yml`, coordenação de `<finalName>app</finalName>` com `aureus-backend-api/Dockerfile`, template `aureus-deploy/kvm1/.env.example`, backups `pg_dump`, disciplina Flyway expand-contract e observabilidade V1.

---

## 1. Orçamento de Memória, CPU, Swap e Logs na Hostinger KVM1 (`AD-28`)

Hardware-alvo: **`1 vCPU` · `4 GB RAM` (`4096 MB`) · `50 GB NVMe` · Ubuntu `24.04` LTS**.

### 1.1 Alocação de `deploy.resources.limits.memory` (Compose Spec v2)

Regra inegociável (`AD-28`): usar exclusivamente `deploy.resources.limits.memory` (proibido misturar com `mem_limit` legado) e manter a soma estritamente **abaixo de `3 GB` (`3072 MB`)**.

| Camada / Serviço | Imagem / Componente | Limite de Memória | Parcela da RAM (`4096 MB`) | Justificativa Técnica |
| :--- | :--- | :-: | :-: | :--- |
| **`caddy`** | `caddy:2.11-alpine` | **`256M`** | `6.25%` | Proxy TLS em Go usa ~25–50 MB RSS em regime normal; `256M` garante >5× de folga para handshakes TLS e renovação ACME. |
| **`backend`** | `ghcr.io/guilhermepagio/projeto-aureus-backend:${BACKEND_IMAGE_TAG:?}` | **`1536M`** | `37.50%` | JVM Java 21 + Spring Boot 4.1.1 + Tomcat 11 + Hibernate + Flyway com `-Xmx896m` (`58.3% <= 65%`) e `640 MB` de margem off-heap (Metaspace, CodeCache, threads, buffers nativos). |
| **`postgres`** | `postgres:16-alpine` | **`1024M`** | `25.00%` | Comporta `shared_buffers=256MB`, `shm_size=256m` (contabilizado dentro do cgroup), `maintenance_work_mem=64MB` e backends ativos sem risco de OOM-kill. |
| **Soma dos 3 containers** | — | **`2816 MB` (`2.75 GB`)** | **`68.75%`** | **Estritamente `< 3 GB` (`2816 < 3072 MB`)** — margem de segurança de `256 MB` abaixo do teto arquitetural. |
| **SO + Docker + Page Cache** | Ubuntu `24.04` + `dockerd` + `containerd` | **`1280 MB` (`1.25 GB`)** | `31.25%` | Reserva `>= 1 GB` para kernel, daemon Docker, SSH, cron `pg_dump` e cache de disco do PostgreSQL. |
| **Swap em disco (NVMe)** | `/swapfile` (`chmod 600`) | **`2 GB`** (`vm.swappiness=10`) | — | Amortecedor contra picos curtos (ex.: `docker pull` + `pg_dump` simultâneos), preferindo RAM em operação normal. |

### 1.2 Parâmetros JVM (`backend`) e Pool HikariCP

- **Injeção obrigatória via `JAVA_TOOL_OPTIONS` (`C-3`, proibido `JAVA_OPTS`):**
  ```text
  JAVA_TOOL_OPTIONS=-Xms512m -Xmx896m -XX:+UseG1GC -XX:+ExitOnOutOfMemoryError
  ```
  - Proporção do heap: `896 MB / 1536 MB = 58.3%` (atende estritamente `-Xmx <= 65%` de `AD-28`).
  - `-XX:+ExitOnOutOfMemoryError` força encerramento limpo em caso extremo de exaustão de heap para reinício imediato via `restart: unless-stopped`, evitando JVM zumbi respondendo lentamente.
  - Reforço `C-3`: o `HEALTHCHECK` de `aureus-backend-api/Dockerfile` usa exclusivamente utilitário nativo não-JVM (`wget`) em `http://127.0.0.1:8080/actuator/health` para nunca disparar uma segunda JVM sujeita a `JAVA_TOOL_OPTIONS`.
- **Pool de conexões HikariCP (via env vars do Spring Boot sem editar `application.yaml`):**
  - `SPRING_DATASOURCE_HIKARI_MAXIMUM_POOL_SIZE=8` (`<= 10` per `AD-28`; adequado a `1 vCPU` evitando contenção de CPU por excesso de threads/conexões).
  - `SPRING_DATASOURCE_HIKARI_MINIMUM_IDLE=2` (mantém baixo consumo ocioso sem penalidade de cold-start).
- **Cookies de handshake OAuth2 (`JSESSIONID`) e Proxy Headers (via env vars, preservando `C-2`/`ApplicationYamlContractTest`):**
  - `FORWARD_HEADERS_STRATEGY=native`
  - `SERVER_SERVLET_SESSION_COOKIE_SECURE=true`
  - `SERVER_SERVLET_SESSION_COOKIE_HTTP_ONLY=true`
  - `SERVER_SERVLET_SESSION_COOKIE_SAME_SITE=lax`

### 1.3 Parâmetros PostgreSQL `16-alpine` e Relação com HikariCP

Aplicados via diretiva `command:` em `docker-compose.prod.yml` (dispensando bind-mount extra de `postgresql.conf`) e `shm_size` explícito:

| Parâmetro | Valor Exato | Racional e Validação contra `AD-28` |
| :--- | :-: | :--- |
| `shm_size` *(Compose)* | **`256m`** | Acima do default `64 MB` do Docker; cobre segmentos POSIX DSM e consultas paralelas sem `ENOSPC`, contabilizado dentro dos `1024M` do container. |
| `shared_buffers` | **`256MB`** | `25%` dos `1024M` do container PostgreSQL. |
| `effective_cache_size` | **`768MB`** | `75%` dos `1024M` (dica ao planejador; não aloca RAM). |
| `work_mem` | **`4MB`** | Seguro por operação de ordenação/hash mesmo sob múltiplas queries paralelas (`8` conexões HikariCP × `2` ops = `64 MB` pico realista). |
| `maintenance_work_mem` | **`64MB`** | Comporta `VACUUM`, `CREATE INDEX` e migrações Flyway com folga dentro de `1024M`. |
| `max_connections` | **`40`** | Atende **`>= 30`** (`AD-28`): cobre `8` (HikariCP) + `3` (`superuser_reserved_connections` default) + `29` de folga para `pg_isready`, `pg_dump`, Flyway e inspeção manual. |

Comando canônico do serviço `postgres`:
```yaml
command:
  - postgres
  - -c
  - shared_buffers=256MB
  - -c
  - effective_cache_size=768MB
  - -c
  - work_mem=4MB
  - -c
  - maintenance_work_mem=64MB
  - -c
  - max_connections=40
```

### 1.4 Rotação de Logs JSON (Todos os 3 Serviços)

```yaml
logging:
  driver: json-file
  options:
    max-size: "10m"
    max-file: "5"
```

- Teto máximo combinado de disco em `/var/lib/docker/containers/`: `3 serviços × 10 MB × 5 arquivos = 150 MB` (`0.3%` dos `50 GB NVMe`), prevenindo exaustão de disco por logs em produção.

---

## 2. Contrato Estrutural de `docker-compose.prod.yml` (Raiz do Repositório)

Executado na Hostinger KVM1 em `/opt/aureus` sempre com `--env-file .env --env-file .image.env -f docker-compose.prod.yml`:

- **Exatamente 3 serviços:** `caddy`, `backend`, `postgres` — todos com `restart: unless-stopped`, `logging` JSON (`10m`/`5`) e `deploy.resources.limits.memory`.
- **Proibições rígidas:**
  - Proibido `build:` em qualquer serviço (compilação Java/Docker nunca roda na KVM1).
  - Proibido `ports:` em `backend` (`8080`) e `postgres` (`5432`) — portas em `ports:` no Docker criam regras `iptables` que contornam o UFW (`AD-28`).
  - Proibido `env_file: .env` rígido no YAML (as variáveis são injetadas por serviço via `environment:` com `${VAR:?}` a partir de `--env-file .env --env-file .image.env`, assegurando menor privilégio entre containers e permitindo validação offline `docker compose config -q` no GitHub Actions com arquivo dummy).
- **Rede dedicada IPv4 RFC1918:**
  ```yaml
  networks:
    aureus_prod_net:
      driver: bridge
      ipam:
        config:
          - subnet: 172.28.0.0/24
  ```
  - A sub-rede `172.28.0.0/24` pertence nativamente à faixa privada RFC1918 reconhecida pelos `internalProxies` padrão do `RemoteIpValve` do Tomcat 11 (`172.16.0.0/12`), dispensando qualquer abertura de `trustedProxies` (`AD-29`).
- **Volumes nomeados persistentes:** `caddy_data` (`/data`), `caddy_config` (`/config`) e `postgres_data` (`/var/lib/postgresql/data`).
- **Serviço `caddy` (`caddy:2.11-alpine`):**
  - Portas **TCP apenas**: `"80:80/tcp"` e `"443:443/tcp"`.
  - Bind mount do **diretório** `./aureus-deploy/kvm1/caddy:/etc/caddy:ro` (evita desacoplamento de inode quando o `Caddyfile` é atualizado atomicamente via `scp` + `mv` — `AD-28`).
  - `depends_on: backend: condition: service_healthy`.
  - `environment:` restrito a `API_ORIGIN_HOST: ${API_ORIGIN_HOST:?}`, `ACME_EMAIL: ${ACME_EMAIL:?}`, `AUREUS_ORIGIN_SECRET: ${AUREUS_ORIGIN_SECRET:?}` e `AUREUS_ORIGIN_SECRET_PREVIOUS: ${AUREUS_ORIGIN_SECRET_PREVIOUS:-}` (nunca recebe `DB_PASS`, `JWT_SECRET` ou `GOOGLE_CLIENT_SECRET`).
- **Serviço `backend` (`ghcr.io/guilhermepagio/projeto-aureus-backend:${BACKEND_IMAGE_TAG:?}`):**
  - `depends_on: postgres: condition: service_healthy`.
  - `environment:` recebe as 7 variáveis obrigatórias de `C-2` via `:?` (`DB_URL`, `DB_USER`, `DB_PASS`, `GOOGLE_CLIENT_ID`, `GOOGLE_CLIENT_SECRET`, `JWT_SECRET`, `FRONTEND_URL`), `FORWARD_HEADERS_STRATEGY: ${FORWARD_HEADERS_STRATEGY:-native}`, `SERVER_SERVLET_SESSION_COOKIE_SECURE: ${SERVER_SERVLET_SESSION_COOKIE_SECURE:-true}`, `SERVER_SERVLET_SESSION_COOKIE_HTTP_ONLY: ${SERVER_SERVLET_SESSION_COOKIE_HTTP_ONLY:-true}`, `SERVER_SERVLET_SESSION_COOKIE_SAME_SITE: ${SERVER_SERVLET_SESSION_COOKIE_SAME_SITE:-lax}`, `SPRING_DATASOURCE_HIKARI_MAXIMUM_POOL_SIZE: ${SPRING_DATASOURCE_HIKARI_MAXIMUM_POOL_SIZE:-8}`, `SPRING_DATASOURCE_HIKARI_MINIMUM_IDLE: ${SPRING_DATASOURCE_HIKARI_MINIMUM_IDLE:-2}` e `JAVA_TOOL_OPTIONS: "-Xms512m -Xmx896m -XX:+UseG1GC -XX:+ExitOnOutOfMemoryError"`.
  - Herda o `HEALTHCHECK` nativo não-JVM (`wget` em `http://127.0.0.1:8080/actuator/health`) do `Dockerfile` (`C-3`) ou reforça `interval: 15s`, `timeout: 5s`, `retries: 5`, `start_period: 60s`.
- **Serviço `postgres` (`postgres:16-alpine`):**
  - `shm_size: 256m`, `command:` com os 5 parâmetros da Seção 1.3.
  - `environment:` restrito a `POSTGRES_DB: ${POSTGRES_DB:?}`, `POSTGRES_USER: ${POSTGRES_USER:?}` e `POSTGRES_PASSWORD: ${POSTGRES_PASSWORD:?}`.
  - `healthcheck:` `test: ["CMD-SHELL", "pg_isready -U \"$POSTGRES_USER\" -d \"$POSTGRES_DB\""]`, `interval: 10s`, `timeout: 5s`, `retries: 5`, `start_period: 20s`.

---

## 3. Coordenação de `<finalName>app</finalName>` com `aureus-backend-api/Dockerfile` (`C-3`, `AD-16`, `AD-28`)

- **Estado brownfield confirmado:** `aureus-backend-api/pom.xml` declara `<artifactId>backend</artifactId>` e `<version>0.0.1-SNAPSHOT</version>` sem `<finalName>` em `<build>`.
- **Alteração coordenada obrigatória no mesmo PR da Story `13.1`:**
  1. Em `aureus-backend-api/pom.xml`, dentro de `<build>`, adicionar `<finalName>app</finalName>` (o `spring-boot-maven-plugin` passa a produzir sempre o fat JAR executável `target/app.jar`, imune a futuros bumps de `<version>` para `1.0.0`, `1.0.1`, `1.1.0`, etc.).
  2. Em `aureus-backend-api/Dockerfile` (entregue na Story `9.1` sob `C-3`), garantir que o estágio de runtime copie explicitamente `target/app.jar` (ex.: `COPY --from=build /workspace/target/app.jar /app/app.jar` — eliminando qualquer wildcard `*.jar` sensível a versão ou a `.jar.original`), preservando build multi-stage Java 21, usuário não-root, `.dockerignore` (`.env`, `.env.*`, `target/`, `.idea/`, `.vscode/`, `.vercel/`), `JAVA_TOOL_OPTIONS` em `ENTRYPOINT` exec-form (`["java", "-jar", "/app/app.jar"]`) e `HEALTHCHECK` não-JVM (`wget`) em `/actuator/health`.
- **Validação obrigatória na Story `13.1`:**
  - `./aureus-scripts/run-unit-tests.sh --with-integration` verde (incluindo `ApplicationYamlContractTest` provando `application.yaml` intacto);
  - `docker build -f aureus-backend-api/Dockerfile aureus-backend-api` verde com imagem rodando como usuário não-root (`id -u != 0`);
  - `docker compose -f docker-compose.e2e.yml build` (e smoke do harness E2E do Épico 9) verde sem regressão.

---

## 4. Template Declarativo `aureus-deploy/kvm1/.env.example`

Versionado no Git (liberado por `!.env.example` no `.gitignore`), contendo **exclusivamente placeholders fictícios**:

| Variável | Serviço Consumidor | Obrigatória | Exemplo de Placeholder / Regra |
| :--- | :--- | :-: | :--- |
| `POSTGRES_DB` | `postgres` | Sim (`:?`) | `aureus` |
| `POSTGRES_USER` | `postgres` | Sim (`:?`) | `aureus_prod` |
| `POSTGRES_PASSWORD` | `postgres` | Sim (`:?`) | `TROQUE_SENHA_FORTE_POSTGRES` *(idêntica a `DB_PASS`)* |
| `DB_URL` | `backend` | Sim (`:?`) | `jdbc:postgresql://postgres:5432/aureus` *(hostname interno `postgres`)* |
| `DB_USER` | `backend` | Sim (`:?`) | `aureus_prod` |
| `DB_PASS` | `backend` | Sim (`:?`) | `TROQUE_SENHA_FORTE_POSTGRES` |
| `GOOGLE_CLIENT_ID` | `backend` | Sim (`:?`) | `000000000000-troque.apps.googleusercontent.com` |
| `GOOGLE_CLIENT_SECRET` | `backend` | Sim (`:?`) | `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ao` |
| `JWT_SECRET` | `backend` | Sim (`:?`) | `troque-por-segredo-aleatorio-hex-64-chars-minimo-32-bytes` (`openssl rand -hex 32`) |
| `FRONTEND_URL` | `backend` | Sim (`:?`) | `https://aureus.guilhermepagio.dev` *(sem barra final)* |
| `FORWARD_HEADERS_STRATEGY` | `backend` | Padrão `native` | `native` |
| `SERVER_SERVLET_SESSION_COOKIE_SECURE` | `backend` | Padrão `true` | `true` |
| `SERVER_SERVLET_SESSION_COOKIE_HTTP_ONLY` | `backend` | Padrão `true` | `true` |
| `SERVER_SERVLET_SESSION_COOKIE_SAME_SITE` | `backend` | Padrão `lax` | `lax` |
| `SPRING_DATASOURCE_HIKARI_MAXIMUM_POOL_SIZE` | `backend` | Padrão `8` | `8` *(máximo permitido `10`)* |
| `SPRING_DATASOURCE_HIKARI_MINIMUM_IDLE` | `backend` | Padrão `2` | `2` |
| `API_ORIGIN_HOST` | `caddy` | Sim (`:?`) | `api.aureus.guilhermepagio.dev` |
| `ACME_EMAIL` | `caddy` | Sim (`:?`) | `seu-email@exemplo.com` *(avisos de expiração Let's Encrypt)* |
| `AUREUS_ORIGIN_SECRET` | `caddy` | Sim (`:?`) | `0000000000000000000000000000000000000000000000000000000000000000` *(exatamente `[0-9a-f]{64}` via `openssl rand -hex 32`)* |
| `AUREUS_ORIGIN_SECRET_PREVIOUS` | `caddy` | Opcional (`:-`) | *(vazio fora de janela de rotação; `[0-9a-f]{64}` somente durante rotação zero-downtime)* |

- Nota de separação: `BACKEND_IMAGE_TAG` **não** vive em `/opt/aureus/.env`; é gerenciada exclusivamente pelo CD em `/opt/aureus/.image.env` (`chmod 600`), de modo que o CD nunca sobrescreve `/opt/aureus/.env`.

---

## 5. Backups Lógicos PostgreSQL (`pg_dump`), Flyway Expand-Contract e Observabilidade V1

### 5.1 Política de Backup Lógico PostgreSQL (Complementar ao Snapshot Semanal Hostinger)

- **Diretórios na KVM1 (dono `deploy:deploy`, permissão `chmod 700`):**
  - `/opt/aureus/backups/daily/` — dumps diários agendados.
  - `/opt/aureus/backups/pre-deploy/` — dumps automáticos executados pelo `cd-backend.yml` antes de atualizar o backend.
- **Formato e integridade:**
  - `pg_dump` em formato custom comprimido (`-Fc`, extensão `.dump`, `chmod 600`), executado dentro do container `postgres` sem expor senha na linha de comando do host:
    ```bash
    docker compose --env-file /opt/aureus/.env --env-file /opt/aureus/.image.env \
      -f /opt/aureus/docker-compose.prod.yml exec -T postgres \
      sh -c 'PGPASSWORD="$POSTGRES_PASSWORD" pg_dump -U "$POSTGRES_USER" -d "$POSTGRES_DB" -Fc' \
      > "${TARGET_FILE}.tmp"
    test -s "${TARGET_FILE}.tmp"
    docker compose --env-file /opt/aureus/.env --env-file /opt/aureus/.image.env \
      -f /opt/aureus/docker-compose.prod.yml exec -T postgres \
      pg_restore --list < "${TARGET_FILE}.tmp" > /dev/null
    chmod 600 "${TARGET_FILE}.tmp" && mv "${TARGET_FILE}.tmp" "${TARGET_FILE}"
    ```
  - Lock de exclusão mútua via `flock -n /opt/aureus/backups/.pg_dump.lock` impedindo concorrência entre o cron diário e um deploy simultâneo.
- **Agendamento e retenção local:**
  - **Diário:** crontab do usuário `deploy` às **`30 6 * * *` (`06:30 UTC` / `03:30 BRT`)**, nome `aureus_daily_YYYYMMDD_HHMMSS.dump`, retendo os últimos **`14` dias** (`find /opt/aureus/backups/daily -type f -name 'aureus_daily_*.dump' -mtime +14 -delete`).
  - **Pré-deploy (`cd-backend.yml`):** nome `aureus_predeploy_YYYYMMDD_HHMMSS_<tag>.dump`, retendo os últimos **`10` arquivos** mais recentes (`ls -1t /opt/aureus/backups/pre-deploy/aureus_predeploy_*.dump | tail -n +11 | xargs -r rm -f`).
- **Teste obrigatório de restauração (bootstrap):** durante o bootstrap inicial (`cd-workflows-releases-and-runbook.md`), executar um dump real e restaurá-lo em um banco temporário descartável dentro do container `postgres` (ou container efêmero `postgres:16-alpine`), confirmando schema Flyway + leitura das tabelas antes de remover o banco temporário.
- **Diferimento off-VPS pós-V1:** envio automático de dumps cifrados para object storage externo (R2/B2/S3) fica explicitamente fora da V1, a ser revisitado quando o sistema sair do escopo pessoal/portfólio.

### 5.2 Disciplina de Migrações Flyway Compatíveis com Rollback (`AD-4`, `AD-28`)

Como o backend opera com `spring.jpa.hibernate.ddl-auto=validate` (`C-2`) e rollback em produção reverte a tag Docker para `N-1`, toda migração Flyway pós-go-live (`V2__...` em diante) deve seguir o padrão **expand-contract**:
1. **Fase Expand (Release `N`):** apenas adições retrocompatíveis com a versão `N-1` (novas tabelas, novas colunas nullable ou com `DEFAULT`, novos índices). Permite rollback imediato da imagem Docker de `N` para `N-1` sem quebrar validação de schema nem SQL em execução.
2. **Fase Contract (Release `N+1` ou posterior):** remoção de colunas antigas, `DROP TABLE`, `RENAME` destrutivo ou estreitamento de constraints somente após a versão `N-1` estar aposentada e a janela de rollback superada.
3. **Contingência de falha de schema:** se uma migração incorreta exigir reversão de dados, restaurar o dump pré-deploy gerado automaticamente em `/opt/aureus/backups/pre-deploy/` antes de subir a imagem `N-1`.

### 5.3 Observabilidade e Alertas V1 (`AD-28`)

- **Proibido** instalar Prometheus, Grafana, Loki, Tempo ou agentes APM na KVM1 (preserva os `4 GB` de RAM).
- **Troubleshooting operacional:** consulta direta via `docker compose --env-file .env --env-file .image.env -f docker-compose.prod.yml logs -f --tail=200 backend caddy`, aproveitando os logs estruturados com correlação `MDC` (`requestId` e `tenantId`) entregues no Épico 7 (`application.yaml`: `%5p [req:%X{requestId:-} tenant:%X{tenantId:-}]`).
- **Monitoramento externo gratuito de uptime:** cadastrar 3 monitores HTTP/HTTPS (ex.: UptimeRobot ou Better Stack Free, intervalo `5 min`, alerta por e-mail):
  1. `https://aureus.guilhermepagio.dev/` — esperado HTTP `200`.
  2. `https://aureus.guilhermepagio.com.br/` — esperado HTTP `200`.
  3. `https://aureus.guilhermepagio.dev/api/v1/auth/me` — esperado HTTP `401` (comprova ponta a ponta Vercel CDN → segredo de origem → Caddy TLS → backend Spring Boot ativo, sem expor `/actuator/health` na internet).
