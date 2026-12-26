# Round 2 Rubric & Version-Reality Verification — Architecture Spine (Épico 12 Gate)

- **Target reviewed:** `ARCHITECTURE-SPINE.md` (`updated: "2026-12-25"`, `status: draft`, Épico 12 update — `AD-9`, `AD-10`, `AD-22`–`AD-27`, Mermaid, `Stack`, `Structural Seed`, `Capability → Architecture Map`, `Deferred`)
- **Round 1 reports verified:** `review-rubric-epic12.md`, `review-version-reality-epic12.md`, `review-reconcile-epic12.md`
- **Deterministic lint (`lint_spine.py`):** `ok: true` (`0` findings)
- **Date:** `2026-12-25`
- **Verdict:** **`PASS WITH FIXES`** *(All Round 1 High, Medium, and Low findings across all 3 reports are cleanly resolved. Forensic verification of newly added Round 2 technical commitments uncovered **0 Critical**, **1 High**, **2 Medium**, and **1 Low** remaining findings — all localized in the new `AD-23(4)` / `AD-23(5)` OWASP & `ci-cache-warm.yml` cache mechanics — requiring one small surgical edit before flipping `status: final`.)*

---

## 1. Round 1 Closure Audit (All 3 Reviews)

| Source Review | Findings Tracked | Status in Round 2 `ARCHITECTURE-SPINE.md` |
| --- | --- | --- |
| `review-rubric-epic12.md` | **4 High** (`H-1`–`H-4`), **3 Medium** (`M-1`–`M-3`), **3 Low** (`L-1`–`L-3`) | **ALL RESOLVED** — `test:ci` Compose-free pinned in `AD-10`/`AD-25` & removed from `Deferred` (`H-1`); HTML `open: 'never'`, JUnit `aureus-e2e/test-results/results.xml`, `docker-compose.log` capture before `down -v` (`H-1`); `--ci` fail-closed on missing dirs/manifests + fail-fast `NVD_API_KEY` at startup + `-b/-f/-l` semantics (`H-2`); `setup-node@v7` without `cache: 'npm'` in `security-audit` + daily UTC OWASP key + plugin-scoped `restore-keys` (`H-3`); Nginx `depends_on: backend (service_healthy)` + native non-`curl` healthcheck (`H-4`); `integration_id: 15368`, ban `"Any source"`, public repo precondition (`M-1`); clean Story 12.1 vs 12.2 incremental ownership (`M-2`); uniform `retention-days` + `if-no-files-found` and Epic 9 `Deferred` updated to `18088`/`18089` (`M-3`); root `CONTRIBUTING.md` path (`L-1`), timeless wording (`L-2`), accented Mermaid with docs fast-path (`L-3`). |
| `review-version-reality-epic12.md` | **2 High** (`F-1`–`F-2`), **4 Medium** (`F-3`–`F-6`), **4 Low** (`F-7`–`F-10`) | **ALL RESOLVED** *(with `F-7` `problem-matcher: true` and `F-10` version currency advisory-only)* — `pom.xml` `<nvdApiKeyEnvironmentVariable>NVD_API_KEY</nvdApiKeyEnvironmentVariable>` (`F-1`); split `actions/cache/restore@v6` + `actions/cache/save@v6` + `mkdir -p` (`F-2`); `setup-node@v7` on `security-audit` (`F-3`); `--wait-timeout <N>` + gateway readiness (`F-4`); Ruleset `integration_id: 15368`, unique `CI Gate`, public-repo note (`F-5`); brownfield `npm audit` CVE readiness note in `Deferred` (`F-6`); REST-only `paths-filter@v4` + `if: always()` without `!cancelled()` (`F-8`); `if-no-files-found: ignore`/`warn` (`F-9`); post-`npm ci` Playwright version extraction (`F-10`). |
| `review-reconcile-epic12.md` | **2 Medium** (`M-1`–`M-2`), **2 Low** (`L-1`–`L-2`) | **ALL RESOLVED** — `setup-node@v7` without `cache: 'npm'` (`M-1`), fail-closed missing dirs under `--ci` (`M-2`), Compose-free `test:ci` contract (`L-1`), and past-tense Epic 9 `Deferred` bullets (`18088`/`18089`) (`L-2`). |

