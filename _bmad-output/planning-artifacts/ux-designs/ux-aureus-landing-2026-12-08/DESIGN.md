---
name: Aureus Landing Page
description: Vitrine pública estática e responsiva do Aureus (aureus.guilhermepagio.com.br) em página única rolável com narrativa comercial 3D, seção Engenharia unificada e índice scroll-spy, construída sobre Tailwind CSS v4.
status: final
updated: "2026-12-14"
sources:
  - ../../roteiro-epicos-v1-finalizacao.md
  - ../../epics.md
  - ../../product/prd.md
  - ../../product/brief.md
  - ../../architecture/architecture-projeto-aureus-docs-2026-08-14/ARCHITECTURE-SPINE.md
  - ../ux-aureus-product-2026-08-14/DESIGN.md
  - ../../../../aureus-docs/por-que-o-projeto-e-assim.md
  - ../../../../aureus-docs/architecture/testing.md
colors:
  primary: "#004d40"
  primary-light: "#00695c"
  secondary: "#ffb300"
  surface-base: "#f8f9fa"
  surface-raised: "#ffffff"
  surface-muted: "#f3f4f6"
  text-primary: "#212529"
  text-heading: "#1a1a2e"
  text-muted: "#5a6268"
  border-subtle: "#e5e7eb"
  border-light: "#f3f4f6"
  border-control: "#767e86"
  accent-blue-bg: "#dbeafe"
  accent-blue-text: "#1e40af"
  positive: "#15803d"
  positive-bg: "#dcfce7"
  positive-text: "#064e3b"
  negative-bg: "#ffe4e6"
  negative-text: "#881337"
  amber-bg: "#fef3c7"
  amber-border: "#f59e0b"
  amber-text: "#78350f"
  teal-bg: "#ccfbf1"
  teal-text: "#134e4a"
typography:
  hero-display:
    fontFamily: "'Plus Jakarta Sans', system-ui, sans-serif"
    fontSize: "3.375rem"
    fontWeight: "700"
    lineHeight: "1.06"
    letterSpacing: "-0.035em"
  hero-display-mobile:
    fontFamily: "'Plus Jakarta Sans', system-ui, sans-serif"
    fontSize: "1.875rem"
    fontWeight: "700"
    lineHeight: "1.12"
    letterSpacing: "-0.025em"
  scene-heading:
    fontFamily: "'Plus Jakarta Sans', system-ui, sans-serif"
    fontSize: "2.625rem"
    fontWeight: "700"
    lineHeight: "1.1"
    letterSpacing: "-0.03em"
  scene-heading-mobile:
    fontFamily: "'Plus Jakarta Sans', system-ui, sans-serif"
    fontSize: "1.5rem"
    fontWeight: "700"
    lineHeight: "1.15"
    letterSpacing: "-0.02em"
  lead:
    fontFamily: "'Plus Jakarta Sans', system-ui, sans-serif"
    fontSize: "1.125rem"
    fontWeight: "400"
    lineHeight: "1.5"
  card-title:
    fontFamily: "'Plus Jakarta Sans', system-ui, sans-serif"
    fontSize: "1.125rem"
    fontWeight: "700"
    lineHeight: "1.3"
  body:
    fontFamily: "'Plus Jakarta Sans', system-ui, sans-serif"
    fontSize: "0.875rem"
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
    fontWeight: "600"
    lineHeight: "1.4"
rounded:
  sm: "8px"
  md: "12px"
  lg: "16px"
  xl: "20px"
  stage: "24px"
  full: "9999px"
