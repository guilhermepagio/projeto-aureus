# Input Reconciliation Review — Epic 10 (`ARCHITECTURE-SPINE.md`)

- **Reviewer:** Input Reconciliation Reviewer (`bmad-architecture` Finalize step 2)
- **Date:** 2026-12-20
- **Target:** `_bmad-output/planning-artifacts/architecture/architecture-projeto-aureus-docs-2026-08-14/ARCHITECTURE-SPINE.md` (`updated: 2026-12-20`)
- **Verdict:** **`PASS_WITH_FIXES`**

## Scope & Inputs Reconciled

1. `_bmad-output/planning-artifacts/ux-designs/ux-aureus-product-2026-08-14/EXPERIENCE.md` (`status: final`, `updated: 2026-12-15`)
2. `_bmad-output/planning-artifacts/ux-designs/ux-aureus-product-2026-08-14/DESIGN.md` (`status: final`, `updated: 2026-12-15`)
3. `_bmad-output/planning-artifacts/epics.md` (`FR65`, `UX-DR20`, Epic 10 Stories `10.1`–`10.2`, `Additional Requirements`)
4. `_bmad-output/planning-artifacts/roteiro-epicos-v1-finalizacao.md` (Bloco 3)
5. `_bmad-output/planning-artifacts/ux-designs/ux-aureus-landing-2026-12-08/EXPERIENCE.md` (CTAs to `.dev/demonstracao` and 4 suggested categories)
- **Cross-check against codebase & frozen Epic 8 spec:** verified `App.tsx`, `Header.tsx`, `Navigation.tsx`, `Login.tsx`, `RequiresDependencies.tsx`, `ContasPage.tsx`, `CategoriasPage.tsx`, `useContas.ts`, `useCategorias.ts`, `ConsolidacaoService.java`, `DespesaVariavelRequestDTO.java`, and `_bmad-output/specs/spec-epico-8/SPEC.md` + `stories.yaml` (frozen `2026-12-02`) to detect requirements dropped between Epic 8 and Epic 10.

---

## Executive Summary

The core architectural foundation for Epic 10 (`AD-5`/`AD-6` amendments + `AD-17`–`AD-21`) landed cleanly: anti-duplication via single shell/pages/hooks, synchronous `DataClient` Context + isolated `QueryClient`, pure TypeScript in-memory normalized engine with integer cents + symmetric `HALF_UP`, `M0`-relative seed matching the 4 landing categories, 5 golden cases (`GC-1`–`GC-5`), and Vitest/Playwright verification split.

However, **two high-impact quiet requirements** and **several medium/low precision gaps** did not land or drifted in `ARCHITECTURE-SPINE.md` — notably because Epic 8's spec was frozen on `2026-12-02` *before* the `2026-12-15` Epic 10 UX updates (`Toast` repositioning, 2-button `Login Card` skeleton, `DemoBanner` + `max-height: 500px` layout). In addition, `epics.md` (`Additional Requirements`, `UX-DR20`, Stories `10.1`–`10.2`) is still synced to `2026-12-14` and requires updates.

---

## Tiered Findings (Missing or Drifted in `ARCHITECTURE-SPINE.md`)

### HIGH Severity

#### H-1. Global `<Toaster>` Repositioning Outside `DemoBanner` Missing from `AD-17`
- **Source:**
  - `EXPERIENCE.md` (`Component Patterns -> Toast`, `Flow 6`, `Flow 7`, `Accessibility Floor -> Regiões vivas`): *"Notificações não bloqueantes posicionadas fora da faixa superior (`DESIGN.md`) para nunca encobrir o `DemoBanner` nem o `Header`"* — desktop canto inferior direito, mobile centralizada acima da `Bottom Navigation` (sem encobrir o botão `"Restaurar exemplo"` recém-focado).
  - `DESIGN.md` (`Components -> Toast`, `Do's and Don'ts`): desktop `bottom: 24px; right: 24px`; mobile `bottom: calc(var(--bottom-nav-h) + env(safe-area-inset-bottom) + 16px)` with `max-width: calc(100vw - 32px)`.
