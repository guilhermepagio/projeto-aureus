---
name: Aureus Landing Page
description: Vitrine pública responsiva do Aureus (aureus.guilhermepagio.com.br) com narrativa comercial 3D guiada por scroll, simulador 1:1 sem login e aba dedicada de engenharia, construída sobre Tailwind CSS v4.
status: final
updated: "2026-12-09"
sources:
  - ../../roteiro-epicos-v1-finalizacao.md
  - ../../epics.md
  - ../../product/prd.md
  - ../../product/brief.md
  - ../../architecture/architecture-projeto-aureus-docs-2026-08-14/ARCHITECTURE-SPINE.md
  - ../ux-aureus-product-2026-08-14/DESIGN.md
  - ../ux-aureus-product-2026-08-14/EXPERIENCE.md
  - ../../../../aureus-docs/por-que-o-projeto-e-assim.md
  - ../../../../aureus-docs/architecture/testing.md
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
  accent-blue-bg: "#dbeafe"
  accent-blue-text: "#1e40af"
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
typography:
  hero-display:
    fontFamily: "'Plus Jakarta Sans', system-ui, sans-serif"
    fontSize: "54px"
    fontWeight: "700"
    lineHeight: "1.06"
    letterSpacing: "-0.035em"
  hero-display-mobile:
    fontFamily: "'Plus Jakarta Sans', system-ui, sans-serif"
    fontSize: "30px"
    fontWeight: "700"
    lineHeight: "1.12"
    letterSpacing: "-0.025em"
  scene-heading:
    fontFamily: "'Plus Jakarta Sans', system-ui, sans-serif"
    fontSize: "42px"
    fontWeight: "700"
    lineHeight: "1.1"
    letterSpacing: "-0.03em"
  scene-heading-mobile:
    fontFamily: "'Plus Jakarta Sans', system-ui, sans-serif"
    fontSize: "24px"
    fontWeight: "700"
    lineHeight: "1.15"
    letterSpacing: "-0.02em"
  lead:
    fontFamily: "'Plus Jakarta Sans', system-ui, sans-serif"
    fontSize: "18px"
    fontWeight: "400"
    lineHeight: "1.5"
  section-heading:
    fontFamily: "'Plus Jakarta Sans', system-ui, sans-serif"
    fontSize: "24px"
    fontWeight: "700"
    lineHeight: "1.25"
  card-title:
    fontFamily: "'Plus Jakarta Sans', system-ui, sans-serif"
    fontSize: "18px"
    fontWeight: "700"
    lineHeight: "1.3"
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
    fontWeight: "600"
    fontVariantNumeric: "tabular-nums"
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
  container-max: "1200px"
  gutter-mobile: "16px"
  gutter-desktop: "36px"
  touch-target-min: "40px"
  input-height-mobile: "44px"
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
    brandColor: "{colors.primary}"
    dotColor: "{colors.secondary}"
  landing-tab-switcher:
    background: "{colors.surface-raised}"
    border: "{colors.border-default}"
    radius: "{rounded.md}"
    itemRadius: "{rounded.sm}"
    activeBg: "{colors.primary}"
    activeForeground: "{colors.surface-raised}"
    inactiveForeground: "{colors.text-muted}"
    badgeBg: "{colors.teal-bg}"
    badgeForeground: "{colors.teal-text}"
    activeBadgeBg: "{colors.amber-bg}"
    activeBadgeForeground: "{colors.amber-text}"
  primary-cta-button:
    background: "{colors.primary}"
    hoverBg: "{colors.primary-light}"
    foreground: "{colors.surface-raised}"
    secondaryBg: "{colors.surface-raised}"
    secondaryBorder: "{colors.border-control}"
    secondaryForeground: "{colors.text-heading}"
    radius: "{rounded.sm}"
    largeRadius: "{rounded.md}"
    minHeightMobile: "{spacing.touch-target-min}"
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
  category-booster-pack-3d:
    cardBg: "{colors.surface-raised}"
    cardBorder: "{colors.border-subtle}"
    cardRadius: "{rounded.xl}"
    customHighlightBorder: "{colors.secondary}"
    customTagBg: "{colors.primary}"
    customTagForeground: "{colors.surface-raised}"
    lazerBg: "{colors.accent-blue-bg}"
    lazerForeground: "{colors.accent-blue-text}"
  closing-conversion-banner:
    background: "{colors.primary}"
    foreground: "{colors.surface-raised}"
    subtitleColor: "{colors.teal-bg}"
    badgeBg: "{colors.amber-bg}"
    badgeForeground: "{colors.amber-text}"
    buttonBg: "{colors.surface-raised}"
    buttonForeground: "{colors.primary}"
    secondaryButtonBg: "rgba(255, 255, 255, 0.12)"
    secondaryButtonBorder: "{colors.teal-bg}"
    secondaryButtonForeground: "{colors.surface-raised}"
    radius: "{rounded.stage}"
  engineering-card-grid:
    cardBg: "{colors.surface-raised}"
    cardBorder: "{colors.border-subtle}"
    cardRadius: "{rounded.lg}"
    tagBg: "{colors.teal-bg}"
    tagForeground: "{colors.teal-text}"
    titleColor: "{colors.text-heading}"
    bodyColor: "{colors.text-muted}"
  demo-mode-bar:
    background: "{colors.amber-bg}"
    foreground: "{colors.amber-text}"
    border: "{colors.amber-border}"
    actionBg: "{colors.surface-raised}"
    actionBorder: "{colors.border-control}"
    actionRadius: "{rounded.sm}"
  embedded-aureus-sandbox:
    canvasBg: "{colors.surface-base}"
    surfaceBg: "{colors.surface-raised}"
    separatorBg: "{colors.surface-sep}"
    cellBorder: "{colors.border-light}"
    consolidaAccent: "{colors.accent-blue}"
    despesaAccent: "{colors.accent-red}"
    despesaNavAccent: "{colors.accent-rose}"
    receitaAccent: "{colors.primary}"
    decorativeIcon: "{colors.icon-decorative}"
  landing-footer:
    border: "{colors.border-subtle}"
    textColor: "{colors.text-muted}"
    linkColor: "{colors.primary}"
