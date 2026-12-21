# Version & Brownfield Reality Review — Architecture Spine (Epic 10 Gate)

- **Target reviewed:** `_bmad-output/planning-artifacts/architecture/architecture-projeto-aureus-docs-2026-08-14/ARCHITECTURE-SPINE.md` (updated `2026-12-20`; Epic 10 scope: `AD-5`, `AD-6`, `AD-17`–`AD-21`, `Stack`, `Structural Seed`, `Capability → Architecture Map`)
- **Reviewer role:** Version & Brownfield Reality Reviewer (BMad Architecture Reviewer Gate)
- **Overall Verdict:** **`PASS_WITH_FIXES`** *(Core architecture — `AppModeContext` + `DataClient` Context + nested `QueryClientProvider` + integer-cents in-memory `DemoEngine` — is sound and verified against all installed library versions, but **1 CRITICAL** and **3 HIGH** factual/contract/tooling defects must be corrected in `AD-17`–`AD-21` before finalizing the spine.)*

---

## Executive Verification Matrix

| Area Verified | Status | Evidence Summary |
| --- | --- | --- |
| **1. Stack versions (`pom.xml`, `package.json`, `node_modules`)** | **PASS (minor note)** | All 18 backend & frontend web versions in `Stack` match `aureus-backend-api/pom.xml` and `aureus-frontend-web/package.json` (verified installed: React `19.2.8`, React Router `7.18.2`, TanStack Query `5.101.4`, Zustand `5.0.15`, Vite `8.2.1`, Vitest `4.1.11`, jsdom `29.1.1`, Oxlint `1.78.0`, TypeScript `6.0.3`, Tailwind `4.3.3`). `tsconfig.app.json` enforces `erasableSyntaxOnly: true` & `verbatimModuleSyntax: true`. |
| **2. Oxlint `^1.75.0` (`1.78.0`) rules & `overrides`** | **NEEDS FIX (HIGH)** | `overrides` (`files: ["src/demo/**"]`) and `no-restricted-globals` work with current `plugins`, **but** `no-restricted-globals` misses `window.*`/`globalThis.*` member access, `AD-21` omits `caches`, `no-restricted-properties` is supported natively (including `document.cookie`), and `src/demo/**` collides with `src/demo/**/*.test.{ts,tsx}`. |
| **3. React 19 / Router 7 / TanStack Query 5 / Zustand 5 / Vitest 4 + jsdom 29 APIs** | **NEEDS FIX (HIGH)** | Nested `<QueryClientProvider>` & `<QueryErrorResetBoundary>` verified in `node_modules` (safe with `QueryClient.#mountCount` under `<StrictMode>`). **Critical test trap found:** in `jsdom@29.1.1` + `vitest@4.1.11`, `vi.spyOn(localStorage, 'setItem')` silently records **`0` calls** (false green!) and inserts a `"setItem"` storage key; only `vi.spyOn(Storage.prototype, ...)` works. |
| **4. Backend Java Math & DTO Contracts (`AD-19`, `AD-20`)** | **NEEDS FIX (HIGH)** | Window boundaries, SQL history formulas, ordering, and `SEM_CONTA_ID`/`SEM_CATEGORIA_ID` match `ConsolidacaoService.java` and repositories. **However**, `AD-20`'s prescribed `roundHalfUp` float formula fails Java `BigDecimal HALF_UP` parity on classic decimal halves (`1.005`, `35.855`, `1.255`, `0.145`, `10.05/1000 = 1.005%`) and produces `-0`; `AD-19` omits several `*RequestDTO` rules (`localCompra` max 100, `dataInicio` `@NotNull` on variables, `@Digits(7, 2)`, `404` on missing FK). |
| **5. Frontend Brownfield Reality (`src/components`, `src/hooks`, `src/pages`, `src/store`)** | **NEEDS FIX (HIGH)** | `App.tsx`, `apiClient.ts`, `Navigation.tsx`, `Header.tsx`, `RequiresDependencies.tsx`, `Login.tsx`, `DeleteConfirmModal.tsx`, `BlocoCategorias.tsx`, `BlocoResumo.tsx`, and all 8 hooks match most claims, **except**: (a) `ContasPage`/`CategoriasPage` do **not** implement `location.state.from` auto-return yet; (b) `useUpdateConta`/`useUpdateCategoria` do **not** invalidate the 4 movement query keys; (c) `DespesaFixa`/`ReceitaFixa` TS interfaces omit `dataInicio`, and real backend `PUT` wipes `dataInicio` to `null`; (d) `AD-18`'s `401` path check has a prefix-boundary & `<MemoryRouter>` trap; (e) `AD-5`/`AD-6` are marked `[ADOPTED]` while containing unimplemented Epic 10 deltas. |
| **6. `aureus-e2e/` Epic 9 Alignment (`AD-8`–`AD-11`, `AD-21`)** | **NEEDS FIX (CRITICAL)** | `merged-fixtures.ts` activates `network-error-monitor` by default (`test-design-epic-9.md`, `SPEC-epico-9`), which will **fail** anonymous demo smoke tests on the guaranteed HTTP `401` from `GET /api/v1/auth/me` (on initial entry and `F5`), and `CsrfCookieFilter` emits `XSRF-TOKEN` on that `401`. |

