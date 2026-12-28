# BMad Architecture Reviewer Gate — Rubric Walker (Épico 12)

- **Artifact reviewed:** `ARCHITECTURE-SPINE.md` (`updated: "2026-12-25"`, `status: draft`, scope Épico 12 — `AD-22`–`AD-27`, Mermaid diagram, `Design Paradigm`, `Consistency Conventions`, `Stack`, `Structural Seed`, `Capability → Architecture Map`, and `Deferred`, plus cross-consistency with `C-1`–`C-3`, `AD-1`–`AD-21`, `.memlog.md`, brownfield codebase, and Epic 9–11 specs)
- **Date:** 2026-12-25
- **Deterministic lint (`lint_spine.py`):** `ok: true` (`0` findings)
- **Verdict:** **`PASS WITH FIXES`**
- **Summary:** The core Épico 12 architecture — single `.github/workflows/ci-pr-gate.yml` on `pull_request` without trigger `paths:`, `dorny/paths-filter@v4` with least-privilege permissions (`contents: read`, `pull-requests: read`), two-wave execution gating Wave 2 E2E on fast Wave 1 checks (`backend-unit`, `frontend-web`), fail-closed `NVD_API_KEY` auditing all 3 deliverable packages, conclusive `ci-gate` (`CI Gate`) with skip anti-bypass, solo-dev GitHub Ruleset on `main`, and strict CI vs Epic 13 CD separation — is coherent and preserves all inherited constraints (`C-1`–`C-3`, `AD-1`–`AD-21`). However, forensic rubric verification uncovered **0 Critical**, **4 High**, **3 Medium**, and **3 Low** concrete gaps that should be fixed in `ARCHITECTURE-SPINE.md` before sealing `status: final` and handing off to `bmad-spec` for Épico 12.

---

## Good-Spine Checklist Scorecard

