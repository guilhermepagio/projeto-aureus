---
review: adversarial-architecture-gate
target: ../ARCHITECTURE-SPINE.md
date: "2026-12-20"
verdict: FAIL
summary:
  critical: 3
  high: 4
  medium: 1
  low: 0
---

# Adversarial Architecture Review — Aureus V1 (`ARCHITECTURE-SPINE.md`)

**Verdict: `FAIL`** — The macro-architecture of Epic 10 (`DataClient` React Context + isolated `QueryClient`, pure in-memory TypeScript engine with integer cents, single shared `AppShell`, Vitest + surgical Playwright smoke) is fundamentally sound, **but literal compliance with the current rules in `AD-17`–`AD-21` causes 3 CRITICAL runtime/correctness/security failures and 4 HIGH cross-story/cross-epic integration collisions** verified directly against the real codebase and installed dependencies (`@tanstack/react-query@5.101.4`, React `19.2.8`, Node `24`, `aureus-frontend-web/src/`, `aureus-backend-api/src/main/java/`).

All 8 findings below construct concrete pairs of independent builders who **each obey every `AD` to the letter** and still produce broken, leaking, or mutually incompatible code.

---

## Findings Summary

| ID | Severity | Incompatible Pair | Broken AD / Seam | Failure Mode |
| --- | --- | --- | --- | --- |
| **F-1** | **CRITICAL** | Story 10.2 (`DemoRestoreModal`) vs `@tanstack/react-query@5.101.4` & `Modal.tsx` | `AD-19` | `demoQueryClient.clear()` + `invalidateQueries()` orphans mounted observers, freezing current page on pre-restore data; remounting shell via `key` breaks focus return to `"Restaurar exemplo"` |
| **F-2** | **CRITICAL** | Story 10.2 (`roundHalfUp`, `createDemoSeed`) vs `ConsolidacaoService.java` & `DespesasVariaveisPage.tsx` (in `UTC-3`) | `AD-20`, `AD-21` | Prescribed IEEE-754 formula fails Java `HALF_UP` on exact BRL ratios (`2.01/200 = 1.005 → 1.00`, `71.71/200 = 35.855 → 35.85`, `-0`); `new Date("YYYY-MM-DD")` shifts dates -1 month in Brazil (`UTC-3`); day-31 `setMonth` overflows Feb |
| **F-3** | **CRITICAL** | Story 10.1 (`App.tsx` `401` handler & teardown) vs Story 10.1 (`DemoScope`, `Header.tsx`, `<StrictMode>`) | `AD-5`, `AD-17`, `AD-18` | `startsWith('/demonstracao')` bypasses `401` logout on `/demonstracao-*` & breaks `MemoryRouter` tests; logout/`401` leaves stale `monthStore` leaking into `/demonstracao/*`; split ownership of `DemoScope` teardown collides with React 19 `<StrictMode>` |
| **F-4** | **HIGH** | Story 10.1 (`dataClient.ts`, 8 hooks, `AppModeContext`) vs Story 10.2 (`demoDataClient`, `DemoEngine`) & existing Vitest tests | `AD-17`, `AD-18`, `AD-19` | Unpinned `DataClient` signatures; `DespesaFixa`/`ReceitaFixa` TS types lack `dataInicio`; `400` vs `404` mismatch on invalid `conta.id`/`categoria.id`; `AppModeContext` without default crashes existing hook/component tests |
| **F-5** | **HIGH** | Story 10.1 (`useContas.ts`, `useCategorias.ts`) vs Story 10.2 (`DemoEngine` normalization) | `AD-18`, `AD-19` | `useUpdateConta`/`useUpdateCategoria` never invalidate `['despesas-*']`/`['receitas-*']`; renamed Conta/Categoria stays stale in cached/active movement lists |
| **F-6** | **HIGH** | Story 10.1 (`RequiresDependencies`, `ContasPage`/`CategoriasPage`) vs Story 10.2 (`DemoRestoreModal`) & real codebase | `AD-17`, `AD-19` | Automatic return from `location.state.from` does not exist in `ContasPage.tsx`/`CategoriasPage.tsx` yet; naive prefix validation in auth mode (`routePrefix = ''`) allows `//evil.com` & `/demonstracao/*`; reactive `useEffect` return hijacks `"Restaurar exemplo"` on `/demonstracao/contas` and traps Browser Back |
| **F-7** | **HIGH** | Epic 9 (`merged-fixtures.ts`, Nginx) & Epic 13 (`vercel.json`) vs Epic 10 (`AD-17`, `AD-18`, `AD-21`) | `AD-9`, `AD-21`, `Deferred` (Epic 13) | `network-error-monitor` fails anonymous demo Playwright smoke tests on legitimate `401` from `GET /api/v1/auth/me`; Epic 13 Vercel `.dev` rewrites omit SPA catch-all for `/demonstracao/*`, breaking direct links & `F5` with `404` |
| **F-8** | **MEDIUM** | Story 10.2 (`AD-21` Oxlint guard) & Epic 8 (`Toaster` in `App.tsx`) vs `AD-19` & `DESIGN.md` | `AD-17`, `AD-21` | Oxlint `no-restricted-globals` misses `window.localStorage`/`globalThis.*` and `caches` (Cache API); `App.tsx` `<Toaster position="top-right">` overlaps `DemoBanner` unless bottom position from `DESIGN.md` is enforced |