---

## Tiered Findings

### [CRITICAL] F-1 — `AD-21` Conflicts with Epic 9's `network-error-monitor` on Anonymous `GET /api/v1/auth/me` HTTP `401` (and `CsrfCookieFilter` `XSRF-TOKEN` Cookie)

- **Affected decision:** `AD-21` (referencing `AD-8`–`AD-11`, `merged-fixtures.ts`)
- **Verified evidence:**
  - `aureus-frontend-web/src/App.tsx:60-85` and `AD-18`/`AD-19`: On initial mount **and** on every `F5` reload, `App.tsx` calls `GET /api/v1/auth/me` (`skipUnauthorizedHandler: true`).
  - `aureus-backend-api/src/main/java/com/guilhermepagio/aureus/backend/controller/AuthController.java:37-43` and `SecurityConfig.java:48,60`: An anonymous visitor without `AUREUS_SESSION` receives **HTTP `401 Unauthorized`** from `GET /api/v1/auth/me`, and `CsrfCookieFilter` (`CsrfCookieFilter.java:20-24`) executes on that request, setting the `XSRF-TOKEN` cookie in the browser.
  - `_bmad-output/test-artifacts/test-design-epic-9.md:254-255` and `_bmad-output/specs/spec-epico-9/SPEC.md:33,53`: `aureus-e2e/support/merged-fixtures.ts` enables `@seontechnologies/playwright-utils` `network-error-monitor` **by default on all specs**, failing tests on **any** `>= 400` response unless `{ annotation: [{ type: 'skipNetworkMonitoring' }] }` is set; additionally, Epic 9 prohibits `page.route` over application endpoints.
  - `AD-21` requires anonymous demo smoke scenarios using `merged-fixtures.ts` (including `F5` reload) "com monitoramento de rede provando zero chamadas `/api/v1/*` de negócio", without accounting for the guaranteed `401` on `GET /api/v1/auth/me`.
- **Impact:** Running the anonymous demo smoke spec with `merged-fixtures.ts` will fail immediately inside `network-error-monitor` on both entry and `F5`. Conversely, naively adding `skipNetworkMonitoring` without a compensating network observer silently drops detection of unexpected `4xx`/`5xx` errors; and naively asserting `cookies.length === 0` in Playwright fails because Spring's `CsrfCookieFilter` emits `XSRF-TOKEN` on `GET /api/v1/auth/me`.
- **Concrete fix in `AD-21`:**
  1. Explicitly state that anonymous demo Playwright specs in `aureus-e2e/` annotate `{ annotation: [{ type: 'skipNetworkMonitoring' }] }` (or configure `network-error-monitor` exclusion strictly for `GET /api/v1/auth/me` returning `401`), **paired with** a passive `page.on('request')` / `page.on('response')` listener (no `page.route`) asserting that: (a) the **only** `/api/**` request observed during entry, CRUD/consolidação, and `F5` is `GET /api/v1/auth/me` (`401`); (b) zero `/api/v1/*` business requests occur; and (c) zero unexpected `>= 400` responses occur.
  2. Clarify that browser storage checks in Playwright assert `localStorage.length === 0`, `sessionStorage.length === 0`, and absence of `AUREUS_SESSION` or any demo-created cookie (allowing the server-issued `XSRF-TOKEN` from `GET /api/v1/auth/me` via `CsrfCookieFilter`).

---

