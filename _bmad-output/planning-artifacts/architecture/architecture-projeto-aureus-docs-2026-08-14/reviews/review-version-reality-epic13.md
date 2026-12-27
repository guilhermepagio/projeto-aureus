# Reviewer Gate — Version & Reality Verification (Epic 13: AD-28..AD-33 & Stack)

- **Target:** `ARCHITECTURE-SPINE.md` (Epic 13 update: `AD-28`–`AD-33`, `Stack`, `Envelope Operacional`, `Capability → Architecture Map`)
- **Date:** 2026-12-27
- **Reviewer Role:** Version & Reality Verification Reviewer
- **Verdict:** **CHANGES REQUIRED (BLOCKING)** — **2 Critical**, **1 High**, **3 Medium**, **3 Low**

---

## Executive Summary

Most of the Epic 13 architecture is well-grounded in late-2026 reality (Spring Boot 4.1.1 / Tomcat 11.0.26 `RemoteIpValve` defaults, Spring Security 7.1.1 cookie flags, Caddy `v2.11.9` `reverse_proxy` `header_up` precedence, Docker Actions Node 24 major versions, `docker buildx imagetools create`, `gh release create` flags, and Vercel CLI repo-root monorepo execution).

However, direct inspection of the published packages (`@vercel/config@0.15.3` & `0.16.5`, `@vercel/cli-support@69.10.0`, `@vercel/routing-utils@6.6.6`) and upstream source (`caddyserver/caddy` tag `v2.11.9`) uncovered **two blocking Critical defects in `AD-29`** that will fail at compile/build/startup time if left uncorrected, plus **one High conceptual/operational mismatch** in `AD-29`/`AD-31`/`AD-32` around `deploymentEnv()` and Vercel Secret/Sensitive environment variables.

---

## Critical Findings (Blocking)

### [CRITICAL-1] `AD-29`: Mixing top-level `headers` and `rewrites` (with `routes.rewrite(..., { requestHeaders })`) in `aureus-frontend-web/vercel.ts` fails BOTH `vercel build --prod` AND `tsc -b`

- **Location:** `AD-29` (`aureus-frontend-web/vercel.ts`), `Stack` (`@vercel/config`)
- **Claim in Spine:** `aureus-frontend-web/vercel.ts` (`@vercel/config/v1`, included in `tsconfig.node.json`) exports `config: VercelConfig` declaring `git: { deploymentEnabled: false }`, `headers` (security + cache headers), AND `rewrites` built via `routes.rewrite('/api/(.*)', 'https://api.aureus.guilhermepagio.dev/api/$1', { requestHeaders: { 'x-aureus-origin-secret': deploymentEnv('AUREUS_ORIGIN_SECRET') } })`, `routes.rewrite('/login/oauth2/code/(.*)', ..., { requestHeaders: ... })`, and the SPA fallback `routes.rewrite('/((?!assets/|.*\\.[a-zA-Z0-9]+$).*)', '/index.html')`.
- **Verified Reality (Runtime + TypeScript):**
  1. **`routes.rewrite` with `requestHeaders` returns a low-level `Route`, not a `Rewrite`:**
     In `@vercel/config@0.15.3` and `@vercel/config@0.16.5` (`dist/router.js:218-237`), whenever `transforms.length > 0` (which `requestHeaders` generates), `routes.rewrite(...)` returns `{ src: regexSrc, dest: convertedDest, transforms }` (`Route`), NOT `{ source, destination }` (`Rewrite`).
  2. **`vercel build --prod` hard-fails with `NowBuildError` (`INVALID_VERCEL_CONFIG`):**
     In `@vercel/cli-support@69.10.0` (`dist/chunks/chunk-UWZFWMZB.js`, `normalizeConfig`), Vercel CLI checks whether any entry in `rewrites`, `redirects`, or `headers` uses low-level `"src" in item` format. Because `rewrites` has `"src"` (from `requestHeaders` transforms) while `headers` uses high-level `HeaderRule` (`source`/`headers`, no `"src"`), `normalizeConfig` unconditionally throws:
     ```text
     NowBuildError (code: "INVALID_VERCEL_CONFIG"):
     "Transforms (e.g., requestHeaders) require the `routes` format, which cannot be used alongside `rewrites`, `redirects`, or `headers`. Move everything into the `routes` array instead."
     ```
  3. **`tsc -b` (`aureus-frontend-web/tsconfig.node.json`) hard-fails with `TS2322`:**
     In both `@vercel/config@0.15.3` (`dist/types.d.ts:348,484`, `dist/router.d.ts:534`) and `@vercel/config@0.16.5` (`dist/types.d.ts:475-508,649`), `routes.rewrite(src, dest, options)` returns `Rewrite | Route`, whereas `VercelConfig['rewrites']` is strictly `Rewrite[]` (which requires `source`/`destination` and does NOT allow `request.headers` transforms — `0.15.3` has no `transforms` on `Rewrite`, and `0.16.5` only allows `type: 'request.path'`).
  4. **Missing `{ handle: 'filesystem' }` hazard in `routes` format:**
     In `@vercel/routing-utils@6.6.6` (`dist/index.js:419-424`), `getTransformedRoutes` automatically inserts `{ handle: 'filesystem' }` ONLY when `rewrites` is used; when using `routes: [...]`, `{ handle: 'filesystem' }` is NOT auto-inserted. Also note that `createRoutes()` + `router.getConfig()` in `@vercel/config` (`dist/router.js:460-535`) converts headers into `routes` *without* `continue: true`, places them *after* rewrites, and omits `{ handle: 'filesystem' }` — so `router.getConfig()` must NOT be used as a shortcut.
