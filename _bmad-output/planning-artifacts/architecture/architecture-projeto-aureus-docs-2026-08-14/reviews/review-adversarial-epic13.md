---
review: adversarial-architecture-gate
target: ../ARCHITECTURE-SPINE.md
epic: "Épico 13 — Produção, Roteamento OAuth2/Cookies em Mesma Origem, CD e Releases"
date: "2026-12-27"
verdict: FAIL
summary:
  critical: 3
  high: 2
  medium: 2
  low: 1
---

# Adversarial Architecture Review — Aureus V1 (`ARCHITECTURE-SPINE.md`, Update Épico 13: `AD-28`–`AD-33`)

**Verdict: `FAIL`** — The macro-architecture of Épico 13 (same-origin HTTPS App on Vercel `.dev` + Caddy TLS origin on Hostinger KVM1 with `AUREUS_ORIGIN_SECRET`, isolated Vercel Landing `.com.br`, GHCR immutable image builds outside the 1-vCPU VPS, native OpenSSH + Vercel CLI `--prebuilt` CD workflows isolated from `CI Gate`/Ruleset, and GitHub Environment `production` secret scoping) is well-conceived, **but literal compliance with the current wording of `AD-28`–`AD-33` (and their seams with `C-2`, `AD-10`, `AD-12`, `AD-15`, `AD-16`, `AD-22`, `AD-24`, `AD-27`) produces 3 CRITICAL and 2 HIGH concrete compile-time, startup-crash, silent-stale-deploy, bootstrap-deadlock, and release-failure bugs** — plus 2 MEDIUM and 1 LOW seam hazards.

Every finding below constructs concrete pairs of units/builders one level down that **each obey every AD to the letter** yet still fail to compile, crash at startup, silently run stale security config, deadlock on bootstrap, or break rollback/release guarantees.

