# Reviewer Gate — Rubric Walker Review (Epic 13: `AD-28`–`AD-33`)

- **Target:** `ARCHITECTURE-SPINE.md` (Epic 13 update, `updated: "2026-12-27"`, `status: draft`)
- **Context reviewed:** `ARCHITECTURE-SPINE.md`, `.memlog.md`, `reviewer-gate.md`, `epics.md` (Stories 13.1–13.3), `roteiro-epicos-v1-finalizacao.md`, `spec-epico-9/SPEC.md`, `spec-epico-11/SPEC.md` + `verification-matrix.md`, `spec-epico-12/SPEC.md` + `ci-workflows-and-budgets.md`, and brownfield repo files (`pom.xml`, `application.yaml`, `ApplicationYamlContractTest.java`, `SecurityConfig.java`, `SessionCookieSupport.java`, `OAuth2LoginSuccessHandler.java`, `OAuth2LoginFailureHandler.java`, `AuthController.java`, `SecurityIT.java`, `SecurityCsrfRealFilterChainIT.java`, `aureus-frontend-web/package.json`, `tsconfig*.json`, `.gitignore`, plus Spring Boot 4.1.1 / Spring Security 7.1.0 jars in `~/.m2` and `lint_spine.py`).
- **Mechanical lint (`lint_spine.py`):** `ok: false` — 1 low finding (`possible unfilled template token: '{host}'` at line 312).

## Gate Verdict

**NEEDS FIXES (Fail Reviewer Gate)** — The Epic 13 architecture selects coherent macro-decisions (Hostinger KVM1 + Caddy TLS + Vercel `vercel.ts` CDN origin-secret + GHCR immutable images + 3 decoupled CD workflows + `release.yml`) and cleanly preserves `C-1`–`C-3` and `AD-1`–`AD-27` without weakening or renumbering. However, it contains **2 Critical** implementation-breaking defects (invalid Caddy CEL `header('...')` syntax in `AD-29`; unpinned/contradictory `Caddyfile` path & broken `.image.env` Docker Compose interpolation seam across `AD-28`, `AD-31`, `Map`, and `Deferred`) and **6 High** enforceability, cross-epic, and operational-envelope gaps that will cause divergence or failure across Stories 13.1–13.3 unless resolved before finalizing.

---

## Good-Spine Checklist Scorecard

| # | Criterion | Status | Summary |
| :-: | :--- | :-: | :--- |
| 1 | Fixes all real divergence points for Stories 13.1–13.3 + `spec-epico-13` and misses none | **FAIL** | Misses `Caddyfile` reload on CD update, `.image.env` `--env-file` Compose interpolation, `deploymentEnv` behavior under secret-free CI Vitest, `VERCEL_PROJECT_ID` mapping, and `Caddyfile`/deploy-dir path consistency. |
| 2 | Every new AD (`AD-28`–`AD-33`) has an enforceable Rule preventing its stated divergence | **FAIL** | `AD-29` prescribes invalid Caddy CEL syntax; `AD-33` prescribes `gh release create --generate-notes --notes-start-tag`, which does NOT filter PRs by package directory in a monorepo; `AD-31` leaves two conflicting image-tag mechanisms and vague rollback rules. |
| 3 | Nothing under `Deferred` could let two units diverge incompatibly | **FAIL** | `Deferred` leaves `Caddyfile`/`.env.prod.example` repo path and VPS deploy directory unpinned despite Stories 13.1, 13.2, and 13.3 coupling on them; `.image.env` and rollback mechanics also need pinning. Numeric budgets (`mem_limit`, Postgres tuning, `timeout-minutes` inside `AD-23` envelope) and GHCR cleanup are legitimately deferred. |
| 4 | Named technologies are verified-current and pinned in `Stack` | **PASS (with minor notes)** | `caddy:2.11-alpine` (v2.11.9), `@vercel/config` `^0.15.3`, `vercel` `69.6.0`, `docker/setup-buildx-action@v4`, `docker/login-action@v4`, `docker/build-push-action@v7`, `gh` CLI are current and pinned in `Stack`. Minor label/tooling gaps noted in `M-3`. |
| 5 | Ratifies brownfield codebase and preserves `C-1`–`C-3` and `AD-1`–`AD-27` without weakening or renumbering | **PARTIAL** | `C-1`–`C-3` and `AD-1`–`AD-27` have zero edits (`git diff` verified); `application.yaml`, Spring Boot 4.1.1 `TomcatServerProperties`/`Cookie`, and Spring Security 7.1.0 `CookieCsrfTokenRepository` (`request.isSecure()`) are accurately ratified. However, root `.gitignore` currently ignores `deploy/kvm1/.env.prod.example` (only `!.env.example` is whitelisted) and does not ignore `.vercel/`, and `AD-30` adds `"git"` to `aureus-landing-page/vercel.json` beyond what `AD-15` / Story 11.2 S6 reserved. |
| 6 | Every production/CD/operations structural dimension is decided, deferred, or an open question | **FAIL** | TLS, firewall, CI/CD boundary, secret custody, and releases are covered; **monitoring/uptime alerting/log inspection**, **secrets rotation** (especially dual-platform `AUREUS_ORIGIN_SECRET` and post-init Postgres `DB_PASS`), **Flyway-safe rollback**, **PostgreSQL logical backup baseline/custody**, and **DNS proxy constraints** are silent or dangerously thin. |
| 7 | Diagrams are valid Mermaid and convey structure accurately without contradicting Rules | **FAIL** | Epic 13 diagram routes `CD_BE` SSH directly into `CADDY` container instead of KVM1 host, omits the `GHCR --> API` pull arrow, omits `GitHub Releases` from `REL`, and leaves special-character edge labels unquoted. |

