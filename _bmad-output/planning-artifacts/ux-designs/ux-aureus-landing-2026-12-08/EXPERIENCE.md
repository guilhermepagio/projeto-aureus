---
name: Aureus Landing Page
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
---

# Aureus Landing Page — Experience Spine

## Foundation

A Landing Page do Aureus (`aureus.guilhermepagio.com.br`, Épico 11 — `FR61`, `UX-DR19`) é uma aplicação web pública, estática e totalmente desacoplada em `aureus-landing-page/` (React + TypeScript + Tailwind CSS v4), sem backend, sem chamadas a `/api`, sem autenticação, sem `localStorage`/`sessionStorage`/`indexedDB`/cookies e sem importação de código ou estilos de `aureus-frontend-web/`. O simulador interativo sem login (`/demonstracao/*`, `FR65`, `UX-DR20`) vive exclusivamente em `aureus-frontend-web/` (Épico 10) e é acionado por CTAs externos da landing.

O contrato visual (tokens, geometria, empilhamento e aparência dos componentes) reside em [DESIGN.md](DESIGN.md); este documento governa a arquitetura da informação em página única rolável na rota `/`, o catálogo fechado de 4 seções, o comportamento do indicador scroll-spy `SectionIndex`, a coreografia 3D, a normalização de rotas legadas, SEO/Open Graph estático, redirect `308` `.com` → `.com.br`, acessibilidade e jornadas. Detalhes de implementação de hooks, fórmulas numéricas e regras de borda seguem [ARCHITECTURE-SPINE.md](../../architecture/architecture-projeto-aureus-docs-2026-08-14/ARCHITECTURE-SPINE.md) (`AD-12`–`AD-16`). O breakpoint `md` (`768px`) separa mobile (`< 768px`) de tablet/desktop (`>= 768px`), com expansão do `SectionIndex` para rótulos fixos em `>= 1440px`. Em caso de conflito com os esboços estáticos em `mockups/` ou `wireframes/`, prevalecem [DESIGN.md](DESIGN.md) e este documento.

## Information Architecture

Mapa estrutural em [Arquitetura da Informação da Landing](wireframes/ia-2026-12-08.excalidraw) (com [Landing Desktop](mockups/key-landing-desktop.html), [Landing Mobile](mockups/key-landing-mobile.html) e o wireframe atualizados para o modelo em página única com `SectionIndex`, sem resquícios pré-pivô).

| Superfície | Acesso a partir de | Finalidade |
| :--- | :--- | :--- |
| **Redirecionamento `.com`** | Entrada em `aureus.guilhermepagio.com/*` | Redirect HTTP permanente `308` na borda para `https://aureus.guilhermepagio.com.br/$1`, preservando caminho e query string (`AD-15`) |
| **Página Única (`/`)** | Entrada em `aureus.guilhermepagio.com.br/` ou após normalização | Narrativa comercial 3D nas 3 cenas iniciais, fechamento comercial e seção de Engenharia na base, acompanhados pelo `SectionIndex` |
| **Normalização de URL** | Rotas legadas (`/engenharia`, `/testar`), query `?tab=*`, caminhos desconhecidos ou `#hash` inválido | Reescreve a URL para `/` preservando parâmetros de campanha e posiciona a página no destino válido (`§State Patterns`, `AD-13`) |

Catálogo fechado `SECTIONS` da página única `/` (exatamente 4 entradas na ordem visual):

| Ordem | Âncora (`id`) | Rótulo desktop | Rótulo mobile | Papel na página |
| :---: | :--- | :--- | :--- | :--- |
| 1 | `#visao-geral` | "Visão Geral" | "Visão Geral" | Único `<h1>`, proposta comercial de 24 meses sem jargão técnico, CTAs para Demonstração e Aplicação e nivelamento 3D (`HeroProjectionRig3D`). |
| 2 | `#parcelamento` | "Parcelamento" | "Parcelas" | `<h2>`, monte 3D de 6 cartas distribuindo 5 parcelas pelos meses até a 6ª carta verde de quitação e subida da sobra (`InstallmentDeck3D`). |
| 3 | `#categorias` | "Categorias" | "Categorias" | `<h2>`, pacote 3D de 5 cartas exibindo "Essencial", "Investimentos", "Lazer" e "Não Essencial" como sugestões práticas ao redor de "+ Suas Categorias", reforçando criação livre (`CategoryBoosterPack3D`). |
| 4 | `#engenharia` | "Engenharia" | "Engenharia" | `<h2>`, único bloco técnico da página (`EngineeringCardGrid`) com 4 pilares verificados nas `sources:` e CTAs para GitHub e LinkedIn. |