---

# Aureus Landing Page — Design Spine

## Brand & Style

A vitrine pública do Aureus em `aureus.guilhermepagio.com.br` une duas posturas complementares sob a mesma identidade luminosa do aplicativo: na aba `Visão Geral`, entrega uma experiência comercial enxuta, espaçosa e tridimensional inspirada nas páginas de produto da Apple e na abertura tátil de um pacote de cartas colecionáveis; nas abas `Testar o Aureus` e `Engenharia`, preserva a sobriedade analítica e funcional do sistema real. A V1 opera exclusivamente em tema claro para manter continuidade visual imediata entre a vitrine, o simulador embutido e a aplicação oficial em `https://aureus.guilhermepagio.dev`.

Este documento herda integralmente a paleta base, a família tipográfica e os tokens de componentes do produto em [ux-aureus-product-2026-08-14/DESIGN.md](../ux-aureus-product-2026-08-14/DESIGN.md), define o contrato visual dos novos elementos (barra superior de 3 abas, palcos 3D guiados por scroll e vitrine técnica) e forma com [EXPERIENCE.md](EXPERIENCE.md) (contrato comportamental) a fonte única de verdade de UX da landing page.

## Colors

Todas as combinações cromáticas respeitam a meta WCAG 2.2 AA (`>= 4,5:1` para texto normal e `>= 3,0:1` para texto grande, bordas de controles interativos e anéis de foco):

