# Reviewer Gate (Round 2) — Rubric & Version-Reality Verification (`ARCHITECTURE-SPINE.md`, Epic 13: `AD-28`–`AD-33`)

- **Target:** `ARCHITECTURE-SPINE.md` (Epic 13 update, `updated: "2026-12-27"`, `status: draft`)
- **Date:** 2026-12-27
- **Reviewer Role:** Round-2 Rubric & Version-Reality Reviewer
- **Round-1 Baselines Verified:** `review-rubric-epic13.md`, `review-version-reality-epic13.md`, `review-reconcile-epic13.md`
- **Mechanical Lint (`lint_spine.py`):** `ok: true` — `0` findings (`total_findings: 0`)

## Gate Verdict

**PASS (Approve Reviewer Gate)** — **0 Critical**, **0 High**, **0 Medium**, **2 Low (Advisory)**

Every Critical, High, and Medium finding from Round 1 (Rubric, Version-Reality, and Reconcile — plus all Round-1 Low items) is cleanly resolved in `ARCHITECTURE-SPINE.md` with **zero edits to `C-1`–`C-3` and `AD-1`–`AD-27`** (verified via `git diff -U0 HEAD`). Both high-risk Round-1 technical fixes in `AD-29` (`aureus-frontend-web/vercel.ts` with `@vercel/config@0.16.5` under `aureus-frontend-web/tsconfig.node.json` / `tsc 6.0.3` + `@vercel/routing-utils@6.6.6` + `@vercel/cli-support@69.10.0`, and Caddy `v2.11.9` dual-secret CEL expression with `{$AUREUS_ORIGIN_SECRET_PREVIOUS:}`) were **empirically executed and confirmed passing**. Only 2 non-blocking Low implementation advisories are recorded for `spec-epico-13` (Stories 13.2–13.3).

---

## 1. Empirical Verification of Round-1 Critical Fixes (`AD-29`)

### 1.1 `aureus-frontend-web/vercel.ts` (`@vercel/config@0.16.5`, `tsc ~6.0.2`, `oxlint`, `@vercel/routing-utils@6.6.6`, `@vercel/cli-support@69.10.0`)

Executed in an isolated temporary ESM workspace (`"type": "module"`) mirroring `aureus-frontend-web/package.json`, `aureus-frontend-web/tsconfig.json`, `aureus-frontend-web/tsconfig.node.json` (`module: "nodenext"`, `verbatimModuleSyntax: true`, `erasableSyntaxOnly: true`, `noUnusedLocals: true`, `noUnusedParameters: true`, `noFallthroughCasesInSwitch: true`), and `.oxlintrc.json`, using the repository's own `aureus-frontend-web/node_modules/.bin/tsc` (`Version 6.0.3`) and `oxlint`, against live npm packages `@vercel/config@0.16.5`, `@vercel/routing-utils@6.6.6`, and `@vercel/cli-support@69.10.0`.