spacing:
  "1": "4px"
  "2": "8px"
  "3": "12px"
  "4": "16px"
  "6": "24px"
  "8": "32px"
  "12": "48px"
  "16": "64px"
  topbar-height: "68px"
  topbar-height-mobile: "56px"
  section-index-height-mobile: "44px"
  top-chrome-mobile-max: "100px"
  section-index-rail-compact: "44px"
  section-index-rail-wide: "144px"
  section-index-offset: "12px"
  section-index-reserve: "64px"
  section-index-reserve-wide: "168px"
  container-max: "1200px"
  gutter-mobile: "16px"
  gutter-desktop: "36px"
  touch-target-min: "40px"
  focus-ring-width: "2px"
  focus-ring-offset: "2px"
  perspective-desktop: "1300px"
  perspective-mobile: "1000px"
  scroll-track-desktop: "245vh"
  scroll-track-mobile: "210vh"
  sticky-stage-min-height: "640px"
components:
  landing-top-bar:
    background: "rgba(248, 249, 250, 0.88)"
    border: "{colors.border-subtle}"
    heightDesktop: "{spacing.topbar-height}"
    heightMobileMax: "{spacing.topbar-height-mobile}"
    brandColor: "{colors.primary}"
    dotColor: "{colors.secondary}"
    focusRing: "{colors.primary}"
  section-index:
    railBg: "rgba(255, 255, 255, 0.88)"
    mobileBarBg: "rgba(255, 255, 255, 0.94)"
    border: "{colors.border-subtle}"
    markerBorder: "{colors.border-control}"
    markerBg: "{colors.surface-raised}"
    activeBg: "{colors.primary}"
    activeForeground: "{colors.surface-raised}"
    activeWideBg: "{colors.teal-bg}"
    activeWideForeground: "{colors.teal-text}"
    inactiveForeground: "{colors.text-muted}"
    tooltipBg: "{colors.surface-raised}"
    tooltipBorder: "{colors.border-control}"
    tooltipForeground: "{colors.text-heading}"
    focusRing: "{colors.primary}"
    focusRingActiveMobile: "{colors.surface-raised}"
    railRadius: "{rounded.lg}"
    itemRadius: "{rounded.sm}"
    dotRadius: "{rounded.full}"
    hitTargetMin: "{spacing.touch-target-min}"
    widthCompactMax: "{spacing.section-index-rail-compact}"
    widthWideMax: "{spacing.section-index-rail-wide}"
    heightMobileMax: "{spacing.section-index-height-mobile}"
    rightOffset: "{spacing.section-index-offset}"
  primary-cta-button:
    background: "{colors.primary}"
    hoverBg: "{colors.primary-light}"
    foreground: "{colors.surface-raised}"
    secondaryBg: "{colors.surface-raised}"
    secondaryHoverBg: "{colors.surface-muted}"
    secondaryBorder: "{colors.border-control}"
    secondaryForeground: "{colors.text-heading}"
    invertedBg: "{colors.surface-raised}"
    invertedHoverBg: "{colors.surface-muted}"
    invertedForeground: "{colors.primary}"
    focusRing: "{colors.primary}"
    focusRingOnDark: "{colors.surface-raised}"
    radius: "{rounded.sm}"
    largeRadius: "{rounded.md}"
    minHeight: "{spacing.touch-target-min}"
  scroll-stage-3d:
    background: "{colors.surface-base}"
    perspectiveDesktop: "{spacing.perspective-desktop}"
    perspectiveMobile: "{spacing.perspective-mobile}"
    trackHeightDesktop: "{spacing.scroll-track-desktop}"
    trackHeightMobile: "{spacing.scroll-track-mobile}"
    stickyMinHeight: "{spacing.sticky-stage-min-height}"
    kickerBg: "{colors.teal-bg}"
    kickerForeground: "{colors.teal-text}"
  hero-projection-rig-3d:
    boardBg: "{colors.surface-raised}"
    boardBorder: "{colors.border-subtle}"
    rowBorder: "{colors.border-light}"
    boardRadius: "{rounded.lg}"
    headerBg: "{colors.surface-muted}"
    kpiBorder: "{colors.primary}"
    kpiPositiveColor: "{colors.positive}"
    reliefBg: "{colors.amber-bg}"
    reliefBorder: "{colors.amber-border}"
    reliefForeground: "{colors.amber-text}"
  installment-deck-3d:
    cardBg: "{colors.surface-raised}"
    cardBorder: "{colors.border-subtle}"
    cardRadius: "{rounded.lg}"
    activePillBg: "{colors.negative-bg}"
    activePillForeground: "{colors.negative-text}"
    paidBorder: "{colors.positive}"
    paidBg: "{colors.positive-bg}"
    paidForeground: "{colors.positive-text}"
    paidBadgeBg: "{colors.positive}"
    paidBadgeForeground: "{colors.surface-raised}"
  category-booster-pack-3d:
    cardBg: "{colors.surface-raised}"
    cardBorder: "{colors.border-subtle}"
    cardRadius: "{rounded.xl}"
    customHighlightBorder: "{colors.secondary}"
    customTagBg: "{colors.primary}"
    customTagForeground: "{colors.surface-raised}"
    essencialBg: "{colors.amber-bg}"
    essencialForeground: "{colors.amber-text}"
    investimentosBg: "{colors.teal-bg}"
    investimentosForeground: "{colors.teal-text}"
    lazerBg: "{colors.accent-blue-bg}"
    lazerForeground: "{colors.accent-blue-text}"
    naoEssencialBg: "{colors.negative-bg}"
    naoEssencialForeground: "{colors.negative-text}"
  closing-conversion-banner:
    background: "{colors.primary}"
    foreground: "{colors.surface-raised}"
    subtitleColor: "{colors.teal-bg}"
    badgeBg: "{colors.amber-bg}"
    badgeForeground: "{colors.amber-text}"
    buttonBg: "{colors.surface-raised}"
    buttonHoverBg: "{colors.surface-muted}"
    buttonForeground: "{colors.primary}"
    secondaryButtonBg: "rgba(255, 255, 255, 0.12)"
    secondaryButtonHoverBg: "rgba(255, 255, 255, 0.22)"
    secondaryButtonBorder: "{colors.teal-bg}"
    secondaryButtonForeground: "{colors.surface-raised}"
    focusRing: "{colors.surface-raised}"
    radius: "{rounded.stage}"
  engineering-card-grid:
    cardBg: "{colors.surface-raised}"
    cardBorder: "{colors.border-subtle}"
    cardRadius: "{rounded.lg}"
    tagBg: "{colors.teal-bg}"
    tagForeground: "{colors.teal-text}"
    titleColor: "{colors.text-heading}"
    bodyColor: "{colors.text-muted}"
  landing-footer:
    border: "{colors.border-subtle}"
    textColor: "{colors.text-muted}"
    linkColor: "{colors.primary}"
    linkMinHeight: "{spacing.touch-target-min}"
