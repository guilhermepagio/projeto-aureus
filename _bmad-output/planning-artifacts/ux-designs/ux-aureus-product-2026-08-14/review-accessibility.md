# Revalidação de Acessibilidade — WCAG 2.2 Nível AA (Aureus Product UX Spines)

- **Data:** 2026-12-15 (pós-correção — Reviewer Gate `bmad-ux`)
- **Escopo reauditado:** `DESIGN.md` (392 linhas), `EXPERIENCE.md` (255 linhas) e `.memlog.md` (41 linhas), verificando o fechamento integral de **A01–A14** do ciclo anterior e a ausência de regressões ou novos defeitos WCAG 2.2 AA (incluindo os novos contratos de `ErrorBoundary`, rotas `404`, `Toast` na base, `100dvh` / `max-height: 500px`, `--bottom-nav-h`, reflow em `320px` e `Picker Dialog`).
- **Padrão de referência:** W3C WCAG 2.2 Níveis A e AA + ARIA Authoring Practices Guide (APG).
- **Veredito Final WCAG 2.2 AA:** **Aprovado com ressalvas menores (sem bloqueios `critical` ou `high`)** — todos os **14 achados originais (A01–A14)** foram sanados integralmente nos dois spines (incluindo os 8 `high`, 5 `medium` e 1 `low`), e todas as combinações de cores dos 24 componentes atendem matematicamente `>= 4,5:1` (texto) e `>= 3,0:1` (bordas/foco). Restam apenas **3 achados remanescentes/emergentes** de baixa complexidade (`1 medium` e `2 low`: ajuste geométrico do `DatePicker` de 7 colunas em `320px–359px`, `scroll-padding-bottom` no `html` sob `max-height: 500px` caso a `Bottom Navigation` permaneça fixa, e coerência de `<h1>` quando `RequiresDependencies` ou `ErrorBoundary` renderizam isoladamente).

## Resumo por Severidade (Pós-Correção)

| Severidade | Ciclo Anterior | Remanescentes / Novos | IDs Ativos |
| :--- | :---: | :---: | :--- |
| `critical` | 0 | **0** | — |
| `high` | 8 (A01–A08) | **0** | — |
| `medium` | 5 (A09–A13) | **1** | R01 |
| `low` | 1 (A14) | **2** | R02, R03 |
| **Total** | **14** | **3** | **R01–R03** |

---

## Matriz de Verificação de Fechamento (A01–A14)

