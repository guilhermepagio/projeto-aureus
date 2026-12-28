# Auditoria de Segurança, Saneamento de Lockfiles, Ruleset e Governança Documental

Companion normativo de [SPEC.md](SPEC.md) (`CAP-3`, `CAP-6`). Fecha os itens `Deferred` 4, 5 e 6 de `ARCHITECTURE-SPINE.md` (`AD-26`, `AD-27`): migração do `pom.xml`, contrato completo de CLI/precedência/fail-closed de `aureus-scripts/run-security-audit.sh`, critério de saneamento prévio de vulnerabilidades `high`/`critical`, verificação reproduzível via `gh api` do GitHub Ruleset (`CI Gate`, `integration_id: 15368`) e escopo exato de atualização documental de fechamento.

---

## 1. Migração de `aureus-backend-api/pom.xml` (Perfil `security-audit`, Story `12.1`)

- Substituir `<nvdApiKey>${env.NVD_API_KEY}</nvdApiKey>` por:
  ```xml
  <nvdApiKeyEnvironmentVariable>NVD_API_KEY</nvdApiKeyEnvironmentVariable>
  ```
- **Justificativa (`AD-26`):** elimina a exposição da chave em logs de debug do Maven (`GHSA-qqhq-8r2c-c3f5`) e corrige o envio literal da string `${env.NVD_API_KEY}` quando a variável de ambiente não está definida em execuções locais.
- **Preservar inalterados:** versão do plugin `org.owasp:dependency-check-maven` (`12.2.2`), `<failBuildOnCVSS>0</failBuildOnCVSS>`, `<formats>` (`HTML` e `JSON`) e `<suppressionFile>${project.basedir}/dependency-check-suppressions.xml</suppressionFile>`.
- **Política de supressões (`dependency-check-suppressions.xml`):** admitidas apenas para falsos positivos comprovados (ex.: `CVE-2022-31691` em `spring-boot-devtools`), sempre contendo `<notes>` com justificativa técnica e URL de referência oficial; vulnerabilidades reais devem ser corrigidas atualizando a dependência ou o `spring-boot-starter-parent`.

---

## 2. Contrato Completo de `aureus-scripts/run-security-audit.sh` (Deferred 4, Story `12.1`)

- **Permissão no Git:** obrigatório alterar do estado brownfield atual (`100644`) para **`100755`** (`chmod +x` + `git update-index --chmod=+x aureus-scripts/run-security-audit.sh`).
- **Pacotes auditados:** os **3 pacotes entregáveis** do monorepo:
  1. `aureus-frontend-web/` (`npm audit` direto sobre `package-lock.json`, sem exigir `node_modules`/`npm ci`)
  2. `aureus-landing-page/` (`npm audit` direto sobre `package-lock.json`, sem exigir `node_modules`/`npm ci`)
  3. `aureus-backend-api/` (`./mvnw -B -Psecurity-audit org.owasp:dependency-check-maven:check`)
  - **`aureus-e2e/` permanece explicitamente excluído** (`AD-10`, `AD-26`).

### 2.1 Tabela de Flags CLI

