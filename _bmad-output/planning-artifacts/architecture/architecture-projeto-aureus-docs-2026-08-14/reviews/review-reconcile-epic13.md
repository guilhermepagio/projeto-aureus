# Reconcile-Inputs Review — Epic 13 Update (`ARCHITECTURE-SPINE.md`)

- **Date:** 2026-12-27
- **Target:** `_bmad-output/planning-artifacts/architecture/architecture-projeto-aureus-docs-2026-08-14/ARCHITECTURE-SPINE.md` (`AD-28`–`AD-33` and Epic 13 updates across Design Paradigm, Consistency Conventions, Stack, Structural Seed, Capability Map, and Deferred)
- **Reviewer Role:** Reconcile-Inputs Reviewer (cross-document reconciliation, cross-AD seams, and brownfield codebase verification)
- **Verdict:** **NEEDS REVISION** (1 Critical, 3 High, 5 Medium, 3 Low)

---

## Executive Summary

No high-level Epic 13 requirement from `epics.md` (`FR63`, `FR64`, Stories `13.1`–`13.3`) or `roteiro-epicos-v1-finalizacao.md` (Bloco 6) was dropped, and the backend brownfield contracts (`application.yaml`, `ApplicationYamlContractTest`, `SecurityConfig`, `SessionCookieSupport`, Spring Boot 4.1.1 / Spring Security 7.1.1 / Tomcat 11.0.26) reconcile cleanly with `AD-28` and `AD-29`.

However, empirical verification against the repository's actual toolchain and cross-epic contracts surfaced **1 Critical** build-breaking mismatch (`vercel.ts` under `aureus-frontend-web/tsconfig.node.json` fails `tsc -b` with `TS2322` on `@vercel/config@0.15.3` and `0.16.5`) and **3 High** seams: brownfield `.gitignore` blocks `deploy/kvm1/.env.prod.example`, `AD-31` (`cd-backend.yml`) and `AD-33` (`release.yml`) diverge on both `Caddyfile` path and `TARGET_SHA` resolution, and production infra files (`docker-compose.prod.yml` / `Caddyfile`) silently bypass `ci-pr-gate.yml` (`AD-22`) without a pre-deploy validation gate.

---

## Critical Findings

### C-1 — `aureus-frontend-web/vercel.ts` as Prescribed in `AD-29` Fails `tsc -b` (`TS2322`) Under `tsconfig.node.json`

- **Location:** `ARCHITECTURE-SPINE.md` → `AD-29(1)`, `Stack` (`@vercel/config ^0.15.3`), `Capability Map` (Story `13.2`); brownfield `aureus-frontend-web/tsconfig.node.json`, `aureus-frontend-web/tsconfig.json`, `aureus-frontend-web/package.json` (`typescript ~6.0.2`, `"build": "tsc -b && vite build"`).
- **Evidence:**
  1. `AD-29(1)` mandates:
     - `@vercel/config` (`^0.15.3`) as a `devDependency`;
     - including `vercel.ts` in `aureus-frontend-web/tsconfig.node.json`;
     - declaring `rewrites` with `routes.rewrite('/api/(.*)', 'https://api.aureus.guilhermepagio.dev/api/$1', { requestHeaders: { 'x-aureus-origin-secret': deploymentEnv('AUREUS_ORIGIN_SECRET') } })` and the equivalent `/login/oauth2/code/(.*)` rule alongside the SPA fallback.
  2. Inspection of `@vercel/config@0.15.3` (and latest `0.16.5`) `dist/router.d.ts` and `dist/types.d.ts` shows:
     - `Router.rewrite(source, destination, options)` returns `Rewrite | Route` (and at runtime in `dist/router.js`, whenever `requestHeaders` is passed, returns a low-level `Route` object `{ src, dest, transforms: [...] }` without `source`/`destination`);
     - `VercelConfig['rewrites']` is typed strictly as `Rewrite[]` (requiring `source: string` and `destination: string`), while `VercelConfig['routes']` is `RouteType[]`.
  3. Compiling the prescribed `vercel.ts` with the repository's own `aureus-frontend-web/node_modules/.bin/tsc` (`~6.0.2`) and exact `aureus-frontend-web/tsconfig.node.json` failed with exit code `2`:
     ```text
     vercel.ts:6:5 - error TS2322: Type 'Rewrite | Route' is not assignable to type 'Rewrite'.
       Type 'Route' is not assignable to type 'Rewrite'.
         Types of property 'source' are incompatible.
           Type 'string | undefined' is not assignable to type 'string'.
     ```