- **Required Fix in `AD-29`:**
  - Specify `export const config: VercelConfig = { git: { deploymentEnabled: false }, routes: [ ... ] }` (prohibiting top-level `headers`, `rewrites`, or `redirects` alongside `routes` in `aureus-frontend-web/vercel.ts`). Note `VercelConfig['routes']` is typed `RouteType[]`, which passes `tsc -b` cleanly.
  - Mandate explicit ordering inside `routes: [...]`:
    1. Security & static cache header routes with **`continue: true`** (e.g., `src: '^/(.*)$'` security headers + `src: '^/assets/(.*)$'` immutable cache);
    2. External proxy routes via `routes.rewrite('/api/(.*)', ...)` and `routes.rewrite('/login/oauth2/code/(.*)', ...)` with `requestHeaders: { 'x-aureus-origin-secret': deploymentEnv('AUREUS_ORIGIN_SECRET') }`;
    3. **`{ handle: 'filesystem' }`** so compiled Vite assets in `dist/` are served and missing `/assets/*` files fall through cleanly to `404`;
    4. SPA fallback route `{ src: '^/((?!assets/|.*\\.[a-zA-Z0-9]+$).*)$', dest: '/index.html', headers: { 'Cache-Control': 'no-cache' } }` (plus `Cache-Control: no-cache` on `/` and `/index.html`, or via `{ handle: 'hit' }` + `{ src: '^/index\\.html$', headers: { 'Cache-Control': 'no-cache' }, continue: true }`, so SPA navigations like `/login` and `/demonstracao/*` also receive `no-cache`).
  - Update the Vitest unit test requirement in `AD-29` to validate `config.routes` via `normalizeRoutes(config.routes)` from `@vercel/routing-utils` (checking `error === null`, `{ handle: 'filesystem' }` position, `continue: true` on header routes, and `transforms` emitting `args: '$AUREUS_ORIGIN_SECRET'` + `env: ['AUREUS_ORIGIN_SECRET']`).

---

### [CRITICAL-2] `AD-29`: Caddy CEL expression `header('X-Aureus-Origin-Secret') == '{$AUREUS_ORIGIN_SECRET}'` is invalid Caddy v2 syntax and fails at startup

