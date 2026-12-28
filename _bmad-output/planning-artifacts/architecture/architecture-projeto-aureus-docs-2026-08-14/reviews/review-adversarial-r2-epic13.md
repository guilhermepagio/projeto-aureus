---
review: adversarial-architecture-gate-round-2
target: ../ARCHITECTURE-SPINE.md
previous_review: ./review-adversarial-epic13.md
epic: "Épico 13 — Produção, Roteamento OAuth2/Cookies em Mesma Origem, CD e Releases"
date: "2026-12-27"
verdict: FAIL
summary:
  critical: 3
  high: 1
  medium: 1
  low: 1
---

# Round-2 Adversarial Architecture Review — Aureus V1 (`ARCHITECTURE-SPINE.md`, Update Épico 13: `AD-28`–`AD-33`)

**Verdict: `FAIL`** — The Round 1 hardening closed the core `tsc -b` (`TS2322`) bug, the Caddy CEL compile crash, the `Caddyfile` path contradiction + inode detachment + two-file Compose interpolation crash, Postgres `shm_size`/`max_connections` headroom, monorepo release-notes pollution, and mutual bootstrap smoke deadlock. **However, fresh adversarial testing against the real toolchains revealed 3 CRITICAL, 1 HIGH, 1 MEDIUM, and 1 LOW concrete bugs** — mostly introduced *by* the Round 1 fixes themselves (an `npm audit --audit-level=high` `CI Gate` deadlock from `@vercel/config@0.16.5`/`@vercel/routing-utils@6.6.6`, a broken secret-rotation protocol where `caddy reload` cannot re-read host `.env` inside Docker, first-bootstrap `pg_dump` + partial rollback + offline `caddy validate` failures in `cd-backend.yml`, a `vercel.ts` `{ handle: 'hit' }` / post-`filesystem` ordering trap, and residual `release.yml` tag-mutability/rebase-merge gaps).

*(Every verdict below was empirically verified against real repository files and live toolchains: `aureus-frontend-web/node_modules/.bin/tsc` `6.0.2` + `tsconfig.node.json` + `oxlint` `1.75.0`, live `@vercel/config@0.16.5` + `@vercel/routing-utils@6.6.6` + `vercel@69.10.0 build --prod`, live `npm audit --audit-level=high`, live Docker `caddy:2.11-alpine` `caddy validate`/`adapt`/`reload`/HTTP tests, live `docker compose` v2 `--env-file` & container-recreation tests, live `git check-ignore`/`git log --first-parent`/`git tag --sort=-v:refname` tests, and `SecurityConfig.java`/`AuthController.java`/`ApplicationYamlContractTest.java`.)*

---

## 1. Round 1 Closure Verification Matrix (`F-1`–`F-8`)