- **Blast Radius:** Because `aureus-frontend-web/tsconfig.json` references `tsconfig.node.json` and `"build": "tsc -b && vite build"`, this directly breaks:
  - `./aureus-scripts/run-unit-tests.sh` (local & `.githooks/pre-push`);
  - `ci-pr-gate.yml` job `frontend-web` (`AD-24`);
  - `docker-compose.e2e.yml` (`aureus-e2e/nginx/Dockerfile` multi-stage `npm run build` — `AD-10`, `AD-25`);
  - `cd-frontend-web.yml` (`vercel build --prod` — `AD-31`).
- **Recommendation:** In `AD-29(1)`, specify the exact type-safe shape of `aureus-frontend-web/vercel.ts` that compiles cleanly under `aureus-frontend-web/tsconfig.node.json` (`tsc -b`) and passes `vercel build --prod` (e.g., either verifying and prescribing the exact `@vercel/config/v1` export style / `routes` vs `rewrites` typing required by `@vercel/config` without unsafe casts, and confirming whether `vercel build` accepts mixed `headers` + `rewrites` with `transforms` when using the `Router` builder or typed `config`). Also confirm in `AD-29(1)` that `aureus-e2e/nginx/Dockerfile` (`AD-10`) continues to copy `vercel.ts` (or full `aureus-frontend-web/` context) so `tsc -b` inside the E2E build never diverges.

---

## High Findings

### H-1 — Brownfield `.gitignore` Blocks `deploy/kvm1/.env.prod.example`, Contradicting `AD-32`

- **Location:** `ARCHITECTURE-SPINE.md` → `AD-32`, `Árvore Mínima na Raiz` (`deploy/kvm1/`), `Capability Map` (Stories `13.1`–`13.3`), `Deferred`; brownfield `.gitignore` lines 21–23.
- **Evidence:**
  1. Root `.gitignore` lines 21–23 currently read:
     ```gitignore
     .env
     .env.*
     !.env.example
     ```
  2. Verified directly via `git check-ignore -v deploy/kvm1/.env.prod.example deploy/kvm1/.env.example`:
     ```text
     .gitignore:22:.env.*    deploy/kvm1/.env.prod.example
     .gitignore:23:!.env.example    deploy/kvm1/.env.example
     ```
  3. `AD-32` states as an existing/target invariant: *"(`.env`/`.env.*` ignorados com exceção estrita de templates `*.example` contendo apenas placeholders fictícios)"*, while `Árvore Mínima na Raiz` names the file `.env.prod.example`, and the Capability Map does not include `.gitignore` in Epic 13's `Lives in` (only Epic 12 lists `.gitignore`).
- **Impact:** Implementing Story `13.1` with `deploy/kvm1/.env.prod.example` causes Git to ignore the file silently (pushing implementers toward `git add -f`, which undermines the `.gitignore` safety net).
- **Recommendation:** Choose one consistent option in `AD-32`, `Árvore Mínima na Raiz`, and `Capability Map` (Story `13.1`):
  - **Option A (preferred — zero `.gitignore` churn):** Name the template `.env.example` inside the KVM1 deploy folder (matching `aureus-backend-api/.env.example`, already whitelisted by `!.env.example`), OR
  - **Option B:** Explicitly require adding `!.env.*.example` to root `.gitignore` in Story `13.1` and add `.gitignore` to Story `13.1`'s `Lives in`.

---

### H-2 — `AD-31` (`cd-backend.yml`) vs `AD-33` (`release.yml`): Divergent `TARGET_SHA` Resolution and `Caddyfile` Path Mismatch