---

## Detailed Adversarial Attack Analysis

### F-1 [CRITICAL] — `DemoRestoreModal` `clear()` + `invalidateQueries()` Orphans Mounted TanStack Query v5 Observers & Focus-Return Race (`AD-19`)

**Incompatible Pair:**
- **Builder A (Story 10.2 — `DemoRestoreModal`)** literally obeys `AD-19` (*"limpa/invalida e recarrega o `demoQueryClient`"*): calls `demoEngine.restore(baseMonth)`, `useMonthStore.getState().reset(baseMonth)`, `demoQueryClient.clear()`, and `await demoQueryClient.invalidateQueries()`.
- **Existing Runtime (`@tanstack/react-query@5.101.4` + `ContasPage.tsx` / `DespesasFixasPage.tsx` / `ConsolidacaoPage.tsx` + `Modal.tsx`)**.

**Evidence & Empirical Verification:**
Inspection of `aureus-frontend-web/node_modules/@tanstack/query-core/build/modern/queryCache.js` (`clear()` → `remove(query)`) and `aureus-frontend-web/node_modules/@tanstack/react-query/build/modern/useBaseQuery.js` shows that `queryClient.clear()` destroys and deletes all `Query` entries from `QueryCache` without notifying mounted `QueryObserver`s to recreate or refetch them. Running a direct reproduction against the installed `@tanstack/react-query@5.101.4`:
1. Mounted observer reads `['contas']` → `[{ id: 1, descricao: 'v1' }]`.
2. Underlying data updates to `'v2'`.
3. `qc.clear(); await qc.invalidateQueries();` runs → `QueryCache` is empty, so `invalidateQueries()` iterates `[]` (zero refetches).
4. `observer.getCurrentResult().data` remains **permanently stuck on `v1`**!
5. By contrast, `await qc.cancelQueries(); await qc.resetQueries();` updates the live observer immediately to `v2`.

In the real app, whenever the visitor confirms `"Restaurar exemplo"` on `/demonstracao/contas`, `/demonstracao/categorias`, `/demonstracao/despesas-fixas`, `/demonstracao/receitas-fixas`, or `/demonstracao/consolidacao` (when `selectedMonth` is already `M0`), the route does not change and `monthStore` does not trigger a re-render — so **the mounted page remains frozen showing the deleted/edited data while the Toast claims `"Cenário de exemplo restaurado."`**!

**Secondary Trap (Focus-Return Destruction + `404` Redirect Conflict):**
- If Builder A tries to fix stale page state (`ConsolidacaoPage` `collapsed` state, `scrollLeft`, `DeleteConfirmModal` mutation error) by putting `key={restoreEpoch}` on `<DemoScope>` or `<AppShell>`, React unmounts and remounts `<DemoBanner>`, destroying the `"Restaurar exemplo"` trigger button DOM node. `Modal.tsx:193-198` checks `document.contains(previousActiveElement.current)` → `false`, dropping focus to `document.body` and violating `AD-19` & `EXPERIENCE.md`.
- Additionally, when confirming `"Restaurar exemplo"` on a `404` subroute (`/demonstracao/inexistente`), `AD-19` mandates returning focus to `"Restaurar exemplo"` AND redirecting to `/demonstracao/consolidacao`, while `EXPERIENCE.md §Accessibility Floor` mandates moving focus to `<h1>` on SPA redirects — two builders implementing those rules independently will race for `document.activeElement`.

**Exact AD Tightening (`AD-19`):**
1. Explicitly **prohibit** `demoQueryClient.clear()` during in-place restore. Pin the exact restore sequence:
   - `const baseMonth = getCurrentMonth();`
   - reset `DemoEngine` to `createDemoSeed(baseMonth)`
   - `useMonthStore.getState().reset(baseMonth)`
   - `await demoQueryClient.cancelQueries()`
   - `demoQueryClient.removeQueries({ type: 'inactive' })`
   - `demoQueryClient.getMutationCache().clear()`
   - `await demoQueryClient.resetQueries()` (forces immediate refetch of all active observers)
