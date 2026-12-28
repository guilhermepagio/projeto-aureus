# Workflows de CD, Orçamentos, Releases, Segredos e Runbook de Bootstrap

Companion normativo de [SPEC.md](SPEC.md) (`CAP-4`, `CAP-5`, `CAP-6`). Fecha os itens `Deferred` de `ARCHITECTURE-SPINE.md` (`AD-15`, `AD-16`, `AD-23`, `AD-27`, `AD-30`–`AD-33`) para a Story `13.3`: orçamentos exatos de `timeout-minutes` e `--wait-timeout`, contrato dos 3 workflows de CD + `release.yml`, política de retenção GHCR, matriz de custódia/rotação de segredos, comandos `gh api` do Environment `production` e Tag Ruleset, runbook passo a passo de bootstrap único e escopo exato de atualização documental de fechamento.

---

## 1. Topologia e Convenções Globais dos 4 Workflows (`AD-23`, `AD-27`, `AD-31`, `AD-33`)

- **Isolamento total do `CI Gate`:** nenhum dos 4 workflows abaixo é cadastrado no Ruleset de branch da `main` e nenhum pode usar o nome de exibição `CI Gate`.
- **Padrão comum:** `runs-on: ubuntu-24.04` (proibido `ubuntu-latest`), Actions em runtime Node 24 (`actions/checkout@v7`, `actions/setup-node@v7` Node `24`, `docker/setup-buildx-action@v4`, `docker/login-action@v4`, `docker/build-push-action@v7`, Vercel CLI pinada `69.10.0`, `gh` CLI nativo) e `concurrency` com **`cancel-in-progress: false`** (nunca aborta deploy ou publicação em andamento).

| Workflow | Gatilho (`on:`) | `environment:` | `permissions:` | `concurrency.group` |
| :--- | :--- | :-: | :--- | :--- |
| `.github/workflows/cd-backend.yml` | `push` `main` (`paths`: `aureus-backend-api/**`, `docker-compose.prod.yml`, `aureus-deploy/kvm1/**`, `.github/workflows/cd-backend.yml`) + `workflow_dispatch` (`image_tag`, `bootstrap`) | `production` | `contents: read`, `packages: write` | `cd-backend-production` |
| `.github/workflows/cd-frontend-web.yml` | `push` `main` (`paths`: `aureus-frontend-web/**`, `.github/workflows/cd-frontend-web.yml`) + `workflow_dispatch` | `production` | `contents: read` | `cd-frontend-web-production` |
| `.github/workflows/cd-landing-page.yml` | `push` `main` (`paths`: `aureus-landing-page/**`, `.github/workflows/cd-landing-page.yml`) + `workflow_dispatch` | `production` | `contents: read` | `cd-landing-page-production` |
| `.github/workflows/release.yml` | `push.tags`: `['backend-v*', 'web-v*', 'landing-v*']` | **Nenhum** *(zero segredos VPS/Vercel)* | `contents: write`, `packages: write` | `release-${{ github.ref }}` |

---

## 2. Orçamentos Exatos de `timeout-minutes` e `--wait-timeout` (`AD-23`, `AD-31`, `AD-33`)

Regra estrutural herdada de `AD-23`: em todo job, a **soma acumulada** dos `timeout-minutes` dos steps pesados fica estritamente **3 a 5 minutos abaixo** do `timeout-minutes` do job.

| Workflow / Job | Steps Pesados e `timeout-minutes` por Step | Soma Steps | Job `timeout-minutes` | Margem (Job − Soma) |
| :--- | :--- | :-: | :-: | :-: |
| **`cd-backend.yml` / `deploy-backend`** | Validação offline (`docker compose config -q` + 2 passagens `caddy validate`): `2` · Build & Push GHCR (`build-push-action@v7`, pulado se `image_tag` informado): `10` · Deploy SSH/SCP + snapshot + `pg_dump` + pre-pull + `up -d --wait --wait-timeout 180` + `caddy reload` + smokes KVM1 + rollback atômico em falha: `8` · Smoke cruzado `.dev/api/v1/auth/me == 401` (pulado se `bootstrap=true`): `2` | `22` min | **`26`** | `4` min |
| **`cd-frontend-web.yml` / `deploy-frontend-web`** | Instalar `vercel@69.10.0` + `vercel pull --yes --environment=production`: `2` · `vercel build --prod` + verificação fail-closed de `.vercel/output/config.json`: `4` · `vercel deploy --prebuilt --prod`: `3` · Smokes HTTPS pós-deploy: `2` | `11` min | **`15`** | `4` min |
| **`cd-landing-page.yml` / `deploy-landing-page`** | Instalar `vercel@69.10.0` + `vercel pull --yes --environment=production`: `2` · `vercel build --prod`: `4` · `vercel deploy --prebuilt --prod`: `3` · Smokes `curl -I` (`308`/`200`/`404`): `2` | `11` min | **`15`** | `4` min |
| **`release.yml` / `publish-release`** | Validação SemVer + ancestralidade `main` + paridade manifesto + idempotência: `2` · Verificação digest GHCR + `docker buildx imagetools create` (`backend-v*`): `3` · Cálculo `PREVIOUS_TAG` SemVer numérico + notas filtradas por diretório + `gh release create`: `2` | `7` min | **`10`** | `3` min |