---

## 2. Empirical Verification of Round 2 New Technical Commitments

| Commitment Verified | Method | Result |
| --- | --- | --- |
| `odc.mv.db` filename & path under `-DdataDirectory` (`dependency-check-maven` `12.2.2`) | Bytecode inspection (`javap`) of local `dependency-check-core-12.2.2.jar` (`DatabaseManager.getH2DataFile`, `dependencycheck.properties`) & `dependency-check-utils-12.2.2.jar` (`Settings.getDataFile`) | **VERIFIED** — `data.file_name=odc.mv.db`. When `-DdataDirectory` is an explicit path (not `[JAR]/...`), `Settings.getDataFile` returns `new File(dataDirectory)` directly (no `11.0/` subfolder), materializing `$HOME/.cache/owasp-dependency-check-data/odc.mv.db`. |
| `<nvdApiKeyEnvironmentVariable>NVD_API_KEY</nvdApiKeyEnvironmentVariable>` (`AD-26`) | Bytecode inspection (`javap`) of `BaseDependencyCheckMojo` (`12.2.2`) | **VERIFIED** — Reads `System.getenv("NVD_API_KEY")` via `setStringIfNotEmpty`, applies to both `CheckMojo` (`check`) and `UpdateMojo` (`update-only`), eliminates `GHSA-qqhq-8r2c-c3f5` and the unset literal `${env.NVD_API_KEY}` NVD 404 bug. |
| `org.owasp:dependency-check-maven:update-only` in `AD-23(5)` (`ci-cache-warm.yml`) | Empirical Maven execution on real `aureus-backend-api/pom.xml` (`./mvnw -B -o -Ddependency-check.skip=true org.owasp:dependency-check-maven:update-only` vs `-Psecurity-audit`) | **DEFECT FOUND (`R2-H1`)** — Without `-Psecurity-audit`, Maven fails offline (`PluginVersionResolutionException`) and online resolves the **latest** Maven Central version (`13.1.0`, not `12.2.2`) while ignoring `<nvdApiKeyEnvironmentVariable>` from the `security-audit` profile. |
| `actions/cache/restore@v6` + `actions/cache/save@v6` (`AD-23(3)`, `AD-23(4)`, `Stack`) | GitHub Actions v6 sub-action spec + lifecycle analysis | **MOSTLY VERIFIED (`R2-M1`, `R2-M2`)** — Both sub-actions exist in `@v6` (Node 24, ESM) and work with `permissions: contents: read`. However, `AD-23(4)`'s existence guard on `odc.mv.db` fails when `restore-keys` restored yesterday's DB before an early failure (`R2-M1`), and `AD-23(5)` has a Maven `restore-keys` shadowing trap + missing Playwright warm + missing `concurrency` (`R2-M2`). |
| `dorny/paths-filter@v4` job-level `permissions: pull-requests: read` without `contents: read` (`AD-22`) | GitHub Actions permission-override & REST-only verification | **VERIFIED** — Valid without `actions/checkout` (inline `filters:`, REST API only). |
| Step-level `timeout-minutes` 3–5 min below job-level `timeout-minutes` (`AD-23`) | GitHub Actions timeout/cancellation semantics | **VERIFIED** — Preserves `if: failure()` log capture & artifact uploads before job cancellation. |
| Mermaid diagrams (6 blocks), `Stack`, `Structural Seed`, `Capability → Architecture Map`, `Deferred`, cross-consistency with `AD-1`–`AD-21` & `SPEC-epico-9`/`10`/`11` | Automated parser + `lint_spine.py` + cross-read of `SPEC-epico-9`, `SPEC-epico-10`, `SPEC-epico-11` | **VERIFIED** — `lint_spine.py` `0` findings; all 6 Mermaid blocks valid and cleanly accented; zero contradictions with `C-1`–`C-3`, `AD-1`–`AD-21`, or Epic 9–11 specs (`test:ci` and Nginx healthcheck cleanly harden Epic 9 without conflict). |