2. Increment a `restoreEpoch` state counter passed ONLY to `<ErrorBoundary resetKeys={[location.pathname, restoreEpoch]}>` and an inner content wrapper inside `<main>` (NEVER keying `<DemoScope>`, `<AppShell>`, `<DemoBanner>`, or `<DemoRestoreModal>`), preserving the trigger button DOM node for `Modal.tsx` focus restoration while resetting page-local UI state (`collapsed`, scroll, expanded cards).
3. Pin focus precedence for `DemoRestoreModal`: on valid routes, focus returns to `"Restaurar exemplo"`; on redirect from `404` → `/demonstracao/consolidacao`, explicitly choose one deterministic target (recommended: keep focus on `"Restaurar exemplo"` per `AD-19` and announce navigation via polite live region, suppressing `h1` focus hijack on that transition).

---

### F-2 [CRITICAL] — Broken `roundHalfUp` Formula in `AD-20` (IEEE-754 Drift + `-0`) & Timezone/Rollover Date Bugs (`AD-20`, `AD-21`)

**Incompatible Pair:**
- **Builder A (Story 10.2 — `src/demo/` math & `createDemoSeed`)** implements `AD-20`'s literal formula `sign(x) * Math.floor(Math.abs(x) * 10^scale + 0.5) / 10^scale` and uses `new Date(isoString)` / `Date.prototype.setMonth()`.
- **Backend Reference (`ConsolidacaoService.java:277-285`, `MovimentacaoParcelada.java:21-47`, `DespesaVariavelRepository.java`) + Existing Frontend (`DespesasVariaveisPage.tsx:146,163-168`, `ReceitasVariaveisPage.tsx:153-161`) + Brazilian Browsers (`TZ=America/Sao_Paulo`, `UTC-3`)**.

**Evidence & Empirical Verification (Node 24):**
1. **`AD-20`'s prescribed formula violates Java `BigDecimal.HALF_UP` on exact BRL cent ratios:**
   - Valid BRL inputs `valorCategoria = R$ 2,01` (`201` cents), `totalDespesas = R$ 200,00` (`20000` cents) → exact percentage `201 * 100 / 20000 = 1.005`:
     - Java `ConsolidacaoService.calcularPercentual(new BigDecimal("2.01"), new BigDecimal("200.00"))` = **`1.01`**.
     - `AD-20` formula: `1.005 * 100 === 100.49999999999999` → `Math.floor(100.49999999999999 + 0.5) / 100` = **`1`** (`1.00`)!
   - `R$ 71,71 / R$ 200,00` (`35.855`): Java returns **`35.86`**; `AD-20` formula returns **`35.85`** (`35.855 * 100 === 3585.4999999999995`).
   - Same failure for `1.255 → 1.25`, `-1.005 → -1`, `-35.855 → -35.85`.
   - For `-0`: `Math.sign(-0) * Math.floor(0.5) / 100` returns **`-0`** (`Object.is(-0, 0) === false`), breaking `expect(...).toBe(0)` and negative-sign checks.
2. **UTC-to-Local Shift (`UTC-3` Brazil vs `UTC` CI) & Day-31 Calendar Overflow:**
   - `AD-20` does not forbid `new Date("2026-12-01")`. In `America/Sao_Paulo` (`UTC-3`), `new Date("2026-12-01")` evaluates to **`2026-11-30 21:00:00` local time** — `.getMonth()` returns `10` (November) instead of `11` (December), silently shifting `createDemoSeed`, `dataInicio`, `dataFim`, and `saldoHistoricoPreGrade` by **-1 month** in Brazil while passing 100% on `UTC` CI runners!
   - Computing `M-1` / `M-2` via `d.setMonth(d.getMonth() - 1)` on **March 31** (or May 31) overflows Feb 31 → **March 3** (`M0` instead of `M-1`). Hardcoding `dataCompra` day `> 28` produces invalid `YYYY-02-29/30/31`.
   - `DespesasVariaveisPage.tsx:163-168` renders `new Date(despesa.dataInicio + 'T00:00:00')` and `new Date(despesa.dataFim + 'T00:00:00')` (producing **`Invalid Date`** if either field is `YYYY-MM` instead of `YYYY-MM-01`), while line `146` does `despesa.dataCompra.split('-').reverse().join('/')` (breaking if `dataCompra` contains a time suffix).

**Exact AD Tightening (`AD-20`, `AD-21`):**
1. Replace the float formula in `AD-20` with:
   - Exact `BigInt` integer rational `HALF_UP` for `calcularPercentual(valorCents, totalCents)`: `Number((2n * valorCents * 10000n + totalCents) / (2n * totalCents)) / 100` (zero float error across all possible BRL values).
   - Decimal-string-scaled `roundHalfUp(value, scale)` (never multiplying binary floats by `10^scale`) with explicit `result === 0 ? 0 : result` normalization against `-0`.