- **`--wait-timeout` em `cd-backend.yml`:** **`180`** segundos (`3` min) no comando `docker compose --env-file .env --env-file .image.env -f docker-compose.prod.yml up -d --wait --wait-timeout 180`, deixando `5` min de folga dentro do step de `8` min para `scp`, `pg_dump`, `pull`, retries de `caddy reload`, smokes e eventual rollback completo.

---

## 3. Contratos Detalhados dos 3 Workflows de CD (`AD-31`)

### 3.1 `.github/workflows/cd-backend.yml`

1. **Validação offline pré-SSH (fail-fast no runner, antes de tocar a VPS):**
   - Cria um arquivo temporário `dummy.env` com placeholders válidos para todas as variáveis `${...:?}` de `docker-compose.prod.yml` (incluindo `BACKEND_IMAGE_TAG=sha-0000000`) e valida `docker compose --env-file "$DUMMY_ENV" -f docker-compose.prod.yml config -q`.
   - Executa as **2 passagens** de `docker run --rm -v "$PWD/aureus-deploy/kvm1/caddy:/etc/caddy:ro" ... caddy:2.11-alpine caddy validate --config /etc/caddy/Caddyfile` (Passagem 1 com `AUREUS_ORIGIN_SECRET_PREVIOUS` vazio/unset; Passagem 2 com `AUREUS_ORIGIN_SECRET_PREVIOUS` preenchido em 64-hex conforme `routing-origin-auth-and-testing.md`).
2. **Resolução da tag alvo e Build/Push GHCR:**
   - Se `github.event_name == 'workflow_dispatch'` e `inputs.image_tag != ''`: valida padrão `^(sha-[0-9a-f]{7,40}|backend-v[0-9]+\.[0-9]+\.[0-9]+)$`, define `TARGET_TAG="${{ inputs.image_tag }}"` e **pula build/push** (redeploy/rollback instantâneo).
   - Caso contrário: define `TARGET_TAG="sha-${GITHUB_SHA}"`, autentica em `ghcr.io` com `GITHUB_TOKEN` (`docker/login-action@v4`), configura Buildx (`docker/setup-buildx-action@v4`) e publica `ghcr.io/guilhermepagio/projeto-aureus-backend:${TARGET_TAG}` a partir de `context: ./aureus-backend-api` e `file: ./aureus-backend-api/Dockerfile` (`docker/build-push-action@v7`, sem `latest` mutável).
3. **Sessão OpenSSH/SCP atômica na KVM1 (`set -euo pipefail`, proibido `set -x`):**
   - Configura `~/.ssh/id_ed25519` (`chmod 600`) a partir de `secrets.KVM1_SSH_PRIVATE_KEY` e `~/.ssh/known_hosts` a partir de `secrets.KVM1_SSH_KNOWN_HOSTS` com `-o StrictHostKeyChecking=yes -o BatchMode=yes -o ConnectTimeout=15`.
   - Pré-prepara diretórios remotos: `mkdir -p /opt/aureus/aureus-deploy/kvm1/caddy /opt/aureus/backups/daily /opt/aureus/backups/pre-deploy` e confirma existência de `/opt/aureus/.env` (falhando fechado se ausente; jamais sobrescreve `/opt/aureus/.env`).
   - **Snapshot prévio dos 3 artefatos ativos** em diretório temporário `/opt/aureus/.rollback-snap` (se existirem): `docker-compose.prod.yml`, `aureus-deploy/kvm1/caddy/Caddyfile` e `.image.env` (extraindo `PREV_TAG` de `.image.env`).
   - Transfere os novos `docker-compose.prod.yml` e `aureus-deploy/kvm1/caddy/Caddyfile` via `scp` para arquivos temporários (`*.new`) e aplica `mv` atômico dentro de `/opt/aureus/` e `/opt/aureus/aureus-deploy/kvm1/caddy/` (preservando o mount de diretório do Caddy).
   - **Backup lógico pré-deploy condicional (`pg_dump`):**
     - Verifica se o container `postgres` está em execução (`running`): se estiver, executa `pg_dump -Fc` + `pg_restore --list` sob `flock /opt/aureus/backups/.pg_dump.lock` gravando em `/opt/aureus/backups/pre-deploy/` e aplicando retenção de `10` arquivos.
     - Se `postgres` **não** estiver em execução **mas** já existir `/opt/aureus/.image.env` ou volume/container `postgres` prévio: **falha fechado (`exit 1`)** restaurando os 3 snapshots (impede deploy sobre banco parado/inconsistente).
     - Pula `pg_dump` **exclusivamente** no primeiro bootstrap limpo (quando nenhum `.image.env` nem container/volume `postgres` existe ainda).
   - **Pré-pull antes de atualizar `.image.env`:** cria arquivo temporário `.image.env.new` (`BACKEND_IMAGE_TAG=${TARGET_TAG}`, `chmod 600`), executa `docker compose --env-file .env --env-file .image.env.new -f docker-compose.prod.yml pull backend`; se o `pull` falhar (ex.: tag inexistente em `workflow_dispatch`), restaura os snapshots de `docker-compose.prod.yml` e `Caddyfile` sem tocar `.image.env` e encerra com `exit 1`.
   - Promove atomicamente `mv .image.env.new .image.env` (`chmod 600`) e sobe a stack com **`--env-file .env --env-file .image.env`** em todos os comandos Compose:
     1. `docker compose --env-file .env --env-file .image.env -f docker-compose.prod.yml up -d --wait --wait-timeout 180`
     2. `docker compose --env-file .env --env-file .image.env -f docker-compose.prod.yml exec -T caddy caddy validate --config /etc/caddy/Caddyfile`
     3. `docker compose --env-file .env --env-file .image.env -f docker-compose.prod.yml exec -T caddy caddy reload --config /etc/caddy/Caddyfile --force` com retry/backoff limitado (até `5` tentativas com pausa de `2s` para prontidão da API admin `:2019` após eventual recriação do container `caddy`).