| ID | Severidade Anterior | Critérios WCAG 2.2 | Status | Evidência da Correção nos Spines |
| :--- | :---: | :--- | :---: | :--- |
| **A01** | `high` | 2.4.11 | **Sanado** | `Toast` reposicionado fora da faixa superior: canto inferior direito no desktop (`bottom: {spacing.6}; right: {spacing.6}`) e centralizado acima da `Bottom Navigation` no mobile (`bottom: calc(var(--bottom-nav-h) + env(safe-area-inset-bottom) + {spacing.4})`), sem encobrir `DemoBanner`, `"Restaurar exemplo"`, `Header` ou `safe-area-inset-top` (`DESIGN.md` L379, L389; `EXPERIENCE.md` L109, L247, L254). |
| **A02** | `high` | 1.4.4, 1.3.4, 2.4.11 | **Sanado** *(ver R02)* | `/login` usa `min-height: 100dvh`; shell alterna para `min-height: 100dvh` com `<main>` em `overflow-y: visible` sob `@media (max-height: 500px)` (paisagem móvel e zoom `200%`); reserva inferior e `scroll-padding-bottom` vinculados dinamicamente a `--bottom-nav-h` (`ResizeObserver` quando fixa ou fluxo `flex-shrink: 0`) + `env(safe-area-inset-bottom)` (`DESIGN.md` L328–330, L389). *(Ressalva menor `low` em R02 para `scroll-padding-bottom` no `html` se a barra permanecer `position: fixed` sob `max-height: 500px`.)* |
| **A03** | `high` | 1.4.10 | **Sanado** *(ver R01)* | Piso normativo de Reflow atualizado para **`320px`** em ambos os spines; `flex-wrap: wrap` exigido no `DemoBanner` (`2+` linhas), linha 1 da `ConsolidacaoToolbar` e toolbars de CRUD; rótulos compactos oficiais da `Bottom Navigation` definidos (`"Resumo"`, `"Desp. Variáveis"`, `"Desp. Fixas"`, `"Rec. Fixas"`, `"Rec. Variáveis"`) com `overflow-wrap: break-word` e `hyphens: auto` (`DESIGN.md` L327, L332, L359, L361, L364, L390; `EXPERIENCE.md` L79, L89, L172, L180, L188). *(A redução do piso para `320px` expôs conflito pontual no `DatePicker` de 7 colunas × `40px`, registrado em R01.)* |
| **A04** | `high` | 1.4.11, 1.4.3, 2.4.7 | **Sanado** | `consolidacao-toolbar.border` atualizado para `{colors.border-control}` (`4,12:1` no branco; `3,91:1` em `surface-base`); `action-menu` recebeu `deleteHoverBg: {colors.negative-bg}` e `deleteHoverColor: {colors.negative-text}` (`7,97:1`) com guarda de `{colors.negative-text}` (`>= 8,37:1`) sobre `surface-muted`/`surface-sep`; `toast.focusRing` invertido para `{colors.surface-raised}` (`17,06:1`) e `outline-offset: -2px` exigido em contêineres com `overflow: hidden` (`DESIGN.md` L175, L252–253, L279, L310–313, L333, L375, L379, L392). |
| **A05** | `high` | 2.4.1 | **Sanado** | Skip link `"Pular para o conteúdo principal"` especificado como primeiro elemento focável do shell (antes de `DemoBanner` e `Header`), em `sr-only focus:not-sr-only`, `{colors.surface-raised}` sobre `{colors.primary}` (`9,83:1`), apontando para `<main id="main-content" tabindex="-1">` (`DESIGN.md` L329–330; `EXPERIENCE.md` L161). |
| **A06** | `high` | 2.1.1 | **Sanado** | Todo contêiner de tabela com `overflow-x: auto` (`Consolidacao Grid (24 Meses)` e `CRUD Table`) recebe `tabindex="0"`, `role="region"` e `aria-label` descritivo, habilitando rolagem horizontal via `ArrowLeft`/`ArrowRight` (`EXPERIENCE.md` L165, L176, L237). |
| **A07** | `high` | 1.3.1, 3.3.1, 3.3.2, 2.4.3 | **Sanado** | Formulários exigem `<label htmlFor>` (ou `aria-labelledby` em pickers), `aria-required="true"`, `aria-invalid="true"`, `aria-describedby` vinculado à mensagem inline, foco automático no primeiro campo inválido ao bloquear envio e reserva de `role="alert"` a erro pontual no `blur` ou sumário único sem múltiplos `role="alert"` simultâneos (`EXPERIENCE.md` L100, L139, L163, L219). |
| **A08** | `high` | 4.1.2, 1.3.1, 2.5.3 | **Sanado** | `<nav aria-label="Navegação principal">` com `aria-current="page"` nas abas e em `"Contas"`/`"Categorias"` ativos; `aria-haspopup="menu"`, `aria-expanded`, `aria-controls`, `role="menu"` e `role="menuitem"` no `Header` e `ActionMenu`; nomes acessíveis em avatar autenticado (`"Menu da conta"`, foto `alt=""`), avatar demo (`"Menu de demonstração"`), `ActionMenu` (`"Ações para [Descrição]"`), `<`/`>` (`"Mês anterior"`/`"Próximo mês"`) e `Mês Ano` (`aria-haspopup="dialog"`, `aria-expanded`); `Label in Name` garantido na `Bottom Navigation` e em `"Ver mais — [Descrição]"` / `"Ver menos — [Descrição]"` (`EXPERIENCE.md` L87, L89, L94, L105, L161, L163–164). |
| **A09** | `medium` | 1.4.1, 2.2.1, 4.1.3 | **Sanado** | `Toast` pareia borda lateral a ícone semântico distinto; toasts de erro permanecem visíveis até dispensa explícita (ou pausados em `hover`/`focus-within`) **e** exibem sempre botão fechar (`aria-label="Fechar notificação"`); `Toaster` mantém live region pré-montada (`role="status"`/`aria-live="polite"` para sucesso; `role="alert"`/`aria-live="assertive"` para erro) sem roubar foco; `Calculation Preview` anuncia via `aria-live="polite"` + `aria-atomic="true"` com debounce (`DESIGN.md` L313, L379, L388; `EXPERIENCE.md` L101, L109, L166, L168). |
| **A10** | `medium` | 2.5.8 | **Sanado** | Criado token `spacing.touch-target-desktop-min: "24px"` (além de `40px` mobile e `44px` em itens de menu) aplicado a `demo-banner`, `consolidacao-toolbar`, `picker-dialog`, `action-menu` e como regra global cobrindo explicitamente switches (área clicável expandida), `"Limpar data"`, `"Ver mais"`/`"Ver menos"`, ações do `DemoBanner` e botões fechar de diálogos/toasts (`DESIGN.md` L98–100, L154, L177, L238, L331, L369, L374–375, L391). |
| **A11** | `medium` | 2.4.3, 2.1.1 | **Sanado** | Fallback determinístico pós-exclusão definido (`ActionMenu` do próximo item → anterior → `Empty State Block` ou `Page Action Button`); foco inicial em `"Cancelar"` em `DeleteConfirmModal` e `DemoRestoreModal`; `aria-disabled="true"` + `aria-busy="true"` durante mutações; `aria-describedby` restrito aos diálogos de confirmação; *roving tabindex* (`Arrow*`, `Home`, `End`, `PageUp`, `PageDown`) e `aria-current="date"` / `aria-pressed="true"` (`aria-selected="true"`) no `Picker Dialog` (`EXPERIENCE.md` L92, L102–103, L154, L162–163, L230–231, L247). |
| **A12** | `medium` | 3.1.1, 2.4.2, 1.3.1, 2.4.6 | **Sanado** *(ver R03)* | `<html lang="pt-BR">` obrigatório; `<title>` dinâmico diferenciando modo autenticado, demonstração e `404`; logotipo do `Header` em `<a>` (nunca `<h1>`); hierarquia `<h1>` único por rota → `<h2>`; foco no `<h1>` (`tabindex="-1"`) ou anúncio em live region nas trocas de rota SPA (`DESIGN.md` L328, L389; `EXPERIENCE.md` L87, L160). *(Ressalva `low` em R03 quanto a `RequiresDependencies` e `ErrorBoundary` quando renderizam sem `<h1>` pai.)* |
| **A13** | `medium` | 2.1.1, 1.4.13 | **Sanado** | `CRUD Table` substituiu a dependência exclusiva do atributo `title` pelo toggle acessível inline `"Ver mais"` / `"Ver menos"` (`aria-expanded`, `aria-controls`, `aria-label="Ver mais — [Descrição]"` / `"Ver menos — [Descrição]"`), acessível por teclado e tablets touch (`EXPERIENCE.md` L97, L164). |
| **A14** | `low` | 1.4.4, 1.4.3 | **Sanado** | Todos os tokens de `typography` convertidos para `rem` (`0.75rem` a `2rem`) no YAML e na seção `## Typography`; `{colors.text-secondary}` restringido formalmente a `{colors.surface-raised}` em `## Colors` e `## Do's and Don'ts`, proibindo uso sobre `{colors.surface-base}` e `{colors.surface-muted}` (`DESIGN.md` L47–82, L309, L317, L390, L392). |

