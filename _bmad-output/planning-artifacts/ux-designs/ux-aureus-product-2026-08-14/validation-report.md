# Validation Report — Aureus (Épico 8)

- **DESIGN.md:** `_bmad-output/planning-artifacts/ux-designs/ux-aureus-product-2026-08-14/DESIGN.md`
- **EXPERIENCE.md:** `_bmad-output/planning-artifacts/ux-designs/ux-aureus-product-2026-08-14/EXPERIENCE.md`
- **Run at:** `2026-12-01T00:09:30-03:00`

## Overall verdict

O par de spines atualizado para o Épico 8 (`DESIGN.md` e `EXPERIENCE.md`) define de forma sólida e implementável o contrato mobile (`< 768px`), a remoção do swipe na Consolidação, a anatomia dos cards dos 6 CRUDs e os Loading Skeletons (`UX-DR15`). Contudo, como contrato completo do produto (`status: final`), apresenta cobertura **thin** de fluxos (todos os 5 Key Flows são apenas mobile, deixando de fora o onboarding de dependências UJ-1, Logout e a matriz desktop de 24 meses) e lacunas de severidade **high** na ausência de metas de contraste WCAG e de especificação visual para `DeleteConfirmModal`, `RequiresDependencies` e `Login Card`.

A lente independente de acessibilidade e ergonomia mobile reprovou o conjunto atual para aceite imediato (4 achados críticos e 10 altos combinados entre lacunas de especificação e código pré-Épico 8): destacam-se pares de cores abaixo de `4,5:1` (`#16a34a`, `#9ca3af`, `#ffb300` e bordas `#dee2e6`), falta de `viewport-fit=cover` para `env(safe-area-inset-bottom)` no iOS, contradição entre `role="grid"` e `scope` na matriz 24 meses, e problemas reais de foco/teclado nos componentes atuais (`DatePicker`/`MonthPicker` dentro de `Modal`, `BlockHeader`, switch `Ver Todos`). As lentes editoriais (`structure` e `prose`) sugerem 9 ajustes estruturais (~229 palavras a menos) e 29 ajustes de precisão e terminologia.

## Category verdicts

- Flow coverage — thin
- Token completeness — adequate
- Component coverage — adequate
- State coverage — adequate
- Visual reference coverage — adequate
- Bloat & overspecification — adequate
- Inheritance discipline — adequate
- Shape fit — adequate
- Extra reviewer: Accessibility & Mobile Ergonomics — Reprovado (4 critical, 10 high, 5 medium, 2 low)
- Extra reviewer: Editorial Structure — 9 recomendações (-229 palavras líquidas, -5,0%)
- Extra reviewer: Editorial Prose — 29 achados (24 correções objetivas, 5 `Considere:`)

## Findings by severity

### Critical (4 — Accessibility & Code Readiness)

**[Accessibility]** — `DatePicker` e `MonthPicker` dentro de `Modal` quebram `Tab` e fecham o modal pai com `Escape` (`Modal.tsx` L128–187; `DatePicker.tsx`; `MonthPicker.tsx`; `EXPERIENCE.md` L62, L93)
Os pickers não movem o foco para o portal nem isolam `Escape` antes do listener de `Modal`; `Tab` fica preso atrás do popover e `Esc` fecha o formulário inteiro.
Fix: Mover foco para dentro do portal, aplicar focus trap próprio, interceptar `Escape` na fase de captura e restaurar o foco ao gatilho.

**[Accessibility]** — `BlockHeader` usa `<tr role="button">` sem teclado e falta semântica acessível nos cards mobile (`ConsolidacaoGrid.tsx` L64–93; `BlocoCategorias.tsx`; `BlocoResumo.tsx`; `EXPERIENCE.md` L56, L95)
`<tr role="button">` sem `tabIndex` impede uso por teclado e corrompe a semântica de linha tabular; falta especificar `<button aria-expanded aria-controls>` dentro de headings nos 4 cards mobile de Consolidação.
Fix: Inserir `<button type="button" aria-expanded aria-controls>` dentro de `<th scope="row">` no desktop e em headings nos cards mobile.

**[Accessibility]** — Ausência de `viewport-fit=cover` anula `env(safe-area-inset-bottom)` no iOS Safari (`index.html` L6; `DESIGN.md`; `EXPERIENCE.md`)
Sem `viewport-fit=cover` na meta tag `viewport`, `env(safe-area-inset-bottom)` avalia sempre como `0px` em iPhones com barra de gestos.
Fix: Exigir `width=device-width, initial-scale=1.0, viewport-fit=cover` em `index.html` e nas specs.