- **Location:** `ARCHITECTURE-SPINE.md` → `AD-28`, `AD-29`, `AD-31(1)`, `AD-33(3)`, `Árvore Mínima na Raiz`, `Capability Map` (Story `13.2`), `Deferred`.
- **Evidence:**
  1. **`TARGET_SHA` path mismatch (`AD-33(3)` vs `AD-31(1)`):**
     - `AD-31(1)` triggers `cd-backend.yml` — which builds `aureus-backend-api/Dockerfile` and pushes `ghcr.io/guilhermepagio/projeto-aureus-backend:sha-<github.sha>` — on `paths:` covering `aureus-backend-api/**`, `docker-compose.prod.yml`, `Caddyfile`, and `.github/workflows/cd-backend.yml`.
     - `AD-33(3)` resolves `TARGET_SHA` solely as *"o último commit alcançável até `$GITHUB_SHA` que alterou `aureus-backend-api/`"* and demands that `sha-<TARGET_SHA>` exist in GHCR.
     - **Failure scenarios:**
       - *First release bootstrap:* Story `13.1` modifies `aureus-backend-api/pom.xml` before `cd-backend.yml` exists (Story `13.3`); Story `13.3` merges `.github/workflows/cd-backend.yml` (commit `C`), pushing `sha-C`. Tagging `backend-v1.0.0` on `C` resolves `TARGET_SHA` to Story `13.1`'s commit (which has no GHCR image) and fails.
       - *CD workflow bugfix:* Commit `A` bumps `aureus-backend-api/pom.xml` to `1.1.0`, `cd-backend.yml` fails due to a workflow bug (no `sha-A` pushed); commit `B` fixes `.github/workflows/cd-backend.yml`, succeeds, pushes `sha-B`, and deploys `sha-B` to KVM1. Tagging `backend-v1.1.0` on `B` resolves `TARGET_SHA = A`, fails on missing `sha-A`, even though `sha-B` is the live production image for `1.1.0`.
  2. **`Caddyfile` path inconsistency (`AD-31` vs `Árvore Mínima` / `Capability Map` / `Deferred`):**
     - `AD-31(1)` writes `paths` covering bare `Caddyfile` (root path), whereas `Capability Map` (Story `13.2`) explicitly writes `deploy/kvm1/Caddyfile`, `Árvore Mínima na Raiz` places it in `deploy/kvm1/`, and `Deferred` marks the path as still undecided (`ex.: deploy/kvm1/`). If placed in `deploy/kvm1/Caddyfile`, a `paths:` entry of `Caddyfile` in `cd-backend.yml` will never match.
- **Recommendation:**
  1. In `AD-33(3)`, resolve the GHCR source image by checking `sha-$GITHUB_SHA` first or resolving the latest commit up to `$GITHUB_SHA` matching the **exact same path set** that triggers `cd-backend.yml` (not `aureus-backend-api/` alone).
  2. Standardize the Caddyfile path reference across `AD-28`, `AD-29`, `AD-31`, `Árvore Mínima`, `Capability Map`, and `Deferred` (either fixing the canonical directory now or referencing the placeholder path consistently so `cd-backend.yml` `paths:` cannot be mis-copied as root `Caddyfile`).

---

### H-3 — Production Infra Files (`docker-compose.prod.yml`, `deploy/kvm1/Caddyfile`) Bypass `ci-pr-gate.yml` (`AD-22`) Without Pre-Deploy Validation

- **Location:** `ARCHITECTURE-SPINE.md` → `AD-22`, `AD-28`, `AD-29`, `AD-31(1)`; `spec-epico-12/ci-workflows-and-budgets.md` (Section 2).
- **Evidence:**
  1. In `AD-22` and `spec-epico-12/ci-workflows-and-budgets.md` Section 2, the 5 `dorny/paths-filter@v4` filters (`backend`, `frontend`, `landing`, `security`, `e2e`) cover only `aureus-backend-api/**`, `aureus-frontend-web/**`, `aureus-landing-page/**`, `aureus-e2e/**`, `docker-compose.e2e.yml`, `aureus-scripts/run-security-audit.sh`, and `.github/workflows/**`.
  2. Neither `docker-compose.prod.yml` nor `deploy/kvm1/**` (`Caddyfile`) matches any filter. Therefore, a PR changing only `docker-compose.prod.yml` or `Caddyfile` produces all 5 outputs `false` → `ci-gate` approves immediately as *"PR docs/planning"* → upon merge to `main`, `cd-backend.yml` immediately syncs those unvalidated files onto the live KVM1 server and runs `docker compose up -d`.
  3. `AD-31(1)` does not require offline syntax validation (`docker compose -f docker-compose.prod.yml config` with dummy env / `caddy validate --config ...`) before syncing files over SSH and modifying the live stack.
  4. *(Secondary seam in `AD-22`):* Conversely, because `AD-22` uses `.github/workflows/**` across all 5 filters, any PR editing only `cd-*.yml` or `release.yml` fans out all 6 CI jobs (including Testcontainers, OWASP NVD, and E2E Playwright). That is fail-closed/safe, so it does not break correctness, but is worth acknowledging explicitly.