| Flag | Categoria | Efeito Exato | Validação / Observações |
| :--- | :--- | :--- | :--- |
| `-b`, `--backend-only` | Exclusiva | Habilita apenas backend (`BACKEND=true`, `FRONTEND=false`, `LANDING=false`) | Conflita se combinada com `-f`/`-l`. |
| `-f`, `--frontend-only` | Exclusiva | Habilita apenas frontend web (`FRONTEND=true`, `BACKEND=false`, `LANDING=false`) | Conflita se combinada com `-b`/`-l`. |
| `-l`, `--landing-only` | Exclusiva | Habilita apenas landing page (`LANDING=true`, `BACKEND=false`, `FRONTEND=false`) | Conflita se combinada com `-b`/`-f`. |
| `--skip-backend` | Aditiva | Define `AUDIT_BACKEND=false` | Espelha convenção de `run-unit-tests.sh` (`AD-12`). |
| `--skip-frontend` | Aditiva | Define `AUDIT_FRONTEND=false` | Espelha convenção de `run-unit-tests.sh` (`AD-12`). |
| `--skip-landing` | Aditiva | Define `AUDIT_LANDING=false` | Espelha convenção de `run-unit-tests.sh` (`AD-12`). |
| `--audit-level=<lvl>` *(ou `--audit-level <lvl>`)* | Parâmetro npm | Passa `--audit-level=<lvl>` ao `npm audit` | Valores válidos: `info`, `low`, `moderate`, `high`, `critical`. Ausente → `npm audit` sem filtro (todas as severidades no uso local). Valor inválido/ausente → erro no `stderr` + `exit 1`. |
| `--data-dir=<dir>` *(ou `--data-dir <dir>`)* | Parâmetro OWASP | Executa `mkdir -p "<dir>"` antes do Maven e adiciona `-DdataDirectory=<dir>` | Valor vazio → erro no `stderr` + `exit 1`. |
| `--nvd-valid-hours=<h>` *(ou `--nvd-valid-hours <h>`)* | Parâmetro OWASP | Adiciona `-DnvdValidForHours=<h>` ao `./mvnw` | Inteiro não-negativo (`^[0-9]+$`). Valor inválido/ausente → erro no `stderr` + `exit 1`. |
| `--skip-update` | Modo local OWASP | Adiciona `-DautoUpdate=false`; adiciona `-DnvdValidForHours=720` **apenas** se `--nvd-valid-hours` não foi informado | **Proibido em modo CI** (`--ci` ou `CI=true`) → erro imediato no `stderr` + `exit 1`. |
| `--ci` | Modo execução | Ativa `CI_MODE=true` (fail-closed) | Também ativado automaticamente quando variável de ambiente `CI=true` (exato). |
| `-h`, `--help` | Ajuda | Imprime menu completo no `stdout` e encerra com `exit 0` | Documenta os 3 pacotes, exclusão de `aureus-e2e/`, todas as flags, precedência CI vs local, `NVD_API_KEY`, `CI`, `NO_COLOR` e exemplos. |

### 2.2 Regras de Precedência e Combinações Inválidas

1. **Conflito de exclusivas (`-b -f`, `-f -l`, `-b -l`):** rejeitar imediatamente com erro explícito no `stderr` e `exit 1` (nunca sobrescrever silenciosamente).
2. **Combinação exclusiva + `--skip-*`:** processada em ordem; se o resultado final deixar `AUDIT_BACKEND=false && AUDIT_FRONTEND=false && AUDIT_LANDING=false`, encerrar com erro explícito no `stderr` e `exit 1` (também cobre `--skip-backend --skip-frontend --skip-landing`).
3. **`--skip-update` em modo CI (`--ci` ou `CI=true`):** rejeitar imediatamente com erro no `stderr` (`Erro: '--skip-update' não é permitido em modo CI (--ci ou CI=true).`) e `exit 1`.
4. **`--skip-update` + `--nvd-valid-hours=<h>` (modo local):** permitido; o script monta `-DautoUpdate=false` e um único `-DnvdValidForHours=<h>` (sem duplicar a propriedade Maven).
5. **Flag desconhecida:** erro explícito no `stderr`, impressão da ajuda no `stderr` e `exit 1`.

### 2.3 Pré-Checagem Fail-Closed (`--ci` / `CI=true`) vs Modo Local

Todas as verificações abaixo executam **antes de auditar o primeiro pacote**:

| Verificação | Modo CI (`--ci` ou `CI=true`) — Fail-Closed | Modo Local (`CI_MODE=false`) |
| :--- | :--- | :--- |
| **`NVD_API_KEY` ausente/vazia (quando `AUDIT_BACKEND=true`)** | **Falha imediata (`exit 1`) antes de rodar qualquer pacote**, com diagnóstico citando o secret `NVD_API_KEY` e a limitação intencional em PRs de fork. | Aviso informativo amarelo sobre rate-limit da NIST e URL gratuita (`https://nvd.nist.gov/developers/request-an-api-key`); segue execução. |
| **Ferramentas (`npm` se frontend/landing ativo; `java` se backend ativo)** | Ausência → erro no `stderr` + `exit 1`. *(Auto-detecção JDK Windows/WSL só roda fora de `--ci`.)* | Auto-detecção JDK 21 Windows/WSL preservada; ausência de ferramenta necessária → erro no `stderr` + `exit 1`. |
| **Diretório de pacote habilitado ausente** | Qualquer diretório ausente (`aureus-frontend-web/`, `aureus-landing-page/`, `aureus-backend-api/`) → erro no `stderr` + `exit 1`. | Aviso amarelo + skip gracioso do pacote ausente (especialmente `aureus-landing-page/` antes da sua criação); se **nenhum** pacote habilitado existir em disco → erro + `exit 1`. |
| **Manifesto obrigatório ausente** (`package-lock.json` em frontend/landing; `pom.xml` e `mvnw` executável no backend) | Ausência → erro no `stderr` + `exit 1`. | Ausência em diretório existente → erro no `stderr` + `exit 1`. |