---

# Aureus Landing Page — Design Spine

## Brand & Style

A vitrine pública do Aureus em `aureus.guilhermepagio.com.br` (pacote autônomo `aureus-landing-page/`, Épico 11) reúne duas posturas complementares numa única rolagem contínua sob a mesma identidade luminosa do aplicativo: nas cenas comerciais iniciais (`#visao-geral`, `#parcelamento` e `#categorias`) e no `ClosingConversionBanner`, entrega uma narrativa enxuta, espaçosa e tridimensional inspirada nas páginas de produto da Apple e na abertura tátil de um pacote de cartas colecionáveis; na base da página (`#engenharia`), muda para a sobriedade analítica de um portfólio técnico aberto. A V1 opera exclusivamente em tema claro para oferecer transição visual imediata rumo à aplicação em `https://aureus.guilhermepagio.dev` e ao modo demonstração em `https://aureus.guilhermepagio.dev/demonstracao`.

Este documento espelha a paleta base, a família tipográfica e os raios de borda do produto em [ux-aureus-product-2026-08-14/DESIGN.md](../ux-aureus-product-2026-08-14/DESIGN.md) via `@theme` próprio em `aureus-landing-page/src/index.css` (sem importar código ou CSS de `aureus-frontend-web/`), define o contrato visual dos 10 componentes da página única e forma com [EXPERIENCE.md](EXPERIENCE.md) a fonte única de verdade de UX da landing page. Em caso de conflito com os esboços estáticos em `mockups/` ou `wireframes/`, prevalecem este documento e [EXPERIENCE.md](EXPERIENCE.md).