- **Marca e Conversão (`{colors.primary}`, `{colors.primary-light}`, `{colors.secondary}`)**: `{colors.primary}` ancora o logotipo, a aba ativa na navegação da landing, os botões primários sobre fundo claro e o palco final de conversão, com `{colors.primary-light}` no hover; `{colors.secondary}` permanece restrito ao ponto decorativo da marca e ao filete de destaque da carta central customizável do pacote de categorias, sempre acompanhado de superfície elevada, sombra e texto escuro (`{colors.text-heading}` ou `{colors.primary}`), nunca usado em texto sobre fundo claro, com texto branco sobre ele ou como única borda de controle interativo.
- **Superfícies Luminosas e Vidro (`{colors.surface-base}`, `{colors.surface-raised}`, `{colors.surface-muted}`, `{colors.surface-sep}`)**: `{colors.surface-base}` forma o palco contínuo da rolagem (e com opacidade `rgba(248, 249, 250, 0.88)` + `backdrop-filter: blur(16px)` compõe a `LandingTopBar` fixa); `{colors.surface-raised}` destaca cartões 3D, tabelas e cartas do baralho; `{colors.surface-muted}` e `{colors.surface-sep}` estruturam cabeçalhos tabulares e separadores de blocos no simulador.
- **Tipografia e Contornos (`{colors.text-heading}`, `{colors.text-primary}`, `{colors.text-secondary}`, `{colors.text-muted}`, `{colors.icon-decorative}`, `{colors.border-default}`, `{colors.border-subtle}`, `{colors.border-light}`, `{colors.border-control}`)**: `{colors.text-heading}` e `{colors.text-primary}` garantem leitura nítida nas manchetes e dados; `{colors.text-secondary}` é exclusivo para rótulos sobre `{colors.surface-raised}`; `{colors.text-muted}` é obrigatório para texto secundário sobre `{colors.surface-base}`, `{colors.surface-muted}` e barra translúcida (assegurando contraste `>= 4,5:1` em subtítulos, abas inativas, rodapé e células zeradas); `{colors.icon-decorative}` restringe-se a elementos `aria-hidden="true"`. `{colors.border-default}`, `{colors.border-subtle}` e `{colors.border-light}` separam contêineres e células, enquanto `{colors.border-control}` garante contraste `>= 3,0:1` em botões secundários, inputs e switches sobre fundo claro (e `{colors.teal-bg}` cumpre `>= 3,0:1` na borda do botão secundário sobre `{colors.primary}`).
- **Semântica Financeira e Cartas (`{colors.positive}`, `{colors.positive-bg}`, `{colors.positive-text}`, `{colors.negative}`, `{colors.negative-bg}`, `{colors.negative-text}`, `{colors.amber-bg}`, `{colors.amber-border}`, `{colors.amber-text}`, `{colors.teal-bg}`, `{colors.teal-text}`, `{colors.accent-blue}`, `{colors.accent-blue-bg}`, `{colors.accent-blue-text}`, `{colors.accent-red}`, `{colors.accent-rose}`)**: `{colors.positive}` e o par `{colors.positive-bg}`/`{colors.positive-text}` sinalizam sobras positivas e a carta de quitação das parcelas; `{colors.negative}` (`{colors.accent-red}`), `{colors.accent-rose}` e `{colors.negative-bg}`/`{colors.negative-text}` identificam despesas, vigência de parcelas e erros de validação; `{colors.amber-bg}`, `{colors.amber-border}` (filete decorativo, nunca única borda de botão) e `{colors.amber-text}` vestem a faixa de modo demonstração, selos de sugestão e avisos de alívio; `{colors.teal-bg}`/`{colors.teal-text}` e `{colors.accent-blue}`/`{colors.accent-blue-bg}`/`{colors.accent-blue-text}` diferenciam kickers de cena, a Consolidação e cartas temáticas.

## Typography

Plus Jakarta Sans (`{typography.body.fontFamily}`) permanece como família única em toda a vitrine, expandindo a escala superior apenas na narrativa comercial e técnica:

- **Manchete Hero (`{typography.hero-display.fontSize}` em `>= 768px`, `{typography.hero-display-mobile.fontSize}` em `< 768px`)**: peso `{typography.hero-display.fontWeight}` e entrelinha `{typography.hero-display.lineHeight}` com tracking negativo (`{typography.hero-display.letterSpacing}`) para impacto imediato em poucas palavras.
- **Títulos de Palco 3D e Engenharia (`{typography.scene-heading.fontSize}` em `>= 768px`, `{typography.scene-heading-mobile.fontSize}` em `< 768px`)**: conduzem cada cena `sticky` da aba `Visão Geral` e a abertura da aba `Engenharia`.
- **Subtítulos Comerciais (`{typography.lead.fontSize}`)**: limitados a duas linhas centralizadas por palco para evitar fadiga visual.
- **Títulos Internos, Cartas e Corpo (`{typography.section-heading.fontSize}`, `{typography.card-title.fontSize}`, `{typography.body.fontSize}`, `{typography.label.fontSize}`)**: seguem a hierarquia do aplicativo, mantendo `{typography.input-mobile.fontSize}` em todos os campos interativos em `< 768px` para impedir zoom automático no iOS Safari e `{typography.numeric.fontVariantNumeric}` (`tabular-nums`, peso `{typography.numeric.fontWeight}`) em todos os valores monetários e percentuais.

## Layout & Spacing