Regras estruturais complementares:
- **Âncora externa**: `id` e `ref` de cada entrada em `SECTIONS` ligam-se exclusivamente ao elemento `<section>` externo — nunca ao filho `position: sticky` (`AD-13`).
- **`ClosingConversionBanner`**: posicionado imediatamente antes de `#engenharia`, fora de `SECTIONS` e sem entrada no `SectionIndex`, oferecendo escolha direta entre Demonstração e Aplicação.
- **Pilares verificados de `#engenharia`** (conforme [ARCHITECTURE-SPINE.md](../../architecture/architecture-projeto-aureus-docs-2026-08-14/ARCHITECTURE-SPINE.md), [epics.md](../../epics.md), [por-que-o-projeto-e-assim.md](../../../../aureus-docs/por-que-o-projeto-e-assim.md) e [testing.md](../../../../aureus-docs/architecture/testing.md)):
  - **Backend & Dados**: Monólito Modular Java 21 + Spring Boot, PostgreSQL sob Flyway (`ddl-auto=validate`), isolamento multi-tenant `@TenantId`, `Idempotency-Key` e logs pós-commit sem PII.
  - **Segurança & Frontend**: Google OAuth 2.0/OIDC (`HttpOnly` + CSRF) e frontend React 19 / Tailwind v4 responsivo (com o simulador `/demonstracao/*` em `aureus-frontend-web/`, desacoplado da landing).
  - **Qualidade Contínua**: pirâmide de 4 camadas (unitários JVM, Testcontainers Postgres, Vitest/RTL e Playwright E2E Desktop/Mobile — conforme `AD-8`–`AD-11` e Épicos 9 e 12; `testing.md` reflete a base de 3 camadas até o fechamento da Story 9.4) bloqueando PRs no CI.
  - **Spec-Driven Development**: processo AI-First com `BMad Method`, documentação humana de racional em `aureus-docs/` e versionamento independente por pacote (`AD-16`).
- A página encerra-se com `LandingFooter` na base.

## Voice and Tone

Português BR direto, confiante e sem hipérboles, mantendo fronteira rígida entre linguagem comercial e linguagem técnica:

| Fazer | Não Fazer |
| :--- | :--- |
| Em `#visao-geral`, `#parcelamento`, `#categorias` e `ClosingConversionBanner`: "Seus próximos 24 meses, visíveis antes da próxima compra." | Citar `Java 21`, `Spring Boot`, `@TenantId`, `HttpOnly`, `Flyway`, `Playwright` ou `BMad` antes de `#engenharia` |
| Simplificar termos do glossário interno nas cenas comerciais ("Sobra Acumulada" e "Sobra Livre do Mês" no lugar de "Sobra Retroativa Acumulada" e "Sobra do Mês") para leitura imediata | Usar jargão contábil/técnico pesado no primeiro contato comercial |
| Em `#categorias`: "Comece com sugestões práticas ou crie quantas categorias quiser." | Sugerir que o Aureus limita o usuário a 4 categorias fixas |
| Nos CTAs externos: "Testar sem login" (Demonstração), "Entrar com Google" / "Acessar o Aureus" (Aplicação) | Prometer cadastro por e-mail/senha local (inexistente na V1) ou afirmar que o simulador roda embutido na landing |
| Em `#engenharia`: explicar o porquê prático das escolhas de arquitetura, segurança, testes e processo AI-First com links verificáveis para o repositório | Inventar métricas de uso ou apresentar recursos de V2 (Dark Mode, Open Banking, app Flutter) como disponíveis |

## Component Patterns

Especificações visuais correspondentes residem em [DESIGN.md](DESIGN.md) (`## Components`). Os 4 destinos externos canônicos e a mecânica de âncoras são definidos uma única vez em `§Interaction Primitives`.

