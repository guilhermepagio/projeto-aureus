# Input Reconciliation Review — Epic 12 (`ARCHITECTURE-SPINE.md`)

- **Reviewer:** Input Reconciler (`bmad-architecture` Finalize Step 2)
- **Date:** 2026-12-25
- **Target:** `_bmad-output/planning-artifacts/architecture/architecture-projeto-aureus-docs-2026-08-14/ARCHITECTURE-SPINE.md` (`updated: 2026-12-25`, `AD-22`–`AD-27`) & `.memlog.md`
- **Verdict:** **`PASS_WITH_FIXES`** *(0 Critical / 0 High dropped requirements; 2 Medium precision/fail-closed tightenings + 2 Low clarifications/hygiene fixes in `ARCHITECTURE-SPINE.md`; concrete `epics.md` alignments documented below)*

---

## Scope & Load-Bearing Inputs Reconciled

1. `_bmad-output/planning-artifacts/roteiro-epicos-v1-finalizacao.md` (Bloco 5 & Fase 1 gate rule)
2. `_bmad-output/planning-artifacts/epics.md` (`FR62`, `Additional Requirements`, `Epic List`, Epic 12 overview, Stories `12.1` & `12.2`, and Epic 13 / Story `13.3` boundary)
3. `_bmad-output/test-artifacts/test-design-epic-9.md` (PR Gate execution strategy, browser/viewport cuts, artifacts, ports `18088`/`18089`, `planning/*`/docs-only skip)
4. `_bmad-output/specs/spec-epico-9/SPEC.md` (+ `stories.yaml` cross-check: `C-3`, `AD-8`–`AD-11`, `playwright.config.ts` agnostic, PR Gate cut, `run-unit-tests.sh` untouched)
5. `_bmad-output/specs/spec-epico-10/SPEC.md` & `verification-matrix.md` (Vitest demo checks + 3 surgical Playwright PR Gate smokes `10.1-E2E-001`, `10.1-E2E-002`, `10.2-E2E-001`)
6. `_bmad-output/specs/spec-epico-11/SPEC.md` (+ `verification-matrix.md` cross-check: autonomous `aureus-landing-page/` CI via `paths-filter`, zero Playwright on landing, `run-security-audit.sh` extension deferred to Epic 12)
7. `.gitignore` (verified with `git check-ignore -v`: line 12 `.github/` currently blocks `.github/workflows/**`)
8. `aureus-scripts/run-unit-tests.sh` (fast local inner loop boundary; verified `100755`)
9. `aureus-scripts/run-security-audit.sh` (verified `100644` in Git index, missing landing, missing `--audit-level`, swallows `npm audit` failure when `AUDIT_BACKEND=true`, silently warns/skips on missing directories)
10. `CONTRIBUTING.md` (solo-dev model, PR-only `main`, 3 branch prefixes `planning/`/`feature/`/`hotfix/`, local `pre-push` hook)
- **Codebase cross-checks:** `aureus-backend-api/pom.xml` (`spring-boot-starter-parent` `4.1.1`, Java `21`, Surefire/Failsafe `integration-test` profile, `org.owasp:dependency-check-maven` `12.2.2` with `failBuildOnCVSS=0`, `HTML`+`JSON`, `${env.NVD_API_KEY}`, `dependency-check-suppressions.xml`), `.gitattributes` (`*.sh text eol=lf`), `aureus-backend-api/mvnw` (`100755`), `.githooks/pre-push` (`100755`).

---

## Executive Summary

All three user decisions (**1-A** 2-wave E2E with fast-check gating, **2-A adjusted** full security audit of all 3 deliverable packages in every code PR with `--audit-level=high` + fail-closed `NVD_API_KEY` + `failBuildOnCVSS=0`, and **3-A** solo-dev GitHub Ruleset on `main` with single aggregator check `CI Gate`, `strict=true`, `0` approvals, no force-push/delete, no silent bypass) and all upstream Epic 9, 10, and 11 CI contracts landed cleanly across `AD-22`–`AD-27`, frontmatter, Design Paradigm, Consistency Conventions, Stack, Structural Seed, Capability → Architecture Map, Deferred, and `.memlog.md`.

