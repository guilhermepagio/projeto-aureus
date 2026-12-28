# Coreografia 3D (`--p`), Degradação Estática e Diretrizes de Ativos SEO/OG

Companion normativo de [SPEC.md](SPEC.md) (`CAP-2`, `CAP-3`, `CAP-5`). Fecha os itens `Deferred` de `ARCHITECTURE-SPINE.md` (`AD-13`, `AD-14`, `AD-15`) relativos aos módulos internos seed, critérios objetivos de progressão `--p` das três cenas 3D, degradação estática e composição de `og-image.png` (`1200×630`) e demais arquivos de `public/`.

---

## 1. Estrutura Seed de Módulos e Componentes (`aureus-landing-page/src/`)

Espelha o Structural Seed de `ARCHITECTURE-SPINE.md` e os 10 componentes de `ux-aureus-landing-2026-12-08/DESIGN.md`:

| Módulo / Arquivo (seed) | Responsabilidade Objetiva |
| :--- | :--- |
| `src/index.css` | `@import "tailwindcss";`, `@theme` próprio (paleta, raios, tipografia em `rem`, `--breakpoint-md: 768px`), variáveis de layout (`--header-h`, `--top-chrome-h`), regras de `overflow: visible` em `html`/`body`/`#root`, `scroll-padding-top: var(--top-chrome-h)` em `html`, `overflow-x: clip` nas `<section>` externas, curvas `--p` e degradação `:root[data-stage="static"]` + `@media`. |
| `src/sections/sections.ts` | Catálogo estático fechado `SECTIONS` com exatamente 4 entradas (`visao-geral`, `parcelamento`, `categorias`, `engenharia`), rótulos desktop/mobile, ids de heading e constantes dos 4 destinos externos canônicos. |
| `src/scroll/scrollMath.ts` | Funções puras testáveis: `computeStageProgress`, `computeActiveSectionId` e `normalizeLandingUrl`. |
| `src/scroll/useLandingScroll.ts` | Hook único registrando 1 listener `scroll` passivo + `resize` + `requestAnimationFrame` (cleanup seguro em `<StrictMode>`), listeners vivos de `matchMedia` (`prefers-reduced-motion: reduce` e `min-height: 640px`), gestão exclusiva de `document.documentElement.dataset.stage` e escrita/limpeza de `--p`. |
| `src/scroll/SectionIndex.tsx` | `<nav aria-label="Índice da página">` adaptativo nas 4 faixas de viewport + `@media (hover: none)`, `aria-current="location"`, clique primário com `replaceState` + scroll + `focus({ preventScroll: true })`, tooltip hoverable/dismissible (`Escape`). |
| `src/components/LandingTopBar.tsx` | `<header>` `sticky` (`z-40`) com marca `"Aureus."` (fluxo de âncora para `#visao-geral`) e par de `PrimaryCtaButton` (rótulos compactos no mobile preservando WCAG 2.5.3 Label in Name). |
| `src/components/PrimaryCtaButton.tsx` | Botão/link com variantes `primary`, `secondary`, `inverted` e `ghost-on-dark`, `target="_blank"`, `rel="noopener noreferrer"` e indicação acessível `"(abre em nova aba)"`. |
| `src/components/ScrollStage3D.tsx` | Trilho vertical (`245vh` desktop / `210vh` mobile) + palco `sticky` (`z-10`, `max-height: calc(100dvh - var(--top-chrome-h))`, `justify-content: safe center`), kicker, heading `tabIndex={-1}`, subtítulo, arena 3D e dica de rolagem. |
| `src/sections/HeroProjectionRig3D.tsx` | Cena `#visao-geral`: quadro tabular acessível (`<caption class="sr-only">`, `scope="col"`, `<th scope="row">`) + cartões `Sobra Acumulada` e alívio financeiro. |
| `src/sections/InstallmentDeck3D.tsx` | Cena `#parcelamento`: 6 cartas `<article>` (`<h3>`, não focáveis por `Tab`) — 5 parcelas mensais + 6ª carta verde `Quitado`. |
| `src/sections/CategoryBoosterPack3D.tsx` | Cena `#categorias`: 5 cartas `<article>` (`<h3>`, não focáveis por `Tab`) — 4 sugestões práticas ao redor de `"+ Suas Categorias"`. |
| `src/sections/ClosingConversionBanner.tsx` | Faixa comercial verde-petróleo posicionada antes de `#engenharia`, fora de `SECTIONS`, com foco invertido `#ffffff`. |
| `src/sections/EngineeringCardGrid.tsx` | Cena `#engenharia`: único bloco técnico da página com os 4 pilares verificados (`Backend & Dados`, `Segurança & Frontend`, `Qualidade Contínua`, `Spec-Driven Development`) e CTAs GitHub/LinkedIn. |
| `src/components/LandingFooter.tsx` | Rodapé minimalista com crédito autoral e 4 links canônicos (`min-height: 40px`). |