| R1 ID | Original Failure | R2 Status | Empirical Verification Notes |
| :---: | :--- | :---: | :--- |
| **F-1** | Caddy CEL `header('...')` compile crash + single-secret `403` outage on rotation | **PARTIAL / REGRESSED → `R2-F2`** | CEL expression ``{http.request.header.X-Aureus-Origin-Secret} == '{$AUREUS_ORIGIN_SECRET}' || ('{$AUREUS_ORIGIN_SECRET_PREVIOUS:}' != '' && ...)`` **CLOSED** (verified in live `caddy:2.11-alpine` for unset, empty, and set `_PREVIOUS`, lowercase `x-aureus-origin-secret`, wildcard `*` → `403`, `/actuator/health` → `404`). **HOWEVER**, `AD-32` rotation protocol (a) prescribes editing `/opt/aureus/.env` and running `caddy reload`, which **fails with `403 Forbidden`** because Docker container env vars never refresh on `caddy reload` (`R2-F2`). |
| **F-2** | `aureus-frontend-web/vercel.ts` `TS2322` + `routes`/`headers` mix + `createRoutes().getConfig()` | **PARTIAL / NEW BUGS → `R2-F1`, `R2-F4`** | `config.routes` with `routes.rewrite(...)` + `{ handle: 'filesystem' }` compiles cleanly under `tsc@6.0.2` + `tsconfig.node.json` (`type: module`), passes `oxlint@1.75.0`, passes `normalizeRoutes`, and passes real `vercel@69.10.0 build --prod` emitting `.vercel/output/config.json` at repo root with `$AUREUS_ORIGIN_SECRET` + `env: ['AUREUS_ORIGIN_SECRET']`. **HOWEVER**, installing `@vercel/config@^0.16.5` + `@vercel/routing-utils@^6.6.6` breaks `AD-26` `npm audit --audit-level=high` (`R2-F1`), and `AD-29 (1)(c)` misplaces `^/(?:index\\.html)?$` / `{ handle: 'hit' }` after `{ handle: 'filesystem' }` (`R2-F4`). |
| **F-3** | `Caddyfile` path split + unreloaded bind-mount + inode detachment + `.env`/`.image.env` crash | **CLOSED (with `cd-backend.yml` side effects → `R2-F3`)** | Canonical path `aureus-deploy/kvm1/caddy/Caddyfile` + directory mount `./aureus-deploy/kvm1/caddy:/etc/caddy:ro` + `--env-file .env --env-file .image.env` + `caddy reload --force` verified live in Docker (atomic `mv` inside mounted dir reloads cleanly; `git check-ignore -v aureus-deploy/kvm1/.env.example` confirms unignored via `!.env.example`). Remaining `cd-backend.yml` execution bugs tracked in `R2-F3`. |
| **F-4** | Bootstrap mutual deadlock + no rollback + Flyway `ddl-auto=validate` rollback break | **PARTIAL / NEW BUGS → `R2-F3`** | Cross-edge deadlock decoupled (`bootstrap=true` + KVM1 self-contained smokes) and Flyway expand-contract added to `AD-28`. **HOWEVER**, `AD-31 (1)(c)` crashes on first bootstrap (`pg_dump` before `.image.env`/running `postgres` + missing `caddy/` dir), rollback restores only `PREV_TAG` (not `docker-compose.prod.yml`/`Caddyfile`), and offline `caddy validate` crashes without dummy env vars (`R2-F3`). |
| **F-5** | `release.yml` monorepo notes pollution + `TARGET_SHA` rebase/FF 404 + mutable tags + `PREVIOUS_TAG` | **PARTIAL → `R2-F5`** | Path-filtered `git log "${PREVIOUS_TAG}..${CURRENT_TAG}" -- <pkg-dir>/` + `--notes-file` **CLOSED** monorepo notes pollution. Standard merge commits resolve cleanly with `git log -1 --first-parent`. **HOWEVER**, `AD-27` still allows multi-commit "Rebase and merge" (still causing `sha-*` 404), `AD-33` Tag Ruleset omits `{"type": "update"}` (allowing fast-forward tag retargeting), and `< $CURRENT_TAG` needs explicit SemVer numeric semantics (`R2-F5`). |
| **F-6** | `AD-15` `git` key omission + Vercel CLI env mapping & `.vercel/` hygiene | **MOSTLY CLOSED → `R2-F6`** | Vercel CLI env mapping (`VERCEL_TOKEN`/`VERCEL_ORG_ID`/`VERCEL_PROJECT_ID`), repo-root execution, `.vercel/` in `.gitignore` & no cache/artifact, and Story 13.3 S6 projection in `AD-30` are solid (and Vercel Secret env vars are indeed write-only on `vercel pull`). Minor leftover: `AD-15` still only mentions `headers` (not `git`) for Story 11.2 (`R2-F6`). |
| **F-7** | Postgres `shm_size` & `max_connections` headroom | **CLOSED** | `AD-28 (3)` mandates explicit `shm_size` inside `deploy.resources.limits.memory`, explicit `SPRING_DATASOURCE_HIKARI_MAXIMUM_POOL_SIZE <= 10`, and `max_connections >= 30`. Validated via `docker compose config -q`. |
| **F-8** | PR Gate blind spot on infra files, bare `/api` fallback, `XSRF-TOKEN` `SameSite` | **CLOSED** | Offline `docker compose config -q` + `caddy validate` added in `AD-31 (1)(a)` (env-var detail in `R2-F3`); SPA fallback excludes `api(?:/|$)|login/oauth2/code(?:/|$)`; `XSRF-TOKEN` browser-default `Lax` clarified in `AD-29 (4)`. |