## Colors

Todas as combinações cromáticas atendem à meta WCAG 2.2 AA (`>= 4,5:1` para texto normal e `>= 3,0:1` para texto grande, bordas de controles interativos, marcadores não textuais e anéis de foco):

| Papel | Tokens | Contraste WCAG AA | Regras e restrições |
| :--- | :--- | :--- | :--- |
| **Marca, conversão e foco** | `{colors.primary}`, `{colors.primary-light}`, `{colors.secondary}` | `{colors.primary}` sobre `{colors.surface-base}`/`{colors.surface-raised}`: `9,33:1`/`9,83:1`; `{colors.primary-light}` sobre branco: `6,61:1`; foco invertido `{colors.surface-raised}` sobre `{colors.primary}`: `9,83:1` | `{colors.primary}` ancora marca, botões primários, estado ativo do `SectionIndex` (no trilho compacto e no mobile), `ClosingConversionBanner` e foco em superfícies claras; sobre `ClosingConversionBanner`, o foco inverte obrigatoriamente para `{colors.surface-raised}`. `{colors.secondary}` restringe-se ao ponto decorativo da marca e ao filete da carta central de categorias — nunca como texto sobre fundo claro, como fundo para texto branco nem como única borda de controle interativo. |
| **Superfícies luminosas e vidro** | `{colors.surface-base}`, `{colors.surface-raised}`, `{colors.surface-muted}` | Vidro `{components.landing-top-bar.background}`, `{components.section-index.railBg}` e `{components.section-index.mobileBarBg}` sobre `{colors.text-heading}`/`{colors.primary}`: `>= 4,87:1` em texto e `>= 3,07:1` em bordas | `{colors.surface-base}` forma o palco contínuo (e, em versão translúcida `{components.landing-top-bar.background}` com `backdrop-filter: blur(16px)`, veste a `LandingTopBar` `sticky`); `{colors.surface-raised}` eleva cartões, cartas e ambos os modos flutuantes do `SectionIndex` (`{components.section-index.railBg}` obrigatório também em `768px..1439px` para blindar contraste sobre blocos escuros); `{colors.surface-muted}` cobre cabeçalho tabular e hover secundário. |
| **Tipografia e contornos** | `{colors.text-heading}`, `{colors.text-primary}`, `{colors.text-muted}`, `{colors.border-subtle}`, `{colors.border-light}`, `{colors.border-control}` | Sobre `{colors.surface-base}`: `{colors.text-heading}` `16,18:1`, `{colors.text-primary}` `14,63:1`, `{colors.text-muted}` `5,89:1` (`5,64:1` sobre `{colors.surface-muted}`); `{colors.border-control}` `3,91:1`/`4,12:1`; `{colors.teal-bg}` sobre `{colors.primary}` `8,73:1` | `{colors.text-muted}` é obrigatório para texto secundário, rótulos inativos e rodapé sobre qualquer superfície clara ou translúcida. `{colors.border-control}` garante `>= 3,0:1` em botões secundários, tooltips e marcadores inativos do `SectionIndex`; `{colors.border-subtle}` e `{colors.border-light}` separam cartões e linhas ilustrativas. |
| **Semântica financeira e cartas** | `{colors.positive}`, `{colors.positive-bg}`, `{colors.positive-text}`, `{colors.negative-bg}`, `{colors.negative-text}`, `{colors.amber-bg}`, `{colors.amber-border}`, `{colors.amber-text}`, `{colors.teal-bg}`, `{colors.teal-text}`, `{colors.accent-blue-bg}`, `{colors.accent-blue-text}` | `{colors.positive}` sobre branco: `5,02:1`; pares fundo/texto: `8,85:1` (verde), `7,97:1` (vermelho), `8,15:1` (âmbar), `8,41:1` (teal), `7,15:1` (azul) | Verde sinaliza sobras positivas e a carta quitada; vermelho marca parcelas vigentes e "Não Essencial"; o par `{colors.amber-bg}`/`{colors.amber-text}` acompanhado do filete decorativo `{colors.amber-border}` (nunca única borda de controle) veste alívio do hero, "Essencial" e o selo do banner; teal veste kickers, "Investimentos", selos técnicos e item ativo do `SectionIndex` em `>= 1440px`; azul veste "Lazer". |