---

## 3. Remaining Tiered Findings (Round 2)

### CRITICAL Findings

None.

---

### HIGH Findings

#### R2-H1 — `AD-23(5)` Omits `-Psecurity-audit` on `org.owasp:dependency-check-maven:update-only` in `ci-cache-warm.yml`

- **Location:** `ARCHITECTURE-SPINE.md` `AD-23` item `(5)`
- **Exact quote:** *"e mantém a base NVD aquecida via `schedule` diário + `workflow_dispatch` executando `org.owasp:dependency-check-maven:update-only` com `-DdataDirectory` e `secrets.NVD_API_KEY`."*
- **Empirical evidence:** In `aureus-backend-api/pom.xml:223–249`, `org.owasp:dependency-check-maven` (`12.2.2`) and `<nvdApiKeyEnvironmentVariable>NVD_API_KEY</nvdApiKeyEnvironmentVariable>` are declared **exclusively inside `<profile><id>security-audit</id>`**.
  - Without `-Psecurity-audit`: empirical `./mvnw -B -o -Ddependency-check.skip=true org.owasp:dependency-check-maven:update-only` fails with `PluginVersionResolutionException`; online on a GitHub runner, Maven resolves the **latest** plugin version from Maven Central (`13.1.0` instead of `12.2.2`, mismatching the `dc12.2.2` cache key and risking H2 schema incompatibility) **and** ignores `<nvdApiKeyEnvironmentVariable>NVD_API_KEY</nvdApiKeyEnvironmentVariable>`, running unauthenticated against NIST (`5 req/30s`, causing 20+ min timeouts).
  - With `-Psecurity-audit`: resolves exact `org.owasp:dependency-check-maven:12.2.2:update-only` and inherits `<nvdApiKeyEnvironmentVariable>NVD_API_KEY</nvdApiKeyEnvironmentVariable>` cleanly.
- **Concrete fix (`AD-23(5)`):** Explicitly require `./mvnw -B -Psecurity-audit org.owasp:dependency-check-maven:update-only` (in `aureus-backend-api`, after `mkdir -p "$HOME/.cache/owasp-dependency-check-data"`, passing `-DdataDirectory="$HOME/.cache/owasp-dependency-check-data"` and `env: NVD_API_KEY: ${{ secrets.NVD_API_KEY }}`, skipping cleanly if `NVD_API_KEY` is empty, and persisting via `actions/cache/restore@v6` + `actions/cache/save@v6` with the exact `owasp-nvd-<runner.os>-dc12.2.2-<YYYY-MM-DD>` / `owasp-nvd-<runner.os>-dc12.2.2-` keys of `AD-23(4)`).

---

### MEDIUM Findings

#### R2-M1 — `AD-23(4)` `odc.mv.db` Existence Check Does Not Prevent Saving Yesterday's Stale `restore-keys` DB on Early Exit

- **Location:** `ARCHITECTURE-SPINE.md` `AD-23` item `(4)`
- **Exact quote:** *"e executa `actions/cache/save@v6` em `always() && !cancelled()` quando houve miss e o banco `odc.mv.db` foi materializado (persistindo o banco sincronizado mesmo quando CVEs falharem o job, sem salvar diretório vazio em saída precoce por `NVD_API_KEY` ausente)"*
- **Why this fails on warm days:** Because `actions/cache/restore@v6` runs **before** `run-security-audit.sh` with `restore-keys: owasp-nvd-<runner.os>-dc12.2.2-`, on any day `D` after day `D-1` exists on `refs/heads/main`, `restore` produces `cache-hit == 'false'` **while writing day `D-1`'s `odc.mv.db` onto disk**. If `run-security-audit.sh --ci` then exits early (missing `NVD_API_KEY` on a fork PR, or transient NIST failure before Maven updates the DB), checking only file existence (`test -f .../odc.mv.db`) evaluates **true** and pins yesterday's stale DB to today's immutable key `owasp-nvd-<runner.os>-dc12.2.2-<D>`. Additionally, `hashFiles()` in GitHub Actions only resolves inside `$GITHUB_WORKSPACE` (never `$HOME/.cache/...`), so the check must emit a shell step output (`$GITHUB_OUTPUT`).
- **Concrete fix (`AD-23(4)`):** Require `actions/cache/save@v6` under `always() && !cancelled()` only when `cache-hit != 'true'` **and** `odc.mv.db` was **created or modified during the current run** (verified via shell step output comparing pre- vs post-audit `stat` mtime/size — never `hashFiles()` on `$HOME`).