---

## 2. Critérios Objetivos de Progressão `--p` das Cenas 3D

O hook `useLandingScroll` grava apenas `--p` (`0` a `1`, precisão de 4 casas ou número clampado) no elemento de trilho/cena durante `data-stage="dynamic"`. Todas as animações operam exclusivamente sobre `transform` e `opacity` via `calc()` / `clamp()` em CSS puro (sem WebGL nem bibliotecas externas de animação). Se alguma regra `@supports (animation-timeline: ...)` existir, ela é estritamente secundária e obrigatoriamente suprimida por `animation: none !important` sob `[data-stage="static"]` e `@media (prefers-reduced-motion: reduce), (max-height: 639.98px)`.

### 2.1 Marcos Globais e Platô Precoce
- **Entrada (`--p = 0.00`):** cena visível em postura inicial 3D (painel inclinado / baralhos agrupados com bordas aparentes sugerindo expansão).
- **Dica de rolagem (`.scroll-hint`):** `opacity: clamp(0, 1 - var(--p) * 3, 1)` — desaparece completamente em `--p >= 0.34`; oculta (`display: none`) em `data-stage="static"`.
- **Platô aberto legível:** todas as cenas completam a abertura total até `--p <= 0.62` e permanecem **100% estáveis, legíveis e sem oclusão de texto** no restante do trilho (`--p ∈ [0.62, 1.00]`), cumprindo `EXPERIENCE.md §State Patterns`.
- **Orçamento vertical compacto (`min-height: 640px` e `max-height: 759.98px`):** padding do palco, tipografia fluida (`clamp()`) e altura mínima das cartas retraem-se para que heading, subtítulo, CTAs e arena caibam integralmente dentro de `calc(100dvh - var(--top-chrome-h))` com `justify-content: safe center` sem empurrar o título para trás de `LandingTopBar`.

### 2.2 Curvas e Formações por Cena e Viewport