### 2.4 Acumulação de Falhas (`AUDIT_FAILED`), Logs e Saída

- Executa todos os pacotes habilitados numa **única passagem** (ordem: Frontend Web → Landing Page → Backend API), exibindo contador dinâmico `[k/N]` baseado no total de pacotes ativos.
- Mantém `AUDIT_FAILED=false` e array `FAILED_PACKAGES=()`: se `npm audit` ou `./mvnw` retornar código não-zero, marca `AUDIT_FAILED=true`, registra o pacote em `FAILED_PACKAGES`, imprime dica acionável (`npm audit fix` ou caminho `aureus-backend-api/target/dependency-check-report.html`) e **continua para os demais pacotes habilitados** (nunca mascarando erro de `npm audit` quando o backend também executa).
- **Segurança de logs:** proibido imprimir o valor de `NVD_API_KEY` em `stdout`/`stderr`; cores ANSI desabilitadas automaticamente quando não-TTY ou `NO_COLOR` estiver definido (logs limpos no GitHub Actions).
- **Encerramento:** se `AUDIT_FAILED=true`, imprime resumo consolidado listando todos os pacotes reprovados e retorna **`exit 1`**; caso contrário, imprime banner de sucesso e retorna **`exit 0`**.

### 2.5 Matriz de Validação do Script (Story `12.1`)

| Caso | Comando / Cenário | Resultado Esperado |
| :-: | :--- | :--- |
| **SA-1** | `git ls-files --stage aureus-scripts/run-security-audit.sh` | Modo `100755` (executável). |
| **SA-2** | `./aureus-scripts/run-security-audit.sh --help` | `exit 0`; lista os 3 pacotes, exclusão de `aureus-e2e/` e todas as flags. |
| **SA-3** | `./aureus-scripts/run-security-audit.sh -b -f` | `exit 1` imediato no `stderr` (conflito de exclusivas). |
| **SA-4** | `./aureus-scripts/run-security-audit.sh --skip-backend --skip-frontend --skip-landing` | `exit 1` imediato no `stderr` (zero pacotes habilitados). |
| **SA-5** | `./aureus-scripts/run-security-audit.sh --ci --skip-update` e `CI=true ./aureus-scripts/run-security-audit.sh --skip-update` | `exit 1` imediato no `stderr` (`--skip-update` proibido em CI). |
| **SA-6** | `./aureus-scripts/run-security-audit.sh --audit-level=invalido` e `--nvd-valid-hours=abc` | `exit 1` imediato no `stderr`. |
| **SA-7** | `NVD_API_KEY="" ./aureus-scripts/run-security-audit.sh --ci --audit-level=high` | `exit 1` imediato **antes** de executar `npm audit` em qualquer pacote. |
| **SA-8** | `NVD_API_KEY="" ./aureus-scripts/run-security-audit.sh --ci --skip-backend --audit-level=high` | Não exige `NVD_API_KEY` (backend desabilitado); audita frontend + landing. |
| **SA-9** | Simulação de falha no `npm audit` com backend ativo | Executa todos os pacotes habilitados e encerra com `exit 1` listando o pacote falho (sem mascaramento). |
| **SA-10** | `--ci` com diretório/manifesto habilitado ausente vs modo local com landing ausente | `--ci` → `exit 1` fail-closed; local → aviso + skip gracioso da landing. |
| **SA-11** | `--data-dir="/tmp/aureus-nvd-test" --nvd-valid-hours=24` | Cria diretório via `mkdir -p` e repassa `-DdataDirectory` + `-DnvdValidForHours=24` sem duplicar propriedades. |
| **SA-12** | `./aureus-scripts/run-security-audit.sh --ci --audit-level=high --data-dir="$HOME/.cache/owasp-dependency-check-data" --nvd-valid-hours=24` *(com `NVD_API_KEY` válida e lockfiles saneados)* | `exit 0` auditando os 3 pacotes entregáveis. |