- **Recommendation:**
  - Require fail-fast validation of `docker-compose.prod.yml` (`docker compose config`) and `Caddyfile` (`caddy validate`) in `AD-31(1)` **before** syncing/restarting the live KVM1 stack (and ideally in `ci-pr-gate.yml` via a lightweight prod-infra check or explicit `AD-22` amendment/note if PR-level validation of production infra is desired in Story `13.1`/`13.2`).

---

## Medium Findings

### M-1 — `AD-30` Adds `"git": { "deploymentEnabled": false }` to `aureus-landing-page/vercel.json`, Beyond What `AD-15` and `SPEC-epico-11` Reserved for Story `11.2` Tests

- **Location:** `ARCHITECTURE-SPINE.md` → `AD-15`, `AD-30`; `spec-epico-11/SPEC.md` (`CAP-5`, `Constraints`), `spec-epico-11/verification-matrix.md` (Suíte `S6`).
- **Evidence:**
  1. `AD-15` (and `SPEC-epico-11` `CAP-5` / `verification-matrix.md` Suíte `S6`) explicitly reserved **only** the `"headers"` key for Story `13.3` (*"permitindo adicionar `headers` na Story 13.3 sem teste na Story 11.2 bloqueando a futura chave"*).
  2. `AD-30` now instructs Story `13.3` to add **both** `"git": { "deploymentEnabled": false }` **and** `"headers"` to `aureus-landing-page/vercel.json`, while asserting *"mantendo integralmente verdes os testes `@vercel/routing-utils` da Story 11.2"*.
  3. Direct inspection of `@vercel/routing-utils@6.6.6/dist/index.js` confirms `getTransformedRoutes(vercelConfig)` destructures only `{ cleanUrls, rewrites, redirects, headers, trailingSlash, routes }` and ignores extra keys like `git` at runtime. However, if Story `11.2`'s S6 test asserts a closed top-level key allowlist (`['redirects', 'rewrites', 'headers']`) or types `vercelJson` strictly as `GetRoutesInput`, Story `13.3` adding `"git"` will break S6.
- **Recommendation:** Amend `AD-15` to reserve both `"headers"` and `"git"` (`deploymentEnabled`) for Story `13.3`, and note in `AD-30` that S6 must tolerate `"git"` alongside `"headers"` (passing routing keys or ignoring non-routing keys in `getTransformedRoutes`).

---

### M-2 — Cross-Epic Breakage Risk Between Story `9.1` (`C-3` / `SPEC-epico-9`) and Story `13.1` (`AD-16` / `AD-28`) Over `<finalName>app</finalName>`

- **Location:** `ARCHITECTURE-SPINE.md` → `C-3`, `AD-16`, `AD-28`, `Capability Map` (Story `13.1`); `spec-epico-9/SPEC.md` (`CAP-1`), `spec-epico-9/stories.yaml` (`9-1`); brownfield `aureus-backend-api/pom.xml` (lines 13–14, 147–212).
- **Evidence:**
  1. Brownfield `aureus-backend-api/pom.xml` currently has `<artifactId>backend</artifactId>`, `<version>0.0.1-SNAPSHOT</version>`, and **no `<finalName>`**, so `mvnw package` generates `target/backend-0.0.1-SNAPSHOT.jar`.
  2. Phase 2 executes strictly sequentially (`8 → 9 → 10 → 11 → 12 → 13`). Story `9.1` creates the shared `aureus-backend-api/Dockerfile` (`C-3`) without touching `pom.xml` (`spec-epico-9/SPEC.md` does not mention `<finalName>app</finalName>`).
  3. Story `13.1` (`AD-28` + `epics.md`) later adds `<finalName>app</finalName>` to `pom.xml`, changing the produced artifact to `target/app.jar`, while `AD-28` says it *"reutiliza integralmente `aureus-backend-api/Dockerfile`"*.
  4. If Story `9.1` writes `COPY --from=build /app/target/backend-*.jar app.jar` (the natural pattern given current `pom.xml`), Story `13.1`'s addition of `<finalName>app</finalName>` immediately breaks `Dockerfile` and `docker-compose.e2e.yml` (`e2e-playwright` in CI).
