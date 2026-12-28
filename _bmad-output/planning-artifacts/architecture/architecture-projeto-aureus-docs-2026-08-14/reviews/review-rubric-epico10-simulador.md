# BMad Architecture Reviewer Gate — Rubric Walker (Épico 10)

- **Artifact reviewed:** `ARCHITECTURE-SPINE.md` (`updated: "2026-12-20"`, scope Épico 10 — `AD-5`, `AD-6`, `AD-17`–`AD-21`, Design Paradigm, Mermaid diagram, Consistency Conventions, Stack, Structural Seed, Capability Map, Deferred, plus consistency with `AD-1`–`AD-16`, `C-1`–`C-3`, and `.memlog.md`)
- **Date:** 2026-12-20
- **Verdict:** **`PASS_WITH_FIXES`**
- **Summary:** The core architectural design for Epic 10 (single `AppShell`/7 pages/8 hooks via `AppModeContext` + synchronous `DataClient` React Context, isolated `QueryClient` + `ErrorBoundary` inside `DemoScope`, pure-TS normalized in-memory engine with `M0`-relative seed and golden cases, zero backend changes, zero new dependencies, Vitest + surgical Playwright smoke in `aureus-e2e/`) is solid and preserves `C-1`–`C-3` and `AD-1`–`AD-16`. However, forensic verification against the brownfield codebase, Epic 8/9/12/13 contracts, and Node.js IEEE-754 execution uncovered **5 HIGH** and **3 MEDIUM** concrete gaps/contradictions that should be tightened in `ARCHITECTURE-SPINE.md` before sealing `status: final` and entering `bmad-spec` for Epic 10.

---

## Good-Spine Checklist Scorecard