- **Why it is load-bearing:** `aureus-frontend-web/src/App.tsx:93` currently renders `<Toaster position="top-right" containerStyle={{ zIndex: 10000 }} />`, and `_bmad-output/specs/spec-epico-8/SPEC.md` + `stories.yaml` (frozen `2026-12-02`) **do not** move `<Toaster>` away from `top-right`. In `ARCHITECTURE-SPINE.md`, `Toast` is only mentioned once (`AD-19`, emitting the restore Toast), with zero positioning rule in `AD-17`. Without explicit ownership in `AD-17`, Toasts will overlap `DemoBanner` and its action buttons.
- **Exact fix (`AD-17`):** Add explicit shell contract in `AD-17` requiring `<Toaster>` in `App.tsx` to be positioned outside the top chrome (`bottom-right` in `>= 768px`, centered above `--bottom-nav-h` + `env(safe-area-inset-bottom)` in `< 768px`, per `DESIGN.md`), preserving pre-mounted live regions (`role="status"`/`polite` for success, `role="alert"`/`assertive` for error with dismiss button and inverted focus ring) without stealing focus.

#### H-2. Dynamic `<title>` Differentiation Placed Inside `AppShell` Breaks `/login`
- **Source:** `EXPERIENCE.md` (`Accessibility Floor -> Documento, títulos, headings e transições de rota`): *"`<title>` dinâmico por rota diferenciando os modos (ex.: `"Consolidação — Aureus"`, `"Consolidação (Demonstração) — Aureus"`, `"Entrar — Aureus"`, `"Página não encontrada — Aureus"`)"*.
- **Drift in `ARCHITECTURE-SPINE.md` (`AD-17`):** States *"Um único `AppShell` monta skip link → `DemoBanner` condicional ... → `<main id="main-content" tabIndex={-1}>` e atualiza `<title>` diferenciando os modos (`EXPERIENCE.md`)."*
- **Problem:** `/login` renders **outside** `AppShell` (only authenticated routes and `/demonstracao/*` mount `AppShell`). Putting `<title>` updates inside `AppShell` leaves the tab title stuck on `"Consolidação (Demonstração) — Aureus"` (or an authenticated route title) whenever the user exits to `/login` via `"Voltar ao login"`, `"Sair"`, or `401`. Also needs differentiated 404 titles (`"Página não encontrada — Aureus"` vs `"Página não encontrada (Demonstração) — Aureus"`).
- **Exact fix (`AD-17`):** Move `<title>` synchronization out of `AppShell` into a router-level hook/component inside `<BrowserRouter>` driven by the canonical route table + active mode, covering `/login` (`"Entrar — Aureus"`), all 7 authenticated routes, all 7 demo routes (`"... (Demonstração) — Aureus"`), and both `404` routes.

---

### MEDIUM Severity

#### M-1. Quiet Accessibility & Shell Contracts Missing (`AD-17` & `AD-19`)
Multiple explicit accessibility and responsive shell requirements from `EXPERIENCE.md` (`2026-12-15`) and `DESIGN.md` (`2026-12-15`) did not land in `AD-17`/`AD-19`:
1. **SPA route-transition focus / live-region announcement (`EXPERIENCE.md` Accessibility Floor):** On SPA route changes and redirects (`/demonstracao` → `/demonstracao/consolidacao`, `RequiresDependencies` auto-return, `404`, authenticated `/demonstracao/*` → `/`), focus moves to `<h1>` (`tabIndex={-1}`) or a live region announces the transition. Furthermore, `404` (currently `<h2>` in `App.tsx:117`), `RequiresDependencies` (currently `<h3>` in `RequiresDependencies.tsx:66`), and `ErrorBoundary` must render `<h1>` when replacing full route content.
2. **Focus precedence on `DemoRestoreModal` from `404` (`EXPERIENCE.md` State Patterns + Accessibility Floor):** `DemoRestoreModal` must reuse the `Modal / Bottom Sheet` primitive (`role="dialog"`, `aria-modal="true"`, `aria-labelledby`, `aria-describedby`, focus trap, `Escape` closes) with **initial focus on `"Cancelar"`**, returning focus to `"Restaurar exemplo"` on close/confirm. When confirmed on a `/demonstracao/*` `404` subroute, the redirect to `/demonstracao/consolidacao` must not override the deterministic focus return to `"Restaurar exemplo"` (or must explicitly document precedence in the route-focus hook).
3. **`DemoBanner` landmark, permanence & short-viewport layout (`EXPERIENCE.md` + `DESIGN.md` Layout & Spacing):** `<div role="region" aria-label="Modo demonstração">` before `<header>`, permanent (no dismiss button), flat in normal flow (`flex-shrink: 0`, `padding-top: env(safe-area-inset-top)`), with `"Restaurar exemplo"` and `"Entrar com Google"`. Under `@media (max-height: 500px)` (mobile landscape / `200%` zoom), the shell switches to `min-height: 100dvh` with root document scrolling (`<main>` `overflow-y: visible`) so `DemoBanner` + `Header` never crush `<main>`.
4. **`Header` demo mode avatar/menu & logo semantics (`EXPERIENCE.md` Component Patterns & Accessibility Floor + `DESIGN.md`):** Logo `"Aureus"` is an `<a>` (never `<h1>` or `<div onClick>`). In demo mode: visitor avatar (`amber-bg`, border/text `amber-text`, monogram `"D"`, **never** Google photo), `aria-label="Menu de demonstração"` (vs `"Menu da conta"` in auth mode), exact 4 items (`"Contas"`, `"Categorias"`, `"Entrar com Google"`, `"Voltar ao login"` — **explicitly forbidding `"Sair"`**), and `aria-current="page"` on active `"Contas"`/`"Categorias"` links.
5. **`Login Card` 2-button loading skeleton (`EXPERIENCE.md` State Patterns + `DESIGN.md` Loading Skeleton):** While `authStore.isLoading === true`, `Login Card` skeleton must reserve space for title, subtitle, and **both** stacked buttons (`"Entrar com Google"` and `"Testar sem login"`). (`spec-epico-8` was frozen when `Login Card` had 1 button.)
- **Exact fix (`AD-17`, `AD-19`):** Add a concise sentence in `AD-17` covering `DemoBanner` landmark/permanence/`max-height: 500px` shell scroll, `Header` demo menu (`Menu de demonstração`, 4 items, no `"Sair"`, no real photo, `<a>` logo, `aria-current="page"`), `Login` 2-button skeleton, single `<h1>` on `404`/`RequiresDependencies`/`ErrorBoundary`, and route-transition `<h1>`/live-region focus; add in `AD-19` that `DemoRestoreModal` reuses `Modal / Bottom Sheet` with initial focus on `"Cancelar"`, `aria-describedby`, and focus precedence over route-transition focus when restoring from `404`.