- **Recommendation:** Pin the JAR copy contract across `C-3` and `AD-28`: explicitly state that Story `13.1` adds `<finalName>app</finalName>` in `pom.xml` **coordinated with** `COPY --from=build .../target/app.jar` in `aureus-backend-api/Dockerfile` (revalidated by `e2e-playwright`), or instruct `C-3` to standardize `target/*.jar` (excluding `.original`, which does not match `*.jar`) / `<finalName>app</finalName>` from the start.

---

### M-3 — `AD-33` Overstates What `gh release create --generate-notes --notes-start-tag` Prevents in a Monorepo

- **Location:** `ARCHITECTURE-SPINE.md` → `AD-33` (`Prevents` and Step `4`).
- **Evidence:**
  1. `AD-33` states: `Prevents: ... notas de versão poluídas por PRs de outros pacotes do monorepo`, and implements Step `4` via `gh release create "$CURRENT_TAG" --generate-notes --notes-start-tag "$PREVIOUS_TAG" --latest=false`.
  2. GitHub's `--generate-notes --notes-start-tag "$PREVIOUS_TAG"` queries all PRs merged into `main` between `$PREVIOUS_TAG` and `$CURRENT_TAG` across the **entire repository** — it does **not** filter PRs by package directory (`aureus-backend-api/`, `aureus-frontend-web/`, `aureus-landing-page/`). Any frontend, landing, or docs PR merged between `backend-v1.0.0` and `backend-v1.1.0` will still appear in `backend-v1.1.0`'s generated notes.
  3. What `--notes-start-tag "$PREVIOUS_TAG"` actually prevents is GitHub defaulting to the most recent chronological tag of a *different* prefix (e.g., `landing-v1.0.1`) and silently omitting earlier backend PRs. (Note also that `.github/release.yml`, if later considered for label filtering, is currently blocked by `.gitignore`'s `.github/*` + `!.github/workflows/` rule from `AD-22`.)
- **Recommendation:** Either adjust `AD-33`'s `Prevents` / Step `4` wording to accurately describe what `--notes-start-tag` guarantees (preventing cross-prefix tag cutoff while accepting monorepo PR notes in range), or supplement the release body in `release.yml` with a path-filtered commit/PR summary scoped to the package directory.

---

### M-4 — `AD-32` Omits `deployment_branch_policy: main` on GitHub Environment `production` and the GitHub Free Public-Repo Prerequisite

- **Location:** `ARCHITECTURE-SPINE.md` → `AD-31`, `AD-32`, `AD-27`.
- **Evidence:**
  1. `AD-31` enables `workflow_dispatch` on `cd-backend.yml`, `cd-frontend-web.yml`, and `cd-landing-page.yml`.
  2. `AD-32` states that GitHub Environment `production` is *"acessível exclusivamente pelos workflows de CD em `main`"*, yet does not require configuring the Environment's **Deployment branch policy** (`Selected branches: main` / protected branches only). Without that server-side GitHub policy, a `workflow_dispatch` run triggered against an unmerged `feature/*` branch can still access Environment `production` secrets and deploy unverified code bypassing `CI Gate`.
  3. Furthermore, just as `AD-27` documents that Repository Rulesets on GitHub Free require a public repository (or GitHub Pro+ if privatized), GitHub Environment deployment branch rules carry the exact same Free/public vs Pro+/private constraint.
- **Recommendation:** In `AD-32`, explicitly mandate `deployment_branch_policy` restricted exclusively to `main` on GitHub Environment `production`, and note the same public-repo / GitHub Pro+ prerequisite already recorded in `AD-27`.

---

### M-5 — Root Directory `deploy/kvm1/` Breaks the `aureus-*` Root Naming Convention Without an Explicit Exception

- **Location:** `ARCHITECTURE-SPINE.md` → `Consistency Conventions` (line 403), `Árvore Mínima na Raiz` (line 459), `Capability Map` (Stories `13.1`–`13.2`), `Deferred`; brownfield `aureus-docs/por-que-o-projeto-e-assim.md` (lines 7–16).
- **Evidence:**
  - `Consistency Conventions` (`Nomenclatura de pacotes na raiz`) and `aureus-docs/por-que-o-projeto-e-assim.md` enforce prefix `aureus-*` on every primary root folder (`aureus-backend-api/`, `aureus-frontend-web/`, `aureus-landing-page/`, `aureus-e2e/`, `aureus-docs/`, `aureus-scripts/`).
  - Epic 13 introduces `deploy/kvm1/` at the repository root without either adopting `aureus-deploy/kvm1/` or declaring an explicit convention exception for deployment manifests (alongside root `docker-compose.*.yml`).
- **Recommendation:** Either align the seed folder name to `aureus-deploy/kvm1/` or explicitly document `deploy/` (and `docker-compose.*.yml`) as a root infrastructure exception in `Consistency Conventions` (and include it in the Epic 13 closeout update of `aureus-docs/por-que-o-projeto-e-assim.md`).

---

## Low Findings

### L-1 — Inaccurate Description of `deploymentEnv('AUREUS_ORIGIN_SECRET')` Resolution Timing in `AD-31` and `AD-32`

- **Location:** `ARCHITECTURE-SPINE.md` → `AD-31(2–3)` (line 331), `AD-32(3)` (line 337).
- **Evidence:** `AD-31` describes `vercel build --prod` as *"compilando `aureus-frontend-web/vercel.ts` com `AUREUS_ORIGIN_SECRET` obtido do projeto Vercel"*, and `AD-32(3)` says *"lido apenas no build de `vercel.ts` via `deploymentEnv`"*. Direct inspection of `@vercel/config@0.15.3/dist/router.js` (`function deploymentEnv(name) { return \`$${name}\`; }`) confirms `deploymentEnv` emits a symbolic placeholder `'$AUREUS_ORIGIN_SECRET'` + `env: ['AUREUS_ORIGIN_SECRET']` resolved by Vercel's CDN routing layer per deployment at request time — not interpolated as a secret string during `vercel build`.
- **Impact:** Minor documentation inaccuracy; clarifying it prevents future implementers from expecting secret substitution during `vercel build` or unnecessarily mocking `process.env.AUREUS_ORIGIN_SECRET` in Vitest.

---

### L-2 — `AD-31(1)` Compose Command Omissions: `--env-file .image.env` and Reloading Bind-Mounted `Caddyfile`

- **Location:** `ARCHITECTURE-SPINE.md` → `AD-28`, `AD-31(1)`.
- **Evidence:**
  1. `AD-31(1)` suggests storing `BACKEND_IMAGE_TAG=sha-<github.sha>` in a separate `.image.env` file while executing `docker compose -f docker-compose.prod.yml pull backend && docker compose -f docker-compose.prod.yml up -d --wait --wait-timeout <N>`. Docker Compose only auto-loads `.env` for variable interpolation (`${BACKEND_IMAGE_TAG:?}`), so `.image.env` requires passing `--env-file .env --env-file .image.env` (or exporting `BACKEND_IMAGE_TAG` in the SSH command environment).
  2. `AD-31(1)` triggers `cd-backend.yml` when `Caddyfile` changes, and `AD-28` mounts `Caddyfile` read-only (`ro`). Running `docker compose up -d` alone will **not** recreate or reload `caddy` when only a bind-mounted file changes; applying `Caddyfile` updates requires `docker compose exec -T caddy caddy reload --config /etc/caddy/Caddyfile` (after `caddy validate`).
- **Recommendation:** Clarify `--env-file` (or explicit env export) and Caddy reload on `Caddyfile` changes in `AD-31(1)` (or explicitly hand those mechanics to `spec-epico-13` in `Deferred`).

---

### L-3 — Minor Internal Sync Details Across `AD-33`, `Capability Map`, `Stack`, and Post-Gate `epics.md`

- **Location:** `ARCHITECTURE-SPINE.md` → `AD-33`, `Stack` (line 429), `Capability Map` (Story `13.2`), and `epics.md` (Epic 13).
- **Evidence:**
  1. `AD-33` does not explicitly mention `timeout-minutes` per step/job inside `AD-33`'s Rule (though `AD-23` binds `.github/workflows/**` and `Deferred` mentions timeouts for `release.yml`).
  2. `Capability Map` Story `13.2` `Lives in` omits `aureus-frontend-web/package.json` (`@vercel/config` `devDependency`) and the Vitest test file validating `vercel.ts` required by `AD-29(1)`.
  3. `Stack` table (line 429) still labels `ubuntu-24.04` as `GitHub Actions Runner (CI PR Gate)` rather than `CI/CD & Releases`.
  4. *(Post-gate workflow reminder, not a spine defect):* Once `ARCHITECTURE-SPINE.md` passes Reviewer Gate, synchronize `epics.md` (`Additional Requirements` currently dated `2026-12-25` through `AD-27`, and Stories `13.1`–`13.3` which predate `AD-28`–`AD-33`, `vercel.ts`, Caddy, GHCR, and `release.yml`), following the same pattern used after Epics 9, 10, and 12.

---

## Verified Consistent (No Contradictions Found)

| Checked Area | Evidence / Verification Result |
| :--- | :--- |
| **`C-2`, `application.yaml`, `ApplicationYamlContractTest.java`** | `AD-28` keeps `application.yaml` untouched (all 7 required placeholders, `JPA_DDL_AUTO:validate`, `FORWARD_HEADERS_STRATEGY:none`, `show-details: never` preserved). Verified directly in Spring Boot `4.1.1` `spring-configuration-metadata.json` that `server.servlet.session.cookie.{secure,http-only,same-site}` and `server.tomcat.remoteip.internal-proxies` (RFC1918 CIDRs) are valid and active. |
| **`SecurityConfig.java`, `SessionCookieSupport.java`, `OAuth2LoginSuccessHandler.java`, `OAuth2LoginFailureHandler.java`, `AuthController.java`, `AD-1`, `AD-7`** | Verified via `javap` on `spring-security-web-7.1.1.jar` that `CookieCsrfTokenRepository.withHttpOnlyFalse()` dynamically sets `Secure` from `request.isSecure()`, emits host-only (`domain=null`, `path=/`). Verified `AUREUS_SESSION` (`HttpOnly`, `SameSite=Lax`, `Path=/`, `Secure` via `request.isSecure()`), `GET /api/v1/auth/me` returning `401` when unauthenticated, `GET /actuator/health` returning `200 {"status":"UP"}` without `components`, and OAuth2 redirect targets using `FRONTEND_URL`. |
| **`SPEC-epico-10` (`/demonstracao/*`), `AD-17`–`AD-21`** | `AD-29` SPA fallback `/((?!assets/|.*\.[a-zA-Z0-9]+$).*)` covers `/`, `/login`, `/demonstracao`, and `/demonstracao/*` without capturing `/assets/*` or static files; `AD-31` smoke tests `/demonstracao/consolidacao` `200`. |
| **`AD-27` (CI vs CD boundary) & `CONTRIBUTING.md`** | 3 CD workflows + `release.yml` remain strictly separate from `ci-pr-gate.yml`/`ci-cache-warm.yml`, never reuse `CI Gate`, use `cancel-in-progress: false`, and tag directly on `main` without adding `release/` branches (preserving `CONTRIBUTING.md`'s 3-branch solo-dev model). |
| **`epics.md` (`FR63`, `FR64`, Epic 13) & `roteiro` (Bloco 6) coverage** | Zero requirements dropped: KVM1 containerization/memory limits/internal Postgres, HTTPS OAuth2/cookies same-origin routing without `$http_host` reflection or open `trustedProxies`, isolated Landing Vercel project + `.com` → `.com.br` `curl -I` `308` + `headers`, CD workflows, secrets governance, and GitHub Releases on prefixed tags (`AD-16`) are all represented across `AD-28`–`AD-33`. |