### Empirically Verified Sound Seams (Not Flagged)
- **`aureus-frontend-web/vercel.ts` compile + Build Output API v3:** `export const config: VercelConfig` using `routes: [...]` + `routes.rewrite(..., { requestHeaders: { 'x-aureus-origin-secret': deploymentEnv('AUREUS_ORIGIN_SECRET') } })` + `{ handle: 'filesystem' }` compiles cleanly under `tsc@6.0.2` (`tsconfig.node.json` with `module: "nodenext"`, `verbatimModuleSyntax: true`, `type: "module"`), passes `oxlint@1.75.0` (0 warnings/errors), passes `@vercel/routing-utils@6.6.6` `normalizeRoutes` (`error: null`), and builds cleanly under `vercel@69.10.0 build --prod` from monorepo root with `rootDirectory: "aureus-frontend-web"`, writing `.vercel/output/config.json` at repo root with `transforms[0].args === "$AUREUS_ORIGIN_SECRET"` and `transforms[0].env === ["AUREUS_ORIGIN_SECRET"]`.
- **Caddy 2.11 CEL matcher & directory mount:** Live `caddy:2.11-alpine` verified `403` on missing/empty/wrong/wildcard (`*`) header, `200` on valid lowercase `x-aureus-origin-secret`, `404` on `/actuator/health`, `/other`, and bare `/api`, valid `caddy adapt` with `AUREUS_ORIGIN_SECRET_PREVIOUS` unset or `""`, and zero-downtime `caddy reload --force` after atomic `mv` inside `./aureus-deploy/kvm1/caddy:/etc/caddy:ro`.
- **`.gitignore` + `aureus-deploy/kvm1/.env.example`:** `git check-ignore -v aureus-deploy/kvm1/.env.example` resolves to `.gitignore:23:!.env.example` (already tracked/allowed), while `aureus-deploy/kvm1/.env` is ignored.
- **Landing `vercel.json` with `"git"` + `"headers"`:** Verified `@vercel/routing-utils@6.6.6` `getTransformedRoutes` accepts both full object (with `"git"`) and projected `{ redirects, rewrites, headers }` with `error: null`.

---

## 2. Round-2 Findings Summary

| ID | Severity | Incompatible Pair | Broken AD / Seam | Failure Mode |
| :---: | :---: | :--- | :--- | :--- |
| **R2-F1** | **CRITICAL** | Story 13.2 `aureus-frontend-web/package.json` (`@vercel/config@^0.16.5`, `@vercel/routing-utils@^6.6.6`) vs Epic 12 `ci-pr-gate.yml` `security-audit` (`run-security-audit.sh --ci --audit-level=high`) & `CI Gate` Ruleset | `AD-29`, `AD-26`, `AD-27`, `AD-15`, `Stack` | `@vercel/routing-utils@6.6.6` depends on `path-to-regexp@6.1.0` (`GHSA-9wv6-86v2-598j`, **HIGH**), causing `npm audit --audit-level=high` to **fail `exit 1` (3 high vulnerabilities)** and permanently deadlock `CI Gate` on every Story 13.2 (and Story 11.2/12.1 landing) PR |
| **R2-F2** | **CRITICAL** | `AD-32` `AUREUS_ORIGIN_SECRET` zero-downtime rotation runbook (`caddy reload`) vs `docker-compose.prod.yml` container environment lifecycle | `AD-32`, `AD-28`, `AD-29` | Empirically proven in Docker + `caddy:2.11-alpine`: `caddy reload` **never re-reads `/opt/aureus/.env`** inside a running container — new secret returns **`HTTP/1.1 403 Forbidden`**, causing a 100% production outage on rotation unless the `caddy` container is recreated |
| **R2-F3** | **CRITICAL** | `cd-backend.yml` (`AD-31 (1)`) on first-ever bootstrap (`bootstrap=true`), `Caddyfile`/`docker-compose.prod.yml` failure rollback, and offline `caddy validate` | `AD-31`, `AD-28` | (A) First bootstrap **crashes deterministically** running pre-deploy `pg_dump` before `.image.env` exists (`couldn't find env file`) and before `postgres` has ever started (`service "postgres" is not running`), plus `scp` without `mkdir -p`; (B) rollback restores only `PREV_TAG` without restoring prior `docker-compose.prod.yml`/`Caddyfile` or reloading Caddy; (C) offline `caddy validate` crashes (`exit 1`) without dummy env vars, and first bootstrap races `caddy` `:2019` / ACME issuance |
| **R2-F4** | **HIGH** | Story 13.2 `aureus-frontend-web/vercel.ts` (`AD-29 (1)(c)` ordering) vs `@vercel/routing-utils` `normalizeRoutes` & Vercel Edge routing phases | `AD-29` | Putting `^/(?:index\\.html)?$` `no-cache` at item **(c)** *after* `{ handle: 'filesystem' }` makes it dead code for `/` and `/index.html`; putting `{ handle: 'hit' }` at **(c)** *before* **(d)** SPA fallback triggers a hard **`RouteApiError (invalid_route)`** in `normalizeRoutes` and `vercel build --prod` |
| **R2-F5** | **MEDIUM** | `AD-27` (unrestricted merge strategies) & `AD-33` Tag Ruleset (`deletion` + `non_fast_forward` only) & `PREVIOUS_TAG` `<` filter vs `release.yml` | `AD-27`, `AD-33` | (A) Multi-commit "Rebase and merge" + later commit still makes `git log -1 --first-parent` resolve an unbuilt intermediate commit (`sha-*` 404); (B) Tag Ruleset without `{"type": "update"}` still allows fast-forward tag retargeting to descendant commits on `main`; (C) naive bash `<` breaks on double-digit versions (`1.10.0 < 1.9.0`) |
| **R2-F6** | **LOW** | `AD-15` (reserves only `headers` for Story 11.2) vs `AD-30` (adds `"git"` in Story 13.3); `AD-10` `.dockerignore` vs `AD-32` `.vercel/` | `AD-15`, `AD-30`, `AD-10`, `AD-32` | `AD-15` was not updated to reserve `"git"` alongside `headers` for Story 11.2's S6 suite; `AD-10` E2E Nginx `.dockerignore` omits `.vercel/` |