---

## Critical Findings

### C-1 — `AD-29`: Invalid Caddy CEL expression syntax `header('X-Aureus-Origin-Secret') == '{$AUREUS_ORIGIN_SECRET}'` fails at startup

- **Criteria:** #2 (enforceable Rule), #4 (verified syntax).
- **Location:** `ARCHITECTURE-SPINE.md` → `AD-29`, item `(2)(b)` (line 312).
- **Problem:** `AD-29` mandates:
  `header('X-Aureus-Origin-Secret') == '{$AUREUS_ORIGIN_SECRET}'`
  In Caddy 2.x CEL `expression` matchers, `header(...)` is the built-in `header` request matcher exposed as a CEL function taking a **map** (`header({'Field': 'Value'})`) and returning **`bool`** — AND that matcher interprets `*` wildcards (which `AD-29` explicitly prohibits). Calling `header('X-Aureus-Origin-Secret') == '...'` fails Caddyfile adaptation/CEL compilation with a type/overload error at container startup.
- **Action (autofix):** Replace the prescribed CEL expression with Caddy's request header placeholder syntax:
  `{http.request.header.X-Aureus-Origin-Secret} == '{$AUREUS_ORIGIN_SECRET}'` (or `{header.X-Aureus-Origin-Secret} == '{$AUREUS_ORIGIN_SECRET}'`), which Caddy's CEL preprocessor translates to a string-returning header lookup evaluated with strict string equality (no wildcard expansion, empty string when absent). At the same line, rephrase the literal `{host}` mention in `(2)(d)` so `lint_spine.py` passes cleanly (`ok: true`).

### C-2 — `AD-28`, `AD-31`, `Map`, `Deferred`: Unpinned/contradictory `Caddyfile` path, VPS deploy layout, and broken `.image.env` Docker Compose interpolation

