# Workflows de CI, Orçamentos de Timeout, Caches e Contrato `CI Gate`

Companion normativo de [SPEC.md](SPEC.md) (`CAP-1`, `CAP-2`, `CAP-4`, `CAP-5`). Fecha os itens `Deferred` 1, 2 e 3 de `ARCHITECTURE-SPINE.md` (`AD-22`–`AD-25`) com valores numéricos exatos de `timeout-minutes` por step e job, `--wait-timeout`, `retention-days`, agendamento UTC de `ci-cache-warm.yml`, decisão de cache Buildx e matriz completa de filtros, caches e avaliação anti-skip do agregador `CI Gate`.

---

## 1. `.gitignore` e Estrutura Base dos Workflows (`AD-22`, `AD-23`)

### 1.1 Exceção no `.gitignore` raiz (Story `12.1`)

Substituir a entrada atual `.github/` (linha 12) pelo mesmo idioma já adotado para `_bmad/*`:

```gitignore
.github/*
!.github/workflows/
```

Permite versionar exclusivamente `.github/workflows/**`, mantendo ignorados quaisquer arquivos auxiliares locais sob `.github/`.

### 1.2 Convenções Globais Obrigatórias (`.github/workflows/ci-pr-gate.yml` e `ci-cache-warm.yml`)

| Dimensão | `.github/workflows/ci-pr-gate.yml` | `.github/workflows/ci-cache-warm.yml` |
| :--- | :--- | :--- |
| **Gatilho (`on:`)** | `pull_request: branches: [main]` (**proibido** `paths:` ou `paths-ignore:`) | `push: branches: [main]` (com `paths:` restrito a `pom.xml`, lockfiles e próprio workflow) + `schedule: [{ cron: '17 6 * * *' }]` + `workflow_dispatch:` |
| **`permissions:`** | Topo: `contents: read`; apenas no job `changes`: `pull-requests: read` | Topo: `contents: read` (somente leitura) |
| **`concurrency:`** | `group: ${{ github.workflow }}-pr-${{ github.event.pull_request.number }}`, `cancel-in-progress: true` | `group: ${{ github.workflow }}-${{ github.event_name }}`, `cancel-in-progress: false` |
| **Runner (`runs-on:`)** | `ubuntu-24.04` (proibido `ubuntu-latest`) | `ubuntu-24.04` (proibido `ubuntu-latest`) |
| **Actions (Node 24)** | `actions/checkout@v7`, `actions/setup-java@v6` (Temurin `21`), `actions/setup-node@v7` (Node `24`), `actions/cache@v6` (`/restore`, `/save`), `actions/upload-artifact@v7`, `dorny/paths-filter@v4` | `actions/checkout@v7`, `actions/setup-java@v6` (Temurin `21`), `actions/setup-node@v7` (Node `24`), `actions/cache@v6` (`/restore`, `/save`) |
| **Segredos admitidos** | Somente `secrets.NVD_API_KEY` (no job `security-audit`) | Somente `secrets.NVD_API_KEY` (no job `warm-owasp-nvd`) |
| **Entrega incremental** | **Story `12.1`:** `changes` (4 flags da Onda 1), 5 jobs da Onda 1 + `ci-gate` inicial. **Story `12.2`:** `+ e2e` em `changes`, Onda 2 `e2e-playwright` + wiring completo em `ci-gate`. | **Story `12.1`:** Maven `base`, npm (`frontend-web`, `landing-page`) e NVD diário. **Story `12.2`:** `+ aureus-e2e` em npm e aquecimento `warm-playwright`. |

---

## 2. Matriz de Filtro de Caminhos (`dorny/paths-filter@v4`, REST-Only)

O job `changes` executa **sem `actions/checkout`**, **sem `base:`** e mantendo `list-files: none`, usando `filters:` inline via REST API do GitHub (concedido por `permissions: pull-requests: read` exclusivo do job `changes`):

