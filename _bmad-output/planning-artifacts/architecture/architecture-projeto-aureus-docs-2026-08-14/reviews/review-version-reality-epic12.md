# Version & Reality Check Review — Architecture Spine (Epic 12 Gate)

- **Target reviewed:** `_bmad-output/planning-artifacts/architecture/architecture-projeto-aureus-docs-2026-08-14/ARCHITECTURE-SPINE.md` (updated `2026-12-25`; Epic 12 scope: `AD-22`–`AD-27`, `Stack`, `Structural Seed`, `Capability → Architecture Map`, `Deferred`)
- **Codebase files cross-checked:** `.gitignore`, `aureus-backend-api/pom.xml`, `aureus-backend-api/.mvn/wrapper/maven-wrapper.properties`, `aureus-backend-api/dependency-check-suppressions.xml`, `aureus-frontend-web/package.json`, `aureus-frontend-web/package-lock.json`, `aureus-scripts/run-security-audit.sh`, `aureus-scripts/run-unit-tests.sh`, `CONTRIBUTING.md`, `_bmad-output/planning-artifacts/roteiro-epicos-v1-finalizacao.md`, `_bmad-output/specs/spec-epico-9/SPEC.md`, `_bmad-output/specs/spec-epico-10/SPEC.md`, `_bmad-output/specs/spec-epico-10/verification-matrix.md`, `_bmad-output/test-artifacts/test-design-epic-9.md`
- **Reviewer role:** Version & Reality Check Reviewer (`finalize_reviewers[0]` — BMad Architecture Reviewer Gate)
- **Verification date:** `2026-12-25`
- **Overall Verdict:** **`PASS WITH FIXES`** *(All 6 GitHub Action major versions, runner pinning, Node 24 runtime transition, Maven Surefire/Failsafe invocation, OWASP CLI properties, `npm audit` without `node_modules`, `.gitignore` negation, and GitHub Ruleset parameters are verified accurate as of Dec 2026. **0 CRITICAL**, **2 HIGH**, **4 MEDIUM**, and **4 LOW** concrete tooling/brownfield defects and traps require small surgical fixes in `AD-23`, `AD-25`, `AD-26`, and `AD-27` before finalizing.)*

---

## Executive Verification Matrix