2. Mandate pure integer `(year, month)` date helpers (`parseYearMonth`, `addMonths`, `monthsBetween`) with **strict prohibition on `new Date(isoString)` and `Date.prototype.setMonth()`** inside `src/demo/**`; require `YYYY-MM-01` serialization on BOTH `dataInicio` and `dataFim`, and `YYYY-MM-DD` with day `<= 28` on `dataCompra`.
3. Extend `AD-21` seed tests to cover `YYYY-03` (February rollover), day-31 system clock (`vi.setSystemTime`), and `GC-4` boundary ratios `2.01 / 200.00 → 1.01` and `71.71 / 200.00 → 35.86`.

---

### F-3 [CRITICAL] — Same-Origin `.dev` Lifecycle Holes: `401` Handler Prefix Bypass, Stale `monthStore` After Logout/`401`, & `<StrictMode>` Ownership Split (`AD-5`, `AD-17`, `AD-18`)

**Incompatible Pair:**
- **Builder A (Story 10.1 — `App.tsx` bootstrap, `setUnauthorizedHandler`, `wasInDemo && !isInDemo`)** vs **Builder B (Story 10.1 — `DemoScope`, `Header.tsx`, `<Routes>`, React 19 `<StrictMode>`)** vs **Existing `Header.tsx:25-43` & `monthStore.ts:11-12`**.

**Evidence & Concrete Failure Scenarios:**
1. **`401` Handler Prefix Security Bypass & `MemoryRouter` Test Failure (`AD-18`):**
   - `AD-18` states: *"O handler global `401` registrado em `apiClient` ignora explicitamente execuções quando o pathname ativo começa com `/demonstracao`"*.
   - A literal `pathname.startsWith('/demonstracao')` returns `true` for **`/demonstracao-foo`** — which React Router v7 routes to `<Route path="*">` (`ProtectedRoute`), NOT `DemoRouteGuard`! If an authenticated user hits `/demonstracao-foo` with an expired token, the `401` handler **silently ignores the `401`**, failing to clear `authStore`/private `QueryClient` cache or redirect to `/login`!
   - If Builder A reads `window.location.pathname` inside `setUnauthorizedHandler`, every `<MemoryRouter initialEntries={['/demonstracao/consolidacao']}>` test in Vitest (`App.test.tsx` pattern) sees `window.location.pathname === '/'`, breaking the guard in tests.
2. **Stale `monthStore` Leaks Authenticated State Into Demo Mode & Midnight Rollover (`Header.tsx:25-43`, `App.tsx:48-54`, `monthStore.ts:11-12`):**
   - Neither `Header.tsx` (`handleLogout`) nor `App.tsx` (`401` handler) resets `monthStore`, and `AD-18` only calls `useMonthStore.getState().reset()` **on exit from `/demonstracao/*`**.
   - Journey: Authenticated user views `2027-06` with `"Ver Todos": true` → clicks `"Sair"` (or hits `401`) → lands on `/login` → clicks `"Testar sem login"` (no `F5`). `DemoScope` mounts with `selectedMonth = '2027-06'` and `isGlobalFilterActive = true`, violating `AD-18` (*"monta um `DemoScope` limpo em `M0`"*) and leaking the prior user's filter state!
   - Furthermore, `monthStore.ts:11-12` computes `const currentMonth` **once at module import time**. If `reset()` reuses that frozen constant instead of calling a dynamic `getCurrentMonth()`, any long-lived tab crossing midnight at month-end starts `DemoEngine` in `M_new` while `monthStore` stays on `M_old`.