---

## Revalidação Matemática de Contraste (Tokens Novos e Revisados)

Todos os pares alterados ou introduzidos na revisão (além dos pares já aprovados no ciclo anterior) foram recalculados pela fórmula normativa W3C de luminância relativa sobre `DESIGN.md` (L13–46) e **100% atendem WCAG 2.2 AA**:

| Par de Tokens (`FG` / `BG`) | Hex | Razão | Exigência WCAG AA | Status | Componente / Contexto |
| :--- | :--- | :---: | :---: | :---: | :--- |
| `border-control` / `surface-raised` | `#767e86` / `#ffffff` | **4,12:1** | `>= 3,0:1` | Conforme | Bordas da `ConsolidacaoToolbar`, inputs e botões secundários |
| `border-control` / `surface-base` | `#767e86` / `#f8f9fa` | **3,91:1** | `>= 3,0:1` | Conforme | Controles da `ConsolidacaoToolbar` e switches sobre fundo base |
| `negative-text` / `negative-bg` | `#881337` / `#ffe4e6` | **7,97:1** | `>= 4,5:1` | Conforme | Hover/foco de `"Excluir"` no `ActionMenu` |
| `negative-text` / `surface-muted` | `#881337` / `#f3f4f6` | **8,69:1** | `>= 4,5:1` | Conforme | Valores negativos sobre fundos cinza (`8,37:1` em `surface-sep`) |
| `surface-raised` / `toast-bg` | `#ffffff` / `#1a1a2e` | **17,06:1** | `>= 3,0:1` / `4,5:1` | Conforme | Texto e anel de foco invertido dentro do `Toast` |
| `teal-text` / `teal-bg` | `#134e4a` / `#ccfbf1` | **8,41:1** | `>= 4,5:1` | Conforme | Texto do estado "hoje" no `Picker Dialog` |
| `primary` / `teal-bg` | `#004d40` / `#ccfbf1` | **8,73:1** | `>= 3,0:1` | Conforme | Borda do estado "hoje" no `Picker Dialog` (`9,83:1` vs branco) |
| `text-heading` / `surface-raised` | `#1a1a2e` / `#ffffff` | **17,06:1** | `>= 4,5:1` | Conforme | Título do novo `ErrorBoundary` e `RequiresDependencies` |
| `text-muted` / `surface-raised` | `#5a6268` / `#ffffff` | **6,21:1** | `>= 4,5:1` | Conforme | Descrição do `ErrorBoundary`, `RequiresDependencies` e abas inativas |
| `surface-raised` / `primary` | `#ffffff` / `#004d40` | **9,83:1** | `>= 4,5:1` | Conforme | Botão `"Tentar novamente"` (`ErrorBoundary`) e skip link (`6,61:1` no hover `primary-light`) |
| `accent-blue` / `surface-raised` | `#2563eb` / `#ffffff` | **5,17:1** | `>= 4,5:1` | Conforme | Aba ativa Consolidação na `Bottom Navigation` (`accent-rose`: `8,02:1`; `primary`: `9,83:1`) |