- **Location:** `AD-29` (`Caddyfile` origin restriction)
- **Claim in Spine:** `validação por igualdade exata via matcher expression CEL (header('X-Aureus-Origin-Secret') == '{$AUREUS_ORIGIN_SECRET}' — proibido matcher header com wildcard *)`
- **Verified Reality (`caddyserver/caddy` tag `v2.11.9` source):**
  - In `modules/caddyhttp/matchers.go:1196-1209`:
    ```go
    func (MatchHeader) CELLibrary(_ caddy.Context) (cel.Library, error) {
        return CELMatcherImpl(
            "header",
            "header_matcher_request_map",
            []*cel.Type{CELTypeJSON},
            ...
        )
    }
    ```
  - In Caddy v2 CEL, `header(...)` is a matcher macro that accepts a **single JSON map argument** (`header({'X-Aureus-Origin-Secret': '...'})`) and returns **`bool`** — AND it delegates to `MatchHeader`, which **supports `*` wildcards**!
  - There is **no** 1-argument `header('Header-Name')` string-getter function in Caddy CEL. Passing a single string and comparing `== '{$AUREUS_ORIGIN_SECRET}'` fails `env.Compile` in `modules/caddyhttp/celmatcher.go:186-189` at Caddy startup with a CEL overload / type error (`found no matching overload for 'header' applied to '(string)'`).
- **Required Fix in `AD-29`:**
  - Replace the invalid CEL expression with Caddy's CEL placeholder comparison syntax (preprocessed by `MatchExpression.Provision` in `celmatcher.go:129,168` into `caddyPlaceholder(request, ...)` returning exact header string with zero wildcard expansion):
    - Positive match: `` `{http.request.header.X-Aureus-Origin-Secret} == '{$AUREUS_ORIGIN_SECRET}'` `` (or shorthand `` `{header.X-Aureus-Origin-Secret} == '{$AUREUS_ORIGIN_SECRET}'` ``)
    - Negative match (for immediate `403 Forbidden`): `` `{http.request.header.X-Aureus-Origin-Secret} != '{$AUREUS_ORIGIN_SECRET}'` ``
  - Note: `{$AUREUS_ORIGIN_SECRET}` is substituted at Caddyfile parse time (safe under the `[0-9a-f]{64}` hex constraint + Compose `${AUREUS_ORIGIN_SECRET:?}` fail-fast). Optionally, `{env.AUREUS_ORIGIN_SECRET}` evaluates the env var at runtime without parse-time string interpolation.

---

## High Findings

### [HIGH-1] `AD-29`, `AD-31`, `AD-32`: Misstated `deploymentEnv()` + `vercel pull` resolution flow for Vercel Secret/Sensitive env vars

- **Location:** `AD-29`, `AD-31` (`cd-frontend-web.yml`), `AD-32` (Vercel Project `aureus-frontend-web`)
- **Claim in Spine:**
  - `AD-31`: `vercel build --prod (compilando aureus-frontend-web/vercel.ts com AUREUS_ORIGIN_SECRET obtido do projeto Vercel sem expô-lo no bundle JS nem nos logs)`
  - `AD-32`: `Vercel Project aureus-frontend-web (Production Env Vars): guarda exclusivamente AUREUS_ORIGIN_SECRET (sensível, lido apenas no build de vercel.ts via deploymentEnv)`
- **Verified Reality:**
  1. **Vercel Secret (formerly *Sensitive*) env vars CANNOT be downloaded by `vercel pull`:**
     Confirmed in Vercel documentation (`https://vercel.com/docs/environment-variables/managing-environment-variables`) and `@vercel/cli-support@69.10.0` (`dist/chunks/chunk-I2CECUQ6.js` + `chunk-Y5ZER6BI.js`): Secret/Sensitive variables are write-only; `vercel pull` substitutes `[SENSITIVE]` and emits `secret_not_returned` warning. Furthermore, `compileVercelConfig` (`chunk-UWZFWMZB.js`) only runs `dotenv` against `.env` and `.env.local` (NOT `.vercel/.env.production.local`).
  2. **Why `deploymentEnv('AUREUS_ORIGIN_SECRET')` STILL works with Secret env vars (and is even safer than described):**
     Confirmed in `@vercel/config@0.15.3` & `0.16.5` (`dist/router.js:35-37` and `dist/router.d.ts:24-26`):
     ```js
     function deploymentEnv(name) {
       return `$${name}`;
     }
     ```
     `deploymentEnv('AUREUS_ORIGIN_SECRET')` does **NOT** read `process.env` or `.env.production.local` during `vercel build --prod`. It emits a symbolic reference `"args": "$AUREUS_ORIGIN_SECRET"` + `"env": ["AUREUS_ORIGIN_SECRET"]` into `.vercel/output/config.json`, which **Vercel's routing layer resolves server-side per deployment** from the project's Production Environment Variables (including Secret/Sensitive vars). Thus the plaintext secret never touches the GitHub Actions runner or `.vercel/output/config.json`.