- **Fronteira responsiva única (`md = 768px`)**: viewports `>= 768px` distribuem o cabeçalho em 3 colunas com respiro `{spacing.gutter-desktop}`, largura máxima `{spacing.container-max}` nas cenas e abertura horizontal em arco dos baralhos 3D; viewports `< 768px` usam margem lateral `{spacing.gutter-mobile}`, empilham a barra do topo em 2 linhas compactas e abrem os baralhos 3D em cascata vertical com profundidade, garantindo `overflow-x: clip` e `scrollWidth <= innerWidth`.
- **Trilhos `sticky` 3D com degradação segura em altura reduzida (`min-height: {spacing.sticky-stage-min-height}`)**: na aba `Visão Geral`, quando a altura útil da viewport é `>= {spacing.sticky-stage-min-height}`, cada cena ocupa um trilho vertical (`{spacing.scroll-track-desktop}` em `>= 768px` e `{spacing.scroll-track-mobile}` em `< 768px`) com palco `position: sticky` abaixo de `{spacing.topbar-height}` e perspectiva `{spacing.perspective-desktop}` / `{spacing.perspective-mobile}`. Em janelas com altura `< {spacing.sticky-stage-min-height}` (zoom de `>= 200%` ou celular na horizontal), o palco degrada para fluxo natural (`position: static`, `height: auto`) sem cortar texto nem cartas.
- **Contenção de `100dvh`, área segura e foco não oculto**: espaçamentos seguem múltiplos de `4px` (`{spacing.1}`, `{spacing.2}`, `{spacing.3}`, `{spacing.4}`, `{spacing.6}`, `{spacing.8}`, `{spacing.12}`, `{spacing.16}`). O HTML declara `<meta name="viewport" content="width=device-width, initial-scale=1.0, viewport-fit=cover" />` e aplica `scroll-padding-top` equivalente às barras `sticky` ativas. Na aba `Testar o Aureus`, o contêiner externo gerencia `min-h-[100dvh]` em coluna flexível (`LandingTopBar` + `DemoModeBar` + `EmbeddedAureusSandbox` com `flex-1 min-h-0` e `env(safe-area-inset-bottom)` na barra inferior mobile, sem `100dvh` duplicado no interior). Todos os controles respeitam alvos mínimos de `{spacing.touch-target-min}` (inputs mobile em `{spacing.input-height-mobile}`) e anéis `focus-visible` de `{spacing.focus-ring-width}` com offset `{spacing.focus-ring-offset}`.

## Elevation & Depth

A vitrine combina dois regimes de profundidade claramente delimitados:

- **Profundidade espacial 3D (exclusiva da aba `Visão Geral`)**: cartões empilhados e o painel em perspectiva utilizam `transform-style: preserve-3d`, deslocamentos reais no eixo Z (`translateZ`) e sombras multicamada difusas (`0 36px 75px -12px rgba(0, 77, 64, 0.28)` na carta central em foco e `0 24px 46px -10px rgba(26, 26, 46, 0.20)` nas cartas laterais) para criar separação física palpável ao abrir o monte durante o scroll.
- **Superfícies planas contidas (abas `Testar o Aureus` e `Engenharia`)**: preservam o padrão enxuto de `shadow-sm`, bordas de `1px` (`{colors.border-subtle}`) e backdrop `rgba(0,0,0,0.4)` restrito a modais e bottom sheets herdados de [ux-aureus-product-2026-08-14/DESIGN.md](../ux-aureus-product-2026-08-14/DESIGN.md).

## Shapes

- Botões padrão, abas internas do switcher, inputs e controles da barra de modo demo: `{rounded.sm}`.
- Contêiner do switcher de abas, botões de destaque (`CTA large`), cartões do simulador e grade de 24 meses: `{rounded.md}`.
- Quadros de cena 3D, cartas de parcelas e cartões da aba `Engenharia`: `{rounded.lg}`.
- Cartas colecionáveis do pacote de categorias (`CategoryBoosterPack3D`): `{rounded.xl}` com borda dupla de `2px` lembrando cartas físicas laminadas.
- Palco final de conversão comercial em verde-petróleo: `{rounded.stage}`.
- Kickers, badges de status/parcela, ponto da marca e avatar: `{rounded.full}`.

## Components