- **Criteria:** #1 (real divergence points across Stories 13.1–13.3), #2 (enforceable Rule), #3 (improper deferral).
- **Location:** `AD-28` (line 306), `AD-31` (line 324), `Árvore Mínima na Raiz` (line 435), `Capability → Architecture Map` (lines 493–494), `Deferred` (line 507).
- **Problem (two coupled divergence traps):**
  1. **Conflicting `Caddyfile` repo & VPS paths:** `Deferred` defers `"caminho definitivo do Caddyfile/.env.prod.example no repo (ex.: deploy/kvm1/) e diretório de deploy na KVM1 (ex.: /opt/aureus)"`; `Árvore Mínima` calls `deploy/kvm1/` a seed; `Map` hardcodes `deploy/kvm1/` (Story 13.1) and `deploy/kvm1/Caddyfile` (Story 13.2); and `AD-31` specifies `cd-backend.yml` `paths:` covering `Caddyfile` (root path, NOT `deploy/kvm1/Caddyfile`) and syncs `docker-compose.prod.yml` and `Caddyfile` to the VPS. Story 13.1 (`docker-compose.prod.yml` volume mount source), Story 13.2 (`Caddyfile` path), and Story 13.3 (`cd-backend.yml` `paths:` filter + remote upload layout) will break incompatibly if this stays deferred or mismatched.
  2. **Broken `.image.env` interpolation & dual-mechanism ambiguity:** `AD-28` requires `image: ghcr.io/guilhermepagio/projeto-aureus-backend:${BACKEND_IMAGE_TAG:?}`. `AD-31` leaves two conflicting options (`"arquivo de estado separado do .env (ou variável injetada/arquivo .image.env preservando .env intocado)"`) and runs `docker compose -f docker-compose.prod.yml pull backend && docker compose -f docker-compose.prod.yml up -d --wait --wait-timeout <N>` **without `--env-file`**. In Docker Compose v2, `${BACKEND_IMAGE_TAG:?}` in `image:` is interpolated ONLY from `.env` (or shell env), never automatically from `.image.env` (and service-level `env_file:` does not interpolate YAML variables). As written, using `.image.env` causes `docker compose` to fail immediately with a missing-variable error; conversely, using only a transient shell variable loses the active image tag on any subsequent manual Compose command on the VPS.
- **Action (autofix):**
  - Pin `deploy/kvm1/Caddyfile` and `deploy/kvm1/.env.prod.example` as canonical repo paths in `AD-28`, `AD-29`, `AD-31` (updating `cd-backend.yml` `paths:` to `deploy/kvm1/Caddyfile` or `deploy/kvm1/**`), and remove them from `Deferred`.
  - Pin the VPS deploy directory (`/opt/aureus`, or explicitly mirror `docker-compose.prod.yml` + `deploy/kvm1/Caddyfile` inside `/opt/aureus` so the bind-mount `./deploy/kvm1/Caddyfile:/etc/caddy/Caddyfile:ro` works identically everywhere).
  - Pin `.image.env` (mode `600`, written atomically by `cd-backend.yml` without touching `.env`) as the single image-state mechanism, and mandate `docker compose --env-file .env --env-file .image.env -f docker-compose.prod.yml ...` across deploy, exec/healthcheck, and rollback commands.

---

## High Findings

### H-1 — `AD-31`: `cd-backend.yml` does not validate or reload Caddy when `Caddyfile` changes

- **Criteria:** #1, #2.
- **Location:** `AD-31` (line 324).
- **Problem:** `cd-backend.yml` triggers on `Caddyfile` changes, syncs `Caddyfile` to the VPS, and executes `docker compose ... up -d --wait`. Updating a bind-mounted host file does **not** recreate or reload a running `caddy` container; Caddy continues serving its previous in-memory configuration silently until restarted. Conversely, syncing a syntactically broken `Caddyfile` without validation risks taking down TLS ingress on restart.
- **Action (autofix):** Add a mandatory step in `AD-31` after syncing `Caddyfile` (or before replacing the live file): validate with `caddy validate --config /etc/caddy/Caddyfile` and execute graceful zero-downtime reload (`docker compose --env-file .env --env-file .image.env -f docker-compose.prod.yml exec -T caddy caddy reload --config /etc/caddy/Caddyfile --force`) whenever `caddy` is already running, prior to running the fail-closed HTTPS smokes.

### H-2 — `AD-31` / `AD-33` / `Deferred`: Rollback contract is underspecified, silent on Vercel, and ignores Flyway schema compatibility