### [HIGH] F-2 — `AD-20`'s Prescribed `roundHalfUp` Formula Breaks Java `BigDecimal HALF_UP` Parity on IEEE-754 Halves and Returns `-0`

- **Affected decision:** `AD-20`
- **Verified evidence:**
  - `AD-20` commits to: `roundHalfUp(value, scale)` = `sign(x) * Math.floor(Math.abs(x) * 10^scale + 0.5) / 10^scale`, claiming parity with Java `BigDecimal` `RoundingMode.HALF_UP` (`ConsolidacaoService.java:277-285`, `MovimentacaoParcelada.java:21-28`).
  - Empirical execution in Node.js (current runtime) proves IEEE-754 binary float scaling failures:
    - `roundHalfUp(1.005, 2)` → `1` (because `1.005 * 100 === 100.49999999999999`), whereas Java `BigDecimal("1.005").setScale(2, HALF_UP)` → **`1.01`**.
    - `calcularPercentual(10.05, 1000.00)` (exact `1.005%`): float formula yields **`1`**, whereas `ConsolidacaoService.calcularPercentual` yields **`1.01`**.
    - Same parity break on `35.855` (`35.85` vs `35.86`), `1.255` (`1.25` vs `1.26`), `0.145` (`0.14` vs `0.15`), and `-1.005` (`-1` vs `-1.01`).
    - `roundHalfUp(-0.001, 2)` returns **`-0`** (`Object.is(-0, 0) === false`), which fails Vitest `expect(val).toBe(0)`.
  - Additionally, verified in `aureus-frontend-web/src/components/Consolidacao/BlocoCategorias.tsx:96-109` vs `ConsolidacaoService.java:277-285`:
    - `ConsolidacaoService.calcularPercentual` is a static helper (scale 2, `HALF_UP`) **not** invoked by `ConsolidacaoController`; `ConsolidacaoPorCategoriaDTO` returns only `valoresMensais`.
    - `BlocoCategorias.tsx:109` renders UI percentages via `(safeVal / total * 100).toFixed(1).replace('.', ',') + '%'` (1 decimal place, IEEE-754 `toFixed` rounding, checking `total > 0` without `safeVal > 0`). `AD-20` rightly separates `0.00` / `33.33` (pure helper) from `0,0%` / `33,3%` (UI), so golden-case UI assertions should stay aligned with `BlocoCategorias.tsx`.
- **Concrete fix in `AD-20`:**
  1. Replace the float scaling formula with exact integer/`BigInt` `HALF_UP` arithmetic:
     - For `calcularPercentual(valorCents, totalCents)` at scale 2 (`ConsolidacaoService.calcularPercentual` parity): compute with zero floating-point intermediate via `BigInt` (`Number((BigInt(valorCents) * 10_000n * 2n + BigInt(totalCents)) / (2n * BigInt(totalCents))) / 100`, verified exact for `10.05 / 1000.00 = 1.01` and supported by `tsconfig.app.json` `"target": "es2023"`).
     - For general `roundHalfUp(value, scale)`: avoid `Math.abs(x) * 10^scale` float multiplication (use exact decimal string/integer shift or integer-cents rational division `(2n * absNum + den) / (2n * den)`) and normalize `-0` to `0` (`result === 0 ? 0 : result`).
  2. Note explicitly that `BlocoCategorias.tsx` formats UI percentages with 1 decimal place (`toFixed(1)`), while `calcularPercentual` matches `ConsolidacaoService.calcularPercentual` (2 decimals, `HALF_UP`).

---

### [HIGH] F-3 — `AD-21` Storage Isolation Verification Has Two Concrete Tooling Traps (`jsdom@29.1.1` Proxy Spy False-Green & `oxlint@1.78.0` Rule Gaps)