| Area Verified | Status | Evidence Summary |
| --- | --- | --- |
| **1. GitHub Actions major versions & Node 24 runtime (`AD-22`, `AD-23`, `Stack`)** | **PASS (minor traps noted)** | All 6 pinned majors are the real latest Node-24 lines in Dec 2026: `actions/checkout@v7` (Jun 2026), `actions/setup-java@v6` (Aug 2026; `v6.3.0` Nov 2026 made `problem-matcher` opt-in), `actions/setup-node@v7` (Dec 2026; removed dummy `NODE_AUTH_TOKEN` fallback), `actions/cache@v6` (Jun 2026; includes `/restore` & `/save`), `actions/upload-artifact@v7` (Oct 2026; works with `contents: read`), `dorny/paths-filter@v4` (`v4.0.3`, `picomatch` `dot: true` by default). Node 20 removal on GitHub runners (Sep 23, 2026) confirmed. |
| **2. Runner OS & Docker Compose v2 (`AD-23`, `AD-25`, `Stack`)** | **NEEDS FIX (MEDIUM)** | `ubuntu-latest` migrated to `ubuntu-26.04` (Java 25 default); pinning `ubuntu-24.04` is verified right. Docker Compose v2 (`docker compose`) is preinstalled on `ubuntu-24.04`. **Trap:** `docker compose up -d --build --wait` defaults to an infinite wait timeout and treats services without a `healthcheck` (e.g., Nginx `gateway`) as ready immediately upon `running` (see **F-4**). |
| **3. Maven Surefire / Failsafe command vs `pom.xml` (`AD-24`)** | **PASS (empirically verified)** | Verified on real `aureus-backend-api/pom.xml` (Spring Boot `4.1.1`, Maven `3.9.16`, `surefire:3.5.6`, `failsafe:3.5.6`): `./mvnw -B test -Dtest='!*' -Dsurefire.failIfNoSpecifiedTests=false` ran **0 unit tests** and exited `0` (`BUILD SUCCESS` in `2.2s`). `help:describe` confirms Failsafe `3.5.6` binds its filter to `it.test` (not `test`), so `-Pintegration-test` (`skipITs=false`) runs all `*IT.java` cleanly without changing `pom.xml` (whereas `-DskipTests` would skip Failsafe too). |
| **4. OWASP `dependency-check-maven` `12.2.2` & `pom.xml` (`AD-23`, `AD-26`)** | **NEEDS FIX (HIGH)** | `help:describe` on `org.owasp:dependency-check-maven:12.2.2` confirms user properties `-DdataDirectory` and `-DnvdValidForHours`, `failBuildOnCVSS=0`, and report outputs `target/dependency-check-report.{html,json}`. **Defect found:** `aureus-backend-api/pom.xml:235` uses `<nvdApiKey>${env.NVD_API_KEY}</nvdApiKey>`, which triggers `GHSA-qqhq-8r2c-c3f5` and empirically leaves literal `${env.NVD_API_KEY}` unexpanded when unset locally (causing NVD HTTP 404). Also, combined `actions/cache@v6` discards the ~300 MB NVD DB on job failure and `AD-23(4)` needs `restore-keys` + `mkdir -p` (see **F-1**, **F-2**). |
| **5. `npm audit --audit-level=high` without `node_modules` & `run-security-audit.sh` (`AD-26`)** | **NEEDS FIX (MEDIUM)** | Empirically verified on Node `v24.14.1` / npm `11.19.0`: `npm audit --audit-level=high` works with only `package.json` + `package-lock.json` (zero `node_modules`). Confirmed both real codebase defects cited in `AD-26`: `git ls-files -s aureus-scripts/run-security-audit.sh` is `100644` (not executable) and lines 144–146 swallow `npm audit` failures when `AUDIT_BACKEND=true`. **Brownfield finding:** current `aureus-frontend-web/package-lock.json` fails `npm audit --audit-level=high` right now with **7 vulnerabilities (1 critical, 3 high, 3 moderate)** (see **F-6**); also `AD-23` omits explicit `setup-node@v7` on `security-audit` (see **F-3**). |
| **6. Playwright browser caching & Epic 9/10 E2E contract (`AD-23`, `AD-25`)** | **NEEDS FIX (HIGH)** | `~/.cache/ms-playwright` path, `npx playwright install chromium webkit` (miss only), and `npx playwright install-deps chromium webkit` (every run via passwordless `sudo` on `ubuntu-24.04`) are verified right. All E2E ports (`18088`/`18089`), projects (`Desktop Chromium 1280x800`, `Mobile WebKit 390x844`), and scenario IDs (`9.2-PERF-001`, `9.3-EXP-001`, `10.1-E2E-001`, `10.1-E2E-002`, `10.2-E2E-001`) match `SPEC-epico-9`, `SPEC-epico-10`, and `test-design-epic-9.md`. **Defect:** combined `actions/cache@v6` discards ~400 MB downloaded browsers if E2E specs fail on a cache-miss run (see **F-2**). |
| **7. GitHub Rulesets & `CI Gate` aggregator (`AD-22`, `AD-27`)** | **NEEDS FIX (MEDIUM)** | Verified: `required_approving_review_count: 0`, `strict_required_status_checks_policy: true`, and status check context matching job `name:` (`CI Gate`, not job ID `ci-gate`) all match GitHub Rulesets REST API/UI behavior. `if: always()` + rejecting `cancelled` inside `ci-gate` is strictly safer than `if: always() && !cancelled()` (which produces a `skipped` check). **Gaps:** GitHub Rulesets on Free plan require a **public** repository (private returns `403`); pin `integration_id: 15368` (GitHub Actions) and enforce global uniqueness of job name `CI Gate` (see **F-5**). |
| **8. `.gitignore` `.github/*` + `!.github/workflows/` (`AD-22`)** | **PASS (empirically verified)** | Empirically verified with `git check-ignore -v` and `git status --ignored -s`: tracks both `.github/workflows/ci-pr-gate.yml` and nested `.github/workflows/nested/sub.yml`, while keeping `.github/copilot-instructions.md` and `.github/prompts/*` ignored. |

