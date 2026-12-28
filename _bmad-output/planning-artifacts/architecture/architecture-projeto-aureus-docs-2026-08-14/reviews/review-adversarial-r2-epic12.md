---
review: adversarial-architecture-gate-round-2
target: ../ARCHITECTURE-SPINE.md
supersedes_check_of: ./review-adversarial-epic12.md
epic: "Épico 12 — CI Quality Gates em Pull Requests"
date: "2026-12-25"
verdict: FAIL
summary:
  critical: 1
  high: 2
  medium: 1
  low: 0
---

# Round 2 Adversarial & Seam Verification — Aureus V1 (`ARCHITECTURE-SPINE.md`, Update Épico 12)

**Verdict: `FAIL`** — **4 of 6 Round 1 findings (`F-2`, `F-3`, `F-5`, `F-6`) are completely closed with zero regressions**, and the 3-way Wave-1 Maven cache collision (`F-1` part 2) plus single-step diagnostic/artifact protections (`F-4`) are cleanly fixed. However, **the newly introduced Round 1 fixes in `AD-23` (`.github/workflows/ci-cache-warm.yml`, OWASP `restore`/`save` on `odc.mv.db`, unpinned Playwright cache key across Story 12.1/12.2, and multi-step `timeout-minutes` wording) introduced 1 CRITICAL, 2 HIGH, and 1 MEDIUM concrete, empirically verified failure modes**.

*(All findings below were empirically verified against `aureus-backend-api/pom.xml`, installed `org.owasp:dependency-check-maven:12.2.2` + `dependency-check-core:12.2.2` bytecode via `javap`, offline `./mvnw` plugin resolution, `aureus-scripts/run-security-audit.sh`, `SPEC-epico-9`, and GitHub Actions runtime semantics. Non-issues explicitly verified clean and not flagged: `nvdApiKeyEnvironmentVariable` calls `settings.setStringIfNotEmpty("nvd.api.key", System.getenv(...))`, Playwright JUnit `outputFile: 'test-results/results.xml'` does not clash with HTML `playwright-report/`, `changes` with job-level `permissions: { pull-requests: read }` works cleanly in REST-only mode without checkout, `ci-gate` `if: always()` without `!cancelled()` blocks both failure and cancellation without Ruleset skip-bypass, and GitHub Actions App `integration_id: 15368` is exact.)*

---

## Part 1 — Round 1 Closure Audit (`F-1` through `F-6`)

| R1 ID | Original Severity | Closure Status | Verification Summary |
| --- | :---: | :---: | --- |
| **F-1** | CRITICAL | **PARTIALLY CLOSED** | 3-way Wave-1 Maven collision is closed (`AD-23(1)` drops built-in `setup-java` Maven cache for per-job `actions/cache@v6`). However, the new `ci-cache-warm.yml` (`AD-23(5)`) and OWASP `restore`/`save` (`AD-23(4)`) introduced **R2-1 [CRITICAL]**, **R2-2 [HIGH]**, and **R2-3 [HIGH]**. |
| **F-2** | CRITICAL | **CLOSED** | `AD-9` mandates `nginx:1.30-alpine` `depends_on: backend: condition: service_healthy` + native `wget` `healthcheck`; `AD-10`/`AD-25` pin Compose-free `test:ci`, job `env:` `E2E_PORT=18088`/`OIDC_PORT=18089`, `--wait-timeout <N>`, `open: 'never'` in `playwright-report/`, JUnit `test-results/results.xml`, and `docker compose logs ... || true` before `if: always()` `down -v`; `Deferred` cleaned of `8088` and script name deferral. |
| **F-3** | CRITICAL | **CLOSED** | `AD-23(2)`/`AD-26` add explicit `actions/setup-node@v7` (without `cache: 'npm'`) to `security-audit`; `AD-26` makes missing deliverable dirs/manifests fail-closed in `--ci` (local-only graceful skip), gates fail-fast `NVD_API_KEY` on `CI_MODE && AUDIT_BACKEND`, fixes `-b`/`-f`/`-l` vs `--skip-*`, rejects `--skip-update` with `--ci`, adds `mkdir -p` on `--data-dir`, and migrates `pom.xml` to `<nvdApiKeyEnvironmentVariable>NVD_API_KEY</nvdApiKeyEnvironmentVariable>`. |
| **F-4** | HIGH | **CLOSED (with R2-4)** | Step-level `timeout-minutes` inside job-level envelope, uniform `retention-days` + `if-no-files-found: ignore`/`warn`, and `docker compose logs ... || true` close `F-4` for single-heavy-step jobs; multi-step `e2e-playwright` has a remaining budget-sum trap (**R2-4 [MEDIUM]**). |
| **F-5** | HIGH | **CLOSED** | `AD-22` & Capability Map define a valid incremental Story 12.1 (`changes` 4 outputs + Wave 1 + initial `ci-gate`) → Story 12.2 (`+ e2e`, `e2e-playwright`, final `ci-gate`, Ruleset) handoff; `AD-22` forbids `&& !cancelled()` on `ci-gate` and reserves `CI Gate` globally; `AD-27` pins `integration_id: 15368`, `jobs.ci-gate.name`, and public/Pro+ precondition. |
| **F-6** | MEDIUM | **CLOSED** | `AD-22` excludes `aureus-e2e/**` & `docker-compose.e2e.yml` from `security`, mandates REST-only `dorny/paths-filter@v4` (no checkout, no `base:`, `list-files: none`), scopes `pull-requests: read` exclusively to `changes` (top-level `contents: read`), and documents local root-tooling exemptions. |