| Saída (`outputs.*`) | Padrões Glob Inclusos | Jobs Acionados | Notas de Isolamento (`AD-12`, `AD-15`, `AD-22`, `AD-26`) |
| :--- | :--- | :--- | :--- |
| **`backend`** | `aureus-backend-api/**`, `.github/workflows/**` | `backend-unit`, `backend-it` | Mudança em workflow revalida o pipeline completo. |
| **`frontend`** | `aureus-frontend-web/**`, `.github/workflows/**` | `frontend-web` | Independente da landing page. |
| **`landing`** | `aureus-landing-page/**`, `.github/workflows/**` | `landing-page` | Independente de backend, frontend web e E2E (`AD-15`). |
| **`security`** | `aureus-backend-api/**`, `aureus-frontend-web/**`, `aureus-landing-page/**`, `aureus-scripts/run-security-audit.sh`, `.github/workflows/**` | `security-audit` | Exclui `aureus-e2e/**` e `docker-compose.e2e.yml` (`AD-26`). Sempre audita os 3 pacotes entregáveis quando `true`. |
| **`e2e`** *(Story `12.2`)* | `aureus-backend-api/**`, `aureus-frontend-web/**`, `aureus-e2e/**`, `docker-compose.e2e.yml`, `.github/workflows/**` | `e2e-playwright` (Onda 2) | Alteração exclusiva em `aureus-landing-page/**` nunca aciona E2E (`AD-12`, `AD-15`). |

**Escopos que produzem todas as saídas `false` (sem deadlock):** PRs em `planning/*`, alterações exclusivas em `_bmad-output/**`, `aureus-docs/**`, `*.md`, `.gitignore`, `aureus-scripts/run-unit-tests.sh` e `.githooks/**` (validados localmente/em revisão; `ci-gate` aprova imediatamente).

---

## 3. Orçamentos Exatos de `timeout-minutes`, `--wait-timeout` e `retention-days` (Deferred 1)

Regra estrutural (`AD-23`, `AD-25`): a **soma acumulada** dos `timeout-minutes` de todos os steps pesados de cada job permanece estritamente **3 a 5 minutos abaixo** do `timeout-minutes` do job, garantindo que qualquer estouro (individual ou cumulativo) encerre o job como `failure()` — preservando captura de logs, `actions/upload-artifact@v7` (`if: failure()`) e `docker compose down -v` (`if: always()`) — em vez de `cancelled`.

### 3.1 Tabela de Timeouts — `.github/workflows/ci-pr-gate.yml`

| Job | Onda | Steps Pesados e `timeout-minutes` por Step | Soma Steps | Job `timeout-minutes` | Margem (Job − Soma) |
| :--- | :-: | :--- | :-: | :-: | :-: |
| **`changes`** | Pré | `dorny/paths-filter@v4`: `2` | `2` min | **`5`** | `3` min |
| **`backend-unit`** | 1 | `./mvnw -B test`: `7` | `7` min | **`10`** | `3` min |
| **`backend-it`** | 1 | `./mvnw -B verify -Pintegration-test -Dtest='!*' -Dsurefire.failIfNoSpecifiedTests=false`: `12` | `12` min | **`15`** | `3` min |
| **`frontend-web`** | 1 | `npm ci`: `3` · `npm run lint`: `1` · `npm test`: `3` · `npm run build`: `2` | `9` min | **`12`** | `3` min |
| **`landing-page`** | 1 | `npm ci`: `3` · `npm run lint`: `1` · `npm test`: `3` · `npm run build`: `2` | `9` min | **`12`** | `3` min |
| **`security-audit`** | 1 | `./aureus-scripts/run-security-audit.sh --ci --audit-level=high ...`: `16` | `16` min | **`20`** | `4` min |
| **`e2e-playwright`** | 2 | `npm ci`: `2` · `npx playwright install chromium webkit` (miss): `3` · `npx playwright install-deps chromium webkit`: `2` · `docker compose up -d --build --wait --wait-timeout 240`: `10` · `npm run test:ci`: `10` | `27` min | **`32`** | `5` min |
| **`ci-gate`** (`CI Gate`) | Final | Avaliação conclusiva + prova anti-skip: `2` | `2` min | **`5`** | `3` min |

- **`--wait-timeout` do Docker Compose (`e2e-playwright`):** **`240`** segundos (`4` minutos), estritamente abaixo do step `timeout-minutes: 10` (reservando até `6` min para os builds multi-stage de backend + Nginx E2E e até `4` min para `postgres`, `mock-oidc`, `backend` `/actuator/health` e gateway `nginx` atingirem `service_healthy`).

### 3.2 Tabela de Timeouts — `.github/workflows/ci-cache-warm.yml`