**[Accessibility / Pré-Épico 8 Código]** — Breakpoint `769px`, `<main overflow-hidden>`, ausência de bottom sheet e `grid-cols-2` no código atual (`index.css` L24, L43; `App.tsx` L35; `Modal.tsx`; `MovimentacaoVariavelFormModal.tsx`)
O código atual pré-Épico 8 ainda usa `--breakpoint-md: 769px`, `min-h-screen`, `pb-[80px]` estático, modais sem bottom sheet e grids de 2 colunas no celular.
Fix: Executar os contratos do Épico 8 e alinhar `--breakpoint-md` para `768px`.

### High (15 — 5 Rubric, 10 Accessibility)

**[Flow coverage]** — Ausência de Key Flow para UJ-1 (`RequiresDependencies` / onboarding inicial) e FR37 (Logout) (`EXPERIENCE.md §Key Flows` L112–119)
`Flow 0` presume Contas e Categorias já cadastradas e não documenta o fluxo de saída pelo menu do avatar.
Fix: Adicionar fluxo cobrindo primeiro acesso bloqueado → cadastro de Conta/Categoria → desbloqueio e Logout.

**[Flow coverage]** — Ausência de Key Flow para a jornada principal Desktop (`>= 768px`, UJ-5, matriz 24m e `BlocoCategorias`) (`EXPERIENCE.md §Key Flows` L112–148)
Todos os fluxos atuais ocorrem exclusivamente em viewport mobile (`< 768px`).
Fix: Incluir pelo menos um Key Flow desktop cobrindo matriz 24 meses, skeleton parcial e transição para `CRUD Table`.

**[Token completeness / Accessibility]** — Falta de metas WCAG e contraste insuficiente em `positive` (`#16a34a` = 3,30:1), `text-muted` (`#9ca3af` = 2,54:1), `secondary` (`#ffb300` = 1,79:1) e bordas `#dee2e6`/`#d1d5db` (1,30:1–1,47:1) (`DESIGN.md`; `index.css`; `Navigation.tsx`; `BlocoResumo.tsx`; inputs)
Rótulos `10px` da `Bottom Navigation`, valores positivos, bordas de inputs e variantes de navegação violam WCAG 1.4.3 / 1.4.11.
Fix: Declarar metas `>= 4,5:1` (texto) e `>= 3,0:1` (UI/bordas) em `DESIGN.md`; trocar inativos da barra inferior para `#6b7280`/`#5a6268`, usar verde `>= 4,5:1` (`#15803d` ou `positive-text`) para texto positivo, restringir âmbar a decorativo/fundo escuro e elevar bordas de inputs/switches para `>= 3,0:1`.

**[Component coverage]** — Faltam especificações visuais próprias para `DeleteConfirmModal`, `RequiresDependencies` e `Login Card` (`DESIGN.md §Components`; `EXPERIENCE.md §Component Patterns`)
`DeleteConfirmModal` e `RequiresDependencies` ficam fundidos em linhas compostas de `EXPERIENCE.md` e `Login Card` não possui entrada em nenhuma das tabelas de componentes.
Fix: Criar entradas dedicadas para os três componentes em `DESIGN.md` e `EXPERIENCE.md`.

**[Accessibility]** — Contradição na matriz 24 meses (`role="grid"` misturado com `scope` e sem navegação por setas) (`EXPERIENCE.md` L95; `ConsolidacaoGrid.tsx`)
Misturar `role="grid"` e `scope` sem `roving tabindex` / setas quebra a experiência em leitores de tela; além disso, `BlockSep` não tem `aria-hidden="true"`.
Fix: Adotar semântica nativa de `<table>` (`<caption class="sr-only">`, `<th scope="col/colgroup/row">`) para tabela somente leitura ou completar o padrão WAI-ARIA `grid`.

**[Accessibility]** — Dropdown/logo de `Header.tsx`, anéis `focus-visible` ausentes (`DeleteConfirmModal`, `ActionMenu`, botões primários, `ConsolidacaoToolbar`), botão limpar aninhado no `DatePicker`, switch `Ver Todos` violando WCAG 2.5.3, inputs `sm:text-sm` e alvos de `18px–32px` (5 achados altos em `review-accessibility.md`)
Componentes atuais suprimem `focus-visible`, aninham elementos interativos, usam `sm:text-sm` (640px) provocando auto-zoom no iOS e deixam botões/células abaixo de `40×40px`.
Fix: Padronizar `text-base md:text-sm`, anéis `focus-visible:ring-2 focus-visible:ring-offset-2`, alvos `>= 40px` (`44px` em menus) e semântica correta nos switches e botões.

### Medium (16 — 11 Rubric, 5 Accessibility)

