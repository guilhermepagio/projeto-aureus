---
name: Aureus
description: Aplicação web responsiva de gestão financeira pessoal (projeção 24 meses e lançamentos mensais), construída sobre Tailwind CSS v4.
status: final
updated: "2026-12-01"
sources:
  - ../../product/prd.md
  - ../../product/brief.md
  - ../../epics.md
  - ../../roteiro-epicos-v1-finalizacao.md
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
  amber-text: "#78350f"
  teal-bg: "#ccfbf1"
  teal-text: "#134e4a"
  toast-bg: "#1a1a2e"
  skeleton-base: "#e5e7eb"
  skeleton-subtle: "#f3f4f6"
typography:
  display:
    fontFamily: "'Plus Jakarta Sans', system-ui, sans-serif"
    fontSize: "32px"
    fontWeight: "700"
    lineHeight: "1.2"
  heading:
    fontFamily: "'Plus Jakarta Sans', system-ui, sans-serif"
    fontSize: "24px"
    fontWeight: "700"
    lineHeight: "1.25"
  heading-mobile:
    fontFamily: "'Plus Jakarta Sans', system-ui, sans-serif"
    fontSize: "20px"
    fontWeight: "700"
    lineHeight: "1.25"
  body:
    fontFamily: "'Plus Jakarta Sans', system-ui, sans-serif"
    fontSize: "14px"
    fontWeight: "400"
    lineHeight: "1.5"
  input-mobile:
    fontFamily: "'Plus Jakarta Sans', system-ui, sans-serif"
    fontSize: "16px"
    fontWeight: "400"
    lineHeight: "1.5"
  label:
    fontFamily: "'Plus Jakarta Sans', system-ui, sans-serif"
    fontSize: "12px"
    fontWeight: "600"
    lineHeight: "1.4"
  numeric:
    fontFamily: "'Plus Jakarta Sans', system-ui, sans-serif"
    fontSize: "13px"
    fontWeight: "500"
    fontVariantNumeric: "tabular-nums"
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
  bottom-nav-height: "64px"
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
    activeIndicatorHeight: "3px"
  login-card:
    background: "{colors.surface-raised}"
    radius: "{rounded.md}"
    titleSize: "{typography.display.fontSize}"
    buttonBg: "{colors.primary}"
    buttonHoverBg: "{colors.primary-light}"
    buttonForeground: "{colors.surface-raised}"
  page-action-button:
    radius: "{rounded.sm}"
    minHeightMobile: "{spacing.touch-target-min}"
    foreground: "{colors.surface-raised}"
    blueBg: "{colors.accent-blue}"
    redBg: "{colors.accent-red}"
    greenBg: "{colors.primary}"
  consolidacao-toolbar:
    controlBg: "{colors.surface-raised}"
    border: "{colors.border-subtle}"
    radius: "{rounded.sm}"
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
  form-input:
    background: "{colors.surface-raised}"
    border: "{colors.border-control}"
    radius: "{rounded.sm}"
    mobileFontSize: "{typography.input-mobile.fontSize}"
    errorBorder: "{colors.negative}"
  modal-bottom-sheet:
    background: "{colors.surface-raised}"
    desktopRadius: "{rounded.sm}"
    mobileTopRadius: "{rounded.lg}"
    backdrop: "rgba(0,0,0,0.4)"
  delete-confirm-modal:
    background: "{colors.surface-raised}"
    cancelBorder: "{colors.border-control}"
    confirmBg: "{colors.negative}"
    confirmForeground: "{colors.surface-raised}"
    minHeightMobile: "{spacing.touch-target-min}"
  picker-dialog:
    background: "{colors.surface-raised}"
    border: "{colors.border-subtle}"
    radius: "{rounded.md}"
    cellMinSizeMobile: "{spacing.touch-target-min}"
    selectedBg: "{colors.primary}"
    selectedForeground: "{colors.surface-raised}"
  action-menu:
    background: "{colors.surface-raised}"
    radius: "{rounded.sm}"
    itemMinHeight: "{spacing.menu-item-min}"
    deleteColor: "{colors.negative}"
  global-filter-toggle:
    inactiveBg: "{colors.border-control}"
    despesaActiveBg: "{colors.accent-red}"
    receitaActiveBg: "{colors.primary}"
    radius: "{rounded.full}"
  calculation-preview:
    radius: "{rounded.sm}"
    despesaBg: "{colors.negative-bg}"
    despesaText: "{colors.negative-text}"
    receitaBg: "{colors.teal-bg}"
    receitaText: "{colors.teal-text}"
  empty-state-block:
    iconColor: "{colors.icon-decorative}"
    titleColor: "{colors.text-heading}"
    descriptionColor: "{colors.text-muted}"
  requires-dependencies:
    iconColor: "{colors.icon-decorative}"
    titleColor: "{colors.text-heading}"
    descriptionColor: "{colors.text-muted}"
    buttonRadius: "{rounded.sm}"
  toast:
    background: "{colors.toast-bg}"
    color: "{colors.surface-raised}"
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