3. **Teardown Ownership Split, `<StrictMode>` Destruction & Multi-Tab Ambiguity:**
   - `AD-19` encapsulates `DemoEngine` (and `AD-18` encapsulates `demoQueryClient`) inside `DemoScope`, while `AD-18` asks for `wasInDemo && !isInDemo` teardown (which must live **above** `<Routes>` in `App.tsx`, after `DemoScope` has unmounted — where `App.tsx` has no handle to `demoQueryClient`!).
   - Conversely, if Builder B puts `demoQueryClient.cancelQueries(); demoQueryClient.clear(); disposeEngine();` in `DemoScope`'s `useEffect` unmount cleanup, React 19 `<StrictMode>` (`main.tsx:10`) executes that cleanup **synchronously on initial mount**, aborting initial queries / destroying the live engine!
   - If Builder B writes sibling `<Route path="/demonstracao/...">` routes each wrapped in `<DemoScope>` instead of a **single parent layout `<Route path="/demonstracao" element={<DemoRouteGuard><DemoScope /></DemoRouteGuard>}>` with `<Outlet />`**, switching tabs remounts `DemoScope` and wipes all user edits.
   - If an authenticated user navigates to `/demonstracao` and gets bounced to `/` by `DemoRouteGuard`, a naive `wasInDemoPath && !isInDemoPath` tracker in `App.tsx` would falsely reset their real `selectedMonth` unless tracked only when `DemoScope` actually mounted.
   - **Multi-tab ambiguity (`AD-18` vs `AD-21`):** If Tab 1 sits on `/login` (`isAuthenticated: false`), Tab 2 authenticates via Google OAuth2 on `.dev`, and Tab 1 clicks `"Testar sem login"` (SPA, no `F5`), `App.tsx` does not re-call `/api/v1/auth/me`. If Builder A adds a re-check in `DemoRouteGuard`, it violates `AD-21`'s spy (*"admitindo apenas o `GET /api/v1/auth/me` inicial"*); if not, the spine should state explicitly that multi-tab auth reconciliation happens on `F5` (consistent with `EXPERIENCE.md`), avoiding builder divergence.

**Exact AD Tightening (`AD-5`, `AD-17`, `AD-18`):**
1. Define canonical helper `isDemoPath(pathname) := pathname === '/demonstracao' || pathname.startsWith('/demonstracao/')`; `App.tsx`'s `setUnauthorizedHandler` reads `location.pathname` from a ref synced with React Router `useLocation()` (never `window.location.pathname`, never raw `startsWith('/demonstracao')`).
2. `useMonthStore.getState().reset(month?: string)` dynamically defaults to `getCurrentMonth()` (never module-load `currentMonth`), and MUST run on: (a) authenticated logout (`Header.tsx`) and `401` handler (`App.tsx`), (b) `DemoScope` initialization synced with the exact `baseMonth` passed to `createDemoSeed(baseMonth)`, and (c) demo exit.
3. Mandate single parent layout route `<Route path="/demonstracao" element={<DemoRouteGuard><DemoScope /></DemoRouteGuard>}>` with `<Outlet />` (index route `<Navigate to="/demonstracao/consolidacao" replace />`), `DemoScope` creating `{ engine, queryClient }` via `useState(() => ...)` (zero destructive `useEffect` unmount disposal — `<StrictMode>`-safe!), and a parent ref registered exclusively on `DemoScope` mount so `wasDemoActive && !isDemoPath(location.pathname)` cancels/clears the active `demoQueryClient` and calls `monthStore.reset()` without resetting an authenticated user bounced by `DemoRouteGuard`.
4. Explicitly record that `GET /api/v1/auth/me` runs strictly once on SPA mount (multi-tab login on `.dev` reconciles on `F5`), aligning `AD-18`, `AD-21`, and `EXPERIENCE.md`. Also note `bfcache` (`pageshow` with `event.persisted`) resilience when returning via Back from Google OAuth after `"Entrar com Google"`.

---

### F-4 [HIGH] — Underspecified `DataClient` & `AppModeContext` Contracts + Missing `dataInicio` Field Clash (`AD-17`, `AD-18`, `AD-19`)

**Incompatible Pair:**
- **Builder 10.1 (`src/services/dataClient.ts`, 8 hooks in `src/hooks/`, `AppModeContext`)** vs **Builder 10.2 (`src/demo/demoDataClient.ts`, `DemoEngine`)** vs **Existing Vitest Suite (`apiEndpoints.hooks.test.ts`, `Header.test.tsx`, `ConsolidacaoGrid.test.tsx`)**.