- **Criteria:** #1, #2, #3 (rollback mechanism), #6 (operations: rollback).
- **Location:** `AD-31` (line 324), `Deferred` (line 507).
- **Problem:** `AD-31` mentions `"workflow_dispatch opcional para redeploy/rollback manual controlado"` and `"preservando capacidade de rollback rápido pela tag sha-*/backend-v* anterior"`, leaving three critical gaps:
  1. **Backend rollback mechanics:** Does not specify recording the previous healthy tag (e.g., `PREVIOUS_BACKEND_IMAGE_TAG` before overwriting `.image.env`), whether a failed smoke triggers automatic rollback or fail-closed halt, or that `workflow_dispatch` with an explicit `image_tag` input (`sha-*` or `backend-v*`) **must bypass Docker build/push** and deploy that exact existing immutable tag (otherwise `workflow_dispatch` on `main` simply rebuilds broken `HEAD`).
  2. **Flyway forward-only migration boundary (`AD-4` / `C-2`):** Because the backend automatically applies Flyway migrations on startup (`ddl-auto=validate`), rolling back a backend image across a breaking schema migration will fail validation or break runtime SQL unless migrations follow expand-contract (backward-compatible) discipline or rollback is preceded by a PostgreSQL backup restore. This constraint is completely absent.
  3. **Vercel rollback silence:** Neither `AD-30` nor `AD-31` defines how to roll back `aureus-frontend-web` (`.dev`) or `aureus-landing-page` (`.com.br`) — e.g., `vercel rollback` / promoting a prior deployment in Vercel or `workflow_dispatch` targeting a previous commit/deployment.
- **Action (autofix / discuss):** Pin the rollback contract in `AD-31` (explicit `image_tag` input on `cd-backend.yml` `workflow_dispatch` skipping build/push, persisting `PREVIOUS_BACKEND_IMAGE_TAG` before updating `.image.env`, clarifying fail-closed vs auto-rollback behavior, explicitly stating Flyway expand-contract compatibility / DB-restore prerequisite, and pinning `vercel rollback` / prior deployment promotion for both Vercel projects).

### H-3 — `AD-33`: `gh release create --generate-notes --notes-start-tag` does NOT prevent cross-package PR pollution in monorepo release notes

- **Criteria:** #2 (Rule must prevent its stated divergence).
- **Location:** `AD-33` (lines 334–336).
- **Problem:** `AD-33`'s `Prevents` clause explicitly claims to prevent `"notas de versão poluídas por PRs de outros pacotes do monorepo"`. Its `Rule` step (4) relies on `gh release create "$CURRENT_TAG" --generate-notes --notes-start-tag "$PREVIOUS_TAG"`. However, GitHub's `--generate-notes` API lists **every PR merged into the repository between `$PREVIOUS_TAG` and `$CURRENT_TAG` regardless of which directory was modified**. When `landing-v*` or `web-v*` PRs merge between two `backend-v*` tags, all of them appear in the `backend-v*` release notes!
- **Action (autofix / discuss):** Either:
  - **(Recommended for solo-dev without extra PR label ceremony):** Generate package-scoped notes from path-filtered commits/PRs between `$PREVIOUS_TAG..$CURRENT_TAG` (`git log "$PREVIOUS_TAG..$CURRENT_TAG" -- <package-dir>/` + PR links) instead of repo-wide `--generate-notes`, OR
  - Configure `.github/release.yml` with package-label exclusions (note: requires updating root `.gitignore` to whitelist `!.github/release.yml` alongside `!.github/workflows/` — `AD-22` currently only whitelists `!.github/workflows/`) and enforce PR labels, OR
  - Narrow `Prevents` honestly to state that `--notes-start-tag` scopes the **tag range** to the package's prior tag (while accepting repo-wide PR entries or appending a path-filtered commit section).

### H-4 — `AD-29`, `AD-31`, `AD-32` vs Brownfield `.gitignore` & CI: `deploymentEnv` under secret-free Vitest, `VERCEL_PROJECT_ID` mapping, and `.gitignore` holes (`.env.prod.example` & `.vercel/`)