---

## 3. Detailed Findings

### R2-F1 [CRITICAL] — `@vercel/config@^0.16.5` & `@vercel/routing-utils@^6.6.6` Break `AD-26` `security-audit` (`npm audit --audit-level=high`), Deadlocking `CI Gate` (`AD-29`, `AD-26`, `AD-27`, `AD-15`, `Stack`)

**Incompatible Pair:**
- **Unit A (Story 13.2 `aureus-frontend-web/package.json` per `AD-29` + `Stack`, and Story 11.2 `aureus-landing-page/package.json` per `AD-15`):**
  - Installs `@vercel/config@^0.16.5` and `@vercel/routing-utils@^6.6.6` as `devDependencies` (confirmed to be the latest published `dist-tags.latest` versions on npm).
- **Unit B (Epic 12 `ci-pr-gate.yml` job `security-audit` per `AD-26` + `AD-27` Ruleset):**
  - Runs `./aureus-scripts/run-security-audit.sh --ci --audit-level=high` (`npm audit --audit-level=high` across `aureus-frontend-web/` and `aureus-landing-page/`, including `devDependencies` — `--omit=dev` is not used).
  - `AD-27` enforces `CI Gate` with `bypass_actors: []` (no bypass), and `SPEC-epico-12` forbids weakening `--audit-level=high`.

**Empirically Reproduced Failure Mode:**
Running `npm install @vercel/config@0.16.5 @vercel/routing-utils@6.6.6 && npm audit --audit-level=high` exits **`1`**:
```text
path-to-regexp  4.0.0 - 6.2.2
Severity: high
path-to-regexp outputs backtracking regular expressions - https://github.com/advisories/GHSA-9wv6-86v2-598j
fix available via `npm audit fix --force`
Will install @vercel/routing-utils@4.0.0, which is a breaking change
node_modules/path-to-regexp
  @vercel/routing-utils  <=3.1.0 || >=5.0.0
  Depends on vulnerable versions of path-to-regexp
    @vercel/config  >=0.0.33
3 high severity vulnerabilities
AUDIT_EXIT=1
```
- Verified in `@vercel/routing-utils@6.6.6/package.json` and `dist/superstatic.js:34-55`: upstream already ships `path-to-regexp-updated: npm:path-to-regexp@6.3.0` alongside `"path-to-regexp": "6.1.0"` purely for shadow diff-logging during Vercel's internal migration.
- Empirically verified fix: adding `"overrides": { "path-to-regexp": "6.3.0" }` to `package.json` produces **`found 0 vulnerabilities` (`exit 0`)** in `npm audit --audit-level=high` while keeping `@vercel/config@0.16.5` (`routes.rewrite`, `deploymentEnv`), `@vercel/routing-utils@6.6.6` (`normalizeRoutes`, `getTransformedRoutes`), and `vercel@69.10.0 build --prod` 100% functional.

**Required Spine Fix (`AD-29`, `AD-15`/`Stack`):**
- Document and mandate the surgical `"overrides": { "path-to-regexp": "6.3.0" }` (compatible with `AD-26` / `SPEC-epico-12` Nível 2 remediation) in `aureus-frontend-web/package.json` (and `aureus-landing-page/package.json` while `@vercel/routing-utils@6.6.6` still depends on `path-to-regexp@6.1.0`) — removable once an upstream `@vercel/routing-utils` release drops `path-to-regexp@6.1.0` — so `security-audit` (`npm audit --audit-level=high`) stays green on PRs.