**Evidence in Real Code:**
1. **`DespesaFixa` / `ReceitaFixa` TS interfaces lack `dataInicio`:** `useDespesasFixas.ts:11-26` and `useReceitasFixas.ts:11-26` omit `dataInicio` completely, while `DespesaFixaResponseDTO.java:16` and `DespesaFixaRequestDTO.java:35` declare `LocalDate dataInicio`, and `AD-19` requires `PUT` to preserve `M-2` when `dataInicio === undefined` vs explicit value! Story 10.1 and Story 10.2 cannot agree on the `DataClient` type unless `dataInicio?: string | null` is added to those interfaces.
2. **Unpinned `DataClient` method signatures:** Existing hooks mix `{ data, idempotencyKey }` (`createConta`), whole-entity object with embedded `id` (`updateConta(conta: Conta)`), positional `id` (`deleteConta(id)`), and `mesAno` (`fetchConsolidacao(mesAno)`). `AD-18` does not freeze method names, positional vs object parameters, `async`/`Promise<T>` return requirement (a synchronous throw from `demoDataClient` breaks direct `.rejects.toThrow(ApiError)` tests), or `idempotencyKey?: string` handling.
3. **Error status mismatch in `AD-19`:** `AD-19` bundles `conta.id` / `categoria.id` existence with structural DTO validations (`400`) and omits `localCompra <= 100` (`DespesaVariavelRequestDTO.java:20`) and `@Digits(integer = 7, fraction = 2)` (`DespesaVariavelRequestDTO.java:29`, `DespesaFixaRequestDTO.java:24`). In the real backend (`DespesaFixaService.java:49`), nonexistent `conta.id`/`categoria.id` throws `ResourceNotFoundException` (**`404`**), not `400`.
4. **`AppModeContext` without safe default breaks existing unit tests:** `AD-18` prescribes a default `httpDataClient` on `DataClientContext` so `apiEndpoints.hooks.test.ts` works without a provider, **but `AD-17` omits an equivalent default on `AppModeContext`!** Because `AD-18` makes `useConsolidacao` and `useConsolidacaoCategoria` read `mode` from `AppModeContext`, any `createContext<AppMode | null>(null)` throwing outside a provider will crash `apiEndpoints.hooks.test.ts:318-335`, `Header.test.tsx:61`, `BlocoResumo.test.tsx`, `BlocoCategorias.test.tsx`, and `ConsolidacaoGrid.test.tsx`.

**Exact AD Tightening (`AD-17`, `AD-18`, `AD-19`):**
1. In `AD-17`: Mandate a safe default value on `AppModeContext` (`mode: 'auth'`, `routePrefix: ''`, `homePath: '/'`, `toAppPath`, `isValidDemoRoute`), matching `DataClientContext`'s providerless test compatibility.
2. In `AD-18`: Freeze the exact `DataClient` contract (all methods `async` returning `Promise<T>`, uniform `(data, idempotencyKey?: string)` on the 6 `create*` methods, explicit `(id, data)` or existing hook input types on `update*`, `(id)` on `delete*`, `getConsolidacaoPorConta(mesAno)` and `getConsolidacaoPorCategoria(mesAno)`) and add `dataInicio?: string | null` to `DespesaFixa`, `DespesaFixaInput`, `ReceitaFixa`, and `ReceitaFixaInput`.
3. In `AD-19`: Include `localCompra` max `100` chars and max 2 decimal places (`@Digits(7, 2)`) under `400` validations, and explicitly map nonexistent `conta.id` / `categoria.id` to `ApiError` status **`404`** (matching `DespesaFixaService.java` / `DespesaVariavelService.java` / `ReceitaFixaService.java` / `ReceitaVariavelService.java`).

---

### F-5 [HIGH] — `useUpdateConta` / `useUpdateCategoria` Cache Invalidation Misses All 4 Movimentação Lists (`AD-18`, `AD-19`)

**Incompatible Pair:**
- **Builder 10.1 (`useContas.ts:61-74`, `useCategorias.ts:61-74`)** refactors fetchers to `DataClient` without altering `onSuccess` invalidations (because `AD-18` does not ask to expand them).
- **Builder 10.2 (`DemoEngine`, obeying `AD-19`)** normalizes movements by `contaId`/`categoriaId` and hydrates on read so *"editar a descrição de uma Conta ou Categoria reflete imediatamente nas listagens e na Consolidação"*.

**Evidence in Real Code (`useContas.ts:65-68`, `useCategorias.ts:65-68`):**
```ts
onSuccess: () => {
  queryClient.invalidateQueries({ queryKey: ['contas'] });
  queryClient.invalidateQueries({ queryKey: ['consolidacao'] });
  toast.success('Conta atualizada com sucesso!');
}
```
Neither `useUpdateConta` nor `useUpdateCategoria` invalidates `['despesas-fixas']`, `['despesas-variaveis']`, `['receitas-fixas']`, or `['receitas-variaveis']`. Once a user visits any movement tab (caching it in `demoQueryClient`), renames a Conta/Categoria, and returns, TanStack Query renders the **stale cached name** on the first frame — and in any scenario with active observers (or `staleTime > 0`, e.g., Vitest hook/integration tests sharing one `QueryClient`), **the movement queries NEVER refetch at all**!

(Note: Adding invalidation of the 4 movement query keys preserves `apiEndpoints.hooks.test.ts:163,189`, because `invalidateQueries` only triggers network refetches for actively observed queries.)

**Exact AD Tightening (`AD-18` / `AD-19`):**
Require `useUpdateConta` and `useUpdateCategoria` `onSuccess` to invalidate `['despesas-fixas']`, `['despesas-variaveis']`, `['receitas-fixas']`, and `['receitas-variaveis']` in addition to `['contas']`/`['categorias']` and `['consolidacao']`.