- **Why this is High:**
  - If an implementer in Story 13.2/13.3 follows the current wording expecting `vercel pull` to provide `AUREUS_ORIGIN_SECRET` locally at build time, sees `[SENSITIVE]` / `secret_not_returned`, and "fixes" it by switching `vercel.ts` to `process.env.AUREUS_ORIGIN_SECRET` (or downgrading the var to non-Secret), it will either silently inject `"[SENSITIVE]"` / `undefined` into the proxy header or leak the secret into `.vercel/output/config.json` on the runner.
  - **Empirical Gate Note (Hobby + `--prebuilt`):** Vercel official docs (`https://vercel.com/docs/routing/rewrites`, `https://vercel.com/docs/project-configuration/vercel-ts`) document `transforms` (`request.headers` + `env` allowlist) with no Pro/Enterprise plan restriction (unlike Sandbox failover regions or multi-region functions, which explicitly state Pro/Enterprise). Still, because `vercel deploy --prebuilt --prod` relies on Vercel's platform expanding `transforms[].env` server-side for prebuilt `config.json` on the Hobby tier, `AD-31`'s fail-closed post-deploy smoke (`/api/v1/auth/me` → `401` via `.dev` and `403` direct on `api.`) must remain mandatory to confirm this end-to-end on the first production deploy.
- **Required Fix in `AD-29` / `AD-31` / `AD-32`:**
  - Correct the wording so it accurately states: `deploymentEnv('AUREUS_ORIGIN_SECRET')` compiles a symbolic placeholder (`$AUREUS_ORIGIN_SECRET` + `env: ["AUREUS_ORIGIN_SECRET"]`) into `.vercel/output/config.json` that Vercel's routing layer resolves server-side per deployment from the project's Secret Production env var — `vercel pull` never downloads the plaintext secret, and using `process.env.AUREUS_ORIGIN_SECRET` in `vercel.ts` is explicitly **prohibited**.

---

## Medium Findings

### [MEDIUM-1] `Stack`: `@vercel/config` (`^0.15.3`) and `vercel` CLI (`69.6.0`) are behind live Dec 27, 2026 npm latest

- **Location:** `Stack` table (rows `Configuração Programática Vercel (App Web)` and `Vercel CLI (CD GitHub Actions)`)
- **Verified Reality (`npm view` on 2026-12-27):**
  - `@vercel/config`: latest is **`0.16.5`** (Spine cites `^0.15.3`). `0.16.0` regenerated `VercelConfig` types from the current `vercel.json` schema and bumped `@vercel/routing-utils` from `6.6.2` to `6.6.6`.
  - `vercel`: latest is **`69.10.0`** (published Dec 23, 2026; Spine cites `69.6.0`, published Dec 20, 2026). `69.10.0` specifically adds config-execution safety checks and redacts tokens from `--debug` logs. `engines.node` is `>= 22` (Node 24 LTS compatible).
- **Recommended Fix:** Update Stack table to `@vercel/config` `^0.16.5` and `vercel` `69.10.0` (line `69.x`, Node `24` LTS).

---

### [MEDIUM-2] `AD-30` & `AD-15`: Adding `"git"` and `"headers"` to `aureus-landing-page/vercel.json` has two subtle compatibility traps with Story 11.2's `@vercel/routing-utils` Vitest suite (Suíte S6)