---

## Tiered Findings

### [HIGH] F-1 — `aureus-backend-api/pom.xml` Uses `<nvdApiKey>${env.NVD_API_KEY}</nvdApiKey>` (`GHSA-qqhq-8r2c-c3f5` & Unset-Variable Literal Bug)

- **Affected decision:** `AD-26` (and `aureus-backend-api/pom.xml:235`)
- **Verified evidence:**
  - `aureus-backend-api/pom.xml:235` declares `<nvdApiKey>${env.NVD_API_KEY}</nvdApiKey>` inside the `security-audit` profile.
  - Empirically running `env -u NVD_API_KEY ./mvnw -B help:effective-pom -Psecurity-audit` outputs the **unexpanded literal string** `<nvdApiKey>${env.NVD_API_KEY}</nvdApiKey>`. When a developer runs `./aureus-scripts/run-security-audit.sh` locally without `NVD_API_KEY` (which the script explicitly permits with a warning note), `dependency-check-maven` sends the literal string `"${env.NVD_API_KEY}"` as the `apiKey` HTTP header to NIST NVD, causing an HTTP `404` Invalid API Key failure instead of falling back to unauthenticated rate-limited sync.
  - Empirically running `./mvnw -B help:describe -Dplugin=org.owasp:dependency-check-maven:12.2.2 -Dgoal=check -Ddetail` prints directly from `CheckMojo`:
    > `nvdApiKey`: *"The parameters `nvdApiKeyEnvironmentVariable` or `nvdApiServerId` should be used instead otherwise Maven debug logging could expose the API Key (see `GHSA-qqhq-8r2c-c3f5`)."*
    > `nvdApiKeyEnvironmentVariable`: *"This is the recommended option to pass the API key in CI builds."*
- **Impact:** Local runs of `run-security-audit.sh` without `NVD_API_KEY` break with an NVD `404` error, and any Maven debug invocation (`-X` / `effective-pom`) exposes the secret key in clear text (`GHSA-qqhq-8r2c-c3f5`).
- **Concrete fix in `AD-26`:**
  - Require updating `aureus-backend-api/pom.xml` (Story 12.1) to replace `<nvdApiKey>${env.NVD_API_KEY}</nvdApiKey>` with `<nvdApiKeyEnvironmentVariable>NVD_API_KEY</nvdApiKeyEnvironmentVariable>`, keeping fail-closed validation of non-empty `NVD_API_KEY` in `run-security-audit.sh --ci` and allowing clean unauthenticated fallback locally when unset.

---

### [HIGH] F-2 — Combined `actions/cache@v6` Discards Cold OWASP NVD & Playwright Caches on Job Failure, and `AD-23(4)` Omits OWASP `restore-keys` & `mkdir -p`

- **Affected decisions:** `AD-23` (items 3 and 4), `AD-26`
- **Verified evidence:**
  - `AD-23` specifies the combined `actions/cache@v6` action for both `~/.cache/ms-playwright` (~400 MB Chromium + WebKit binaries) in `e2e-playwright` and `~/.cache/owasp-dependency-check-data` (~300 MB NVD H2 DB) in `security-audit`.
  - GitHub Actions skips `actions/cache@v6`'s post-job save step whenever any prior step in the job fails. On a cache miss or time-windowed cache key rollover:
    1. If `security-audit` downloads the full NVD H2 DB and then fails on a CVE (in either OWASP or `npm audit`), the downloaded NVD DB is thrown away — every subsequent retry while fixing the CVE pays another full cold NVD download.
    2. If `e2e-playwright` downloads Chromium + WebKit on a Playwright version bump and then fails an E2E spec, the ~400 MB browser binaries are discarded and re-downloaded on every retry.
  - Both `actions/cache/restore@v6` and `actions/cache/save@v6` exist in `v6` (Node 24 runtime) specifically to solve this lifecycle problem.
  - Furthermore, in `AD-23(4)`:
    1. Without an explicit `restore-keys` prefix (e.g., `owasp-nvd-12.2.2-`), a time-windowed primary key (daily/weekly rollover) performs a full cold NVD download on every rollover instead of restoring the previous H2 DB for a fast incremental delta update.
    2. On a cold cache miss, `$HOME/.cache/owasp-dependency-check-data` does not exist yet on the runner; `dependency-check-maven` can fail when `-DdataDirectory` points to a non-existent path unless created beforehand.