## Typography

Plus Jakarta Sans (`{typography.body.fontFamily}`, carregada via `<link>` em `index.html`) permanece como família única em toda a página, declarada em `rem` com piso mínimo de `{typography.label.fontSize}` (`12px` na raiz padrão) para honrar preferências de fonte do navegador e ampliação de texto até `200%`:

- **Manchete Hero (`{typography.hero-display.fontSize}` em `>= 768px`, `{typography.hero-display-mobile.fontSize}` em `< 768px`)**: exclusiva do único `<h1>` em `#visao-geral`, com peso `{typography.hero-display.fontWeight}`, entrelinha e tracking definidos em `hero-display` (desktop) e `hero-display-mobile` (mobile).
- **Títulos de Seção (`{typography.scene-heading.fontSize}` em `>= 768px`, `{typography.scene-heading-mobile.fontSize}` em `< 768px`)**: conduzem os `<h2>` das seções `#parcelamento`, `#categorias` e `#engenharia` (e do `ClosingConversionBanner`).
- **Subtítulos Comerciais (`{typography.lead.fontSize}`)**: limitados a duas linhas centralizadas por cena comercial.
- **Cartões, Corpo e Dados (`{typography.card-title.fontSize}`, `{typography.body.fontSize}`, `{typography.label.fontSize}`, `{typography.numeric.fontSize}`)**: estruturam cartas 3D, `SectionIndex`, `EngineeringCardGrid` e rodapé; todos os valores monetários e percentuais aplicam `font-variant-numeric: tabular-nums` com peso `{typography.numeric.fontWeight}`.

## Layout & Spacing

A escala segue múltiplos de `4px` (`{spacing.1}`, `{spacing.2}`, `{spacing.3}`, `{spacing.4}`, `{spacing.6}`, `{spacing.8}`, `{spacing.12}`, `{spacing.16}`), com `--breakpoint-md: 768px` e largura máxima unificada `{spacing.container-max}` em todas as seções e no rodapé (composições em [Landing Desktop](mockups/key-landing-desktop.html) e [Landing Mobile](mockups/key-landing-mobile.html)):