| # | Criterion | Status | Evidence Summary |
| --- | --- | --- | --- |
| 1 | Fixes all real divergence points for the level below (Stories 10.1 & 10.2, plus Epic 8/9/12/13 interfaces) and misses none | **PASS_WITH_FIXES** | Core isolation boundaries (`AppModeContext`, `DataClient`, `DemoScope`, `DemoEngine`) are well-anchored, but misses: nested `<Outlet />` layout requirement (`App.tsx` is currently flat), `monthStore.reset()` on `DemoScope` entry after auth logout without `F5`, Epic 9 `network-error-monitor` clash with anonymous `401 /api/v1/auth/me`, Story 10.1 vs 10.2 `DemoRestoreModal` handoff, and Epic 8 → 10 `<Toaster>` placement delta. |
| 2 | Every `AD`'s Rule is enforceable and actually prevents its stated `Prevents` | **PASS_WITH_FIXES** | `AD-20`'s prescribed float formula `Math.floor(Math.abs(x) * 10^scale + 0.5)` **fails IEEE-754 parity** with Java `BigDecimal.HALF_UP` (verified in Node: `1.005 → 1.00`, `35.855 → 35.85`, `0.145 → 0.14`, preserves `-0`); `AD-17` prefix check breaks when `routePrefix === ''`; `AD-18` `startsWith('/demonstracao')` falsely matches `/demonstracao-foo`; `AD-19` immediate name propagation is blocked unless `useUpdateConta`/`useUpdateCategoria` invalidate movement keys; `AD-21` misses `caches` and `window.*`/`globalThis.*` storage accesses. |
| 3 | Nothing left under `Deferred` can let two downstream units diverge incompatibly | **PASS_WITH_FIXES** | Deferring Vercel `.dev` config to Epic 13 (`Deferred` L345) while listing only `/api/*` and `/login/oauth2/code/*` rewrites omits the SPA fallback invariant for `/demonstracao` and `/demonstracao/*` (and asset exclusion), letting Epic 13 ship `404` on Landing Page CTA `https://aureus.guilhermepagio.dev/demonstracao` and on `F5` reload. Internal `src/demo/` filenames and literal seed amounts are safely deferred. |
| 4 | Every named technology/version is pinned and realistic | **PASS** | Zero new npm/Java dependencies added for Epic 10. Every version in `Stack` (`aureus-frontend-web/package.json` and `aureus-backend-api/pom.xml`) matches 1:1 with the repo (`React ^19.2.8`, `TS ~6.0.2`, `Vite ^8.2.0`, `Tailwind ^4.3.3`, `TanStack Query ^5.101.4`, `Zustand ^5.0.15`, `React Router ^7.18.2`, `react-hot-toast ^2.6.0`, `lucide-react ^1.32.0`, `Vitest ^4.1.11`, `Oxlint ^1.75.0`, `Spring Boot 4.1.1`, `JDK 21`, `Testcontainers 2.0.5`). Confirmed Oxlint `1.75.0` schema supports `overrides` and `no-restricted-globals`. |
| 5 | Ratifies rather than contradicts the brownfield codebase (`aureus-frontend-web/`, `aureus-backend-api/`) | **PASS_WITH_FIXES** | Most scans are accurate (`App.tsx`, `useConsolidacao*.ts`, `MovimentacaoFixaFormModal.tsx`, `ConsolidacaoService.java`, `MovimentacaoParcelada.java`, SQL queries). Contradictions/omissions found: (a) `AD-17` implies `ContasPage`/`CategoriasPage` already implement `location.state.from` auto-return — neither file (nor Epic 8) reads `location.state`, and `ContasPage.test.tsx` renders without a Router; (b) `useUpdateConta`/`useUpdateCategoria` do not invalidate movement queries; (c) `AD-19` omits `localCompra <= 100`, `dataInicio` required on variable entries, `@Digits(7, 2)`, and `404` for nonexistent FK; (d) `AD-5`/`AD-6` mark planned Epic 10 extensions (`monthStore.reset()`, `httpDataClient`) under `[ADOPTED]`. |
| 6 | Covers all Epic 10 capabilities (`FR65`, `UX-DR20`) without weakening or contradicting inherited invariants (`C-1`–`C-3`, `AD-1`–`AD-16`) | **PASS** | `FR65` and `UX-DR20` (all 7 routes, `/login` entry, `/demonstracao` redirect, unauthenticated-only access, `DemoBanner`, `DemoRestoreModal`, `M0` seed composition, `F5` reset, `ON DELETE RESTRICT` count, zero `/api` business traffic, zero storage/cookies) are fully mapped. `C-1`–`C-3`, `AD-1`–`AD-4`, `AD-7`–`AD-16` remain intact without weakening; `AD-5` and `AD-6` extensions preserve their core invariants. |
| 7 | Every structural dimension owned by this altitude is covered (including operational/environmental envelope, Vercel `.dev` rewrite/SPA fallback interaction with `/demonstracao/*`, CI/CD) | **PASS_WITH_FIXES** | Operational envelope table covers local dev, fast/integration tests, E2E, landing, and prod, **but** lacks the binding Vercel `.dev` rewrite/SPA-fallback ordering & exclusion rule for `/demonstracao/*` vs `/api/*`, `/login/oauth2/code/*`, and static assets (unlike `AD-15` for landing), omits explicit `/demonstracao/*` mention in `AD-9` Nginx SPA fallback, and omits CI PR Gate alignment (`Desktop Chromium 1280x800` + `Mobile WebKit 390x844`, `P0`/`P1`) for the 2–3 Epic 10 Playwright smoke tests in `AD-21`. |
| 8 | Mermaid diagrams are valid syntax and free of template comments or placeholders | **PASS_WITH_FIXES** | All 5 Mermaid blocks parse cleanly as valid Mermaid v10+ `flowchart` syntax with zero template comments or placeholders (`TODO`/`TBD`/`FIXME`). However, **Mermaid #3** (`ARCHITECTURE-SPINE.md:160–172`) misattributes *"Redirect imediato de `/demonstracao/*` e 404 demo para `/`" * to `ProtectedRoute` instead of `DemoRouteGuard` (contradicting `AD-18`), and omits the unauthenticated `/login` branch. |

---

## Findings Tiered by Severity

### HIGH Findings