---

### F-6 [HIGH] — `RequiresDependencies` Automatic Return Missing in Codebase + Open-Redirect, Cross-Mode & `DemoRestoreModal` Hijack (`AD-17`, `AD-19`)

**Incompatible Pair:**
- **Builder 10.1 (`AD-17` implementing/adapting automatic return via `location.state.from` in `ContasPage`/`CategoriasPage`)** vs **Builder 10.2 (`AD-19` `DemoRestoreModal` remaining on current valid route)** vs **Real Codebase (`ContasPage.tsx`, `CategoriasPage.tsx`, `ContasPage.test.tsx`)**.

**Evidence in Real Code:**
1. **Unimplemented assumption:** Grep across `aureus-frontend-web/src/` confirms `RequiresDependencies.tsx:56` passes `state={{ from: location.pathname + location.search + location.hash }}`, **but `ContasPage.tsx` and `CategoriasPage.tsx` contain zero code reading `location.state` or navigating back**, and `_bmad-output/specs/spec-epico-8/SPEC.md` does not add it either! Furthermore, `ContasPage.test.tsx:48` renders `<ContasPage />` outside any `<Router>`.
2. **Cross-mode / open-redirect bypass in auth mode (`routePrefix === ''`):** `AD-17` specifies *"validando `location.state.from` estritamente dentro do prefixo do modo ativo, com fallback para `homePath`"*. Because `routePrefix` is `''` in `auth` mode:
   - `from.startsWith(routePrefix)` accepts **`https://evil.com`**!
   - `from.startsWith('/')` accepts **`//evil.com`** (protocol-relative), **`/demonstracao/consolidacao`** (cross-mode bounce!), and **`/login`**!
   - In `demo` mode, `from.startsWith('/demonstracao')` accepts **`/demonstracao-evil`**.
3. **Reactive `useEffect` hijacks `DemoRestoreModal` and traps Browser Back:** If Builder 10.1 triggers automatic return via `useEffect(() => { if (contas.length > 0 && state?.from) navigate(from) }, [contas])`:
   - Visitor deletes all Contas in demo → clicks logo → blocked by `RequiresDependencies` → clicks `"Cadastrar Conta"` → now on `/demonstracao/contas` with `state.from = '/demonstracao/consolidacao'`.
   - Visitor instead clicks **`"Restaurar exemplo"`** in `DemoBanner`. `DemoEngine` restores 3 seed Contas → `contas.length` becomes `3` → `useEffect` **yanks the user away to `/demonstracao/consolidacao`**, directly violating `AD-19` (*"permanece na rota válida `/demonstracao/*` corrente"*)!
   - Likewise, pressing Browser Back to `/contas` after creating an account re-enters a history entry that still holds `location.state.from` and immediately bounces the user forward again.

**Exact AD Tightening (`AD-17`):**
1. Explicitly assign the implementation of `location.state.from` automatic return in `ContasPage` and `CategoriasPage` (and router wrapper update for `ContasPage.test.tsx`).
2. Mandate that automatic return runs **exclusively inside the `onCreateSuccess` callback** of `ContaFormModal`/`CategoriaFormModal` via `navigate(safeTarget, { replace: true })` (prohibiting reactive `useEffect` on list length).
3. Replace prefix-string matching with an explicit mode-scoped allowlist validator `resolveSafeReturnPath(from, mode)`: must start with a single `/` (rejecting `//` and backslashes), split `pathname` before `?`/`#`, verify `pathname` is a valid non-`/contas`, non-`/categorias`, non-`/login` route **of the active mode** (excluding `/demonstracao/*` when `mode === 'auth'` and requiring valid `/demonstracao/<valid>` when `mode === 'demo'`), falling back to `homePath`. Also clarify `isValidDemoRoute` normalizes at most one trailing `/` (matching React Router v7).

---

### F-7 [HIGH] — Cross-Epic Infrastructure Clashes: Epic 9 `network-error-monitor` on `401 /auth/me` & Epic 13 Vercel `.dev` Missing SPA Fallback (`AD-9`, `AD-21`, `Deferred`)

**Incompatible Pair:**
- **Epic 9 Builder (`aureus-e2e/support/merged-fixtures.ts` + `default.conf.template`)** & **Epic 13 Builder (`aureus-frontend-web/vercel.json`)** vs **Epic 10 Builder (`AD-17`, `AD-18`, `AD-21`)**.