- **Location:** `AD-30`, `AD-15`, cross-checked against `_bmad-output/specs/spec-epico-11/verification-matrix.md` (Suíte S6)
- **Verified Reality (`@vercel/routing-utils@6.6.6` `dist/index.js:290-430`, `dist/types.d.ts:142-149`):**
  1. **Runtime:** `getTransformedRoutes(vercelConfig)` destructures ONLY `{ cleanUrls, rewrites, redirects, headers, trailingSlash, routes }`. At runtime, `"git": { "deploymentEnabled": false }` is silently ignored (`error === null`) and `"headers"` is natively transformed via `convertHeaders(headers)` into `{ src, headers, continue: true }` routes placed **before** `{ handle: 'filesystem' }` and `rewrites`.
  2. **Trap A — TypeScript / key-allowlist check on `"git"`:** `GetRoutesProps` in `@vercel/routing-utils` does **not** include a `git` property, and `AD-15` / Story 11.2 Suíte S6 explicitly anticipated tolerating future `"headers"` without mentioning `"git"`. If Story 11.2 imports `vercel.json` as a typed JSON module and passes it straight to `getTransformedRoutes(vercelJson)` (or asserts a closed key allowlist without `git`), Story 13.3 adding `"git"` will trigger a TS or Vitest failure.
  3. **Trap B — Route simulator handling `continue: true` from `"headers"`:** Once Story 13.3 adds `"headers"`, `getTransformedRoutes` emits `{ src: '^/(.*)$', headers: {...}, continue: true }` *before* `{ handle: 'filesystem' }` and `rewrites`. If Story 11.2's route evaluator stops at the first matching route without honoring `route.continue === true`, cases V4–V7 in Suíte S6 will fail in Story 13.3 (Story 11.2's placeholder tolerance test only checks `error === null`, not full simulation with `headers`).
- **Recommended Fix:** Clarify in `AD-30` (and cross-note for Story 13.3 / 11.2 alignment) that Suíte S6 passes routing fields cleanly to `getTransformedRoutes` (tolerating both `headers` and `git`) and honors `continue: true` header routes when simulating route evaluation.

---

### [MEDIUM-3] `AD-33`: `gh release create --generate-notes` combined with GHCR image reference in release body + `TARGET_SHA` edge case