| Cena / Componente | Janela ativa `--p` (platô em `1`) | Desktop amplo (`>= 1160px`) | Tablet / Desktop compacto (`768px..1159px`) | Mobile (`< 768px`) |
| :--- | :--- | :--- | :--- | :--- |
| **`#visao-geral` — `HeroProjectionRig3D`** | `t = clamp(0, var(--p) / 0.55, 1)` (platô `[0.55..1.00]`) | Nivela de `rotateX(34deg) rotateY(-14deg) rotateZ(4deg) scale(0.88) translateY(24px)` (`t=0`) até `rotateX(0deg) rotateY(0deg) rotateZ(0deg) scale(1) translateY(0px)` (`t=1`); cartões flutuantes em `translateZ(100px)`/`translateZ(85px)` assentam sem vazar lateralmente (`>= 1024px`). | Em `< 1024px`, cartões flutuantes zeram offsets negativos externos (em fluxo acima do quadro); abaixo de `960px`, tabela oculta colunas extras mantendo 4–5 colunas legíveis. Quadro nivela de `rotateX(24deg) rotateY(-8deg) scale(0.92)` até plano `0deg`/`scale(1)`. | Cartão resumido nivela de `rotateX(18deg) rotateY(-6deg) scale(0.95)` (`t=0`) até plano `0deg`/`scale(1)` (`t=1`), 100% contido em `gutter: 16px`. |
| **`#parcelamento` — `InstallmentDeck3D` (6 cartas)** | Escalonamento por carta `k ∈ 1..6`: `t_k = clamp(0, (var(--p) - (0.05 + (k-1)*0.04)) / 0.37, 1)` (todas abertas em `--p = 0.62`, platô `[0.62..1.00]`) | Abre de monte central empilhado em arco horizontal proporcional ao contêiner (`±min(83px, 8cqi)`, `±min(249px, 23cqi)`, `±min(415px, 39cqi)` sobre arena `container-type: inline-size; max-width: 1060px`), destacando a 6ª carta verde (`Quitado`) em `translateY(-16px) translateZ(85px) scale(1.05)` sem recorte lateral nem colisão com `SectionIndex`. | Formação em grade `3+3` (`grid-template-columns: repeat(3, minmax(0, 1fr))`), onde `t_k` anima entrada de `translateY(28px) rotateX(14deg)` + `opacity: 0.25` até `transform: none; opacity: 1` sem sobreposição entre cartas. | Pilha vertical de 6 cartas compactas (`<article>`), onde `t_k` anima de `translateY(18px) rotateX(12deg)` + `opacity: 0.35` até `transform: none; opacity: 1` com zero oclusão de texto. |
| **`#categorias` — `CategoryBoosterPack3D` (5 cartas)** | `t = clamp(0, (var(--p) - 0.06) / 0.52, 1)` (platô `[0.58..1.00]`) | Pacote central inclinado (`rotateX(20deg) rotateY(-16deg)`) gira e abre em leque simétrico proporcional (`container-type: inline-size; max-width: 1080px`: `0`, `±min(200px, 19cqi)`, `±min(395px, 37cqi)`, `rotateZ` `0`/`±7deg`/`±14deg`, `rotateY` `0`/`±10deg`/`±18deg`), mantendo `"+ Suas Categorias"` no centro em `translateY(-18px) translateZ(110px) scale(1.05)` sem oclusão de texto nas 5 cartas. | Formação `2+1+2` (grade 3 colunas centralizando `"+ Suas Categorias"` ou duas fileiras equilibradas), onde `t` anima de `translateY(24px) rotateX(14deg) scale(0.95)` até estado aberto `transform: none; opacity: 1` sem recorte lateral. | Cascata vertical de 5 cartas `<article>` 100% legíveis com `"+ Suas Categorias"` em destaque no meio; `t` anima de `translateY(16px) rotateX(10deg)` + `opacity: 0.4` até abertura plena com zero oclusão. |

### 2.3 Contrato de Degradação Estática e Recuperação Dinâmica

| Condição | Estado em `<html>` | Comportamento Obrigatório (CSS + Hook JS) |
| :--- | :--- | :--- |
| **Pré-hidratação / JS desabilitado** | `data-stage="static"` (hardcoded em `index.html`) | Todas as cenas nascem abertas (`--p: 1`, `position: static`, `height: auto`, `max-height: none`, `animation: none`, `transition: none`, `transform: none`, `.scroll-hint` oculta). |
| **`prefers-reduced-motion: reduce`** | `data-stage="static"` | Espelhado por `@media (prefers-reduced-motion: reduce)`; hook remove `--p` inline (`removeProperty('--p')`) e proíbe novas escritas inline; navegação por âncora usa `behavior: 'auto'`. |
| **Viewport com altura `< 640px`** | `data-stage="static"` | Espelhado por `@media (max-height: 639.98px)`; remove `sticky` e `245vh`/`210vh`, libera fluxo vertical natural sem cortar headings ou cartas (inclusive sob zoom de texto `200%` ou celular em paisagem); proíbe `--p` inline. |
| **Retorno para altura `>= 640px` sem redução de movimento** | `data-stage="dynamic"` | Listeners vivos de `matchMedia('(prefers-reduced-motion: reduce)')` e `matchMedia('(min-height: 640px)')` promovem `<html>` imediatamente para `data-stage="dynamic"` e disparam recálculo imediato de `--p` e `activeSectionId`. |

---

## 3. Diretrizes de `og-image.png` (`1200×630`) e Ativos Estáticos (`public/` + `index.html`)