- **[Flow coverage]** `Flow 4` intitula-se editar/excluir, mas só exclui e mistura Despesas Variáveis com bloqueio referencial de Contas/Categorias (`EXPERIENCE.md` L143–148).
- **[Token completeness]** Conflito de nome `text-muted` (`#9ca3af` em `DESIGN.md` vs `#6c757d` em `index.css` L12).
- **[Component coverage]** `Consolidacao Grid (24 Meses)` sem linha dedicada nas tabelas de componentes.
- **[State coverage]** Omissão de erro de API em `POST`/`PUT` dentro de modais, erro OAuth (`?error=true`), sessão expirada (`401`) e risco de flash de skeleton autenticado em `/` para usuário deslogado.
- **[State coverage]** Regra de bloco vazio/omissão de zeros na Consolidação (`EXPERIENCE.md` L77) não restrita explicitamente a `< 768px`.
- **[Visual reference coverage]** Links de `mockups/` concentrados no topo sem vínculos inline nas seções e escopo superado.
- **[Bloat & overspecification]** `EXPERIENCE.md` duplica valores CSS/px já definidos em `DESIGN.md`.
- **[Inheritance discipline]** Nomes de componentes variam entre `DESIGN.md` e `EXPERIENCE.md`, e falta tabela explícita de deltas sobre o `@theme` de `index.css`.
- **[Shape fit]** `EXPERIENCE.md` omite a seção `## Inspiration & Anti-patterns` (ativada por `brief.md` e `.memlog.md`).
- **[Accessibility]** `Toaster` atual diverge do tema escuro da spec e não define persistência acessível/fechamento manual para erros.
- **[Accessibility]** `Bottom Navigation` depende de cor/peso a `10px` (WCAG 1.4.1) e fixa `h-[64px]` rígido.
- **[Accessibility]** Faltam `aria-expanded`/`aria-controls`/`aria-label` contextual em `"Ver mais"` / `"Ver menos"` e limite de um `role="status"` por região de skeleton (evitando anúncios duplicados).
- **[Accessibility]** `ContaFormModal` e estados de erro de carregamento omitem `role="alert"`, `aria-invalid` e `aria-describedby`.
- **[Accessibility]** Falta suporte a `prefers-reduced-motion` em `index.css`, `Toast` e `scrollTo({ behavior: 'smooth' })`.

### Low (8 — 6 Rubric, 2 Accessibility)

- **[Token completeness / Bloat]** 5 tokens YAML sem consumidor em `DESIGN.md`, omissão de `foreground` em `pill-navigation`/`page-action-button` e repetição de literais px/hex na prosa.
- **[Component coverage]** Faltam estado `hover` em `Form Input`, cores de dia/mês selecionado/hoje em `Picker Dialog`, diferenciação sucesso/erro em `Toast` e separação de `Calculation Preview` em `EXPERIENCE.md`.
- **[State coverage]** Faltam estado Offline e exibição da contagem de vínculos ao bloquear exclusão de Conta/Categoria.
- **[Visual reference coverage]** Precedência sobre `mockups/` declarada duas vezes.
- **[Inheritance discipline]** Pequenas variações de rótulos (`Data Compra` vs `Data da Compra`, `Valor Parcela` vs `Valor da Parcela`).
- **[Accessibility]** `DESIGN.md` não formaliza tokens de anel de foco (`outline`/`ring-offset`); `DeleteConfirmModal` não passa `ariaDescribedBy`; ícones decorativos em botões rotulados omitem `aria-hidden="true"`.

## Editorial findings (no severity — structure & prose)

- **`structure` (`review-structure.md`):** 9 recomendações (-229 palavras líquidas, -5,0% do par): condensar CSS/px em `EXPERIENCE.md`, extrair `Data Block Card` e `CRUD Mobile Card` para listas abaixo da tabela, unificar `Interaction Primitives` sem dupla proibição de swipe, mover `RequiresDependencies` para `State Patterns`, adicionar abertura em `§Key Flows` e confirmar destino dos tokens ociosos.
- **`prose` (`review-prose.md`):** 29 achados (24 correções objetivas e 5 `Considere:`): eliminar tautologia em `Do's and Don'ts`, corrigir modificadores deslocados/gerúndios soltos, explicitar termos não definidos (`BlocoCategorias`, `Movimentações`, `simples`, `UX-DR14`) e unificar grafia (`Empty State Block`, `shell`, `badge`, `skeleton(s)`, `menu via portal`, `expandir/recolher`, nomes de campos).

## Reviewer files

- `review-rubric.md`
- `review-accessibility.md`
- `review-structure.md`
- `review-prose.md`