| Faixa de viewport | Topo fixo (`--top-chrome-h`) | `SectionIndex` (`z-index: 30`) | Reserva no `<main>` e respiro lateral |
| :--- | :--- | :--- | :--- |
| **`>= 1600px` (Desktop Extra Amplo)** | `LandingTopBar` `min-height: {spacing.topbar-height}` (`--top-chrome-h = 68px`) | Trilho fixo à direita (`right: {spacing.section-index-offset}`, `<= {spacing.section-index-rail-wide}`) com rótulos fixos e fundo `{components.section-index.railBg}` | `padding-right: 0`; margens externas excedem o trilho com folga (`gutter: {spacing.gutter-desktop}`). |
| **`1440px..1599px` (Desktop Amplo)** | `LandingTopBar` `min-height: {spacing.topbar-height}` (`--top-chrome-h = 68px`) | Mesmo trilho fixo à direita (`<= {spacing.section-index-rail-wide}`) com rótulos fixos | `<main>` reserva `padding-right: {spacing.section-index-reserve-wide}` para garantir folga positiva mesmo com barra de rolagem clássica do sistema operacional (`15px–17px`). |
| **`768px..1439px` (Tablet e Desktop Padrão)** | `LandingTopBar` `min-height: {spacing.topbar-height}` (`--top-chrome-h = 68px`; ou `112px` em `@media (hover: none)` somando a faixa superior de `{spacing.section-index-height-mobile}`) | Trilho compacto fixo à direita (`<= {spacing.section-index-rail-compact}`, com fundo `{components.section-index.railBg}`) exibindo marcadores `>= {spacing.touch-target-min}` que revelam o rótulo à esquerda em hover/foco (em `@media (hover: none)`, exibe faixa `sticky` superior rotulada sob o cabeçalho) | `<main>` reserva `padding-right: {spacing.section-index-reserve}` (`0` em `@media (hover: none)`) para impedir sobreposição e manter `scrollWidth <= innerWidth` (`gutter: {spacing.gutter-desktop}`). |
| **`< 768px` (Mobile até `767px`)** | `LandingTopBar` linha única `<= {spacing.topbar-height-mobile}` + `SectionIndex` `<= {spacing.section-index-height-mobile}` (`--top-chrome-h <= {spacing.top-chrome-mobile-max}`) | Faixa horizontal `sticky` sob o cabeçalho (`top: var(--header-h)`, nunca no rodapé) em 4 colunas proporcionais sem overflow | Margens `{spacing.gutter-mobile}`; zero rolagem horizontal (`scrollWidth <= innerWidth`). |

Invariantes de `sticky`, 3D, overflow e foco:
- **Camadas de empilhamento**: `LandingTopBar` em `z-index: 40`, `SectionIndex` em `z-index: 30` e `ScrollStage3D` em `z-index: 10`.
- **Palcos 3D e orçamento vertical (`>= {spacing.sticky-stage-min-height}` de altura)**: sob modo dinâmico (`EXPERIENCE.md §State Patterns`), cada trilho usa `{spacing.scroll-track-desktop}` (`>= 768px`) ou `{spacing.scroll-track-mobile}` (`< 768px`) com palco `position: sticky; top: var(--top-chrome-h); max-height: calc(100dvh - var(--top-chrome-h)); justify-content: safe center` e perspectiva `{spacing.perspective-desktop}` / `{spacing.perspective-mobile}`. Na subfaixa de altura útil `640px..759px`, tipografia e arenas 3D usam ritmo vertical fluido via `clamp()` para caber dentro do palco sem empurrar o heading para trás do topo fixo. Em `768px..1159px`, os leques 3D usam envergadura proporcional ao contêiner (ou formação compacta em duas fileiras `3+3` / `2+1+2`) sem recorte nas bordas nem invasão do trilho; abaixo de `1024px`, cartões flutuantes do hero zeram deslocamentos negativos externos. Em modo estático (altura `< {spacing.sticky-stage-min-height}`, `prefers-reduced-motion: reduce` ou pré-hidratação), `[data-stage="static"]` força `position: static`, `height: auto`, `animation: none` e `transition: none` (inclusive sobre regras `@supports (animation-timeline: ...)`), exibindo todas as cartas abertas sem oclusão.
- **Overflow, redimensionamento e foco**: `html`, `body` e `#root` mantêm `overflow: visible` (preservando `position: sticky`), `html` define `scroll-padding-top: var(--top-chrome-h)` e `overflow-x: clip` aplica-se exclusivamente nas `<section>` externas (sempre fora do wrapper flex/grid imediato do palco `sticky`, com `min-w-0` nos filhos, e nunca `overflow-x: hidden`). Barras e cartas usam `min-height` (em vez de `height` rígido) para resistir ao zoom de texto a `200%`. Todos os controles interativos respeitam alvo mínimo `{spacing.touch-target-min}` e anel `focus-visible` de `{spacing.focus-ring-width}` com offset `{spacing.focus-ring-offset}` (na faixa mobile do `SectionIndex`, foco interno `outline-offset: -2px` com anel duplo `{colors.surface-raised}` no item ativo para nunca ser cortado pela `LandingTopBar`).