*(Observação de precisão: `DESIGN.md` L311 cita `8,73:1` junto ao estado hoje do `Picker Dialog`, valor correspondente ao contraste da borda `{colors.primary}` sobre `{colors.teal-bg}`; o texto `{colors.teal-text}` sobre `{colors.teal-bg}` mede `8,41:1` — ambos amplamente conformes.)*

---

## Achados Remanescentes / Emergentes

### Severidade `medium`

#### R01 — Conflito geométrico no `DatePicker` mobile (7 colunas × `40px`) dentro de `calc(100vw - 2 * 16px)` em `320px`
- **Severidade:** `medium`
- **Critério WCAG 2.2:** SC 1.4.10 Reflow (AA)
- **Origem:** Interação nova introduzida ao reduzir o piso de reflow de `360px` para `320px` (A03) mantendo `picker-dialog.cellMinSizeMobile: "40px"` e largura externa `calc(100vw - 2 * {spacing.gutter-mobile})`.
- **Localização:** `DESIGN.md` (`spacing.gutter-mobile` L95, `spacing.touch-target-min` L99, `components.picker-dialog.cellMinSizeMobile` L239 e `## Components > Picker Dialog` L374).
- **Achado:** Em uma viewport de `320 CSS px`, o contêiner máximo declarado para o `Picker Dialog` mobile mede `320px - 32px = 288px`. Enquanto o `MonthPicker` (3–4 colunas) cabe com folga, a grade de 7 colunas semanais do `DatePicker` (`"Data da Compra"` em Despesas Variáveis) exige `7 × 40px = 280px` apenas para as células, restando apenas `8px` totais para padding interno do diálogo, gaps entre colunas e bordas. Qualquer padding interno padrão (`12px`–`16px` por lado) faz o calendário ultrapassar `288px` em viewports de `320px–359px`, gerando recorte da coluna de sábado ou rolagem horizontal.
- **Correção recomendada:** Em `DESIGN.md` L374, explicitar que, na faixa estreita `320px–359px`, o `DatePicker` adota largura total como bottom sheet (`100vw` com padding lateral compacto de `8px`) **ou** reduz proporcionalmente as células de dia até `36px` (`7 × 36px = 252px`, ainda muito acima do piso normativo WCAG 2.5.8 de `24×24px`), preservando zero overflow horizontal em `320px`.