| Job | Gatilho | Steps Pesados e `timeout-minutes` | Soma Steps | Job `timeout-minutes` | Margem |
| :--- | :--- | :--- | :-: | :-: | :-: |
| **`warm-maven-base`** | `push` (`main`) / `workflow_dispatch` | Resolução consolidada Maven (`default` + `integration-test` + `security-audit`): `10` | `10` min | **`14`** | `4` min |
| **`warm-npm`** *(matriz 1 lockfile/job)* | `push` (`main`) / `workflow_dispatch` | `npm ci`: `4` | `4` min | **`8`** | `4` min |
| **`warm-playwright`** *(Story `12.2`)* | `push` (`main`) / `workflow_dispatch` | `npm ci`: `2` · `npx playwright install chromium webkit` (miss): `4` | `6` min | **`10`** | `4` min |
| **`warm-owasp-nvd`** | `schedule` (`17 6 * * *`) / `workflow_dispatch` | `./mvnw -B -Psecurity-audit org.owasp:dependency-check-maven:update-only ...`: `15` | `15` min | **`19`** | `4` min |

### 3.3 Política Uniforme de Artefatos de Falha (`actions/upload-artifact@v7`)

Todos os passos de upload em `ci-pr-gate.yml` rodam exclusivamente em **`if: failure()`**, fixam **`retention-days: 7`** e **`if-no-files-found: warn`** (registra diagnóstico no log sem falhar o passo caso uma quebra precoce anteceda a geração do relatório):

| Job | Nome do Artefato | Caminhos Publicados |
| :--- | :--- | :--- |
| **`backend-unit`** | `backend-unit-surefire-reports` | `aureus-backend-api/target/surefire-reports/` |
| **`backend-it`** | `backend-it-failsafe-reports` | `aureus-backend-api/target/failsafe-reports/` |
| **`security-audit`** | `security-audit-owasp-reports` | `aureus-backend-api/target/dependency-check-report.html` e `aureus-backend-api/target/dependency-check-report.json` |
| **`e2e-playwright`** | `e2e-playwright-diagnostics` | `aureus-e2e/playwright-report/` e `aureus-e2e/test-results/` (incluindo `results.xml`, traces, screenshots, vídeos e `docker-compose.log`) |

---

## 4. Estratégia de Caches Segregados e Aquecimento Diário (Deferred 2)

| Ecossistema / Escopo | Ação & Caminho | `key` Exata | `restore-keys` | Regras de Salvamento / Guardas |
| :--- | :--- | :--- | :--- | :--- |
| **Maven (PR Gate: `backend-unit`, `backend-it`, `security-audit`)** | `actions/cache@v6` em `~/.m2/repository` (**sem** `cache: 'maven'` no `setup-java@v6`) | `maven-${{ runner.os }}-<job-id>-${{ hashFiles('aureus-backend-api/pom.xml') }}` | `maven-${{ runner.os }}-<job-id>-`<br>`maven-${{ runner.os }}-base-`<br>`maven-${{ runner.os }}-` | Segregado por `<job-id>` eliminando colisão 3-way na Onda 1. |
| **Maven Base (`ci-cache-warm.yml`: `warm-maven-base`)** | `actions/cache@v6` em `~/.m2/repository` | `maven-${{ runner.os }}-base-${{ hashFiles('aureus-backend-api/pom.xml') }}` | `maven-${{ runner.os }}-base-` | Popula dependências e plugins de default + `-Pintegration-test` + `-Psecurity-audit` em `refs/heads/main` (ex.: `dependency:go-offline` + `test-compile` / `dependency:resolve-plugins` com ambos perfis). |
| **Maven Somente Leitura (`ci-cache-warm.yml`: `warm-owasp-nvd`)** | `actions/cache/restore@v6` em `~/.m2/repository` | `maven-${{ runner.os }}-base-${{ hashFiles('aureus-backend-api/pom.xml') }}` | `maven-${{ runner.os }}-base-` | **Proibido** salvar cache Maven neste job (evita sobrescrever o cache consolidado com um subconjunto parcial). |
| **npm (`frontend-web`, `landing-page`, `e2e-playwright` e `warm-npm`)** | `actions/setup-node@v7` (`node-version: '24'`, `cache: 'npm'`, `cache-dependency-path` único do pacote) | Gerenciada por `setup-node@v7` sobre o lockfile do pacote | Gerenciada por `setup-node@v7` | Sempre `npm ci` (proibido `npm install`). Em `warm-npm`, cada pacote roda em entrada de matriz própria (1 lockfile por job). No `security-audit`, `setup-node@v7` **não** ativa `cache: 'npm'`. |
| **Playwright (`e2e-playwright` e `warm-playwright`, Story `12.2`)** | `actions/cache/restore@v6` + `actions/cache/save@v6` em `~/.cache/ms-playwright` | `playwright-${{ runner.os }}-${{ steps.pw-ver.outputs.version }}` *(versão exata extraída de `aureus-e2e/node_modules/@playwright/test/package.json` após `npm ci`)* | **Nenhum** *(proibido `restore-keys` genérico)* | Em miss: executa `npx playwright install chromium webkit` e imediatamente `actions/cache/save@v6` (salvando antes de rodar testes). Em `e2e-playwright`, `npx playwright install-deps chromium webkit` executa **sempre** (hit ou miss). |
| **OWASP NVD (`security-audit` em `ci-pr-gate.yml`)** | `actions/cache/restore@v6` + `actions/cache/save@v6` em `~/.cache/owasp-dependency-check-data` | `owasp-nvd-${{ runner.os }}-dc12.2.2-${{ steps.utc-date.outputs.date }}` *(formato `YYYY-MM-DD` UTC)* | `owasp-nvd-${{ runner.os }}-dc12.2.2-` | `save@v6` roda em `if: always() && !cancelled() && steps.nvd-cache.outputs.cache-hit != 'true' && steps.check-report.outputs.exists == 'true'`, onde `check-report` confirma que `aureus-backend-api/target/dependency-check-report.json` foi criado na execução atual (impede congelar H2 obsoleto ou corrompido). |
| **OWASP NVD (`warm-owasp-nvd` em `ci-cache-warm.yml`)** | `actions/cache/restore@v6` + `actions/cache/save@v6` em `~/.cache/owasp-dependency-check-data` | `owasp-nvd-${{ runner.os }}-dc12.2.2-${{ steps.utc-date.outputs.date }}` | `owasp-nvd-${{ runner.os }}-dc12.2.2-` | Valida `NVD_API_KEY` fail-fast, executa `mkdir -p "$HOME/.cache/owasp-dependency-check-data"` e `./mvnw -B -Psecurity-audit org.owasp:dependency-check-maven:update-only -DdataDirectory="$HOME/.cache/owasp-dependency-check-data" -DnvdValidForHours=24`; `save@v6` roda **apenas** quando `cache-hit != 'true'` e `steps.nvd-update.outcome == 'success'`. |