4. **Smokes autocontidos na KVM1 (fail-closed) e rollback atômico completo:**
   - **S1 — Saúde interna:** `docker compose --env-file .env --env-file .image.env -f docker-compose.prod.yml exec -T backend wget -qO- http://127.0.0.1:8080/actuator/health` deve conter `"status":"UP"`.
   - **S2 — Bloqueio sem segredo:** `curl -sS -o /dev/null -w '%{http_code}' "https://${API_ORIGIN_HOST}/api/v1/auth/me"` deve retornar **`403`** (com retry/backoff limitado de até `12` tentativas × `5s` = `60s` em `bootstrap=true`, ou `5` tentativas × `3s` em deploys normais, para absorver emissão inicial do certificado ACME Let's Encrypt).
   - **S3 — Origem autenticada local:** lê `AUREUS_ORIGIN_SECRET` de `/opt/aureus/.env` dentro da sessão SSH sem imprimir em log nem expor em `ps` (via stdin `printf 'header = "X-Aureus-Origin-Secret: %s"\n' "$ORIGIN_SECRET" | curl -sS -K - -o /dev/null -w '%{http_code}' "https://${API_ORIGIN_HOST}/api/v1/auth/me"`) e exige **`401`**.
   - **S4 — Bloqueio público do Actuator:** `curl -sS -o /dev/null -w '%{http_code}' "https://${API_ORIGIN_HOST}/actuator/health"` deve retornar **`!= 200`** (esperado `403`).
   - **Rollback atômico em caso de falha** de `up -d --wait`, `caddy validate`/`reload` ou qualquer smoke `S1`–`S4`:
     - Se existir snapshot prévio + `PREV_TAG`: restaura **todos os 3 artefatos** (`docker-compose.prod.yml`, `aureus-deploy/kvm1/caddy/Caddyfile` e `.image.env` com `PREV_TAG`), executa `docker compose --env-file .env --env-file .image.env -f docker-compose.prod.yml up -d --wait --wait-timeout 180` e `caddy validate && caddy reload --force`, imprime últimas 80 linhas de `docker compose logs --tail=80 backend caddy` (sem segredos) e **encerra com `exit 1`** sinalizando falha do deploy no GitHub Actions.
5. **Smoke cruzado em mesma origem (runner GitHub Actions):**
   - Quando `inputs.bootstrap != true`: executa `curl -sS -o /dev/null -w '%{http_code}' https://aureus.guilhermepagio.dev/api/v1/auth/me` (até `3` tentativas com pausa de `5s`) exigindo **`401`**.
   - Quando `inputs.bootstrap == true`: pula exclusivamente este passo com aviso explícito, quebrando o deadlock mútuo de primeiro deploy antes de `cd-frontend-web.yml` existir em produção.

### 3.2 `.github/workflows/cd-frontend-web.yml`

- Mapeia explicitamente no `env:` do job: `VERCEL_TOKEN: ${{ secrets.VERCEL_TOKEN }}`, `VERCEL_ORG_ID: ${{ secrets.VERCEL_ORG_ID }}` e `VERCEL_PROJECT_ID: ${{ secrets.VERCEL_FRONTEND_PROJECT_ID }}`.
- Executa a Vercel CLI pinada (`npm install -g vercel@69.10.0` em Node `24`) **integralmente na raiz do repositório** (sem `working-directory: aureus-frontend-web`, evitando duplicação do `Root Directory: aureus-frontend-web` configurado no projeto Vercel; proibido cachear ou fazer upload de `.vercel/`):
  1. `vercel pull --yes --environment=production --token="$VERCEL_TOKEN"`
  2. `vercel build --prod --token="$VERCEL_TOKEN"`
  3. **Verificação fail-closed de `.vercel/output/config.json`:** valida (ex.: via script Node curto) que o `config.json` compilado contém `transforms` referenciando `$AUREUS_ORIGIN_SECRET` com `env` incluindo `'AUREUS_ORIGIN_SECRET'` nas rotas de `/api` e `/login/oauth2/code`, e **não** contém valor literal de segredo expandido em build-time.
  4. `vercel deploy --prebuilt --prod --token="$VERCEL_TOKEN"`
- **Smokes HTTPS pós-deploy (fail-closed, com retry breve para propagação edge de até `30s`):**
  - `GET https://aureus.guilhermepagio.dev/` → `200` + cabeçalhos de segurança (`strict-transport-security`, `x-content-type-options: nosniff`, `x-frame-options: DENY`) + `cache-control` contendo `no-cache`.
  - `GET https://aureus.guilhermepagio.dev/login` → `200`.
  - `GET https://aureus.guilhermepagio.dev/demonstracao/consolidacao` → `200`.
  - `GET https://aureus.guilhermepagio.dev/assets/inexistente.js` → `404`.
  - `GET https://aureus.guilhermepagio.dev/api/v1/auth/me` → `401`.
- **Rollback:** `vercel rollback --token="$VERCEL_TOKEN"` (ou promoção instantânea de deployment anterior no painel da Vercel) ou redeploy controlado via `workflow_dispatch`.

### 3.3 `.github/workflows/cd-landing-page.yml`

- Mapeia `VERCEL_TOKEN: ${{ secrets.VERCEL_TOKEN }}`, `VERCEL_ORG_ID: ${{ secrets.VERCEL_ORG_ID }}` e `VERCEL_PROJECT_ID: ${{ secrets.VERCEL_LANDING_PROJECT_ID }}`.
- Executa `vercel@69.10.0` da raiz do repositório (`Root Directory: aureus-landing-page`, sem cache/upload de `.vercel/`): `vercel pull --yes --environment=production` → `vercel build --prod` → `vercel deploy --prebuilt --prod`.
- **Smokes `curl -I` pós-deploy (fail-closed, `AD-30`):**
  1. `curl -sSI https://aureus.guilhermepagio.com/` → HTTP **`308`** e `Location: https://aureus.guilhermepagio.com.br/` (case-insensitive no nome do cabeçalho).
  2. `curl -sSI "https://aureus.guilhermepagio.com/engenharia?utm=smoke"` → HTTP **`308`** e `Location: https://aureus.guilhermepagio.com.br/engenharia?utm=smoke`.
  3. `curl -sSI https://aureus.guilhermepagio.com.br/` → HTTP **`200`** + cabeçalhos de segurança (`strict-transport-security`, `x-content-type-options: nosniff`, `x-frame-options: DENY`) + `cache-control` contendo `no-cache`.
  4. `curl -sSI https://aureus.guilhermepagio.com.br/assets/inexistente.js` → HTTP **`404`**.
- **Rollback:** `vercel rollback` / promoção na Vercel ou `workflow_dispatch`.

---

## 4. Contrato de `.github/workflows/release.yml`, Tag Ruleset e Política GHCR (`AD-16`, `AD-33`)

### 4.1 Cinco Etapas Fail-Closed de `release.yml`

Dispara exclusivamente em `push.tags: ['backend-v*', 'web-v*', 'landing-v*']` (`permissions: { contents: write, packages: write }`, **sem `environment: production`**):

1. **Validação de formato e ancestralidade na `main`:**
   - Exige correspondência estrita à regex `^(backend|web|landing)-v([0-9]+\.[0-9]+\.[0-9]+)$` (rejeita pre-releases ou sufixos arbitrários).
   - Faz `actions/checkout@v7` com `fetch-depth: 0`, executa `git fetch origin main` e exige `git merge-base --is-ancestor "$GITHUB_SHA" origin/main` (mantendo disciplina operacional de **Squash merge ou Merge commit** na `main` para rastreabilidade determinística `first-parent` no GHCR).
2. **Paridade exata tag ↔ manifesto (sem `-SNAPSHOT`):**
   - `backend-vX.Y.Z` → `<version>` do projeto em `aureus-backend-api/pom.xml` (nó `/project/version`, excluindo `<parent><version>`) deve ser exatamente `X.Y.Z` (proibido `-SNAPSHOT`).
   - `web-vX.Y.Z` → `"version"` em `aureus-frontend-web/package.json` igual a `X.Y.Z`.
   - `landing-vX.Y.Z` → `"version"` em `aureus-landing-page/package.json` igual a `X.Y.Z`.
3. **Idempotência e proteção de conflito:**
   - Falha imediatamente se `gh release view "$CURRENT_TAG"` já retornar sucesso.
   - Em `backend-v*`: inspeciona se `ghcr.io/guilhermepagio/projeto-aureus-backend:${CURRENT_TAG}` já existe; se existir apontando para digest diferente da imagem alvo, falha fechado (`exit 1`).
4. **Re-tagueamento imutável no GHCR (`backend-v*` apenas, sem rebuild):**
   - Verifica primeiro se `ghcr.io/guilhermepagio/projeto-aureus-backend:sha-${GITHUB_SHA}` existe no GHCR (`docker buildx imagetools inspect`).
   - Se ausente, resolve o último commit `first-parent` alcançável até `$GITHUB_SHA` que alterou qualquer caminho do gatilho de `cd-backend.yml` (`git log --first-parent -n 1 --format=%H "$GITHUB_SHA" -- aureus-backend-api/ docker-compose.prod.yml aureus-deploy/kvm1/ .github/workflows/cd-backend.yml`) e verifica `sha-${TARGET_SHA}` (falhando com mensagem clara se o build do `cd-backend.yml` ainda não concluiu).
   - Aplica a tag imutável sem recompilar: `docker buildx imagetools create -t "ghcr.io/guilhermepagio/projeto-aureus-backend:${CURRENT_TAG}" "ghcr.io/guilhermepagio/projeto-aureus-backend:sha-${TARGET_SHA}"` e captura o digest `sha256:...` resultante.
5. **Notas filtradas por diretório do pacote e `gh release create`:**
   - Lista tags ancestrais no formato estrito: `git tag --merged "$GITHUB_SHA" -l "${PREFIX}v*" --sort=-v:refname | grep -E "^${PREFIX}v[0-9]+\.[0-9]+\.[0-9]+$"`.
   - Seleciona `PREVIOUS_TAG` por **comparação numérica SemVer `(major, minor, patch)`** estritamente menor que `X.Y.Z` (ex.: via `node -e` ou `python3 -c` comparando tuplas inteiras — proibido `<` lexicográfico em bash).
   - Gera `release-notes.md` contendo cabeçalho do pacote, intervalo de commits filtrado estritamente pelo diretório do pacote (`git log "${PREVIOUS_TAG}..${CURRENT_TAG}" --no-merges --pretty=format:'- %s (%h)' -- "${PKG_DIR}/"`, ou desde a origem no primeiro release `1.0.0`, usando `aureus-backend-api/ docker-compose.prod.yml aureus-deploy/kvm1/` para `backend`), link de comparação do GitHub e, para `backend-v*`, a referência imutável da imagem + digest `ghcr.io/guilhermepagio/projeto-aureus-backend:${CURRENT_TAG}` (`sha256:...`).
   - Publica: `gh release create "$CURRENT_TAG" --title "${PACKAGE_LABEL} ${CURRENT_TAG}" --notes-file release-notes.md --latest=false`.

### 4.2 Política de Retenção e Expurgo de Tags no GHCR

- **Tags SemVer (`backend-vX.Y.Z`):** retenção **permanente** (nunca removidas; vínculo auditável com GitHub Releases).
- **Tags de commit (`sha-<commit>`):** reter sempre a tag ativa em produção na KVM1 + pelo menos as **últimas `10` tags `sha-*`** (janela de rollback imediato via `workflow_dispatch`).
- **Expurgo de excedentes na V1:** como o pacote `projeto-aureus-backend` é público no GHCR (armazenamento e tráfego gratuitos no GitHub), a remoção de tags `sha-*` excedentes com mais de `30` dias e manifestos órfãos sem tag é executada de forma **manual periódica sob demanda** conforme a lista crescer (via UI GitHub Packages ou `gh api`, nunca removendo `backend-v*` nem a tag ativa e evitando criar um 5º workflow agendado com `packages: write` na V1).

---

## 5. Custódia de Segredos, Rotação Zero-Downtime e Verificação `gh api` (`AD-32`, `AD-33`)

### 5.1 Matriz de Custódia (Dono Operacional Único)

| Escopo / Custodiante | Segredos / Variáveis | Acesso Permitido | Proibições |
| :--- | :--- | :--- | :--- |
| **KVM1 `/opt/aureus/.env`** (`chmod 600`, dono `deploy`) | 7 variáveis `C-2`, `POSTGRES_*`, `API_ORIGIN_HOST`, `ACME_EMAIL`, `AUREUS_ORIGIN_SECRET`, `AUREUS_ORIGIN_SECRET_PREVIOUS`, `FORWARD_HEADERS_STRATEGY`, `SERVER_SERVLET_SESSION_COOKIE_*`, `SPRING_DATASOURCE_HIKARI_*` | Containers em produção via `--env-file .env` | Nunca versionado; nunca sobrescrito pelo CD. |
| **GitHub Environment `production`** (`deployment_branch_policy: main`) | `KVM1_SSH_HOST`, `KVM1_SSH_PORT`, `KVM1_SSH_USER`, `KVM1_SSH_PRIVATE_KEY`, `KVM1_SSH_KNOWN_HOSTS`, `VERCEL_TOKEN`, `VERCEL_ORG_ID`, `VERCEL_FRONTEND_PROJECT_ID`, `VERCEL_LANDING_PROJECT_ID` | Apenas `cd-backend.yml`, `cd-frontend-web.yml`, `cd-landing-page.yml` na `main` | Proibido em `ci-pr-gate.yml`, `ci-cache-warm.yml`, `release.yml` e em `workflow_dispatch` de `feature/*`. |
| **Vercel Project `aureus-frontend-web`** (Production Secret) | `AUREUS_ORIGIN_SECRET` (`[0-9a-f]{64}`, write-only) | Camada de roteamento server-side da Vercel | Nunca em `VITE_*`; nunca lido via `process.env` no build. |
| **Vercel Project `aureus-landing-page`** | Nenhum (`0` env vars) | — | Proibido adicionar segredos ou proxy `/api`. |
| **Google Cloud Console** | OAuth2 Client ID/Secret com redirect URI estrito `https://aureus.guilhermepagio.dev/login/oauth2/code/google` | Backend via `/opt/aureus/.env` | Proibido cadastrar `api.` ou `http://` em produção. |

### 5.2 Protocolos de Rotação

1. **`AUREUS_ORIGIN_SECRET` (zero downtime, obrigatório recriar `caddy`):**
   - Gerar novo segredo `NEW_SECRET=$(openssl rand -hex 32)`.
   - Em `/opt/aureus/.env` na KVM1: mover o valor atual para `AUREUS_ORIGIN_SECRET_PREVIOUS` e gravar `NEW_SECRET` em `AUREUS_ORIGIN_SECRET`.
   - Validar o `Caddyfile` com o novo `.env` e **recriar o container `caddy`** (obrigatório: `caddy reload` não recarrega variáveis de ambiente do container Docker!):
     ```bash
     cd /opt/aureus
     docker compose --env-file .env --env-file .image.env -f docker-compose.prod.yml \
       run --rm --no-deps caddy caddy validate --config /etc/caddy/Caddyfile
     docker compose --env-file .env --env-file .image.env -f docker-compose.prod.yml \
       up -d --no-deps caddy
     ```
   - Atualizar `AUREUS_ORIGIN_SECRET` no projeto Vercel `aureus-frontend-web` (Production) e disparar `cd-frontend-web.yml` via `workflow_dispatch`.
   - Confirmar `https://aureus.guilhermepagio.dev/api/v1/auth/me == 401`, então esvaziar `AUREUS_ORIGIN_SECRET_PREVIOUS=` em `/opt/aureus/.env`, revalidar com `run --rm --no-deps caddy caddy validate` e recriar `caddy` novamente via `up -d --no-deps caddy`.
2. **`DB_PASS` / `POSTGRES_PASSWORD`:** executar `ALTER USER aureus_prod WITH PASSWORD '<nova>';` dentro do container `postgres`, atualizar `DB_PASS` e `POSTGRES_PASSWORD` em `/opt/aureus/.env` e recriar `backend` (`up -d --no-deps --wait backend`).
3. **`JWT_SECRET`:** gerar novo valor `openssl rand -hex 32`, atualizar `/opt/aureus/.env` e recriar `backend` (invalida sessões `AUREUS_SESSION` ativas imediatamente — aceito na V1).
4. **`VERCEL_TOKEN` / `KVM1_SSH_PRIVATE_KEY`:** gerar nova credencial, atualizar no GitHub Environment `production` (e em `/home/deploy/.ssh/authorized_keys` na KVM1, removendo a chave antiga somente após validar login com a nova).

### 5.3 Verificação Reproduzível via `gh api` (Environment `production` + Tag Ruleset)

```bash
# 1. Confirmar Environment production com deployment_branch_policy restrito à main
gh api repos/guilhermepagio/projeto-aureus/environments/production --jq '{
  name,
  deployment_branch_policy
}'
gh api repos/guilhermepagio/projeto-aureus/environments/production/deployment-branch-policies \
  --jq '.branch_policies | map({name, type})'
gh api repos/guilhermepagio/projeto-aureus/environments/production/secrets \
  --jq '.secrets | map(.name) | sort'

# 2. Confirmar Tag Ruleset ativo protegendo backend-v*, web-v* e landing-v*
TAG_RULESET_ID=$(gh api repos/guilhermepagio/projeto-aureus/rulesets \
  --jq '.[] | select(.target == "tag" and .enforcement == "active") | .id')
gh api "repos/guilhermepagio/projeto-aureus/rulesets/${TAG_RULESET_ID}" --jq '{
  name,
  target,
  enforcement,
  refs: .conditions.ref_name,
  bypass_actors,
  rules: (.rules | map(.type) | sort)
}'
```

**Asserções obrigatórias:**
- Environment `production` possui `deployment_branch_policy.custom_branch_policies == true` com política exclusiva para `main` (ou `protected_branches == true` restringindo apenas à `main`) e exatamente os 9 secrets de CD listados na Seção 5.1.
- Tag Ruleset possui `target == "tag"`, `enforcement == "active"`, `conditions.ref_name.include` cobrindo `refs/tags/backend-v*`, `refs/tags/web-v*` e `refs/tags/landing-v*`, `bypass_actors == []` e `rules` contendo exatamente `["deletion", "non_fast_forward", "update"]`.

---

## 6. Runbook Passo a Passo de Bootstrap Único em Produção (Story `13.3`)

Executar **uma única vez** na preparação do ambiente de produção (após os PRs das Stories `13.1`, `13.2` e `13.3` estarem prontos):

1. **Provisionamento base da Hostinger KVM1 (Ubuntu `24.04` LTS):** atualizar sistema (`apt update && apt upgrade -y`), habilitar atualizações de segurança automáticas (`apt install -y unattended-upgrades && dpkg-reconfigure -f noninteractive unattended-upgrades`) e configurar fuso/NTP (`timedatectl set-timezone UTC`).
2. **Swap `2 GB` no NVMe:** criar `/swapfile` (`fallocate -l 2G /swapfile && chmod 600 /swapfile && mkswap /swapfile && swapon /swapfile`), persistir em `/etc/fstab` e gravar `vm.swappiness=10` em `/etc/sysctl.d/99-aureus-swap.conf` (`sysctl --system`).
3. **Usuário dedicado `deploy` e hardening SSH:** criar usuário não-root `deploy` (`adduser --disabled-password deploy`), instalar par de chaves `ed25519` dedicado ao CD/operação em `/home/deploy/.ssh/authorized_keys` (`chmod 700 ~/.ssh && chmod 600 ~/.ssh/authorized_keys`), configurar `/etc/ssh/sshd_config.d/99-aureus-hardening.conf` com `PermitRootLogin no`, `PasswordAuthentication no`, `PubkeyAuthentication yes` e `AllowUsers deploy`, validar `sshd -t`, reiniciar `ssh` e **testar login como `deploy` em nova sessão antes de fechar a sessão atual**.
4. **Firewall UFW e `fail2ban` (opcional):** `ufw default deny incoming && ufw default allow outgoing && ufw allow 22/tcp && ufw allow 80/tcp && ufw allow 443/tcp && ufw enable && ufw status verbose` (confirmando exclusivamente `22`, `80` e `443` TCP abertos). *(Opcional na V1: `apt install -y fail2ban` apenas se o mantenedor desejar mitigar ruído de varredura SSH em `auth.log`, já que autenticação por senha/root está desabilitada.)*
5. **Docker Engine + Compose v2 e diretórios `/opt/aureus`:** instalar Docker Engine oficial + `docker-compose-plugin`, adicionar `deploy` ao grupo `docker` (`usermod -aG docker deploy`), criar `/opt/aureus/aureus-deploy/kvm1/caddy`, `/opt/aureus/backups/daily` e `/opt/aureus/backups/pre-deploy` com dono `deploy:deploy` (`chmod 700 /opt/aureus/backups{,/daily,/pre-deploy}`).
6. **Segredos locais `/opt/aureus/.env` e cron `pg_dump`:** preencher `/opt/aureus/.env` (`chmod 600`, baseado em `aureus-deploy/kvm1/.env.example`, gerando `JWT_SECRET` e `AUREUS_ORIGIN_SECRET` com `openssl rand -hex 32`) e cadastrar no `crontab -u deploy -e` a rotina diária `30 6 * * *` (`06:30 UTC` / `03:30 BRT`) com `flock` e retenção de `14` dias (`kvm1-sizing-and-operations.md`).
7. **DNS (sem proxy MITM na API):**
   - `api.aureus.guilhermepagio.dev` → registro `A` direto para o IPv4 da KVM1 (sem proxy CDN intermediário; `AAAA` só se IPv6 estiver ativo na VPS).
   - `aureus.guilhermepagio.dev` → registro apontando diretamente para a Vercel (projeto `aureus-frontend-web`).
   - `aureus.guilhermepagio.com.br` e `aureus.guilhermepagio.com` → registros apontando diretamente para a Vercel (projeto `aureus-landing-page`).
8. **Google Cloud Console (OAuth 2.0):** configurar tela de consentimento (produção) e cliente OAuth2 Web com Authorized JavaScript origin `https://aureus.guilhermepagio.dev` e Authorized redirect URI estrito **`https://aureus.guilhermepagio.dev/login/oauth2/code/google`** (gravar Client ID/Secret em `/opt/aureus/.env`).
9. **Projetos Vercel isolados:**
   - Criar projeto `aureus-frontend-web` (`Root Directory: aureus-frontend-web`, Node `24.x`, domínio `aureus.guilhermepagio.dev`, Production Secret Env Var `AUREUS_ORIGIN_SECRET` idêntica à de `/opt/aureus/.env`, auto-deploy Git desabilitado / *Ignored Build Step* `exit 0`).
   - Criar projeto `aureus-landing-page` (`Root Directory: aureus-landing-page`, Node `24.x`, `0` env vars, domínio primário `aureus.guilhermepagio.com.br` e domínio secundário `aureus.guilhermepagio.com` anexado **sem** redirect automático no painel da Vercel, auto-deploy Git desabilitado / *Ignored Build Step* `exit 0`).
10. **GitHub Environment `production`, Secrets e Tag Ruleset:**
    - Criar Environment `production` com `deployment_branch_policy` restrito à `main` e cadastrar os 9 secrets (`KVM1_SSH_*`, `VERCEL_TOKEN`, `VERCEL_ORG_ID`, `VERCEL_FRONTEND_PROJECT_ID`, `VERCEL_LANDING_PROJECT_ID`), obtendo `KVM1_SSH_KNOWN_HOSTS` via `ssh-keyscan -p <porta> -t ed25519 <host>`.
    - Criar o GitHub Tag Ruleset (`deletion`, `non_fast_forward`, `update`) para `refs/tags/backend-v*`, `refs/tags/web-v*` e `refs/tags/landing-v*` e validar ambos pelos comandos `gh api` da Seção 5.3.
11. **Bump inicial SemVer para `1.0.0`:** em PR dedicado na `main` (passando pelo `CI Gate` via Squash/Merge commit), promover `aureus-backend-api/pom.xml` (`0.0.1-SNAPSHOT` → `1.0.0`), `aureus-frontend-web/package.json` + lockfile (`0.0.0` → `1.0.0`) e `aureus-landing-page/package.json` + lockfile (`0.0.0` → `1.0.0`).
12. **Visibilidade pública do pacote GHCR e 1º Deploy Backend (`bootstrap=true`):**
    - Disparar `cd-backend.yml` via `workflow_dispatch` com `bootstrap=true`. *(Na primeira publicação do pacote `ghcr.io/guilhermepagio/projeto-aureus-backend`, caso o GHCR crie o pacote como privado por padrão antes do `pull` na KVM1, alterar a visibilidade para **Public** em GitHub Packages e reexecutar `cd-backend.yml` com `bootstrap=true` e `image_tag=sha-<commit>`.)*
    - Confirmar certificado TLS Let's Encrypt emitido, `/actuator/health` interno `UP`, `403` sem segredo, `401` com segredo local e `/actuator/health` público `403`.
13. **2º Deploy App Web + 3º Deploy Landing Page (ordem obrigatória):**
    - Disparar `cd-frontend-web.yml` via `workflow_dispatch` → confirmar smokes `200`/`404`/`401` (incluindo `https://aureus.guilhermepagio.dev/api/v1/auth/me == 401`).
    - Disparar `cd-landing-page.yml` via `workflow_dispatch` → confirmar smokes `curl -I` `308` (`.com/` e `.com/engenharia?utm=smoke`), `200` (`.com.br/`) e `404` (`/assets/inexistente.js`).
    - Opcionalmente reexecutar `cd-backend.yml` com `bootstrap=false` + `image_tag=sha-<commit>` para comprovar o smoke cruzado verde na primeira rodada.
14. **Drill de backup/restauração, monitor externo de uptime e primeiras tags SemVer:**
    - Executar 1 ciclo manual de `pg_dump -Fc` + teste de restauração em banco descartável na KVM1 (`kvm1-sizing-and-operations.md`).
    - Cadastrar os 3 monitores HTTP/HTTPS no serviço externo de uptime (`.dev/`, `.com.br/` e `.dev/api/v1/auth/me == 401`).
    - Criar e enviar as tags `backend-v1.0.0`, `web-v1.0.0` e `landing-v1.0.0` sobre o commit da `main`, comprovando `release.yml` verde (re-tag GHCR sem rebuild + 3 GitHub Releases com notas escopadas e `--latest=false`).
15. **Smoke manual ponta a ponta do login Google real (critério final da V1):**
    - Acessar `https://aureus.guilhermepagio.com/` em aba anônima → confirmar redirect `308` para `.com.br/` → clicar no CTA `"Testar sem login"` (`/demonstracao`) validando o simulador sem login → clicar em `"Entrar com Google"` → concluir OAuth2 real no Google → inspecionar no DevTools os cookies `AUREUS_SESSION` (`HttpOnly`, `Secure`, `SameSite=Lax`, host-only `.dev`) e `XSRF-TOKEN` (`Secure`, host-only `.dev`) → criar e excluir um registro teste (confirmando mutação `POST`/`DELETE` com `X-XSRF-TOKEN` e `Idempotency-Key` sem CORS nem Mixed Content) → testar acesso a `/demonstracao` autenticado (redirecionamento imediato para `/`) → fazer `"Sair"` e confirmar encerramento limpo.

---

## 7. Escopo Exato de Atualização Documental de Fechamento (Story `13.3`)

Executada **exclusivamente no encerramento da Story `13.3`**, após os workflows de CD, `release.yml`, bootstrap em produção e smoke manual do Google OAuth2 real estarem validados (preservando as seções já gravadas pelos Épicos 9, 11 e 12):

1. **`aureus-docs/por-que-o-projeto-e-assim.md`:**
   - Adicionar `aureus-deploy/` à seção `Nomenclatura das pastas (aureus-*)`.
   - Documentar em linguagem direta o racional arquitetural da produção e CD (`AD-28`–`AD-33`): por que a combinação Hostinger KVM1 (`caddy:2.11-alpine` + backend GHCR + Postgres interno `< 3 GB`, sem build na VPS e sem APM local) + dois projetos Vercel isolados (`.dev` e `.com.br`); por que o roteamento em mesma origem com `aureus-frontend-web/vercel.ts` + `X-Aureus-Origin-Secret` server-side + CEL dual-secret no Caddy elimina CORS e protege cookies `HttpOnly`/`Secure` e OAuth2; por que 3 workflows de CD em `push` para `main` (separados do `CI Gate`) com rollback atômico e `release.yml` com notas filtradas por pacote e Tag Ruleset; e por que `pg_dump` diário/pré-deploy + disciplina Flyway expand-contract.
2. **`aureus-docs/architecture/testing.md`:**
   - Registrar a camada de **verificação de produção e contratos de roteamento**: suíte Vitest de `aureus-frontend-web/vercel.ts` (`normalizeRoutes`, `R1`–`R10`), validação offline em 2 passagens de `docker-compose.prod.yml` e `Caddyfile`, atualização da Suíte S6 em `aureus-landing-page/vercel.json`, smokes pós-deploy fail-closed dos 3 workflows de CD e smoke manual do login Google OAuth2 real (explicando claramente por que permanece manual fora do Playwright).
3. **`CONTRIBUTING.md`:**
   - Atualizar **"Fluxo de mudança"** e adicionar seção operacional concisa cobrindo: disparo automático de CD em `push` para `main` (por diretório de pacote, distinto do `CI Gate`), disciplina de merge (**Squash merge ou Merge commit** para rastreabilidade GHCR), fluxo de release SemVer independente por pacote (bump no manifesto → PR na `main` → criação de tag `backend-vX.Y.Z` / `web-vX.Y.Z` / `landing-vX.Y.Z` acionando `release.yml`), procedimento de rollback (`workflow_dispatch` `image_tag` no backend e `vercel rollback` nos frontends) e visão geral de onde residem os segredos (sem valores) + referência à rotação zero-downtime de `AUREUS_ORIGIN_SECRET`.