- **Affected decision:** `AD-21` (and `.oxlintrc.json` / Vitest tests)
- **Verified evidence (empirically executed against `aureus-frontend-web/node_modules`):**
  1. **Vitest `4.1.11` + `jsdom 29.1.1` silent false-green trap:**
     - `JSDOM`'s `localStorage` and `sessionStorage` are WebIDL Proxies; `setItem` is NOT an own property (`Object.getOwnPropertyDescriptor(localStorage, 'setItem') === undefined`), whereas `Storage.prototype.setItem` IS writable/configurable.
     - Tested directly with `jsdom@29.1.1` + `@vitest/spy`: calling `vi.spyOn(localStorage, 'setItem')` **inserts a key named `"setItem"` into `localStorage` (`length === 1`)** and records **`0` calls** even when `localStorage.setItem("a", "1")` IS called!
     - By contrast, `vi.spyOn(Storage.prototype, 'setItem')` records **every** `localStorage.setItem` and `sessionStorage.setItem` call (`2` calls in test), and `vi.spyOn(document, 'cookie', 'set')` accurately intercepts `document.cookie = ...` (`1` call).
  2. **Oxlint `1.78.0` (`package.json`: `^1.75.0`) gaps:**
     - Verified empirically: `oxlint@1.78.0` **does** support `no-restricted-globals` and `overrides` with `files: ["src/demo/**"]` even with existing `"plugins": ["react", "typescript", "oxc"]` in `.oxlintrc.json`.
     - **Gap 1:** `no-restricted-globals` only catches bare identifiers (`localStorage.setItem(...)`), completely missing `window.localStorage`, `globalThis.localStorage`, `window.sessionStorage`, `globalThis.sessionStorage`, `window.indexedDB`, `globalThis.indexedDB`, `window.caches`, `globalThis.caches`, and `document.cookie`.
     - **Gap 2:** `AD-19` forbids `Cache API` (`caches`), but `AD-21` omits `caches` from the Oxlint list.
     - **Gap 3:** `oxlint@1.78.0` **natively supports `no-restricted-properties`** (tested and confirmed!), which catches all `window.*` / `globalThis.*` storage properties AND `document.cookie` inside `.oxlintrc.json` without an extra custom script.
     - **Gap 4:** `files: ["src/demo/**"]` also matches `src/demo/**/*.test.{ts,tsx}`, which will cause `npm run lint` to fail if demo unit tests inspect `localStorage.length` or `sessionStorage.length`, unless a subsequent override disables those rules for test files.
- **Concrete fix in `AD-21`:**
  1. Require Vitest storage spies to target `Storage.prototype` (`setItem`, `removeItem`, `clear`) + `vi.spyOn(document, 'cookie', 'set')` + `expect(localStorage.length).toBe(0)` / `expect(sessionStorage.length).toBe(0)`, explicitly warning **against** `vi.spyOn(localStorage, ...)` in `jsdom ^29.1.1`.
  2. Specify `.oxlintrc.json` `overrides` for `src/demo/**` combining:
     - `no-restricted-globals`: `["error", "localStorage", "sessionStorage", "indexedDB", "caches"]`
     - `no-restricted-properties`: blocking `localStorage`, `sessionStorage`, `indexedDB`, `caches` on `window` and `globalThis`, plus `document.cookie`
     - a trailing override for `["src/demo/**/*.test.ts", "src/demo/**/*.test.tsx", "src/demo/**/*.spec.ts", "src/demo/**/*.spec.tsx"]` turning both rules `"off"`.

---

### [HIGH] F-4 — Brownfield Frontend Contract Mismatches in `AD-17` and `AD-19` (`ContasPage`/`CategoriasPage` Auto-Return, Movement Query Invalidation, and `dataInicio` on Fixed Items)