| Componente | Onde aparece | Regras de Comportamento |
| :--- | :--- | :--- |
| **LandingTopBar** | Topo global da página `/` | Permanece fixa durante a rolagem. Clicar em "Aureus." rola para `#visao-geral` pelo mesmo fluxo de âncora do índice; os CTAs levam diretamente à Demonstração e à Aplicação. |
| **SectionIndex** | Lateral direita (`>= 768px`) ou faixa superior (`< 768px` / `hover: none`) | Expõe `<nav aria-label="Índice da página">` com os 4 links de `SECTIONS`, marca a seção ativa com `aria-current="location"` conforme a rolagem e aciona a navegação explícita por âncora (`§Interaction Primitives`). No modo compacto (`768px..1439px`), revela o rótulo em hover/foco e o dispensa com `Escape`. |
| **PrimaryCtaButton** | `LandingTopBar`, `#visao-geral`, `ClosingConversionBanner` e `#engenharia` | Aciona os destinos externos canônicos (Aplicação, Demonstração, GitHub e LinkedIn) segundo a política de abertura em nova aba de `§Interaction Primitives`. |
| **ScrollStage3D** | `#visao-geral`, `#parcelamento` e `#categorias` | No modo dinâmico, interpola o progresso de rolagem (`0` → `1`) nas transformações 3D filhas e oculta a dica de rolagem quando o leque abre; no modo estático (`§State Patterns`), libera o fluxo vertical mantendo todo o conteúdo aberto e legível. |
| **HeroProjectionRig3D** | `#visao-geral` | Parte de inclinação 3D pronunciada com cartões de destaque projetados no eixo Z e nivela-se até o plano frontal (`0deg`) ao final da cena, permanecendo nivelado. |
| **InstallmentDeck3D** | `#parcelamento` | Parte de um monte central com bordas visíveis sugerindo expansão; conforme a rolagem avança, distribui sequencialmente as 5 parcelas pelos meses e destaca a 6ª carta de quitação (atingindo abertura legível cedo no trilho e permanecendo estável até a próxima seção). |
| **CategoryBoosterPack3D** | `#categorias` | Parte de 5 cartas empilhadas com bordas aparentes no centro; conforme a rolagem avança, gira e abre o leque destacando "+ Suas Categorias" no plano mais alto (com abertura legível precoce e zero oclusão de texto no estado aberto em qualquer viewport). |
| **ClosingConversionBanner** | Entre `#categorias` e `#engenharia` | Oferece escolha direta entre experimentar a Demonstração sem login e entrar com Google na Aplicação, sem entrada própria no `SectionIndex`. |
| **EngineeringCardGrid** | `#engenharia` | Organiza os 4 pilares técnicos em leitura escaneável e expõe os CTAs diretos para GitHub e LinkedIn. |
| **LandingFooter** | Base da página `/` | Reúne links diretos para Aplicação, Demonstração, GitHub e LinkedIn. |

## State Patterns