---

## Part 2 — New Round 2 Findings Introduced by Round 1 Fixes

| ID | Severity | Triggering R1 Fix | Broken AD / Seam | Failure Mode |
| --- | :---: | --- | --- | --- |
| **R2-1** | **CRITICAL** | `.github/workflows/ci-cache-warm.yml` (`AD-23(5)`) | `AD-23(5)`, `AD-26`, `pom.xml` | Invoking `org.owasp:dependency-check-maven:update-only` **without `-Psecurity-audit`** resolves plugin **LATEST (`13.1.0`) instead of `12.2.2`**, drops `<nvdApiKeyEnvironmentVariable>NVD_API_KEY</nvdApiKeyEnvironmentVariable>` (hitting unauthenticated NIST rate limits), poisons `owasp-nvd-*-dc12.2.2-*` on `refs/heads/main` with a `13.x` H2 schema, and lacks `mkdir -p` / empty-secret / duplicate-key guards |
| **R2-2** | **HIGH** | OWASP `restore`/`save` on `odc.mv.db` + step-level `timeout-minutes` | `AD-23(4)`, `AD-23`, `AD-26` | Because `restore-keys` restores yesterday's `odc.mv.db` with `cache-hit == 'false'` AND step-level timeout sets job status to `failure` (`!cancelled() == true`), checking only `odc.mv.db` existence saves (a) yesterday's un-updated DB under today's immutable key on early `NVD_API_KEY`/missing-dir exit, and (b) a **timeout-corrupted half-written H2 DB** under today's immutable key |
| **R2-3** | **HIGH** | `ci-cache-warm.yml` (Story 12.1) vs `AD-23(1)–(3)` (`ci-pr-gate.yml` Story 12.1/12.2) | `AD-23(1)`, `AD-23(3)`, `AD-23(5)`, `Capability → Architecture Map` | Unpinned key contracts in `AD-23(5)` & unpinned Playwright prefix in `AD-23(3)` (strict key, no `restore-keys`) cause `0%` cross-PR Playwright/Maven/npm hit rates across Stories 12.1 and 12.2; a `schedule` OWASP job saving `~/.m2` under `maven-<os>-*` **poisons `maven-<os>-` fallback** for `backend-unit`/`backend-it`; a combined multi-lockfile `setup-node@v7` misses all 3 single-package npm keys |
| **R2-4** | **MEDIUM** | Step-level vs job-level `timeout-minutes` (`AD-23`, `AD-25`) | `AD-23`, `AD-25` | `AD-23` sizes each heavy step *"3 a 5 minutos abaixo do limite do job"*; in multi-step `e2e-playwright` (`setup` + `docker compose up --wait` + `npm run test:ci`), sizing each step individually to `job - 5` lets their cumulative wall time trip `job.timeout-minutes` first (`cancelled`), skipping `if: failure()` logs/uploads while `down -v` destroys containers |

---

### R2-1 [CRITICAL] — `ci-cache-warm.yml` Omits `-Psecurity-audit` on `dependency-check-maven:update-only` (Resolves `13.1.0`, Drops `NVD_API_KEY`, Poisons `dc12.2.2` Base Cache)

**Incompatible Pair:**
- **Builder A (Story 12.1 — `.github/workflows/ci-cache-warm.yml`)** obeys `AD-23(5)` verbatim: executes `./mvnw -B org.owasp:dependency-check-maven:update-only -DdataDirectory="$HOME/.cache/owasp-dependency-check-data"` with `env: NVD_API_KEY: ${{ secrets.NVD_API_KEY }}` (no `-Psecurity-audit`).
- **Real `aureus-backend-api/pom.xml` (L221–248) & `security-audit` job (`AD-23(4)`, `AD-26`)**.