---

## 3. Critério de Saneamento Prévio de Vulnerabilidades nos Lockfiles (Deferred 5, Story `12.1`)

### 3.1 Estado Brownfield Confirmado (Inspeção de 2026-12-26)

Execução somente leitura de `npm audit --audit-level=high` em `aureus-frontend-web/` identificou **4 vulnerabilidades bloqueantes** (`3 high` e `1 critical`), todas com correção disponível via `npm audit fix`:
- `vite` (`8.2.0 - 8.2.4`) — **critical**
- `react-router` / `react-router-dom` (`7.11.0-pre.0 - 7.18.3`) — **high**
- `parse5` (`7.0.0 - 8.1.0`) — **high**
- `undici` (`7.0.0 - 7.30.0`) — **high**

*(As 3 vulnerabilidades `moderate` em `@vitest/mocker`/`vitest` estão abaixo de `--audit-level=high` e não bloqueiam o CI.)* Na Fase 2, ao iniciar a Story `12.1` após o Épico 11, `aureus-landing-page/package-lock.json` também estará presente e entra sob a mesma regra.

### 3.2 Protocolo Obrigatório de Saneamento Antes do Primeiro PR Verde

1. **Critério de aprovação:** tanto `aureus-frontend-web/package-lock.json` quanto `aureus-landing-page/package-lock.json` devem passar com **`exit 0`** em `npm audit --audit-level=high`, e `aureus-backend-api/` deve passar com `failBuildOnCVSS=0` + `dependency-check-suppressions.xml` (sem falsos positivos pendentes).
2. **Hierarquia de remediação permitida:**
   - **Nível 1 (preferencial):** executar `npm audit fix` (sem `--force`) dentro de cada pacote com vulnerabilidades `high`/`critical`, seguido de `./aureus-scripts/run-unit-tests.sh` completo verde (`lint`, `test`, `build`).
   - **Nível 2 (se dependência transitiva resistir ao fix sem breaking change):** atualizar pontualmente a versão minor/patch da dependência direta ou aplicar `overrides` cirúrgico e documentado no `package.json` do respectivo pacote com regeneração do lockfile — **proibido** `npm audit fix --force` cego com major bumps não revisados — e revalidar integralmente com `./aureus-scripts/run-unit-tests.sh`.
   - **Nível 3 (zero-day upstream sem correção lançada):** escalar ao mantenedor para decisão explícita; **proibido** reduzir `--audit-level=high` para `critical` ou desabilitar o job `security-audit` em `ci-pr-gate.yml`.
3. **Organização de commit:** isolar a atualização dos lockfiles/dependências em commit dedicado `chore(deps): atualiza dependencias vulneraveis antes do CI Gate` no início da branch da Story `12.1`, garantindo diff limpo para revisão dos workflows e scripts.

---

## 4. GitHub Ruleset Solo-Dev, Secret `NVD_API_KEY` e Verificação `gh api` (Deferred 6, Story `12.2`)

### 4.1 Pré-Requisitos no Repositório GitHub (`guilhermepagio/projeto-aureus`)

1. **Secret `NVD_API_KEY`:** cadastrado pelo mantenedor em *Settings → Secrets and variables → Actions → Repository secrets* (chave gratuita da NIST NVD; nunca versionada). Requerido antes do primeiro PR verde da Story `12.1`.
2. **Visibilidade/plano:** repositório público no GitHub Free (ou plano Pro+ caso privatizado futuramente — `AD-27`).
3. **Classic Branch Protection:** caso exista regra legada em *Branches → Branch protection rules* para `main`, remover/substituir ao ativar o Ruleset para eliminar regras duplicadas ou conflitantes.

### 4.2 Especificação do GitHub Ruleset na `main` (Ativado na Story `12.2`)

Aplicado somente **após** um PR real com Onda 1 + Onda 2 de `ci-pr-gate.yml` concluir verde (garantindo que o contexto `CI Gate` do app GitHub Actions `integration_id: 15368` exista no histórico do repositório):