---

### R2-F2 [CRITICAL] — `AD-32` Zero-Downtime Rotation Protocol Uses `caddy reload` After Editing `.env`, Guaranteeing a `403` Production Outage (`AD-32`, `AD-28`, `AD-29`)

**Incompatible Pair:**
- **Unit A (`docker-compose.prod.yml` per `AD-28`):** Passes `AUREUS_ORIGIN_SECRET: ${AUREUS_ORIGIN_SECRET:?}` and `AUREUS_ORIGIN_SECRET_PREVIOUS: ${AUREUS_ORIGIN_SECRET_PREVIOUS:-}` into the `caddy` container's process environment from `/opt/aureus/.env`.
- **Unit B (`AD-32` Secret Rotation Protocol `(a)`):** Prescribes:
  > *"gravar o novo segredo em `AUREUS_ORIGIN_SECRET` e mover o atual para `AUREUS_ORIGIN_SECRET_PREVIOUS` em `/opt/aureus/.env` → **recarregar Caddy** → atualizar `AUREUS_ORIGIN_SECRET` na Vercel e executar `cd-frontend-web.yml` → limpar `AUREUS_ORIGIN_SECRET_PREVIOUS` na KVM1 e **recarregar Caddy**"*

**Empirically Reproduced Failure Mode:**
Tested live with Docker Compose + `caddy:2.11-alpine`:
1. Start `caddy` with `.env` containing `AUREUS_ORIGIN_SECRET=1111...`, `AUREUS_ORIGIN_SECRET_PREVIOUS=""` → `1111...` returns `200 OK`.
2. Edit host `.env` to `AUREUS_ORIGIN_SECRET=2222...`, `AUREUS_ORIGIN_SECRET_PREVIOUS=1111...` and execute `docker compose --env-file .env -f docker-compose.prod.yml exec -T caddy caddy reload --config /etc/caddy/Caddyfile --force`:
   - Request with new secret `2222...` → **`HTTP/1.1 403 Forbidden`**!
   - Why: Linux/Docker container process environment variables are immutable after container creation. `caddy reload` re-reads `/etc/caddy/Caddyfile` inside the *existing* container process, expanding `{$AUREUS_ORIGIN_SECRET}` and `{$AUREUS_ORIGIN_SECRET_PREVIOUS:}` to the **old** container env values (`1111...` and `""`).
3. When the operator proceeds to update Vercel and run `cd-frontend-web.yml`, Vercel sends `2222...` while Caddy still only accepts `1111...` — causing a **100% production `403 Forbidden` outage** and failing `cd-frontend-web.yml`'s smoke!
4. Conversely, recreating the `caddy` container via `docker compose --env-file .env --env-file .image.env -f docker-compose.prod.yml up -d --no-deps caddy` immediately injects the updated env vars: empirically verified **both `2222...` and `1111...` return `HTTP/1.1 200 OK`**!

**Required Spine Fix (`AD-32`):**
- In `AD-32` rotation protocol **(a)**, replace both occurrences of `"recarregar Caddy"` with **recreating the `caddy` container** (`docker compose --env-file .env --env-file .image.env -f docker-compose.prod.yml up -d --no-deps caddy`, preceded by `caddy validate` with the new env) so Docker updates Caddy's process environment (keeping `caddy reload --force` exclusively for `Caddyfile`-only changes in `cd-backend.yml` when `.env` did not change).

---

### R2-F3 [CRITICAL] — `cd-backend.yml` (`AD-31 (1)`) Crashes on First Bootstrap, Fails to Roll Back `docker-compose.prod.yml`/`Caddyfile` Changes, and Fails Offline `caddy validate` Without Dummy Env Vars (`AD-31`, `AD-28`)

**Incompatible Pair:**
- **Unit A (Fresh KVM1 VPS on `bootstrap=true` + PRs touching `docker-compose.prod.yml` or `aureus-deploy/kvm1/caddy/Caddyfile`):**
  - Fresh VPS has `/opt/aureus/.env`, no `/opt/aureus/.image.env`, no `/opt/aureus/aureus-deploy/kvm1/caddy/` directory, and no running `postgres` container.
  - Later production PRs modify `docker-compose.prod.yml` or `aureus-deploy/kvm1/caddy/Caddyfile` (often alongside `aureus-backend-api/`).