| Estado | Superfície | Tratamento |
| :--- | :--- | :--- |
| **Carregamento inicial (pré-hidratação segura)** | Página `/` | Renderização estática imediata sem requisições a `/api`, sem sessão e sem skeleton bloqueante. O HTML inicial parte com `<html lang="pt-BR" data-stage="static">` para garantir cartas abertas e legíveis antes da hidratação ou sem JS; ao hidratar em viewport `>= {spacing.sticky-stage-min-height}` sem `prefers-reduced-motion: reduce`, promove `<html>` para `data-stage="dynamic"`. |
| **Progresso de scroll 3D (`0` → `1`)** | `#visao-geral`, `#parcelamento`, `#categorias` (`data-stage="dynamic"`) | O progresso normalizado (`AD-14`) interpola o nivelamento do hero e a abertura dos baralhos; a revelação legível completa cedo no trilho (por volta de metade do percurso) e permanece estável e sem oclusão até a transição para a seção seguinte. |
| **Sincronização passiva do `SectionIndex`** | `SectionIndex` | Durante a rolagem e redimensionamento, o indicador acompanha a seção visível (destacando a primeira no topo e a última no fim da página, conforme `AD-14`) e move `aria-current="location"` sem gravar entradas no histórico nem chamar `history.replaceState`. |
| **Navegação explícita por âncora / `hashchange`** | `SectionIndex`, marca "Aureus." e barra de endereços | Segue integralmente o contrato de clique e foco de `§Interaction Primitives` (atualização via `history.replaceState`, rolagem até a `<section>` externa e foco no heading). |
| **Foco e hover interativo (tooltip compacto)** | `SectionIndex` (`768px..1439px` com hover) e CTAs | O rótulo do marcador compacto abre em `:hover` e `:focus-visible`, permanece aberto quando o ponteiro se desloca sobre o próprio rótulo (*Hoverable*, sem lacuna morta) e fecha com `Escape` mantendo o foco no link (*Dismissible*, WCAG 1.4.13). |
| **Degradação estática (`data-stage="static"`)** | Página `/` (`prefers-reduced-motion: reduce`, altura `< {spacing.sticky-stage-min-height}` ou pré-hidratação) | Espelhado em CSS por `@media (prefers-reduced-motion: reduce), (max-height: 639.98px)`, desativa trilhos `sticky`, impede animações/transições (inclusive `@supports (animation-timeline: ...)`), remove progresso inline, oculta dicas de animação 3D e exibe todas as cartas abertas em fluxo natural. Quando a viewport retorna para altura `>= {spacing.sticky-stage-min-height}` sem redução de movimento, listeners de `matchMedia` restauram `data-stage="dynamic"` em `<html>` e recalculam estado imediatamente. |
| **Redirecionamento `.com` (`308`)** | `aureus.guilhermepagio.com/*` | Redirect HTTP `308` permanente para `.com.br` preservando caminho e query string (`#hash` é client-side e não trafega ao servidor, conforme `AD-15`). |
| **Rota ou parâmetro legado / inválido** | Entrada em `/engenharia`, `/testar`, `?tab=*`, caminho desconhecido ou `#hash` inválido | Na montagem e em `hashchange`, a normalização (`AD-13`) reescreve o caminho para `/` via `history.replaceState`, remove todas as chaves `tab` mantendo demais parâmetros (como UTM) na ordem original, direciona `/engenharia` ou `?tab=engenharia` (sem hash válido) para `#engenharia` (rolando sem animação) e reescreve `/testar`, `?tab=testar`, `?tab=visao-geral`, caminhos desconhecidos e hashes inválidos para `/`, levando ao topo (`#visao-geral`). |
| **Asset estático ausente (`404`)** | `/assets/*` ou arquivos ausentes com extensão | Retorna HTTP `404` real sem cair no fallback SPA para `/index.html` (`AD-15`). |

## Interaction Primitives

- **Ciclo único de rolagem**: um único ciclo agendado via `requestAnimationFrame` (1 cálculo por frame), alimentado por listeners de `scroll` (passivo) e `resize`, atualiza simultaneamente o progresso das cenas 3D e a seção ativa do `SectionIndex` (`AD-14`), preservando 100% da inércia nativa do navegador sem WebGL nem bibliotecas externas de animação.
- **Navegação por âncora no `SectionIndex` e na marca**: cliques com teclas modificadoras ou botão não primário (`AD-13`) preservam o comportamento nativo do navegador; o clique primário chama `e.preventDefault()`, executa `history.replaceState` preservando a query string (`"/" + location.search + "#" + id`), rola a página até a `<section>` externa (`behavior: 'auto'` sob redução de movimento; `'smooth'` nos demais casos) e move o foco para o heading da seção (`tabIndex={-1}`) com `focus({ preventScroll: true })`.
- **Destinos externos canônicos**: todos os links externos abrem em nova aba (`target="_blank"`) com `rel="noopener noreferrer"` e indicação acessível "(abre em nova aba)" (`sr-only` ou equivalente):
  - **Aplicação**: `https://aureus.guilhermepagio.dev`
  - **Demonstração**: `https://aureus.guilhermepagio.dev/demonstracao`
  - **GitHub**: `https://github.com/guilhermepagio/projeto-aureus`
  - **LinkedIn**: `https://www.linkedin.com/in/guilhermepagio/`

## Accessibility Floor

Contraste visual, inversão do anel de foco em fundos escuros, alvos mínimos de toque e reflow sem overflow horizontal seguem [DESIGN.md](DESIGN.md) (`## Colors` e `## Layout & Spacing`):

