---
name: Adversarial Architecture Review (Re-attack) — Aureus V1 (Épico 9 & Pontes 11/12)
target: ../ARCHITECTURE-SPINE.md
date: 2026-12-04
reviewer_lens: Adversarial Architect (Pairs of AD-compliant units that build or run incompatibly)
verdict: NEEDS_REVISION
---

# Revisão Adversarial de Arquitetura (Reataque) — `ARCHITECTURE-SPINE.md`

**Veredito:** **`NEEDS_REVISION`** — Os endurecimentos aplicados em `AD-8`..`AD-11` e `C-3` fecharam os bloqueios da rodada anterior (obrigatoriedade de `ISSUER_URI` + `service_healthy` + split-horizon sem `/oidc/` nem `host.docker.internal`, remoção de `SPRING_CONFIG_LOCATION`, `X-Forwarded-Port` explícito no Nginx, isolamento por cenário/retry com `(sub, email)`, `context: ./aureus-backend-api` + `.dockerignore` + `JAVA_TOOL_OPTIONS` e eliminação do bind-mount de `dist/`), porém a reanálise de pares um nível abaixo revelou **4 colisões altas e 3 médias** em `AD-8`, `AD-9`, `AD-10`, `AD-11`, `C-3` e nas pontes para os Épicos 11 e 12 onde duas unidades que seguem o contrato literalmente ainda falham no build ou em runtime.

---

## Status dos Achados da Rodada Anterior