- **Unit B (`.github/workflows/cd-backend.yml` obeying `AD-31 (1)(a), (c), (d)` literally):**
  - `(a)` runs `docker run --rm ... caddy:2.11-alpine caddy validate --config /etc/caddy/Caddyfile` without specifying dummy env vars.
  - `(c)` `scp`s `docker-compose.prod.yml` and `Caddyfile` directly over the live paths, reads `PREV_TAG` from `.image.env`, **executes pre-deploy `pg_dump` before writing `.image.env` and before `up -d`**, then writes `.image.env`, runs `pull`, `up -d --wait`, and `exec -T caddy caddy validate && caddy reload --force`.
  - `(d)` on failure of `up -d --wait` or KVM1 smokes, restores **only `PREV_TAG` in `.image.env`** and re-runs `up -d --wait`.

**Empirically Reproduced Failure Modes:**
1. **Guaranteed First-Ever Bootstrap Crash (`bootstrap=true`):**
   - `scp aureus-deploy/kvm1/caddy/Caddyfile deploy@host:/opt/aureus/aureus-deploy/kvm1/caddy/Caddyfile` fails if `mkdir -p /opt/aureus/aureus-deploy/kvm1/caddy` did not run beforehand.
   - Pre-deploy `pg_dump` via `docker compose --env-file .env --env-file .image.env exec -T postgres pg_dump ...` **crashes twice on first bootstrap** (empirically reproduced):
     - Before `.image.env` is written: `couldn't find env file: /opt/aureus/.image.env` (`exit 1`).
     - Even after `.image.env` exists, before first `up -d`: `service "postgres" is not running` (`exit 1`).
2. **Broken Automated Rollback on `docker-compose.prod.yml` / `Caddyfile` Failures (and Missing Rollback on In-Container `caddy validate` Failure):**
   - Because step `(c)` overwrites live `/opt/aureus/docker-compose.prod.yml` and `/opt/aureus/aureus-deploy/kvm1/caddy/Caddyfile` in-place without snapshotting prior copies, and step `(d)` restores **only** `PREV_TAG` in `.image.env` (without restoring prior `docker-compose.prod.yml`/`Caddyfile` and without executing `caddy reload --force`), any deploy failure caused by a bad `docker-compose.prod.yml` change (e.g., invalid JVM flag) or a logically broken `Caddyfile` (passes syntax `caddy validate` but fails KVM1 `401`/`403` smoke) **leaves production broken after rollback**!
   - Furthermore, if in-container `caddy validate` fails against real `/opt/aureus/.env`, step `(d)` rollback does not explicitly restore the previous `Caddyfile`, leaving a broken file on disk for the next container restart.
3. **Offline `caddy validate` Crash (`AD-31 (1)(a)`) + First-Bootstrap `caddy` Readiness Race:**
   - Empirically reproduced (`caddy:2.11-alpine`): running `caddy validate --config /etc/caddy/Caddyfile` without env vars exits **`1`**:
     `adapting config using caddyfile: parsing caddyfile tokens for 'email': wrong argument count or unexpected line ending after 'email', at /etc/caddy/Caddyfile:2`.
   - `AD-31 (1)(a)` specified dummy placeholders for `docker compose config -q`, but omitted them for `caddy validate` (and should validate both `AUREUS_ORIGIN_SECRET_PREVIOUS` unset/empty and populated 64-hex).
   - Additionally, `caddy` has no `healthcheck` in `AD-28`, so `up -d --wait` returns milliseconds after container start — risking a `:2019` admin-API connection-refused race on immediate `caddy reload` and a 5–20s Let's Encrypt HTTP-01 ACME issuance race on first-bootstrap `curl https://api.aureus.guilhermepagio.dev/...` unless retry/backoff is mandated.

**Required Spine Fix (`AD-31 (1)`):**
1. In `(a)`, explicitly require passing dummy `-e API_ORIGIN_HOST=... -e ACME_EMAIL=... -e AUREUS_ORIGIN_SECRET=<64-hex>` to offline `caddy validate` (testing both `AUREUS_ORIGIN_SECRET_PREVIOUS` empty and 64-hex).
2. In `(c)`, mandate:
   - `mkdir -p /opt/aureus/aureus-deploy/kvm1/caddy /opt/aureus/backups` before `scp`;
   - snapshot existing live `/opt/aureus/docker-compose.prod.yml`, `/opt/aureus/aureus-deploy/kvm1/caddy/Caddyfile`, and `/opt/aureus/.image.env` (`PREV_TAG`) **before** overwriting them (syncing via temp files + atomic `mv` into the directory mount);
   - conditional pre-deploy `pg_dump` guard: execute `pg_dump` whenever the `postgres` container is running (and **fail-closed** if `PREV_TAG` / existing DB volume is present yet `postgres` is stopped!), skipping `pg_dump` **only** on clean first bootstrap when no `postgres` container/state exists yet.