| Check | Command / Harness | Result | Evidence |
| :--- | :--- | :---: | :--- |
| **`tsc -p tsconfig.node.json`** | `aureus-frontend-web/node_modules/.bin/tsc -p tsconfig.node.json` | **PASS (`exit 0`)** | Zero `TS2322` errors. In `@vercel/config@0.16.5/dist/types.d.ts:567,653`, `VercelConfig['routes']` is `RouteType[]` where `RouteType = Redirect \| Rewrite \| HeaderRule \| any`, so `routes.rewrite(..., { requestHeaders: { 'x-aureus-origin-secret': deploymentEnv('AUREUS_ORIGIN_SECRET') } })` (return type `Rewrite \| Route`) compiles cleanly with zero casts inside `routes: [...]`. |
| **`tsc -b --force`** | Exact `tsconfig.json` project references (`tsconfig.app.json` + `tsconfig.node.json`) | **PASS (`exit 0`)** | Full build-mode type-check passes cleanly (`npm run build` unaffected). |
| **`oxlint`** | `aureus-frontend-web/node_modules/.bin/oxlint -c aureus-frontend-web/.oxlintrc.json` | **PASS (`exit 0`)** | `0 warnings, 0 errors` across 104 rules. |
| **Runtime `routes.rewrite` output** | Node `24.14.1` importing `@vercel/config/v1` | **PASS** | Emits low-level `Route` objects with `src: "^\\/api(?:\\/(.*))$"`, `dest: "https://api.aureus.guilhermepagio.dev/api/$1"`, and `transforms: [{ type: "request.headers", op: "set", target: { key: "x-aureus-origin-secret" }, args: "$AUREUS_ORIGIN_SECRET", env: ["AUREUS_ORIGIN_SECRET"] }]` (and matching `/login/oauth2/code/*` rule). |
| **`@vercel/routing-utils@6.6.6`** | `normalizeRoutes(config.routes)` & `getTransformedRoutes(config)` | **PASS** | Both return `error: null`. Regex match matrix verified across `/`, `/index.html`, `/login`, `/demonstracao`, `/demonstracao/consolidacao`, `/api`, `/api/`, `/api/v1/auth/me`, `/login/oauth2/code`, `/login/oauth2/code/google`, `/assets/app.js`, `/assets/missing.js`, `/favicon.svg`, and `/api-test` — bare `/api` and `/login/oauth2/code` are excluded from the SPA fallback, `/assets/*` and extensions are excluded from SPA fallback, and `/api/v1/auth/me` + `/login/oauth2/code/google` route cleanly to the external proxy. |
| **`@vercel/cli-support@69.10.0` validation** | `toRouteFormat` + `JSON.stringify` round-trip (`compileVercelConfig`) + `getConfigValidator()` | **PASS** | `valid: true, errors: null`. Notably, `toRouteFormat({ handle: 'filesystem' })` produces `{ src: undefined, handle: 'filesystem' }`, which `compileVercelConfig`'s `JSON.stringify` strips cleanly to `{"handle":"filesystem"}` before `doBuild` validates `.vercel/vercel.json`. |
| **`AD-30` Landing `vercel.json`** | `getConfigValidator()` (`69.10.0`) + `getTransformedRoutes` (`6.6.6`) with `git`, `redirects`, `headers`, `rewrites` | **PASS** | `valid: true, errors: null`; `getTransformedRoutes` on projected routing keys returns `error: null` with 7 normalized routes (`308` redirect, `continue: true` headers for `/(.*)`, `/assets/(.*)`, `/`, `/index.html`, `{ handle: 'filesystem' }`, and SPA rewrite). |

### 1.2 Caddy `v2.11.9` (`caddy:2.11-alpine`) Dual-Secret CEL Expression & Offline Validation

Executed directly against Docker image `caddy:2.11-alpine` (`v2.11.9 h1:bhZtcRKQOq0fuLvEgCdPYvUxXyGn9kzjG4lh2332DTE=`) using directory bind-mount `-v <dir>:/etc/caddy:ro` and `--network none` (offline validation) plus live HTTP request testing inside the container, with the exact `AD-29` expression:

```caddyfile
@valid_origin expression `{http.request.header.X-Aureus-Origin-Secret} == '{$AUREUS_ORIGIN_SECRET}' || ('{$AUREUS_ORIGIN_SECRET_PREVIOUS:}' != '' && {http.request.header.X-Aureus-Origin-Secret} == '{$AUREUS_ORIGIN_SECRET_PREVIOUS:}')`
```

| Test Case | Env State | Result | Observed Output |
| :--- | :--- | :---: | :--- |
| **Offline `caddy validate` (`--network none`)** | `PREVIOUS` unset | **PASS (`exit 0`)** | `Valid configuration`. `{$AUREUS_ORIGIN_SECRET_PREVIOUS:}` inside single quotes adapts cleanly to `'' != '' && {http.request.header.X-Aureus-Origin-Secret} == ''`. |
| **Offline `caddy validate` (`--network none`)** | `PREVIOUS=""` (empty) | **PASS (`exit 0`)** | `Valid configuration`. Adapts identically to `'' != '' && ... == ''`. |
| **Offline `caddy validate` (`--network none`)** | `PREVIOUS=<64-hex>` | **PASS (`exit 0`)** | `Valid configuration`. Adapts to `'bbbb...' != '' && {http.request.header.X-Aureus-Origin-Secret} == 'bbbb...'`. |
| **Adapted `reverse_proxy` headers** | Full prod Caddyfile | **PASS** | `headers.request.delete: ["X-Aureus-Origin-Secret"]` and `headers.request.set` fixes literal `Host`, `X-Forwarded-Host`, `X-Forwarded-Proto: https`, `X-Forwarded-Port: 443`; TLS automation configures ACME with `{$ACME_EMAIL}`. |
| **Live HTTP (PREVIOUS unset)** | Valid current secret (standard & lowercase header `x-aureus-origin-secret`) | **PASS** | `HTTP 200` (allowed to `/api/*` & `/login/oauth2/code/*`). |
| **Live HTTP (PREVIOUS unset)** | Missing header / empty header `""` / wrong secret / wildcard `*` / duplicate header (`valid` + `evil`) | **PASS** | All rejected with **`HTTP 403`** (confirms empty header does NOT match `''`, wildcard `*` does NOT expand, duplicate headers join with `,` and fail exact equality). |
| **Live HTTP (PREVIOUS unset)** | Valid secret on `/actuator/health` and `/other` | **PASS** | Blocked (`403`/`404`, never proxied). |
| **Live HTTP (PREVIOUS set)** | Current secret OR previous secret | **PASS** | Both return `HTTP 200` (zero-downtime rotation works); empty, missing, and wrong secret all return `HTTP 403`. |