| # | Criterion | Status | Evidence Summary |
| --- | --- | --- | --- |
| 1 | Fixes every real divergence point for Stories 12.1 and 12.2 (and boundary with Epic 13) and misses none | **PASS WITH FIXES** | Core job IDs, path-filter flags, wave gating, CI-vs-CD boundary (`AD-27`), and `CI Gate` anti-skip logic are solidly pinned. Gaps: `aureus-e2e/package.json` PR Gate script ownership of Docker Compose lifecycle vs `ci-pr-gate.yml` (`H-1`), `nginx` readiness race under `docker compose up --wait` (`H-4`), and Story 12.1 vs 12.2 incremental ownership of `ci-gate` / Wave 2 (`M-2`). |
| 2 | Every `AD-22`–`AD-27` Rule is enforceable and actually prevents its stated divergence | **PASS WITH FIXES** | `AD-22` DAG/`if: always()`/anti-skip logic, `AD-24` Surefire skip (`-Dtest='!*' -Dsurefire.failIfNoSpecifiedTests=false`), and `AD-27` solo-dev Ruleset mechanics hold up under verification. Gaps: `AD-26` fail-open directory skipping contradicts fail-closed audit in `--ci` mode (`H-2`), `AD-23` omits `setup-node@v7` in `security-audit` while banning pre-installed runner Node and leaves OWASP cache key renewal uncoupled from `restore-keys` + `-DnvdValidForHours=24` (`H-3`), and `AD-27` omits `integration_id` source pinning (`M-1`). |
| 3 | Nothing left under `Deferred` for Épico 12 can let two units diverge incompatibly | **PASS WITH FIXES** | Deferring exact `timeout-minutes`, `retention-days` numbers, Buildx layer cache optimization, CLI help formatting, and closing docs is safe. However, deferring `nome exato do script npm em aureus-e2e/package.json para o recorte PR Gate (AD-25)` (L416) directly allows `aureus-e2e` (Epic 9, Story 9.3 — where the script name is also unpinned) and `ci-pr-gate.yml` (Epic 12, Story 12.2) to choose incompatible script names and Compose teardown semantics (`H-1`). |
| 4 | Ratifies rather than contradicts the brownfield codebase (`.gitignore`, `aureus-backend-api/pom.xml`, `aureus-scripts/run-security-audit.sh`, `aureus-scripts/run-unit-tests.sh`) | **PASS WITH FIXES** | Accurately ratifies `.gitignore` (`.github/` → `.github/*` + `!.github/workflows/`), `pom.xml` (`dependency-check-maven` 12.2.2, `failBuildOnCVSS=0`, `${env.NVD_API_KEY}`, `skipITs=false` profile, Surefire/Failsafe split), `mvnw` (`100755`), `run-security-audit.sh` (`100644`, npm audit masking bug), and `run-unit-tests.sh` local boundary. Gaps: brownfield `run-security-audit.sh` L124/L145 skips missing dirs with exit `0` (`H-2`), and `Deferred` L416 places root `CONTRIBUTING.md` inside `aureus-docs/` (`L-1`). |
| 5 | No new AD weakens or contradicts inherited invariants `C-1`–`C-3` or `AD-1`–`AD-21` | **PASS WITH FIXES** | Zero contradictions against `C-1`–`C-3` and `AD-1`–`AD-21` (`AD-10`, `AD-12`, `AD-15`, `AD-16`, `AD-21` are strictly respected). One stale internal spine contradiction: `Deferred` L410 still lists `E2E_PORT (ex.: 8088)` as deferred to Story 9.1 while `AD-25` L254 seals `E2E_PORT=18088` and `OIDC_PORT=18089` (`M-3`). |
| 6 | Every operational/environmental dimension owned at this altitude is decided, deferred, or an open question — with zero silent holes | **PASS WITH FIXES** | Runner OS (`ubuntu-24.04`), Node 24 Actions, permissions, concurrency, timeouts, caching, fail-closed secrets, teardown, and Ruleset are well-addressed. Silent operational holes: `security-audit` Node provisioning & OWASP cache renewal (`H-3`), `nginx` gateway healthcheck for `--wait` (`H-4`), Ruleset public-vs-private repo enforcement assumption (`M-1`), and `retention-days` omitted from `AD-24`/`AD-26` uploads (`M-3`). |
| 7 | Mermaid diagrams are valid and spine is free of rationale bloat or placeholders | **PASS WITH FIXES** | `lint_spine.py` passes with `0` findings; zero placeholders/TODOs/template comments; all 5 Mermaid blocks parse cleanly as valid Mermaid `flowchart` syntax. Minor polish: point-in-time brownfield wording (`bug atual`, `modo atual`) in `AD-26` `Prevents` (`L-2`) and unaccented label in Epic 12 Mermaid (`L-3`). |

---

## Tiered Findings

### CRITICAL Findings

None.

---

### HIGH Findings

#### H-1 — Cross-Epic Contract Gap Between `aureus-e2e/` (Épico 9) and `ci-pr-gate.yml` (Épico 12): Deferred PR Gate Script Name, Docker Lifecycle Collision, and JUnit Output Path

- **Checklist criteria:** #1 (Divergence Points), #3 (`Deferred` Allowing Incompatible Units), #2 (Rule Enforceability)
- **Location:** `ARCHITECTURE-SPINE.md` L254 (`AD-25`), L416 (`Deferred` — Épico 12)
- **Exact quotes:**
  - `AD-25` (L254): *"sobe o ambiente completo na raiz com `docker compose -f docker-compose.e2e.yml up -d --build --wait` utilizando as portas canônicas `E2E_PORT=18088` e `OIDC_PORT=18089` ... Com o stack saudável, aciona o comando dedicado de PR Gate de `aureus-e2e/package.json` (sobre `playwright.config.ts` agnóstico) ... Em caso de falha (`if: failure()`), o job captura `docker compose -f docker-compose.e2e.yml logs --no-color` **antes** do teardown e publica via `actions/upload-artifact@v7` com retenção limitada (`retention-days`) os diretórios `aureus-e2e/playwright-report/`, `aureus-e2e/test-results/` (traces, screenshots, vídeos e JUnit XML) e os logs dos containers; em qualquer desfecho (`if: always()`), executa `docker compose -f docker-compose.e2e.yml down -v`."*
  - `Deferred` (L416): *"nome exato do script npm em `aureus-e2e/package.json` para o recorte PR Gate (`AD-25`)"*