- **Affected decisions:** `AD-17`, `AD-19`
- **Verified evidence:**
  1. **`ContasPage` & `CategoriasPage` do NOT implement automatic return (`location.state.from`) in the current codebase (`AD-17`):**
     - `aureus-frontend-web/src/components/RequiresDependencies.tsx:56,82,92` passes `state={{ from: location.pathname + location.search + location.hash }}` on links to `/contas` and `/categorias`.
     - However, grepping the entire `aureus-frontend-web/src/` confirms that **neither** `ContasPage.tsx`, `ContaFormModal.tsx`, `CategoriasPage.tsx`, **nor** `CategoriaFormModal.tsx` reads `location.state` or navigates back after creation (nor does `spec-epico-8/SPEC.md` add it, even though `EXPERIENCE.md` and `test-design-epic-9.md` `9.2-E2E-001` rely on it).
     - Moreover, `aureus-frontend-web/src/pages/Contas/ContasPage.test.tsx:48-159` renders `<ContasPage />` **without** `<MemoryRouter>`; introducing `useLocation()` / `useNavigate()` inside `ContasPage` will break those tests unless wrapped in `<MemoryRouter>`.
  2. **`useUpdateConta` and `useUpdateCategoria` do NOT invalidate the 4 movement query keys (`AD-19`):**
     - `AD-19` states that normalizing by `contaId`/`categoriaId` makes editing a Conta or Categoria reflect immediately in movement listings and Consolidação.
     - In reality, `aureus-frontend-web/src/hooks/useContas.ts:64-73` (`useUpdateConta`) and `useCategorias.ts:64-73` (`useUpdateCategoria`) only invalidate `['contas']` / `['categorias']` and `['consolidacao']` — **not** `['despesas-fixas']`, `['despesas-variaveis']`, `['receitas-fixas']`, or `['receitas-variaveis']`. Cached movement queries remain non-invalidated (displaying stale labels until background refetch on mount). Adding those 4 invalidations is safe for existing tests (`apiEndpoints.hooks.test.ts:86` counts active refetches only).
  3. **`dataInicio` on Fixed movements: missing TS field & intentional `PUT` divergence from real backend (`AD-19`):**
     - `aureus-frontend-web/src/hooks/useDespesasFixas.ts:12-27` and `useReceitasFixas.ts:12-27` omit `dataInicio?: string | null` from their interfaces (whereas `DespesaFixaResponseDTO.java:15` and `ReceitaFixaResponseDTO.java:15` return `LocalDate dataInicio`).
     - In `aureus-backend-api/src/main/java/com/guilhermepagio/aureus/backend/service/DespesaFixaService.java:109` and `ReceitaFixaService.java:109`, `atualizar()` unconditionally executes `existente.setDataInicio(dto.dataInicio())` — meaning in the real backend, editing via `MovimentacaoFixaFormModal` (which omits `dataInicio`) overwrites `dataInicio` with `null`! Thus `AD-19`'s preservation when `dataInicio === undefined` is a **good intentional safeguard** for the demo seed's `saldoHistoricoPreGrade`, not a mirror of `DespesaFixaService.atualizar`.
- **Concrete fixes:**
  - **`AD-17`:** Clarify that prefix-safe automatic return reading `location.state?.from` in `ContasPage`/`CategoriasPage` (validating single-leading-slash path inside active mode prefix, rejecting protocol-relative `//` or cross-mode paths, with fallback to `homePath`) must be **implemented** (not assumed to exist), updating existing page tests to wrap in `<MemoryRouter>`.
  - **`AD-19`:** (a) Require `useUpdateConta` and `useUpdateCategoria` to also invalidate `['despesas-fixas']`, `['despesas-variaveis']`, `['receitas-fixas']`, and `['receitas-variaveis']`; (b) add optional `dataInicio?: string | null` to `DespesaFixa`/`DespesaFixaInput`/`ReceitaFixa`/`ReceitaFixaInput` and explicitly label `PUT` `dataInicio` preservation when `undefined` as an intentional demo-engine safeguard against `MovimentacaoFixaFormModal` omitting `dataInicio`.

---

### [MEDIUM] F-5 — `AD-18` `401` Handler Path Check (`startsWith('/demonstracao')` & `<MemoryRouter>`), Imperative Exit on OAuth Redirect, and `monthStore.reset()` Dynamic Date

- **Affected decisions:** `AD-5`, `AD-18`, `AD-19`
- **Verified evidence:**
  - `AD-18` says: *"O handler global `401` registrado em `apiClient` ignora explicitamente execuções quando o pathname ativo começa com `/demonstracao`"*.
    1. A literal `pathname.startsWith('/demonstracao')` falsely matches non-demo routes like `/demonstracao-x` (which belong to the authenticated `*` fallback). Must check exact segment boundary: `isDemoPathname(p) = (p === '/demonstracao' || p.startsWith('/demonstracao/'))`.
    2. Checking `window.location.pathname` breaks Vitest `<MemoryRouter>` tests (see `aureus-frontend-web/src/App.test.tsx:97-102`), where `window.location.pathname` stays `'/'` regardless of `initialEntries`. The `401` handler registered in `App.tsx:47-58` must read a `useRef` synced to React Router's `location.pathname`.
  - Clicking `"Entrar com Google"` sets `window.location.href = API_ENDPOINTS.OAUTH2.GOOGLE_LOGIN` (full-page navigation), which does **not** trigger a React Router `wasInDemo && !isInDemo` transition. `DemoScope` must expose an imperative `discardDemoSession()` callback via context invoked synchronously by `DemoBanner` and `Header` right before setting `window.location.href`.
  - `aureus-frontend-web/src/store/monthStore.ts:11-12` computes `const currentMonth = ...` once at module load time and has no `reset()` action yet. `AD-18` invokes `useMonthStore.getState().reset()` (0 args) while `AD-19` invokes `useMonthStore.getState().reset(baseMonth)` (1 arg).
