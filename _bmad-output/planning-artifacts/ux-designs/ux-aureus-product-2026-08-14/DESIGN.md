---
name: Aureus
description: Aplicação web responsiva de gestão financeira pessoal (projeção 24 meses, lançamentos mensais e Modo Demonstração sem login em /demonstracao/*), construída sobre Tailwind CSS v4.
status: final
updated: "2026-12-15"
sources:
  - ../../product/prd.md
  - ../../product/brief.md
  - ../../epics.md
  - ../../roteiro-epicos-v1-finalizacao.md
  - ../../architecture/architecture-projeto-aureus-docs-2026-08-14/ARCHITECTURE-SPINE.md
  - ../ux-aureus-landing-2026-12-08/EXPERIENCE.md
colors:
  primary: "#004d40"
  primary-light: "#00695c"
  secondary: "#ffb300"
  surface-base: "#f8f9fa"
  surface-raised: "#ffffff"
  surface-muted: "#f3f4f6"
  surface-sep: "#eef0f2"
  text-primary: "#212529"
  text-heading: "#1a1a2e"
  text-secondary: "#6c757d"
  text-muted: "#5a6268"
  icon-decorative: "#9ca3af"
  border-default: "#dee2e6"
  border-subtle: "#e5e7eb"
  border-light: "#f3f4f6"
  border-control: "#767e86"
  accent-blue: "#2563eb"
  accent-red: "#dc2626"
  accent-rose: "#9f1239"
  positive: "#15803d"
  positive-bg: "#dcfce7"
  positive-text: "#064e3b"
  negative: "#dc2626"
  negative-bg: "#ffe4e6"
  negative-text: "#881337"
  amber-bg: "#fef3c7"
  amber-border: "#f59e0b"
  amber-text: "#78350f"
  teal-bg: "#ccfbf1"
  teal-text: "#134e4a"
  toast-bg: "#1a1a2e"
  skeleton-base: "#e5e7eb"
  skeleton-subtle: "#f3f4f6"
typography:
  display:
    fontFamily: "'Plus Jakarta Sans', system-ui, sans-serif"
    fontSize: "2rem"
    fontWeight: "700"
    lineHeight: "1.2"
  heading:
    fontFamily: "'Plus Jakarta Sans', system-ui, sans-serif"
    fontSize: "1.5rem"
    fontWeight: "700"
    lineHeight: "1.25"
  heading-mobile:
    fontFamily: "'Plus Jakarta Sans', system-ui, sans-serif"
    fontSize: "1.25rem"
    fontWeight: "700"
    lineHeight: "1.25"
  body:
    fontFamily: "'Plus Jakarta Sans', system-ui, sans-serif"
    fontSize: "0.875rem"
    fontWeight: "400"
    lineHeight: "1.5"
  input-mobile:
    fontFamily: "'Plus Jakarta Sans', system-ui, sans-serif"
    fontSize: "1rem"
    fontWeight: "400"
    lineHeight: "1.5"
  label:
    fontFamily: "'Plus Jakarta Sans', system-ui, sans-serif"
    fontSize: "0.75rem"
    fontWeight: "600"
    lineHeight: "1.4"
  numeric:
    fontFamily: "'Plus Jakarta Sans', system-ui, sans-serif"
    fontSize: "0.8125rem"
    fontWeight: "500"
    lineHeight: "1.4"
rounded:
  sm: "8px"
  md: "12px"
  lg: "16px"
  full: "9999px"
spacing:
  "1": "4px"
  "2": "8px"
  "3": "12px"
  "4": "16px"
  "6": "24px"
  "8": "32px"
  gutter-mobile: "16px"
  demo-banner-min-height: "44px"
  bottom-nav-height: "64px"
  touch-target-desktop-min: "24px"
  touch-target-min: "40px"
  menu-item-min: "44px"
  focus-ring-width: "2px"
  focus-ring-offset: "2px"
components:
  header:
    background: "transparent"
    brandColor: "{colors.primary}"
    dotColor: "{colors.secondary}"
    dropdownBg: "{colors.surface-raised}"
    dropdownRadius: "{rounded.sm}"
    demoAvatarBg: "{colors.amber-bg}"
    demoAvatarBorder: "{colors.amber-text}"
    demoAvatarForeground: "{colors.amber-text}"
  pill-navigation:
    background: "{colors.surface-raised}"
    border: "{colors.border-default}"
    radius: "{rounded.md}"
    foreground: "{colors.surface-raised}"
    activeConsolidaBg: "{colors.accent-blue}"
    activeDespesaBg: "{colors.accent-rose}"
    activeReceitaBg: "{colors.primary}"
  bottom-navigation:
    background: "{colors.surface-raised}"
    minHeight: "{spacing.bottom-nav-height}"
    inactiveColor: "{colors.text-muted}"
    activeConsolidaColor: "{colors.accent-blue}"
    activeDespesaColor: "{colors.accent-rose}"
    activeReceitaColor: "{colors.primary}"
    activeIndicatorHeight: "3px"
  login-card:
    background: "{colors.surface-raised}"
    radius: "{rounded.md}"
    titleSize: "{typography.display.fontSize}"
    buttonBg: "{colors.primary}"
    buttonHoverBg: "{colors.primary-light}"
    buttonForeground: "{colors.surface-raised}"
    secondaryButtonBg: "{colors.surface-raised}"
    secondaryButtonHoverBg: "{colors.surface-muted}"
    secondaryButtonBorder: "{colors.border-control}"
    secondaryButtonForeground: "{colors.text-heading}"
    buttonMinHeightMobile: "{spacing.touch-target-min}"
  demo-banner:
    background: "{colors.amber-bg}"
    border: "{colors.amber-border}"
    foreground: "{colors.amber-text}"
    minHeight: "{spacing.demo-banner-min-height}"
    actionRadius: "{rounded.sm}"
    restoreBg: "{colors.surface-raised}"
    restoreHoverBg: "{colors.surface-muted}"
    restoreBorder: "{colors.amber-text}"
    restoreForeground: "{colors.amber-text}"
    loginBg: "{colors.primary}"
    loginHoverBg: "{colors.primary-light}"
    loginForeground: "{colors.surface-raised}"
    actionMinHeightDesktop: "{spacing.touch-target-desktop-min}"
    actionMinHeightMobile: "{spacing.touch-target-min}"
  demo-restore-modal:
    background: "{colors.surface-raised}"
    cancelBorder: "{colors.border-control}"
    cancelForeground: "{colors.text-heading}"
    cancelHoverBg: "{colors.surface-muted}"
    confirmBg: "{colors.primary}"
    confirmHoverBg: "{colors.primary-light}"
    confirmForeground: "{colors.surface-raised}"
    minHeightMobile: "{spacing.touch-target-min}"
  page-action-button:
    radius: "{rounded.sm}"
    heightDesktop: "{spacing.8}"
    minHeightMobile: "{spacing.touch-target-min}"
    foreground: "{colors.surface-raised}"
    blueBg: "{colors.accent-blue}"
    redBg: "{colors.accent-red}"
    greenBg: "{colors.primary}"
  consolidacao-toolbar:
    controlBg: "{colors.surface-raised}"
    border: "{colors.border-control}"
    radius: "{rounded.sm}"
    buttonMinSizeDesktop: "{spacing.touch-target-desktop-min}"
    buttonMinSizeMobile: "{spacing.touch-target-min}"
  consolidacao-grid:
    background: "{colors.surface-raised}"
    headerBg: "{colors.surface-muted}"
    separatorBg: "{colors.surface-sep}"
    cellBorder: "{colors.border-light}"
    stickyBorder: "{colors.border-subtle}"
    radius: "{rounded.md}"
  data-block-card:
    background: "{colors.surface-raised}"
    border: "{colors.border-subtle}"
    radius: "{rounded.md}"
    receitasHeaderBg: "{colors.positive-bg}"
    despesasHeaderBg: "{colors.negative-bg}"
    categoriasHeaderBg: "{colors.amber-bg}"
    resumoHeaderBg: "{colors.teal-bg}"
  crud-table:
    background: "{colors.surface-raised}"
    headerBg: "{colors.surface-base}"
    border: "{colors.border-subtle}"
    desktopRadius: "{rounded.lg}"
  crud-mobile-card:
    background: "{colors.surface-raised}"
    border: "{colors.border-subtle}"
    radius: "{rounded.md}"
    padding: "{spacing.4}"
  global-filter-toggle:
    inactiveBg: "{colors.border-control}"
    despesaActiveBg: "{colors.accent-red}"
    receitaActiveBg: "{colors.primary}"
    radius: "{rounded.full}"
  form-input:
    background: "{colors.surface-raised}"
    border: "{colors.border-control}"
    radius: "{rounded.sm}"
    mobileFontSize: "{typography.input-mobile.fontSize}"
    errorBorder: "{colors.negative}"
  calculation-preview:
    radius: "{rounded.sm}"
    despesaBg: "{colors.negative-bg}"
    despesaText: "{colors.negative-text}"
    receitaBg: "{colors.teal-bg}"
    receitaText: "{colors.teal-text}"
  modal-bottom-sheet:
    background: "{colors.surface-raised}"
    desktopRadius: "{rounded.sm}"
    mobileTopRadius: "{rounded.lg}"
    backdrop: "rgba(0,0,0,0.4)"
  delete-confirm-modal:
    background: "{colors.surface-raised}"
    cancelBorder: "{colors.border-control}"
    cancelForeground: "{colors.text-heading}"
    cancelHoverBg: "{colors.surface-muted}"
    confirmBg: "{colors.negative}"
    confirmForeground: "{colors.surface-raised}"
    minHeightMobile: "{spacing.touch-target-min}"
  picker-dialog:
    background: "{colors.surface-raised}"
    border: "{colors.border-subtle}"
    radius: "{rounded.md}"
    cellMinSizeDesktop: "{spacing.touch-target-desktop-min}"
    cellMinSizeMobile: "{spacing.touch-target-min}"
    selectedConsolidaBg: "{colors.accent-blue}"
    selectedDespesaBg: "{colors.accent-red}"
    selectedReceitaBg: "{colors.primary}"
    selectedForeground: "{colors.surface-raised}"
    todayBg: "{colors.teal-bg}"
    todayBorder: "{colors.primary}"
    todayForeground: "{colors.teal-text}"
  action-menu:
    background: "{colors.surface-raised}"
    radius: "{rounded.sm}"
    itemMinHeight: "{spacing.menu-item-min}"
    deleteColor: "{colors.negative}"
    deleteHoverBg: "{colors.negative-bg}"
    deleteHoverColor: "{colors.negative-text}"
  empty-state-block:
    iconColor: "{colors.icon-decorative}"
    titleColor: "{colors.text-heading}"
    descriptionColor: "{colors.text-muted}"
  requires-dependencies:
    iconColor: "{colors.icon-decorative}"
    titleColor: "{colors.text-heading}"
    descriptionColor: "{colors.text-muted}"
    buttonRadius: "{rounded.sm}"
    buttonConsolidaBg: "{colors.accent-blue}"
    buttonDespesaBg: "{colors.accent-rose}"
    buttonReceitaBg: "{colors.primary}"
    buttonForeground: "{colors.surface-raised}"
  error-boundary:
    background: "{colors.surface-raised}"
    border: "{colors.border-subtle}"
    radius: "{rounded.md}"
    titleColor: "{colors.text-heading}"
    descriptionColor: "{colors.text-muted}"
    buttonBg: "{colors.primary}"
    buttonHoverBg: "{colors.primary-light}"
    buttonForeground: "{colors.surface-raised}"
  toast:
    background: "{colors.toast-bg}"
    color: "{colors.surface-raised}"
    focusRing: "{colors.surface-raised}"
    radius: "{rounded.sm}"
    successAccent: "{colors.positive}"
    errorAccent: "{colors.negative}"
  loading-skeleton:
    baseColor: "{colors.skeleton-base}"
    subtleColor: "{colors.skeleton-subtle}"
    cardRadius: "{rounded.md}"
    barRadius: "{rounded.sm}"
---

# Aureus — Design Spine

## Brand & Style

Aureus é uma aplicação web minimalista, objetiva e confiável de gestão financeira pessoal. Combina densidade analítica no desktop (matriz de projeção de 24 meses) com clareza tátil no celular (cartões verticais sem rolagem horizontal) e estende integralmente a mesma identidade ao Modo Demonstração sem login (`/demonstracao/*`), diferenciando o ambiente efêmero apenas por uma faixa informativa discreta no extremo topo do shell e pelo avatar de visitante — sem duplicar estilos ou componentes de tela. A linguagem visual parte de superfícies planas e limpas inspiradas em produtos diretos e legíveis, evitando ornamentos para que números e status falem primeiro.

Este documento herda o tema Tailwind CSS v4 de [index.css](../../../../aureus-frontend-web/src/index.css) (incluindo `--shadow-sm` e `--shadow-md`), define o contrato visual único e forma com [EXPERIENCE.md](EXPERIENCE.md) a fonte de verdade. Os deltas planejados sobre o `@theme` atual incluem: `--breakpoint-md` ajustado para `768px`, adição de `{rounded.lg}`, substituição do antigo `--radius-pill` por `{rounded.full}`, elevação de contraste em `--color-text-muted`, criação de `{colors.border-control}` com contraste mínimo de `3,0:1` e inclusão de `{colors.amber-border}` como filete decorativo do `DemoBanner`.

**Status de `mockups/`:** os três protótipos em `mockups/` ([Consolidação Desktop](mockups/consolidacao-desktop.html), [Consolidação Mobile](mockups/consolidacao-mobile.html) e [Despesas Mobile](mockups/registro-despesas-mobile.html)) permanecem exclusivamente como referência histórica de composição base; nenhum novo mockup HTML foi gerado para o Modo Demonstração (Épico 10), cujo contrato reside integralmente neste documento e em [EXPERIENCE.md](EXPERIENCE.md). Em caso de conflito com qualquer protótipo em `mockups/`, prevalecem este documento e [EXPERIENCE.md](EXPERIENCE.md).

## Colors

Todas as combinações de cores seguem a meta WCAG 2.2 AA (`>= 4,5:1` para texto normal e `>= 3,0:1` para texto grande, ícones informativos, bordas de controle e anéis de foco):

| Papel | Tokens | Uso e Contraste WCAG AA | Restrições |
| :--- | :--- | :--- | :--- |
| **Marca** | `{colors.primary}`, `{colors.primary-light}`, `{colors.secondary}` | Deep teal ancora identidade, botões primários (`9,83:1` com `{colors.surface-raised}`), receitas, confirmação de restauração, ação `"Entrar com Google"` no `DemoBanner` (fundo `{colors.primary}` com `8,83:1` contra `{colors.amber-bg}`) e hover em `{colors.primary-light}` (`6,61:1` com branco). | `{colors.secondary}` (âmbar) restringe-se a ornamentos como o ponto do logotipo — nunca em texto sobre claro nem com texto branco por cima. |
| **Semântica de Domínio** | `{colors.accent-blue}`, `{colors.accent-red}`, `{colors.accent-rose}` | `{colors.accent-blue}` (`5,17:1` com branco) identifica Consolidação, Contas e Categorias; `{colors.accent-red}` (`4,83:1`) e `{colors.accent-rose}` (`8,02:1`) identificam Despesas; `{colors.primary}` identifica Receitas. | Manter texto `{colors.surface-raised}` sobre preenchimentos sólidos de domínio. |
| **Superfícies e Bordas Estruturais** | `{colors.surface-base}`, `{colors.surface-raised}`, `{colors.surface-muted}`, `{colors.surface-sep}`, `{colors.border-default}`, `{colors.border-subtle}`, `{colors.border-light}` | Cartões e tabelas em `{colors.surface-raised}` sobre `{colors.surface-base}`; `{colors.surface-muted}` em cabeçalhos da matriz e hover de botões secundários (`15,50:1` com `{colors.text-heading}`; `8,24:1` com `{colors.amber-text}`); `{colors.surface-sep}` em separadores de bloco; `{colors.border-default}` / `{colors.border-subtle}` em contornos estruturais e `{colors.border-light}` nas divisórias internas da grade. | Nunca usar `{colors.border-subtle}` como borda única de controles interativos (`1,24:1` sobre branco). |
| **Texto e Ícones** | `{colors.text-primary}`, `{colors.text-heading}`, `{colors.text-secondary}`, `{colors.text-muted}`, `{colors.icon-decorative}` | `{colors.text-primary}` e `{colors.text-heading}` (`17,06:1` sobre branco) em conteúdo principal, títulos e rótulos secundários de botão; `{colors.text-secondary}` (`4,69:1`) exclusivamente sobre `{colors.surface-raised}`; `{colors.text-muted}` (`>= 5,64:1` inclusive sobre `{colors.surface-muted}`) em abas inativas, valores zerados, cabeçalhos de dias e estados vazios. | Nunca aplicar `{colors.text-secondary}` sobre `{colors.surface-base}` (`4,45:1`) ou `{colors.surface-muted}` (`4,26:1`); reservar `{colors.icon-decorative}` apenas a ícones decorativos (`aria-hidden="true"`). |
| **Bordas de Controle** | `{colors.border-control}` | Bordas de inputs, controles da `ConsolidacaoToolbar`, `"Testar sem login"`, botões `"Cancelar"` e trilho inativo de switches (`4,12:1` sobre branco; `3,91:1` sobre `{colors.surface-base}`). | Obrigatório (`>= 3,0:1`) em todo controle interativo sem preenchimento sólido de alto contraste. |
| **Estados Semânticos e Cabeçalhos** | `{colors.positive}`, `{colors.positive-bg}`, `{colors.positive-text}`, `{colors.negative}`, `{colors.negative-bg}`, `{colors.negative-text}`, `{colors.teal-bg}`, `{colors.teal-text}` | `{colors.positive}` (`>= 4,76:1` sobre branco e `{colors.surface-base}`) em saldos positivos; `{colors.negative}` (`>= 4,58:1` sobre branco e `{colors.surface-base}`) em erros e saldos negativos (sempre com sinal `-`); pares fundo/texto (`>= 7,97:1`) em cabeçalhos da Consolidação, `Calculation Preview`, estado hoje do `Picker Dialog` (`{colors.teal-bg}`/`{colors.teal-text}` em `8,41:1` com borda `{colors.primary}` em `8,73:1`) e hover de `"Excluir"` no `ActionMenu` (`{colors.negative-text}` sobre `{colors.negative-bg}`, `7,97:1`). | Sobre `{colors.surface-muted}` ou `{colors.surface-sep}`, usar `{colors.negative-text}` (`>= 8,37:1`) em vez de `{colors.negative}` (`4,39:1`). |
| **Modo Demonstração** | `{colors.amber-bg}`, `{colors.amber-border}`, `{colors.amber-text}` | `{colors.amber-text}` sobre `{colors.amber-bg}` (`8,15:1`) no `DemoBanner` e no cabeçalho de Categorias; `{colors.amber-text}` em texto/borda de `"Restaurar exemplo"` (`9,07:1` sobre branco) e no avatar visitante (`8,61:1` sobre `{colors.surface-base}`). | `{colors.amber-border}` (`1,93:1` sobre `{colors.amber-bg}`) restringe-se ao filete inferior decorativo do `DemoBanner` — nunca como texto nem borda única de controle interativo. |
| **Feedback e Skeletons** | `{colors.toast-bg}`, `{colors.skeleton-base}`, `{colors.skeleton-subtle}` | `{colors.toast-bg}` (`17,06:1` com `{colors.surface-raised}`) veste notificações `Toast` com acentos `{colors.positive}`/`{colors.negative}` pareados a ícone semântico; `{colors.skeleton-base}` e `{colors.skeleton-subtle}` vestem skeletons planos. | Dentro de `{colors.toast-bg}`, o anel de foco inverte obrigatoriamente para `{colors.surface-raised}` (`17,06:1`). |

## Typography

Plus Jakarta Sans (`{typography.body.fontFamily}`) é a única família tipográfica do produto; todos os tamanhos são emitidos em `rem` no CSS (equivalentes a `12px`–`32px` na raiz padrão de `16px`) para respeitar as preferências tipográficas do navegador e ampliação até `200%`:

- **Marca e exibição (`{typography.display.fontSize}`)**: título principal da tela de Login.
- **Títulos de página**: `{typography.heading.fontSize}` (peso `{typography.heading.fontWeight}`) no desktop (`>= 768px`) e `{typography.heading-mobile.fontSize}` no mobile (`< 768px`).
- **Corpo e rótulos**: `{typography.body.fontSize}` para corpo de texto e `{typography.label.fontSize}` (peso `{typography.label.fontWeight}`, piso tipográfico global) em cabeçalhos de bloco, rótulos de formulário, subtítulos de card, `Bottom Navigation` e texto compacto do `DemoBanner`.
- **Inputs no mobile (`< 768px`)**: `{typography.input-mobile.fontSize}` em campos de texto, numéricos e seletores para impedir zoom automático no iOS Safari.
- **Alinhamento numérico**: valores monetários e percentuais usam `{typography.numeric.fontSize}` (peso `{typography.numeric.fontWeight}`) com `font-variant-numeric: tabular-nums` herdado globalmente de `index.css`.

## Layout & Spacing

- **Breakpoint único de transição (`md = 768px`)**: viewports `>= 768px` preservam a matriz de 24 meses e as tabelas completas; viewports `< 768px` adotam layout de 1 coluna sem rolagem horizontal até o piso normativo de `320px`.
- **Meta viewport, `lang` e altura dinâmica (`100dvh`)**: o documento exige `<html lang="pt-BR">` e `<meta name="viewport" content="width=device-width, initial-scale=1.0, viewport-fit=cover" />` (habilitando `env(safe-area-inset-top)` e `env(safe-area-inset-bottom)` no iOS Safari). A tela `/login` usa `min-height: 100dvh` para rolar sem recorte sob zoom `200%` ou orientação paisagem; o shell principal usa `100dvh` (`flex-col`), alternando para `min-height: 100dvh` com rolagem no documento raiz (`<main>` em `overflow-y: visible`) em viewports de altura reduzida (`@media (max-height: 500px)`, como paisagem móvel ou zoom `200%`) para que `DemoBanner` e `Header` nunca esmaguem a área de leitura.
- **Fluxo do shell, `DemoBanner` e `Bottom Navigation`**: no Modo Demonstração, `DemoBanner` ocupa o extremo topo do shell em fluxo normal (`flex-shrink: 0`, com `padding-top: env(safe-area-inset-top)`), seguido por `Header` (`flex-shrink: 0`) e `<main id="main-content" tabindex="-1">` (`flex: 1; min-height: 0; overflow-y: auto`). No mobile (`< 768px`), a reserva inferior de `<main>` vincula-se dinamicamente à altura real da `Bottom Navigation` (`--bottom-nav-h`, piso `{spacing.bottom-nav-height}`, atualizada via `ResizeObserver` quando fixa, ou posicionada em fluxo `flex-shrink: 0` na base do shell) somada a `env(safe-area-inset-bottom)`.
- **Proteção contra foco oculto (`scroll-padding` e skip link)**: o primeiro elemento focável do shell (antes de `DemoBanner` e `Header`) é o skip link `"Pular para o conteúdo principal"` (`sr-only focus:not-sr-only`, `{colors.surface-raised}` sobre `{colors.primary}`) apontando para `#main-content`. O contêiner `<main>` aplica `scroll-padding-top` compatível com cabeçalhos `sticky` internos (piso `{spacing.4}`) e, em `< 768px`, `scroll-padding-bottom: calc(var(--bottom-nav-h) + env(safe-area-inset-bottom) + {spacing.4})`; quando a rolagem passa ao documento raiz (`max-height: 500px`), `html` aplica `scroll-padding-top` cobrindo qualquer cabeçalho `sticky` ativo e `scroll-padding-bottom: calc(var(--bottom-nav-h) + env(safe-area-inset-bottom) + {spacing.4})` caso a `Bottom Navigation` permaneça fixa (ou posiciona a barra em fluxo `flex-shrink: 0`).
- **Escala de espaçamento e alvos táteis**: escala em múltiplos de `4px` (`{spacing.1}` a `{spacing.8}`) com respiro lateral mobile `{spacing.gutter-mobile}`. Piso mínimo universal de alvo interativo: `{spacing.touch-target-desktop-min}` no desktop (`>= 768px`) e `{spacing.touch-target-min}` no mobile (`< 768px`), com itens de menu em `{spacing.menu-item-min}` — cobrindo explicitamente switches (área clicável expandida ao redor do trilho), `"Limpar data"`, `"Ver mais"`/`"Ver menos"`, ações do `DemoBanner`, botões fechar de diálogos/toasts e células/acionadores de `Picker Dialog` e `ActionMenu`.
- **Contenção de overflow horizontal (`320px`)**: `overflow-x: clip` na raiz, `min-width: 0` nos filhos flex e `flex-wrap: wrap` nos grupos de controle (`DemoBanner`, linha 1 da `ConsolidacaoToolbar` e toolbars de CRUD) garantem `scrollWidth <= innerWidth` em todas as rotas de `320px` até desktop e sob zoom `200%`.
- **Anéis de foco**: contorno visível padrão na cor do domínio com espessura `{spacing.focus-ring-width}` e deslocamento `{spacing.focus-ring-offset}` (cor de deslocamento branca sobre botões coloridos; nos controles do `DemoBanner`, contorno `{colors.primary}` com cor de deslocamento `{colors.amber-bg}`, `8,83:1`; dentro de `Toast`, contorno invertido `{colors.surface-raised}` com deslocamento `{colors.toast-bg}`, `17,06:1`; em botões dentro de contêineres com `overflow: hidden`, anel interno com `outline-offset: -2px`).

## Elevation & Depth

Design plano com profundidade contida:

- `DemoBanner` permanece totalmente plano em fluxo (`border-bottom: 1px solid {colors.amber-border}`, sem sombra flutuante), reforçando discrição e evitando competir com o `Header`.
- Cartões, toolbars e navegação em pill usam `shadow-sm` herdado de `index.css` com bordas de `1px` (`{colors.border-subtle}` em contêineres; `{colors.border-control}` em controles interativos).
- A `Bottom Navigation` mobile usa sombra ascendente sutil (`0 -2px 10px rgba(0,0,0,0.05)`) para destacar a transição sobre os cards em rolagem.
- Camada de backdrop escurecido (`{components.modal-bottom-sheet.backdrop}`) e elevação destacada (`shadow-xl` / `shadow-2xl`) restringem-se a elementos sobrepostos ao conteúdo: modais, bottom sheets (`Modal / Bottom Sheet`, `DeleteConfirmModal`, `DemoRestoreModal`), diálogos de seleção e menus via portal.

## Shapes

- Inputs, botões (incluindo ações do `DemoBanner`), menus e toasts: `{rounded.sm}`.
- Cards de login, cards mobile, blocos de dados, fallback de `ErrorBoundary` e diálogos de seleção: `{rounded.md}`.
- Contêiner de tabela no desktop e cantos superiores de bottom sheets no mobile: `{rounded.lg}`.
- Avatares (autenticado e visitante de demonstração), switches e badges de parcela/status: `{rounded.full}`.

## Components

Os tokens individuais de cor, raio e dimensão estão declarados em `components:` no frontmatter YAML (na mesma ordem das 24 entradas abaixo):

| Componente | Especificação Visual |
| :--- | :--- |
| **Header** | Barra superior transparente; logotipo `"Aureus"` à esquerda (`{colors.primary}`) com ponto `{colors.secondary}`, navegação central no desktop e avatar circular (`{rounded.full}`) à direita com menu dropdown `{colors.surface-raised}` (`{rounded.sm}`). No modo autenticado exibe foto Google ou monograma sobre `{colors.primary}`; no Modo Demonstração exibe avatar visitante em `{colors.amber-bg}` com borda `1px` e ícone/monograma `"D"` em `{colors.amber-text}`. |
| **Pill Navigation** | Barra horizontal central no `Header` (`>= 768px`), fundo `{colors.surface-raised}`, borda `{colors.border-default}`, `{rounded.md}`. Aba ativa usa `{colors.accent-blue}`, `{colors.accent-rose}` ou `{colors.primary}` com texto `{colors.surface-raised}` (composição base em [Consolidação Desktop](mockups/consolidacao-desktop.html), atualizada com os tokens vigentes). |
| **Bottom Navigation** | Barra inferior exclusiva de `< 768px`, fundo `{colors.surface-raised}`, altura mínima `{spacing.bottom-nav-height}` somada a `env(safe-area-inset-bottom)` e crescimento flexível sob quebra de linha/zoom `200%`. 5 abas com ícone e rótulo compacto (`{typography.label.fontSize}`, até 2 linhas com `overflow-wrap: break-word` e `hyphens: auto`), indicador independente de cor no topo da aba ativa (`{components.bottom-navigation.activeIndicatorHeight}` + negrito nas cores ativas de domínio) e `{colors.text-muted}` nas inativas. |
| **Login Card** | Cartão centralizado em `{colors.surface-raised}` (`{rounded.md}`, `shadow-md`, largura máxima `400px` com margem `{spacing.gutter-mobile}` no mobile), título em `{typography.display.fontSize}` (`{colors.primary}`), subtítulo `{colors.text-secondary}` e dois botões empilhados em largura total (gap `{spacing.3}`): primário `"Entrar com Google"` (`{colors.primary}`) e secundário `"Testar sem login"` (`{colors.surface-raised}`, borda `{colors.border-control}`, texto `{colors.text-heading}`, `{rounded.sm}`). |
| **DemoBanner** | Faixa horizontal plana no extremo topo do shell de demonstração (`min-height: {spacing.demo-banner-min-height}`), fundo `{colors.amber-bg}` e texto `{colors.amber-text}`. Desktop (`>= 768px`): linha única com `flex-wrap`, aviso à esquerda e botões à direita. Mobile (`< 768px`): layout compacto em `2+` linhas com `flex-wrap`, aviso na primeira faixa e botões `"Restaurar exemplo"` (fundo branco, borda/texto `{colors.amber-text}`) e `"Entrar com Google"` (`{colors.primary}`) abaixo. |
| **DemoRestoreModal** | Variação do `Modal / Bottom Sheet` em `{colors.surface-raised}` com título em `{colors.text-heading}`, aviso explicativo em `{colors.text-muted}`, botão `"Cancelar"` (borda `{colors.border-control}`, texto `{colors.text-heading}`, hover `{colors.surface-muted}`) e botão primário `"Restaurar exemplo"` em `{colors.primary}` com texto `{colors.surface-raised}`. |
| **Page Action Button** | Botão de criação no cabeçalho dos 6 cadastros: `{rounded.sm}`, texto `{colors.surface-raised}` sobre `{colors.accent-blue}`, `{colors.accent-red}` ou `{colors.primary}`, altura `{spacing.8}` no desktop e mínima `{spacing.touch-target-min}` no mobile. |
| **ConsolidacaoToolbar** | Controles com fundo `{colors.surface-raised}`, borda `{colors.border-control}` e `{rounded.sm}`. Desktop: linha única com título, controle de mês, `"Mês Atual"` e switch `"Ocultar tudo"`. Mobile: linha 1 com `flex-wrap` (título, `"Mês Atual"` e switch); linha 2 com barra de mês em largura total e botões `<` e `>` no mínimo `{spacing.touch-target-min}`. |
| **Consolidacao Grid (24 Meses)** | Tabela desktop (`>= 768px`) em `{colors.surface-raised}` (`{rounded.md}`), cabeçalho de anos/meses em `{colors.surface-muted}`, primeira coluna sticky com borda `{colors.border-subtle}`, divisórias internas `{colors.border-light}`, separadores de bloco `{colors.surface-sep}`, células numéricas em `{typography.numeric.fontSize}` com `tabular-nums` e barra de rolagem horizontal acoplada abaixo das colunas mensais (referência de estrutura em [Consolidação Desktop](mockups/consolidacao-desktop.html)). |
| **Data Block Card** | Cartão vertical mobile (`< 768px`) em `{colors.surface-raised}` com borda `{colors.border-subtle}` e `{rounded.md}`. Faixa de cabeçalho temática (`{colors.teal-bg}`, `{colors.positive-bg}`, `{colors.negative-bg}` ou `{colors.amber-bg}`) com ícone de expandir/recolher e total opcional à direita (referência base em [Consolidação Mobile](mockups/consolidacao-mobile.html), atualizada sem faixa de swipe). |
| **CRUD Table** | Tabela de desktop (`>= 768px`) em contêiner `{colors.surface-raised}` (`{rounded.lg}`), cabeçalho sticky em `{colors.surface-base}`, divisórias `{colors.border-subtle}` e última coluna de ações sticky à direita. |
| **CRUD Mobile Card** | Cartão vertical de 1 coluna (`< 768px`) em `{colors.surface-raised}`, borda `{colors.border-subtle}`, `{rounded.md}`, padding `{spacing.4}`. Topo com descrição à esquerda e valor em `tabular-nums`, badge `{rounded.full}` e `ActionMenu` no canto superior direito; metadados e observações abaixo (referência de lista em [Despesas Mobile](mockups/registro-despesas-mobile.html), descartando formulário inline e botões de rodapé). |
| **Global Filter Toggle** | Switch `{rounded.full}` com rótulo `"Ver Todos"`, trilho `{colors.border-control}` quando inativo e `{colors.accent-red}` ou `{colors.primary}` quando ativo, com área clicável expandida até o piso de alvo mínimo. |
| **Form Input** | Campo `{colors.surface-raised}` com borda `1px` `{colors.border-control}` e `{rounded.sm}`. Fonte `{typography.input-mobile.fontSize}` no mobile e `{typography.body.fontSize}` no desktop. Hover com realce sutil da borda; foco na cor do domínio; erro com borda `{colors.negative}` e mensagem inline abaixo. |
| **Calculation Preview** | Bloco informativo inline nos formulários de lançamentos variáveis (`{rounded.sm}`), fundo `{colors.negative-bg}` / texto `{colors.negative-text}` (despesas) ou `{colors.teal-bg}` / `{colors.teal-text}` (receitas). |
| **Modal / Bottom Sheet** | Desktop (`>= 768px`): janela centralizada `{rounded.sm}` sobre backdrop escurecido. Mobile (`< 768px`): bottom sheet ancorado na base, largura `100%`, cantos superiores `{rounded.lg}`, altura máxima `92dvh`, cabeçalho fixo, corpo rolável e rodapé com `env(safe-area-inset-bottom)`. |
| **DeleteConfirmModal** | Variação do `Modal / Bottom Sheet` em `{colors.surface-raised}` destacando nome do item em `{colors.text-primary}`, botão `"Cancelar"` (borda `{colors.border-control}`, texto `{colors.text-heading}`, hover `{colors.surface-muted}`) e botão destrutivo em `{colors.negative}` com texto `{colors.surface-raised}` (`>= {spacing.touch-target-min}` no mobile). |
| **Picker Dialog** | Desktop: popover via portal (`{rounded.md}`, `shadow-2xl`, células de no mínimo `{spacing.touch-target-desktop-min}`). Mobile (`< 768px`): diálogo/sheet compacto dentro de `calc(100vw - 2 * {spacing.gutter-mobile})` e `100dvh`, com células de no mínimo `{spacing.touch-target-min}` (na grade de 7 colunas do `DatePicker` entre `320px` e `359px`, usa largura total `100vw` com padding lateral `{spacing.2}` ou escala a largura das células até `36px`, mantendo altura `{spacing.touch-target-min}` e zero rolagem horizontal). Dia/mês selecionado usa cor sólida do domínio (`{colors.accent-blue}` / `{colors.accent-red}` / `{colors.primary}`) com texto `{colors.surface-raised}`; dia/mês atual usa `{colors.teal-bg}` com texto `{colors.teal-text}` e borda `{colors.primary}`. |
| **ActionMenu** | Botão acionador `>= {spacing.touch-target-desktop-min}` no desktop e `>= {spacing.touch-target-min}` no mobile. Menu via portal em `{colors.surface-raised}`, `{rounded.sm}`, itens `"Editar"` (`{colors.text-primary}`) e `"Excluir"` (`{colors.negative}`, hover/foco com fundo `{colors.negative-bg}` e texto `{colors.negative-text}`) com altura mínima `{spacing.menu-item-min}`. |
| **Empty State Block** | Bloco centralizado com ícone `{colors.icon-decorative}` (`48px`), título `{colors.text-heading}`, descrição `{colors.text-muted}` e botão primário na cor do domínio. |
| **RequiresDependencies** | Bloco centralizado no `<main>` com ícone `{colors.icon-decorative}`, título `{colors.text-heading}`, explicação `{colors.text-muted}` e botões de cadastro (`{rounded.sm}`, texto `{colors.surface-raised}`) na cor do domínio (`{colors.accent-blue}`, `{colors.accent-rose}` ou `{colors.primary}`). |
| **ErrorBoundary** | Cartão centralizado de recuperação em `{colors.surface-raised}` (`{rounded.md}`, borda `{colors.border-subtle}`, `shadow-sm`), título `{colors.text-heading}`, mensagem `{colors.text-muted}` e botão primário `"Tentar novamente"` em `{colors.primary}` (hover `{colors.primary-light}`, texto `{colors.surface-raised}`, `{rounded.sm}`). |
| **Toast** | Notificação flutuante `{colors.toast-bg}` com texto `{colors.surface-raised}` (`{rounded.sm}`), borda lateral semântica (`{colors.positive}` ou `{colors.negative}`) pareada a ícone semântico distinto e botão fechar acessível com anel de foco invertido `{colors.surface-raised}`. Posicionada no canto inferior direito no desktop (`bottom: {spacing.6}; right: {spacing.6}`) e centralizada acima da `Bottom Navigation` no mobile (`bottom: calc(var(--bottom-nav-h) + env(safe-area-inset-bottom) + {spacing.4})`, largura máxima `calc(100vw - 2 * {spacing.gutter-mobile})`), sem encobrir o `DemoBanner`, `Header` ou área segura superior. |
| **Loading Skeleton** | Blocos planos em `{colors.skeleton-base}` e `{colors.skeleton-subtle}` com cantos `{rounded.sm}` (barras/botões), `{rounded.md}` (cards) ou `{rounded.full}` (avatares/badges), pulso suave sem gradientes. No `Login Card`, reserva espaço proporcional para título, subtítulo e os dois botões empilhados. |

## Do's and Don'ts

| Fazer | Não Fazer |
| :--- | :--- |
| Alinhar valores monetários e percentuais à direita com `tabular-nums`. | Usar fontes proporcionais sem `tabular-nums` em colunas ou totais. |
| Usar superfícies planas em cinza neutro (`animate-pulse`) para skeletons. | Usar gradientes coloridos ou efeito shimmer deslizante. |
| Parear cor com sinalização independente (texto em erros, sinal `-` em negativos, ícone em `Toast`, barra superior + negrito na `Bottom Navigation`). | Depender apenas de cor para indicar erro, saldo negativo, tipo de `Toast` ou aba ativa. |
| Exigir `<html lang="pt-BR">`, `viewport-fit=cover`, `100dvh` (com `min-height: 100dvh` em `/login` e `max-height: 500px`), `--bottom-nav-h` dinâmico, `scroll-padding-top/bottom` e `Toast` na base fora do `DemoBanner`. | Fixar `100vh`, travar `padding-bottom` em `64px` estático, posicionar `Toast` sobre o `DemoBanner` ou permitir foco oculto sob barras fixas/sticky. |
| Usar `min-height`, `rem` na tipografia e `flex-wrap` em `DemoBanner`, `ConsolidacaoToolbar` e toolbars CRUD para suportar reflow em `320px` e zoom de `200%`. | Fixar altura rígida ou largura sem quebra de linha que gere overflow horizontal em `320px` ou corte controles sob zoom. |
| Aplicar `{typography.input-mobile.fontSize}` nos inputs em `< 768px` e pisos de alvo `{spacing.touch-target-desktop-min}` (desktop) / `{spacing.touch-target-min}` (mobile). | Deixar inputs abaixo de `1rem` no iOS Safari provocando zoom automático no foco ou controles abaixo de `24×24px`. |
| Garantir contraste `>= 4,5:1` em textos e `>= 3,0:1` em bordas de controle (`{colors.border-control}`, `{colors.amber-text}`), restringindo `{colors.text-secondary}` a `{colors.surface-raised}` e usando `{colors.negative-text}` sobre fundos coloridos/cinzas. | Usar `{colors.amber-border}`, `{colors.secondary}` ou `{colors.border-subtle}` como borda única de controle interativo, aplicar `{colors.text-secondary}` sobre `{colors.surface-base}`/`{colors.surface-muted}` ou usar `{colors.primary}` como foco sobre `{colors.toast-bg}`. |