- **Agendamento UTC exato (Deferred 2):** `cron: '17 6 * * *'` (`06:17 UTC` / `03:17 BRT`, madrugada no Brasil). Evita a congestão do topo da hora (`:00`) no GitHub Actions e popula a chave `owasp-nvd-Linux-dc12.2.2-<YYYY-MM-DD>` antes do expediente diurno, cobrindo todos os PRs do dia com `cache-hit` exato (eventuais PRs abertos entre `00:00` e `06:16 UTC` usam o `restore-keys` do dia anterior com atualização incremental rápida). Como repositórios públicos desabilitam crons após 60 dias de inatividade, `workflow_dispatch` permanece habilitado para reaquecimento manual sob demanda.
- **Paths de `push` em `ci-cache-warm.yml`:**
  - Story `12.1`: `aureus-backend-api/pom.xml`, `aureus-frontend-web/package-lock.json`, `aureus-landing-page/package-lock.json`, `.github/workflows/ci-cache-warm.yml`.
  - Story `12.2`: adiciona `aureus-e2e/package-lock.json`.

---

## 5. Contrato da Onda 2 `e2e-playwright` e Decisão sobre Docker Buildx (Deferred 3)

- **Dependência e guarda anti-skip (`AD-22`):**
  - `needs: [changes, backend-unit, frontend-web]`
  - Expressão `if:` obrigatória:
    ```yaml
    if: >-
      always() && !cancelled() &&
      needs.changes.result == 'success' &&
      needs.changes.outputs.e2e == 'true' &&
      (needs.backend-unit.result == 'success' || needs.backend-unit.result == 'skipped') &&
      (needs.frontend-web.result == 'success' || needs.frontend-web.result == 'skipped')
    ```
  - Garante que: (1) se `backend-unit` ou `frontend-web` falhar ou for cancelado, `e2e-playwright` não gasta runner; (2) se apenas `aureus-e2e/**` ou `docker-compose.e2e.yml` mudar (ambos `skipped`), `e2e-playwright` executa normalmente; (3) não aguarda `backend-it` (paralelismo entre Testcontainers e E2E após unitários rápidos).