**No CRITICAL or HIGH requirement was dropped.** However, reconciliation uncovered:
- **2 MEDIUM precision / fail-closed gaps** in `AD-23` and `AD-26` (explicit Node 24 provisioning in `security-audit`, and fail-closed handling of missing deliverable directories in `--ci` mode inherited from existing `run-security-audit.sh` lines 119/144);
- **2 LOW clarification / internal consistency items** (`AD-25` explicitly decoupling the CI PR Gate npm script from `docker compose up/down -v` so failure logs survive until upload; and stale Epic 9 `Deferred` bullets still citing `E2E_PORT (ex.: 8088)` against `AD-25`'s `18088`/`18089`);
- **Mandatory `epics.md` alignments**, including fixing a direct contradiction in Story `12.2` (which currently registers `e2e-playwright` directly as a required check on `main` instead of the single aggregator `CI Gate`) and correcting Story `12.1`'s `.gitignore` phrasing (`!.github/workflows/**` alone fails under `.github/`).

---

## Tiered Findings in `ARCHITECTURE-SPINE.md`

### CRITICAL / HIGH Severity
- **None.** All explicit user decisions (1-A, 2-A adjusted, 3-A), Bloco 5 requirements, and upstream Epic 9/10/11 CI contracts are captured in `AD-22`–`AD-27`.

### MEDIUM Severity

#### M-1. `security-audit` Job Missing Explicit `actions/setup-node@v7` (`node-version: '24'`) Provisioning (`AD-23`, `AD-26`)
- **Sources:** `AD-23` (*"é proibido depender de Java/Node pré-instalados na imagem base do runner"*), `AD-26` (`security-audit` executes both Maven OWASP and `npm audit --audit-level=high` on `aureus-frontend-web/` and `aureus-landing-page/` without `npm ci`).
- **Drift / Gap in `ARCHITECTURE-SPINE.md`:** In `AD-23`, the runtime/cache breakdown lists `security-audit` under `(1) Maven (backend-unit, backend-it, security-audit) usa actions/setup-java@v6...`, while `(2) npm por pacote` lists only `(frontend-web, landing-page, e2e-playwright) usa actions/setup-node@v7 com cache: 'npm'...`. Because `security-audit` does not run `npm ci`, omitting it from `(2)` is right for npm caching, **but** leaves `security-audit` with no explicit `actions/setup-node@v7` (`node-version: '24'`) step. An implementer reading `(1)` and `(2)` literally may either rely on `ubuntu-24.04`'s pre-installed Node (violating `AD-23` itself and risking older npm CLI behavior) or attach an unnecessary single-package `cache: 'npm'`.
- **Exact fix (`AD-23`):** Add one clause in `AD-23` item `(2)` (or right after it): `security-audit` provisions both `actions/setup-java@v6` (Temurin `21`, Maven cache) **and** `actions/setup-node@v7` (`node-version: '24'`, **without** `cache: 'npm'`, since `npm audit` reads `package-lock.json` directly without `npm ci`).

#### M-2. Quiet Fail-Open Directory Check Inherited from Current `run-security-audit.sh` in `--ci` Mode (`AD-26`)
- **Sources:** Existing `aureus-scripts/run-security-audit.sh` lines 119–121 & 144–146 (`if [ ! -d "${FRONTEND_DIR}" ]` / `BACKEND_DIR` prints a yellow warning and skips with exit `0`); User Decision **2-A adjusted** (full security audit of all 3 deliverable packages in every code PR); `roteiro-epicos-v1-finalizacao.md` Phase 2 order (`8 → 9 → 10 → 11 → 12 → 13`, meaning `aureus-landing-page/` already exists when Epic 12 runs).
- **Drift / Gap in `ARCHITECTURE-SPINE.md`:** `AD-26` states `aureus-landing-page/ (npm audit, com aviso gracioso caso o diretório ainda não exista)` and fails if `package-lock.json` is absent, without distinguishing **local** vs **`--ci`** behavior for missing directories. Carrying forward the script's current `if [ ! -d ... ]; then warn & skip` pattern into `--ci` mode would allow a broken checkout, renamed path, or accidental deletion of `aureus-backend-api/`, `aureus-frontend-web/`, or `aureus-landing-page/` to bypass auditing with exit `0`.
- **Exact fix (`AD-26`):** Clarify that the graceful skip warning when `aureus-landing-page/` does not exist yet applies **only in local mode**; under `--ci` / `CI=true`, the absence of **any** enabled deliverable package directory (`aureus-backend-api/`, `aureus-frontend-web/`, `aureus-landing-page/`) — as well as missing `package-lock.json` or `./mvnw` — is **fail-closed (`exit 1`)**.

### LOW Severity

#### L-1. Explicit Non-Teardown Contract for the CI PR Gate Script in `aureus-e2e/package.json` (`AD-25`)
- **Sources:** `SPEC-epico-9` CAP-2 & Constraints (local `test` script in `aureus-e2e/package.json` encapsulates `docker compose up --build` and `down -v`, while `playwright.config.ts` stays agnostic pointing to live `http://localhost:${E2E_PORT}`); `AD-25` (CI job owns `docker compose up -d --build --wait`, runs the PR Gate npm script, collects `docker compose logs --no-color` on `if: failure()` **before** teardown, and runs `docker compose down -v` on `if: always()`).
- **Clarification needed:** `AD-25` implies via `(sobre playwright.config.ts agnóstico)` that the CI PR Gate script does not run `docker compose up/down`, but because `SPEC-epico-9` couples `test` with `down -v`, making explicit in `AD-25` that the CI PR Gate script in `aureus-e2e/package.json` **executa apenas Playwright contra o stack já saudável (sem invocar `docker compose up`/`down -v`)** guarantees container logs are never wiped before the `if: failure()` diagnostic step.

#### L-2. Stale Epic 9 `Deferred` Bullets Still Cite `E2E_PORT (ex.: 8088)` (`Deferred` section)
- **Sources:** `test-design-epic-9.md`, `SPEC-epico-9` CAP-2/Constraints, and `AD-25` all lock `E2E_PORT=18088` and `OIDC_PORT=18089` (5 digits below Linux ephemeral port range `32768–60999`).
- **Internal drift in `ARCHITECTURE-SPINE.md`:** The first two bullets under `## Deferred` (lines 401–402) remain in future tense (`pertencem ao bmad-testarch-test-design ... e ao bmad-spec do Épico 9`) and still cite `E2E_PORT (ex.: 8088)`, contradicting `AD-25` in the same document.
- **Exact fix (`Deferred`):** Update those two Epic 9 `Deferred` bullets to past tense (matching the Epic 10 and Epic 11 `Deferred` bullets), citing `_bmad-output/test-artifacts/test-design-epic-9.md` and `_bmad-output/specs/spec-epico-9/` with canonical defaults `E2E_PORT=18088` and `OIDC_PORT=18089`.

---

## Full Reconciliation Matrix (All 10 Inputs + 3 User Decisions)

| Source / Requirement | Status in `ARCHITECTURE-SPINE.md` | Anchored In | Notes / Finding |
| --- | --- | --- | --- |
| **User Decision 1-A** — 2-wave E2E (`backend-unit` + `frontend-web` gate `e2e-playwright`; parallel Wave 1; skip-safe `if`; no deadlock on `main`) | **Landed** | `AD-22`, `AD-24`, `AD-25` | Verified: `e2e-playwright` needs `[changes, backend-unit, frontend-web]` (does not block on `backend-it`), `ci-gate` runs `if: always()` with anti-skip proof. |
| **User Decision 2-A (adjusted)** — Full security audit of all 3 deliverable packages in every code PR, `--audit-level=high`, fail-closed `NVD_API_KEY`, `failBuildOnCVSS=0` + suppressions, NVD H2 cache outside `~/.m2` (`nvdValidForHours=24`) | **Landed (with M-1, M-2)** | `AD-22`, `AD-23`, `AD-26` | Add explicit `setup-node@v7` (no cache) in `security-audit` (`M-1`) and fail-closed on missing dirs under `--ci` (`M-2`). |
| **User Decision 3-A** — GitHub Ruleset solo-dev on `main`: `CI Gate` single required check, `strict=true`, `0` approvals, block force-push/delete, no silent bypass | **Landed** | `AD-22`, `AD-27` | Verified against `CONTRIBUTING.md` solo-dev workflow. |
| **1. `roteiro-epicos-v1-finalizacao.md` (Bloco 5 + Fase 1)** — Parallel jobs, `paths-filter` without deadlock, Node 24 LTS, `.gitignore` workflows exception, Maven/npm cache, Testcontainers, Playwright on `docker-compose.e2e.yml`, landing validation, `run-security-audit.sh` extension for 3 packages with reliable failure propagation, required checks on `main`, Fase 1 gate preserved | **Landed** | `AD-22`–`AD-27`, `Deferred` | All 9 Bloco 5 clauses covered; `.gitignore` technically refined from shorthand `!.github/workflows/**` to `.github/*` + `!.github/workflows/`. |
| **2. `epics.md` (`FR62`, Epic 12, Stories 12.1–12.2, Epic 13 boundary)** — Backend Unit/IT, Frontend Lint/Vitest/Build, Landing, Playwright E2E + failure artifacts, security audit, branch protection, clean CI vs CD boundary | **Landed** | `AD-22`–`AD-27`, Capability Map | Spine is strictly stronger/cleaner than current `epics.md`; `epics.md` requires sync (see next section). |
| **3. `test-design-epic-9.md` (PR Gate cuts & strategy)** — `E2E_PORT=18088`, `OIDC_PORT=18089`; PR Gate = `Desktop Chromium 1280x800` + `Mobile WebKit 390x844`; `P0`+`P1`+`9.2-PERF-001`+`viewport-fit=cover`/`100dvh`; skip heavy jobs on `planning/*`/docs-only without blocking `main`; failure-only artifacts (`playwright-report/`, `test-results/`, JUnit XML); full 24+ local matrix stays local; no rigid perf SLA before measurement | **Landed (with L-2)** | `AD-22`, `AD-23`, `AD-25` | Update stale `Deferred` bullet still saying `ex.: 8088` (`L-2`). |
| **4. `spec-epico-9/SPEC.md` (CI requirements)** — `C-3` Dockerfile, `service_healthy` on `postgres`/`mock-oidc`/`/actuator/health`, agnostic `playwright.config.ts`, `aureus-e2e/` isolated from `run-unit-tests.sh` & `pre-push`, PR Gate cut incl. desktop/mobile skeletons (`9.2-E2E-006`) | **Landed (with L-1)** | `AD-24`, `AD-25` | Clarify CI PR Gate npm script does not invoke `docker compose up/down -v` (`L-1`). |
| **5. `spec-epico-10/SPEC.md` & `verification-matrix.md`** — Vitest demo/golden cases (`GC-1`–`GC-5`, spies, Oxlint) run in `frontend-web`; 3 surgical Playwright smokes (`10.1-E2E-001`, `10.1-E2E-002`, `10.2-E2E-001`) run in PR Gate (`Desktop Chromium 1280x800` + `Mobile WebKit 390x844`) | **Landed** | `AD-24`, `AD-25` | All 3 test IDs explicitly named in `AD-25`. |
| **6. `spec-epico-11/SPEC.md` (Landing CI requirements)** — Autonomous `aureus-landing-page/` (`lint`, `test` with `@vercel/routing-utils` & anti-coupling, `build`) via `paths-filter` (`aureus-landing-page/**` or `.github/workflows/**`) inside conclusive aggregator; zero Playwright on landing; `run-security-audit.sh` extension in Epic 12 | **Landed** | `AD-22`, `AD-24`, `AD-26` | Landing changes never trigger `e2e-playwright` (`AD-22`). |
| **7. `.gitignore`** — Line 12 `.github/` currently blocks `.github/workflows/ci-pr-gate.yml` (confirmed via `git check-ignore -v`) | **Landed** | `AD-22`, Structural Seed | `.github/` replaced with `.github/*` + `!.github/workflows/`, matching `_bmad/*` idiom. |
| **8. `aureus-scripts/run-unit-tests.sh`** — Remains exclusively fast local inner loop (`< 30s`, no Docker, no Playwright); CI invokes native per-job commands in parallel | **Landed** | `AD-24`, `AD-26` | Also preserves flag consistency (`--skip-backend`/`--skip-frontend`/`--skip-landing` mirrored in `run-security-audit.sh`). |
| **9. `aureus-scripts/run-security-audit.sh`** — Currently `100644`, lacks landing, lacks `--audit-level`/`--data-dir`/`--nvd-valid-hours`/`--ci`, swallows `npm audit` failure when `AUDIT_BACKEND=true`, warns/skips missing dirs | **Landed (with M-2)** | `AD-26`, Structural Seed | Mode `100755`, `AUDIT_FAILED` accumulator, flags, and CI policy landed; tighten missing-dir check in `--ci` (`M-2`). |
| **10. `CONTRIBUTING.md`** — Solo-dev 1-maintainer flow (no review team), PR-only `main`, 3 prefixes (`planning/`, `feature/`, `hotfix/`), `pre-push` hook running `run-unit-tests.sh` | **Landed** | `AD-22`, `AD-24`, `AD-27`, `Deferred` | Docs update in Epic 12 explicitly includes `CONTRIBUTING.md` (`Deferred`). |

---

## Recommended Alignments in `epics.md` (`AD-22`–`AD-27`)

To keep `_bmad-output/planning-artifacts/epics.md` 100% synchronized with `ARCHITECTURE-SPINE.md` before entering `bmad-spec` for Epic 12 (Bloco 5 step 2):

1. **`Additional Requirements` (after `[AD-21]`):**
   - Add concise entries for **`[AD-22]`** through **`[AD-27]`** (matching the format of `[AD-17]`–`[AD-21]`):
     - `[AD-22]` `.gitignore` (`.github/*` + `!.github/workflows/`), single `.github/workflows/ci-pr-gate.yml` on `pull_request` to `main` (no trigger `paths`), minimal `permissions` (`contents: read`, `pull-requests: read`), PR `concurrency` (`cancel-in-progress: true`), `dorny/paths-filter@v4` (5 flags: `backend`, `frontend`, `landing`, `e2e` without landing, `security` on any code PR; all `false` on `planning/*`/docs-only), 2-wave execution (`e2e-playwright` gated by `backend-unit` + `frontend-web` with skip-safe `if`), and conclusive `ci-gate` (`CI Gate`, `if: always()`, anti-skip proof).
     - `[AD-23]` Pinned `runs-on: ubuntu-24.04`, explicit `timeout-minutes`, Node 24 Actions (`checkout@v7`, `setup-java@v6` Temurin 21, `setup-node@v7` Node 24, `cache@v6`, `upload-artifact@v7`, `dorny/paths-filter@v4`), segregated caches (Maven, per-package npm + `npm ci`, Playwright `~/.cache/ms-playwright` without loose `restore-keys` + `install-deps` every run, OWASP NVD outside `~/.m2/repository` in `~/.cache/owasp-dependency-check-data` with `-DnvdValidForHours=24`).
     - `[AD-24]` Parallel Wave 1 jobs using native commands (without calling `run-unit-tests.sh`): `backend-unit` (`./mvnw -B test`), `backend-it` (`./mvnw -B verify -Pintegration-test -Dtest='!*' -Dsurefire.failIfNoSpecifiedTests=false` on runner Docker, uploading surefire/failsafe reports on failure), `frontend-web` (`npm ci`, `lint`, `test`, `build`), `landing-page` (`npm ci`, `lint`, `test`, `build`).
     - `[AD-25]` Wave 2 `e2e-playwright` over `docker compose -f docker-compose.e2e.yml up -d --build --wait` (`E2E_PORT=18088`, `OIDC_PORT=18089`), running the sealed PR Gate cut (`Desktop Chromium 1280x800` + `Mobile WebKit 390x844`: `P0`+`P1`+`9.2-PERF-001`+`viewport-fit=cover`/`100dvh`+demo smokes `10.1-E2E-001`, `10.1-E2E-002`, `10.2-E2E-001`), capturing container logs + `playwright-report/` + `test-results/` on failure before `down -v` (`if: always()`).
     - `[AD-26]` `aureus-scripts/run-security-audit.sh` (`100755`) covering all 3 deliverable packages (`aureus-backend-api/`, `aureus-frontend-web/`, `aureus-landing-page/`, excluding `aureus-e2e/`), accumulating failures (`AUDIT_FAILED`), adding `-l`/`--landing-only`, `--skip-*`, `--audit-level`, `--data-dir`, `--nvd-valid-hours`, `--ci`; invoked in every code PR with `--ci --audit-level=high` + fail-closed `secrets.NVD_API_KEY` + `failBuildOnCVSS=0` (`dependency-check-suppressions.xml`) + `npm audit` directly on `package-lock.json` + report artifacts on failure.
     - `[AD-27]` Solo-dev GitHub Ruleset on `main` (PR-only, `required_approving_review_count: 0`, single required status check `CI Gate` with `strict_required_status_checks_policy: true`, block force-push/delete, no silent bypass) and hard CI/CD boundary (read-only PR workflow, zero production secrets/deploys in Epic 12; separate `push` to `main` CD workflows reserved for Epic 13 / Story `13.3`).

2. **`Epic List` — `Epic 12` summary (line 224):**
   - Refine briefly to mention `workflow único em 2 ondas`, `auditoria completa dos 3 pacotes entregáveis`, e `check agregador único CI Gate protegido por GitHub Ruleset na main`.

3. **`Story 12.1` (lines 981–992):**
   - **Fix `.gitignore` pitfall:** replace `com .gitignore liberando !.github/workflows/**` with `com .gitignore substituindo .github/ por .github/* + !.github/workflows/`.
   - **Align workflow & runner contract (`AD-22`, `AD-23`):** specify `.github/workflows/ci-pr-gate.yml` on `pull_request` to `main` (no `paths:` on trigger), `runs-on: ubuntu-24.04`, `timeout-minutes`, minimal `permissions` (`contents: read`, `pull-requests: read`), `concurrency` (`cancel-in-progress: true`), Node 24 Actions (`checkout@v7`, `setup-java@v6` Temurin 21, `setup-node@v7` Node 24, `cache@v6`, `upload-artifact@v7`, `dorny/paths-filter@v4`), and the 5 `changes` flags (keeping `planning/*`/docs-only all `false` and landing changes out of `e2e`).
   - **Align Wave 1 jobs (`AD-24`):** distinguish `backend-unit` (`./mvnw -B test`) from `backend-it` (`./mvnw -B verify -Pintegration-test -Dtest='!*' -Dsurefire.failIfNoSpecifiedTests=false`, no Surefire duplication, failure report upload), keep `run-unit-tests.sh` out of CI, and include `npm ci` + per-package lockfile caching for `frontend-web` and `landing-page`.
   - **Align `run-security-audit.sh` & `security-audit` job (`AD-26`):** include `100755` executable mode, full audit of all 3 deliverable packages in every code PR (excluding `aureus-e2e/`), accumulated failure state (`AUDIT_FAILED`) + `exit 1` if all skipped, CLI flags (`-l`/`--landing-only`, `--skip-*`, `--audit-level`, `--data-dir`, `--nvd-valid-hours`, `--ci`), CI invocation `--ci --audit-level=high` + fail-closed `secrets.NVD_API_KEY` (incl. fork PRs) + `failBuildOnCVSS=0` with `dependency-check-suppressions.xml`, dedicated NVD cache outside `~/.m2/repository` (`-DnvdValidForHours=24`), `npm audit` directly on `package-lock.json` without `npm ci`, and OWASP HTML/JSON artifact upload on failure.

4. **`Story 12.2` (lines 994–1007) — Fixes Direct Contradiction:**
   - **Resolve contradiction on required status check (`AD-22`, `AD-27`):** replace *"atua como status check obrigatório na branch protection da `main`"* (which erroneously implies registering `e2e-playwright` directly on `main`) with: o job agregador conclusivo **`ci-gate` (`name: CI Gate`, `if: always()`, com prova anti-burla de skip para cada saída `true` de `changes`)** consolida `changes` e os 6 jobs operacionais e atua como **único status check obrigatório** em um **GitHub Ruleset solo-dev na `main`** (`required_approving_review_count: 0`, `strict_required_status_checks_policy: true`, bloqueio de `force-push`/deleção e sem bypass silencioso), mantendo fronteira limpa sem segredos/ações de produção (`AD-27`).
   - **Align Wave 2 E2E contract (`AD-22`, `AD-23`, `AD-25`):** replace *"passando pelos builds de backend/frontend"* with `needs: [changes, backend-unit, frontend-web]` e `if` seguro contra skip (`success` ou `skipped`, liberando execução direta em mudanças exclusivas de `aureus-e2e/**`/`docker-compose.e2e.yml`, sem aguardar `backend-it` e sem disparar em mudanças exclusivas da landing); specify `ubuntu-24.04`, Node 24, Playwright browser cache (`~/.cache/ms-playwright`, sem `restore-keys` solto, `chromium`+`webkit`, `install-deps` em toda execução), `docker compose -f docker-compose.e2e.yml up -d --build --wait` (`E2E_PORT=18088`, `OIDC_PORT=18089`), recorte PR Gate selado (`Desktop Chromium 1280x800` + `Mobile WebKit 390x844`: `P0`+`P1`+`9.2-PERF-001`+`viewport-fit=cover`/`100dvh`+smokes demo `10.1-E2E-001`, `10.1-E2E-002`, `10.2-E2E-001`), captura de `docker compose logs --no-color` antes do teardown + upload de `playwright-report/` + `test-results/` + logs em falha (`retention-days` limitado), `docker compose down -v` sempre (`if: always()`), e atualização documental em `aureus-docs/` (`testing.md`, `por-que-o-projeto-e-assim.md`, `CONTRIBUTING.md`).
   - **Optional title clarity (safe prior to Epic 12 `bmad-spec` / `sprint-status.yaml`):** e.g., `Story 12.2: Gate E2E Playwright (Desktop + Mobile), Check Agregador CI Gate e GitHub Ruleset na main`.

5. **`Story 13.3` (line 1054):**
   - Minor cross-reference: extend `(implantando cada pacote alterado conforme AD-15 e AD-16)` to `(em workflows separados em push para main, implantando cada pacote alterado conforme AD-15, AD-16 e AD-27, sem compartilhar concurrency nem segredos com ci-pr-gate.yml)`.
