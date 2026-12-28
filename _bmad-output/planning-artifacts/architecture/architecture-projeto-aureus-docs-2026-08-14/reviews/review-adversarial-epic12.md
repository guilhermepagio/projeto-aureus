---
review: adversarial-architecture-gate
target: ../ARCHITECTURE-SPINE.md
epic: "Épico 12 — CI Quality Gates em Pull Requests"
date: "2026-12-25"
verdict: FAIL
summary:
  critical: 3
  high: 2
  medium: 1
  low: 0
---

# Adversarial Architecture Review — Aureus V1 (`ARCHITECTURE-SPINE.md`, Update Épico 12)

**Verdict: `FAIL`** — The macro-architecture of Épico 12 (single `pull_request` workflow without trigger-level `paths:`, two-wave execution via `dorny/paths-filter@v4`, conclusive `CI Gate` aggregator job protected by a single-check solo-dev GitHub Ruleset, dedicated OWASP data directory outside `~/.m2`, Node 24 Actions + pinned `ubuntu-24.04`, and hard CI vs CD secret isolation) is well-structured, **but literal compliance with the current wording of `AD-22`–`AD-27` (and their seams with `AD-9`, `AD-10`, `SPEC-epico-9`, `aureus-scripts/run-security-audit.sh`, and `aureus-backend-api/pom.xml`) produces 3 CRITICAL and 2 HIGH concrete runtime, diagnostic, cache-collapse, and security-bypass failures** — plus 1 MEDIUM seam bug.

Every finding below constructs a concrete pair of builders/units one level down that **each obey every AD to the letter** and still break, race, silently bypass, discard diagnostics, or build incompatibly.