3. In `(d)`, make rollback restore **all 3 snapshotted artifacts** (`docker-compose.prod.yml`, `aureus-deploy/kvm1/caddy/Caddyfile`, and `.image.env` with `PREV_TAG`), re-run `up -d --wait` **and** `caddy validate && caddy reload --force` (triggered on failure of `up -d --wait`, `caddy validate`/`reload`, OR KVM1 smokes), and add bounded retry/backoff for `caddy reload` (`:2019` readiness) and HTTPS smokes (covering initial ACME issuance on `bootstrap=true`).

---

### R2-F4 [HIGH] — `AD-29 (1)(c)` Misplaces `Cache-Control: no-cache` (`^/(?:index\\.html)?$` / `{ handle: 'hit' }`) After `{ handle: 'filesystem' }`, Causing Dead Code or Hard `RouteApiError` (`AD-29`)

**Incompatible Pair:**
- **Unit A (Story 13.2 `aureus-frontend-web/vercel.ts` author)** obeys `AD-29 (1)`'s numbered ordering `(a) → (b) → (c) → (d)` literally:
  - `(a)` security headers (`^/(.*)$`) + asset cache (`^/assets/(.*)$`), both `continue: true`.
  - `(b)` `routes.rewrite('/api/(.*)', ...)` + `routes.rewrite('/login/oauth2/code/(.*)', ...)`.
  - `(c)` `{ handle: 'filesystem' }` *(followed by `Cache-Control: no-cache` on `^/(?:index\\.html)?$` via `continue: true` OR `{ handle: 'hit' }`, as written inside `(c)`)*!
  - `(d)` SPA fallback `{ src: '^/((?!...).*)', dest: '/index.html', headers: { 'Cache-Control': 'no-cache' } }`.
- **Unit B (`@vercel/routing-utils@6.6.6` `normalizeRoutes` + `vercel@69.10.0 build --prod` + Vercel Edge router):**

**Empirically Reproduced Failure Modes:**
1. **Using `{ handle: 'hit' }` at position `(c)` (before `(d)`) → Hard Build/Test Crash:**
   Empirically reproduced with `@vercel/routing-utils@6.6.6` `normalizeRoutes`:
   ```json
   {
     "name": "RouteApiError",
     "code": "invalid_route",
     "message": "Route at index 4 cannot define `dest`/`destination` after `handle: hit`.",
     "errors": [
       "Route at index 4 cannot define `dest`/`destination` after `handle: hit`.",
       "Route at index 4 must define `continue: true` after `handle: hit`."
     ]
   }
   ```
   `{ handle: 'hit' }` transitions the entire remainder of `routes` into the `hit` phase (where `dest` rewrites are forbidden!). It can ONLY appear **after** `(d)` (the SPA fallback).
2. **Using `{ src: '^/(?:index\\.html)?$', headers: { 'Cache-Control': 'no-cache' }, continue: true }` at position `(c)` (after `{ handle: 'filesystem' }`, before `(d)`) → Silent Dead Code:**
   `normalizeRoutes` accepts it (`error: null`), **but at runtime on Vercel Edge**, `{ handle: 'filesystem' }` resolves `/` and `/index.html` to static `dist/index.html` and **immediately terminates the `filesystem` phase** — never reaching routes between `{ handle: 'filesystem' }` and `{ handle: 'hit' }`!