Aureus é uma aplicação web minimalista, objetiva e confiável de gestão financeira pessoal. Combina densidade analítica no desktop (matriz de projeção de 24 meses) com clareza tátil no celular (cartões verticais sem rolagem lateral). A linguagem visual parte de superfícies planas e limpas inspiradas em produtos diretos e legíveis, evitando ornamentos para que números e status falem primeiro.

Este documento herda o tema Tailwind CSS v4 de [index.css](../../../../aureus-frontend-web/src/index.css) (incluindo `--shadow-sm` e `--shadow-md`), define o contrato visual único e forma com [EXPERIENCE.md](EXPERIENCE.md) a fonte de verdade. Os deltas planejados sobre o `@theme` atual incluem: `--breakpoint-md` ajustado para `768px`, adição de `{rounded.lg}`, substituição do antigo `--radius-pill` por `{rounded.full}`, elevação de contraste em `--color-text-muted` e criação de borda de controle com contraste mínimo de 3:1. Em caso de conflito com os protótipos históricos em `mockups/`, prevalecem os spines.

## Colors

Todas as combinações de texto seguem meta WCAG 2.2 AA (`>= 4,5:1` para texto normal e `>= 3,0:1` para texto grande, ícones informativos e bordas de controle):

- **Marca (`{colors.primary}`, `{colors.primary-light}`, `{colors.secondary}`)**: deep teal para identidade, botão de login e receitas, com `{colors.primary-light}` em hover de botões primários; `{colors.secondary}` (âmbar) fica restrito a elementos decorativos como o ponto do logotipo ou combinada a texto escuro (`{colors.amber-text}` sobre `{colors.amber-bg}`), nunca sobre branco para texto nem com texto branco por cima.
- **Semântica de Domínio**: `{colors.accent-blue}` identifica Consolidação, Contas e Categorias; `{colors.accent-red}` e `{colors.accent-rose}` identificam Despesas; `{colors.primary}` identifica Receitas.
- **Superfícies e Separação (`{colors.surface-base}`, `{colors.surface-raised}`, `{colors.surface-muted}`, `{colors.surface-sep}`)**: cartões e tabelas brancos sobre fundo `{colors.surface-base}`, com `{colors.surface-muted}` nos cabeçalhos neutros da matriz, `{colors.surface-sep}` nas faixas separadoras entre blocos, `{colors.border-default}` / `{colors.border-subtle}` em contornos estruturais e `{colors.border-light}` nas divisórias internas da grade.
- **Texto e Ícones (`{colors.text-primary}`, `{colors.text-heading}`, `{colors.text-secondary}`, `{colors.text-muted}`, `{colors.icon-decorative}`)**: `{colors.text-primary}` e `{colors.text-heading}` para conteúdo principal e títulos; `{colors.text-secondary}` para rótulos secundários sobre branco; `{colors.text-muted}` (`>= 4,5:1` inclusive sobre `{colors.surface-muted}`) para abas inativas da barra inferior, valores zerados, cabeçalhos de dias e descrições de estados vazios; `{colors.icon-decorative}` reservado apenas a ícones puramente decorativos (`aria-hidden="true"`).
- **Controles e Estados (`{colors.border-control}`, `{colors.positive}`, `{colors.negative}`, `{colors.skeleton-base}`)**: `{colors.border-control}` (`>= 3,0:1` sobre branco) em bordas de inputs e trilho inativo de switches; `{colors.positive}` (`>= 4,5:1` sobre branco e `{colors.surface-base}`) em saldos positivos; `{colors.negative}` em erros (com texto descritivo) e valores negativos (com sinal `-` explícito); `{colors.skeleton-base}` e `{colors.skeleton-subtle}` em esqueletos planos; `{colors.positive-bg}` / `{colors.positive-text}`, `{colors.negative-bg}` / `{colors.negative-text}`, `{colors.amber-bg}` / `{colors.amber-text}` e `{colors.teal-bg}` / `{colors.teal-text}` nos cabeçalhos temáticos da Consolidação e blocos de pré-visualização.