## Elevation & Depth

A página combina dois regimes visuais bem delimitados:

- **Profundidade espacial 3D (cenas `#visao-geral`, `#parcelamento` e `#categorias`)**: painel e baralhos usam `transform-style: preserve-3d`, deslocamentos no eixo Z (`translateZ`) e sombras multicamada difusas (`0 36px 75px -12px rgba(0, 77, 64, 0.28)` na carta central em foco e `0 24px 46px -10px rgba(26, 26, 46, 0.20)` nas cartas laterais) para separar fisicamente cada carta durante a rolagem.
- **Superfícies planas contidas (`LandingTopBar`, `SectionIndex` e `#engenharia`)**: adotam bordas de `1px` (`{colors.border-subtle}` ou `{colors.border-control}` em tooltips) e sombras discretas (`0 1px 3px rgba(0, 0, 0, 0.06)` nos cartões técnicos e `0 8px 24px rgba(26, 26, 46, 0.08)` no trilho flutuante), sem ruído visual.

## Shapes

- Botões padrão, itens internos do `SectionIndex` amplo/mobile e tooltip flutuante de rótulo: `{rounded.sm}`.
- `PrimaryCtaButton` (variante ampla) e linhas de parcela no mobile: `{rounded.md}`.
- Quadro 3D do hero, cartas de parcelas desktop, cartões de `#engenharia` e contêiner do `SectionIndex` flutuante: `{rounded.lg}`.
- Cartas colecionáveis de categorias (`CategoryBoosterPack3D`): `{rounded.xl}` com borda sólida de `2px`.
- Palco de conversão comercial `ClosingConversionBanner`: `{rounded.stage}`.
- Kickers, selos de status/parcela, ponto da marca e marcadores circulares do `SectionIndex`: `{rounded.full}`.

## Components

Os tokens individuais de cor, raio e dimensão estão declarados em `components:` no frontmatter YAML; abaixo constam a anatomia visual e a composição de cada componente (esboços em [Landing Desktop](mockups/key-landing-desktop.html) e [Landing Mobile](mockups/key-landing-mobile.html)):