3. **Empirically verified working pattern (matching Vercel's own `getTransformedRoutes` output):**
   Placing `{ src: '^/(?:index\\.html)?$', headers: { 'Cache-Control': 'no-cache' }, continue: true }` **in `(a)` BEFORE `{ handle: 'filesystem' }`** (tested with `tsc@6.0.2`, `normalizeRoutes`, and `vercel@69.10.0 build --prod` → valid and active for `/` and `/index.html`!).

**Required Spine Fix (`AD-29 (1)`):**
- Move `{ src: '^/(?:index\\.html)?$', headers: { 'Cache-Control': 'no-cache' }, continue: true }` unambiguously out of `(c)` and into **`(a)` (before `{ handle: 'filesystem' }`)** — or if keeping `{ handle: 'hit' }` as an alternative, specify it explicitly as **`(e)` after `(d)`** — and require Story 13.2's Vitest suite to assert that the `no-cache` rule for `/` / `/index.html` runs *before* `{ handle: 'filesystem' }` (or inside `{ handle: 'hit' }` *after* the SPA fallback).

---

### R2-F5 [MEDIUM] — Residual `release.yml` (`AD-33`) & `AD-27` Seams: Multi-Commit Rebase Merges, Missing Tag Ruleset `update` Rule, and Non-SemVer `<` Filter (`AD-27`, `AD-33`)

**Concrete Seam Issues:**
1. **`AD-27` Still Allows Multi-Commit "Rebase and merge" (Causing `TARGET_SHA` `404` in `AD-33 (4)`):**
   - Empirically reproduced: when a 2-commit PR (`C1`: modifies `aureus-backend-api/pom.xml` to `1.11.0`, `C2`: updates `README.md`) is merged onto `main` via GitHub's default "Rebase and merge", GitHub emits a single `push` event with `github.sha = C2` → `cd-backend.yml` pushes `sha-C2` (never `sha-C1`).
   - If another docs commit `C3` merges before tagging `backend-v1.11.0` on `C3` (or tagging directly on `C1`), `AD-33 (4)`'s `git log -1 --first-parent "$GITHUB_SHA" -- aureus-backend-api/ ...` resolves **`C1`**, failing with `404 manifest unknown` on `sha-C1`.
   - *Fix:* In `AD-27`, restrict PR merges on `main` to **Squash merge or Merge commit (disable "Rebase and merge")** so every PR produces a single first-parent tip commit on `main` matching `cd-backend.yml`'s `github.sha` (already verified live that `git log -1 --first-parent` resolves standard merge commits cleanly!).
2. **`AD-33` GitHub Tag Ruleset Omits `{"type": "update"}` (Fast-Forward Tag Retargeting Still Permitted):**
   - `AD-33` specifies blocking only `deletion` and `non_fast_forward` on `backend-v*`, `web-v*`, `landing-v*`.
   - In GitHub Repository Rulesets (`target: "tag"`), `non_fast_forward` only blocks moving a tag to a non-descendant commit — pushing an existing tag `backend-v1.0.0` forward to a newer descendant commit on `main` is a fast-forward update and is **not** blocked unless **`{"type": "update"}`** (Restrict updates) is included alongside `{"type": "deletion"}` (keeping `{"type": "creation"}` omitted so the maintainer can still cut new release tags).
3. **`PREVIOUS_TAG` Filtering Semantics (`AD-33 (5)`):**
   - `"git tag --merged \"$GITHUB_SHA\" -l \"${PREFIX}v*\" --sort=-v:refname filtrando versão < $CURRENT_TAG"` leaves the `<` operator underspecified. A naive bash `[[ "$tag" < "$CURRENT_TAG" ]]` performs lexicographical comparison (`backend-v1.10.0 < backend-v1.9.0` evaluates `true`!).
   - *Fix:* Explicitly specify filtering strict `^${PREFIX}v[0-9]+\.[0-9]+\.[0-9]+$` tags and selecting via **numeric SemVer `(major, minor, patch)` comparison** (or taking the first matching tag appearing *after* `$CURRENT_TAG` in the `--sort=-v:refname` output).

---

### R2-F6 [LOW] — Cross-Epic Alignment Leftovers (`AD-15` vs `AD-30` `"git"` Key; `AD-10` `.dockerignore` vs `.vercel/`)

1. **`AD-15` Still Omits `"git"` Reservation for Story 11.2 (`AD-15` vs `AD-30`):**
   - `AD-15` still reads *"(permitindo adicionar `headers` na Story 13.3 sem teste na Story 11.2 bloqueando a futura chave)"* without mentioning `"git"`. While `AD-30` instructs Story 13.3 to keep S6 green with `"git"`, adding `"headers` e `git`"` directly in `AD-15` eliminates avoidable S6 test churn between Story 11.2 and Story 13.3.
2. **Exclude `.vercel/` From `aureus-e2e` Nginx Build Context (`AD-10` vs `AD-32`):**
   - `AD-32` rightly adds `.vercel/` to root `.gitignore`, and real `vercel@69.10.0 build --prod` writes `aureus-frontend-web/.vercel/vercel.json` + `static-build/` locally. Adding `.vercel/` to `AD-10`'s forbidden host-copy list (`node_modules/`, `dist/`, `.env*`, `.vercel/`) ensures local Vercel CLI artifacts never enter the `aureus-e2e/nginx/Dockerfile` build context.