*(Empirically verified against the repository's real files and installed toolchains: `aureus-scripts/run-security-audit.sh` mode `100644`, `aureus-backend-api/pom.xml` with installed `org.owasp:dependency-check-maven:12.2.2` and `maven-surefire-plugin`/`maven-failsafe-plugin` `3.5.6`, `.gitignore`, `test-design-epic-9.md`, and `SPEC-epico-9`/`10`/`11`. Note: `./mvnw -B test -Dtest='!*' -Dsurefire.failIfNoSpecifiedTests=false` in `AD-24`, `dataDirectory`/`nvdValidForHours` user properties in `dependency-check-maven:12.2.2`, and `.github/*` + `!.github/workflows/` in `.gitignore` were empirically verified as valid and are not flagged.)*

---

## Findings Summary

| ID | Severity | Incompatible Pair | Broken AD / Seam | Failure Mode |
| --- | --- | --- | --- | --- |
| **F-1** | **CRITICAL** | `ci-pr-gate.yml` (`on: pull_request` only + parallel Wave 1 `setup-java` + monolithic `actions/cache@v6`) vs GitHub Actions cache scoping & immutability | `AD-22`, `AD-23`, `AD-24`, `AD-26`, `AD-27` | `0%` cross-PR base cache hit rate on every new PR (`refs/heads/main` never populated, forcing full cold NVD/Playwright/Maven/npm downloads on every new PR); 3-way parallel Wave-1 Maven cache key collision locks out Testcontainers & OWASP JARs; monolithic `actions/cache@v6` discards freshly synced NVD H2 DB on failure and wipes it on window rotation |
| **F-2** | **CRITICAL** | Story 9.1/9.3 (`docker-compose.e2e.yml` & `aureus-e2e/package.json`) vs Story 12.2 (`e2e-playwright` job) | `AD-9`, `AD-10`, `AD-25`, `SPEC-epico-9`, `Deferred` | `docker compose up -d --build --wait` returns `0` before `nginx:1.30-alpine` runs `envsubst` and binds `:18088` (no Nginx `healthcheck` or `depends_on: backend: service_healthy` mandated); `SPEC-epico-9` puts `docker compose up/down` inside `aureus-e2e/package.json` scripts while `AD-25` captures `docker compose logs` *after* the npm script exits (emptying logs on every failure); `E2E_PORT` default drifts in `Deferred` (`8088` vs `18088`) and `results.xml` path is unpinned |
| **F-3** | **CRITICAL** | Story 12.1 (`aureus-scripts/run-security-audit.sh` & `pom.xml`) vs Story 12.1 (`security-audit` job in `ci-pr-gate.yml`) | `AD-23`, `AD-26` | Existing graceful skip on missing directories (`FRONTEND_DIR`/`BACKEND_DIR`, extended to `LANDING_DIR` by `AD-26`) silently passes `--ci` with `exit 0` if a deliverable directory is deleted/misnamed; `AD-23` forbids pre-installed Node yet excludes `security-audit` from `setup-node@v7` (and couples `setup-node@v7` to `cache: 'npm'` + `npm ci`); `CI=true` + `--frontend-only`/`--landing-only`, legacy `-f`/`-b` vs landing, `--skip-update` vs `--nvd-valid-hours`, and `pom.xml:233` `GHSA-qqhq-8r2c-c3f5` create concrete CLI/security traps |
| **F-4** | **HIGH** | `ci-pr-gate.yml` job-level `timeout-minutes` + `if: failure()` upload steps vs GitHub Actions timeout/cancellation & missing-file semantics | `AD-23`, `AD-24`, `AD-25`, `AD-26` | Job-level `timeout-minutes` sets job status to `cancelled` (not `failure`), skipping **100%** of `if: failure()` diagnostic uploads (`docker compose logs`, Playwright traces/reports, Surefire/Failsafe/OWASP reports) while `if: always()` `docker compose down -v` still destroys container logs; unpinned `if-no-files-found` fails diagnostic steps on early compile/compose/`npm audit` failures |
| **F-5** | **HIGH** | Story 12.1 (`ci-pr-gate.yml` Wave 1) vs Story 12.2 (`e2e-playwright`, `ci-gate`, GitHub Ruleset `main`) | `AD-22`, `AD-27`, `Capability → Architecture Map` | Capability Map splits `ci-pr-gate.yml` across Story 12.1 (Wave 1) and Story 12.2 (`e2e-playwright` + `CI Gate` + Ruleset), while `AD-22` binds `ci-gate` to all 6 jobs + 5 `changes` outputs (invalid YAML or broken intermediate workflow in Story 12.1); `AD-27` omits `integration_id: 15368` (allowing status-check spoofing) and `AD-22` does not explicitly forbid `&& !cancelled()` on `ci-gate` (which turns `CI Gate` into `skipped` → **PASSING** in GitHub Rulesets) |
| **F-6** | **MEDIUM** | `changes` job (`dorny/paths-filter@v4`) vs `security-audit` (`AD-26`) & root tooling files | `AD-22`, `AD-26` | `security` filter includes `aureus-e2e/**` and `docker-compose.e2e.yml` ("caminhos acima"), running full OWASP + `npm audit` on pure Playwright edits even though `AD-26` excludes `aureus-e2e/`; unpinned REST-only usage lets a builder pass `base:` with default `fetch-depth: 1` (breaking `git diff`); workflow-wide `pull-requests: read` over-privileges non-`changes` jobs; `.gitignore` and `aureus-scripts/run-unit-tests.sh` silently bypass all checks |

---

## Detailed Adversarial Attack Analysis

### F-1 [CRITICAL] — Cross-PR Cache Starvation (`0%` Hit Rate on Every New PR), 3-Way Parallel Wave-1 Maven Cache Collision & OWASP H2 Cache Destruction (`AD-22`, `AD-23`, `AD-24`, `AD-26`, `AD-27`)

**Incompatible Pair:**
- **Builder A (Story 12.1/12.2 — `ci-pr-gate.yml`)** obeys `AD-22`, `AD-23`, `AD-24`, `AD-26`, and `AD-27` to the letter:
  1. Triggers `ci-pr-gate.yml` **exclusively** on `pull_request` to `branches: [main]` (`AD-22`, `AD-27`).
  2. Configures `actions/setup-java@v6` with `cache: 'maven'` and `cache-dependency-path: aureus-backend-api/pom.xml` in `backend-unit`, `backend-it`, AND `security-audit` (`AD-23(1)`), running all three in parallel in Wave 1 (`AD-22`).
  3. Configures monolithic `actions/cache@v6` on `~/.cache/owasp-dependency-check-data` with a key containing the `dependency-check-maven` version and a time window (`AD-23(4)`).
- **GitHub Actions Cache Runtime (Scoping, Immutability, Save Semantics)**.

**Concrete Failure Modes:**
1. **`0%` Cross-PR Cache Hit Rate Permanently (`refs/heads/main` Never Populated):**
   - Under GitHub Actions cache scoping rules, caches saved during a `pull_request` run are isolated to `refs/pull/<N>/merge`. A new PR (`refs/pull/<M>/merge`) can restore caches **only** from its own ref or from the base/default branch (`refs/heads/main`) — never from previous merged PRs.
   - Because `AD-22` and `AD-27` restrict Epic 12 strictly to `pull_request` and Epic 13 CD (`push: main`) only deploys backend/Vercel (never running `backend-it` Testcontainers, `security-audit` OWASP, or `e2e-playwright` Playwright browsers), **`refs/heads/main` never receives a single cache entry for any of the 4 ecosystems in `AD-23`!**
   - Result: the first push of **every single new PR** (`feature/*`, `hotfix/*`) suffers a 100% cold miss across Maven, all 3 npm packages, Playwright Chromium+WebKit (~350 MB), and — most severely — **`~/.cache/owasp-dependency-check-data`**, forcing a full cold sync and H2 indexing of the entire NIST NVD dataset (~250k+ CVEs) on every new PR and completely defeating `AD-23`'s `-DnvdValidForHours=24` optimization.
2. **3-Way Parallel Wave-1 Maven Cache Key Collision (`AD-23(1)`):**
   - `actions/setup-java@v6` (`cache: 'maven'`) provides **no custom key prefix input**; it deterministically computes `setup-java-Linux-x64-maven-<hash(aureus-backend-api/pom.xml)>`.
   - Because `backend-unit`, `backend-it`, and `security-audit` run **in parallel in Wave 1** (`AD-22`) with the exact same `pom.xml`, all three race to write the identical immutable key on cache miss.
   - `backend-unit` finishes first (~30–40s) and permanently commits only compile + Surefire JARs under that key. When `backend-it` (Testcontainers + Docker-Java + Failsafe JARs) and `security-audit` (`dependency-check-maven:12.2.2` + H2 + Lucene plugin JARs) finish later, their post-job cache saves collide (HTTP 409 / cache already exists) and are silently skipped. Even on Push #2 of the *same* PR, `backend-it` and `security-audit` get an exact hit on `backend-unit`'s incomplete `~/.m2`, re-download their missing JARs, and never update the immutable key.
3. **OWASP H2 Database Discarded on Job Failure & Cold-Wiped on Window Rollover (`AD-23(4)`):**
   - Monolithic `actions/cache@v6` skips the post-job save whenever a job fails (`save-always` was deprecated in v4.1). If `security-audit` fails on Push #1 (due to an `npm audit` vulnerability in `frontend-web`/`landing-page` or a real backend CVE), the freshly synced ~250 MB NVD H2 database is thrown away, forcing another full cold NVD download on every fix attempt.
   - Furthermore, `AD-23(4)` mandates a time-windowed key without mandating `restore-keys` prefixed by `dependency-check-maven` version — so every window rollover (daily/weekly) wipes the H2 DB instead of restoring the previous snapshot for a ~5s incremental NVD delta sync.

**Exact AD Tightening (`AD-22`, `AD-23`, `AD-27`):**
1. **Separate Maven cache keys per Wave-1 job (`AD-23(1)`):** Replace built-in `cache: 'maven'` in `actions/setup-java@v6` with explicit `actions/cache@v6` on `~/.m2/repository` keyed by `maven-${{ runner.os }}-<job-id>-${{ hashFiles('aureus-backend-api/pom.xml') }}` (with `restore-keys: maven-${{ runner.os }}-<job-id>-` and fallback `maven-${{ runner.os }}-`), eliminating the 3-way Wave-1 race while allowing partial warm fallback across jobs.
2. **Decoupled restore/save + `restore-keys` for OWASP NVD (`AD-23(4)`):** Mandate `actions/cache/restore@v6` (with `key: owasp-nvd-${{ runner.os }}-dc12.2.2-<date-or-window>` and `restore-keys: owasp-nvd-${{ runner.os }}-dc12.2.2-`) paired with `actions/cache/save@v6` conditioned on `if: always() && !cancelled() && steps.<restore>.outputs.cache-hit != 'true'` (checking that `~/.cache/owasp-dependency-check-data/odc.mv.db` exists), so failed audits still persist the freshly downloaded NVD H2 DB and window rollovers perform incremental updates instead of cold rebuilds.
3. **Explicit Base-Branch Cache Seeding (`AD-22`, `AD-23`, `AD-27`):** Add a lightweight, read-only CI cache-warming trigger/workflow on `refs/heads/main` (e.g., dedicated `.github/workflows/ci-cache-warm.yml` running on `push: branches: [main]` filtered by `pom.xml`/`package-lock.json` plus a periodic `schedule` + `workflow_dispatch` for the OWASP NVD H2 DB using `org.owasp:dependency-check-maven:update-only`, strictly read-only `contents: read` and only `secrets.NVD_API_KEY`, zero production secrets or deploys) — preserving `AD-27`'s hard CI vs CD boundary while guaranteeing `refs/heads/main` actually holds warm caches for every new PR.

---

### F-2 [CRITICAL] — `docker compose up -d --build --wait` Startup Race on Unchecked Nginx Gateway & `aureus-e2e/package.json` Compose Teardown Destroying CI Failure Logs (`AD-9`, `AD-10`, `AD-25`, `SPEC-epico-9`, `Deferred`)

**Incompatible Pair:**
- **Builder A (Epic 9 — Story 9.1 `docker-compose.e2e.yml` & Story 9.3 `aureus-e2e/package.json`)** obeys `C-3`, `AD-8`, `AD-9`, `AD-10`, `SPEC-epico-9`, and `stories.yaml` to the letter:
  - Defines `healthcheck` on `postgres`, `mock-oidc` (`GET /isalive`), and `backend` (`C-3`, `/actuator/health`), with `backend` `depends_on: postgres/mock-oidc: condition: service_healthy`.
  - Omits `healthcheck` (and `depends_on: backend: condition: service_healthy`) on the `nginx:1.30-alpine` gateway service — because neither `AD-9`, `SPEC-epico-9`, nor `AD-25` requires them.
  - Following `SPEC-epico-9` Constraint 4 (*"O ciclo de vida do Docker Compose (`up --build`/`down -v` no modo `test`...) é orquestrado pelos scripts de `aureus-e2e/package.json`"*), implements a PR Gate script in `aureus-e2e/package.json` (with an unpinned name, since `Deferred` defers the name to Epic 12 even though Story 9.3 executes three epics earlier!) that wraps `docker compose up --build ... && playwright test ... ; docker compose down -v`.
- **Builder B (Epic 12 — Story 12.2 `e2e-playwright` job in `ci-pr-gate.yml`)** obeys `AD-25` to the letter:
  - Step 1: `docker compose -f docker-compose.e2e.yml up -d --build --wait` (with `E2E_PORT=18088`, `OIDC_PORT=18089`).
  - Step 2: invokes the PR Gate npm script from `aureus-e2e/package.json`.
  - Step 3 (`if: failure()`): captures `docker compose -f docker-compose.e2e.yml logs --no-color` and uploads `aureus-e2e/playwright-report/`, `aureus-e2e/test-results/` (expecting JUnit XML inside it), and container logs.
  - Step 4 (`if: always()`): runs `docker compose -f docker-compose.e2e.yml down -v`.

**Concrete Failure Modes:**
1. **`--wait` Race Condition Against `nginx:1.30-alpine` (`ERR_CONNECTION_REFUSED` / `502`):**
   - Official `nginx:1.30-alpine` has **no built-in `HEALTHCHECK`**. In Docker Compose v2, `up -d --wait` waits for `healthy` *only* on services defining a `healthcheck`; services without one are declared ready the millisecond PID 1 enters `running`.
   - `nginx:1.30-alpine`'s entrypoint executes `/docker-entrypoint.d/20-envsubst-on-templates.sh` (templating `default.conf.template` via `NGINX_ENVSUBST_FILTER` per `AD-9`) *before* `exec nginx -g 'daemon off;'` binds port 80. Thus `docker compose up -d --build --wait` exits `0` **before Nginx is listening on `http://localhost:18088`** (and never proves that `default.conf.template` compiled cleanly or that Nginx serves `index.html`), causing immediate `net::ERR_CONNECTION_REFUSED` or `502 Bad Gateway` flakes on the opening Playwright test.
2. **Compose Teardown Inside `aureus-e2e/package.json` Wipes Container Logs Before `AD-25` Captures Them:**
   - Because `SPEC-epico-9` tells Story 9.1/9.3 to encapsulate `docker compose up/down` in `aureus-e2e/package.json` scripts and `AD-25` never forbids Compose orchestration inside the PR Gate script (nor pins its name across Story 9.3 and Story 12.2), a Story 9.3 PR Gate script that manages Compose tears down all containers (`down -v`) on Playwright failure **inside Step 2** — so Step 3 (`if: failure()` `docker compose logs --no-color`) runs against non-existent containers and captures **0 bytes of logs**, in addition to running a redundant second `docker compose up --build`.
3. **Port Default Drift & Unpinned JUnit `results.xml` Path:**
   - `ARCHITECTURE-SPINE.md` `Deferred` (Story 9.1 bullet) still cites `E2E_PORT (ex.: 8088)` while `AD-25` and `SPEC-epico-9` pin `E2E_PORT=18088` and `OIDC_PORT=18089`.
   - `AD-25` uploads `aureus-e2e/test-results/` claiming it contains JUnit XML, while `test-design-epic-9.md` only names `results.xml` without pinning its directory — if Story 9.1 writes `results.xml` at `aureus-e2e/results.xml` (Playwright's standard default), `AD-25` silently omits the JUnit report from failure artifacts.

**Exact AD Tightening (`AD-9`, `AD-10`, `AD-25`, `Deferred`):**
1. **Mandate `nginx` healthcheck and `depends_on` (`AD-9`, `AD-25`):** Require the `nginx` gateway service in `docker-compose.e2e.yml` to declare `depends_on: backend: condition: service_healthy` and a native BusyBox `wget` `healthcheck` (e.g., `wget -q --spider http://127.0.0.1/` — `wget` ships in `nginx:1.30-alpine`, zero extra packages), so `docker compose up -d --build --wait` only returns `0` once `postgres`, `mock-oidc`, `backend` (`/actuator/health`), AND `nginx` (`index.html` after `envsubst`) are all `healthy`.
2. **Pin Compose-Free PR Gate Script Contract (`AD-10`, `AD-25`):** Pin the exact script name now (e.g., `test:ci` in `aureus-e2e/package.json`) and explicitly mandate that it is **Compose-free** (executes strictly `playwright test` against an already-running `http://localhost:${E2E_PORT}`, never invoking `docker compose up` or `down`), keeping `docker compose up --wait` / `logs` / `down -v` owned exclusively by `ci-pr-gate.yml` (while local `test` / `test:dev` keep local Compose ergonomics).
3. **Sync `E2E_PORT`/`OIDC_PORT` & JUnit Path (`AD-9`, `AD-25`, `Deferred`):** Export `E2E_PORT=18088` and `OIDC_PORT=18089` explicitly at the `e2e-playwright` job `env:` level, remove the stale `ex.: 8088` example in `Deferred`, and pin JUnit output explicitly to `aureus-e2e/test-results/results.xml`.

---

### F-3 [CRITICAL] — Silent Security Audit Bypass on Missing Deliverable Directories in `--ci`, `security-audit` Node 24 Contradiction (`AD-23` vs `AD-26`), CLI Flag Collisions & `pom.xml` Secret-Exposure Advisory (`AD-23`, `AD-26`)

**Incompatible Pair:**
- **Builder A (Story 12.1 — evolving `aureus-scripts/run-security-audit.sh`)** obeys `AD-26` literally over the real existing script (`run-security-audit.sh:67-76, 129-130, 152-156`):
  - Retains lines 129 & 152 (`if [ ! -d "${FRONTEND_DIR}" ] ... Pulando` / `if [ ! -d "${BACKEND_DIR}" ] ... Pulando`) and applies `AD-26`'s *"com aviso gracioso caso o diretório ainda não exista"* to `LANDING_DIR` unconditionally.
  - Checks `if [ "$CI_MODE" = true ] && [ -z "${NVD_API_KEY:-}" ]; then exit 1; fi` globally at startup.
  - Adds `AUDIT_LANDING=true` default without updating legacy `-f`/`--frontend-only` and `-b`/`--backend-only` (`lines 67-76`) to set `AUDIT_LANDING=false`.
- **Builder B (Story 12.1 — `security-audit` job in `ci-pr-gate.yml`)** obeys `AD-23` + `AD-26` literally:
  - Obeys `AD-23`: *"é proibido depender de Java/Node pré-instalados na imagem base do runner"*, where rule `(1)` lists `security-audit` under `setup-java@v6` and rule `(2)` lists `setup-node@v7` (`cache: 'npm'` + single `cache-dependency-path` + `npm ci`) **only** for `(frontend-web, landing-page, e2e-playwright)`.
  - Leaves `aureus-backend-api/pom.xml:233` untouched (`<nvdApiKey>${env.NVD_API_KEY}</nvdApiKey>`).

**Concrete Failure Modes:**
1. **Silent `exit 0` Security Bypass When Any Deliverable Directory Is Missing in `--ci` (`AD-26`):**
   - Look at `run-security-audit.sh:129-130` and `152-153`: today, if `aureus-frontend-web/` or `aureus-backend-api/` does not exist, the script prints a yellow warning (`Aviso: ... Pulando`) and **exits `0`**! `AD-26` explicitly repeats this *"aviso gracioso caso o diretório ainda não exista"* for `aureus-landing-page/` without restricting graceful skipping to non-CI local mode.
   - Paradox: deleting `aureus-landing-page/package-lock.json` fails `--ci` (`AD-26(c)`), whereas deleting, renaming, or breaking checkout of `aureus-landing-page/` (or `aureus-frontend-web/` or `aureus-backend-api/`) **silently skips the audit and passes `security-audit` with `exit 0`**! (By Phase 2 Epic 12, all 3 directories exist on `main`; in `--ci` mode, any missing enabled package directory MUST fail closed.)
2. **Direct Runtime Contradiction for Node 24 in `security-audit` (`AD-23` vs `AD-26`):**
   - `AD-26` executes `npm audit --audit-level=high` across **two** directories (`aureus-frontend-web/` and `aureus-landing-page/`) inside `security-audit` **without** `npm ci`.
   - `AD-23` prohibits relying on pre-installed Node on `ubuntu-24.04`, yet omits `security-audit` from `AD-23(2)` and couples `actions/setup-node@v7` in `AD-23(2)` to `cache: 'npm'` + a single `cache-dependency-path` + `npm ci`.
   - Builder B is forced into a contradiction: omit `setup-node@v7` in `security-audit` (silently running pre-installed system Node/npm in violation of `AD-23`) OR add `setup-node@v7` with `cache: 'npm'` (broken/invalid without a single lockfile and pointless without `npm ci`).
3. **CLI Flag Interaction Bugs in `run-security-audit.sh` (`AD-26`):**
   - **`CI=true` + `--frontend-only` / `--landing-only` / `--skip-backend`:** A global `NVD_API_KEY` check (not gated by `AUDIT_BACKEND=true`) crashes `CI=true ./aureus-scripts/run-security-audit.sh --frontend-only` even though OWASP/Maven is disabled.
   - **Legacy `-f`/`-b` leaking Landing:** Existing lines 67–76 only toggle `AUDIT_FRONTEND` and `AUDIT_BACKEND`; unless `AD-26` explicitly mandates resetting all non-selected flags (`-b` ⇒ `AUDIT_FRONTEND=false; AUDIT_LANDING=false`; `-f` ⇒ `AUDIT_BACKEND=false; AUDIT_LANDING=false`; `-l` ⇒ `AUDIT_BACKEND=false; AUDIT_FRONTEND=false`), `--frontend-only` and `--backend-only` silently audit `aureus-landing-page/` too.
   - **`--skip-update` vs `--nvd-valid-hours` / `--ci`:** Existing line 156 unconditionally appends `-DnvdValidForHours=720 -DautoUpdate=false`. Passing `--skip-update` together with `--nvd-valid-hours=24` produces conflicting duplicate `-DnvdValidForHours` flags on the Maven command line, and `--skip-update` should be explicitly rejected in `--ci` mode so CI can never accidentally run with stale offline NVD updates disabled.
   - **Ordering ambiguity on empty `NVD_API_KEY` in `--ci`:** `AD-26` simultaneously mandates *"executa todos os pacotes selecionados para emitir o diagnóstico completo numa única passagem"* and *"se `NVD_API_KEY` estiver vazia, encerra imediatamente com `exit 1` ... antes de invocar o Maven"*. Pinning immediate fail-fast before running any audit when `CI_MODE=true && AUDIT_BACKEND=true && empty NVD_API_KEY` eliminates builder divergence (especially avoiding wasted npm calls on untrusted fork PRs).
4. **`pom.xml:233` `GHSA-qqhq-8r2c-c3f5` Secret-Exposure Advisory (`dependency-check-maven:12.2.2`):**
   - Empirical verification via `./mvnw -B -Psecurity-audit help:describe -Dplugin=org.owasp:dependency-check-maven:12.2.2 -Dgoal=check -Ddetail=true` against the local repository's plugin JAR confirms:
     > `nvdApiKey`: *"The parameters `nvdApiKeyEnvironmentVariable` or `nvdApiServerId` should be used instead otherwise Maven debug logging could expose the API Key (see GHSA-qqhq-8r2c-c3f5)."*
   - `aureus-backend-api/pom.xml:233` currently declares `<nvdApiKey>${env.NVD_API_KEY}</nvdApiKey>`. In CI debug re-runs (`ACTIONS_STEP_DEBUG=true` / Maven `-X`), Maven resolves `${env.NVD_API_KEY}` into the effective POM plugin configuration. Switching to `<nvdApiKeyEnvironmentVariable>NVD_API_KEY</nvdApiKeyEnvironmentVariable>` eliminates the advisory cleanly while keeping `NVD_API_KEY` env-var compatibility 100% intact for both local and CI runs.

**Exact AD Tightening (`AD-23`, `AD-26`):**
1. **Explicitly add `security-audit` to `AD-23` Node setup without npm cache:** Require `actions/setup-node@v7` (`node-version: '24'`, **without** `cache: 'npm'`) in `security-audit`, explicitly distinguishing it from the 3 `npm ci`-cached jobs (`frontend-web`, `landing-page`, `e2e-playwright`).
2. **Fail-closed on missing directories in `--ci` (`AD-26`):** Restrict graceful skip on missing `aureus-landing-page/` strictly to **non-CI local execution** (`CI_MODE=false`); in `--ci` / `CI=true` mode, any missing enabled deliverable directory (`aureus-backend-api/`, `aureus-frontend-web/`, `aureus-landing-page/`) OR missing `package-lock.json` MUST fail closed (`exit 1`).
3. **Pin CLI flag semantics (`AD-26`):** Gate `NVD_API_KEY` fail-closed check on `CI_MODE=true && AUDIT_BACKEND=true` (failing fast immediately at startup before executing any package audit); specify that `-b`/`-f`/`-l` explicitly disable the other two packages while `--skip-*` only disables its target; reject `--skip-update` combined with `--ci` (exit 1) and ensure `--nvd-valid-hours` does not emit duplicate Maven `-DnvdValidForHours` properties.
4. **Harden `pom.xml:233` (`AD-26`):** Replace `<nvdApiKey>${env.NVD_API_KEY}</nvdApiKey>` with `<nvdApiKeyEnvironmentVariable>NVD_API_KEY</nvdApiKeyEnvironmentVariable>` in `aureus-backend-api/pom.xml` (eliminating `GHSA-qqhq-8r2c-c3f5`).

---

### F-4 [HIGH] — Job-Level `timeout-minutes` Silently Skips All `if: failure()` Diagnostic Captures & Unpinned `if-no-files-found` Breaks Early-Failure Uploads (`AD-23`, `AD-24`, `AD-25`, `AD-26`)

**Incompatible Pair:**
- **Builder A (Story 12.1/12.2 — `ci-pr-gate.yml`)** obeys `AD-23` (explicit job-level `timeout-minutes` on every job), `AD-24` (`if: failure()` Surefire/Failsafe upload), `AD-25` (`if: failure()` `docker compose logs` + Playwright report/results upload + `if: always()` `docker compose down -v`), and `AD-26` (`if: failure()` OWASP report upload).
- **GitHub Actions Execution Engine** (job timeout ⇒ `cancelled` state; `actions/upload-artifact@v7` when paths do not exist).

**Concrete Failure Modes:**
1. **100% Diagnostic Loss on Timeouts:**
   - In GitHub Actions, exceeding a **job-level `timeout-minutes`** sets the job conclusion to **`cancelled`**, NOT `failure`. Every subsequent step guarded by `if: failure()` is **skipped**.
   - Ironically, timeouts are the exact failure mode where diagnostics are most vital (hung Testcontainers in `backend-it`, hung `docker compose up --wait` or hung Playwright test in `e2e-playwright`, stalled NVD sync in `security-audit`).
   - Worse, in `AD-25`, when `e2e-playwright` hits job-level `timeout-minutes`, `if: failure()` skips BOTH `docker compose logs --no-color` AND `actions/upload-artifact@v7`, while `if: always()` STILL executes `docker compose down -v` — permanently destroying the containers and all diagnostic evidence!
2. **Early-Failure Missing-Path Trap (`actions/upload-artifact@v7`):**
   - Reports do not exist when a job fails early: Maven compilation error before Surefire/Failsafe creates `target/surefire-reports/` or `target/failsafe-reports/` (`AD-24`); `NVD_API_KEY` empty or `npm audit` failure before OWASP writes `target/dependency-check-report.{html,json}` (`AD-26`); `npm ci` or `docker compose up -d --build --wait` failure before Playwright creates `aureus-e2e/playwright-report/` or `aureus-e2e/test-results/` (`AD-25`).
   - Neither `AD-24`, `AD-25`, nor `AD-26` pins `if-no-files-found: warn` (or `ignore`) on `actions/upload-artifact@v7` nor `|| true` on `docker compose logs` capture. A builder using strict `if-no-files-found: error` causes upload steps to error out on early failures (and if `docker compose logs` fails or precedes an errored upload step, container logs are lost).

**Exact AD Tightening (`AD-23`, `AD-24`, `AD-25`, `AD-26`):**
1. **Step-level timeouts inside job-level envelope (`AD-23`, `AD-24`, `AD-25`, `AD-26`):** Require explicit **step-level `timeout-minutes`** on the primary execution steps (`./mvnw test`, `./mvnw verify`, `run-security-audit.sh`, `docker compose up --wait`, and Playwright PR Gate execution) sized 3–5 minutes **below** the job-level `timeout-minutes` safety envelope. A step timeout transitions the job cleanly to `failure()` (running `if: failure()` log capture and artifact upload inside the remaining job budget before `if: always()` teardown).
2. **Resilient artifact capture (`AD-24`, `AD-25`, `AD-26`):** Pin `if-no-files-found: warn` (or `ignore`) on all diagnostic `actions/upload-artifact@v7` steps, and require `docker compose -f docker-compose.e2e.yml logs --no-color > <log-file> || true` before uploading so container logs are captured even if Playwright never started.

---

### F-5 [HIGH] — Story 12.1 vs Story 12.2 Structural Split Deadlock in `ci-pr-gate.yml`, Missing Ruleset `integration_id: 15368`, & `ci-gate` `!cancelled()` Bypass Trap (`AD-22`, `AD-27`, `Capability → Architecture Map`)

**Incompatible Pair:**
- **Builder A (Story 12.1)** follows `Capability → Architecture Map` (owns `.gitignore`, `.github/workflows/ci-pr-gate.yml`, `aureus-scripts/run-security-audit.sh`; `AD-22`, `AD-23`, `AD-24`, `AD-26`) **without** `e2e-playwright` or `CI Gate` (assigned to Story 12.2).
- **Builder B (Story 12.2)** follows `Capability → Architecture Map` + `AD-22` + `AD-25` + `AD-27` (adds `e2e-playwright`, `ci-gate` / `CI Gate`, and GitHub Ruleset on `main`).

**Concrete Failure Modes:**
1. **Invalid Workflow YAML or Unenforced Gate Between Story 12.1 and Story 12.2:**
   - `AD-22` specifies a single indivisible contract: `changes` emits 5 outputs (`backend`, `frontend`, `landing`, `e2e`, `security`) and `ci-gate` declares `needs` on `changes` + **all 6 operational jobs** (including `e2e-playwright`) with anti-skip verification for every `true` output.
   - Because `Capability → Architecture Map` places `ci-pr-gate.yml` (Wave 1) in Story 12.1 and `e2e-playwright` + `CI Gate` in Story 12.2:
     - If Builder A obeys `AD-22` literally in Story 12.1, referencing `e2e-playwright` in `ci-gate`'s `needs:` causes **GitHub Actions workflow validation failure** (`Job 'ci-gate' depends on unknown job 'e2e-playwright'`).
     - If Builder A omits `ci-gate` until Story 12.2 (obeying the Capability Map), Story 12.1 violates `AD-15` and `AD-22` (no conclusive aggregator check).
     - If Builder A creates a 5-job `ci-gate` while omitting `e2e`, Story 12.2 must retroactively rewrite `changes` and `ci-gate`, creating an undocumented intermediate schema.
2. **GitHub Ruleset `integration_id: 15368` Missing (`AD-27`):**
   - `AD-27` requires `"CI Gate"` (*"proveniente do job `ci-gate` em GitHub Actions"*) without pinning **`integration_id: 15368`** (the official GitHub Actions App ID) in the Ruleset payload. Leaving `integration_id` unset ("Any source") allows any third-party integration or PAT commit status to spoof `"CI Gate"`, and creates ambiguity when Story 12.2 verifies/applies the Ruleset reproducibly via `gh api`.
   - `AD-27` also does not explicitly warn that GitHub Ruleset matches the job's display `name:` (`CI Gate`), **not** the YAML job key (`ci-gate`), so omitting or renaming `name: CI Gate` deadlocks every PR in `Expected — Waiting for status to be reported`.
3. **Unstated Anti-Pattern Guard on `ci-gate` (`if: always()` vs `!cancelled()`) (`AD-22`, `AD-27`):**
   - `AD-22` correctly mandates `if: always() && !cancelled()` on `e2e-playwright` and `if: always()` (without `!cancelled()`) on `ci-gate`.
   - However, because `AD-22` also enables `concurrency: cancel-in-progress: true`, a builder seeing `ci-gate` fire on concurrency-cancelled runs may "helpfully" copy `&& !cancelled()` from `e2e-playwright` onto `ci-gate`.
   - **Catastrophic result:** Under GitHub Rulesets, a required status check concluding as **`skipped`** is evaluated as **PASSING**. If `ci-gate` has `if: always() && !cancelled()`, any manually cancelled workflow or job-level timeout causes `CI Gate` to be **skipped → PASS**, silently **bypassing the Ruleset and allowing broken/untested code to merge into `main`**!

**Exact AD Tightening (`AD-22`, `AD-27`, `Capability → Architecture Map`):**
1. **Resolve Story 12.1 → Story 12.2 Handoff Explicitly (`Capability → Architecture Map`, `AD-22`):** Put the initial `ci-gate` (`name: CI Gate`) job in **Story 12.1** covering `changes` + the 5 Wave-1 jobs (with 4 outputs `backend`, `frontend`, `landing`, `security`), and explicitly specify Story 12.2 as extending `changes` (`+ e2e`), adding Wave 2 (`e2e-playwright`), wiring `e2e-playwright` into `ci-gate`'s `needs:` and anti-skip check, and activating the GitHub Ruleset on `main` only after `e2e-playwright` is integrated (so Story 12.1's workflow is 100% valid YAML and `CI Gate` is never prematurely active without E2E).
2. **Pin Ruleset `integration_id: 15368` and `name: CI Gate` Lock (`AD-27`):** Require `required_status_checks: [{ context: "CI Gate", integration_id: 15368 }]`, explicitly note that `context` binds to `jobs.ci-gate.name` (never rename it), and explicitly **forbid** adding `!cancelled()` to `ci-gate`'s `if: always()` in `AD-22` (documenting the GitHub Ruleset `skipped == passing` bypass risk).

---

### F-6 [MEDIUM] — `changes` Filter Over-Trigger (`aureus-e2e/**` → `security-audit`), `dorny/paths-filter@v4` Checkout/`base:` Pitfall, Over-Broad Top-Level Permissions & Unmonitored Root Tooling (`AD-22`, `AD-26`)

**Incompatible Pair:**
- **Builder A (`changes` job in `ci-pr-gate.yml`)** obeys `AD-22` literally: defines `security` as *"qualquer alteração nos caminhos acima ou em `aureus-scripts/run-security-audit.sh`"*, declares `permissions: { contents: read, pull-requests: read }` at workflow top level, and optionally adds `actions/checkout@v7` + `base: main` to `changes`.
- **`AD-26`** (excludes `aureus-e2e/` from `run-security-audit.sh`) & **`dorny/paths-filter@v4`** runtime mode selection.

**Concrete Failure Modes:**
1. **`aureus-e2e/**` & `docker-compose.e2e.yml` Over-Trigger Full `security-audit` (`AD-22` vs `AD-26`):** Because `AD-22` defines `security` as *"qualquer alteração nos caminhos acima"*, editing a single Playwright `.spec.ts` file or `docker-compose.e2e.yml` sets `security = true` and runs OWASP Dependency-Check on `aureus-backend-api/` + `npm audit` on `frontend-web` and `landing-page` — even though none of the 3 deliverable packages changed and `AD-26` explicitly excludes `aureus-e2e/` from `run-security-audit.sh`.
2. **`dorny/paths-filter@v4` `base:` + Shallow Checkout Break:** On `pull_request`, `dorny/paths-filter@v4` queries the GitHub REST API (`pulls.listFiles`) with **zero `actions/checkout` needed**. If a builder adds `actions/checkout@v7` (default `fetch-depth: 1`) AND sets `base: main`, `paths-filter@v4` silently switches from REST API to local `git diff` and crashes with `fatal: invalid object name` / `no merge base`. Conversely, if `changes` is ever reused on `push`, omitting checkout crashes it.
3. **Least Privilege & Unmonitored Root Files:** Setting `pull-requests: read` at workflow top level grants PR API read access to all 6 build/test jobs (where untrusted test code/dependencies run) instead of scoping `pull-requests: read` exclusively to `changes` (keeping workflow top-level `permissions: { contents: read }`). Additionally, PRs touching only `.gitignore` (modified by Story 12.1 itself) or `aureus-scripts/run-unit-tests.sh` (modified by Story 11.2) match none of the 5 filters and pass `CI Gate` with 0 checks — this exemption should either be explicitly documented or covered by a minimal shell/script sanity check.

**Exact AD Tightening (`AD-22`):**
1. Narrow `security` in `changes` to the 3 audited deliverable packages + script + workflows: `aureus-backend-api/**`, `aureus-frontend-web/**`, `aureus-landing-page/**`, `aureus-scripts/run-security-audit.sh`, `.github/workflows/**` (removing `aureus-e2e/**` and `docker-compose.e2e.yml`).
2. Explicitly specify that `changes` executes `dorny/paths-filter@v4` via GitHub REST API **without `actions/checkout` and without `base:`**, scoping `permissions: { pull-requests: read }` strictly to `changes` while keeping workflow top-level `permissions: { contents: read }`.
3. Explicitly record the treatment of root tooling files (`.gitignore`, `aureus-scripts/run-unit-tests.sh` — either explicitly exempt as local-only tooling/docs or guarded by `bash -n` on `aureus-scripts/*.sh`).

---

## Gate Summary

| Severity | Count | Findings |
| --- | :---: | --- |
| **CRITICAL** | 3 | **F-1** (Cross-PR cache starvation + 3-way Wave-1 Maven collision + OWASP H2 cache loss), **F-2** (`docker compose --wait` Nginx race + `aureus-e2e/package.json` Compose teardown wiping CI logs + `E2E_PORT`/`results.xml` drift), **F-3** (`run-security-audit.sh` missing-directory silent `exit 0` bypass in `--ci` + `security-audit` Node 24 contradiction + CLI flag bugs + `pom.xml` `GHSA-qqhq-8r2c-c3f5`) |
| **HIGH** | 2 | **F-4** (Job-level `timeout-minutes` skipping all `if: failure()` diagnostics + unpinned `if-no-files-found`), **F-5** (Story 12.1/12.2 `ci-gate` split deadlock + Ruleset missing `integration_id: 15368` + `ci-gate` `!cancelled()` bypass risk) |
| **MEDIUM** | 1 | **F-6** (`aureus-e2e/**` over-triggering `security-audit` + `paths-filter@v4` `base:`/checkout pitfall + permission scoping + root tooling files) |
| **LOW** | 0 | — |

**Decision:** **`FAIL`** — Tighten `AD-9`, `AD-10`, `AD-22`–`AD-27`, `Capability → Architecture Map`, and `Deferred` to close **F-1 through F-5** (and **F-6** for cleanliness) before advancing Épico 12 to `bmad-spec`.