- **Variáveis de ambiente do job:** `E2E_PORT: '18088'` e `OIDC_PORT: '18089'` (`AD-9`, `AD-25`).
- **Decisão sobre cache de camadas Docker Buildx na V1 (Deferred 3):** **Dispensado na V1.** O job executa `docker compose -f docker-compose.e2e.yml up -d --build --wait --wait-timeout 240` diretamente sobre o Docker Engine nativo de `ubuntu-24.04`. Razões: (a) mantém comando 100% idêntico entre execução local e CI sem adicionar `docker/setup-buildx-action` nem duplicar builds em `ci-cache-warm.yml`; (b) preserva a cota de `10 GB` do GitHub Actions Cache para Maven, npm, Playwright e OWASP NVD, evitando evicção prematura dos navegadores ou da base NVD; (c) respeita a decisão de não otimizar prematuramente antes da primeira medição empírica (`test-design-epic-9.md`). **Critério objetivo de revisita:** habilitar Buildx `type=gha` somente se a medição real pós-Story `12.2` registrar tempo de build Compose `> 5 min` ou duração total de `e2e-playwright` `> 15 min`.
- **Recorte Playwright executado (`npm run test:ci` em `aureus-e2e/`, Compose-free per `AD-10`):**
  - Projetos: `Desktop Chromium` (`1280x800`) e `Mobile WebKit` (`390x844`).
  - Escopo: `P0` + `P1` (incluindo skeletons desktop/mobile `9.2-E2E-006`) + `9.2-PERF-001` + contrato iOS (`viewport-fit=cover`/`100dvh` de `9.3-EXP-001`) + os 3 smokes cirúrgicos do Modo Demonstração (`10.1-E2E-001`, `10.1-E2E-002`, `10.2-E2E-001` de `spec-epico-10/SPEC.md`).
  - Saídas obrigatórias: relatório HTML em `aureus-e2e/playwright-report/` (`open: 'never'` no CI) e JUnit XML em `aureus-e2e/test-results/results.xml`.
- **Ordem obrigatória de captura de logs e teardown:**
  1. Em `if: failure()`: `mkdir -p aureus-e2e/test-results && docker compose -f docker-compose.e2e.yml logs --no-color > aureus-e2e/test-results/docker-compose.log || true`
  2. Em `if: failure()`: `actions/upload-artifact@v7` (`e2e-playwright-diagnostics`, `retention-days: 7`, `if-no-files-found: warn`)
  3. Em `if: always()`: `docker compose -f docker-compose.e2e.yml down -v`

---

## 6. Lógica Conclusiva e Prova Anti-Burla de Skip do Job `ci-gate` (`name: CI Gate`)

- **Condição do job:** `if: always()` — **estritamente proibido** incluir `&& !cancelled()` (em GitHub Rulesets, um status check obrigatório encerrado como `skipped` conta como aprovado).
- **Nome reservado globalmente:** `name: CI Gate` não pode aparecer em nenhum outro workflow do repositório (`AD-22`, `AD-27`).
- **Dependências (`needs:`):**
  - Story `12.1`: `[changes, backend-unit, backend-it, frontend-web, landing-page, security-audit]`
  - Story `12.2`: `[changes, backend-unit, backend-it, frontend-web, landing-page, security-audit, e2e-playwright]`
- **Regras de avaliação (todas devem passar para `exit 0`; qualquer violação retorna `exit 1` com diagnóstico claro no log):**
  1. `needs.changes.result == 'success'` (se `changes` falhou ou foi cancelado → `exit 1`).
  2. Para todo job operacional listado em `needs`: `result` deve ser estritamente `'success'` ou `'skipped'` (qualquer `'failure'`, `'cancelled'` ou valor vazio/inesperado → `exit 1`).
  3. **Prova anti-burla de skip (mapeamento flag → jobs obrigatórios):**
     - Se `changes.outputs.backend == 'true'` → `backend-unit == 'success'` **e** `backend-it == 'success'`.
     - Se `changes.outputs.frontend == 'true'` → `frontend-web == 'success'`.
     - Se `changes.outputs.landing == 'true'` → `landing-page == 'success'`.
     - Se `changes.outputs.security == 'true'` → `security-audit == 'success'`.
     - *(Story `12.2`)* Se `changes.outputs.e2e == 'true'` → `e2e-playwright == 'success'`.
  4. Se todas as flags de `changes` forem `'false'` (ex.: PR `planning/*` ou docs-only) e nenhum job operacional falhou/foi cancelado → imprime resumo `"Nenhuma validação pesada aplicável ao diff (PR docs/planning). CI Gate aprovado."` e encerra com `exit 0`.