---

#### R2-M2 — `AD-23(5)` `ci-cache-warm.yml` Gaps: Maven `restore-keys` Shadowing, Playwright Browser Cold Starts, and Missing `concurrency`

- **Location:** `ARCHITECTURE-SPINE.md` `AD-23` items `(1)`, `(3)`, and `(5)`
- **Verified evidence:**
  1. **Maven `restore-keys` shadowing:** `AD-23(1)` falls back to `maven-<runner.os>-`. If `ci-cache-warm.yml`'s daily `schedule` NVD job saves `~/.m2/repository` under any `maven-<runner.os>-*` key containing only the OWASP plugin (without Spring Boot/Testcontainers test deps), its newer timestamp shadows the full `push`-warmed Maven cache on `refs/heads/main`, degrading `backend-unit`/`backend-it` cache hits every day.
  2. **Playwright browser cache left unwarmed on `main`:** `AD-23(5)` filters `push` on `package-lock.json` of packages, but omits warming `~/.cache/ms-playwright` (`chromium` + `webkit`, using the strict key of `AD-23(3)`) on `aureus-e2e/package-lock.json` changes — leaving Wave 2 `e2e-playwright` downloading ~400 MB of browsers cold on every new PR's first push.
  3. **No `concurrency` on `ci-cache-warm.yml`:** Overlapping `schedule` and `workflow_dispatch`/`push` runs can race on saving the same daily NVD cache key (`409 Conflict` / `Cache already exists`).
- **Concrete fix (`AD-23(5)`):** Add a single sentence requiring `ci-cache-warm.yml` to: (a) declare `concurrency` (preventing concurrent daily NVD save collisions); (b) on `push` to `main` (`pom.xml`/lockfiles), warm Maven under a full-dependency base key (`maven-<runner.os>-base-<hash(pom.xml)>`), npm caches per package, and `~/.cache/ms-playwright` (`chromium`+`webkit`, key of `AD-23(3)`) when `aureus-e2e/package-lock.json` changes; and (c) in the daily `schedule` NVD job, **only restore** `~/.m2/repository` via `actions/cache/restore@v6` (never saving a partial Maven cache under `maven-<runner.os>-`), saving only `~/.cache/owasp-dependency-check-data`.

---

### LOW Findings

#### R2-L1 — Minor Port Nuance in `AD-9` Gateway `wget` Healthcheck Example

- **Location:** `ARCHITECTURE-SPINE.md` `AD-9`
- **Detail:** `AD-9` gives `(ex.: wget -q --spider http://127.0.0.1/)` after allowing `(ou listener na própria porta)`. BusyBox `wget -q --spider http://127.0.0.1/` is valid in `nginx:1.30-alpine` on default port `80` (mapped `${E2E_PORT}:80`); if an implementer picks the parenthetical custom-port listener inside the container, the probe URL must target that configured port (`http://127.0.0.1:${E2E_PORT}/`). Already implicitly covered by *"aceitar conexões na porta configurada"* — non-blocking polish only.

*(Finalize reminder: flip frontmatter `status: draft` → `status: final` once `R2-H1`, `R2-M1`, and `R2-M2` are applied.)*