- **Landmarks e hierarquia de headings**: `<header>`, `<nav aria-label="Índice da página">`, `<main>` único, `<footer>` único, `<h1>` único em `#visao-geral`, `<h2>` nas demais entradas de `SECTIONS` (os 4 headings de seção com `tabIndex={-1}` e cada `<section>` vinculada por `aria-labelledby` ao `id` de seu heading) e `<h2>` no `ClosingConversionBanner` (fora de `SECTIONS`). A tabela ilustrativa de `HeroProjectionRig3D` declara `<caption class="sr-only">`, `scope="col"` e `<th scope="row">`.
- **Foco não oculto e indicação de localização (WCAG 2.4.11 / 4.1.2)**: o `SectionIndex` marca a seção ativa com `aria-current="location"`, transfere foco via `focus({ preventScroll: true })` (sem brigar com a rolagem suave) e apoia-se em `scroll-padding-top: var(--top-chrome-h)` e `justify-content: safe center` para impedir que headings ou controles focados fiquem atrás do topo fixo.
- **Rótulos acessíveis e Label in Name (WCAG 2.5.3 / 1.4.13)**: marcadores compactos sem texto visível (`768px..1439px`) declaram `aria-label` igual ao rótulo completo da seção ("Visão Geral", "Parcelamento", "Categorias", "Engenharia") e exibem tooltips dispensáveis por `Escape` e sobreponíveis pelo ponteiro. No mobile (`< 768px`), os rótulos curtos da barra superior ("Testar" → `aria-label="Testar sem login"`, "Acessar" → `aria-label="Acessar o Aureus"`) preservam o texto visível como prefixo exato do nome acessível; no `SectionIndex` mobile, "Parcelas" usa o próprio texto visível como nome acessível (sem sobrescrever com "Parcelamento", evitando violação de WCAG 2.5.3).
- **Leitura assistiva nas cenas 3D**: as arenas 3D usam `role="group"` (ou `<figure>` com legenda `sr-only`), e as cartas de `InstallmentDeck3D` e `CategoryBoosterPack3D` são `<article>` narrativos (com `<h3>` nos títulos de carta) não focáveis por `Tab` (evitando paradas de foco ocultas no monte inicial), preservando a ordem lógica do DOM e marcando ornamentos decorativos com `aria-hidden="true"`.
- **Segurança vestibular e zoom `200%` (WCAG 2.3.3 / 1.4.4 / 1.4.10)**: `prefers-reduced-motion: reduce` ou viewport com altura `< {spacing.sticky-stage-min-height}` acionam imediatamente `data-stage="static"` (suprimindo toda animação/transição, inclusive `@supports (animation-timeline: ...)`), mantêm rolagem instantânea (`behavior: 'auto'`) e permitem ampliação de texto até `200%` sem cortes.

## Responsive & Platform

Geometria, tokens de espaçamento, empilhamento (`z-index`), reserva lateral do `<main>` e `overflow-x: clip` residem em [DESIGN.md](DESIGN.md) (`## Layout & Spacing`), ilustrados em [Landing Desktop](mockups/key-landing-desktop.html) e [Landing Mobile](mockups/key-landing-mobile.html). Abaixo constam apenas as adaptações de interação e copy por faixa:

| Viewport | Adaptação Comportamental e de Copy |
| :--- | :--- |
| **`>= 1440px` (Desktop Amplo)** | `LandingTopBar` exibe "Testar sem login" e "Acessar o Aureus". `SectionIndex` mantém os 4 rótulos fixos sempre visíveis à direita. Baralhos 3D abrem em arco horizontal completo; `EngineeringCardGrid` em 2 colunas. |
| **`768px..1439px` (Tablet e Desktop Padrão)** | `LandingTopBar` mantém os rótulos completos. Em dispositivos com ponteiro hover, `SectionIndex` exibe marcadores compactos que revelam o rótulo à esquerda em hover/foco (dispensável via `Escape`); em tablets puramente touch (`hover: none`), adota a faixa superior `sticky` com rótulos visíveis para evitar toque às cegas. Abaixo de `1160px`, baralhos 3D ajustam a abertura proporcionalmente (`3+3` / `2+1+2`) sem recorte lateral; `EngineeringCardGrid` mantém 2 colunas. |
| **`< 768px` (Mobile até `767px`)** | `LandingTopBar` compacta a copy para "Testar" e "Acessar" em linha única. `SectionIndex` opera em faixa superior `sticky` com "Visão Geral", "Parcelas", "Categorias" e "Engenharia". Cenas 3D abrem em cascata vertical sem oclusão de texto; `EngineeringCardGrid` empilha em 1 coluna. |

## SEO, Metadata & Domain Canonicalization