- **Why this causes incompatible divergence:**
  1. **Docker teardown collision erasing CI failure logs:** In `_bmad-output/specs/spec-epico-9/SPEC.md` (Constraint #4 & `stories.yaml` Stories `9-1`/`9-3`), local `aureus-e2e/package.json` scripts (`test`, `test:dev`) encapsulate `docker compose up --build` and `docker compose down -v`. Because `AD-25` delegates Docker Compose lifecycle to `ci-pr-gate.yml` (`up -d --build --wait` → npm script → `if: failure()` `docker compose logs` → `if: always()` `down -v`), if Story 9.3 wraps `docker compose up/down -v` in its PR Gate script (matching `test`), then on any E2E failure the script tears down containers **before** the workflow's `if: failure()` step runs `docker compose logs --no-color`, leaving empty logs — and duplicates `up --build` on startup.
  2. **Unpinned cross-epic interface in `Deferred`:** Story 9.3 (Épico 9) creates the PR Gate script in `aureus-e2e/package.json` (and `SPEC-epico-9` did not pin its name either), whereas Story 12.2 (Épico 12) invokes it in `.github/workflows/ci-pr-gate.yml`. Deferring the exact name directly lets two independently implemented epics diverge incompatibly.
  3. **Unpinned JUnit XML path & HTML reporter mode:** `AD-25` uploads `aureus-e2e/playwright-report/` and `aureus-e2e/test-results/` expecting JUnit XML inside `test-results/`, while `test-design-epic-9.md` refers to `results.xml` without binding its directory. Playwright's `junit` reporter defaults to `stdout` unless `outputFile` is set (and if configured as `./results.xml` at package root, it is silently missed by uploading only `test-results/`). Likewise, container logs must be redirected to a file inside the uploaded path.
- **Concrete fix:**
  1. Remove *"nome exato do script npm em `aureus-e2e/package.json` para o recorte PR Gate (`AD-25`)"* from `Deferred` (L416).
  2. Pin in `AD-25` (L254):
     - A canonical script name in `aureus-e2e/package.json` (e.g., `test:pr-gate` or `test:ci`) with the explicit invariant that **it executes strictly Playwright against an already-running stack and is prohibited from invoking `docker compose up` or `docker compose down`** (Compose lifecycle is owned exclusively by `ci-pr-gate.yml`);
     - `playwright.config.ts` outputs HTML report to `aureus-e2e/playwright-report/` (`open: 'never'` in CI) and JUnit XML inside `aureus-e2e/test-results/` (e.g., `aureus-e2e/test-results/results.xml`);
     - The `if: failure()` step redirects `docker compose -f docker-compose.e2e.yml logs --no-color` to a file (e.g., `aureus-e2e/test-results/docker-compose.log`) uploaded together with the reports.

---

#### H-2 — `AD-26` Fail-Open Directory Skip Contradicts Fail-Closed Full-Package Audit in `--ci` Mode (and Brownfield `run-security-audit.sh` Ratification Gap)

- **Checklist criteria:** #2 (Rule Enforceability & `Prevents`), #4 (Brownfield Codebase Ratification), #6 (Operational Security Dimension)
- **Location:** `ARCHITECTURE-SPINE.md` L260 (`AD-26`), cross-checked against brownfield `aureus-scripts/run-security-audit.sh` L120–175
- **Exact quotes:**
  - `AD-26` (L260): *"`aureus-landing-page/` (`npm audit`, com aviso gracioso caso o diretório ainda não exista)"* ... *"No job `security-audit` do GitHub Actions — acionado em todo PR de código (`AD-22`) sempre executando a **auditoria completa dos 3 pacotes entregáveis** — o script é invocado com `--ci --audit-level=high --data-dir="$HOME/.cache/owasp-dependency-check-data" --nvd-valid-hours=24`: (a) lê `NVD_API_KEY` ... em política **fail-closed** — em modo CI, se `NVD_API_KEY` estiver vazia ..., encerra imediatamente com `exit 1` e diagnóstico claro antes de invocar o Maven; ... (c) executa `npm audit --audit-level=high` diretamente sobre o `package-lock.json` de `aureus-frontend-web/` e `aureus-landing-page/` sem exigir `npm ci` prévio (falhando se `package-lock.json` estiver ausente ...)"*
  - Brownfield `aureus-scripts/run-security-audit.sh` L124–126 & L145–147: `if [ ! -d "${FRONTEND_DIR}" ]; then echo -e "... Pulando auditoria frontend.";` and `if [ ! -d "${BACKEND_DIR}" ]; then echo -e "... Pulando auditoria backend.";` (exiting `0`).
- **Why this weakens enforcement:**
  1. **Fail-open bypass in `--ci` mode:** Retaining graceful warning-and-skip for a missing `aureus-landing-page/` (and the existing brownfield graceful skip for missing `aureus-backend-api/` and `aureus-frontend-web/`) creates an asymmetric fail-open hole in CI: deleting or misnaming a deliverable directory silently passes `security-audit` with exit `0`, even though a missing `package-lock.json` inside that directory fails closed. Since Épico 12 executes in Phase 2 after Épicos 8–11 are on `main`, all 3 deliverable directories exist in CI.
  2. **Ambiguous `NVD_API_KEY` check timing & interaction with `--skip-backend`:** Brownfield `run-security-audit.sh` runs Frontend (`npm audit`, L120) *before* Backend (L142). Saying *"antes de invocar o Maven"* allows an implementation that runs both `npm audit` calls against the remote npm registry before failing on missing `NVD_API_KEY` (wasting CI time on unprivileged fork PRs), and leaves unspecified that `--ci` requires `NVD_API_KEY` only when backend auditing is enabled (not under `--ci --frontend-only` / `--ci --skip-backend`).
- **Concrete fix:** Update `AD-26` (L260) to state explicitly:
  1. Graceful warning-and-skip when `aureus-landing-page/` (or another enabled directory) does not exist applies **only in local (non-`--ci`) mode**; in **`--ci` mode**, every enabled deliverable package directory (`aureus-backend-api/`, `aureus-frontend-web/`, `aureus-landing-page/`) and its required manifest (`pom.xml`/`mvnw`, `package-lock.json`) MUST exist, failing closed with `exit 1` if absent.
  2. In `--ci` mode with backend auditing enabled, `NVD_API_KEY` validation executes **fail-fast at script startup before running any package audit** (skipped only when backend auditing is disabled via `--skip-backend`/`-f`/`-l`).
  3. Clarify that legacy exclusive flags (`-b`/`--backend-only`, `-f`/`--frontend-only`) and new `-l`/`--landing-only` each disable the other two packages.

---

#### H-3 — `AD-23` Internal Contradiction on `security-audit` Node Provisioning and OWASP H2 Cache Renewal/Immutability Gap

- **Checklist criteria:** #2 (Rule Enforceability), #6 (Operational/Environmental Dimension — Runtime & Caching)
- **Location:** `ARCHITECTURE-SPINE.md` L243 (`AD-23`)
- **Exact quotes:**
  - `AD-23` (L243): *"Todas as Actions utilizam major versions compatíveis com Node 24: `actions/checkout@v7`, `actions/setup-java@v6` (`distribution: 'temurin'`, `java-version: '21'`), `actions/setup-node@v7` (`node-version: '24'`), `actions/cache@v6`, `actions/upload-artifact@v7` e `dorny/paths-filter@v4`; é proibido depender de Java/Node pré-instalados na imagem base do runner. A estratégia de cache segrega cada ecossistema sem introduzir npm workspaces na raiz (`AD-12`): (1) **Maven** (`backend-unit`, `backend-it`, `security-audit`) usa `actions/setup-java@v6` com `cache: 'maven'` e `cache-dependency-path: aureus-backend-api/pom.xml`; (2) **npm por pacote** (`frontend-web`, `landing-page`, `e2e-playwright`) usa `actions/setup-node@v7` com `cache: 'npm'` e `cache-dependency-path` apontando exclusivamente para o `package-lock.json` do respectivo pacote, instalando sempre via `npm ci` (proibido `npm install`); ... (4) **Base NVD do OWASP** (`security-audit`) reside em diretório dedicado **fora** de `~/.m2/repository` (`~/.cache/owasp-dependency-check-data`, injetado via `-DdataDirectory` para nunca inflar nem conflitar com o cache Maven do `setup-java`), cacheado via `actions/cache@v6` com chave versionada pela versão do `dependency-check-maven` e janela temporal de renovação, pareado a `-DnvdValidForHours=24`."*
- **Why this causes failure/divergence:**
  1. **Direct internal contradiction on `security-audit` Node runtime:** `security-audit` runs `npm audit` on `aureus-frontend-web/` and `aureus-landing-page/` (`AD-26`) without `npm ci`, yet `AD-23` omits `security-audit` from `actions/setup-node@v7`. Following item (2) literally leaves `security-audit` relying on pre-installed runner Node/npm (violating `AD-23`'s own ban) or misapplying `cache: 'npm'` to one of two packages when `npm ci` is never executed.
  2. **OWASP H2 cache immutability & cold rebuild trap:** GitHub Actions cache entries are immutable on exact key hit. Two failure modes remain open: (a) if the temporal key window is coarser than `24h` (e.g., weekly) while `-DnvdValidForHours=24`, days 2–7 get an exact hit that **never saves** the updated H2 database back to cache, forcing repeated delta updates on every PR; (b) omitting a plugin-version-scoped `restore-keys` prefix causes every temporal window rotation to cold-miss and rebuild the entire NVD H2 database from scratch (hundreds of API requests, several minutes, higher rate-limit risk) instead of restoring the previous day's H2 DB and syncing only the incremental delta.
- **Concrete fix:** Amend `AD-23` (L243):
  1. Explicitly state that `security-audit` provisions **`actions/setup-node@v7` (`node-version: '24'`, sem `cache: 'npm'`)** alongside `actions/setup-java@v6` (`cache: 'maven'`).
  2. In item (4), align the OWASP cache key granularity to the `24h` window (daily UTC date `YYYY-MM-DD`, e.g., `${{ runner.os }}-owasp-dc-12.2.2-<YYYY-MM-DD>`) paired with a **plugin-version-scoped `restore-keys` prefix** (`${{ runner.os }}-owasp-dc-12.2.2-`) so daily rotations restore the previous H2 DB for fast incremental delta sync while remaining safe across `dependency-check-maven` upgrades.

---

#### H-4 — `AD-25` `docker compose up -d --build --wait` Startup Race on Nginx Gateway Missing `healthcheck` / `depends_on: backend (service_healthy)`

- **Checklist criteria:** #1 (Epic 9 ↔ Epic 12 Interface), #5 (Consistency with `AD-9` and `C-3`), #6 (Operational Readiness)
- **Location:** `ARCHITECTURE-SPINE.md` L254 (`AD-25`) and L105 (`AD-9`)
- **Exact quotes:**
  - `AD-25` (L254): *"sobe o ambiente completo na raiz com `docker compose -f docker-compose.e2e.yml up -d --build --wait` utilizando as portas canônicas `E2E_PORT=18088` e `OIDC_PORT=18089` (respeitando `C-3`, `AD-8`, `AD-9` e healthchecks em `postgres`, `mock-oidc` e `/actuator/health`). Com o stack saudável, aciona o comando dedicado de PR Gate..."*
  - `AD-9` (L105): *"O `docker-compose.e2e.yml` exige `healthcheck` sem assumir `curl` (compatível com a imagem `mock-oauth2-server` em `GET /isalive`, ex.: `wget`) e `depends_on: condition: service_healthy` em `postgres` e `mock-oidc` antes da subida do backend."*
- **Why this causes CI flakiness/failure:**
  - `docker compose up --wait` only waits for `healthy` on containers that define a `healthcheck`; containers without a `healthcheck` satisfy `--wait` the instant their state becomes `running`.
  - Neither `AD-9` nor `AD-25` requires the `nginx` gateway service in `docker-compose.e2e.yml` to declare `depends_on: backend: condition: service_healthy` or its own `healthcheck`. Consequently: (a) Nginx can boot before `backend` is resolvable in Docker DNS (`host not found in upstream "backend"`), and (b) `--wait` can exit while `/docker-entrypoint.d/20-envsubst-on-templates.sh` is still templating `default.conf` before Nginx binds `E2E_PORT`, causing the first Playwright navigation to hit `ECONNREFUSED` or `502`.
- **Concrete fix:** Add to `AD-25` (and cross-reference/amend `AD-9` in place without renumbering) that the E2E `nginx` gateway service declares `depends_on: backend: condition: service_healthy` plus its own non-`curl` `healthcheck` (e.g., `wget` probing `http://127.0.0.1/` on the gateway) so `docker compose -f docker-compose.e2e.yml up -d --build --wait` guarantees full ingress readiness at `http://localhost:18088` before Playwright executes.

---

### MEDIUM Findings

#### M-1 — `AD-27` GitHub Ruleset Hardening: Missing `integration_id` Source Pinning and Unstated Public-vs-Private Repo Enforcement Constraint

- **Checklist criteria:** #2 (Rule Enforceability), #6 (Operational/Governance Dimension)
- **Location:** `ARCHITECTURE-SPINE.md` L266 (`AD-27`), L329 (`Envelope Operacional`)
- **Exact quote:**
  - `AD-27` (L266): *"(2) exatamente **um único status check obrigatório** — **`CI Gate`** (proveniente do job `ci-gate` em GitHub Actions — `AD-22`) — com **`strict_required_status_checks_policy: true`** (exigindo branch atualizada com o topo da `main` antes do merge); ... A Story 12.2 registra a verificação reproduzível da regra aplicada e o contrato de governança em `aureus-docs/`."*
- **Why this matters:**
  1. **Anti-spoofing source binding:** In GitHub Rulesets (`required_status_checks`), leaving the check source as `"Any source"` (omitting `integration_id` for the GitHub Actions App, `15368`) allows any Commit Status API writer to forge a passing `CI Gate` check. Explicitly requiring source-app binding to GitHub Actions ensures Story 12.2's `gh api` verification checks both `context: "CI Gate"` and its GitHub Actions `integration_id`.
  2. **Plan/visibility constraint:** `_bmad-output/test-artifacts/test-design-epic-9.md` (L306) explicitly anticipates potential future private-repo usage (*"pensando em eventual uso futuro de repositório privado (além do modo público gratuito atual)"*). On GitHub Free, Rulesets / branch protection are enforced on **public** repos but disabled on personal **private** repos without GitHub Pro+. Recording this operational boundary avoids a silent governance failure if visibility ever changes.
- **Concrete fix:** Update `AD-27` (L266) item (2) to require pinning the `CI Gate` check source strictly to **GitHub Actions** (`integration_id` do app GitHub Actions, proibido `"Any source"`), and add a single-clause operational note that Ruleset enforcement on `main` assumes public repository visibility (or GitHub Pro+ if ever privatized).

---

#### M-2 — Story 12.1 vs Story 12.2 Incremental Ownership Ambiguity for `ci-gate` and Wave 2 in `Capability → Architecture Map`

- **Checklist criteria:** #1 (Divergence Points Between Stories 12.1 and 12.2)
- **Location:** `ARCHITECTURE-SPINE.md` L404–405 (`Capability → Architecture Map`)
- **Exact quotes:**
  - L404: `| CI Quality Gates em PR: workflow em 2 ondas, filtro de caminhos, cache, validação Backend/Frontend/Landing e auditoria completa de segurança (FR62, Story 12.1) | .gitignore, .github/workflows/ci-pr-gate.yml, aureus-scripts/run-security-audit.sh | AD-12, AD-15, AD-22, AD-23, AD-24, AD-26 |`
  - L405: `| CI Quality Gates em PR: gate E2E Playwright com artefatos de falha, check agregador CI Gate e GitHub Ruleset na main (FR62, Story 12.2) | .github/workflows/ci-pr-gate.yml, aureus-e2e/, GitHub Ruleset (main), aureus-docs/ | C-3, AD-8–AD-11, AD-21, AD-22, AD-23, AD-25, AD-27 |`
- **Why this matters:** Row 12.1 states *"workflow em 2 ondas"* even though Wave 2 (`e2e-playwright`) and the `ci-gate` aggregator (`CI Gate`) are both mapped solely to Row 12.2. Downstream `bmad-spec` for Épico 12 could split `ci-gate` ambiguously (either shipping Story 12.1 without a conclusive aggregator or creating conflicting `needs` lists between Stories 12.1 and 12.2).
- **Concrete fix:** Clarify the clean incremental boundary across L404–405:
  - **Story 12.1:** `.gitignore`, `run-security-audit.sh` evolution, and `.github/workflows/ci-pr-gate.yml` with `changes` (all 5 flags), the 5 Wave-1 jobs, and `ci-gate` (`CI Gate`) aggregating Wave 1;
  - **Story 12.2:** adds Wave 2 (`e2e-playwright` + failure artifacts), wires `e2e-playwright` into `ci-gate`'s `needs` and anti-skip validation, configures/verifies the `main` GitHub Ruleset, and updates `aureus-docs/` + root `CONTRIBUTING.md`.

---

#### M-3 — Non-Uniform `retention-days` Mandate Across Artifact Uploads (`AD-24`, `AD-25`, `AD-26`) and Stale `E2E_PORT` (`8088`) in `Deferred`

- **Checklist criteria:** #5 (Internal Spine Consistency), #6 (Operational Artifact Storage)
- **Location:** `ARCHITECTURE-SPINE.md` L243 (`AD-23`), L248 (`AD-24`), L254 (`AD-25`), L260 (`AD-26`), L409–410 (`Deferred`)
- **Exact quotes:**
  - `AD-24` (L248): *"publicam respectivamente `aureus-backend-api/target/surefire-reports/` e `aureus-backend-api/target/failsafe-reports/` via `actions/upload-artifact@v7`"* (no `retention-days` mandate).
  - `AD-26` (L260): *"publica `aureus-backend-api/target/dependency-check-report.html` e `aureus-backend-api/target/dependency-check-report.json` via `actions/upload-artifact@v7`"* (no `retention-days` mandate).
  - `AD-25` (L254): *"publica via `actions/upload-artifact@v7` com retenção limitada (`retention-days`)"* (only here!).
  - `Deferred` (L410): *"valores numéricos default de `E2E_PORT` (ex.: `8088`) e `OIDC_PORT`, script npm em `aureus-e2e/package.json` e política de limpeza local ficam na especificação/implementação da Story 9.1"* — contradicts `AD-25` (L254): *"portas canônicas `E2E_PORT=18088` e `OIDC_PORT=18089`"*.
- **Why this matters:**
  1. Omitting `retention-days` in `AD-24` and `AD-26` defaults GitHub Actions artifacts to **90 days**, undermining storage hygiene on Surefire/Failsafe and OWASP HTML/JSON reports; additionally, if `security-audit` fails before Maven runs (e.g., missing `NVD_API_KEY` or `npm audit` failure), `dependency-check-report.*` does not exist yet, so `if-no-files-found: warn` (or `ignore`) should be the uniform upload contract.
  2. Leaving `ex.: 8088` in `Deferred` L410 contradicts the canonical `18088`/`18089` ports sealed in `AD-25`, `test-design-epic-9.md`, and `SPEC-epico-9`.
- **Concrete fix:**
  1. Add a single global invariant to `AD-23` requiring explicit bounded `retention-days` (and `if-no-files-found: warn`/`ignore`) on **every** `actions/upload-artifact@v7` call across `ci-pr-gate.yml`.
  2. Update `Deferred` L409–410 to record that Epic 9 viewports/fixtures and canonical ports (`E2E_PORT=18088`, `OIDC_PORT=18089`) were closed in `test-design-epic-9.md` and `_bmad-output/specs/spec-epico-9/` (matching the past-tense closure style of L412–413 for Epics 10 and 11).

---

### LOW Findings

#### L-1 — Incorrect Path Attribution for `CONTRIBUTING.md` in `Deferred` (L416)

- **Checklist criteria:** #4 (Brownfield Accuracy)
- **Location:** `ARCHITECTURE-SPINE.md` L416 (`Deferred` — Épico 12)
- **Exact quote:** *"e atualização documental de fechamento em `aureus-docs/` (`testing.md`, `por-que-o-projeto-e-assim.md` e `CONTRIBUTING.md`)"*
- **Evidence:** `CONTRIBUTING.md` lives at the repository root (`projeto-aureus/CONTRIBUTING.md`), while `testing.md` lives at `aureus-docs/architecture/testing.md`.
- **Concrete fix:** Rewrite as *"em `aureus-docs/architecture/testing.md`, `aureus-docs/por-que-o-projeto-e-assim.md` e `CONTRIBUTING.md` na raiz"* (and reflect `CONTRIBUTING.md` in `Capability → Architecture Map` L405 `Lives in`).

---

#### L-2 — Ephemeral Brownfield Diagnosis & Minor Historical Rationale in `AD-26` / `AD-23` / `Stack`

- **Checklist criteria:** #7 (Free of Rationale Bloat / Timeless Build-Substrate Style)
- **Location:** `ARCHITECTURE-SPINE.md` L241 (`AD-23`), L259 (`AD-26`), L298 (`Stack`)
- **Exact quotes:**
  - `AD-26` `Prevents` (L259): *"Mascaramento silencioso de falha do `npm audit` quando a auditoria backend também executa (bug atual no script); ... erro de permissão ao invocar o script diretamente no Linux/CI (modo atual `100644` no Git);"*
  - `AD-23` `Prevents` (L241): *"(efetivada em setembro/2026)"*; *"(migrado para `ubuntu-26.04` com Java 25 padrão no fim de 2026)"*
- **Why this matters:** Point-in-time diagnoses (*"bug atual"*, *"modo atual `100644`"*) become stale the moment Story 12.1 is implemented (that brownfield scan is already recorded in `.memlog.md` L71–72).
- **Concrete fix:** Phrase `AD-26` `Prevents` as timeless failure modes (*"mascaramento silencioso de falha do `npm audit` quando a auditoria backend também executa; ... ausência de bit executável (`100755`) impedindo invocação direta no Linux/CI"*) and optionally trim date commentary from `AD-23` / `Stack`.

---

#### L-3 — Minor Accent & Fast-Path Polish in Epic 12 Mermaid Diagram (L221, L228)

- **Checklist criteria:** #7 (Mermaid Diagram Quality)
- **Location:** `ARCHITECTURE-SPINE.md` L221, L228
- **Exact quotes:**
  - L221: `CHG --> GATE["ci-gate / CI Gate (if: always, anti-burla de skip)"]`
  - L228: `GATE --> RULE["GitHub Ruleset na main (check unico obrigatorio CI Gate)"]`
- **Concrete fix:** Restore Portuguese diacritics (`check único obrigatório CI Gate`) for consistency with the rest of the spine, and optionally label L221 `CHG -->|todos false: docs/planning| GATE` so the docs-only fast-path is visible directly in the diagram. *(Also remember to flip frontmatter `status: draft` → `status: final` at Finalize step 7 after resolving gate findings.)*