---

## 2. Round-1 Findings Resolution Matrix

### 2.1 Rubric Findings (`review-rubric-epic13.md`)

| ID | Severity | Resolution Status | Verification in `ARCHITECTURE-SPINE.md` |
| :--- | :---: | :---: | :--- |
| **C-1** | Critical | **RESOLVED** | `AD-29(2)(b)` uses empirically verified Caddy 2.11 CEL placeholder dual-secret syntax; `{host}` removed; `lint_spine.py` returns `ok: true` (`0` findings). |
| **C-2** | Critical | **RESOLVED** | Canonical paths pinned across `AD-28`, `AD-29`, `AD-31`, `Consistency Conventions`, `Árvore Mínima`, `Capability Map` (`aureus-deploy/kvm1/caddy/Caddyfile`, `aureus-deploy/kvm1/.env.example`, VPS `/opt/aureus`, directory mount `./aureus-deploy/kvm1/caddy:/etc/caddy:ro`); `.image.env` (`chmod 600`) pinned as single mechanism with mandatory `--env-file .env --env-file .image.env`; removed from `Deferred`. |
| **H-1** | High | **RESOLVED** | `AD-31(1)(a)` mandates offline pre-SSH `caddy validate` + `docker compose config -q`; `AD-31(1)(c)` mandates `exec -T caddy caddy validate && exec -T caddy caddy reload --force` after sync/up. |
| **H-2** | High | **RESOLVED** | `AD-28(b)` mandates Flyway expand-contract compatibility (`N-1`) + daily/pre-deploy `pg_dump`; `AD-31(1)(b)-(d)` pins `workflow_dispatch` `image_tag` skip-build, `PREV_TAG` capture, automated rollback + fail-closed `exit 1`; `AD-31(2)-(3)` pins Vercel rollback (`vercel rollback` / prior deployment / `workflow_dispatch`). |
| **H-3** | High | **RESOLVED** | `AD-33(5)` replaces `--generate-notes --notes-start-tag` with deterministic path-filtered `git log "${PREVIOUS_TAG}..${CURRENT_TAG}" -- <diretorio-do-pacote>/` + `--notes-file` (plus GHCR digest/tag for `backend-v*`), truly preventing cross-package PR pollution. |
| **H-4** | High | **RESOLVED** | `AD-29`/`AD-31`/`AD-32` accurately document server-side `deploymentEnv` (secret-free CI Vitest + fail-closed `.vercel/output/config.json` check in `cd-frontend-web.yml` + `process.env` prohibited); `AD-31(2)-(3)` explicitly maps `VERCEL_TOKEN`/`VERCEL_ORG_ID`/`VERCEL_PROJECT_ID`; `.env.example` verified whitelisted via `git check-ignore -v` (`!.env.example` line 23) and `.vercel/` mandated in root `.gitignore`. |
| **H-5** | High | **RESOLVED** | `AD-15` preserved untouched; `AD-30` explicitly coordinates Story 13.3 Suíte S6 projection (`redirects`, `rewrites`, `headers`, tolerating `"git"`) and `continue: true` simulation while preserving `V1`–`V7`. |
| **H-6** | High | **RESOLVED** | All 4 operational dimensions decided: `AD-28(a)` daily + pre-deploy `pg_dump` (off-VPS replication explicitly post-V1); `AD-28(c)` logs + MDC + external free uptime monitor (self-hosted APM prohibited on 4 GB KVM1); `AD-32` explicit rotation protocols for `AUREUS_ORIGIN_SECRET` (zero-downtime), `DB_PASS` (`ALTER USER`), `JWT_SECRET`, and tokens/SSH keys; `AD-29` direct DNS `A` (no CDN/MITM proxy in front of Caddy). |
| **M-1** | Medium | **RESOLVED** | Diagram 5 (`Topologia de Produção e CD`) wraps KVM1 in `subgraph KVM1[...]`, targets `CD_BE` at `KVM1`, adds `GHCR -.-> API`, adds `GH_REL` receiving from `REL`, and quotes all edge labels with special characters. |
| **M-2** | Medium | **RESOLVED** | `AD-30` applies `Cache-Control: no-cache` to both `/` and `/index.html`; `AD-29` covers `^/(?:index\.html)?$` + SPA fallback; both explicitly state CSP is omitted/deferred in V1. (See advisory `L-1` below on exact phase position in `AD-29(1)(c)`.) |
| **M-3** | Medium | **RESOLVED** | `Stack` runner row updated to `(CI, CD e Releases)`; `AD-31(1)(c)` pins `ssh` + `scp` (no `rsync`); `AD-29`/`Stack` add `@vercel/routing-utils ^6.6.6` in `aureus-frontend-web`; `Deferred` bootstrap checklist notes initial SemVer bump (`0.0.1-SNAPSHOT`/`0.0.0` → `1.0.0`). |
| **M-4** | Medium | **RESOLVED** | `AD-31(1)(a)` mandates offline pre-SSH `docker compose config -q` + `caddy validate` explicitly mitigating the `AD-22` infra-only PR exemption without mutating `AD-22`. |
| **L-1..L-4** | Low | **RESOLVED** | `lint_spine.py` `ok: true`; TCP-only (`80/443`); Docker/UFW iptables bypass warning in `AD-28(2)` + `unattended-upgrades`/`fail2ban` in `Deferred`; `Deferred` cleaned of all divergence points. |