#### M-2. Prefix-Boundary Matching Bug in `AD-18` (`/demonstracao` vs `/demonstracao-foo`)
- **Source:** `EXPERIENCE.md` (`Information Architecture`, `State Patterns -> Rota inexistente (404)`).
- **Drift in `ARCHITECTURE-SPINE.md` (`AD-18`):** States *"O handler global `401` registrado em `apiClient` ignora explicitamente execuções quando o pathname ativo começa com `/demonstracao`"* (and exit transition *"saindo do prefixo `/demonstracao`"*).
- **Problem:** A naive `pathname.startsWith('/demonstracao')` check falsely matches sibling paths like `/demonstracao-foo`, which actually route to the outer authenticated `*` catch-all — suppressing `401` handling on a non-demo route!
- **Exact fix (`AD-18`):** Define and mandate a single segment-safe helper `isDemoPathname(pathname)` (`pathname === '/demonstracao' || pathname.startsWith('/demonstracao/')`) shared by `DemoRouteGuard`, the `401` handler guard, and the `wasInDemo && !isInDemo` exit detector.

#### M-3. `F5` Route Preservation (`AD-19`) & Vercel Production SPA Fallback for `/demonstracao/*` (`Deferred` Épico 13)
- **Source:**
  - `EXPERIENCE.md` (`State Patterns -> Recarregamento (F5) em demonstração`): *"recarregar com `F5` ... mantendo a rota `/demonstracao/*` atual se continuar sem sessão, ou redirecionando para `/` se o usuário tiver se autenticado em outra aba"*.
  - `landing/EXPERIENCE.md` (`Interaction Primitives` & `Flow 1`): external CTA opens cold URL `https://aureus.guilhermepagio.dev/demonstracao`.
- **Gap in `ARCHITECTURE-SPINE.md`:**
  1. `AD-19` states `F5` resets clean in `M0`, without explicitly requiring that the current `/demonstracao/*` route be preserved if still unauthenticated (or redirected to `/` if authenticated in another tab); this only appears indirectly in `AD-21` (*"na rota corrente"*).
  2. `Deferred -> Épico 13` lists only Vercel rewrites for `/api/*` and `/login/oauth2/code/*`, omitting the SPA fallback rewrite to `/index.html` (excluding `/api/*`, `/login/oauth2/code/*`, `/assets/*`, and files with extensions) in `aureus-frontend-web/vercel.json`. Without it, cold landings from the Landing Page CTA (`https://aureus.guilhermepagio.dev/demonstracao`) and `F5` on `/demonstracao/*` will HTTP `404` on Vercel. (`AD-9` E2E Nginx also names only `/login` in its SPA fallback example.)