- **Concrete fix in `AD-23` and `AD-26`:**
  1. In `AD-23(3)` (`e2e-playwright`): use `actions/cache/restore@v6` (strict key without `restore-keys`) before `npx playwright install chromium webkit`, and `actions/cache/save@v6` immediately after `npx playwright install` (guarded by `cache-hit != 'true'`) so browser binaries persist even if E2E specs subsequently fail.
  2. In `AD-23(4)` (`security-audit`): use `actions/cache/restore@v6` with a time-windowed primary key **paired with a `restore-keys` prefix scoped to the `dependency-check-maven` version** (enabling incremental NVD updates across rollovers), plus `actions/cache/save@v6` running with `if: ${{ !cancelled() && steps.<nvd-restore>.outputs.cache-hit != 'true' }}` (only if the data directory was populated, i.e., not after an early `NVD_API_KEY`-missing exit) so the refreshed NVD H2 DB persists even when CVEs fail the job.
  3. In `AD-26`: require `run-security-audit.sh` to run `mkdir -p "${DATA_DIR}"` whenever `--data-dir` is supplied before invoking Maven.

---

### [MEDIUM] F-3 — `AD-23` Prohibits Preinstalled Runner Node but Omits Explicit `actions/setup-node@v7` on `security-audit`

- **Affected decisions:** `AD-23`, `AD-26`
- **Verified evidence:**
  - `AD-23` states: *"é proibido depender de Java/Node pré-instalados na imagem base do runner"*.
  - In `AD-23`'s cache breakdown, `(1) Maven` lists `(backend-unit, backend-it, security-audit)` with `actions/setup-java@v6`, while `(2) npm por pacote` lists only `(frontend-web, landing-page, e2e-playwright)` with `actions/setup-node@v7` + `cache: 'npm'`.
  - `security-audit` invokes `run-security-audit.sh`, which runs `npm audit --audit-level=high` inside `aureus-frontend-web/` and `aureus-landing-page/` without `npm ci`. Because `security-audit` is omitted from `(2)`, an implementer may either forget `actions/setup-node@v7` (violating `AD-23` by silently using the runner's preinstalled Node) or copy `cache: 'npm'` without a matching lockfile / with two lockfiles unnecessarily.
- **Concrete fix in `AD-23`:**
  - State explicitly that `security-audit` configures **both** `actions/setup-java@v6` (`distribution: 'temurin'`, `java-version: '21'`, `cache: 'maven'`, `cache-dependency-path: aureus-backend-api/pom.xml`) **and** `actions/setup-node@v7` (`node-version: '24'`, **without** `cache: 'npm'`, as it does not install `node_modules`).

---

### [MEDIUM] F-4 — `AD-25` `docker compose up -d --build --wait` Lacks `--wait-timeout` and Explicit Nginx `gateway` Readiness Contract

- **Affected decision:** `AD-25` (referencing `AD-9`, `docker-compose.e2e.yml`)
- **Verified evidence:**
  - On `ubuntu-24.04` runners (Docker Compose v2), `docker compose up -d --build --wait` waits **only** for services that declare a `healthcheck` (`postgres`, `mock-oidc`, `backend`) and considers any service without a `healthcheck` (`gateway` Nginx) ready immediately once `running`.
  - By default, `--wait` uses an infinite `--wait-timeout`. On a constrained 2-vCPU GitHub-hosted runner, if a container stalls before healthy, omitting `--wait-timeout` hangs the step until the job's `timeout-minutes` kills the job abruptly — potentially cutting off or complicating the `if: failure()` log-capture and artifact-upload steps.
  - Additionally, if `gateway` in `docker-compose.e2e.yml` does not either depend on `backend: condition: service_healthy` or define its own healthcheck, Nginx can start before `backend` is healthy/ready.
- **Concrete fix in `AD-25`:**
  - Specify `--wait-timeout` on `docker compose -f docker-compose.e2e.yml up -d --build --wait --wait-timeout <N>` (e.g., `180` seconds, well below `timeout-minutes`) so startup failures terminate deterministically and flow cleanly into the `if: failure()` `docker compose logs --no-color` + `actions/upload-artifact@v7` diagnostic step.
  - Note that `docker-compose.e2e.yml` must guarantee `gateway` is reachable on `http://localhost:18088` after `--wait` completes (via `depends_on: backend: condition: service_healthy` and/or a `gateway` healthcheck).

---

### [MEDIUM] F-5 — `AD-27` GitHub Ruleset Operational Constraints: Public Repo on Free Plan, `integration_id: 15368`, and Unique `CI Gate` Name

- **Affected decision:** `AD-27` (and `AD-22`)
- **Verified evidence:**
  - Verified against GitHub REST API / Repository Rulesets docs:
    1. **Plan/visibility constraint:** Repository Rulesets (and Classic Branch Protection) are available on **GitHub Free only for public repositories**; private repositories require GitHub Pro, Team, or Enterprise Cloud (attempting to apply a Ruleset to a private Free repo fails with `403 Forbidden`). While `AD-15` references `https://github.com/guilhermepagio/projeto-aureus` as a public portfolio link, `AD-27` does not record that public visibility (or a paid plan) is a hard precondition for Story 12.2.
    2. **Check source binding (`integration_id`):** In `required_status_checks`, leaving the expected source unconstrained allows any app/status matching `"CI Gate"` to satisfy the rule; selecting **GitHub Actions** (`integration_id: 15368` via REST API) cryptographically binds the required check to GitHub Actions.
    3. **Job-name uniqueness:** GitHub Rulesets evaluate the job `name:` (`CI Gate`, not job ID `ci-gate`) globally across all workflows in the repository. No future workflow (including Epic 13 CD workflows) may declare a job named `CI Gate`.
- **Concrete fix in `AD-27`:**
  - Record (a) expected source pinned to **GitHub Actions** (`integration_id: 15368`), (b) prohibition against reusing the job name `CI Gate` in any other workflow (e.g., Epic 13 CD), and (c) the precondition that the repository must be **public** (if on GitHub Free) or on GitHub Pro+ to enforce Rulesets in Story 12.2.

---

### [MEDIUM] F-6 — Brownfield Readiness: `aureus-frontend-web/package-lock.json` Currently Fails `npm audit --audit-level=high` (7 CVEs Including 1 Critical & 3 High)

- **Affected decisions:** `AD-26`, `AD-22` (operational impact on Story 12.1)
- **Verified evidence:**
  - Empirically copied `aureus-frontend-web/package.json` and `aureus-frontend-web/package-lock.json` (dated Nov 29, 2026) to an isolated directory without `node_modules` and executed `npm audit --audit-level=high` on Node `v24.14.1` / npm `11.19.0`:
    - **Exit code:** `1`
    - **Summary:** `7 vulnerabilities (3 moderate, 3 high, 1 critical)`
    - **Critical:** `vite` (`8.2.0` — 7 advisories including RCE/middleware/fs bypass)
    - **High:** `react-router` / `react-router-dom` (`7.18.2` — 6 advisories), `undici` (8 advisories), `parse5` (1 advisory)
    - **Moderate:** `@vitest/mocker` / `vitest` (`4.1.11` — 2 advisories)
  - Because `AD-22` triggers `security-audit` on `.github/workflows/**` changes, the very first PR introducing `.github/workflows/ci-pr-gate.yml` (Story 12.1) will execute `npm audit --audit-level=high` against `aureus-frontend-web/` and **immediately fail** unless those dependencies are updated first (during Epics 8/10 or as an explicit prerequisite of Story 12.1).
- **Concrete fix:**
  - Keep `--audit-level=high` in `AD-26` (the policy is working as intended), and add a brief readiness note in `Deferred` (Épico 12) flagging that Story 12.1 requires `aureus-frontend-web/` (and `aureus-landing-page/` once created in Epic 11) to be clean of `high`/`critical` `npm audit` findings before `CI Gate` can turn green on the Epic 12 PR.

---

### [LOW] F-7 — `actions/setup-java@v6` (`>= v6.3.0`) Made Java Problem Matchers Opt-In (`problem-matcher: true`)

- **Affected decision:** `AD-23`
- **Verified evidence:** Starting with `actions/setup-java@v6.3.0` (Nov 13, 2026), Java compiler/exception problem matchers are no longer registered by default.
- **Advisory:** Not breaking. If inline PR annotations for `javac` compilation errors are wanted in `backend-unit`/`backend-it`, pass `problem-matcher: true` in `actions/setup-java@v6` during Story 12.1.

---

### [LOW] F-8 — `dorny/paths-filter@v4` Operational Details (`actions/checkout`, `picomatch` Quoting, `if: always()` Confirmation)

- **Affected decision:** `AD-22`
- **Verified evidence:**
  - On `pull_request` events with inline `filters:`, `dorny/paths-filter@v4` (`v4.0.3`) queries the GitHub REST API (`permissions: pull-requests: read`) and does **not** need `actions/checkout@v7` in the `changes` job (skipping checkout makes `changes` faster; checkout is only required if `filters` points to an external file).
  - Because `v4` uses `picomatch` (`dot: true` by default), `.github/workflows/**` matches reliably; YAML filter entries starting with `*` must always be quoted (e.g., `'*.md'`). Keep `list-files` at default `none` to avoid PR filename command-injection vectors.
  - Confirmed `AD-22`'s `ci-gate` choice of `if: always()` (explicitly rejecting `cancelled` inside the step) is **safer** than `if: always() && !cancelled()`: while `if: always()` spends ~10–20s spinning up `ci-gate` to mark a superseded/cancelled run red, `if: always() && !cancelled()` causes GitHub to report `CI Gate` as `skipped`, which branch protection/rulesets can interpret as neutral/passing. Keep `if: always()`.

---

### [LOW] F-9 — `actions/upload-artifact@v7` Missing-Files Handling on Early Job Failures

- **Affected decisions:** `AD-24`, `AD-26`
- **Verified evidence:** `actions/upload-artifact@v7` defaults to `if-no-files-found: warn` (does not fail the step) and works with top-level `permissions: contents: read`.
- **Advisory:** On early failures (Java compilation error before Surefire/Failsafe creates `target/*-reports/`, or `security-audit` exiting fail-closed before OWASP generates `target/dependency-check-report.*`), setting `if-no-files-found: ignore` on those conditional `if: failure()` upload steps avoids noisy warning annotations.

---

### [LOW] F-10 — Minor Version Currency Awareness (`dependency-check-maven` & `@playwright/test`)

- **Affected section:** `Stack`
- **Verified evidence:**
  - `org.owasp:dependency-check-maven` `12.2.2` in `Stack` accurately matches `aureus-backend-api/pom.xml:229`. Latest on Maven Central as of Dec 2026 is `13.1.0` (non-blocking; keep `12.2.2` documented until `pom.xml` is deliberately upgraded).
  - `@playwright/test` `1.65.2` in `Stack` matches Epic 9 planning (`SPEC-epico-9`). Latest on npm as of Dec 2026 is `1.66.1` (out of Epic 12 scope; non-blocking).
  - For Playwright version extraction in `AD-23(3)`, extracting via `node -p "require('./aureus-e2e/node_modules/@playwright/test/package.json').version"` (after `npm ci`) guarantees the cache key matches the exact installed Playwright binary revision without hashing unrelated `package-lock.json` changes.