### 2.2 Version-Reality Findings (`review-version-reality-epic13.md`)

| ID | Severity | Resolution Status | Verification |
| :--- | :---: | :---: | :--- |
| **CRITICAL-1** | Critical | **RESOLVED** | Empirically verified in §1.1 (`routes: [...]` only, `{ handle: 'filesystem' }`, `tsc -b` exit `0`, `normalizeRoutes` `error: null`, `vercel@69.10.0` `config-validator` `valid: true`). |
| **CRITICAL-2** | Critical | **RESOLVED** | Empirically verified in §1.2 against `caddy:2.11-alpine` (`v2.11.9`). |
| **HIGH-1** | High | **RESOLVED** | `AD-29(1)(b)`, `AD-31(2)`, and `AD-32(3)` accurately reflect symbolic `$AUREUS_ORIGIN_SECRET` + `env: ['AUREUS_ORIGIN_SECRET']` server-side expansion and forbid `process.env.AUREUS_ORIGIN_SECRET`. |
| **MEDIUM-1** | Medium | **RESOLVED** | `Stack` updated to live verified latest (`npm view` 2026-12-27): `@vercel/config ^0.16.5`, `@vercel/routing-utils ^6.6.6`, `vercel 69.10.0`. |
| **MEDIUM-2** | Medium | **RESOLVED** | `AD-30` explicitly handles `"git"` key projection and `continue: true` header routes in Suíte S6; empirically verified in §1.1. |
| **MEDIUM-3** | Medium | **RESOLVED** | `AD-33(4)` checks `sha-$GITHUB_SHA` first, then falls back to first-parent commit matching all 4 `cd-backend.yml` trigger paths; `AD-33(5)` includes GHCR digest/tag in `--notes-file`. |
| **LOW-1..LOW-3** | Low | **RESOLVED** | `deploy.resources.limits.memory` adopted (`AD-28`); `<finalName>app</finalName>` coordinated with `Dockerfile` `COPY` in Story 13.1 (`AD-28(2)`); `.vercel/` gitignored and never cached/uploaded (`AD-31`/`AD-32`). |

### 2.3 Reconcile Findings (`review-reconcile-epic13.md`)

| ID | Severity | Resolution Status | Verification |
| :--- | :---: | :---: | :--- |
| **C-1** | Critical | **RESOLVED** | `vercel.ts` passes `tsc -b` (`exit 0`, §1.1); `AD-29(1)` explicitly preserves `aureus-e2e/nginx/Dockerfile` multi-stage build. |
| **H-1** | High | **RESOLVED** | Renamed to `aureus-deploy/kvm1/.env.example`; verified via `git check-ignore -v` → matched by `.gitignore:23:!.env.example` (tracked, not ignored). |
| **H-2** | High | **RESOLVED** | `AD-31(1)` and `AD-33(4)` share identical trigger/lookup paths (`aureus-backend-api/`, `docker-compose.prod.yml`, `aureus-deploy/kvm1/`, `.github/workflows/cd-backend.yml`) and canonical `aureus-deploy/kvm1/caddy/Caddyfile`. |
| **H-3** | High | **RESOLVED** | Offline pre-SSH `docker compose config -q` + `caddy validate` mandated in `AD-31(1)(a)`. |
| **M-1..M-5** | Medium | **RESOLVED** | `AD-30` S6 alignment (`M-1`); `<finalName>app</finalName>` + `Dockerfile` coordination (`M-2`); path-filtered `--notes-file` (`M-3`); `deployment_branch_policy: main` + GitHub Free public-repo note (`M-4`); `aureus-deploy/kvm1/` aligned with `aureus-*` convention in `Consistency Conventions` (`M-5`). |
| **L-1..L-3** | Low | **RESOLVED** | `deploymentEnv` timing corrected (`L-1`); `--env-file .env --env-file .image.env` + `caddy reload` pinned (`L-2`); `timeout-minutes` in `AD-33`, Story 13.2 `Lives in` (`package.json` + Vitest test + `.gitignore`), and `Stack` runner label updated (`L-3`). *(Post-gate reminder to sync `epics.md` after Spine finalization remains a post-gate workflow step.)* |