Requisitos de descoberta e prévia de compartilhamento em portfólio/currículo (`FR61`, `UX-DR19`, `Story 11.2`; detalhes de `vercel.json`, `robots.txt` e `sitemap.xml` em `AD-15`):

- **Domínio canônico e redirect `308`**: `https://aureus.guilhermepagio.com.br/` é a única URL canônica (`<link rel="canonical" href="https://aureus.guilhermepagio.com.br/" />` fixa em `index.html`), com redirect HTTP `308` permanente a partir de `aureus.guilhermepagio.com/*` preservando caminho e query string.
- **Metadados estáticos em `index.html`**: `<html lang="pt-BR" data-stage="static">`, `<title>` comunicando nome e proposta de 24 meses (ex.: "Aureus — Planejamento Financeiro Pessoal com Visão de 24 Meses"), `meta description`, `og:title`, `og:description`, `og:type="website"`, `og:locale="pt_BR"`, `og:url` (`https://aureus.guilhermepagio.com.br/`), `og:image` em `https://aureus.guilhermepagio.com.br/og-image.png` (`1200×630` com `og:image:width`, `og:image:height` e `og:image:alt`) e `twitter:card="summary_large_image"`.
- **Identidade de aba e rastreamento**: `/favicon.svg` alinhado a `{colors.primary}` / `{colors.secondary}`, acompanhado de `robots.txt` e `sitemap.xml` referenciando exclusivamente o domínio canônico (com `sitemap.xml` listando apenas a raiz canônica) e fallback SPA sem capturar `/assets/` nem arquivos ausentes com extensão (`AD-15`).

## Inspiration & Anti-patterns

- **Inspirações**:
  - *Páginas de produto da Apple*: palcos `sticky` limpos com tipografia de grande impacto, poucas palavras por dobra e elementos 3D responsivos à rolagem.
  - *Abertura de pacote de cartas colecionáveis (booster pack reveal)*: monte central que gira em 3D e abre em leque destacando "+ Suas Categorias".
  - *Clareza funcional do Aureus*: superfícies claras e escaneáveis, com transição visual sem atrito para a Aplicação e a Demonstração.
- **Padrões banidos**:
  - Barra de abas multissuperfície ou simulador financeiro embutido na landing (pertence ao Épico 10 em `aureus-frontend-web/`).
  - Jargão técnico antes de `#engenharia`, ou afirmação de que existem apenas 4 categorias fixas.
  - Chamar `history.replaceState` durante rolagem passiva, ler/gravar em web storage ou cookies, ou acoplar código/CSS com `aureus-frontend-web/`.
  - Sequestro da rolagem nativa, `overflow-x: hidden` quebrando `position: sticky`, oclusão de texto nas cartas abertas, overflow horizontal ou palcos `sticky` cortando conteúdo em alturas baixas.

## Key Flows

As jornadas abaixo cobrem `FR61`, `UX-DR19` e as Stories `11.1` e `11.2` em mobile e desktop, usando protagonistas nomeados (`Mariana`, `André` e `Felipe`).

### Flow 1: Descobrir o Produto pelo Celular, Abrir o Leque 3D e Ir para a Demonstração (Mariana)
1. Mariana recebe o link `aureus.guilhermepagio.com` no celular (`390×844`); a borda redireciona com HTTP `308` para `https://aureus.guilhermepagio.com.br/`, carregando a página única `/` com `LandingTopBar` em linha única, faixa `sticky` do `SectionIndex` logo abaixo ("Visão Geral" ativo via `aria-current="location"`) e zero rolagem horizontal.
2. Em `#visao-geral`, ela entende em segundos a proposta de enxergar 24 meses antes da próxima compra, sem jargão técnico; ao deslizar o dedo verticalmente, vê o painel 3D nivelar-se, percorre as 6 cartas de `#parcelamento` e assiste em `#categorias` ao pacote abrir em cascata vertical legível (sem oclusão de texto) exibindo "Essencial", "Investimentos", "Lazer", "Não Essencial" e "+ Suas Categorias", enquanto `SectionIndex` atualiza a seção ativa sem alterar o histórico.
3. Ao chegar ao `ClosingConversionBanner` (antes de `#engenharia`), Mariana decide experimentar o produto sem criar conta e toca em "Testar sem login".
4. **Clímax:** Sem barreiras de cadastro nem paredes de texto técnico no caminho, Mariana abre a Demonstração (`https://aureus.guilhermepagio.dev/demonstracao`) pronta para simular suas finanças no aplicativo real.
- *Falha / Caso de borda:* se Mariana girar o celular para paisagem (altura abaixo do piso dinâmico) ou ativar `prefers-reduced-motion: reduce`, `<html>` muda em tempo real para `data-stage="static"`, removendo travamento `sticky` e animações para exibir todas as cartas abertas em fluxo natural sem corte; se ela tocar em "Engenharia" no `SectionIndex`, a página rola até `#engenharia` respeitando `scroll-padding-top` e move o foco ao heading com `focus({ preventScroll: true })` sem ocultá-lo sob o topo fixo.