| Componente | Especificação Visual |
| :--- | :--- |
| **LandingTopBar** | Barra superior `sticky` translúcida (`rgba(248, 249, 250, 0.88)` sobre `{colors.surface-base}`) com `backdrop-filter: blur(16px)` e borda inferior `{colors.border-subtle}` (altura `{spacing.topbar-height}` no desktop; 2 linhas enxutas no mobile). Logotipo `Aureus` em `{colors.primary}` com ponto `{colors.secondary}` à esquerda, `LandingTabSwitcher` ao centro e botão `Acessar o Aureus` à direita (composição em [Landing Desktop](mockups/key-landing-desktop.html) e [Landing Mobile](mockups/key-landing-mobile.html)). |
| **LandingTabSwitcher** | Pílula segmentada em `{colors.surface-raised}` com borda `{colors.border-default}` e `{rounded.md}`, abrigando 3 controles com cantos `{rounded.sm}`: `Visão Geral`, `Testar o Aureus` (rótulo curto `"Testar"` em `< 768px`) e `Engenharia`. Aba ativa preenchida em `{colors.primary}` com texto `{colors.surface-raised}`; inativas em `{colors.text-muted}`. A 2ª aba exibe badge `{rounded.full}` `"Sem login"` (`{colors.teal-bg}`/`{colors.teal-text}` quando inativa; `{colors.amber-bg}`/`{colors.amber-text}` quando ativa). |
| **PrimaryCtaButton** | Gatilho primário em `{colors.primary}` (hover `{colors.primary-light}`) com texto `{colors.surface-raised}`; variante invertida sobre palco escuro usa fundo `{colors.surface-raised}` e texto `{colors.primary}`; variante secundária sobre fundo claro usa `{colors.surface-raised}`, borda `{colors.border-control}` e texto `{colors.text-heading}`. Cantos `{rounded.sm}` (ou `{rounded.md}` na variante ampla de palco) e altura mínima `{spacing.touch-target-min}` em `< 768px`. |
| **ScrollStage3D** | Seção de rolagem com trilho `{spacing.scroll-track-desktop}` (`>= 768px`) ou `{spacing.scroll-track-mobile}` (`< 768px`) sobre `{colors.surface-base}` e palco `sticky` centralizado (ativo apenas em `min-height: {spacing.sticky-stage-min-height}`) com perspectiva `{spacing.perspective-desktop}` / `{spacing.perspective-mobile}`. Topo com kicker `{rounded.full}` (`{colors.teal-bg}`/`{colors.teal-text}`), título `{typography.hero-display.fontSize}` ou `{typography.scene-heading.fontSize}` e subtítulo `{typography.lead.fontSize}` limitado a 2 linhas. |
| **HeroProjectionRig3D** | Quadro tridimensional em `{colors.surface-raised}` (`{rounded.lg}`, borda `{colors.border-subtle}`) posicionado em perspectiva 3D acentuada no início da cena até o plano frontal (`0deg`). Inclui cabeçalho `{colors.surface-muted}`, card flutuante frontal de `Sobra Acumulada` com borda `{colors.primary}` e valor em `{colors.positive}`, e pílula flutuante de alívio em `{colors.amber-bg}` / `{colors.amber-text}` com filete `{colors.amber-border}` (ver Cena 1 em [Landing Desktop](mockups/key-landing-desktop.html)). |
| **InstallmentDeck3D** | Baralho de 6 cartas verticais proporcionais em `{colors.surface-raised}` (`{rounded.lg}`, borda `{colors.border-subtle}`) que parte de um único monte central em 3D e distribui 5 cartas de parcela (selo `{colors.negative-bg}`/`{colors.negative-text}`) lado a lado até destacar a 6ª carta de quitação com contorno `{colors.positive}` e fundo suave `{colors.positive-bg}`/`{colors.positive-text}` (ver Cena 2 em [Landing Desktop](mockups/key-landing-desktop.html)). |
| **CategoryBoosterPack3D** | Conjunto de 5 cartas colecionáveis laminadas em `{colors.surface-raised}` com cantos `{rounded.xl}` que iniciam empilhadas num único monte central em 3D e se abrem em leque largo (arco horizontal em `>= 768px` e cascata vertical em `< 768px`, ver [Landing Desktop](mockups/key-landing-desktop.html) e [Landing Mobile](mockups/key-landing-mobile.html)). As 4 cartas laterais representam sugestões iniciais (`Essencial` em `{colors.amber-bg}`/`{colors.amber-text}`, `Investimentos` em `{colors.teal-bg}`/`{colors.teal-text}`, `Lazer` em `{colors.accent-blue-bg}`/`{colors.accent-blue-text}` e `Não Essencial` em `{colors.negative-bg}`/`{colors.negative-text}`); a carta central `+ Suas Categorias` destaca-se em escala maior, filete `{colors.secondary}` e selo `{colors.primary}` com texto `{colors.surface-raised}`. |
| **ClosingConversionBanner** | Contêiner de encerramento comercial em `{colors.primary}` (`{rounded.stage}`, padding `{spacing.16}` `{spacing.12}` no desktop e `{spacing.6}` `{spacing.4}` no mobile), badge superior `{colors.amber-bg}`/`{colors.amber-text}`, título em `{colors.surface-raised}`, subtítulo em `{colors.teal-bg}` e par de ações (`PrimaryCtaButton` invertido + botão secundário translúcido com borda `{colors.teal-bg}` e texto `{colors.surface-raised}`). |
| **EngineeringCardGrid** | Layout exclusivo da aba `Engenharia` em grade de 2 colunas (`>= 768px`) ou 1 coluna (`< 768px`) com cartões `{colors.surface-raised}`, borda `{colors.border-subtle}`, `{rounded.lg}`, badge técnico `{colors.teal-bg}`/`{colors.teal-text}`, título `{typography.card-title.fontSize}` em `{colors.text-heading}` e tópicos objetivos em `{colors.text-muted}`. |
| **DemoModeBar** | Faixa compacta no topo da aba `Testar o Aureus` em `{colors.amber-bg}` com texto `{colors.amber-text}` e linha divisória `{colors.amber-border}`, trazendo botões `{rounded.sm}` para `"Restaurar exemplo"` (`{colors.surface-raised}` + borda `{colors.border-control}`) e `"Usar com meus dados (.dev)"` (`{colors.primary}` + texto `{colors.surface-raised}`). |
| **EmbeddedAureusSandbox** | Contêiner flexível (`flex-1 min-h-0`) em `{colors.surface-base}` que monta sem reestilização todo o catálogo visual especificado em [ux-aureus-product-2026-08-14/DESIGN.md](../ux-aureus-product-2026-08-14/DESIGN.md), preservando os tokens de superfície e tabela (`{colors.surface-raised}`, `{colors.surface-sep}`, `{colors.border-light}`), acentos de domínio (`{colors.accent-blue}`, `{colors.accent-red}`, `{colors.accent-rose}`, `{colors.primary}`) e ícones decorativos (`{colors.icon-decorative}`). |
| **LandingFooter** | Rodapé minimalista exibido em `Visão Geral` e `Engenharia` (intencionalmente omitido em `Testar o Aureus`), separado por borda `{colors.border-subtle}`, texto autoral em `{colors.text-muted}` e links em `{colors.primary}` com peso `600` e alvo mínimo `{spacing.touch-target-min}` no celular. |