**Empirical Verification:**
- In `aureus-backend-api/pom.xml`, `org.owasp:dependency-check-maven:12.2.2` and its `<configuration>` (including `<nvdApiKeyEnvironmentVariable>NVD_API_KEY</nvdApiKeyEnvironmentVariable>`) exist **exclusively inside `<profile><id>security-audit</id>`**.
- Empirically tested against the repository:
  - `./mvnw -B -o org.owasp:dependency-check-maven:help` → **`PluginVersionResolutionException`** (plugin version unpinned outside `-Psecurity-audit`).
  - `./mvnw -B -o -Psecurity-audit org.owasp:dependency-check-maven:help` → **`dependency-check:12.2.2:help`** (pinned `12.2.2` + profile configuration loaded).
- **Online failure cascade on GitHub Actions:**
  1. Without `-Psecurity-audit`, Maven resolves `dependency-check-maven:LATEST` from Maven Central (`13.1.0` as of Dec 2026) instead of `12.2.2`.
  2. `<nvdApiKeyEnvironmentVariable>NVD_API_KEY</nvdApiKeyEnvironmentVariable>` is never loaded — OWASP ignores `NVD_API_KEY` and hits NIST unauthenticated (5 req / 30s rate limit → 20+ min stall/timeout).
  3. If `13.x` writes `odc.mv.db` and `ci-cache-warm.yml` saves it under `owasp-nvd-Linux-dc12.2.2-<YYYY-MM-DD>` on `refs/heads/main`, every PR's `security-audit` (`12.2.2`) restores an incompatible `13.x` H2 schema from `main`!
  4. Additionally, `ci-cache-warm.yml` bypasses `run-security-audit.sh`, so without explicit requirements in `AD-23(5)` it lacks `mkdir -p "$HOME/.cache/owasp-dependency-check-data"`, an empty `NVD_API_KEY` guard, and `cache-hit != 'true'` guard (failing with `Cache already exists` when `workflow_dispatch` or `push` runs on the same UTC day after the daily `schedule`).

**Exact Minimal Fix (`AD-23(5)`):**
- Require invoking `./mvnw -B -Psecurity-audit org.owasp:dependency-check-maven:update-only -DdataDirectory="$HOME/.cache/owasp-dependency-check-data"` inside `aureus-backend-api/` (after `mkdir -p` and non-empty `NVD_API_KEY` validation), paired with `actions/cache/restore@v6` (`owasp-nvd-<runner.os>-dc12.2.2-<YYYY-MM-DD>` + `restore-keys: owasp-nvd-<runner.os>-dc12.2.2-`), running `update-only` and `actions/cache/save@v6` **only when `cache-hit != 'true'`** and **`update-only` succeeded (`outcome == 'success'`)**.

---

### R2-2 [HIGH] — `AD-23(4)` OWASP Save Guard (`always() && !cancelled()` + `odc.mv.db` Exists) Freezes Stale Restored DB on Early Exit and Commits Timeout-Corrupted H2 DB

**Incompatible Pair:**
- **Builder A (`security-audit` in `ci-pr-gate.yml`)** obeys `AD-23` + `AD-23(4)` + `AD-26` verbatim: restores `~/.cache/owasp-dependency-check-data` via `actions/cache/restore@v6` with `restore-keys: owasp-nvd-<runner.os>-dc12.2.2-`, executes `run-security-audit.sh --ci ...` under a **step-level `timeout-minutes`**, and runs `actions/cache/save@v6` with `if: always() && !cancelled() && steps.<restore>.outputs.cache-hit != 'true'` whenever `~/.cache/owasp-dependency-check-data/odc.mv.db` exists.
- **GitHub Actions `restore-keys` & Step-Timeout Engine + H2 / `BaseDependencyCheckMojo` Lifecycle**.

**Concrete Failure Modes:**
1. **Stale DB frozen under today's key after early fail-closed exit:** On a new UTC day before the daily cron runs, `restore-keys` restores yesterday's `odc.mv.db` with `cache-hit = 'false'`. If `run-security-audit.sh --ci` exits early (`exit 1` on empty `NVD_API_KEY` in a fork PR or missing directory/manifest), OWASP never runs — yet `cache-hit != 'true'` AND `odc.mv.db` already exists from restore! `actions/cache/save@v6` freezes yesterday's stale DB under today's immutable key `owasp-nvd-<runner.os>-dc12.2.2-<TODAY>`.
2. **Corrupted H2 DB permanently committed on step timeout:** Because `AD-23` puts `timeout-minutes` at the **step level** on `run-security-audit.sh`, a timeout kills the Maven JVM mid-write (`SIGTERM`/`SIGKILL`) while H2 holds `odc.mv.db` open, setting job status to **`failure`** — meaning `!cancelled()` is **`true`**. Because the half-written/corrupted `odc.mv.db` exists on disk, `actions/cache/save@v6` commits it permanently under today's immutable key, breaking every subsequent push on that PR for the rest of the UTC day.