- `name`: `Protect main (CI Gate)`
- `target`: `"branch"` · `enforcement`: `"active"`
- `conditions.ref_name`: `include: ["~DEFAULT_BRANCH"]` (ou `["refs/heads/main"]`), `exclude: []`
- `bypass_actors`: `[]` (**vazio — nenhum bypass silencioso** per `AD-27`)
- `rules`:
  - `{"type": "deletion"}` (proíbe deleção da `main`)
  - `{"type": "non_fast_forward"}` (proíbe `git push --force` na `main`)
  - `{"type": "pull_request", "parameters": {"required_approving_review_count": 0, "dismiss_stale_reviews_on_push": false, "require_code_owner_review": false, "require_last_push_approval": false, "required_review_thread_resolution": false}}`
  - `{"type": "required_status_checks", "parameters": {"strict_required_status_checks_policy": true, "do_not_enforce_on_create": false, "required_status_checks": [{"context": "CI Gate", "integration_id": 15368}]}}`

### 4.3 Comandos Reproduzíveis de Verificação via `gh api`

```bash
# 1. Confirmar visibilidade/branch padrão e presença do secret NVD_API_KEY (apenas nome)
gh api repos/guilhermepagio/projeto-aureus --jq '{full_name, visibility, default_branch}'
gh api repos/guilhermepagio/projeto-aureus/actions/secrets --jq '.secrets | map(.name) | index("NVD_API_KEY") != null'

# 2. Inspecionar configuração completa do Ruleset ativo na main (enforcement e bypass_actors=[])
RULESET_ID=$(gh api repos/guilhermepagio/projeto-aureus/rulesets \
  --jq '.[] | select(.target == "branch" and .enforcement == "active") | .id')
gh api "repos/guilhermepagio/projeto-aureus/rulesets/${RULESET_ID}" --jq '{
  name,
  enforcement,
  target,
  refs: .conditions.ref_name,
  bypass_actors,
  rules: (.rules | map({type, parameters}))
}'

# 3. Verificar regras efetivas consolidadas na branch main
gh api repos/guilhermepagio/projeto-aureus/rules/branches/main --jq 'map({type, parameters})'

# 4. Confirmar ausência de Classic Branch Protection conflitante (esperado HTTP 404)
gh api repos/guilhermepagio/projeto-aureus/branches/main/protection 2>&1 || true
```

**Asserções obrigatórias na saída dos comandos acima:**
- `visibility == "public"` (ou plano Pro+ confirmado) e `default_branch == "main"`;
- presença de `NVD_API_KEY` retorna `true`;
- `enforcement == "active"` e `bypass_actors == []`;
- regras efetivas em `rules/branches/main` contêm `deletion`, `non_fast_forward`, `pull_request` (`required_approving_review_count: 0`) e `required_status_checks` com `strict_required_status_checks_policy: true` e exatamente `[{"context": "CI Gate", "integration_id": 15368}]` (sem `"Any source"` nem checks individuais extras).

### 4.4 Matriz de Verificação Empírica no GitHub Actions (Stories `12.1` e `12.2`)

| Caso | Cenário Real no Repositório | Evidência Esperada |
| :-: | :--- | :--- |
| **PR-1** | PR com alteração em código entregável (Story `12.1` e depois `12.2`) | Onda 1 paralela verde; na Story `12.2`, Onda 2 `e2e-playwright` roda somente após `backend-unit` + `frontend-web` e fecha verde; `CI Gate` conclui `success`. |
| **PR-2** | PR docs-only / `planning/*` (ex.: alteração exclusiva em `.md`) | `changes` retorna todas as flags `false`; jobs operacionais ficam `skipped`; `CI Gate` conclui `success` em `< 1 min` sem deadlock no Ruleset. |
| **PR-3** | Alteração exclusiva em `aureus-landing-page/**` | Dispara apenas `landing-page` + `security-audit`; `backend-*`, `frontend-web` e `e2e-playwright` ficam `skipped`; `CI Gate` conclui `success`. |
| **PR-4** | Prova de bloqueio e upload diagnóstico em falha controlada (ou validação de regressão antes do merge) | Job falho aciona `upload-artifact@v7` (`retention-days: 7`) e, no E2E, coleta `docker-compose.log` antes de `down -v`; `CI Gate` conclui `failure` bloqueando merge no Ruleset. |
| **PR-5** | Execução de `ci-cache-warm.yml` (`push` na `main` / `workflow_dispatch`) | Aquece Maven base, npm por pacote, Playwright (Story `12.2`) e OWASP NVD (`update-only`) em `refs/heads/main`, sem atuar como check obrigatório no Ruleset. |