## Typography

Plus Jakarta Sans (`{typography.body.fontFamily}`) é a única família tipográfica do produto:

- **Marca e exibição (`{typography.display.fontSize}`)**: título principal da tela de Login.
- **Títulos de página**: `{typography.heading.fontSize}` (peso `{typography.heading.fontWeight}`) no desktop (`>= 768px`) e `{typography.heading-mobile.fontSize}` no mobile (`< 768px`).
- **Corpo e rótulos**: `{typography.body.fontSize}` no desktop e `{typography.label.fontSize}` (peso `{typography.label.fontWeight}`) em cabeçalhos de bloco, rótulos de formulário e subtítulos de card.
- **Inputs no mobile (`< 768px`)**: `{typography.input-mobile.fontSize}` em campos de texto, numéricos e seletores para impedir zoom automático no iOS Safari.
- **Alinhamento numérico**: valores monetários e percentuais aplicam `tabular-nums` (`{typography.numeric.fontVariantNumeric}`).

## Layout & Spacing

- **Breakpoint único de transição (`md = 768px`)**: viewports `>= 768px` preservam a matriz de 24 meses e as tabelas completas; viewports `< 768px` adotam layout de 1 coluna com zero rolagem horizontal.
- **Meta viewport, altura dinâmica e área segura**: o documento exige `<meta name="viewport" content="width=device-width, initial-scale=1.0, viewport-fit=cover" />` para ativar `env(safe-area-inset-bottom)` no iOS Safari. Shell principal e Login usam `100dvh` para evitar cortes ou rolagem oculta sob a barra do navegador móvel, reservando margem inferior de `calc({spacing.bottom-nav-height} + env(safe-area-inset-bottom))` acima da barra fixa.
- **Margens e alvos táteis**: escala de espaçamento em múltiplos de `4px` (`{spacing.1}` a `{spacing.8}`), respiro lateral mobile `{spacing.gutter-mobile}`, `overflow-x: clip` na raiz garantindo `scrollWidth <= innerWidth`, controles clicáveis no celular com mínimo `{spacing.touch-target-min}` e itens de menu com mínimo `{spacing.menu-item-min}`.
- **Anéis de foco**: contorno visível padrão com espessura `{spacing.focus-ring-width}` e deslocamento `{spacing.focus-ring-offset}` na cor do domínio (com offset branco sobre botões coloridos).

## Elevation & Depth

Design plano com profundidade contida:

- Cartões, toolbars e navegação em pill usam `shadow-sm` herdado de `index.css` com bordas de `1px` (`{colors.border-subtle}`).
- A `Bottom Navigation` mobile usa sombra ascendente sutil (`0 -2px 10px rgba(0,0,0,0.05)`) para destacar a transição sobre os cards em rolagem.
- Camada de backdrop escurecido (`rgba(0,0,0,0.4)`) e elevação destacada (`shadow-xl` / `shadow-2xl`) restringem-se a elementos sobrepostos ao conteúdo: modais, bottom sheets, diálogos de seleção e menus via portal.

## Shapes

- Inputs, botões, menus e toasts: `{rounded.sm}`.
- Cards de login, cards mobile, blocos de dados e diálogos de seleção: `{rounded.md}`.
- Contêiner de tabela no desktop e cantos superiores de bottom sheets no mobile: `{rounded.lg}`.
- Avatares, switches e badges de parcela/status: `{rounded.full}`.

## Components