*(Empirically verified against the repository's real files and installed/upstream toolchains: `aureus-frontend-web/tsconfig.node.json`, `aureus-frontend-web/package.json`, live execution of `aureus-frontend-web/node_modules/.bin/tsc` `6.0.2` against unpacked `@vercel/config@0.15.3` `dist/router.js`/`dist/router.d.ts`/`dist/types.d.ts`, live `docker compose` `--env-file` precedence tests, Caddy upstream `modules/caddyhttp/matchers.go` + `celmatcher.go` + `replacer.go`, and local Maven sources `spring-boot-web-server-4.1.1`, `spring-boot-tomcat-4.1.1`, `tomcat-embed-core-11.0.26`, `spring-security-web-7.1.1`, and `flyway-core-12.4.0`.)*

### Empirically Verified Sound Seams (Not Flagged)
- **`C-2` / `ApplicationYamlContractTest` preservation:** `SERVER_SERVLET_SESSION_COOKIE_SECURE`, `_HTTP_ONLY`, `_SAME_SITE` still bind to `ServerProperties.Servlet.session.cookie` in Spring Boot `4.1.1` (`ServerProperties.java:210-289`), so `application.yaml` stays untouched.
- **`RemoteIpValve` RFC1918 trust:** Spring Boot `4.1.1` `TomcatServerProperties.Remoteip` defaults `internalProxies` to `192.168.0.0/16, 172.16.0.0/12, 10.0.0.0/8, ...`, `hostHeader="X-Forwarded-Host"`, `portHeader="X-Forwarded-Port"`, and `protocolHeader="X-Forwarded-Proto"` — compatible with `caddy` on a private bridge subnet without touching `trustedProxies`.
- **HTTPS `Secure` flag on `AUREUS_SESSION` and `XSRF-TOKEN`:** Both `SessionCookieSupport.java:32-39` and Spring Security `7.1.1` `CookieCsrfTokenRepository.java:91-97` compute `.secure(request.isSecure())`, which resolves `true` behind Caddy's `X-Forwarded-Proto: https`.
- **Vitest importing `vercel.ts` without `AUREUS_ORIGIN_SECRET`:** In `@vercel/config@0.15.3` (`dist/router.js:41-43`), `deploymentEnv(name)` returns the placeholder string `"$" + name` (resolved by Vercel's routing edge at request time, not `process.env` at import time), so importing `vercel.ts` in Vitest does **not** throw when `AUREUS_ORIGIN_SECRET` is unset.

---

## Findings Summary

| ID | Severity | Incompatible Pair | Broken AD / Seam | Failure Mode |
| --- | --- | --- | --- | --- |
| **F-1** | **CRITICAL** | Story 13.2 `Caddyfile` vs Caddy `2.11-alpine` CEL engine & Vercel per-deployment secret binding | `AD-28`, `AD-29`, `AD-31`, `AD-32` | `AD-29`'s prescribed CEL expression `header('X-Aureus-Origin-Secret') == '{$AUREUS_ORIGIN_SECRET}'` **fails to compile at Caddy startup** (`header(...)` only accepts a map and returns `bool`, not `string`); single-secret validation guarantees hard `403` production outage on every secret rotation |
| **F-2** | **CRITICAL** | Story 13.2 `aureus-frontend-web/vercel.ts` (`@vercel/config@0.15.3`) vs `tsconfig.node.json` / `npm run build` (`ci-pr-gate.yml`, `run-unit-tests.sh`, `aureus-e2e`) | `AD-29`, `AD-24`, `AD-10`, `AD-12`, `AD-31` | Empirically reproduced `TS2322` compile failure (`routes.rewrite(..., { requestHeaders })` returns `Rewrite \| Route`, rejected by `VercelConfig.rewrites?: Rewrite[]`), breaking every `tsc -b` build; switching to `routes` collides with `headers`, while `createRoutes().getConfig()` silently reorders the SPA fallback *before* `/api/*` and `/login/oauth2/code/*` |
| **F-3** | **CRITICAL** | Story 13.1/13.2 (`docker-compose.prod.yml` + `deploy/kvm1/Caddyfile`) vs Story 13.3 (`cd-backend.yml`) | `AD-28`, `AD-31`, `Structural Seed`, `Deferred` | (A) `AD-31` watches/syncs root `Caddyfile` while `Capability Map`/`Seed` place it at `deploy/kvm1/Caddyfile`; (B) `docker compose up -d --wait` **never reloads** a changed bind-mounted `Caddyfile`, and atomic `rsync`/`mv` detaches single-file bind-mount inodes; (C) bare `docker compose` or single `--env-file .image.env` crashes on interpolation (`BACKEND_IMAGE_TAG` vs `.env` secrets) |
| **F-4** | **HIGH** | `cd-backend.yml` vs `cd-frontend-web.yml` mutual smoke tests, plus failed `backend` rollout vs Flyway/`ddl-auto=validate` rollback | `AD-28`, `AD-31`, `C-2`, `AD-4` | First-time bootstrap / clean recovery deadlocks (`cd-backend.yml` requires Vercel `.dev/api/v1/auth/me == 401` and `cd-frontend-web.yml` requires KVM1 live for the exact same `401`); cross-coupling blocks emergency single-side hotfixes; `docker compose up -d --wait` kills the old healthy container before starting the new one with no automated rollback, and destructive/failed Flyway migrations break image-only rollback under `ddl-auto=validate` |
| **F-5** | **HIGH** | `cd-backend.yml` (`AD-31`) + `main` Ruleset (`AD-27`) vs `release.yml` (`AD-33`) | `AD-16`, `AD-27`, `AD-31`, `AD-33` | (A) `gh release create --generate-notes --notes-start-tag` still includes **all** monorepo PRs from other packages (contradicting `AD-33`'s own `Prevents:`); (B) `TARGET_SHA` (`git log -1 -- aureus-backend-api/`) misses GHCR `sha-<github.sha>` on multi-commit rebase/FF merges and races `cd-backend.yml`; (C) unprotected tags allow silent GHCR overwrite + `422` release split, and `git tag -l --sort=-v:refname` picks newer tags on patch/backport releases |
| **F-6** | **MEDIUM** | Story 11.2 (`aureus-landing-page/vercel.json` tests) & Vercel `Root Directory` settings vs Story 13.3 (`cd-frontend-web.yml`, `cd-landing-page.yml`) | `AD-15`, `AD-30`, `AD-31`, `AD-32` | `AD-15` warns Story 11.2 tests to allow future `headers` in `vercel.json` but omits `"git"`, risking test failure when Story 13.3 adds `git.deploymentEnabled: false`; `AD-31` omits `VERCEL_PROJECT_ID` secret mapping (`VERCEL_FRONTEND_PROJECT_ID` / `VERCEL_LANDING_PROJECT_ID`), `--cwd`/`.vercel` monorepo alignment, and cleanup/non-caching of `.vercel/.env.production.local` containing `AUREUS_ORIGIN_SECRET` |
| **F-7** | **MEDIUM** | Story 13.1 `docker-compose.prod.yml` (`postgres:16-alpine`) vs HikariCP default pool (`10`) + `pg_isready` + `pg_dump` | `AD-28` | Omitting `shm_size` caps `/dev/shm` at `64 MB`, causing Postgres `ENOSPC` crashes under `shared_buffers >= 128MB` / parallel queries (and `/dev/shm` counts against `mem_limit`); literal `hikari <= max_connections` (`10 <= 10`) starves connections due to `superuser_reserved_connections=3` + healthcheck/backup slots |
| **F-8** | **LOW** | `ci-pr-gate.yml` (`AD-22`) & `aureus-frontend-web/vercel.ts` (`AD-29`) & `SecurityConfig.java` | `AD-22`, `AD-29`, `AD-7` | PRs modifying only `docker-compose.prod.yml` or `deploy/kvm1/Caddyfile` pass `CI Gate` with zero validation (`docker compose config` / `caddy validate`) and go straight to production CD; bare `/api` and `/login/oauth2/code` without trailing slash fall through to `/index.html` (`200 text/html`); `XSRF-TOKEN` omits `SameSite` on the wire (browser default) |

---

## Detailed Findings

### F-1 [CRITICAL] — `Caddyfile` CEL Expression in `AD-29` Fails Compilation in Caddy 2.11 & Single-Secret Matching Forces Production Outage on Rotation (`AD-28`, `AD-29`, `AD-31`, `AD-32`)

**Incompatible Pair:**
- **Unit A (Story 13.2 — `Caddyfile` author)** obeys `AD-29 (2)(b)` literally:
  - Writes a CEL expression matcher using the exact syntax mandated in `AD-29`:
    ```caddyfile
    @valid_origin expression `header('X-Aureus-Origin-Secret') == '{$AUREUS_ORIGIN_SECRET}'`
    ```
  - Validates against a single environment variable `${AUREUS_ORIGIN_SECRET:?}` per `AD-28 (1)` and `AD-32 (1)`.
- **Unit B (Caddy `2.11-alpine` runtime + Vercel `aureus-frontend-web` deployment lifecycle)** enforces Caddy's real CEL function registry and Vercel's per-deployment `deploymentEnv` binding.

**Concrete Failure Modes:**
1. **Hard Startup Crash in Caddy 2.11 (`MatchExpression.Provision` Compile Error):**
   - Verified directly in Caddy upstream `modules/caddyhttp/matchers.go:1300-1313`:
     ```go
     func (MatchHeader) CELLibrary(_ caddy.Context) (cel.Library, error) {
         return CELMatcherImpl(
             "header",
             "header_matcher_request_map",
             []*cel.Type{CELTypeJSON},
             func(data ref.Val) (RequestMatcherWithError, error) {
                 mapStrListStr, err := CELValueToMapStrList(data)
                 ...
                 return MatchHeader(http.Header(mapStrListStr)), nil
             },
         )
     }
     ```
   - Caddy's CEL environment has **no** 1-argument `header(string) -> string` function. `header(...)` is a macro taking a **map literal** (`CELTypeJSON`) and returning **`bool`** (and delegates to `MatchHeader`, which still applies wildcard `*` matching!).
   - Consequently, `header('X-Aureus-Origin-Secret') == '{$AUREUS_ORIGIN_SECRET}'` fails CEL type-checking/provisioning (`bool == string` has no overload, and a string argument fails `CELValueToMapStrList`), crashing Caddy on startup.
   - Conversely, if an implementer "fixes" it to `header({'X-Aureus-Origin-Secret': '{$AUREUS_ORIGIN_SECRET}'})`, it invokes `MatchHeader` wildcard matching (violating `AD-29`'s prohibition on wildcard header matching) and matches if *any* of multiple duplicate headers matches.
   - Verified in `modules/caddyhttp/celmatcher.go:1186-1187` and `modules/caddyhttp/replacer.go:73-79`: the exact-equality, wildcard-free, multi-header-safe Caddy 2.11 CEL expression is:
     ```caddyfile
     @valid_origin expression `{http.request.header.X-Aureus-Origin-Secret} == '{$AUREUS_ORIGIN_SECRET}'`
     ```
     (`replacer.go:78` always returns `strings.Join(vals, ",")` as a `string`, so a missing header yields `""` without null-comparison error, and duplicate headers yield `"v1,v2"` which cannot match `[0-9a-f]{64}`.)
2. **Guaranteed `403` Production Outage on Every `AUREUS_ORIGIN_SECRET` Rotation:**
   - Verified in `@vercel/config@0.15.3/dist/router.js:29-30`: `deploymentEnv('AUREUS_ORIGIN_SECRET')` binds the secret **per deployment** and does not update until a fresh Vercel deployment completes (`cd-frontend-web.yml`).
   - Because Caddy checks only a single scalar `{$AUREUS_ORIGIN_SECRET}`:
     - Rotating KVM1 `.env` + reloading Caddy first breaks **100% of live production API/OAuth2 traffic with `403 Forbidden`** until Vercel Env Var is updated and `cd-frontend-web.yml` finishes (~2–4 min).
     - Updating Vercel Env Var + deploying `cd-frontend-web.yml` first causes `cd-frontend-web.yml`'s own smoke (`GET https://aureus.guilhermepagio.dev/api/v1/auth/me`) to fail with **`403 Forbidden`** (blocking the workflow) while breaking live users until KVM1 reloads.

**Required Spine Fix (`AD-28`, `AD-29`, `AD-32`):**
1. Replace `header('X-Aureus-Origin-Secret') == '{$AUREUS_ORIGIN_SECRET}'` in `AD-29 (2)(b)` with the verified Caddy 2.11 CEL placeholder comparison `{http.request.header.X-Aureus-Origin-Secret} == '{$AUREUS_ORIGIN_SECRET}'` (and mandate `caddy validate --config /etc/caddy/Caddyfile` verification).
2. Add optional dual-secret rotation support in `Caddyfile` + `docker-compose.prod.yml`: optional `AUREUS_ORIGIN_SECRET_PREVIOUS` (default empty `""`, validated `[0-9a-f]{64}` only when non-empty):
   `{http.request.header.X-Aureus-Origin-Secret} == '{$AUREUS_ORIGIN_SECRET}' || ('{$AUREUS_ORIGIN_SECRET_PREVIOUS:}' != '' && {http.request.header.X-Aureus-Origin-Secret} == '{$AUREUS_ORIGIN_SECRET_PREVIOUS:}')`
   so rotation executes cleanly with zero downtime (add new secret + move old to `_PREVIOUS` on KVM1 → reload Caddy → update Vercel + deploy `cd-frontend-web.yml` → clear `_PREVIOUS` on KVM1 → reload Caddy).

---

### F-2 [CRITICAL] — `aureus-frontend-web/vercel.ts` (`@vercel/config@0.15.3`) Breaks `tsc -b` (`npm run build`) Across CI, Local, and E2E, and Alternative `Router.getConfig()` Silently Hijacks `/api/*` (`AD-29`, `AD-24`, `AD-10`, `AD-12`, `AD-31`)

**Incompatible Pair:**
- **Unit A (Story 13.2 — `aureus-frontend-web/vercel.ts` & `tsconfig.node.json`)** obeys `AD-29 (1)` literally:
  - Installs `@vercel/config` `^0.15.3` (pinned in Stack table) as `devDependency`.
  - Adds `"vercel.ts"` to `aureus-frontend-web/tsconfig.node.json`'s `"include"`.
  - Exports `export const config: VercelConfig` with `git: { deploymentEnabled: false }`, `headers: [...]`, and `rewrites: [routes.rewrite('/api/(.*)', ..., { requestHeaders: { 'x-aureus-origin-secret': deploymentEnv('AUREUS_ORIGIN_SECRET') } }), routes.rewrite('/login/oauth2/code/(.*)', ..., { requestHeaders: ... }), routes.rewrite('/((?!assets/|.*\\.[a-zA-Z0-9]+$).*)', '/index.html')]`.
- **Unit B (Epic 12 `ci-pr-gate.yml` `frontend-web` + `aureus-scripts/run-unit-tests.sh` + Epic 9 `aureus-e2e` Nginx Dockerfile + `cd-frontend-web.yml`)** obeys `AD-10`, `AD-12`, `AD-24`, `AD-31`:
  - Runs `npm run build` (`tsc -b && vite build` in `aureus-frontend-web/package.json`), which type-checks both `tsconfig.app.json` and `tsconfig.node.json`.

**Concrete Failure Modes (Empirically Reproduced):**
1. **Guaranteed `TS2322` Compile Failure Breaking Every Build (`ci-pr-gate.yml`, `run-unit-tests.sh`, `aureus-e2e`, `vercel build`):**
   - Verified directly against `@vercel/config@0.15.3` (`dist/router.d.ts:534`, `dist/types.d.ts:484`, `dist/router.js:211-235`) and compiled using the repository's actual `aureus-frontend-web/node_modules/.bin/tsc` (`6.0.2`) + `aureus-frontend-web/tsconfig.node.json`:
     - `routes.rewrite(source, destination, { requestHeaders })` has return type **`Rewrite | Route`** and at runtime returns a low-level **`Route`** object `{ src, dest, transforms: [...] }` (no `source`/`destination` properties!).
     - `VercelConfig.rewrites` is strictly typed as **`Rewrite[]`** (requiring `source: string` and `destination: string`).
     - Actual `tsc` output reproduced on the literal `AD-29` `vercel.ts`:
       ```text
       vercel.ts:12:5 - error TS2322: Type 'Rewrite | Route' is not assignable to type 'Rewrite'.
         Type 'Route' is not assignable to type 'Rewrite'.
           Types of property 'source' are incompatible.
             Type 'string | undefined' is not assignable to type 'string'.
       ```
2. **Incompatible `routes` vs `headers` Schema Trap if Moved to `config.routes`:**
   - If a developer resolves `TS2322` by moving the array to `config.routes` while keeping `config.headers`, Vercel schema validation rejects the compiled config (explicitly documented in `@vercel/config@0.15.3/dist/router.js:485`: *"Vercel doesn't allow mixing routes with redirects, rewrites, headers, cleanUrls, or trailingSlash"*).
   - Furthermore, converting everything to low-level `config.routes` without inserting `{ handle: 'filesystem' }` between the `/api/*` + `/login/oauth2/code/*` routes and the SPA fallback breaks static asset serving (`/assets/*`, `/index.html`, `/favicon.svg`) or intercepts static files before filesystem lookup.
3. **`createRoutes().getConfig()` Silently Reorders SPA Fallback *Before* `/api/*`:**
   - If a developer tries the builder API (`createRoutes()` + `.rewrite(...)` + `.getConfig()`) to avoid `TS2322`, `@vercel/config@0.15.3/dist/router.js:518-524` emits:
     ```js
     const combinedRoutes = [
         ...routesFromRedirects,
         ...routesFromLegacyRewrites,   // <-- SPA fallback (no transforms!) runs FIRST!
         ...routesFromRewrites,         // <-- /api/* & /login/oauth2/code/* (with transforms) run AFTER!
         ...this.routeRules,
         ...routesFromHeaders,
     ];
     ```
   - Because the SPA fallback has no `transforms` (classified as `legacyRewrites`) while `/api/(.*)` and `/login/oauth2/code/(.*)` have `transforms` (`rewritesNeedingRoutes`), `getConfig()` puts `/((?!assets/|.*\.[a-zA-Z0-9]+$).*)` **ahead of** `/api/(.*)` and `/login/oauth2/code/(.*)`, hijacking every API and OAuth2 callback request to `/index.html` (`200 text/html`)!
4. **Misleading `deploymentEnv` Mental Model in `AD-31`:**
   - `AD-31 (2)` states `vercel build --prod` compiles `vercel.ts` *"com `AUREUS_ORIGIN_SECRET` obtido do projeto Vercel"*. In reality (`dist/router.js:41-43, 198-203`), `deploymentEnv('AUREUS_ORIGIN_SECRET')` emits the placeholder `"$AUREUS_ORIGIN_SECRET"` + `env: ['AUREUS_ORIGIN_SECRET']` on the transform; the secret value is **resolved at request time by Vercel's edge routing layer** from the deployment's Production env vars (requiring `env: ['AUREUS_ORIGIN_SECRET']` to remain intact in the compiled `.vercel/output/config.json`).

**Required Spine Fix (`AD-29`, `AD-31`):**
1. Pin the exact, `tsc -b`-clean, Vercel-schema-valid `aureus-frontend-web/vercel.ts` representation:
   - Either use low-level `config.routes` **exclusively** (no sibling `headers`/`rewrites`/`redirects` keys!) with explicit phase ordering: (1) security/cache header routes with `continue: true`, (2) `/api/(.*)` and `/login/oauth2/code/(.*)` proxy routes with `transforms` (`request.headers` `set` `x-aureus-origin-secret` → `deploymentEnv('AUREUS_ORIGIN_SECRET')`, `env: ['AUREUS_ORIGIN_SECRET']`), (3) `{ handle: 'filesystem' }`, (4) SPA fallback route `/((?!assets/|.*\.[a-zA-Z0-9]+$).*)` → `/index.html`; **OR** verify via `vercel build --prod` + `tsc -b` with the exact pinned `@vercel/config` / `vercel` versions whether `routes.rewrite` inside `rewrites` is supported by `vercel@69.6.0` and pin the exact typing/adapter without `createRoutes().getConfig()`.
2. Require Story 13.2's Vitest suite in `aureus-frontend-web/` to validate the compiled route list **including phase order (`filesystem` vs proxy vs SPA fallback), `transforms[].env` containing `'AUREUS_ORIGIN_SECRET'`, and absence of forbidden mixed keys (`routes` + `headers`/`rewrites`)**, and require `npm run build` (`tsc -b && vite build`) to pass with `vercel.ts` included in `tsconfig.node.json`.
3. Update `AD-31 (2)` to accurately state that `deploymentEnv('AUREUS_ORIGIN_SECRET')` binds the routing transform placeholder `$AUREUS_ORIGIN_SECRET` (`env: ['AUREUS_ORIGIN_SECRET']`) resolved at edge runtime from Vercel Production Env Vars.

---

### F-3 [CRITICAL] — `cd-backend.yml` Fractures Across 3 Seams: `Caddyfile` Path Mismatch, Unreloaded Bind-Mounted `Caddyfile` (+ Inode Detachment), and `.env` vs `.image.env` Compose Interpolation Crash (`AD-28`, `AD-31`, `Structural Seed`, `Deferred`)

**Incompatible Pair:**
- **Unit A (Story 13.1/13.2 — `docker-compose.prod.yml` & `deploy/kvm1/Caddyfile`)** obeys `AD-28`, `Structural Seed`, `Capability Map`, and `Deferred`:
  - Places `Caddyfile` at `deploy/kvm1/Caddyfile` (matching `Árvore Mínima na Raiz` and `Capability Map` Story 13.2).
  - Bind-mounts `./deploy/kvm1/Caddyfile:/etc/caddy/Caddyfile:ro` (single-file `:ro` mount per `AD-28 (1)`).
  - Declares `${BACKEND_IMAGE_TAG:?}`, `${API_ORIGIN_HOST:?}`, `${ACME_EMAIL:?}`, `${AUREUS_ORIGIN_SECRET:?}` and the 7 `C-2` env vars in `docker-compose.prod.yml` (`AD-28`).
- **Unit B (Story 13.3 — `.github/workflows/cd-backend.yml`)** obeys `AD-31 (1)` literally:
  - Declares `paths: ['aureus-backend-api/**', 'docker-compose.prod.yml', 'Caddyfile', '.github/workflows/cd-backend.yml']`.
  - Syncs `docker-compose.prod.yml` and `Caddyfile` to KVM1 via SSH (`scp`/`rsync`), writes `BACKEND_IMAGE_TAG=sha-<github.sha>` into `.image.env` (preserving `.env` untouched), and executes:
    `docker compose -f docker-compose.prod.yml pull backend && docker compose -f docker-compose.prod.yml up -d --wait --wait-timeout <N>`

**Concrete Failure Modes (Empirically Verified):**
1. **`Caddyfile` Path Contradiction Silently Disables CD:**
   - `AD-31 (1)` hardcodes root `Caddyfile` in `cd-backend.yml`'s `paths:` and sync step, whereas `Structural Seed`, `Capability Map` (Story 13.2), and `Deferred` place it at `deploy/kvm1/Caddyfile` (or leave the path deferred to `bmad-spec`). Edits to `deploy/kvm1/Caddyfile` **never trigger `cd-backend.yml`** (or break `scp` looking for `./Caddyfile` in repo root).
2. **Bind-Mounted `Caddyfile` Changes NEVER Take Effect on `docker compose up -d --wait` (and Atomic `rsync`/`mv` Detaches the Inode!):**
   - `docker compose up -d` hashes only container/compose specs — **never** the content of host bind-mounted files. When a security rule (e.g., blocking an endpoint or updating CEL matcher) is pushed to `Caddyfile`, `cd-backend.yml` uploads the file, runs `docker compose up -d --wait` (which prints `Container caddy Running`, exits `0`), passes existing smokes against the **stale** in-memory Caddy config, and reports **GREEN** while production continues running the old `Caddyfile` indefinitely!
   - Worse: if `cd-backend.yml` transfers `Caddyfile` via `rsync` (default atomic write-temp-and-rename) or `mv`, the host file receives a **new inode**, while Docker's single-file bind mount (`./Caddyfile:/etc/caddy/Caddyfile:ro`) remains pinned to the **deleted old inode** inside the running container — so even running `docker compose exec -T caddy caddy reload --config /etc/caddy/Caddyfile` reloads the **stale** file!
   - Conversely, blindly restarting/recreating `caddy` without running `caddy validate` first causes a syntax typo in `Caddyfile` to crash Caddy into a restart loop, taking down TLS for `api.aureus.guilhermepagio.dev`.
3. **`.env` vs `.image.env` Docker Compose Interpolation Crash (Empirically Reproduced):**
   - Tested directly with `docker compose` (`v5.4.0` / Compose Spec v2 semantics):
     - Running bare `docker compose -f docker-compose.prod.yml pull backend` (literal `AD-31 (1)`) when `BACKEND_IMAGE_TAG` lives in `.image.env`:
       `error while interpolating services.backend.image: required variable BACKEND_IMAGE_TAG is missing a value` → **HARD FAIL**.
     - Passing single `--env-file .image.env` **replaces** default `.env` loading:
       `error while interpolating services.caddy.environment: required variable AUREUS_ORIGIN_SECRET is missing a value` → **HARD FAIL**.
     - Only passing **both** `--env-file .env --env-file .image.env` works — and if `cd-backend.yml` instead injects `BACKEND_IMAGE_TAG` only as an ephemeral SSH shell env var (option mentioned in `AD-31`), no persisted tag exists on disk, so any subsequent operator `docker compose ps/logs/up -d` or VPS reboot fails!

**Required Spine Fix (`AD-28`, `AD-31`, `Deferred`):**
1. **Pin canonical repo path right in `AD-28` and `AD-31`** (do not leave it split/deferred): e.g. `deploy/kvm1/Caddyfile` and `deploy/kvm1/.env.prod.example`, and make `cd-backend.yml`'s `paths:` reference `deploy/kvm1/Caddyfile` explicitly.
2. **Fix Caddy mount & validated zero-downtime reload:**
   - Mount the **directory** (e.g., `./caddy:/etc/caddy:ro`) rather than a single file (eliminating single-file inode detachment on atomic sync), OR overwrite in-place;
   - In `cd-backend.yml`, always execute **validate-then-reload** after syncing: `docker compose ... exec -T caddy caddy validate --config /etc/caddy/Caddyfile && docker compose ... exec -T caddy caddy reload --config /etc/caddy/Caddyfile --force` (with `up -d` handling initial creation before reload if `caddy` was not yet running).
3. **Mandate exact two-file Compose invocation contract:** Persist `BACKEND_IMAGE_TAG=sha-<github.sha>` in `.image.env` (written atomically alongside untouched `.env`) and require **every** Compose command in `cd-backend.yml` and KVM1 runbooks (`pull`, `up`, `exec`, `logs`, rollback) to pass `--env-file .env --env-file .image.env` (never bare `docker compose` or single `--env-file .image.env`), removing the contradictory ephemeral-env-var alternative.

---

### F-4 [HIGH] — First-Time Bootstrap Mutual Deadlock (`cd-backend.yml` ↔ `cd-frontend-web.yml`) & Unprotected Rollback on Failed Deploy / Destructive Flyway Migration (`AD-28`, `AD-31`, `C-2`, `AD-4`)

**Incompatible Pair:**
- **Unit A (`cd-backend.yml` — `AD-31 (1)`):**
  - Fail-closed post-deploy smoke **(b)** requires `https://aureus.guilhermepagio.dev/api/v1/auth/me` → HTTP `401` (routing through Vercel `aureus-frontend-web`).
  - Runs `docker compose ... up -d --wait` (in-place container replacement) with no automated rollback on failure, assuming `"rollback rápido pela tag sha-*/backend-v* anterior"`.
- **Unit B (`cd-frontend-web.yml` — `AD-31 (2)` + `application.yaml` `C-2` + Flyway `AD-4`):**
  - Fail-closed post-deploy smoke requires `https://aureus.guilhermepagio.dev/api/v1/auth/me` → HTTP `401` (routing through KVM1 Caddy + Backend).
  - `application.yaml` enforces `spring.jpa.hibernate.ddl-auto=validate` (`C-2`) and Flyway `12.4.0` enforces `validateOnMigrate=true` (verified in `FlywayModel.java:72-74`: ignores only `*:future`, **not** `*:failed`).

**Concrete Failure Modes:**
1. **Bootstrap & Disaster-Recovery Chicken-and-Egg Deadlock:**
   - On the first production deployment (or clean rebuild after secret rotation/VPS replacement):
     - Running `cd-backend.yml` first starts KVM1 cleanly, passes `/actuator/health` and `api.aureus.guilhermepagio.dev -> 403`, then **FAILS RED** on smoke **(b)** because Vercel `.dev` has not deployed `vercel.ts` yet (`404` or `200 text/html`).
     - Running `cd-frontend-web.yml` first deploys Vercel `.dev` cleanly, then **FAILS RED** on `/api/v1/auth/me -> 401` because KVM1 Caddy/Backend is not up yet (`502`/`504`).
   - Additionally, during normal operations, coupling `cd-backend.yml`'s pass/fail gate to Vercel availability (and `cd-frontend-web.yml`'s gate to KVM1 availability) prevents deploying an emergency frontend hotfix (e.g., `/demonstracao/*` Demo Mode) during a KVM1 incident, or fixing a broken KVM1 API while Vercel has a routing regression.
2. **In-Place Deploy Leaves Production in `502` on Failure, and Destructive/Failed Flyway Migrations Break Image-Only Rollback:**
   - `docker compose up -d --wait` stops and removes the running healthy `sha-OLD` `backend` container *before* starting `sha-NEW`. If `sha-NEW` fails its healthcheck or post-deploy smoke, `cd-backend.yml` exits non-zero while **production stays down (`502`)** because no previous tag capture + automatic rollback is mandated.
   - Even with manual rollback to `sha-OLD`:
     - If `sha-NEW` applied a destructive Flyway migration (`DROP COLUMN`, `RENAME COLUMN`, `ALTER TYPE`), `sha-OLD` fails to boot under `spring.jpa.hibernate.ddl-auto=validate` (`C-2`).
     - If `sha-NEW`'s Flyway migration failed mid-way and left a `success=false` row in `flyway_schema_history`, `sha-OLD` crashes on Flyway `validateOnMigrate=true` until manual `flyway repair`/DB restore.
     - `Deferred` defers logical `pg_dump` backup policy to `bmad-spec`, leaving no architectural invariant protecting rollback across schema changes!

**Required Spine Fix (`AD-4`, `AD-28`, `AD-31`):**
1. **Decouple origin smoke from cross-edge smoke & define bootstrap order:**
   - `cd-backend.yml` must verify **KVM1 self-contained fail-closed gates** first: (i) internal `/actuator/health` `UP`, (ii) `https://api.aureus.guilhermepagio.dev/api/v1/auth/me` **without** secret → `403`, (iii) `https://api.aureus.guilhermepagio.dev/api/v1/auth/me` **with** `X-Aureus-Origin-Secret` read locally from KVM1 `.env` inside the SSH session (never printed!) → `401`, and (iv) `/actuator/health` on `api.aureus.guilhermepagio.dev` → `!= 200`. Only then run the cross-origin `.dev/api/v1/auth/me == 401` check (or skip it via explicit `workflow_dispatch` `bootstrap=true` input on initial go-live before `cd-frontend-web.yml` runs first). This establishes a deterministic bootstrap order: `cd-backend.yml` first → `cd-frontend-web.yml` second.
2. **Automated rollback + expand-contract DB contract:**
   - Mandate in `AD-31 (1)` that `cd-backend.yml` captures `PREV_TAG` from `.image.env` (when present) before updating, takes a pre-deploy logical `pg_dump` (or verifies backup) before running migrations, and on `up -d --wait` or KVM1 smoke failure restores `PREV_TAG` into `.image.env` and re-runs `up -d --wait` (still failing the workflow so the regression is visible).
   - Add a schema-compatibility rule to `AD-4`/`AD-31`: production Flyway migrations must follow **expand-contract** (backward-compatible with `N-1` JAR for at least one release cycle; destructive drops/renames only in a subsequent release after `N-1` is retired) so image-tag rollback remains genuinely viable under `C-2` (`ddl-auto=validate`).

---

### F-5 [HIGH] — `release.yml` (`AD-33`) Leaks Cross-Package PRs Into Release Notes, Fails GHCR Lookup on Multi-Commit Pushes / CD Races, and Lacks Tag Protection & Ancestor Filtering (`AD-16`, `AD-27`, `AD-31`, `AD-33`)

**Incompatible Pair:**
- **Unit A (`cd-backend.yml` in `AD-31` + `main` Ruleset in `AD-27`):**
  - `AD-27` enforces PR-only merges to `main` with `CI Gate`, without prohibiting rebase/fast-forward multi-commit merges and without protecting `refs/tags/*`.
  - `AD-31 (1)` builds and publishes `ghcr.io/guilhermepagio/projeto-aureus-backend:sha-<github.sha>` ONLY for the push tip `github.sha` on `push` to `main` (taking ~3–5 min).
- **Unit B (`release.yml` in `AD-33`):**
  - Step 3 resolves `TARGET_SHA` as the last commit up to `$GITHUB_SHA` touching `aureus-backend-api/` and re-tags `sha-<TARGET_SHA>` to `backend-vX.Y.Z` via `docker buildx imagetools create`.
  - Step 4 computes `PREVIOUS_TAG` via `git tag -l "${PREFIX}v*" --sort=-v:refname` (excluding current tag) and runs `gh release create "$CURRENT_TAG" --generate-notes --notes-start-tag "$PREVIOUS_TAG" --latest=false`.

**Concrete Failure Modes:**
1. **Release Notes Still Polluted by Other Packages (Contradicts `AD-33`'s Own `Prevents:`):**
   - `AD-33` claims `--notes-start-tag "$PREVIOUS_TAG"` prevents *"notas de versão poluídas por PRs de outros pacotes do monorepo"*.
   - In GitHub's Release Notes API, `--notes-start-tag` sets **only** the start commit of the comparison range (`PREVIOUS_TAG..CURRENT_TAG`). GitHub still includes **every PR merged to `main` across the entire monorepo** (`aureus-frontend-web/`, `aureus-landing-page/`, `aureus-e2e/`, `_bmad-output/`) within that range. `.github/release.yml` only filters by PR labels/authors, never by directory path.
2. **`TARGET_SHA` Does Not Exist in GHCR on Multi-Commit Rebase/FF Merges (+ Race With `cd-backend.yml`):**
   - If a 2-commit PR (`C1` modifying `aureus-backend-api/pom.xml` + code, `C2` updating `aureus-docs/`) is merged onto `main` via rebase/fast-forward, GitHub fires `push` to `main` once with `github.sha = C2`. `cd-backend.yml` publishes **`sha-C2`** (never `sha-C1`).
   - When the maintainer tags `backend-v1.0.1` on `C2`, `release.yml` runs `git log -1 --format=%H "$GITHUB_SHA" -- aureus-backend-api/` → resolves **`TARGET_SHA = C1`** → fails with **`404 manifest unknown`** looking for `sha-C1`!
   - Even on a squash merge where `TARGET_SHA == $GITHUB_SHA`, pushing `backend-v1.0.1` right after merge starts `release.yml` (~15s) concurrently with `cd-backend.yml` (~3–5 min), causing deterministic failure unless the operator manually waits for `cd-backend.yml` to finish and remembers to re-run `release.yml`.
3. **Unprotected Mutable Tags + Non-Idempotent Re-Run + `PREVIOUS_TAG` Inversion:**
   - `AD-27` protects branch `main`, leaving `refs/tags/{backend,web,landing}-v*` unprotected against deletion or force-push. Re-pointing an existing tag `backend-v1.0.0` triggers `release.yml` to **silently overwrite** the supposedly immutable GHCR tag `backend-v1.0.0` via `docker buildx imagetools create`, while `gh release create` fails with `422 already_exists` — leaving GHCR and GitHub Releases pointing to different commits/digests!
   - `git tag -l "${PREFIX}v*" --sort=-v:refname` without `--merged "$GITHUB_SHA"` and strictly-lower version filtering selects a *newer* version (e.g., `backend-v1.1.0`) as `--notes-start-tag` if a patch/backport tag (`backend-v1.0.2`) is ever cut or re-run.

**Required Spine Fix (`AD-27`, `AD-31`, `AD-33`):**
1. **Fix monorepo notes scoping:** Either generate path-scoped release notes explicitly from `git log "${PREVIOUS_TAG}..${CURRENT_TAG}" -- <pkg-dir>` (passed via `--notes` / `--notes-file`, optionally combining with PR links via `gh api`) OR document honestly that `--generate-notes --notes-start-tag` scopes only the tag baseline while `.github/release.yml` requires package labels (and enforce package labels or drop the false claim in `Prevents:`). Path-filtered commit/PR changelog generation via `git log -- <pkg-dir>` is deterministic and requires zero manual labeling.
2. **Fix `TARGET_SHA` ↔ GHCR contract:** Require either (a) squash-only/merge-commit policy in `AD-27` AND check `sha-$GITHUB_SHA` first before falling back to `git log -1 --first-parent --format=%H "$GITHUB_SHA" -- aureus-backend-api/` (so `TARGET_SHA` always resolves a `main` first-parent push tip that actually triggered `cd-backend.yml`!), OR (b) `cd-backend.yml` pushes `sha-<github.sha>` AND `release.yml` searches first-parent commits on `main` touching `aureus-backend-api/` and fails clearly if `cd-backend.yml` is still in progress (or polls briefly / documents post-CD tagging order).
3. **Protect release tags & make `release.yml` idempotent/safe:** Extend `AD-27` with a GitHub Tag Ruleset blocking deletion and non-fast-forward updates on `backend-v*`, `web-v*`, `landing-v*`; in `AD-33`, filter `PREVIOUS_TAG` via `git tag --merged "$GITHUB_SHA" -l "${PREFIX}v*" --sort=-v:refname` selecting only tags strictly lower than `$CURRENT_TAG`; and fail-closed if the GitHub Release or GHCR tag already points to a different digest.

---

### F-6 [MEDIUM] — `aureus-landing-page/vercel.json` `git` Key Seam With Story 11.2 Tests & Vercel CLI Monorepo `Root Directory` Execution Contract (`AD-15`, `AD-30`, `AD-31`, `AD-32`)

**Incompatible Pair:**
- **Unit A (Story 11.2 — `aureus-landing-page/vercel.json` Vitest test suite per `AD-15` + Vercel Dashboard `Root Directory` settings + GitHub Secrets in `AD-32`):**
  - `AD-15` explicitly warns Story 11.2 tests to allow a future `headers` key in `aureus-landing-page/vercel.json`, while forbidding `routes`, `cleanUrls`, `trailingSlash` — **without** mentioning the future `"git"` key added by `AD-30`!
  - `AD-32 (2)` names the GitHub Environment `production` secrets `VERCEL_FRONTEND_PROJECT_ID` and `VERCEL_LANDING_PROJECT_ID`, while Vercel CLI expects `VERCEL_PROJECT_ID` + `VERCEL_ORG_ID` + `--token`.
- **Unit B (Story 13.3 — `aureus-landing-page/vercel.json` per `AD-30` & `cd-frontend-web.yml` / `cd-landing-page.yml` per `AD-31`):**
  - Adds `"git": { "deploymentEnabled": false }` to `aureus-landing-page/vercel.json`.
  - Executes `vercel pull --yes --environment=production`, `vercel build --prod`, `vercel deploy --prebuilt --prod` from the repository root against projects whose `Root Directory` is `aureus-frontend-web` / `aureus-landing-page`.

**Concrete Failure Modes:**
1. **Story 11.2 Strict-Key Test Breakage:** A Story 11.2 builder obeying `AD-15` literally may assert `Object.keys(vercelJson)` is a subset of `['redirects', 'rewrites', 'headers']`. When Story 13.3 adds `"git": { "deploymentEnabled": false }` per `AD-30`, Story 11.2's Vitest suite fails on `landing-page` CI (`AD-24`).
2. **Vercel CLI Monorepo Context & Secret Hygiene Gaps:**
   - `AD-31 (2)-(3)` states `"executada a partir da raiz do repositório"` without specifying: (a) mapping `VERCEL_PROJECT_ID: ${{ secrets.VERCEL_FRONTEND_PROJECT_ID }}` (or `VERCEL_LANDING_PROJECT_ID`), `VERCEL_ORG_ID: ${{ secrets.VERCEL_ORG_ID }}`, and `--token="${{ secrets.VERCEL_TOKEN }}"`; (b) guaranteeing `vercel pull`, `vercel build`, and `vercel deploy --prebuilt` all run in the **same** working directory (repo root when `Root Directory` is set in Vercel project settings — never switching `working-directory` between steps or mixing `--cwd`, which triggers `Provided path does not exist` path duplication); and (c) guaranteeing `.vercel/.env.production.local` (written to runner disk by `vercel pull`, containing `AUREUS_ORIGIN_SECRET` in `cd-frontend-web.yml`!) is never cached, logged, or uploaded as an artifact.

**Required Spine Fix (`AD-15`, `AD-30`, `AD-31`):**
1. Update `AD-15` alongside `AD-30` to reserve **both** `headers` and `git` keys in `aureus-landing-page/vercel.json` so Story 11.2 tests never reject `"git"`.
2. In `AD-31 (2)-(3)`, explicitly specify the env var mapping (`VERCEL_ORG_ID`, `VERCEL_PROJECT_ID` from the per-project secret, `--token`), identical execution directory across all 3 CLI commands (`pull`/`build`/`deploy --prebuilt`), and prohibition on caching/uploading `.vercel/` (which contains pulled production env vars).

---

### F-7 [MEDIUM] — PostgreSQL `shm_size` Omission & `max_connections` Superuser-Reserve Boundary Under `< 3 GB` KVM1 Memory Budget (`AD-28`)

**Incompatible Pair:**
- **Unit A (Story 13.1 — `docker-compose.prod.yml` `postgres:16-alpine`):** Obeys `AD-28 (3)` literally — sets `mem_limit` and tunes `shared_buffers` (e.g., `128MB`–`256MB`), `effective_cache_size`, `work_mem`, `maintenance_work_mem`, and `max_connections` satisfying `hikari_pool <= max_connections`, without setting `shm_size`.
- **Unit B (`aureus-backend-api` HikariCP default `maximumPoolSize=10` + `pg_isready` healthcheck + `pg_dump` + Docker default `64 MB` `/dev/shm`):**
  - `postgres:16-alpine` defaults to `dynamic_shared_memory_type=posix`, allocating dynamic shared memory in `/dev/shm` (which Docker caps at `64 MB` unless `shm_size` is set, and whose usage counts against the container's `mem_limit` cgroup!).
  - PostgreSQL defaults `superuser_reserved_connections=3`.

**Concrete Failure Modes:**
1. **`/dev/shm` `ENOSPC` Crash:** If `shared_buffers` / parallel query dynamic shared memory exceeds Docker's default `64 MB` `/dev/shm`, PostgreSQL fails queries with `ERROR: could not resize shared memory segment "/PostgreSQL.xxx": No space left on device`.
2. **Connection Starvation on Literal `<= max_connections`:** If a builder sets `max_connections=10` to match HikariCP's default `10` (obeying `<= max_connections` literally), PostgreSQL reserves `3` superuser slots leaving only `7` slots for a non-superuser app role (or collides with `pg_isready` healthchecks and `pg_dump` backups), causing `FATAL: remaining connection slots are reserved for roles with the SUPERUSER attribute` / `sorry, too many clients already`.

**Required Spine Fix (`AD-28`):**
- Mandate explicit `shm_size` on `postgres` in `docker-compose.prod.yml` (sized to cover `shared_buffers`/DSM headroom and accounted for inside `postgres`'s `mem_limit`), and tighten the connection invariant from `<= max_connections` to `max_connections >= hikari_max_pool_size + superuser_reserved_connections + headroom` (e.g., pin explicit `SPRING_DATASOURCE_HIKARI_MAXIMUM_POOL_SIZE` `<= 10` on `backend` and `max_connections >= 30` on `postgres`).

---

### F-8 [LOW] — PR Gate Blind Spot on `docker-compose.prod.yml` / `Caddyfile`, Bare `/api` Fallback Edge Case, and `XSRF-TOKEN` `SameSite` Clarification (`AD-22`, `AD-29`, `AD-7`)

**Concrete Seam Issues:**
1. **Zero PR-Time Validation for Production Infra Files (`AD-22` vs `AD-28`/`AD-31`):**
   - `dorny/paths-filter@v4` in `AD-22` defines 5 filters (`backend`, `frontend`, `landing`, `e2e`, `security`), **none** of which include `docker-compose.prod.yml` or `deploy/kvm1/Caddyfile`. A PR modifying only production Compose or Caddy config passes `CI Gate` with all 5 filters `false` (zero checks!) and merges straight to `main`, triggering `cd-backend.yml` into production with an unvalidated file.
   - *Fix:* Either include `docker-compose.prod.yml` and `deploy/kvm1/**` in a lightweight infra validation check in `ci-pr-gate.yml` (`docker compose -f docker-compose.prod.yml config -q` with dummy env + `caddy validate`), or at minimum mandate pre-reload `docker compose config` + `caddy validate` in `cd-backend.yml` (per F-3).
2. **Bare `/api` and `/login/oauth2/code` Without Trailing Slash (`AD-29 (1)`):**
   - `routes.rewrite('/api/(.*)', ...)` and `routes.rewrite('/login/oauth2/code/(.*)', ...)` require a trailing `/`. Requests to bare `/api` or `/login/oauth2/code` fall through to the SPA fallback (`/index.html`, returning `200 text/html`), whereas Caddy returns `404`. Low operational impact (app never calls bare `/api`), but easy to align by excluding `api$|login/oauth2/code$` from the SPA fallback negative lookahead or matching `/api(?:/(.*))?`.
3. **`XSRF-TOKEN` `SameSite` Attribute Clarity (`AD-29 (4)` vs `SecurityConfig.java`):**
   - Verified in `SecurityConfig.java:33-36` and `spring-security-web-7.1.1` `CookieCsrfTokenRepository.java:91-106`: `withHttpOnlyFalse()` emits `XSRF-TOKEN` with `Secure` (via `request.isSecure()`) and `Path=/`, **without** an explicit `SameSite=` directive on the wire (relying on browsers' default `Lax` behavior). `AD-29 (4)` already limits `SameSite=Lax` to `"em sessão/handshake"`, which is accurate — adding one parenthetical note (`XSRF-TOKEN` without explicit `SameSite` relying on browser default `Lax` unless `setCookieCustomizer` is configured) prevents a Story 13.2 smoke test from asserting `SameSite=Lax` on `XSRF-TOKEN`'s `Set-Cookie` header and failing.