## Do's and Don'ts

| Fazer | Não Fazer |
| :--- | :--- |
| Concentrar movimentos 3D expressivos (voo da grade e abertura de baralhos empilhados) nos palcos `sticky` da aba `Visão Geral` em viewports com altura `>= {spacing.sticky-stage-min-height}`. | Manter palcos `sticky` que cortem cartas em janelas baixas/zoom de 200% ou usar inclinações tímidas quase imperceptíveis no desktop. |
| Manter a aba `Visão Geral` 100% comercial, limpa e com no máximo duas linhas de texto de apoio por cena. | Misturar siglas de arquitetura, nomes de frameworks ou paredes de texto técnico na aba `Visão Geral`. |
| Montar na aba `Testar o Aureus` exatamente os mesmos componentes visuais do aplicativo real em coluna flexível (`flex-1 min-h-0`). | Criar um formulário diferente da interface oficial do Aureus ou aplicar `100dvh` duplicado dentro do sandbox. |
| Abrir `CategoryBoosterPack3D` e `InstallmentDeck3D` na vertical com profundidade Z em `< 768px` mantendo `overflow-x: clip`. | Permitir que cartas rotacionadas em 3D ultrapassem a largura da tela móvel e gerem scroll horizontal. |
| Animar apenas `transform` (`translate3d`, `rotateX`, `rotateY`, `rotateZ`, `scale`) e `opacity`, desativando rotação 3D em `prefers-reduced-motion: reduce`. | Animar `top`, `left`, `width` ou `height` durante o scroll ou forçar movimento 3D para quem pediu redução de movimento. |
| Alinhar valores monetários e percentuais com `tabular-nums`, restringir `{colors.text-secondary}` a `{colors.surface-raised}` e garantir bordas `>= 3,0:1` em todos os botões. | Usar `{colors.secondary}` ou `{colors.amber-border}` como texto sobre branco, texto branco sobre âmbar ou única borda de controle interativo. |