#### H-1 — Missing Operational Contract for Vercel `.dev` Rewrites & SPA Fallback on `/demonstracao/*`
- **Checklist criteria:** #7 (Operational/Hosting Envelope), #3 (Deferred Divergence), #1 (Epic 10 ↔ 11 ↔ 13 Interface)
- **Location:** `ARCHITECTURE-SPINE.md` L272 (`Envelope Operacional`), L345 (`Deferred` — Épico 13), L105 (`AD-9`), L258 (Mermaid #4)
- **Evidence:**
  - `aureus-frontend-web/` currently has **no `vercel.json`** in the repository.
  - `Envelope Operacional` (L272) states `Vercel (App .dev dist/ servindo / e /demonstracao/* + rewrites /api/* e /login/oauth2/code/*)`, while `Deferred` (L345) only lists `rewrites de produção na Vercel (/api/* e /login/oauth2/code/*)`.
  - On Vercel static hosting for a Vite SPA, direct navigation from the Landing Page CTA (`https://aureus.guilhermepagio.dev/demonstracao`, `AD-15`) or pressing `F5` on `/demonstracao/despesas-variaveis` (`AD-19`, `UX-DR20`) returns **HTTP 404** unless an explicit SPA fallback rewrite to `/index.html` is configured.
  - Conversely, an unguarded catch-all rewrite `/(.*) -> /index.html` would intercept `/api/v1/auth/me` (returning `200 text/html` instead of `401` JSON), hijack `/login/oauth2/code/*` (breaking Google OAuth2 callback while `/login` remains an SPA route), or return `200 text/html` for missing static assets under `/assets/*` (the exact class of bug already prevented in `AD-15` for the landing page).
  - Similarly, `AD-9` (L105) and Mermaid #4 (L258) describe the E2E Nginx SPA fallback as `fallback SPA incluindo /login para index.html` without explicitly naming `/demonstracao` and `/demonstracao/*`.
- **Concrete Fix:**
  1. Pin the `.dev` SPA-fallback / rewrite precedence invariant in `Envelope Operacional` and `Deferred` (Épico 13) — or in `AD-17` — stating that `aureus-frontend-web/vercel.json` (delivered/finalized in Epic 13) MUST order: (a) proxy rewrites `/api/:path*` and `/login/oauth2/code/:path*` → KVM1 backend; (b) direct static asset delivery excluding `/assets/*` and file extensions (e.g., `^/((?!api/|login/oauth2/code/|assets/|.*\\.[a-zA-Z0-9]+$).*)$` → `/index.html`); ensuring `/demonstracao`, `/demonstracao/*`, and `/login` resolve to `/index.html` with HTTP `200` on direct entry and `F5`, while `/api/*` and `/login/oauth2/code/*` never fall back to HTML.
  2. Note in `AD-9` / `AD-17` that the E2E Nginx `try_files $uri $uri/ /index.html` fallback covers `/demonstracao` and `/demonstracao/*` alongside `/login`.

---

#### H-2 — `AD-20`'s Prescribed `roundHalfUp` Formula Fails IEEE-754 Parity with Java `BigDecimal.HALF_UP`
- **Checklist criteria:** #2 (Rule Enforceability & `Prevents`), #6 (`FR65` Math Parity)
- **Location:** `ARCHITECTURE-SPINE.md` L202–L203 (`AD-20`)
- **Evidence:**
  - `AD-20` `Prevents` targets *"Deriva de ponto flutuante IEEE-754 (`0.1 + 0.2`) ou divergência de arredondamento negativo (`Math.round(-0.5)` vs Java `RoundingMode.HALF_UP`)"*.
  - Yet `AD-20` `Rule` specifies: `roundHalfUp(value, scale)` = `sign(x) * Math.floor(Math.abs(x) * 10^scale + 0.5) / 10^scale`.
  - Executed in Node.js (the project's actual runtime):
    - `1.005 * 100 === 100.49999999999999` → `Math.floor(100.99999999999999) / 100 === 1.00` (Java `BigDecimal.HALF_UP`: **`1.01`**).
    - `35.855 * 100 === 3585.4999999999995` → **`35.85`** (Java `BigDecimal.HALF_UP`: **`35.86`**).
    - `0.145 * 100 === 14.499999999999998` → **`0.14`** (Java `BigDecimal.HALF_UP`: **`0.15`**).
    - Concretely in `ConsolidacaoService.calcularPercentual(1005, 100000)`: Java returns `1.01`, whereas `AD-20`'s formula on `(1005 * 100) / 100000` returns **`1.00`**.
    - Furthermore, `Math.sign(-0) * ...` produces `-0` (`Object.is(roundHalfUp(-0, 2), -0) === true`).
- **Concrete Fix:**
  1. Replace the float multiplication formula in `AD-20` with **exact integer / `BigInt` rational `HALF_UP` arithmetic** over centavos inteiros:
     - Monetary additions/subtractions/multiplications by integer `quantidadeParcelas` stay exact in integer cents (no float rounding needed at all; only convert `cents / 100` on DTO serialization, normalizing `-0` to `0`).
     - Any division requiring `HALF_UP` (such as `calcularPercentual(valorCents, totalCents)` at scale 2) computes exact integer rational rounding via `BigInt`: `scaled = (2n * absNum * 10n**scale + absDen) / (2n * absDen)` with sign applied and `-0` normalized to `0`.
  2. Add a half-way decimal boundary case (e.g., `1005 / 100000 = 1.01%` and negative `-0.005` / `-0` normalization) to `GC-2` / `GC-4`.

---

#### H-3 — `AD-18` Session, `monthStore`, `401` Handler & Layout-Route Gaps
- **Checklist criteria:** #1 (Divergence Points), #2 (Enforceability), #5 (Brownfield Alignment)
- **Location:** `ARCHITECTURE-SPINE.md` L191 (`AD-18`), L185 (`AD-17`)
- **Brownfield evidence:**
  - `aureus-frontend-web/src/components/Header/Header.tsx` L34–L38: `handleLogout()` calls `queryClient.cancelQueries()`, `queryClient.clear()`, `logout()`, `navigate('/login')`, **without resetting `monthStore`**.
  - `aureus-frontend-web/src/store/monthStore.ts` L11–L12: `currentMonth` is computed **once at module import time** (`const currentMonth = ...`).
  - `aureus-frontend-web/src/App.tsx` L110–L120: all `<Route>` declarations are **flat**, not nested layout routes with `<Outlet />`.
  - `aureus-frontend-web/src/App.test.tsx` L95, L114, L155, L191, L224: tests mount `<App />` inside `<MemoryRouter>`, where `window.location.pathname` stays `'/'` regardless of `MemoryRouter`'s `location.pathname`.
- **Four concrete failure modes in current `AD-18` wording:**
  1. **Stale `monthStore` on entering Demo Mode after authenticated logout without `F5`:** `AD-18` states *"Toda nova entrada via 'Testar sem login' sem `F5` monta um `DemoScope` limpo em `M0`"*, yet only calls `monthStore.reset()` on *exiting* `/demonstracao/*`. If an authenticated user navigates to `2028-01` with `"Ver Todos"` active, clicks `"Sair"`, and clicks `"Testar sem login"` without `F5`, `DemoScope` seeds at `M0` while `monthStore` remains at `2028-01` + `isGlobalFilterActive: true` (hiding the `M0` scenario and payoff jump).
  2. **Authenticated redirect `/demonstracao` → `/` wiping user's `monthStore`:** If `wasInDemo && !isInDemo` tracks `location.pathname` globally without checking whether `DemoScope` actually mounted (i.e., `!isAuthenticated`), an authenticated user hitting `/demonstracao` and getting redirected immediately to `/` by `DemoRouteGuard` would erroneously trigger `monthStore.reset()`, wiping their active month and `"Ver Todos"` filter.
  3. **Unsafe `startsWith('/demonstracao')` prefix check & `window.location` trap:** `AD-18` says *"ignora explicitamente execuções quando o pathname ativo começa com `/demonstracao`"*. A literal `pathname.startsWith('/demonstracao')` matches `/demonstracao-fake` (which React Router v7 routes to `<Route path="*">` → `ProtectedRoute`, NOT `DemoRouteGuard`), suppressing the global `401` handler on an authenticated route. Additionally, reading `window.location.pathname` instead of a ref synced to React Router's `useLocation().pathname` diverges under `MemoryRouter` tests.
  4. **Unstated `<Outlet />` layout route contract:** Without explicitly stating that `<Route path="/demonstracao" element={<DemoRouteGuard><DemoScope /></DemoRouteGuard>}>` wraps child routes via `<Outlet />`, mimicking `App.tsx`'s current flat `<Route>` pattern would remount `DemoScope` on every tab change and lose in-memory edits.
- **Concrete Fix:** Update `AD-18` to:
  1. Mandate synchronized `baseMonth = getCurrentMonth()` initialization on `DemoScope` mount calling `useMonthStore.getState().reset(baseMonth)` (with `monthStore.reset(baseMonth?: string)` computing `getCurrentMonth()` dynamically rather than using the module-load constant).
  2. Restrict `wasInDemo && !isInDemo` cleanup strictly to sessions where `DemoScope` actually mounted (never on an authenticated redirect from `DemoRouteGuard`).
  3. Define a single segment-safe predicate `isDemoPath(pathname) := pathname === '/demonstracao' || pathname.startsWith('/demonstracao/')`, and have the global `401` handler read React Router's active pathname via ref (from `useLocation()`), not `window.location.pathname`.
  4. Explicitly state that `/demonstracao` is a parent layout route rendering `<Outlet />` inside `DemoScope` so `DemoEngine` and `demoQueryClient` survive tab navigation within `/demonstracao/*`.

---

#### H-4 — `AD-17` Assumes Non-Existent Brownfield Auto-Return in `ContasPage`/`CategoriasPage` & Uses Unsafe Prefix Validation
- **Checklist criteria:** #5 (Brownfield Ratification), #2 (Enforceability), #1 (Divergence Points)
- **Location:** `ARCHITECTURE-SPINE.md` L185 (`AD-17`)
- **Brownfield evidence:**
  - `aureus-frontend-web/src/components/RequiresDependencies.tsx` L56, L82, L92 passes `state={{ from: location.pathname + location.search + location.hash }}`.
  - **However**, `aureus-frontend-web/src/pages/Contas/ContasPage.tsx`, `CategoriasPage.tsx`, `ContaFormModal.tsx`, and `CategoriaFormModal.tsx` **do not import `useLocation`/`useNavigate` and do not implement automatic return** — and neither does `_bmad-output/specs/spec-epico-8/SPEC.md` or `stories.yaml`.
  - Furthermore, `aureus-frontend-web/src/pages/Contas/ContasPage.test.tsx` (L48, L61, L73, L87, L99, L109, L119, L133, L148) renders `<ContasPage />` **without `<MemoryRouter>`**; adding router hooks to `ContasPage` requires updating those tests.
  - Second, `AD-17`'s rule *"validando `location.state.from` estritamente dentro do prefixo do modo ativo, com fallback para `homePath`"* fails for `mode === 'auth'` where `routePrefix === ''`: every string (including `/demonstracao/consolidacao`, `/login`, or protocol-relative `//evil.com`) starts with `''`!
  - Third, unlike `AD-18` (which explicitly specifies default `httpDataClient` on `DataClient` Context for unit-test compatibility), `AD-17` does not specify that `AppModeContext` defaults to `mode: 'auth'` (`routePrefix: ''`, `homePath: '/'`), which is required so existing unit tests (`Header.test.tsx`, `apiEndpoints.hooks.test.ts`, etc.) continue passing without wrapping in an extra provider.
- **Concrete Fix:** Update `AD-17` to:
  1. Explicitly state that Story 10.1 **introduces** consumption of `location.state.from` upon creation in `ContasPage`/`CategoriasPage` (updating `ContasPage.test.tsx` to wrap in `MemoryRouter`), rather than implying it already exists in brownfield.
  2. Replace prefix checking with a canonical route-table helper `resolveSafeReturnPath(from, mode)` that requires single leading `/` (rejecting `//`), excludes `/login`, and accepts only paths whose pathname belongs to the canonical route table for `mode` (fallback `homePath`).
  3. Explicitly declare the default value of `AppModeContext` (`mode: 'auth'`, `routePrefix: ''`, `homePath: '/'`) for backwards compatibility with existing unit tests.

---

#### H-5 — `AD-21` Playwright Smoke Contract Conflicts with Epic 9's `network-error-monitor` & Leaves PR Gate Slice Unspecified
- **Checklist criteria:** #1 (Epic 9 & 12 Interface), #7 (CI/CD Envelope), #6 (`AD-8`–`AD-11` Consistency)
- **Location:** `ARCHITECTURE-SPINE.md` L209 (`AD-21`)
- **Evidence:**
  - `AD-21` requires the 2–3 Epic 10 Playwright smoke tests to run over `aureus-e2e/support/merged-fixtures.ts` (`AD-8`–`AD-11`).
  - Per `_bmad-output/specs/spec-epico-9/SPEC.md` (`CAP-3`) and `_bmad-output/test-artifacts/test-design-epic-9.md` (L123, L271–L272), `merged-fixtures.ts` activates `@seontechnologies/playwright-utils`'s `network-error-monitor` **on every test by default**, failing any test that encounters a `4xx`/`5xx` response unless annotated with `annotation: [{ type: 'skipNetworkMonitoring' }]`.
  - Verified in `aureus-backend-api/.../controller/AuthController.java` L36–L41: for an anonymous visitor loading `/demonstracao` (and again on `F5` reload), `GET /api/v1/auth/me` returns **HTTP `401`**. Therefore, the anonymous smoke test will automatically fail under `network-error-monitor` unless explicitly handled.
  - Additionally, `SPEC-epico-9` / `test-design-epic-9.md` splits Playwright execution into **PR Gate** (`P0` + `P1` on `Desktop Chromium 1280x800` + `Mobile WebKit 390x844`) vs **local full multi-resolution** (adding `360x800` Chromium). `AD-21` lists `desktop 1280x800 e mobile 390x844/360x800` without stating whether Epic 10's 2–3 smoke tests carry `P0`/`P1` tags to execute in Epic 12's CI PR Gate (`Desktop Chromium` + `Mobile WebKit`) or only locally.
- **Concrete Fix:** Update `AD-21` to:
  1. Specify that anonymous `/demonstracao/*` Playwright smoke scenarios MUST carry `annotation: [{ type: 'skipNetworkMonitoring' }]` (solely for the expected bootstrap `GET /api/v1/auth/me` → `401`) paired with an explicit network listener asserting that NO `/api/v1/**` business calls occur and NO unexpected `4xx`/`5xx` responses occur.
  2. Align the 2–3 Epic 10 smoke scenarios explicitly with Epic 9/12's CI matrix: tagged `P0`/`P1` so they run in Epic 12's PR Gate on `Desktop Chromium (1280x800)` and `Mobile WebKit (390x844)`, with `360x800` Chromium covered in local full execution.

---

### MEDIUM Findings

#### M-1 — `AD-19` Claims Immediate Propagation of Edited Conta/Categoria Names, but Brownfield Hooks Only Invalidate `['contas'|'categorias']` and `['consolidacao']`
- **Checklist criteria:** #5 (Brownfield Alignment), #2 (Enforceability)
- **Location:** `ARCHITECTURE-SPINE.md` L197 (`AD-19`)
- **Evidence:**
  - `AD-19` states: *"As 4 coleções de movimentação são armazenadas normalizadas por `contaId` e `categoriaId`, hidratando os objetos `conta`/`categoria` atualizados e retornando clones novos a cada leitura (de modo que editar a descrição de uma Conta ou Categoria reflete imediatamente nas listagens e na Consolidação)."*
  - Verified in `aureus-frontend-web/src/hooks/useContas.ts` (L60–L72) and `useCategorias.ts` (L60–L72): `useUpdateConta` and `useUpdateCategoria` only invalidate `['contas']`/`['categorias']` and `['consolidacao']`. They do **not** invalidate `['despesas-fixas']`, `['despesas-variaveis']`, `['receitas-fixas']`, or `['receitas-variaveis']`.
  - Without invalidating the 4 movement query keys, TanStack Query serves the cached pre-edit hydrated objects first when revisiting movement pages (stale-while-revalidate flash or stale cache reads in tests).
- **Concrete Fix:** Add to `AD-19` (or `AD-18`) that `useUpdateConta` and `useUpdateCategoria` also invalidate `['despesas-fixas']`, `['despesas-variaveis']`, `['receitas-fixas']`, and `['receitas-variaveis']` (verified safe against `apiEndpoints.hooks.test.ts`, which only mounts `useContas`/`useCategorias` during those CRUD assertions).

---

#### M-2 — Storage Prohibition Gaps in `AD-21` (`caches` + `window.*`/`globalThis.*`) and Minor DTO Validation Parity Omissions in `AD-19`
- **Checklist criteria:** #2 (Enforceability), #5 (Brownfield Alignment)
- **Location:** `ARCHITECTURE-SPINE.md` L197 (`AD-19`), L209 (`AD-21`)
- **Evidence:**
  - `AD-19` prohibits `localStorage`, `sessionStorage`, `IndexedDB`, **Cache API** (`caches`), and `document.cookie`.
  - `AD-21` configures Oxlint `no-restricted-globals` only for `localStorage`, `sessionStorage`, `indexedDB` (**omitting `caches`**), and limits the static scan in `src/demo/**` to `document.cookie`. Because ESLint/Oxlint `no-restricted-globals` only flags unqualified globals (not `window.localStorage`, `globalThis.sessionStorage`, `window.indexedDB`, `window.caches`), a qualified call would bypass `no-restricted-globals` undetected!
  - In `AD-19`, the listed DTO validations omit:
    - `localCompra` max `100` chars (`DespesaVariavelRequestDTO.java:18`);
    - `dataInicio` required (`@NotNull`) on variable entries (`DespesaVariavelRequestDTO.java:36`, `ReceitaVariavelRequestDTO.java:31`);
    - 2-decimal precision (`@Digits(integer = 7, fraction = 2)`);
    - HTTP status for nonexistent `conta.id` / `categoria.id`: backend services (`DespesaFixaService.java:46,61`, `DespesaVariavelService.java:46,61`, etc.) throw `ResourceNotFoundException` (**`404`**), not `400`.
  - Also note for TypeScript clarity: `DespesaFixa`/`DespesaFixaInput` (`useDespesasFixas.ts`) and `ReceitaFixa`/`ReceitaFixaInput` (`useReceitasFixas.ts`) do not currently type `dataInicio?: string | null` (unlike `DespesaFixaResponseDTO.java:16`).
- **Concrete Fix:**
  1. In `AD-21`, add `caches` to Oxlint `no-restricted-globals` (via `overrides` for `src/demo/**` in `.oxlintrc.json`) AND expand the Vitest static check over `src/demo/**` (or Oxlint `no-restricted-properties`) to forbid `localStorage`, `sessionStorage`, `indexedDB`, `caches`, and `document.cookie` regardless of `window.`/`globalThis.` prefix.
  2. In `AD-19`, add `localCompra <= 100`, `dataInicio` required on variable entries, 2-decimal precision, and specify `ApiError(404)` for nonexistent `conta.id` / `categoria.id` references.

---

#### M-3 — Mermaid #3 Misattributes Redirect Responsibility + Minor Story 10.1/10.2 & `[ADOPTED]` Polish
- **Checklist criteria:** #8 (Mermaid Diagrams), #1 (Story 10.1/10.2 & Epic 8 Interface), #5 (Brownfield Accuracy)
- **Location:** `ARCHITECTURE-SPINE.md` L160–L172 (Mermaid #3), L79–L87 (`AD-5`, `AD-6`), L185 (`AD-17`), L328–L329 (`Capability Map`)
- **Evidence:**
  1. **Mermaid #3 (L164–L165):** Places `Redirect imediato de /demonstracao/* e 404 demo para /` inside the `AUTH["ProtectedRoute ..."]` node, contradicting `AD-18` (which assigns that redirect to `DemoRouteGuard`), and omits the unauthenticated `/login` branch (`ProtectedRoute` → `/login` → `"Testar sem login"` → `DemoRouteGuard`). Syntax of all 5 Mermaid blocks is valid Mermaid v10+ with zero template comments or placeholders (note: `<br/>` in Mermaid #3 & #4 relies on default `htmlLabels: true`).
  2. **Story 10.1 vs 10.2 `DemoRestoreModal` boundary:** `AD-17` (Binds `Story 10.1`) lists `DemoRestoreModal` under demo shell components, while `AD-19` and `Capability Map` (L329) assign `DemoRestoreModal` to `Story 10.2`. If Story 10.1 renders `DemoBanner` with `"Restaurar exemplo"` before Story 10.2 wires `DemoRestoreModal` + engine reset, the handoff contract needs to be explicit (e.g., `DemoScope` exposes `resetDemo()` callback on context in Story 10.1, or `DemoRestoreModal` shell lives in 10.1 and full engine/seed reset closes in 10.2).
  3. **`[ADOPTED]` scope in `AD-5` and `AD-6`:** Both rules open with `[ADOPTED]`, yet now embed planned Epic 10 changes (`monthStore.reset()`, `httpDataClient` / `demoDataClient` Context) that do not yet exist in `aureus-frontend-web/src/`.
  4. **Epic 8 → Epic 10 `<Toaster>` placement delta:** `App.tsx` (L97) has `<Toaster position="top-right" ... />` and `SPEC-epico-8` (`2026-12-02`) kept it there, whereas `DESIGN.md` (`2026-12-15`, L381) moved `Toast` to bottom-right / above `Bottom Navigation` specifically so it never occludes `DemoBanner`. `AD-17`'s `AppShell` rule omits noting a single global `<Toaster>` in `App.tsx` (never duplicated inside `DemoScope`) positioned off the top chrome per `DESIGN.md`.
- **Concrete Fix:**
  1. Update Mermaid #3 to route `isAuthenticated = true` on `/demonstracao/*` through `DemoRouteGuard` → redirect to `/`, and include the `/login` path for unauthenticated users.
  2. Clarify the `DemoBanner` / `DemoRestoreModal` / `resetDemo` handoff between Story 10.1 and Story 10.2.
  3. Distinguish adopted baseline vs Epic 10 additions in `AD-5`/`AD-6` (e.g., `... [ADOPTED]; no Épico 10 estendido com ...`).
  4. Mention single global `<Toaster>` in `App.tsx` (outside `DemoScope`, positioned per `DESIGN.md` below the top chrome) in `AD-17`.

---

## Consistency Verification Summary (`AD-1`–`AD-16`, `C-1`–`C-3`, `.memlog.md`)

- **`C-1`–`C-3`:** Fully preserved; `aureus-backend-api/` (`application.yaml`, `Dockerfile`, Java domain/services, Flyway) remains 100% untouched by Epic 10.
- **`AD-1`–`AD-4` & `AD-7`:** Fully preserved; `/api/v1` REST contract, backend modular monolith, `@TenantId` multi-tenancy, Flyway, `AUREUS_SESSION` `HttpOnly` cookie, and CSRF double-submit remain intact.
- **`AD-5` & `AD-6`:** Core invariants preserved (no parallel Zustand store for demo domain data; all authenticated HTTP traffic remains exclusively through `apiClient` + TanStack Query). Only minor wording polish needed on `[ADOPTED]` vs Epic 10 additions (M-3).
- **`AD-8`–`AD-11`:** Preserved; Playwright stays isolated in `aureus-e2e/` outside `run-unit-tests.sh`, reusing `merged-fixtures.ts` and `tenantAuth`. Needs `AD-21` alignment for `network-error-monitor` on anonymous `401 /api/v1/auth/me` and PR Gate matrix (H-5), plus explicit `/demonstracao/*` note on `AD-9` SPA fallback (H-1).
- **`AD-12`–`AD-16`:** Preserved; `aureus-landing-page/` remains decoupled and points its CTA directly to `https://aureus.guilhermepagio.dev/demonstracao` (reinforcing the urgency of H-1 for Vercel `.dev` SPA fallback!). Independent SemVer governance (`AD-16`) unaffected.
- **`.memlog.md`:** Fully aligned with user decisions (Options 1-A, 2-A, 3-A), version check (`2026-12-20`), and `AD-5`/`AD-6`/`AD-17`–`AD-21`.