**Evidence:**
1. **`network-error-monitor` fails anonymous demo Playwright smoke tests (`AD-21` vs `AuthController.java:40` & `test-design-epic-9.md` §3):**
   - `AD-21` mandates reusing Epic 9's `merged-fixtures.ts` (`network-error-monitor` active by default) for the anonymous `/demonstracao/*` smoke tests, including `F5` reload.
   - Every anonymous page load and `F5` triggers `GET /api/v1/auth/me`, which `AuthController.java:40` answers with **`HTTP 401`** — causing `network-error-monitor` to fail the test immediately!
   - If the Epic 10 builder silences it with blanket `annotation: [{ type: 'skipNetworkMonitoring' }]`, the test loses detection of real `404`/`500` errors on JS/CSS assets or proxy failures.
2. **Epic 13 Vercel `.dev` rewrites omit SPA catch-all for `/demonstracao/*` (`Deferred` Épico 13 vs `AD-15` & `AD-17`):**
   - `ARCHITECTURE-SPINE.md` (`Deferred` Épico 13) lists only `rewrites de produção na Vercel (/api/* e /login/oauth2/code/*)` for the App `.dev` project. Unlike `AD-15` (which defines the exact asset-excluding SPA fallback for `aureus-landing-page/vercel.json`), nothing constrains `aureus-frontend-web/vercel.json` to include a catch-all rewrite AFTER the KVM1 proxy rewrites.
   - Without an ordered SPA fallback rewrite `"/((?!api/|login/oauth2/code/|assets/|.*\\.[a-zA-Z0-9]+$).*)" → "/index.html"`, every CTA click from the Landing Page to `https://aureus.guilhermepagio.dev/demonstracao` and every `F5` on `/demonstracao/*` returns **Vercel `404`** in production!
   - Similarly, `AD-9` currently mentions only `fallback SPA incluindo /login para index.html`; explicitly naming multi-segment `/demonstracao/*` (and excluding missing `/assets/*`) prevents a narrow Epic 9 Nginx location block from breaking Epic 10 `F5` smoke tests.

**Exact AD Tightening (`AD-9`, `AD-21`, `Deferred` Épico 13):**
1. In `AD-21`: Specify that anonymous demo Playwright specs exclude ONLY `GET /api/v1/auth/me` `401` from `network-error-monitor` (never disabling monitoring for the whole test) while asserting zero requests to `/api/v1/(?!auth/me)`.
2. In `AD-9` & `Deferred` (Épico 13): Explicitly require multi-segment SPA fallback covering `/demonstracao/*` (excluding missing static assets) in both E2E Nginx `default.conf.template` and production `aureus-frontend-web/vercel.json` (strictly ordered AFTER `/api/*` and `/login/oauth2/code/*` proxy rewrites).

---

### F-8 [MEDIUM] — Static Storage Guard Loopholes (`window.*` & Cache API) & `Toast` / `DemoBanner` Overlap Risk (`AD-17`, `AD-19`, `AD-21`)

**Incompatible Pair:**
- **Story 10.2 Builder (`AD-21` Oxlint `no-restricted-globals`)** vs **`AD-19`** (prohibiting Cache API & web storage), and **Epic 8 Builder (`App.tsx:95` `<Toaster position="top-right">`)** vs **Epic 10 (`DemoBanner` + `DESIGN.md`)**.

**Evidence:**
1. Oxlint `no-restricted-globals` (`oxlint@1.78.0` installed in `aureus-frontend-web/node_modules`) flags bare `localStorage`/`sessionStorage`/`indexedDB`, but **does not catch `window.localStorage`, `globalThis.sessionStorage`, or `caches` (Cache API — prohibited in `AD-19` yet omitted from `AD-21`)**.
2. `App.tsx:95` currently mounts `<Toaster position="top-right" containerStyle={{ zIndex: 10000 }} />`. While `DESIGN.md` (updated 2026-12-15) relocates `Toast` to bottom-right desktop / above `Bottom Navigation` mobile specifically so toasts never cover `DemoBanner`, `SPEC-epico-8` (`CAP-1`, written earlier) did not spell out the position change explicitly. If Epic 8 leaves `<Toaster position="top-right">`, the `"Cenário de exemplo restaurado."` toast occludes `"Restaurar exemplo"` and `"Entrar com Google"` inside `DemoBanner` immediately after restore.

**Exact AD Tightening (`AD-17`, `AD-21`):**
1. In `AD-21`: Extend the Vitest static file check on `src/demo/**` to reject any reference to `localStorage`, `sessionStorage`, `indexedDB`, `caches`, or `document.cookie` (covering `window.*` and `globalThis.*` access).
2. In `AD-17`: Confirm `<Toaster>` follows `DESIGN.md`'s bottom-right desktop / above-`Bottom Navigation` mobile positioning so toasts never overlap `DemoBanner`.