### Flow 2: Avaliar Narrativa Comercial e Rigor de Engenharia no Desktop via `SectionIndex` (André)
1. André, líder técnico analisando o portfólio de Guilherme no computador (`1440×900`), abre `https://aureus.guilhermepagio.com.br/` e encontra `LandingTopBar` junto ao `SectionIndex` fixo à direita com rótulos visíveis e folga livre do conteúdo principal.
2. Ele rola pelas 3 cenas `sticky` 3D (`#visao-geral`, `#parcelamento`, `#categorias`), validando a clareza comercial livre de jargão e vendo `SectionIndex` acompanhar cada seção.
3. Ao clicar em "Engenharia" no `SectionIndex`, a URL atualiza via `history.replaceState` para `/#engenharia`, a página rola suavemente até a `<section>` externa e o foco pousa no heading da seção com `focus({ preventScroll: true })`.
4. André lê os 4 pilares técnicos do `EngineeringCardGrid` detalhados em `#engenharia` (arquitetura modular, segurança e desacoplamento, pirâmide de 4 camadas no CI e processo Spec-Driven AI-First).
5. **Clímax:** Convencido tanto pelo cuidado visual do produto quanto pela maturidade de engenharia, André abre o repositório no GitHub e o perfil no LinkedIn em novas abas (`rel="noopener noreferrer"`) e segue para "Testar sem login" (Demonstração) ou "Acessar o Aureus" (Aplicação).
- *Falha / Caso de borda:* se André reduzir a janela para `1024×768`, o `SectionIndex` recolhe-se em marcadores compactos (sobre fundo translúcido) revelando o rótulo ao passar o cursor ou focar via teclado — dispensável por `Escape` — enquanto `<main>` preserva folga lateral e os leques 3D ajustam-se sem recorte; se ele aplicar zoom de `200%` reduzindo a altura útil abaixo do piso dinâmico, as cenas alternam em tempo real para `data-stage="static"` sem cortar texto nem cartas.

### Flow 3: Compartilhar Link Legado ou Direto para Engenharia via `.com` Preservando UTM e SEO (Felipe)
1. Felipe envia para um colega o link legado `https://aureus.guilhermepagio.com/?tab=engenharia&utm_source=linkedin` (ou `https://aureus.guilhermepagio.com/engenharia`) em um aplicativo de mensagens.
2. A prévia do link exibe os metadados estáticos Open Graph em Português BR de `index.html`; quando o colega clica, o domínio `.com` redireciona com HTTP `308` para `https://aureus.guilhermepagio.com.br/?tab=engenharia&utm_source=linkedin`, preservando caminho e query string.
3. Na montagem inicial, a normalização de URL remove `tab`, preserva `utm_source=linkedin`, aplica `history.replaceState` para `/?utm_source=linkedin#engenharia` antes de rolar e posiciona a página diretamente em `#engenharia` (`behavior: 'auto'`), com `SectionIndex` marcando "Engenharia" via `aria-current="location"`.
4. **Clímax:** O colega aterrissa na seção técnica com URL limpa e atribuição de campanha preservada, podendo subir para `#visao-geral` pelo `SectionIndex` (ou por "Aureus." na `LandingTopBar`) e acessar a Aplicação em um clique.
- *Falha / Caso de borda:* se alguém abrir uma rota ou parâmetro legado inválido (`/?tab=testar`, `/testar`, `/rota-invalida`, `/#invalido`), a normalização reescreve a URL para `/` via `history.replaceState` (preservando eventuais parâmetros UTM) e exibe o topo `#visao-geral` sem tela de erro; já requisições a assets ausentes (como `/assets/missing.js`) retornam `404` real sem cair no rewrite para `index.html`.