- **Exact fix (`AD-19`, `Deferred` Épico 13):** Explicitly state in `AD-19` that `F5` preserves the current `/demonstracao/*` route when still unauthenticated (or redirects to `/` if a valid `AUREUS_SESSION` exists); add SPA fallback rewrite (`/(.*)` excluding `/api/*`, `/login/oauth2/code/*`, and static assets → `/index.html`) to `Deferred -> Épico 13` for `aureus-frontend-web` on Vercel.

---

### LOW Severity (Precision & Hardening)

#### L-1. `RequiresDependencies` Automatic Return Condition Ambiguity (`AD-17`)
- **Source:** `EXPERIENCE.md` (`State Patterns -> Dependências ausentes`, `Flow 0`, `Flow 7`); verified in codebase that `ContasPage.tsx` and `CategoriasPage.tsx` do **not** currently read `location.state.from` (nor does `spec-epico-8`).
- **Drift in `AD-17`:** *"e o retorno automático de `ContasPage`/`CategoriasPage` (validando `location.state.from` estritamente dentro do prefixo do modo ativo, com fallback para `homePath`)."*
- **Problem:** Could be misread as always navigating to `homePath` after creating a Conta/Categoria, even when the user opened `/contas` or `/demonstracao/contas` normally via the avatar menu (`location.state?.from` absent).
- **Exact fix (`AD-17`):** Clarify: automatic return triggers **only when `location.state?.from` is present** (user navigated from `RequiresDependencies`), validating that `from` belongs to the active mode prefix (and is not `/contas`/`/categorias` itself), falling back to `homePath` only if `from` is present and invalid/cross-mode; when `from` is absent, stay on `ContasPage`/`CategoriasPage`.

#### L-2. DTO Validation Completeness & Account/Category Rename Cache Invalidation (`AD-19`)
- **Source:** `DespesaVariavelRequestDTO.java`, `ReceitaVariavelRequestDTO.java`, `useContas.ts`, `useCategorias.ts`, `EXPERIENCE.md` (paridade funcional).
- **Gaps in `AD-19`:**
  1. Validation list omits `localCompra` max `100` chars (`DespesaVariavelRequestDTO`) and required `dataInicio` on variable transactions (`DespesaVariavelRequestDTO`, `ReceitaVariavelRequestDTO`).
  2. `useUpdateConta` and `useUpdateCategoria` currently invalidate only `['contas']`/`['categorias']` and `['consolidacao']`, not the 4 movement query keys (`['despesas-fixas']`, `['despesas-variaveis']`, `['receitas-fixas']`, `['receitas-variaveis']`). While `demoQueryClient` uses `staleTime: 0` (refetching on remount), invalidating the 4 movement keys on account/category update prevents any 1-frame stale-name flash in both modes.
- **Exact fix (`AD-19`):** Add `localCompra` (`<= 100` chars) and required `dataInicio` (variáveis) to the DTO validation parity list, and note invalidating the 4 movement queries in `useUpdateConta`/`useUpdateCategoria` (or keeping `staleTime: 0` explicit).

#### L-3. Seed Cash-Flow Sign & Relative Purchase Metadata (`AD-20`)
- **Source:** `EXPERIENCE.md` (`Composição do Cenário Inicial`, `CRUD Mobile Card`), `landing/EXPERIENCE.md` (`#categorias`, `#parcelamento`).
- **Gap in `AD-20`:** Matches the 3 accounts, 4 landing categories (`"Essencial"`, `"Investimentos"`, `"Lazer"`, `"Não Essencial"`), `M-2` fixed items (`saldoHistoricoPreGrade > 0`), short installment payoff jump (`M+3`/`M+4`), and long installment with `> 2`-line observation. Minor omissions: does not state that fixed revenue sits on `"Conta Corrente"` and sustains positive monthly surplus (`Sobra do Mês > 0`) across the 24 months, nor that variable expenses populate relative `dataCompra` (anchored to `M0`/`M-1`, never hardcoded) and `localCompra` so mobile cards/tables exercise those fields.
- **Exact fix (`AD-20`):** Add *"na `'Conta Corrente'` sustentando fluxo mensal positivo nos 24 meses"* and *"com `dataCompra` relativa (sem datas fixas) e `localCompra` preenchidos nas despesas variáveis"*.