---

## 3. Non-Regression, Mermaid, Stack, and Deferred Checks

- **`C-1`–`C-3` and `AD-1`–`AD-27` preservation:** Confirmed via `git diff -U0 HEAD -- ARCHITECTURE-SPINE.md` — **0 lines changed** in `C-1`–`C-3` or `AD-1`–`AD-27`. No constraint or prior AD was weakened, contradicted, or renumbered.
- **Mermaid diagrams (all 7 diagrams, especially Epic 13 Diagram 5):** Valid `flowchart` syntax; Diagram 5 accurately models `subgraph KVM1`, `CD_BE --> KVM1`, `GHCR -.-> API`, `REL --> GH_REL`, and quotes every edge label containing special characters (`:`, `/`, `*`, `.`, `+`, `,`, `=`, `-`). Zero contradiction with `AD-28`–`AD-33`.
- **`Stack` table:** Every Epic 13 version verified current as of 2026-12-27 (`caddy:2.11-alpine` → `v2.11.9`, `@vercel/config ^0.16.5`, `@vercel/routing-utils ^6.6.6`, `vercel 69.10.0`, `ubuntu-24.04`, Node 24 Docker Actions `@v4`/`@v4`/`@v7`, `gh` CLI `--notes-file --latest=false`).
- **`Deferred` cleanliness:** Contains strictly deferrable numeric tuning inside `AD-28`/`AD-23` envelopes, post-V1 enhancements (off-VPS `pg_dump` object storage replication, strict CSP, GHCR pruning), and one-time bootstrap/closeout documentation scope. Zero cross-unit divergence points remain deferred.

---

## 4. Remaining Advisory Findings (Non-Blocking — Low)

### L-1 — `AD-29(1)(c)`: Exact phase position of `^/(?:index\.html)?$` `no-cache` rule in `aureus-frontend-web/vercel.ts`

- **Location:** `ARCHITECTURE-SPINE.md` → `AD-29(1)(c)`.
- **Detail:** `AD-29(1)(c)` notes `(incluindo Cache-Control: no-cache em ^/(?:index\\.html)?$ via rota continue: true ou { handle: 'hit' })` inside item `(c)` alongside `{ handle: 'filesystem' }`. In Vercel's Build Output API routing phases, routes placed *between* `{ handle: 'filesystem' }` and `{ handle: 'hit' }` execute **only on filesystem miss**; because `dist/index.html` is a filesystem hit for `/` and `/index.html`, placing `{ src: '^/(?:index\\.html)?$', headers: { 'Cache-Control': 'no-cache' }, continue: true }` immediately *after* `{ handle: 'filesystem' }` (without `{ handle: 'hit' }`) would be skipped on `GET /` and `GET /index.html` (falling back to Vercel's default `max-age=0, must-revalidate`).
- **Guidance for `spec-epico-13` (Story 13.2):** Place `{ src: '^/(?:index\\.html)?$', headers: { 'Cache-Control': 'no-cache' }, continue: true }` **before `{ handle: 'filesystem' }`** (in group `(a)` alongside `^/(.*)$` and `^/assets/(.*)$`), or place `{ handle: 'hit' }` followed by the rule at the very end after `(d)`.

### L-2 — `AD-29(2)`: Caddyfile directive ordering for `/actuator` block

- **Location:** `ARCHITECTURE-SPINE.md` → `AD-29(2)(a)–(c)`.
- **Detail:** In Caddyfile syntax, `handle` has higher directive order than bare `respond`. To preserve the exact `(a) → (b) → (c)` evaluation order mandated by `AD-29(2)` in the adapted JSON, Story 13.2's `aureus-deploy/kvm1/caddy/Caddyfile` should wrap `/actuator` blocking in a mutually exclusive `handle @actuator { respond 403 }` block ahead of `handle @valid_origin { ... }` and final `handle { respond 403 }` (verified cleanly in §1.2).