- **Concrete fix in `AD-18` / `AD-5`:**
  - Use `isDemoPathname(pathnameRef.current)` (synced from `useLocation().pathname`, matching `=== '/demonstracao'` or `.startsWith('/demonstracao/')`) inside the `401` handler.
  - Specify `useMonthStore.getState().reset(baseMonth?: string)` computing `baseMonth ?? getCurrentMonth()` dynamically via `new Date()` at call time (never reusing a stale module-load constant).
  - Specify imperative `discardDemoSession()` on `DemoScope` context for `"Entrar com Google"` (and `"Voltar ao login"`).

---

### [MEDIUM] F-6 — `AD-19` / `AD-20` Backend DTO Validation & Response Shape Omissions

- **Affected decisions:** `AD-19`, `AD-20`
- **Verified evidence (checked against all 6 `*RequestDTO.java`, `*ResponseDTO.java`, `*Service.java`, `V1__init.sql`):**
  - `DespesaVariavelRequestDTO.java:20-37` enforces:
    - `localCompra`: `@Size(max = 100)` (omitted from `AD-19`);
    - `dataCompra`: optional `LocalDate` — exists **only** on `DespesaVariavel`, **not** on `ReceitaVariavelRequestDTO.java` / `ReceitaVariavelResponseDTO.java`;
    - `dataInicio`: `@NotNull LocalDate` on both variable DTOs (omitted from `AD-19`);
    - `valor` / `valorParcela`: `@Digits(integer = 7, fraction = 2)` (max 2 decimal places — omitted from `AD-19`) and `descricao`: `@NotBlank` (rejects whitespace-only strings).
  - All 4 movement services (`DespesaFixaService.java:46-75`, `DespesaVariavelService.java:46-75`, `ReceitaFixaService.java:46-75`, `ReceitaVariavelService.java:46-75`) throw `ResourceNotFoundException` (**HTTP `404`**) when `conta.id` or `categoria.id` does not exist — `AD-19` mentions `404` only for `PUT`/`DELETE` target IDs, leaving missing FK status unspecified.
  - `DespesaVariavelResponseDTO.java` and `ReceitaVariavelResponseDTO.java` do **not** serialize `valorTotal` (`getValorTotal()` is `@Transient @JsonIgnore` on `DespesaVariavel.java:118-119` and `ReceitaVariavel.java:108-109`; the UI computes `valorParcela * quantidadeParcelas` in `DespesasVariaveisPage.tsx:167`, `ReceitasVariaveisPage.tsx:157`, and `parcelamentoUtils.ts:7`).
- **Concrete fix in `AD-19` / `AD-20`:**
  - Complete `AD-19`'s DTO checklist: `@NotBlank` on `descricao`, `@Digits(integer = 7, fraction = 2)` on `valor`/`valorParcela`, `localCompra` max `100` + optional `dataCompra` exclusively on `DespesaVariavel` (never on `ReceitaVariavel`), `dataInicio` required on variable items, and `ApiError` `status = 404` when `conta.id`/`categoria.id` does not exist.
  - Clarify in `AD-20` that `valorTotal` is a pure calculation / preview parity contract (`MovimentacaoParcelada.calcularValorTotal()`), not an added field in the `DespesaVariavel`/`ReceitaVariavel` DTO responses.

---

### [LOW] F-7 — `[ADOPTED]` Status Tag Drift on `AD-5`/`AD-6`, `tsconfig` `erasableSyntaxOnly`, and Stack Test Dep Note

- **Affected sections:** `AD-5`, `AD-6`, `Stack`
- **Verified evidence:**
  - `AD-5` (`[ADOPTED]`) now includes `reset()` on `monthStore`, and `AD-6` (`[ADOPTED]`) now includes `httpDataClient` / `demoDataClient` and isolated `QueryClient` — none of which exist yet in `aureus-frontend-web/src/`.
  - `aureus-frontend-web/tsconfig.app.json:15,21` enforces `verbatimModuleSyntax: true` and `erasableSyntaxOnly: true` (TypeScript `~6.0.2`, installed `6.0.3`), disallowing TS `enum`, parameter properties, and `namespace` in new `src/demo/` and `src/routes/` modules.
  - `Stack` lists `jsdom ^29.1.1` only under `aureus-landing-page`, even though `aureus-frontend-web/package.json:27` also pins `jsdom ^29.1.1` (and `AD-21` depends on `jsdom`).