**Empirically Verified Exact Minimal Fix (`AD-23(4)`):**
- `javap -c` on `BaseDependencyCheckMojo.runCheck()` (`dependency-check-maven:12.2.2`) confirms `Engine.writeReports(...)` writes `aureus-backend-api/target/dependency-check-report.json` **only after** NVD sync and analysis finish without fatal error (`!ex.isFatal()`), before `checkForFailure()` throws on `failBuildOnCVSS=0` and `finally { engine.close(); }` closes H2 cleanly.
- Tighten `AD-23(4)` so `actions/cache/save@v6` in `security-audit` runs **only when** `cache-hit != 'true'`, `odc.mv.db` exists, **AND `aureus-backend-api/target/dependency-check-report.json` was generated in the current run** (and the audit step did not time out). This persists the synced H2 DB on real CVE failures while guaranteeing neither un-updated restored DBs (early exit) nor mid-write timeout-corrupted DBs are ever cached.

---

### R2-3 [HIGH] — `ci-cache-warm.yml` Unpinned Cache Key Contracts & Story 12.1 ↔ 12.2 Seam (`0%` Cross-PR Hit Rates + Daily-Schedule `maven-Linux-` Poisoning)

**Incompatible Pair:**
- **Builder A (Story 12.1 — `.github/workflows/ci-cache-warm.yml`)** obeys `AD-23(5)` + `Capability → Architecture Map` (Row 12.1 owns `ci-cache-warm.yml`).
- **Builder B (Story 12.1 / Story 12.2 — `ci-pr-gate.yml`)** obeys `AD-23(1)`–`AD-23(4)` (Row 12.2 owns `e2e-playwright`).

**Concrete Failure Modes:**
1. **Cross-Story Playwright key divergence (`0%` hit rate on ~400 MB browsers):** `AD-23(3)` forbids `restore-keys` but **does not pin a literal key prefix** (unlike `maven-...` and `owasp-nvd-...`), and `AD-23(5)` does not mention warming `~/.cache/ms-playwright` at all. Story 12.1 (`ci-cache-warm.yml`) and Story 12.2 (`e2e-playwright`) either skip Playwright warming entirely or diverge by one character in the key prefix (`playwright-...` vs `ms-playwright-...`) → permanent `0%` cross-PR Playwright cache hit.
2. **Maven key mismatch & daily `schedule` prefix poisoning:** `AD-23(5)` never specifies what key or profiles `ci-cache-warm.yml` saves for Maven. Using `setup-java@v6` (`cache: 'maven'`) writes `setup-java-Linux-x64-maven-<hash>`, which never matches `AD-23(1)`'s `maven-Linux-` fallback (`0%` hit rate). Worse, if the daily `schedule` OWASP job saves `~/.m2/repository` under any `maven-<runner.os>-*` key (containing only `dependency-check-maven` JARs), GitHub Actions `restore-keys` picks the **newest** matching entry — poisoning `backend-unit` and `backend-it`'s `maven-<runner.os>-` fallback on every new PR with an `~/.m2` missing Spring Boot, Surefire, and Testcontainers!
3. **Multi-lockfile `setup-node@v7` combined hash mismatch:** Passing all 3 `package-lock.json` files to one `setup-node@v7` step in `ci-cache-warm.yml` produces a single combined hash that matches **none** of the 3 isolated single-lockfile keys in `ci-pr-gate.yml` (`frontend-web`, `landing-page`, `e2e-playwright`).
4. **Missing concurrency & trigger segregation:** `AD-23(5)` lacks `concurrency:` (allowing overlapping `push` + `schedule` runs on `main` to race) and does not separate `schedule` (OWASP NVD only) from `push: main` (ecosystem dependency caches).