### 3.1 Composição e Conteúdo de `public/og-image.png`
- **Formato e dimensões obrigatórias:** PNG RGB válido, exatamente **`1200 × 630` px** (proporção `1.91:1`), tamanho alvo `< 300 KB` para carregamento imediato em scrapers (WhatsApp, LinkedIn, X, Telegram, Discord).
- **Zona de segurança:** margem interna mínima de **`64px`** nas quatro bordas para que cortes quadrados ou arredondados de clientes sociais não cortem logotipo, manchete nem números.
- **Identidade visual e contraste:** fundo claro `#f8f9fa` com cartões elevados `#ffffff`, faixa/acentos em Deep Teal `#004d40`, ponto/selo de destaque em Warm Amber `#ffb300` / `#fef3c7` (com texto `#78350f`), valores positivos em `#15803d`, família `Plus Jakarta Sans` e contraste mínimo WCAG AA (`>= 4,5:1` em texto; nunca `#ffb300` como texto sobre claro).
- **Layout horizontal (2 colunas):**
  - **Esquerda (~58%):** marca `"Aureus."` (`#004d40` + ponto `#ffb300`), manchete comercial (`"Seus próximos 24 meses, visíveis antes da próxima compra."`), subtítulo curto (`"Planejamento financeiro pessoal com clareza de parcelas e sobra mensal."`) e assinatura da URL canônica `aureus.guilhermepagio.com.br`.
  - **Direita (~42%):** mini-prévia limpa e estilizada evocando o quadro de projeção do hero (`Sobra Acumulada` positiva em `#15803d` + barras/linhas mensais minimalistas).
- **Restrições editoriais:** zero jargão técnico (`Java`, `Spring`, `React`, `PostgreSQL`, `OAuth`, `BMad`), zero métricas fabricadas de usuários e zero promessa de recursos da V2.
- **Verificação automatizada:** o teste de ativos em `verification-matrix.md` lê o cabeçalho binário PNG (assinatura `\x89PNG\r\n\x1a\n` + chunk `IHDR` bytes `16..23`) para comprovar `width === 1200` e `height === 630`.

### 3.2 Demais Ativos Públicos e Cabeçalho Estático (`index.html`)
- **`public/favicon.svg`:** ícone vetorial quadrado (`viewBox="0 0 32 32"`) usando `#004d40` (fundo/monograma `"A"`) e `#ffb300` (ponto característico da marca), legível em `16×16` e `32×32`.
- **`public/robots.txt`:** permite rastreamento (`User-agent: *`, `Allow: /`) e declara exclusivamente `Sitemap: https://aureus.guilhermepagio.com.br/sitemap.xml`.
- **`public/sitemap.xml`:** XML Sitemap `0.9` válido contendo apenas a raiz canônica `<loc>https://aureus.guilhermepagio.com.br/</loc>`.
- **`index.html` (metadados estáticos obrigatórios, sem biblioteca de head e com `base: '/'` no Vite):**
  - `<html lang="pt-BR" data-stage="static">`
  - `<meta charset="UTF-8" />` e `<meta name="viewport" content="width=device-width, initial-scale=1.0, viewport-fit=cover" />`
  - `<title>Aureus — Planejamento Financeiro Pessoal com Visão de 24 Meses</title>`
  - `<meta name="description" content="Visualize seus próximos 24 meses, acompanhe cada parcela mês a mês e teste o Aureus interativo sem criar conta." />`
  - `<link rel="canonical" href="https://aureus.guilhermepagio.com.br/" />`
  - `<link rel="icon" type="image/svg+xml" href="/favicon.svg" />`
  - `<link rel="preconnect" ...>` + `<link rel="stylesheet" ...>` carregando `Plus Jakarta Sans` (`400;600;700`, `display=swap`)
  - Open Graph: `og:title`, `og:description`, `og:type="website"`, `og:locale="pt_BR"`, `og:url="https://aureus.guilhermepagio.com.br/"`, `og:image="https://aureus.guilhermepagio.com.br/og-image.png"`, `og:image:width="1200"`, `og:image:height="630"`, `og:image:alt` descritivo em PT-BR
  - Twitter/X: `twitter:card="summary_large_image"`, `twitter:title`, `twitter:description`, `twitter:image`