#### L-4. Oxlint Global Blocklist Missing `caches` (`AD-21`)
- **Source:** `AD-19` forbids `localStorage`, `sessionStorage`, `IndexedDB`, **Cache API**, and `document.cookie`.
- **Gap in `AD-21`:** Oxlint `no-restricted-globals` rule lists `localStorage`, `sessionStorage`, and `indexedDB`, omitting `caches`.
- **Exact fix (`AD-21`):** Include `caches` in `no-restricted-globals` for `src/demo/**`.

---

## Reconciliation Matrix (All 5 Inputs)

| Input / Requirement | Status in `ARCHITECTURE-SPINE.md` | Notes / Finding ID |
| --- | --- | --- |
| **Product `EXPERIENCE.md`** — 7 mirrored routes + `/demonstracao` redirect + `FR32` tab order | Landed (`AD-17`) | Verified |
| **Product `EXPERIENCE.md`** — Exclusivity (unauth only, skeleton while loading, auth → `/`, network failure → demo offline) | Landed (`AD-18`) | Fix prefix boundary (`M-2`) |
| **Product `EXPERIENCE.md`** — Zero `/api` business calls, zero web storage/cookies, isolated `QueryClient` + `ErrorBoundary`, `isAuthenticated` never `true` | Landed (`AD-18`, `AD-19`, `AD-21`) | Add `caches` to Oxlint (`L-4`) |
| **Product `EXPERIENCE.md`** — Exit cleanup without `F5` (`Voltar ao login`, `Entrar com Google`, route exit → discard + `monthStore.reset()`) | Landed (`AD-5`, `AD-18`) | Fix prefix boundary (`M-2`) |
| **Product `EXPERIENCE.md`** — `F5` resets clean in `M0`, no `beforeunload`, **preserves current `/demonstracao/*` route** | Partial (`AD-19`, `AD-21`) | Add route preservation to `AD-19` & Vercel SPA fallback (`M-3`) |
| **Product `EXPERIENCE.md`** — `404` segregated by prefix (unauth preserves demo shell; auth redirects to `/`) | Landed (`AD-17`, `AD-18`) | Ensure `<h1>` on 404 (`M-1`) |
| **Product `EXPERIENCE.md`** — `DemoBanner` (landmark `region`, permanent, 2 actions) + `Header` visitor avatar/menu (4 items, no `"Sair"`) | Partial (`AD-17`) | Add explicit landmark/menu/no-`"Sair"`/`<a>` logo (`M-1`) |
| **Product `EXPERIENCE.md`** — `DemoRestoreModal` (initial focus `"Cancelar"`, `aria-describedby`, Toast, focus return, `404` → consolidacao) | Partial (`AD-19`) | Add `"Cancelar"` focus, `Modal` reuse & `404` focus precedence (`M-1`) |
| **Product `EXPERIENCE.md`** — `RequiresDependencies` in `/demonstracao/*` + automatic return via `location.state.from` | Partial (`AD-17`) | Clarify trigger only when `state.from` present (`L-1`) & `<h1>` (`M-1`) |
| **Product `EXPERIENCE.md` & `DESIGN.md`** — Global `Toast` moved to bottom-right (desktop) / above `Bottom Navigation` (mobile) | **Missing** | **Critical gap** vs frozen `spec-epico-8` (`H-1`) |
| **Product `EXPERIENCE.md`** — Dynamic `<title>` per route differentiating auth/demo/`/login`/`404` | **Drifted** (`AD-17`) | Misplaced inside `AppShell`, breaks `/login` (`H-2`) |
| **Product `EXPERIENCE.md`** — Route-transition focus on `<h1>` (`tabindex="-1"`) or live region | **Missing** | Add to `AD-17` (`M-1`) |
| **Product `DESIGN.md`** — `Login Card` 2-button loading skeleton & `@media (max-height: 500px)` shell scroll with `DemoBanner` | **Missing** | Not in frozen `spec-epico-8`; add to `AD-17` (`M-1`) |
| **Product `EXPERIENCE.md` & Landing `EXPERIENCE.md`** — Seed `M0`: 3 accounts (`Reserva` unlinked), 4 landing categories, `M-2` fixed, payoff jump `M+3`/`M+4`, long obs `> 2` lines | Landed (`AD-20`) | Minor: positive cash flow + relative `dataCompra`/`localCompra` (`L-3`) |
| **Landing `EXPERIENCE.md`** — CTAs to `https://aureus.guilhermepagio.dev/demonstracao` & zero coupling with `aureus-landing-page/` | Landed (`AD-12`, `AD-13`, `AD-15`, `AD-17`) | Add Vercel SPA fallback in `Deferred` Épico 13 (`M-3`) |
| **`roteiro-epicos-v1-finalizacao.md` (Bloco 3)** — Anti-duplication, `.dev` isolation, ephemeral memory (`AD-5`), golden cases | Landed (`AD-17`–`AD-21`) | All 4 Bloco 3 step 2 objectives addressed |
| **`epics.md`** — `Additional Requirements`, `UX-DR20`, Epic 10 Stories `10.1`–`10.2` | **Out of sync** (`2026-12-14`) | See dedicated sync list below |