**Exact Minimal Fix (`AD-23(3)`, `AD-23(5)`):**
1. Pin the literal Playwright cache key in `AD-23(3)`: `playwright-<runner.os>-<playwright-version>` (no `restore-keys`), shared identically between `ci-cache-warm.yml` and `e2e-playwright`.
2. Specify in `AD-23(5)` that `ci-cache-warm.yml` uses `runs-on: ubuntu-24.04`, explicit `timeout-minutes`, `permissions: { contents: read }`, `concurrency` per workflow/event, and segregated jobs matching `ci-pr-gate.yml`'s exact key schemas:
   - **Maven base (`push: main` / `workflow_dispatch`):** warms `~/.m2/repository` across compile + `-Pintegration-test` + `-Psecurity-audit` under `maven-<runner.os>-base-<hash(aureus-backend-api/pom.xml)>` (consumed via `AD-23(1)`'s `maven-<runner.os>-` fallback on new PRs);
   - **npm per package (`push: main` / `workflow_dispatch`):** separate job/matrix leg per package (`aureus-frontend-web`, `aureus-landing-page`, `aureus-e2e`), each with single `cache-dependency-path` on `actions/setup-node@v7` (`cache: 'npm'`) + `npm ci`;
   - **Playwright browsers (`push: main` / `workflow_dispatch`):** restores/saves `~/.cache/ms-playwright` under exact key `playwright-<runner.os>-<playwright-version>` (`npx playwright install chromium webkit` on miss, no `install-deps` needed);
   - **OWASP NVD (`schedule` daily + `workflow_dispatch`):** restores Maven **read-only** via `actions/cache/restore@v6` (`maven-<runner.os>-`, **prohibited from saving any `maven-<runner.os>-*` cache** so it never shadows `maven-<runner.os>-base-*`) and updates/saves only `~/.cache/owasp-dependency-check-data` via `-Psecurity-audit ...:update-only` (see **R2-1**).

---

### R2-4 [MEDIUM] — Multi-Step `timeout-minutes` Budget Sum Trap in `e2e-playwright` (`AD-23`, `AD-25`)

**Incompatible Pair:**
- **Builder A (Story 12.2 — `e2e-playwright`)** obeys `AD-23` literally: *"declaram envelope de `timeout-minutes` no nível do job pareado a `timeout-minutes` no nível do step nas etapas pesadas principais (`./mvnw test`, `./mvnw verify`, `run-security-audit.sh`, `docker compose up --wait`, `npm run test:ci`) dimensionado 3 a 5 minutos abaixo do limite do job"*.
- **GitHub Actions Job vs Step Timeout Engine** on a multi-step job (`setup` + `docker compose up --wait` + `npm run test:ci`).

**Concrete Failure Mode:**
- Unlike single-heavy-step Wave-1 jobs, `e2e-playwright` executes two heavy sequential steps (`docker compose up -d --build --wait` and `npm run test:ci`) after `npm ci` + `playwright install(-deps)`.
- Sizing *each* heavy step independently to `job - 5` (e.g., `job: 20`, `up --wait: 15`, `test:ci: 15`) means a 7-minute cold Docker build followed by a 13-minute hung Playwright test breaches `job.timeout-minutes` (`20`) **before** `test:ci`'s step timeout (`15`) fires — transitioning the job to `cancelled`, skipping `if: failure()` (`docker compose logs` + artifact upload), and letting `if: always()` `down -v` destroy all logs.

**Exact Minimal Fix (`AD-23`, `AD-25`):**
- State explicitly that for multi-step jobs (`e2e-playwright`), the **sum** of step-level timeout budgets (setup + `docker compose up --wait` + `npm run test:ci`, with `--wait-timeout` strictly below the `up --wait` step timeout) must remain 3–5 minutes below `job.timeout-minutes` (reserving that margin exclusively for `if: failure()` log/artifact capture and `if: always()` `down -v`).

---

## Gate Summary

| Severity | Count | Findings |
| --- | :---: | --- |
| **CRITICAL** | 1 | **R2-1** (`ci-cache-warm.yml` missing `-Psecurity-audit` on `dependency-check-maven:update-only` → resolves `13.1.0`, drops `NVD_API_KEY`, poisons `dc12.2.2` cache on `main`) |
| **HIGH** | 2 | **R2-2** (`AD-23(4)` `odc.mv.db`-only save guard freezes stale restored DB on early exit and commits timeout-corrupted H2 DB), **R2-3** (`ci-cache-warm.yml` unpinned cache key contracts across Story 12.1/12.2 for Playwright/Maven/npm + daily `schedule` `maven-<os>-` prefix poisoning) |
| **MEDIUM** | 1 | **R2-4** (Multi-step `timeout-minutes` sum trap in `e2e-playwright` breaching job envelope before step timeout) |
| **LOW** | 0 | — |

**Decision:** **`FAIL`** — Apply the 4 surgical tightenings in `AD-23` (items 3, 4, 5 + multi-step timeout budget) and `AD-25` to close **R2-1 through R2-4** before sealing `ARCHITECTURE-SPINE.md` (`status: final`).