| Componente | Especificação Visual |
| :--- | :--- |
| **Header** | Barra superior transparente; logotipo "Aureus" à esquerda (`{colors.primary}`) com ponto `{colors.secondary}`, navegação central no desktop e avatar circular à direita com menu dropdown `{colors.surface-raised}` (`{rounded.sm}`). |
| **Pill Navigation** | Barra horizontal central no header (`>= 768px`), fundo `{colors.surface-raised}`, borda `{colors.border-default}`, `{rounded.md}`. Aba ativa usa `{colors.accent-blue}`, `{colors.accent-rose}` ou `{colors.primary}` com texto `{colors.surface-raised}` (ver composição em [Consolidação Desktop](mockups/consolidacao-desktop.html), atualizado para cores atuais). |
| **Bottom Navigation** | Barra fixa inferior exclusiva de `< 768px`, fundo `{colors.surface-raised}`, altura mínima `{spacing.bottom-nav-height}` somada a `env(safe-area-inset-bottom)`. 5 abas com ícone e rótulo `10px`, indicador não cromático no topo da aba ativa (`{components.bottom-navigation.activeIndicatorHeight}` + negrito) e `{colors.text-muted}` nas inativas. |
| **Login Card** | Cartão centralizado em `{colors.surface-raised}` (`{rounded.md}`, `shadow-md`, largura máxima `400px` com margem `{spacing.gutter-mobile}` no mobile), título em `{typography.display.fontSize}` (`{colors.primary}`), subtítulo `{colors.text-secondary}` e botão OAuth em `{colors.primary}` com hover `{colors.primary-light}` e texto `{colors.surface-raised}`. |
| **Page Action Button** | Botão de criação no cabeçalho dos 6 cadastros: `{rounded.sm}`, texto `{colors.surface-raised}` sobre `{colors.accent-blue}`, `{colors.accent-red}` ou `{colors.primary}`, altura `32px` no desktop e mínima `{spacing.touch-target-min}` no mobile. |
| **ConsolidacaoToolbar** | Desktop: linha única com título, controle de mês, "Mês Atual" e switch "Ocultar tudo". Mobile: duas linhas — título + "Mês Atual" + switch compactos na linha 1; barra de mês em largura total com botões `<` e `>` de no mínimo `{spacing.touch-target-min}` na linha 2. |
| **Consolidacao Grid (24 Meses)** | Tabela desktop (`>= 768px`) em `{colors.surface-raised}` (`{rounded.md}`), cabeçalho de anos/meses em `{colors.surface-muted}`, primeira coluna sticky com borda `{colors.border-subtle}`, divisórias internas `{colors.border-light}`, separadores de bloco `{colors.surface-sep}`, células em `{typography.numeric.fontVariantNumeric}` e barra de rolagem horizontal acoplada abaixo das colunas mensais (referência de estrutura em [Consolidação Desktop](mockups/consolidacao-desktop.html)). |
| **Data Block Card** | Cartão vertical mobile (`< 768px`) em `{colors.surface-raised}` com borda `{colors.border-subtle}` e `{rounded.md}`. Faixa de cabeçalho temática (`{colors.teal-bg}`, `{colors.positive-bg}`, `{colors.negative-bg}` ou `{colors.amber-bg}`) com ícone de expandir/recolher e total opcional à direita (referência base em [Consolidação Mobile](mockups/consolidacao-mobile.html), atualizado sem faixa de swipe). |
| **CRUD Table** | Tabela de desktop (`>= 768px`) em contêiner `{colors.surface-raised}` (`{rounded.lg}`), cabeçalho sticky em `{colors.surface-base}`, divisórias `{colors.border-subtle}` e última coluna de ações sticky à direita. |
| **CRUD Mobile Card** | Cartão vertical de 1 coluna (`< 768px`) em `{colors.surface-raised}`, borda `{colors.border-subtle}`, `{rounded.md}`, padding `{spacing.4}`. Topo com descrição à esquerda e valor em `tabular-nums`, badge `{rounded.full}` e `ActionMenu` no canto superior direito; metadados e observações abaixo (referência de lista em [Despesas Mobile](mockups/registro-despesas-mobile.html), descartando formulário inline e botões de rodapé). |
| **Global Filter Toggle** | Switch `{rounded.full}` com rótulo "Ver Todos", trilho `{colors.border-control}` quando inativo e `{colors.accent-red}` ou `{colors.primary}` quando ativo. |
| **Form Input** | Campo `{colors.surface-raised}` com borda `1px` `{colors.border-control}` e `{rounded.sm}`. Fonte `{typography.input-mobile.fontSize}` no mobile e `{typography.body.fontSize}` no desktop. Hover com realce sutil da borda; foco na cor do domínio; erro com borda `{colors.negative}` e mensagem inline abaixo. |
| **Calculation Preview** | Bloco informativo inline nos formulários variáveis (`{rounded.sm}`), fundo `{colors.negative-bg}` / texto `{colors.negative-text}` (despesas) ou `{colors.teal-bg}` / `{colors.teal-text}` (receitas). |
| **Modal / Bottom Sheet** | Desktop (`>= 768px`): janela centralizada `{rounded.sm}` sobre backdrop escurecido. Mobile (`< 768px`): bottom sheet ancorado na base, largura `100%`, cantos superiores `{rounded.lg}`, altura máxima `92dvh`, cabeçalho fixo, corpo rolável e rodapé com `env(safe-area-inset-bottom)`. |
| **DeleteConfirmModal** | Variação do `Modal / Bottom Sheet` em `{colors.surface-raised}` destacando nome do item em `{colors.text-primary}`, botão cancelar com borda `{colors.border-control}` e botão destrutivo em `{colors.negative}` com texto `{colors.surface-raised}` (`>= {spacing.touch-target-min}` no mobile). |
| **Picker Dialog** | Desktop: popover via portal (`{rounded.md}`, `shadow-2xl`). Mobile (`< 768px`): diálogo/sheet compacto dentro de `calc(100vw - 2rem)` e `100dvh`, com células mínimas `{spacing.touch-target-min}`. Dia/mês selecionado usa cor sólida do domínio (`{colors.primary}` / `{colors.accent-red}` / `{colors.accent-blue}`) com texto `{colors.surface-raised}`; dia/mês atual usa fundo suave com borda destacada. |
| **ActionMenu** | Botão acionador `>= {spacing.touch-target-min}` no mobile. Menu via portal em `{colors.surface-raised}`, `{rounded.sm}`, itens "Editar" (`{colors.text-primary}`) e "Excluir" (`{colors.negative}`) com altura mínima `{spacing.menu-item-min}`. |
| **Empty State Block** | Bloco centralizado com ícone `{colors.icon-decorative}` (`48px`), título `{colors.text-heading}`, descrição `{colors.text-muted}` e botão primário na cor do domínio. |
| **RequiresDependencies** | Bloco centralizado no `<main>` com ícone `{colors.icon-decorative}`, título `{colors.text-heading}`, explicação `{colors.text-muted}` e botões de cadastro (`{rounded.sm}`) na cor do domínio. |
| **Toast** | Notificação flutuante `{colors.toast-bg}` com texto `{colors.surface-raised}` (`{rounded.sm}`) e borda lateral semântica (`{colors.positive}` para sucesso, `{colors.negative}` para erro). Centralizado no topo no mobile dentro de `calc(100vw - 2rem)` e no topo direito no desktop. |
| **Loading Skeleton** | Blocos planos em `{colors.skeleton-base}` e `{colors.skeleton-subtle}` com cantos `{rounded.sm}` (barras/botões), `{rounded.md}` (cards) ou `{rounded.full}` (avatares/badges), pulso suave sem gradientes. |

## Do's and Don'ts

| Fazer | Não Fazer |
| :--- | :--- |
| Alinhar valores monetários e percentuais à direita com `tabular-nums`. | Usar fontes proporcionais sem `tabular-nums` em colunas ou totais. |
| Usar superfícies planas em cinza neutro (`animate-pulse`) para skeletons. | Usar gradientes coloridos ou efeito shimmer deslizante. |
| Parear a cor de erro (borda vermelha) com texto explicativo abaixo do campo. | Depender apenas de cor vermelha para indicar erro ou saldo negativo. |
| Exigir `viewport-fit=cover`, `100dvh` e `env(safe-area-inset-bottom)`. | Fixar `100vh` ou margem inferior estática menor que a barra + área segura. |
| Aplicar `{typography.input-mobile.fontSize}` nos inputs em `< 768px`. | Deixar inputs com `14px` no iOS Safari provocando zoom automático no foco. |
| Garantir contraste `>= 4,5:1` em textos e `>= 3,0:1` em bordas de controle. | Usar cinzas claros em rótulos de barra inferior ou bordas quase invisíveis. |