---

## Required Updates in `epics.md` (Sync Backlog)

*(Do not edit `epics.md` during this review; apply in sync step.)*

1. **`Overview` (line 15):** Refresh readiness note date from `2026-12-14` when syncing `Additional Requirements` (noting Epic 10 UX & Architecture done; awaiting `bmad-spec` + `bmad-sprint-planning`).
2. **`Additional Requirements` (lines 69–88):**
   - Update header date: `Sincronizado com ARCHITECTURE-SPINE.md em 2026-12-20`.
   - Amend **`[AD-5]`**: mention `monthStore.reset()` and prohibition of a new Zustand store for Demo Mode data.
   - Amend **`[AD-6]`**: distinguish authenticated `httpDataClient` (over `apiClient`) from `/demonstracao/*` `demoDataClient` (in-memory over isolated `QueryClient`, zero business HTTP calls).
   - Add **`[AD-17]`–`[AD-21]`**: concise bullets covering mirrored `/demonstracao/*` routing/shell anti-duplication + `<Toaster>` bottom positioning + router-level `<title>` (`AD-17`), strict `.dev` session/cache/transport isolation & exit discard (`AD-18`), pure TS ephemeral engine + `DemoRestoreModal` + `ON DELETE RESTRICT` link count with backend untouched (`AD-19`), `M0` seed + integer cents/`HALF_UP` + 5 golden cases (`AD-20`), and Vitest + surgical Playwright smoke split (`AD-21`).
3. **`UX-DR20` (line 111):** Expand concisely to reference permanent `DemoBanner` (`"Restaurar exemplo"` via `DemoRestoreModal` + bottom `Toast`, `"Entrar com Google"`), visitor avatar menu (`"Voltar ao login"`, without `"Sair"`), immediate exit cleanup without `F5`, and `M0` initial scenario without duplicating UI.
4. **`Story 10.1` ACs (lines 945–957):**
   - **Fix `FR32` route order:** change `/demonstracao/receitas-variaveis, /demonstracao/receitas-fixas` → `/demonstracao/receitas-fixas, /demonstracao/receitas-variaveis`.
   - Add ACs for: neutral skeleton during `/api/v1/auth/me` + offline demo release on network error/timeout; `404` prefix segregation (unauth keeps demo shell; auth redirects to `/`); visitor avatar menu (`"Contas"`, `"Categorias"`, `"Entrar com Google"`, `"Voltar ao login"`, no `"Sair"`); immediate discard of demo engine, isolated `QueryClient`, and `monthStore.reset()` on all exits without `F5`; `RequiresDependencies` prefix-safe automatic return; `<Toaster>` repositioned outside `DemoBanner`; dynamic `<title>` per mode (including `/login`); `Login Card` 2-button skeleton; and route-transition `<h1>`/live-region focus.
5. **`Story 10.2` ACs (lines 959–970):**
   - Add `DemoRestoreModal` confirmation flow (initial focus `"Cancelar"`, focus return to `"Restaurar exemplo"`, canonical Toast, `monthStore.reset()`, stay on valid route or redirect `404` → `/demonstracao/consolidacao`).
   - Clarify `F5` resets clean in `M0` without `beforeunload`, **preserving the current `/demonstracao/*` route** when unauthenticated (or redirecting to `/` if authenticated in another tab).
   - Specify `ON DELETE RESTRICT` returning `ApiError (400)` with **exact link count** summed across the 4 movement collections while keeping `aureus-backend-api/` untouched in Epic 10.
   - Reference `createDemoSeed(M0)` composition (3 accounts with `"Reserva"` free, 4 landing categories, `M-2` fixed items, `M+3`/`M+4` payoff jump, long installment with `> 2`-line observation) and `AD-20`/`AD-21` verification (5 golden cases `GC-1`–`GC-5`, Vitest zero-API/zero-storage spies + Oxlint rule, and 2–3 surgical Playwright smoke scenarios in `aureus-e2e/`).