- **Criteria:** #1, #2, #5 (brownfield ratification).
- **Location:** `AD-29` (line 312), `AD-31` (line 324), `AD-32` (line 330), root `.gitignore` (lines 21–23).
- **Problem (three concrete seams):**
  1. **`deploymentEnv('AUREUS_ORIGIN_SECRET')` in secret-free CI Vitest vs fail-closed CD:** `AD-29` mandates a Vitest test in `aureus-frontend-web/` validating `vercel.ts`, while `AD-27`/`AD-32` forbid `AUREUS_ORIGIN_SECRET` in `ci-pr-gate.yml`. `AD-29` never specifies how `vercel.ts` / its Vitest test behaves when `AUREUS_ORIGIN_SECRET` is undefined in CI, nor does `AD-31` enforce fail-closed verification that `AUREUS_ORIGIN_SECRET` was actually pulled and is non-empty before `vercel deploy --prebuilt --prod` (preventing a silent `'undefined'` header from being compiled into `.vercel/output/config.json`).
  2. **Vercel CLI non-interactive env contract:** `AD-32` names GitHub secrets `VERCEL_FRONTEND_PROJECT_ID` and `VERCEL_LANDING_PROJECT_ID`, while `AD-31` runs `vercel pull`/`build`/`deploy` without specifying that each workflow must map its project secret into the standard `VERCEL_PROJECT_ID` env var (alongside `VERCEL_ORG_ID` and `--token "$VERCEL_TOKEN"`).
  3. **Brownfield `.gitignore` conflicts with `AD-32`:** Root `.gitignore` currently contains `.env`, `.env.*`, `!.env.example`. This **ignores `deploy/kvm1/.env.prod.example`** (because `!.env.example` only matches that exact filename, not `*.env.*.example` / `.env.*.example`!). Furthermore, **`.vercel/` is missing from `.gitignore`**: running `vercel pull` locally creates `.vercel/.env.production.local` containing `AUREUS_ORIGIN_SECRET`, risking accidental commit in a public repository.
- **Action (autofix):**
  - In `AD-29`/`AD-31`: specify how Vitest tests `vercel.ts` without production secrets (mocking/stubbing env var or asserting the `deploymentEnv` binding) and require a fail-closed check in `cd-frontend-web.yml` verifying `AUREUS_ORIGIN_SECRET` is populated (e.g., present in pulled `.vercel/.env.production.local` / non-empty in compiled config without echoing the secret) before `vercel deploy --prebuilt --prod`.
  - In `AD-31`: explicitly mandate mapping `VERCEL_ORG_ID`, `VERCEL_PROJECT_ID` (from `VERCEL_FRONTEND_PROJECT_ID` / `VERCEL_LANDING_PROJECT_ID`), and `--token` in both Vercel CD workflows.
  - In `AD-32`: explicitly ratify updating root `.gitignore` to add `.vercel/` and `!.env.*.example` (or `!*.example` scoped to `.env.*.example`) so `deploy/kvm1/.env.prod.example` is trackable and `.vercel/` is permanently ignored.

### H-5 — `AD-30` vs `AD-15` & `SPEC-epico-11` (Suíte S6): Adding `"git": { "deploymentEnabled": false }` to `aureus-landing-page/vercel.json` was not reserved in Story 11.2