---

## 5. Escopo Exato de Atualização Documental de Fechamento (Deferred 6, Story `12.2`)

Executada **exclusivamente no encerramento da Story `12.2`**, após os workflows, os comandos reais e o GitHub Ruleset estarem validados em prática (construindo sobre as atualizações já feitas pelos Épicos 9 e 11 sem sobrescrevê-las):

1. **`aureus-docs/architecture/testing.md`:**
   - Adicionar seção dedicada **"Pipeline de CI Quality Gates em Pull Requests (GitHub Actions)"** documentando `.github/workflows/ci-pr-gate.yml` (2 ondas, `dorny/paths-filter@v4`, `ubuntu-24.04`, Java 21 + Node 24 LTS, orçamentos step/job e retenção de artefatos de falha de `7` dias), tabela dos 6 jobs operacionais + agregador `CI Gate`, recorte PR Gate do `e2e-playwright` (`Desktop Chromium 1280x800` + `Mobile WebKit 390x844` incluindo os 3 smokes demo), e estratégia de cache segregado + `.github/workflows/ci-cache-warm.yml` (`17 6 * * *` UTC / `03:17 BRT`).
   - Documentar a evolução de `aureus-scripts/run-security-audit.sh` (3 pacotes entregáveis excluindo `aureus-e2e/`, `--ci`, `--audit-level=high`, `--data-dir`, `--nvd-valid-hours`, `-l`/`--landing-only`, `--skip-*`, `NVD_API_KEY` fail-closed no CI vs aviso local e `<nvdApiKeyEnvironmentVariable>` no `pom.xml`) e atualizar o Guia Prático reforçando que `run-unit-tests.sh` permanece exclusivo do inner loop local.
2. **`aureus-docs/por-que-o-projeto-e-assim.md`:**
   - Adicionar seção explicando o racional das decisões do Épico 12 (`AD-22`–`AD-27`): workflow único em 2 ondas + `paths-filter` + check agregador único `CI Gate` (sem deadlock em `planning/*`/docs-only e sem desperdiçar E2E quando unitários falham); fixação de `ubuntu-24.04`, Actions Node 24 e timeouts de step abaixo do job (preservando logs/artefatos em timeout); exceção `.github/*` + `!.github/workflows/` e aquecimento em `ci-cache-warm.yml` (eliminando cache starvation entre PRs); dispensa de cache Docker Buildx na V1; auditoria completa dos 3 pacotes entregáveis com `--audit-level=high` no npm do CI, `failBuildOnCVSS=0` no backend e `NVD_API_KEY` fail-closed; e Ruleset solo-dev (`0` aprovações, `integration_id: 15368`, `strict: true`, sem bypass silencioso) separado do CD do Épico 13.
3. **`CONTRIBUTING.md`:**
   - Atualizar **"Validação local contínua (Pré-PR)"** incluindo o comando de auditoria local (`./aureus-scripts/run-security-audit.sh` e flags principais `--landing-only`, `--skip-*`, `--audit-level=high`, `--skip-update`).
   - Atualizar **"Fluxo de mudança"** descrevendo o PR Gate automático (`.github/workflows/ci-pr-gate.yml`), o GitHub Ruleset solo-dev ativo na `main` (PR obrigatório, `0` aprovações externas, check único `CI Gate` do GitHub Actions `integration_id: 15368`, branch atualizada com `main`, bloqueio de force-push/deleção, sem bypass silencioso) e o comportamento sem deadlock para PRs `planning/*`/docs-only.
   - Registrar o pré-requisito operacional do mantenedor: cadastro obrigatório do secret **`NVD_API_KEY`** em *Settings → Secrets and variables → Actions → Repository secrets* (chave gratuita NIST NVD, nunca versionada) e a política fail-closed em PRs de fork (onde secrets não são expostos ao workflow).