| Componente | Especificação Visual |
| :--- | :--- |
| **LandingTopBar** | Cabeçalho `sticky` translúcido de linha única em todos os viewports, com logotipo "Aureus" + ponto decorativo à esquerda e par enxuto de `PrimaryCtaButton` (secundário + primário) à direita. |
| **SectionIndex** | Indicador visual das 4 seções em três apresentações: pílula vertical translúcida à direita com rótulos fixos (`>= 1440px`); pílula vertical compacta translúcida com marcadores circulares e tooltip flutuante contíguo à esquerda sem lacuna morta (`768px..1439px` com ponteiro hover); e faixa horizontal `sticky` translúcida em 4 colunas sob o cabeçalho (`< 768px` e dispositivos touch `hover: none`). |
| **PrimaryCtaButton** | Botão retangular com três variantes cromáticas definidas no frontmatter — primária (preenchimento sólido), secundária (fundo elevado com borda de alto contraste) e invertida (fundo claro sobre `ClosingConversionBanner`) — em altura padrão ou variante ampla de palco, com inversão de foco em superfícies escuras. |
| **ScrollStage3D** | Trilho vertical que envolve o palco `sticky` centralizado (`justify-content: safe center`) em perspectiva 3D, composto por kicker superior, título display/seção, subtítulo de até duas linhas, arena visual 3D e dica discreta de rolagem ocultada em modo estático. |
| **HeroProjectionRig3D** | Quadro 3D tabular em perspectiva que se nivela até o plano frontal (`0deg`), acompanhado por dois elementos projetados em Z: cartão frontal de "Sobra Acumulada" e pílula de alívio financeiro. Abaixo de `960px`, exibe subconjunto compacto de `4–5` colunas para manter legibilidade sem aperto. |
| **InstallmentDeck3D** | Baralho de 6 cartas verticais proporcionais (5 parcelas mensais com selo vermelho + 6ª carta verde de quitação em destaque de escala e profundidade) que abre em arco horizontal proporcional no desktop (ou formação `3+3` abaixo de `1160px`) e em pilha vertical de 6 cartas compactas no mobile sem oclusão. |
| **CategoryBoosterPack3D** | Pacote de 5 cartas colecionáveis com borda sólida de `2px`: 4 cartas laterais de sugestões ("Essencial", "Investimentos", "Lazer" e "Não Essencial") em paletas semânticas distintas ao redor da carta central "+ Suas Categorias", destacada com escala maior, filete âmbar e selo primário. Abre em arco horizontal proporcional em `>= 1160px`, em formação `2+1+2` entre `768px` e `1159px`, e em cascata vertical sem oclusão de texto em `< 768px`. |
| **ClosingConversionBanner** | Contêiner comercial em verde-petróleo posicionado imediatamente antes de `#engenharia`, com padding `{spacing.16}` `{spacing.12}` no desktop (`{spacing.6}` `{spacing.4}` no mobile), selo superior âmbar, título branco, subtítulo teal claro e par de ações (`PrimaryCtaButton` invertido + botão secundário translúcido com estados `:hover` e foco invertido em branco). |
| **EngineeringCardGrid** | Grade da seção `#engenharia` em 2 colunas (`>= 768px`) ou 1 coluna (`< 768px`) contendo 4 cartões planos com selo técnico, título e lista objetiva, seguida por linha de botões externos. |
| **LandingFooter** | Rodapé minimalista na base da página, separado por borda superior sutil, com crédito autoral à esquerda e links primários (peso `600`, altura mínima `{spacing.touch-target-min}` em todos os viewports) à direita. |

## Do's and Don'ts

| Fazer | Não Fazer |
| :--- | :--- |
| Animar apenas `transform` e `opacity` nos 3 palcos comerciais, degradando para fluxo estático aberto sem oclusão em viewports com altura `< {spacing.sticky-stage-min-height}`, sob `prefers-reduced-motion: reduce` ou na pré-hidratação. | Manter palcos `sticky` cortando cartas ou headings em janelas baixas/zoom `200%`, sobrepor texto de cartas no estado aberto ou animar `top`/`left`/`width`/`height` e WebGL. |
| Manter `LandingTopBar` enxuta em linha única e garantir folga lateral do `SectionIndex` (`{spacing.section-index-reserve}` em `768px..1439px`; `{spacing.section-index-reserve-wide}` em `1440px..1599px`) com superfície `{components.section-index.railBg}` em ambos os trilhos flutuantes. | Reintroduzir abas no topo, posicionar `SectionIndex` no rodapé mobile, deixar o trilho compacto sem fundo translúcido ou permitir colisão entre trilho e cartões/leques 3D. |
| Manter `overflow: visible` em `html`/`body`/`#root` e aplicar `overflow-x: clip` apenas nas `<section>` externas, usando `min-height` e tipografia em `rem` com piso `{typography.label.fontSize}`. | Usar `overflow-x: hidden` em ancestrais de blocos `sticky`, aplicar fontes abaixo de `0.75rem` (`12px`) ou permitir rolagem horizontal em qualquer viewport. |
| Usar `tabular-nums` em valores numéricos, `{colors.text-muted}` em textos secundários sobre fundos claros/translúcidos e foco invertido `{colors.surface-raised}` sobre `ClosingConversionBanner`. | Usar `{colors.secondary}` ou `{colors.amber-border}` como texto sobre fundo claro ou como única borda de controle interativo, aplicar texto branco sobre âmbar ou manter anel de foco verde-petróleo sobre fundo verde-petróleo. |