| Achado Anterior | Situação Atual no `ARCHITECTURE-SPINE.md` | Evidência / Resíduo |
| --- | --- | --- |
| **1. Split-horizon OIDC (`ISSUER_URI` + `service_healthy` + `/oidc/`)** | **Parcialmente resolvido** | `AD-8` exige `ISSUER_URI`, `AD-9` proíbe `/oidc/`/`host.docker.internal` e exige `service_healthy` para `mock-oidc`; código de `mock-oauth2-server:7.0.2` (`OAuth2HttpRequestHandler.kt` L303, `AuthorizationCodeHandler.kt`) confirma que `iss` do `id_token` usa `it.url.toIssuerUrl()` do `/token` (`http://mock-oidc:8080/default`), alinhando com `OidcIdTokenValidator`. Resta a brecha de simulação de `access_denied` (**Achado #1**) e o `healthcheck` de `mock-oidc` (**Achado #4**). |
| **2. Stripping de porta no `RemoteIpValve` + `127.0.0.1` vs `localhost`** | **Parcialmente resolvido** | `AD-9` fixa `http://localhost:<E2E_PORT>` literal e exige `X-Forwarded-Port` com a porta externa. Resta o acoplamento dinâmico com `E2E_PORT` parametrizada no Nginx/Playwright (**Achado #3**) e a ponte Vercel → KVM1 (**Achado #5**). |
| **3. Isolamento por worker + claims do Mock OIDC** | **Parcialmente resolvido** | `AD-11` removeu *"ou worker"* e exige `BrowserContext` limpo por cenário e `retry` com `(sub, email)` únicos; `AD-8` fixou `username` + `claims` JSON. Resta o uso de `APIRequestContext` em fixtures pós-`/me` (**Achado #7**). |
| **4. `dist/` ausente/obsoleto + `C-3` (`Dockerfile`, `.dockerignore`, `JAVA_TOOL_OPTIONS`)** | **Parcialmente resolvido** | `C-3` fechou `context: ./aureus-backend-api`, `.dockerignore` e `JAVA_TOOL_OPTIONS`; `AD-10` moveu `dist/` para build multi-stage em `aureus-e2e/`. Restam o `context`/`.dockerignore` não definidos para o Nginx E2E (**Achado #2**) e colisão de `JAVA_TOOL_OPTIONS` com probe Java em `distroless` (**Achado #4**). |
| **5. `SPRING_CONFIG_LOCATION` sobrescrevendo `application.yaml`** | **Resolvido** | `AD-8` proíbe `SPRING_CONFIG_LOCATION` e restringe a injeção a variáveis de ambiente. |
| **6. Janela sem `XSRF-TOKEN` após redirect OAuth2** | **Parcialmente resolvido** | `AD-7` e `AD-11` registram a necessidade de `GET /api/v1/auth/me` antes de mutações (ver **Achado #7** para fixtures `APIRequestContext`). |
| **7. Precedência `/login` vs `/login/oauth2/code/**` e `FRONTEND_URL` vazia** | **Resolvido** | `AD-8` proíbe `FRONTEND_URL` vazia (`:5173`) e `AD-9` proíbe barra final no `proxy_pass`, mantendo `/login` no fallback SPA. |

---

## Novos Pares Incompatíveis Encontrados

### 1. [HIGH] `AD-8`: Simulação de `access_denied` Exigida no `mock-oauth2-server:7.0.2` (`interactiveLogin: true`) Sem Suporte Nativo

**Alvo:** `AD-8` (L95), `OAuth2LoginFailureHandler.java`, `SecurityIT.java` (L609–678), `Login.tsx` (`Story 9.1` ↔ `Stories 9.2–9.3`).

* **Unidade A (`docker-compose.e2e.yml` — Story 9.1):** Segue `AD-8` literalmente subindo `ghcr.io/navikt/mock-oauth2-server:7.0.2` com `JSON_CONFIG={"interactiveLogin":true}` padrão (sem montar `loginPagePath` customizado, pois `AD-8` não o especifica).
* **Unidade B (`aureus-e2e` suíte Playwright — Stories 9.2/9.3):** Segue `AD-8` literalmente esperando que o `mock-oidc` simule falha `access_denied` após o clique em `"Entrar com Google"` -> `/api/oauth2/authorization/google`, para validar o fluxo completo `OAuth2LoginFailureHandler` -> `/login?error=true` -> toast `"Autorização falhou ou foi cancelada."`.
* **Colisão em Runtime (verificada no código-fonte da tag `7.0.2` de `navikt/mock-oauth2-server`):**
  1. O formulário padrão `src/main/resources/templates/login.ftl` do `mock-oauth2-server:7.0.2` renderiza **exclusivamente** `<input name="username">`, `<textarea name="claims">` e `<input type="submit" value="Sign-in">` — **não existe botão de cancelamento/recusa nem parâmetro nativo de erro**.
  2. Em `OAuth2HttpRequestHandler.kt` (`post(AUTHORIZATION)`), qualquer `POST` chama incondicionalmente `loginRequestHandler.loginSubmit(it)` -> `authenticationSuccess(...)`: omitir `username` dispara `missingParameter("username")` e devolve **JSON HTTP `400`** direto no domínio do `mock-oidc` (sem `302` de volta ao Aureus), enquanto enviar JSON inválido em `claims` (`AuthorizationCodeHandler.kt` `LoginOAuth2TokenCallback.addClaims`) captura `JacksonException`, registra warning e **conclui o login com sucesso**.
  3. Mesmo usando `loginPagePath`, `LoginRequestHandler.loginHtml()` executa `it.readText()` puro sem interpolação FreeMarker (`TemplateMapper` não é chamado) e `POST /authorize` continua sem ramo de erro — um controle de recusa em `loginPagePath` só funciona se o HTML customizado usar JavaScript no cliente para ler `redirect_uri` e `state` da query string de `/authorize` e navegar para `${redirect_uri}?error=access_denied&state=${state}`.
  4. Inversamente, se a Unidade B tentar simular a falha navegando direto para `/login/oauth2/code/google?error=access_denied` sem preservar o `state` e o `JSESSIONID` do `/api/oauth2/authorization/google`, `OAuth2LoginFailureHandler` registra `oauth2_authorization_request_not_found` em vez de `oauth2_access_denied` (`SecurityIT.java` L630).
* **Ajuste necessário em `AD-8`:** Fechar qual dos dois mecanismos implementa `access_denied` no E2E: (a) template `loginPagePath` versionado em `aureus-e2e/` com link/botão JS que redireciona para `redirect_uri?error=access_denied&state=...` usando os parâmetros da URL atual, ou (b) contrato explícito nos helpers Playwright para iniciar em `/api/oauth2/authorization/google`, capturar `redirect_uri` e `state` na URL do `/authorize` e redirecionar para `/login/oauth2/code/google?error=access_denied&state=...` sem depender de botão inexistente no `mock-oauth2-server`.

---

### 2. [HIGH] `AD-10`: Build Multi-Stage do Gateway Nginx em `aureus-e2e/` Sem `context` nem Localização de `.dockerignore` Definidos

**Alvo:** `AD-10` (L107) vs `C-3` (L35), `docker-compose.e2e.yml`, `aureus-frontend-web/`, `aureus-e2e/` (`Story 9.1` ↔ `Story 11.2`).

* **Unidade A (`docker-compose.e2e.yml` — Story 9.1):** Define o build do serviço `nginx` com base na frase *"a configuração/Dockerfile do gateway Nginx E2E vivem isolados em `aureus-e2e/` ... compila `aureus-frontend-web/` via build multi-stage autocontido (Node 24 + `npm ci` + `npm run build`, com `.dockerignore` excluindo `node_modules` e `dist`)"*, adotando `context: ./aureus-e2e` (por simetria com `C-3`, que fixou `context: ./aureus-backend-api`) ou colocando `.dockerignore` em `aureus-frontend-web/.dockerignore` / `aureus-e2e/.dockerignore`.
* **Unidade B (`aureus-e2e/nginx/Dockerfile` + checkout local Windows/WSL ou CI):** Precisa copiar `aureus-frontend-web/package*.json` e `src/` para executar `npm ci && npm run build` em estágio Node 24 e copiar `dist/` + `nginx.conf` para `nginx:1.30-alpine`.
* **Colisão de Build / Segurança:**
  1. **Com `context: ./aureus-e2e`:** O `Dockerfile` não consegue acessar o diretório irmão `../aureus-frontend-web/` — Docker rejeita `COPY ../aureus-frontend-web/...` fora do contexto de build (`forbidden path outside the build context` / arquivo não encontrado).
  2. **Com `context: .` na raiz e `.dockerignore` apenas em `aureus-frontend-web/` ou `aureus-e2e/`:** Sem `<dockerfile>.dockerignore` (BuildKit) ou `./.dockerignore` na raiz, o Docker **ignora `aureus-frontend-web/.dockerignore` e `aureus-e2e/.dockerignore`**. O daemon recebe todo o monorepo (`.git/`, `aureus-backend-api/.env` com segredos locais, `aureus-backend-api/target/`, `aureus-frontend-web/node_modules/` e `aureus-e2e/node_modules/`), e `COPY aureus-frontend-web/ .` copia `node_modules/` do host (que pode conter binários nativos Windows/WSL, dado o suporte Windows/WSL em `run-unit-tests.sh`) e `dist/` antes do `npm ci`.
  3. **Com `./.dockerignore` genérico na raiz:** Pode mascarar a necessidade de `.dockerignore` próprio do backend (`C-3`) ou excluir artefatos indevidos caso outro serviço compartilhe `context: .`. *(Nota: verificamos em `aureus-frontend-web/package-lock.json` que `@rolldown/binding-*`, `@tailwindcss/oxide-*` e `lightningcss-*` contêm variantes `linux-x64-musl` e `gnu`, logo `npm ci` em `node:24-alpine` ou `node:24-slim` funciona desde que `node_modules/` do host não seja copiado.)*
* **Ajuste necessário em `AD-10`:** Fixar o `context` e o dono do `.dockerignore` do gateway E2E no mesmo rigor de `C-3` — por exemplo: `context: .` + `dockerfile: aureus-e2e/nginx/Dockerfile` pareado obrigatoriamente a `aureus-e2e/nginx/Dockerfile.dockerignore` (ou `additional_contexts: { frontend: ./aureus-frontend-web }` no Compose + `aureus-frontend-web/.dockerignore`), proibindo `COPY` de `node_modules` ou `dist` do host.

---

### 3. [HIGH] `AD-9` + `Deferred`: Dessincronia de `X-Forwarded-Port` no Nginx E2E e `baseURL` do Playwright com `E2E_PORT` Parametrizada

**Alvo:** `AD-9` (L101), `Deferred` item 2 (L204), `RemoteIpValve.java` (`tomcat-embed-core:11.0.26`), `aureus-e2e/playwright.config.ts` (`Story 9.1` ↔ `Story 11.2`).

* **Unidade A (`docker-compose.e2e.yml` + `aureus-e2e/nginx/` — Story 9.1):** Parametriza `E2E_PORT` (conforme `Deferred` L204) mapeando `${E2E_PORT:-8088}:80` no Nginx e `FRONTEND_URL=http://localhost:${E2E_PORT:-8088}` no backend, e configura o Nginx obedecendo `AD-9` por uma das três abordagens padrão:
  1. `proxy_set_header X-Forwarded-Port $server_port;` em `nginx.conf` estático;
  2. `proxy_set_header X-Forwarded-Port 8088;` hardcoded em `nginx.conf` estático; ou
  3. template customizado com `envsubst < tpl > default.conf` sem lista restrita de variáveis.
* **Unidade B (`aureus-backend-api` Tomcat `RemoteIpValve` + `aureus-e2e/playwright.config.ts` / CI `Story 11.2`):** Sobe o compose com `E2E_PORT` customizada (ex.: `18088`) ou executa `npx playwright test` no host (`AD-10`), onde o Node **não** carrega automaticamente o `.env` do Docker Compose.
* **Colisão em Runtime (verificada em `RemoteIpValve.java` L673–702 e L822–840):**
  1. **Com `$server_port`:** Como o Nginx escuta internamente na porta `80`, `$server_port` vale `80`. `RemoteIpValve` aplica `Host.parse` removendo `:<E2E_PORT>` de `X-Forwarded-Host` e `setPorts` lê `X-Forwarded-Port: 80` — devolvendo `redirect_uri=http://localhost/login/oauth2/code/google` sem porta (`ERR_CONNECTION_REFUSED`).
  2. **Com porta fixa (`8088`) ou `${E2E_PORT}` não expandida:** Qualquer override de `E2E_PORT` atualiza `FRONTEND_URL` e `baseURL`, mas o Nginx envia `8088` (redirecionando o retorno OAuth2 para porta fechada) ou string vazia/não numérica (`RemoteIpValve.setPorts` captura `NumberFormatException` e cai na porta padrão **`80`**).
  3. **Com `envsubst` sem filtro de variáveis:** `envsubst` zera `$http_host`, `$scheme`, `$uri` e `$proxy_add_x_forwarded_for` na configuração do Nginx (quebrando `Host`, fallback SPA e proxy), a menos que use `/etc/nginx/templates/*.template` do `nginx:1.30-alpine` com `E2E_PORT` explicitamente passada no `environment` do serviço `nginx` (ou que o Nginx escute na própria porta `${E2E_PORT}` dentro do container).
  4. **Playwright no host vs `.env` do Compose:** Se `docker-compose.e2e.yml` definir `E2E_PORT` em `.env` e `playwright.config.ts` ler outro nome de variável ou default diferente, o Playwright no host e o `FRONTEND_URL` do backend divergem silenciosamente na porta.
* **Ajuste necessário em `AD-9` / `Deferred`:** Exigir mecanismo único de propagação de `E2E_PORT` até o Nginx (ou `listen ${E2E_PORT}` + `ports: ["${E2E_PORT}:${E2E_PORT}"]` com `$server_port`, ou `/etc/nginx/templates/default.conf.template` com `E2E_PORT` no `environment` do serviço `nginx` e filtro seguro) e definir um contrato compartilhado de leitura da mesma variável (`E2E_PORT` / `E2E_BASE_URL`) pelo Compose e pelo `playwright.config.ts`.

---

### 4. [HIGH] `C-3` & `AD-9`: `JAVA_TOOL_OPTIONS` Colidindo com Probe Java em `distroless` (`Story 12.1`) e `curl` Assumido no Healthcheck do `mock-oidc`

**Alvo:** `C-3` (L35), `AD-9` (L101), `Deferred` Épico 12 (`Story 9.1` ↔ `Story 12.1`).

* **Unidade A (`aureus-backend-api/Dockerfile` + `docker-compose.e2e.yml` — Story 9.1):**
  * No backend (`C-3`), adota imagem runtime `distroless` (ex.: `gcr.io/distroless/java21-debian12:nonroot`, sem `sh`, `curl` ou `wget`) e, para satisfazer *"comando de healthcheck em `/actuator/health` compatível com a imagem runtime escolhida (sem assumir `curl`)"*, usa um pequeno probe Java (`HEALTHCHECK CMD ["java", "/app/HealthCheck.class"]`).
  * No `mock-oidc` (`AD-9`), configura `healthcheck: ["CMD", "curl", "-f", "http://localhost:8080/isalive"]`, já que a ressalva *"sem assumir `curl`"* de `C-3` foi escrita apenas para `aureus-backend-api/Dockerfile`.
* **Unidade B (`docker-compose.prod.yml` na Hostinger KVM1 — Story 12.1):** Reutiliza `aureus-backend-api/Dockerfile` com memória enxuta (`mem_limit`) e injeta limites via `JAVA_TOOL_OPTIONS="-Xms256m -Xmx384m"` (conforme `C-3` e `Deferred` L208).
* **Colisão em Runtime:**
  1. **Duplicação de JVM/Heap na KVM1 (`C-3`):** `JAVA_TOOL_OPTIONS` é absorvida automaticamente por **todo** binário `java` iniciado no container. Cada execução periódica de `HEALTHCHECK ["java", ...]` inicializa uma **segunda JVM** alocando `-Xms256m -Xmx384m` dentro do mesmo cgroup de memória limitada da KVM1 (ou colidindo em flags/portas de diagnóstico), provocando OOM-kill ou falha do healthcheck.
  2. **Travamento de `service_healthy` no `mock-oidc` (`AD-9`):** No `build.gradle.kts` da tag `7.0.2` de `navikt/mock-oauth2-server`, a imagem é gerada via Jib sobre `cgr.dev/chainguard/jre:latest-dev` (e o próprio `docker-compose.yaml` do projeto utiliza `wget`, não `curl`). Se o `docker-compose.e2e.yml` usar `curl` no `healthcheck` de `mock-oidc`, o container permanece `unhealthy` e bloqueia `depends_on: condition: service_healthy` do backend.
* **Ajuste necessário em `C-3` e `AD-9`:** Em `C-3`, proibir probe baseado em `java` quando `JAVA_TOOL_OPTIONS` for usada para limites de heap (ou fixar base runtime mínima com utilitário nativo não-JVM, ex.: `eclipse-temurin:21-jre-alpine` + BusyBox `wget -q --spider`, evitando também flags GNU não portáveis). Em `AD-9`, estender a exigência *"sem assumir `curl`"* ao healthcheck do `mock-oidc` (`GET /isalive`), compatível com `mock-oauth2-server:7.0.2`.

---

### 5. [HIGH] Ponte `Story 12.2` (`AD-9` / `Structural Seed` / `Deferred` Épico 12): Proxy na KVM1 Replicando `AD-9` Sobrescreve `X-Forwarded-Host` da Vercel e `REMOTEIP_TRUSTED_PROXIES` Expõe Spoofing

**Alvo:** `AD-7` (L89), `AD-9` (L101), `Structural Seed` (L175), `Deferred` (L208), `RemoteIpValve.java` (`tomcat-embed-core:11.0.26`).

* **Unidade A (Vercel Rewrites + Nginx/Caddy TLS na KVM1 — Story 12.2):** A Vercel faz rewrite de `https://aureus.guilhermepagio.dev/api/*` e `/login/oauth2/code/*` para a origem na KVM1 (trocando `Host` para o subdomínio da VPS e enviando `X-Forwarded-Host: aureus.guilhermepagio.dev` e `X-Forwarded-Proto: https`). O proxy TLS na KVM1 replica os cabeçalhos descritos no `AD-9` (`proxy_set_header X-Forwarded-Host $http_host; proxy_set_header X-Forwarded-Proto $scheme;`), ou repassa `$http_x_forwarded_host` direto da internet sem validação de borda.
* **Unidade B (`aureus-backend-api` Tomcat `RemoteIpValve`):** Usa `FORWARD_HEADERS_STRATEGY=native` e (conforme `Deferred` L208) configura `SERVER_TOMCAT_REMOTEIP_*` confiando na borda/proxy.
* **Colisão em Runtime / Segurança (verificada em `RemoteIpValve.java` L596–702):**
  1. **Sobrescrita do host público:** Se o proxy na KVM1 enviar `X-Forwarded-Host $http_host`, ele destrói `X-Forwarded-Host: aureus.guilhermepagio.dev` enviado pela Vercel com o hostname da VPS. `DefaultOAuth2AuthorizationRequestResolver` gera `redirect_uri` com o domínio da VPS (falhando no Google Console ou emitindo `AUREUS_SESSION` host-only no domínio da VPS, que some após o `302` para `FRONTEND_URL=https://aureus.guilhermepagio.dev`).
  2. **Spoofing via `SERVER_TOMCAT_REMOTEIP_*`:** No `RemoteIpValve.java` (L596), o proxy Docker local (`172.16.0.0/12`) já pertence a `internalProxies` e faz o Tomcat aplicar `X-Forwarded-Host`/`X-Forwarded-Proto` sem ampliar `trustedProxies`. Como a borda anycast da Vercel não possui CIDR estático restrito, configurar `SERVER_TOMCAT_REMOTEIP_TRUSTED_PROXIES` amplo (ou repassar `$http_x_forwarded_host` sem autenticação da origem) permite que chamadas diretas à URL da VPS forjem `X-Forwarded-Host` (envenenando `redirect_uri`) ou `X-Forwarded-Proto: http` (removendo `; Secure` de `AUREUS_SESSION`, violando `AD-7`).
* **Ajuste necessário na ponte do Épico 12 (`Structural Seed` / `Deferred` L208):** Registrar que o proxy TLS da KVM1 **não** deve usar `X-Forwarded-Host $http_host` (como no E2E), devendo fixar explicitamente `aureus.guilhermepagio.dev` e `https` (e validar origem da Vercel via header secreto/túnel) em vez de abrir `SERVER_TOMCAT_REMOTEIP_TRUSTED_PROXIES` para IPs públicos.

---

### 6. [MEDIUM] Ponte `Story 11.1`/`11.2`/`12.3`: `.gitignore` na Raiz Bloqueia `.github/` Impedindo Commit de Workflows GitHub Actions

**Alvo:** `AD-10` (L107), `Deferred` (L207–208), `.gitignore` (L12).

* **Unidade A (`.gitignore` raiz existente no repositório):** Linha 12 declara `.github/` ignorado (herança da instalação local de ferramentas/BMad).
* **Unidade B (`Story 11.1`, `Story 11.2`, `Story 12.3`):** Criam `.github/workflows/*.yml` para executar os quality gates (incluindo Playwright no `docker-compose.e2e.yml`) e deploy contínuo conforme previsto em `AD-10` e `Deferred`.
* **Colisão no Fluxo de Entrega:** `git status` e `git add` ignoram silenciosamente qualquer arquivo sob `.github/workflows/` sem flag `-f`, fazendo o repositório ficar sem workflows no remoto e sem status checks obrigatórios na `main`.
* **Ajuste necessário:** Registrar em `Deferred` (Épico 11 / Story 11.1) a remoção ou exceção explícita (`!.github/workflows/**`) no `.gitignore` raiz como pré-requisito do gate CI.

---

### 7. [MEDIUM] `AD-11` + `AD-6`: Fixtures Playwright Usando `APIRequestContext` Após `GET /api/v1/auth/me` Recebem Cookie `XSRF-TOKEN` Mas Falham com `403`/`400`

**Alvo:** `AD-6` (L83), `AD-11` (L113), `Consistency Conventions` (L120), `SecurityCsrfRealFilterChainIT.java`, `apiClient.ts`.

* **Unidade A (`aureus-e2e` fixture/helper de massa de dados):** Segue literalmente a instrução final de `AD-11` (*"Fluxos ou fixtures que realizam mutações HTTP logo após o redirect OAuth2 devem aguardar (ou executar) `GET /api/v1/auth/me` para obter o cookie `XSRF-TOKEN` antes do primeiro `POST`/`PUT`/`DELETE`"*), executando `page.request.get('/api/v1/auth/me')` e em seguida `page.request.post('/api/v1/contas', ...)` para criar massa multi-tenant antes de abrir a tela alvo.
* **Unidade B (`SecurityConfig.java` + `AbstractIdempotentCrudController`):** Enquanto fluxos de UI usam `apiClient.ts` (que lê `document.cookie` e envia o header `X-XSRF-TOKEN`), `page.request` / `APIRequestContext` do Playwright compartilha os cookies do `BrowserContext` (`AUREUS_SESSION`, `XSRF-TOKEN`), **mas não copia automaticamente o valor do cookie `XSRF-TOKEN` para o header `X-XSRF-TOKEN` nem gera `Idempotency-Key` UUID**.
* **Colisão em Runtime:** A mutação via `page.request` falha com **`403 Forbidden` (`csrf_token_ausente`)** ou **`400 Bad Request` (`InvalidIdempotencyKeyException`)**, mesmo após obter o cookie `XSRF-TOKEN` em `/api/v1/auth/me`.
* **Ajuste necessário em `AD-11`:** Esclarecer que helpers HTTP fora da UI (`APIRequestContext`) devem, além de chamar `GET /api/v1/auth/me`, extrair o valor de `XSRF-TOKEN` dos cookies do contexto e enviá-lo no header `X-XSRF-TOKEN` (junto de `Idempotency-Key` UUID nos 6 `POST`s de domínio).

---

## Resumo de Endurecimentos Recomendados no `ARCHITECTURE-SPINE.md`

| AD / Constraint | Endurecimento Objetivo |
| --- | --- |
| **`AD-8`** | Definir explicitamente o mecanismo de simulação de `access_denied` no E2E (template `loginPagePath` HTML/JS redirecionando via `redirect_uri` + `state`, ou helper Playwright preservando `state`/`JSESSIONID`), pois `mock-oauth2-server:7.0.2` padrão não possui botão/parâmetro de recusa em `interactiveLogin: true`. |
| **`AD-10`** | Fixar o `context` e o arquivo `.dockerignore` exato do build multi-stage Nginx em `aureus-e2e/` (ex.: `context: .` + `aureus-e2e/nginx/Dockerfile.dockerignore`, ou `additional_contexts: { frontend: ./aureus-frontend-web }` + `aureus-frontend-web/.dockerignore`), evitando falha de `COPY` fora do contexto ou envio de `node_modules`/`.env`. |
| **`AD-9`** | Fixar como `E2E_PORT` chega ao `X-Forwarded-Port` do Nginx (`listen ${E2E_PORT}` ou `/etc/nginx/templates/*.template` com filtro seguro e `E2E_PORT` no serviço `nginx`) e compartilhamento da mesma variável de porta/URL com `playwright.config.ts`; proibir também `curl` no `healthcheck` de `mock-oidc` (`GET /isalive`). |
| **`C-3`** | Proibir `HEALTHCHECK` que execute `java` quando `JAVA_TOOL_OPTIONS` definir heap/flags globais (evitando segunda JVM e OOM-kill na KVM1 em `Story 12.1`). |
| **`AD-11`** | Complementar que fixtures `APIRequestContext` (fora de `apiClient.ts`) devem encaminhar explicitamente o header `X-XSRF-TOKEN` e `Idempotency-Key` UUID após `GET /api/v1/auth/me`. |
| **`Deferred` (11/12)** | Registrar exceção `!.github/workflows/**` no `.gitignore` raiz antes da `Story 11.1`, e na ponte da `Story 12.2` exigir que o proxy da KVM1 fixe `X-Forwarded-Host: aureus.guilhermepagio.dev` e `X-Forwarded-Proto: https` (sem replicar `$http_host` de `AD-9` nem abrir `trustedProxies` para IPs públicos da Vercel). |