- **Concrete fix:**
  - In `AD-5` and `AD-6`, distinguish the `[ADOPTED]` baseline from the Epic 10 extension (e.g., `[ADOPTED; extensão Épico 10 planejada]`).
  - Optionally list `jsdom ^29.1.1` next to `Vitest ^4.1.11` in `Stack` for `aureus-frontend-web`.

---

## Confirmed Contracts (No Defects Found)

- **All Stack versions match repo manifests:** Java `21`, Spring Boot `4.1.1`, Lombok `1.18.36`, JJWT `0.12.5`, Testcontainers `2.0.5`, React `^19.2.8`, TypeScript `~6.0.2`, Vite `^8.2.0`, Tailwind `^4.3.3`, TanStack Query `^5.101.4`, Zustand `^5.0.15`, React Router DOM `^7.18.2`, React Hot Toast `^2.6.0`, Lucide React `^1.32.0`, Vitest `^4.1.11`, Oxlint `^1.75.0`.
- **Nested TanStack Query v5 providers (`@tanstack/react-query@5.101.4`):** Verified in `QueryClientProvider.js`, `QueryErrorResetBoundary.js`, and `queryClient.js` (`#mountCount` ref-counting). Nesting a dedicated `<QueryClientProvider>` + `<QueryErrorResetBoundary>` inside `DemoScope` is safe under React 19 `<StrictMode>` and cleanly isolates caches/resets.
- **Default Context compatibility with existing Vitest suite:** Verified in `aureus-frontend-web/src/hooks/apiEndpoints.hooks.test.ts:56-62`, `Header.test.tsx`, and `App.test.tsx` — making `httpDataClient` the default value of `DataClientContext` and `'auth'` the default value of `AppModeContext` preserves full compatibility without extra wrappers.
- **Backend consolidation window, history, fallbacks, and ordering (`ConsolidacaoService.java` + 6 Repositories):**
  - 24-month window `[startMonth, startMonth + 23]`, `startDate = startMonth.atDay(1)`, `endDate = endMonth.atEndOfMonth()`.
  - Fixed items: `dataInicio == null` → `0..23`; `dataInicio <= endDate` → `max(0, monthsBetween(startMonth, mesInicio))..23`; history strictly for `dataInicio < startDate` (`valor * monthsBetween(mesInicio, startMonth)`).
  - Variable items: `dataInicio` normalized to day `01`, `dataFim = dataInicio.plusMonths(quantidadeParcelas - 1)`, `quantidadeParcelas > 0`, window intersection `[max(0, ...), min(23, ...)]`; history strictly for `dataInicio < startDate` (`valorParcela * min(quantidadeParcelas, monthsBetween(mesInicio, startMonth))`).
  - Zero-row filtering, synthetic fallbacks `-1` `"Sem Conta"` / `"Sem Categoria"`, accounts in repository order, consolidation categories ascending by `descricao`, and 4 movement listings ascending by `descricao` (`findAllByOrderByDescricaoAsc`) all match 1:1.
- **Seed lengths & integer-cent overflow bounds (`AD-20`):** All 3 seeded Contas (`14`, `17`, `7` chars) and 4 seeded Categorias (`9`, `13`, `5`, `13` chars) satisfy `VARCHAR(20)` / `@Size(max = 20)`; max `999_999_999 * 1200 ≈ 1.2e12 << Number.MAX_SAFE_INTEGER (9.0e15)`.
- **`DeleteConfirmModal` inline `role="alert"` (`AD-19`):** Confirmed already wired in `DeleteConfirmModal.tsx:48-52`, `ContasPage.tsx:117`, and `CategoriasPage.tsx:117` — throwing `ApiError` (`status = 400`) with the link count message renders inline in `role="alert"` without changing backend code.
- **Route/tab inventory (`AD-17`):** All 7 pages, 8 hooks, `Navigation.tsx` 5-tab `FR32` order, `API_ENDPOINTS`, and `index.css` (`--breakpoint-md: 769px` pre-Epic 8) match the real codebase.