- **Location:** `AD-33` (`.github/workflows/release.yml`, steps 3 and 4)
- **Verified Reality:**
  - Verified via live `gh release create --help`: `--generate-notes`, `--notes-start-tag <tag>`, `--latest=false`, and `--notes <string>` all exist with the exact names in `AD-33`.
  - When combining a custom GHCR image reference in the release body with `--generate-notes`, `gh release create` supports passing `--notes "<GHCR image ref>" --generate-notes` (which prepends the custom notes before the auto-generated PR list). Worth stating explicitly so Story 13.3 doesn't omit `--notes` or assume `--generate-notes` alone includes the GHCR digest/tag.
  - Subtle edge case in step 3: `cd-backend.yml` triggers on `aureus-backend-api/**`, `docker-compose.prod.yml`, `Caddyfile`, and itself, while `AD-33` resolves `TARGET_SHA` via the latest commit touching `aureus-backend-api/`. For standard releases (`pom.xml` version bump removes `-SNAPSHOT`), `$GITHUB_SHA` always touches `aureus-backend-api/pom.xml`, so `TARGET_SHA == $GITHUB_SHA`. Only note that `cd-backend.yml` must complete before the `backend-v*` tag is pushed (which `AD-33`'s fail-closed manifest existence check already catches).

---

## Low Findings (Advisory)

### [LOW-1] `AD-28`: `mem_limit` works in Docker Compose v2, though `deploy.resources.limits.memory` is the canonical Compose Spec v2 syntax

- **Location:** `AD-28` (`docker-compose.prod.yml`)
- **Verified Reality:** In the modern Compose Specification (`docker compose` v2 standalone), `mem_limit` remains supported for backwards compatibility (with the rule that it must not conflict with `deploy.resources.limits.memory`), so it will NOT break `docker-compose.prod.yml`. However, `deploy.resources.limits.memory` is the canonical modern standard supported natively by standalone `docker compose` v2 (no Swarm needed) and groups cleanly with `reservations`/`cpus`. Recommend standardizing on `deploy.resources.limits.memory` (or keeping `mem_limit` strictly without mixing both).

### [LOW-2] `AD-16` & `AD-28` vs Codebase (`aureus-backend-api/pom.xml`): `<finalName>app</finalName>` coordination between Story 9.1 and Story 13.1

- **Location:** `aureus-backend-api/pom.xml`, `C-3`, `AD-16`, `AD-28`, `Capability → Architecture Map`
- **Verified Reality:** Inspected [pom.xml](file:///home/guilhermepagio/developer/workspace/projeto-aureus/aureus-backend-api/pom.xml) (lines 1–251): `<finalName>` is not yet present (`backend-0.0.1-SNAPSHOT.jar`), matching the Spine's plan to add `<finalName>app</finalName>` in Story 13.1. Because `aureus-backend-api/Dockerfile` (`C-3`) is created earlier in Story 9.1 and shared with production, Story 9.1 should either copy the boot JAR version-agnostically (excluding `*.jar.original`) or introduce `<finalName>app</finalName>` in Story 9.1 so adding it in Story 13.1 never breaks the shared `Dockerfile`.

### [LOW-3] `AD-31`: Repo-root Vercel CLI execution confirmed — guard against `.vercel/repo.json`

- **Location:** `AD-31` (`cd-frontend-web.yml`, `cd-landing-page.yml`)
- **Verified Reality (`@vercel/cli-support@69.10.0` `dist/index.js`, `chunk-Y5ZER6BI.js`, `commands/build/index.js`, `chunk-V4BN76GE.js`, `chunk-AKJMBXPI.js`):**
  - Confirmed `VERCEL_TOKEN` is natively read from `process.env.VERCEL_TOKEN` (no need to expose the token as a CLI flag).
  - Confirmed that when `VERCEL_ORG_ID` and `VERCEL_PROJECT_ID` are set (and `.vercel/repo.json` is NOT present), running `vercel pull --yes --environment=production`, `vercel build --prod`, and `vercel deploy --prebuilt --prod` from the **repository root** writes `<repo-root>/.vercel/project.json` (with `settings.rootDirectory`), runs build inside `join(cwd, rootDirectory)`, writes `.vercel/output` to `<repo-root>/.vercel/output`, and deploys `<repo-root>/.vercel/output` cleanly without `Root Directory` duplication (`BUILD_ROOT_DIRECTORY_NOT_FOUND`).
  - Minor guard: keep `.vercel/` gitignored (no committed `.vercel/repo.json`) and keep `cd-frontend-web.yml` and `cd-landing-page.yml` in separate jobs/workspaces (already true) so `<repo-root>/.vercel/` never collides between projects.

---

## Explicitly Verified & Confirmed Claims (No Change Needed)

| Area | Claim Checked | Verification Evidence | Status |
| :--- | :--- | :--- | :---: |
| **Spring Boot 4.1.1 / Tomcat 11.0.26 `RemoteIpValve`** | `FORWARD_HEADERS_STRATEGY=native` respects `X-Forwarded-Host`, `X-Forwarded-Proto`, `X-Forwarded-Port` without extra `server.tomcat.remoteip.*` properties and without editing `application.yaml` (`C-2`). | Disassembled local Maven JARs via `javap`: `TomcatServerProperties$Remoteip` (`spring-boot-tomcat-4.1.1.jar`) defaults `hostHeader = "X-Forwarded-Host"`, `portHeader = "X-Forwarded-Port"`, `protocolHeaderHttpsValue = "https"`, `internalProxies = "192.168.0.0/16, 172.16.0.0/12, ..., 10.0.0.0/8, ..."`, `trustedProxies = null`; `TomcatWebServerFactoryCustomizer.customizeRemoteIpValve` applies all of these plus `protocolHeader = "X-Forwarded-Proto"` onto `RemoteIpValve` (overriding raw Tomcat 11.0.26's `null` defaults). [application.yaml](file:///home/guilhermepagio/developer/workspace/projeto-aureus/aureus-backend-api/src/main/resources/application.yaml) and [ApplicationYamlContractTest.java](file:///home/guilhermepagio/developer/workspace/projeto-aureus/aureus-backend-api/src/test/java/com/guilhermepagio/aureus/backend/ApplicationYamlContractTest.java) remain untouched. | **CONFIRMED** |
| **Spring Boot 4.1.1 / Security 7.1.1 Cookies** | `SERVER_SERVLET_SESSION_COOKIE_{SECURE,HTTP_ONLY,SAME_SITE}` relaxed binding + host-only `Secure` cookies for `AUREUS_SESSION`, `JSESSIONID`, and `XSRF-TOKEN`. | Verified via `javap` on `ServerProperties$Servlet` → `Session` → `Cookie` (`spring-boot-web-server-4.1.1.jar`), [SessionCookieSupport.java](file:///home/guilhermepagio/developer/workspace/projeto-aureus/aureus-backend-api/src/main/java/com/guilhermepagio/aureus/backend/security/SessionCookieSupport.java) (`request.isSecure()`, no `domain`), and `CookieCsrfTokenRepository.saveToken` (`spring-security-web-7.1.1-sources.jar`: `.secure(request.isSecure())`, `domain = null`). | **CONFIRMED** |
| **Caddy `v2.11.9` & `reverse_proxy` `header_up` precedence** | `caddy:2.11-alpine` (`v2.11.9`) is current; `header_up Host`, `X-Forwarded-Host`, `X-Forwarded-Proto`, `X-Forwarded-Port`, and `-X-Aureus-Origin-Secret` overwrite/strip defaults. | Verified GitHub releases (`v2.11.9` released 2026-11-05, latest 2.11.x) and `v2.11.9` `modules/caddyhttp/reverseproxy/reverseproxy.go:698-719,934,1026-1051`: `addForwardedHeaders` runs in `prepareRequest`, and `h.Headers.Request.ApplyToRequest(r)` runs *afterward* per upstream attempt, so `header_up` wins cleanly. | **CONFIRMED** |
| **`@vercel/config/v1` `git` & `tsconfig.node.json`** | `VercelConfig` accepts `git: { deploymentEnabled: false }`; `@vercel/config/v1` resolves under `module: "nodenext"` + `verbatimModuleSyntax: true`. | Verified `GitConfig.deploymentEnabled?: boolean \| GitDeploymentConfig` in `@vercel/config@0.15.3`/`0.16.5` `dist/types.d.ts`, `exports["./v1"] = "./dist/v1/index.js"` with sibling `dist/v1/index.d.ts`, and [tsconfig.node.json](file:///home/guilhermepagio/developer/workspace/projeto-aureus/aureus-frontend-web/tsconfig.node.json) (`type VercelConfig` required by `verbatimModuleSyntax`). | **CONFIRMED** |
| **GitHub Actions Docker & Core Node 24 versions** | `docker/setup-buildx-action@v4`, `docker/login-action@v4`, `docker/build-push-action@v7`, `actions/checkout@v7`, `actions/setup-java@v6`, `actions/setup-node@v7`, `actions/cache@v6`, `actions/upload-artifact@v7`, `dorny/paths-filter@v4`. | Verified directly in `action.yml` on GitHub (`using: 'node24'`) for all 3 Docker actions and verified Node 24 compatibility for all core/filter actions. | **CONFIRMED** |
| **`docker buildx imagetools create` & `gh release create`** | Server-side GHCR re-tag without rebuild; `gh release create --generate-notes --notes-start-tag --latest=false`. | Verified exact command semantics for `docker buildx imagetools create --tag ... <src>` and verified all `gh release create` flags directly via `gh release create --help`. | **CONFIRMED** |
| **Hostinger KVM1 specs & existing codebase versions** | KVM1 `1 vCPU / 4 GB RAM / 50 GB NVMe / Ubuntu 24.04`; `pom.xml` (`Spring Boot 4.1.1`, `Tomcat 11.0.26`, `Java 21`, `JJWT 0.12.5`, `Testcontainers 2.0.5`, `dependency-check-maven 12.2.2`); `package.json` (`React ^19.2.8`, `TS ~6.0.2`, `Vite ^8.2.0`, `Vitest ^4.1.11`, `Oxlint ^1.75.0`). | Verified against [pom.xml](file:///home/guilhermepagio/developer/workspace/projeto-aureus/aureus-backend-api/pom.xml) and [package.json](file:///home/guilhermepagio/developer/workspace/projeto-aureus/aureus-frontend-web/package.json). | **CONFIRMED** |