- **Criteria:** #1 (cross-epic seam), #5 (no contradiction with inherited `AD-15`).
- **Location:** `AD-15` (line 135), `AD-30` (line 318), `spec-epico-11/verification-matrix.md` (Suíte S6).
- **Problem:** `AD-15` and `SPEC-epico-11` (Suíte S6) explicitly reserved **only** the future `"headers"` key for Story 13.3, and Suíte S6 passes the parsed `vercel.json` object directly into `getTransformedRoutes(vercelJson)` from `@vercel/routing-utils`. `AD-30` now adds **both** `"headers"` and `"git": { "deploymentEnabled": false }` to `aureus-landing-page/vercel.json` while asserting Story 11.2's tests stay green untouched. Passing an unreserved `"git"` property into strict TypeScript `GetRoutesInput` or a strict key-allowlist test in Story 11.2 can break `landing-page` CI when Story 13.3 lands (note also: if the Vercel project is deployed purely via CLI `--prebuilt` without linking the GitHub repository in Vercel Dashboard, `git.deploymentEnabled` isn't even strictly needed unless Git integration is connected).
- **Action (autofix):** Align `AD-30` (and add a non-weakening clarification note or update Story 13.3's contract in `AD-30`) stating that Story 13.3 verifies `getTransformedRoutes` against routing keys (`redirects`, `rewrites`, `headers`) without breaking V1–V7 assertions (tolerating `"git"` in S6), or clarifies that `"git": { "deploymentEnabled": false }` is paired with adapting S6's routing-key projection if TypeScript/`GetRoutesInput` rejects unknown top-level keys.

### H-6 — Silent / Under-Decided Operational Envelope Dimensions (Monitoring/Alerting, Logical DB Backups, Secrets Rotation, DNS Proxy Constraints)

- **Criteria:** #6 (every production/CD/operations structural dimension decided, deferred, or open question — nothing left silent).
- **Location:** `AD-28`–`AD-33`, `Envelope Operacional`, `Deferred` (line 507).
- **Problem:** Four operational dimensions required for a production personal-finance system are either completely silent or too thin to prevent operational failure:
  1. **Monitoring, Uptime Alerting & Log Access (SILENT):** `AD-28` only configures Docker JSON log rotation (`max-size`/`max-file`). Nothing decides, defers, or opens a question on: (a) external uptime monitoring/alerting for `.dev`, `.com.br`, and `/api/v1/auth/me` (e.g., free external HTTP check + alert channel), (b) how production logs are inspected (`docker compose logs`, leveraging Epic 7 MDC `requestId`/`tenantId`), and (c) explicit V1 decision to omit self-hosted APM/Prometheus/Grafana on the 4 GB KVM1 to protect RAM budget.
  2. **PostgreSQL Logical Backups & Restore (UNDER-DECIDED):** `Deferred` mentions `"política complementar de dump/backup lógico do PostgreSQL além do backup semanal nativo da Hostinger KVM1"` as a spec detail, without an architectural decision on whether V1 **requires** an automated logical `pg_dump` (with off-VPS copy or local retention + restore test) before launch. Hostinger's weekly VM snapshot is crash-consistent (not transactionally consistent for a live Postgres database) and has up to a 7-day RPO; deciding the V1 backup baseline (mandatory daily `pg_dump` vs explicitly accepted V1 RPO) is an architectural/operational decision, not a minor tuning knob.
  3. **Secrets Rotation (SILENT):** `AD-32` defines custody well, but rotation is never addressed — critically:
     - Rotating `AUREUS_ORIGIN_SECRET` spans **two platforms** (Vercel build + KVM1 Caddy `.env`) and with exact single-value equality in `AD-29` causes a brief `403` outage unless dual-secret overlap (`AUREUS_ORIGIN_SECRET` + optional `AUREUS_ORIGIN_SECRET_NEXT`) or an explicit maintenance-window rotation runbook is decided.
     - Rotating `DB_PASS` on an already-initialized Postgres volume requires `ALTER USER` in PostgreSQL (changing `POSTGRES_PASSWORD` in `.env` alone has no effect after first init!).
     - Rotating `JWT_SECRET` immediately invalidates all active `AUREUS_SESSION` cookies (acceptable for V1, should be stated).
  4. **DNS Constraints (PARTIALLY SILENT):** `Deferred` mentions a DNS checklist, but no rule states the architectural DNS invariant: `api.aureus.guilhermepagio.dev` must resolve directly (`A` record, and `AAAA` only if KVM1 IPv6 is configured and listening) to KVM1 **without a third-party MITM/orange-cloud CDN proxy** in front of Caddy (which would interfere with Let's Encrypt HTTP-01 challenges and double-proxy forwarding headers), while `.dev`, `.com.br`, and `.com` point directly to Vercel per Vercel's DNS records.
- **Action (discuss / autofix):** Decide the V1 architectural baseline (or explicitly record as accepted V1 baseline / explicit `Deferred` with clear boundary) for: (1) uptime alerting + log access + intentional omission of heavy APM on KVM1; (2) mandatory logical `pg_dump` + restore drill vs accepted weekly snapshot RPO; (3) rotation runbook/mechanism for `AUREUS_ORIGIN_SECRET` (maintenance window vs dual-secret), `DB_PASS`, `JWT_SECRET`, and `VERCEL_TOKEN`/`KVM1_SSH_PRIVATE_KEY`; and (4) direct DNS-to-KVM1 (`api.*` without third-party proxy) in `AD-28`/`AD-29`.

---

## Medium Findings

### M-1 — Mermaid Diagram (`Topologia de Produção e CD`) contradicts `AD-28`/`AD-31`/`AD-33` and has unquoted special-character edge labels

- **Criteria:** #7 (valid Mermaid, accurate structure, no rule contradiction).
- **Location:** `ARCHITECTURE-SPINE.md` lines 267–296.
- **Problem:**
  1. `CD_BE -->|SSH nativo: pull, up -d --wait, healthcheck| CADDY` and `CD_BE -.->|Pull imagem imutavel| API` contradict `AD-28` and `AD-31`: SSH targets the **Hostinger KVM1 host** (port 22), not the `Caddy` container, and `API` pulls its immutable image from **GHCR** (`GHCR --> API`), not from `CD_BE`.
  2. `REL` (`release.yml`) only has an edge to `GHCR` (`imagetools create SemVer`), omitting its primary output (`GitHub Releases` for `backend-v*`, `web-v*`, `landing-v*` per `AD-33`).
  3. Several edge labels containing `:`, `/`, `*`, `,`, `--` are unquoted (e.g., `|Mesma origem HTTPS: SPA, /api/*, /login/oauth2/code/*|`, `|SSH nativo: pull, up -d --wait, healthcheck|`, `|vercel pull/build/deploy --prebuilt|`), which risks parse errors in stricter Mermaid renderers.
- **Action (autofix):** Wrap `CADDY`, `API`, `DB` in `subgraph KVM1["Hostinger KVM1 (SSH 22 + docker-compose.prod.yml)"]`, point `CD_BE` to `KVM1` (and `GHCR -.->|"pull sha-commit"| API`), add a `GH_REL["GitHub Releases (backend/web/landing-v*)"]` node receiving from `REL`, and quote all edge labels with special characters.

### M-2 — `AD-29` & `AD-30`: Vercel `headers` rule on `/index.html` does not match SPA routes (`/`, `/login`, `/demonstracao/*`), and `CSP` posture is ambiguous

- **Criteria:** #1, #2.
- **Location:** `AD-29` item `(1)` (line 312), `AD-30` (line 318).
- **Problem:** Both `AD-29` and `AD-30` prescribe `Cache-Control: no-cache` on `/index.html`. On Vercel, `headers` rules evaluate against the **incoming request URL path**, not the rewrite destination `/index.html` — so `GET /`, `GET /login`, and `GET /demonstracao/consolidacao` will NOT match `source: "/index.html"`. If `cd-landing-page.yml` or `cd-frontend-web.yml` asserts `no-cache` on `/`, it will fail (unless applied to HTML/SPA paths or documented as relying on Vercel's default `max-age=0, must-revalidate` on static HTML + explicit `no-cache` on `/` and `/index.html`). Additionally, `AD-29` writes `(sem bloquear fontes/avatares Google)` right after listing security headers that omit `Content-Security-Policy` — leaving unclear whether CSP is intentionally omitted in V1 or expected.
- **Action (autofix):** Clarify header matching for `/` and `/index.html` (or SPA non-asset routes) in `AD-29` and `AD-30`, and state explicitly whether `Content-Security-Policy` is deferred/omitted in V1 (avoiding unintended breakage of Google Fonts / Google profile avatars).

### M-3 — `Stack`, tooling, and brownfield readiness gaps (`ubuntu-24.04` label, `scp` vs `rsync`, `@vercel/routing-utils` in `frontend-web`, initial SemVer versions)

- **Criteria:** #4 (Stack completeness), #5 (brownfield ratification).
- **Location:** `Stack` (lines 380–395), `AD-29` (line 312), `AD-31` (line 324), `AD-33` (line 336).
- **Problem:**
  1. `Stack` row `"GitHub Actions Runner (CI PR Gate)"` still scopes `ubuntu-24.04` to CI only even though `AD-31` and `AD-33` also pin `ubuntu-24.04` for CD and Releases.
  2. `AD-31` says `"sincroniza apenas os artefatos declarativos"` without picking `scp` (zero extra VPS install, native with `openssh-server`) vs `rsync` (must be installed on KVM1 during bootstrap).
  3. `AD-29` mandates a Vitest test for `aureus-frontend-web/vercel.ts` without clarifying whether `aureus-frontend-web/` tests exported `config` directly or also adds `@vercel/routing-utils` as a `devDependency`.
  4. **Brownfield readiness note:** `aureus-backend-api/pom.xml` is currently `0.0.1-SNAPSHOT` and `aureus-frontend-web/package.json` is currently `0.0.0`. Before the first `AD-33` tag (`backend-v1.0.0` / `web-v1.0.0` / `landing-v1.0.0`), a release-prep PR must bump these manifests (which `AD-33` correctly enforces fail-closed, worth noting in `Deferred` bootstrap checklist).
- **Action (autofix):** Update the `Stack` runner label to `(CI, CD e Releases)`, pick `scp` (or document `rsync` as a KVM1 prerequisite) in `AD-31`, clarify whether `aureus-frontend-web` Vitest test inspects `vercel.ts` exports directly (zero extra dep) vs `@vercel/routing-utils`, and note the initial SemVer bump in the bootstrap checklist.

### M-4 — Cross-Epic CI PR Gate blind spot for `docker-compose.prod.yml` and `deploy/kvm1/Caddyfile`

- **Criteria:** #1, #5 (seam with `AD-22`).
- **Location:** `AD-22` (line 228), `AD-28` (line 306), `AD-31` (line 324).
- **Problem:** Under `AD-22`, a PR that modifies ONLY `docker-compose.prod.yml` or `deploy/kvm1/Caddyfile` evaluates all 5 `paths-filter` flags as `false` and passes `CI Gate` with zero syntax validation (`docker compose config` or `caddy validate`). Syntax errors would only be caught post-merge in `cd-backend.yml` on `main`.
- **Action (discuss / defer):** Either explicitly accept this as V1 scope (relying on pre-apply `caddy validate` + `docker compose config` inside `cd-backend.yml` and local checks before PR) OR register an optional follow-up/extension of `ci-pr-gate.yml` in Story 13.1/13.2. Making the choice explicit prevents silent assumptions.

---

## Low Findings

### L-1 — `lint_spine.py` fails (`ok: false`) due to `{host}` token at line 312

- **Location:** `AD-29` (line 312).
- **Detail:** `lint_spine.py` flags `'{host}'` as a possible unfilled template token. Rephrasing as ``placeholder de host da requisição no proxy`` (or avoiding bare `{host}`) restores `lint_spine.py` to `ok: true` with 0 findings.

### L-2 — `AD-28` UFW vs Compose `443/udp` inconsistency

- **Location:** `AD-28` (line 306).
- **Detail:** `AD-28` lists `opcionalmente 443:443/udp` in Compose while restricting UFW to `22/tcp`, `80/tcp`, and `443/tcp`. Because Vercel CDN → KVM1 origin traffic runs over HTTPS/TCP and does not require HTTP/3 UDP, pin TCP-only (`80:80`, `443:443` and UFW `22/tcp`, `80/tcp`, `443/tcp`) to eliminate dead config and reduce surface area.

### L-3 — `AD-28` Docker + UFW iptables bypass note & Ubuntu 24.04 unattended upgrades

- **Location:** `AD-28` (line 306), `Deferred` (line 507).
- **Detail:** Docker's NAT/iptables rules bypass UFW for any container port published with `ports:`. Explicitly noting this in `AD-28` reinforces why omitting `ports:` on `backend` and `postgres` is a hard security invariant (never relying on UFW alone). Also add `unattended-upgrades` (and optional `fail2ban`) to the KVM1 bootstrap checklist in `Deferred`.

### L-4 — Assessment of remaining `Deferred` items (Criterion #3 verification)

- **Location:** `Deferred` (line 507).
- **Detail:** Once `C-2` (Caddyfile path, VPS deploy dir, `.image.env` contract), `H-2` (rollback mechanics), and `H-6` (V1 operational baselines for backups, monitoring, rotation, DNS proxy constraint) are lifted out of `Deferred` and pinned in `AD-28`–`AD-33`, the **remaining** deferred items ARE safely deferrable to `spec-epico-13` without risking cross-unit divergence:
  - Exact numeric `mem_limit` values for `caddy`/`backend`/`postgres`, `-Xms`/`-Xmx`, PostgreSQL memory/connection parameters, and JSON log rotation `max-size`/`max-file` (all bounded by `AD-28`'s `< 3 GB` total and `<= 65%` heap invariants).
  - Exact numeric `timeout-minutes` per step/job and `--wait-timeout` in `cd-*.yml` and `release.yml` (bounded by `AD-23`'s step-sum 3–5 min below job-timeout rule).
  - GHCR old-tag retention/pruning policy.
  - Step-by-step bootstrap runbook and final documentation scope in `aureus-docs/` and `CONTRIBUTING.md`.