---

### Severidade `low`

#### R02 — Omissão de `scroll-padding-bottom` no elemento `html` em `@media (max-height: 500px)` caso a `Bottom Navigation` permaneça `position: fixed`
- **Severidade:** `low`
- **Critério WCAG 2.2:** SC 2.4.11 Focus Not Obscured — Minimum (AA)
- **Origem:** Detalhe residual da correção de A02.
- **Localização:** `DESIGN.md` (`## Layout & Spacing`, linhas 328–330).
- **Achado:** `DESIGN.md` L329 permite manter a `Bottom Navigation` mobile como `position: fixed` (com `--bottom-nav-h`) ou em fluxo normal (`flex-shrink: 0`). Quando `@media (max-height: 500px)` ativa em viewports `< 768px` (ex.: `1280×720` com zoom `200%` = `640×360px` ou smartphone em paisagem `667×375px`), a rolagem passa de `<main>` (`overflow-y: visible`) para o documento raiz (`html`), tornando `scroll-padding-bottom` em `<main>` inativo. L330 exige `scroll-padding-top` em `html`, mas não menciona `scroll-padding-bottom` em `html` (nem desfixar a `Bottom Navigation` em `max-height: 500px`), o que pode encobrir foco na base da viewport caso a implementação mantenha a barra fixa.
- **Correção recomendada:** Em `DESIGN.md` L330, complementar a cláusula de `max-height: 500px` para exigir que `html` também aplique `scroll-padding-bottom: calc(var(--bottom-nav-h) + env(safe-area-inset-bottom) + {spacing.4})` quando a `Bottom Navigation` estiver fixa — ou determinar que a `Bottom Navigation` entre em fluxo normal (`flex-shrink: 0`) em `max-height: 500px`.

#### R03 — Nível de heading (`<h2>` sem `<h1>`) quando `RequiresDependencies` ou `ErrorBoundary` renderizam isoladamente
- **Severidade:** `low`
- **Critério WCAG 2.2:** SC 1.3.1 Info and Relationships (A) / SC 2.4.3 Focus Order (A) *(consistência interna do contrato)*
- **Origem:** Adição de `ErrorBoundary` e da regra de headings/foco SPA de A12.
- **Localização:** `EXPERIENCE.md` (`## Component Patterns > RequiresDependencies` L107, `ErrorBoundary` L108 e `## Accessibility Floor` L160).
- **Achado:** `EXPERIENCE.md` L160 define *"um único `<h1>` por rota ... seguido de `<h2>` em `Data Block Card`, `Empty State Block`, `RequiresDependencies`, `ErrorBoundary` e títulos de diálogo"* e orienta mover o foco ao `<h1>` nas transições de rota. Porém, quando `RequiresDependencies` bloqueia uma rota *"antes de montar a tela"* (L107) ou `ErrorBoundary` captura um erro na raiz (L108), não existe outro `<h1>` montado na página — deixando a tela apenas com `<h2>` e sem alvo `<h1>` para o foco de transição.
- **Correção recomendada:** Em `EXPERIENCE.md` L160, especificar que o título de `RequiresDependencies` e de `ErrorBoundary` usa `<h1>` quando substituírem o conteúdo completo da rota/aplicação (reservando `<h2>` apenas quando renderizados dentro de uma página que já mantém seu próprio `<h1>`).
