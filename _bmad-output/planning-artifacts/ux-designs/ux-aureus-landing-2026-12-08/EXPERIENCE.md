---
name: Aureus Landing Page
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
---

# Aureus Landing Page — Experience Spine

## Foundation

A Landing Page do Aureus (`aureus.guilhermepagio.com.br`) é uma aplicação web pública, estática e responsiva construída em React com Tailwind CSS v4, sem dependência de backend ou autenticação para carregamento e simulação. O contrato visual, cores, tipografia, dimensões de palco 3D e formas residem em [DESIGN.md](DESIGN.md); este documento governa a arquitetura da informação em 3 abas, a coreografia interativa de scroll 3D, o reuso comportamental 1:1 do aplicativo no modo demonstração, estados, metadados/domínios, acessibilidade e jornadas.

A experiência separa estritamente três intenções do visitante pela barra superior (`LandingTopBar`): convencimento comercial puro (`Visão Geral`), experimentação prática sem cadastro usando os mesmos componentes React do produto sobre memória local (`Testar o Aureus`) e avaliação técnica de portfólio (`Engenharia`). O breakpoint `md` (`768px`) divide o comportamento desktop/tablet (`>= 768px`) do comportamento mobile (`< 768px`, zero scroll horizontal). Em caso de conflito com os esboços estáticos em `mockups/` ou `wireframes/`, prevalecem [DESIGN.md](DESIGN.md) e este documento.

## Information Architecture

Mapa estrutural completo ilustrado em [Arquitetura da Informação da Landing](wireframes/ia-2026-12-08.excalidraw):

| Superfície | Acesso a partir de | Finalidade |
| :--- | :--- | :--- |
| **Redirecionamento `.com`** | Entrada em `aureus.guilhermepagio.com/*` | Redirecionamento HTTP permanente (`301`/`308`) preservando caminho e query string para `https://aureus.guilhermepagio.com.br` |
| **Visão Geral** | Aba inicial padrão (`/` ou `?tab=visao-geral`) | Narrativa 100% comercial com coreografia 3D guiada pelo scroll para vender o valor do Aureus sem ruído técnico |
| **Testar o Aureus** | Aba `Testar o Aureus` (`Testar` em `< 768px`) ou CTAs internos (`/?tab=testar` ou `/testar`) | Execução local sem login do shell completo do Aureus (todas as 5 abas principais + `Contas` e `Categorias` + modais/bottom sheets reais) |
| **Engenharia** | Aba `Engenharia` no topo ou link do rodapé (`/?tab=engenharia` ou `/engenharia`) | Vitrine técnica isolada apresentando arquitetura, segurança, pirâmide de testes e processo AI-First (`BMad Method`) |
| **Fallback de rota desconhecida** | Qualquer caminho inexistente em `.com.br` | Redireciona automaticamente no cliente (`replace`) para `Visão Geral` (`/`), mantendo a `LandingTopBar` ativa |

Organização interna obrigatória de cada superfície:
1. **Visão Geral (4 cenas `sticky` comerciais + `LandingFooter`)**:
   - *Cena 1 — Horizonte de 24 Meses (`HeroProjectionRig3D`)*: proposta comercial imediata ("saber hoje quanto vai sobrar antes da próxima compra"), CTAs para `Testar o Aureus` e `https://aureus.guilhermepagio.dev`, e nivelamento 3D da projeção.
   - *Cena 2 — Parcelamento no Tempo (`InstallmentDeck3D`)*: monte de cartas de parcelas distribuindo-se pelos meses de vigência até revelar o mês de quitação e a subida automática da sobra livre.
   - *Cena 3 — Categorias Personalizáveis (`CategoryBoosterPack3D`)*: pacote fechado de 5 cartas que gira e se abre em leque 3D no scroll, apresentando `Essencial`, `Investimentos`, `Lazer` e `Não Essencial` como sugestões ao redor da carta central `+ Suas Categorias` (deixando explícito que o usuário cadastra quantas e quais categorias quiser).
   - *Cena 4 — Conversão Final (`ClosingConversionBanner`) + `LandingFooter`*: convite direto para experimentar na aba `Testar o Aureus` ou entrar com Google no `.dev`.
2. **Testar o Aureus (`DemoModeBar` + `EmbeddedAureusSandbox`, sem `LandingFooter`)**:
   - Monta todas as superfícies internas de [ux-aureus-product-2026-08-14/EXPERIENCE.md](../ux-aureus-product-2026-08-14/EXPERIENCE.md) (exceto `/login`): `Consolidação`, `Despesas Variáveis`, `Despesas Fixas`, `Receitas Fixas`, `Receitas Variáveis`, `Contas` e `Categorias`.
3. **Engenharia (`EngineeringCardGrid` + `LandingFooter`)**:
   - Apresenta os 4 pilares verificados nas `sources:` ([ARCHITECTURE-SPINE.md](../../architecture/architecture-projeto-aureus-docs-2026-08-14/ARCHITECTURE-SPINE.md), [por-que-o-projeto-e-assim.md](../../../../aureus-docs/por-que-o-projeto-e-assim.md) e [testing.md](../../../../aureus-docs/architecture/testing.md)): Arquitetura Modular Java 21 / Spring Boot + PostgreSQL/Flyway e isolamento multi-tenant `@TenantId`; Autenticação Google OAuth 2.0/OIDC (`HttpOnly` + CSRF), idempotência HTTP e observabilidade sem dados sensíveis; Pirâmide de 4 camadas de testes (JVM, Testcontainers, Vitest e Playwright E2E Desktop/Mobile) bloqueando PRs no CI; e Spec-Driven Development AI-First com `BMad Method` em `_bmad-output/` aliado à documentação humana em `aureus-docs/`.

## Voice and Tone

Português BR direto, confiante e sem hipérboles, separando rigorosamente o vocabulário por superfície:

| Fazer | Não Fazer |
| :--- | :--- |
| Em `Visão Geral`: "Saiba hoje quanto vai sobrar nos próximos 24 meses, antes da próxima compra." | Em `Visão Geral`: citar `Java 21`, `Spring Boot`, `@TenantId`, `HttpOnly`, `Flyway`, `Playwright` ou `BMad` |
| Em `Visão Geral`: "Comece com sugestões práticas ou crie quantas categorias quiser." | Afirmar ou sugerir que o Aureus está limitado a apenas 4 categorias fixas |
| Nos CTAs externos: "Entrar com Google" / "Acessar o Aureus" | Prometer cadastro por e-mail/senha local (inexistente na V1) |
| Em `Testar o Aureus`: manter a microcopy exata do aplicativo ("Sobra do Mês", "Sobra Retroativa Acumulada", "Ver Todos", "Ocultar tudo") | Inventar rótulos paralelos no simulador que divirjam do app real |
| Em `Engenharia`: explicar o porquê prático de cada decisão técnica com links verificáveis para o repositório | Exibir métricas inventadas ou prometer recursos adiados para a V2 (Dark Mode, Open Banking, app Flutter) como disponíveis |

## Component Patterns

Especificações visuais correspondentes residem em [DESIGN.md](DESIGN.md) (`## Components`).

| Componente | Onde aparece | Regras de Comportamento |
| :--- | :--- | :--- |
| **LandingTopBar** | Topo global das 3 abas | Permanece fixa durante a rolagem. Clicar no logotipo `Aureus.` retorna para o topo de `Visão Geral`; o botão externo abre `https://aureus.guilhermepagio.dev`. |
| **LandingTabSwitcher** | Dentro da `LandingTopBar` | Alterna instantaneamente entre `Visão Geral`, `Testar o Aureus` (exibido como `"Testar"` em `< 768px`) e `Engenharia` sem recarregar a página, sincronizando a URL, preservando o estado em memória do simulador durante a sessão aberta e reposicionando o scroll no topo da superfície ativada. |
| **PrimaryCtaButton** | `Visão Geral`, `Engenharia` e `LandingTopBar` | CTAs internos de experimentação ativam `Testar o Aureus` e movem o foco para o início do simulador; CTAs externos conduzem a `https://aureus.guilhermepagio.dev` ou abrem GitHub e LinkedIn aplicando `target="_blank"` e `rel="noopener noreferrer"` sempre que abrirem em nova aba. |
| **ScrollStage3D** | `Visão Geral` | Quando a altura útil da viewport é `>= {spacing.sticky-stage-min-height}`, fixa o palco no centro da tela e interpola continuamente o progresso normalizado do scroll (`0` a `1`) nas transformações 3D filhas em qualquer navegador moderno; abaixo dessa altura, flui estaticamente sem travamento. |
| **HeroProjectionRig3D** | Cena 1 de `Visão Geral` | Inicia em inclinação 3D pronunciada com cartões de destaque flutuando à frente no eixo Z e nivela progressivamente até a posição frontal plana conforme o visitante rola a primeira cena. |
| **InstallmentDeck3D** | Cena 2 de `Visão Geral` | Mantém as cartas de parcelas empilhadas em um único monte no início da cena; conforme o scroll avança, distribui sequencialmente cada parcela (`1/5` a `5/5`) para seu respectivo mês e projeta à frente a carta final de quitação destacando o aumento da sobra mensal. |
| **CategoryBoosterPack3D** | Cena 3 de `Visão Geral` | Inicia com as 5 cartas empilhadas uma sobre a outra no centro como um pacote fechado; conforme o scroll avança, gira o conjunto em 3D e espalha as cartas em leque (horizontal em `>= 768px`, vertical escalonado em `< 768px`) mantendo a carta `+ Suas Categorias` no plano mais alto (`translateZ` máximo). |
| **ClosingConversionBanner** | Final de `Visão Geral` | Oferece escolha binária sem distração: abrir imediatamente a aba `Testar o Aureus` na própria página ou seguir para `https://aureus.guilhermepagio.dev`. |
| **EngineeringCardGrid** | Aba `Engenharia` | Organiza os 4 pilares de engenharia em leitura escaneável e expõe chamadas diretas para `https://github.com/guilhermepagio/projeto-aureus` e `https://www.linkedin.com/in/guilhermepagio/`. |
| **DemoModeBar** | Topo interno de `Testar o Aureus` | Informa que os dados vivem apenas na memória temporária desta aba (reiniciando ao recarregar a página, sem gravar em `localStorage`), oferece `"Restaurar exemplo"` (que redefine contas, categorias, lançamentos e mês selecionado ao cenário inicial e anuncia via `Toast` com `role="status"`) e mantém o atalho direto `"Usar com meus dados (.dev)"`. |
| **EmbeddedAureusSandbox** | Corpo de `Testar o Aureus` | Monta diretamente os componentes React reais do produto ([ux-aureus-product-2026-08-14/EXPERIENCE.md](../ux-aureus-product-2026-08-14/EXPERIENCE.md)) sobre um adaptador de estado em memória (substituindo chamadas HTTP sem bifurcar layout ou regras), cobrindo as 5 abas principais e o menu do avatar (`Contas`, `Categorias` e ação `"Entrar no App (.dev)"` no lugar de `"Sair"`), com omissão intencional de `LandingFooter` para preservar a área útil e a `Bottom Navigation` mobile. |
| **LandingFooter** | Base de `Visão Geral` e `Engenharia` | Reúne link para o app (`https://aureus.guilhermepagio.dev`), atalho para `Engenharia` (quando em `Visão Geral`), GitHub (`https://github.com/guilhermepagio/projeto-aureus`) e LinkedIn (`https://www.linkedin.com/in/guilhermepagio/`); omitido em `Testar o Aureus`. |

Regras de cálculo local e cenário inicial pré-populado no `EmbeddedAureusSandbox` (redefinido por `"Restaurar exemplo"` ou ao recarregar a página com `F5`):
- **Paridade matemática com o domínio**: recalcula em tempo real `Valor Total` (`Valor Parcela × Qtd. Parcelas`, arredondamento `HALF_UP`, `1` parcela tratada como `À vista`), `Última Parcela` (`Primeira Parcela + Qtd. - 1 meses`), `Sobra do Mês` (`Receitas - Despesas`), `Sobra Retroativa Acumulada` e percentuais por conta/categoria com guarda contra divisão por zero (`0,0%`), atualizando instantaneamente a matriz 24m (`>= 768px`) e os 4 cartões `Data Block Card` de 1 mês (`< 768px`).
- **Contas iniciais (editáveis e expansíveis)**: `Conta Corrente` e `Cartão Banco XPTO`.
- **Categorias iniciais sugeridas (editáveis, excluíveis quando sem vínculo e livremente expansíveis com quantas categorias o visitante quiser criar)**: `Essencial`, `Não Essencial`, `Investimentos` e `Lazer`.
- **Movimentações de exemplo**: receita fixa em `Conta Corrente` (`Salário Mensal`), despesas fixas distribuídas entre `Conta Corrente` e `Cartão Banco XPTO`, e despesas variáveis parceladas com términos escalonados nos meses seguintes para evidenciar a queda das faturas e a subida da `Sobra do Mês`.

## State Patterns

| Estado | Superfície | Tratamento |
| :--- | :--- | :--- |
| **Carregamento inicial** | Global (`Visão Geral`, `Testar o Aureus`, `Engenharia`) | Renderização estática imediata sem requisição de sessão/API nem bloqueio por skeleton de autenticação; a superfície correspondente à URL abre pronta para leitura ou interação. |
| **Progresso de scroll 3D (`0%` → `100%`)** | `Visão Geral` (`ScrollStage3D`, altura `>= {spacing.sticky-stage-min-height}`) | No início do trilho (`0%`), o painel 24m está inclinado e os baralhos de parcelas/categorias estão fechados num monte central; durante a rolagem, os cartões descolam no eixo Z e abrem em leque; ao final (`100%`), o leque permanece aberto e legível antes da próxima cena. |
| **Degradação estática (movimento reduzido, janela baixa ou sem timeline)** | `Visão Geral` (`prefers-reduced-motion: reduce`, altura `< {spacing.sticky-stage-min-height}` ou pré-hidratação) | Desativa o travamento de trilhos `sticky` e rotações 3D, exibindo o painel nivelado e todas as cartas já abertas em fluxo vertical natural (`height: auto`) sem risco de cartas presas num monte fechado ou cortadas pela borda da janela. |
| **Simulador pré-populado (padrão)** | `Testar o Aureus` | Abre diretamente na sub-aba `Consolidação` com o cenário inicial carregado em memória efêmera (`RequiresDependencies` satisfeito pelas 2 contas e 4 categorias sugeridas). |
| **Mutação local (memória efêmera da sessão)** | `Testar o Aureus` (5 abas + `Contas` e `Categorias`) | Salvar em `Modal / Bottom Sheet` atualiza o estado em memória imediatamente, recalcula `Consolidação` na hora, fecha o diálogo e exibe `Toast`; as edições persistem ao alternar entre `Visão Geral`, `Testar o Aureus` e `Engenharia` na mesma aba do navegador e reiniciam limpas ao recarregar a página (`F5`), sem gravar em `localStorage`. |
| **Restauração do cenário (`Restaurar exemplo`)** | `Testar o Aureus` (`DemoModeBar`) | Restaura contas, categorias, movimentações e `selectedMonth` para o cenário original de fábrica e exibe `Toast` (`role="status"`) confirmando `"Dados de exemplo restaurados."`. |
| **Dependências removidas pelo visitante no simulador** | `Testar o Aureus` (`RequiresDependencies`) | Se o visitante excluir todas as contas ou todas as categorias livres na demo, a guarda real `RequiresDependencies` do produto assume o `<main>` do sandbox oferecendo atalhos diretos para cadastrar nova Conta/Categoria (além de `"Restaurar exemplo"` na `DemoModeBar`). |
| **Lista vazia / Mês sem itens no simulador** | `Testar o Aureus` | Segue fielmente o contrato do produto: `Empty State Block` nas 6 telas de cadastro (como `Receitas Variáveis` inicialmente vazia no mês), linhas zeradas preservadas na matriz desktop de 24 meses e omissão de linhas zeradas com aviso discreto apenas nos cartões mobile (`< 768px`). |
| **Erro de validação ou vínculo referencial no simulador** | `Testar o Aureus` (`Modal / Bottom Sheet` e `DeleteConfirmModal`) | Campos obrigatórios vazios ou valores inválidos exibem borda `{colors.negative}`, `aria-invalid="true"` e mensagem inline (`role="alert"`) bloqueando o envio; tentar excluir Conta ou Categoria vinculada a lançamentos da simulação exibe bloqueio inline com `role="alert"` dentro do `DeleteConfirmModal` mantendo o cancelamento disponível. |

## Interaction Primitives

- **Coreografia 3D atrelada ao scroll (cross-browser)**: o progresso das cenas em `Visão Geral` responde diretamente à posição vertical da rolagem, sem sequestrar a inércia nativa do sistema operacional, sem captura artificial da rolagem (*scroll jacking*) que trave o visitante e sem exigir WebGL pesado, animando apenas propriedades aceleradas por GPU (`transform` e `opacity`).
- **Troca instantânea de superfície (`LandingTabSwitcher`)**: atualiza a superfície ativa e sincroniza a URL (`history.pushState`/`replaceState`) sem recarregar o documento, reposicionando o scroll no topo da nova aba.
- **Primitivos herdados em `Testar o Aureus`**: dentro do `EmbeddedAureusSandbox`, valem integralmente os primitivos do produto — navegação mensal mobile exclusivamente por botões (`<`, seletor `Mês Ano` via `Picker Dialog`, `>`, `"Mês Atual"`), zero swipe horizontal e precedência de `Escape` em captura fechando `Picker Dialog` ou `ActionMenu` antes do `Modal / Bottom Sheet` pai.

## SEO, Metadata & Domain Canonicalization

Requisitos de experiência pública e compartilhamento em portfólio/currículo (`Story 10.3` / `UX-DR19`):

- **Domínio canônico**: `https://aureus.guilhermepagio.com.br/` é a única URL canônica (`<link rel="canonical" href="https://aureus.guilhermepagio.com.br/" />`). Qualquer acesso via `aureus.guilhermepagio.com` redireciona permanentemente para `https://aureus.guilhermepagio.com.br` preservando caminho e query string (ex.: `aureus.guilhermepagio.com/?tab=engenharia` → `https://aureus.guilhermepagio.com.br/?tab=engenharia`).
- **Título, descrição e Open Graph em Português BR**: `<html lang="pt-BR">`, `<title>` comunicando nome e proposta de 24 meses (ex.: `"Aureus — Planejamento Financeiro Pessoal com Visão de 24 Meses"`), `meta description`, `og:title`, `og:description`, `og:url` (`https://aureus.guilhermepagio.com.br/`), `og:type="website"`, `og:locale="pt_BR"`, `og:image` estática representativa em alta legibilidade e `twitter:card="summary_large_image"`.
- **Ícone da marca**: favicon coerente com a identidade `{colors.primary}` / `{colors.secondary}` do Aureus (substituindo o ícone genérico padrão do bundler na vitrine pública).

## Accessibility Floor

Contraste visual e contenção de reflow em zoom seguem as metas declaradas em [DESIGN.md](DESIGN.md) (`## Colors` e `## Layout & Spacing`).

- **Semântica determinística de navegação e foco visível (WCAG 2.4.11 / 4.1.2)**: `LandingTabSwitcher` utiliza `<nav aria-label="Seções da vitrine">` com 3 controles de navegação expondo `aria-current="page"` na superfície ativa (no mobile `< 768px`, o rótulo curto `"Testar"` preserva nome acessível completo `"Testar o Aureus — Sem login"`). Quando uma superfície é ativada por CTAs internos (ex.: `"Testar o Aureus sem login"`), o foco move-se programaticamente para o título principal (`<h1>` ou `<main tabIndex={-1}>`) da superfície ativada, protegido por `scroll-padding-top` para nunca ficar oculto sob a `LandingTopBar` ou `DemoModeBar`.
- **Leitura assistiva e tabulação limpa nas cenas 3D**: as cartas de `InstallmentDeck3D` e `CategoryBoosterPack3D` são `<article>` narrativos não focáveis por `Tab` (evitando paradas ocultas durante o monte inicial), mantendo a ordem lógica do DOM inalterada pelas transformações CSS 3D, hierarquia limpa de headings (`<h1>` único na abertura, `<h2>` nas cenas seguintes) e ornamentos marcados com `aria-hidden="true"`.
- **Segurança vestibular (WCAG 2.3.3)**: `prefers-reduced-motion: reduce` aciona imediatamente o estado de degradação estática e suprime qualquer rolagem suave programática (`behavior: 'auto'`).
- **Piso herdado no `EmbeddedAureusSandbox`**: mantém integralmente o piso de [ux-aureus-product-2026-08-14/EXPERIENCE.md](../ux-aureus-product-2026-08-14/EXPERIENCE.md) — `<table>` nativa somente leitura na matriz 24m (`<caption class="sr-only">`, `<th scope="col|colgroup|row">`, botões de expandir/recolher dentro de `<th>` ou headings, separadores `aria-hidden="true"`), focus trap e retorno de foco em `Modal / Bottom Sheet`, `DeleteConfirmModal` e `Picker Dialog`, switches com `role="switch"` + `aria-checked` + `aria-labelledby`, inputs mobile em `{typography.input-mobile.fontSize}` e alvos mínimos de `{spacing.touch-target-min}`.

## Responsive & Platform

Referências visuais das 3 abas e da abertura do pacote 3D em [Landing Desktop](mockups/key-landing-desktop.html) e [Landing Mobile](mockups/key-landing-mobile.html) (no esboço estático mobile, `Testar` ilustra um recorte resumido da moldura; a aplicação monta integralmente as 5 abas e os 4 cartões `Data Block Card` do produto):

| Viewport | Comportamento Estrutural |
| :--- | :--- |
| **`>= 768px` (Tablet e Desktop)** | `LandingTopBar` em 3 colunas (marca, `LandingTabSwitcher` central com `"Testar o Aureus"`, CTA à direita). Em `Visão Geral`, `InstallmentDeck3D` e `CategoryBoosterPack3D` abrem seus leques 3D horizontalmente no palco `sticky` (degradando para fluxo estático se a altura útil for `< {spacing.sticky-stage-min-height}`). Em `Testar o Aureus`, coluna flexível `min-h-[100dvh]` com `Pill Navigation` de 5 abas, matriz de 24 meses com primeira coluna sticky e barra de rolagem horizontal acoplada, `CRUD Table` completa e `Modal` centralizado. Em `Engenharia`, grade de 2 colunas. |
| **`< 768px` (Mobile até `767px`)** | Raiz com zero rolagem horizontal (`scrollWidth <= innerWidth`) conforme [DESIGN.md](DESIGN.md). `LandingTopBar` compacta em 2 linhas (marca + CTA na linha 1; `LandingTabSwitcher` em largura total com rótulo curto `"Testar"` e alvos `>= {spacing.touch-target-min}` na linha 2). Em `Visão Geral`, `CategoryBoosterPack3D` e `InstallmentDeck3D` abrem em leque vertical escalonado no eixo Z contido nas margens `{spacing.gutter-mobile}`. Em `Testar o Aureus`, contêiner flexível sem `100dvh` duplicado no sandbox, `Bottom Navigation` fixa para as 5 abas, Consolidação de 1 mês por vez controlada só por botões (4 cartões `Data Block Card`), `CRUD Mobile Card` em 1 coluna e formulários em `Bottom Sheet`. Em `Engenharia`, pilha vertical de 1 coluna. |

## Inspiration & Anti-patterns

- **Inspirações**:
  - *Páginas de produto da Apple*: palcos `sticky` limpos com tipografia de grande impacto, pouquíssimas palavras por dobra e objetos tridimensionais que ganham perspectiva e se encaixam conforme a rolagem.
  - *Abertura de pacote de cartas colecionáveis (booster pack reveal)*: sensação física de ver um monte único de cartas empilhadas no centro girar em 3D e se abrir em leque revelando cada carta (com destaque central para `+ Suas Categorias`).
  - *Clareza funcional do Aureus (Duolingo + minimalismo Apple)*: superfícies claras e escaneáveis sem ruído visual.
- **Padrões banidos**:
  - Termos técnicos de backend, testes ou arquitetura dentro da aba comercial `Visão Geral`.
  - Sugerir que o sistema possui apenas 4 categorias fixas em vez de tratá-las como sugestões iniciais ao lado da criação livre.
  - Construir componentes ou formulários paralelos para o simulador em vez de montar diretamente os componentes React reais do Aureus.
  - Inclinações 3D tímidas/estáticas sem resposta expressiva ao scroll (ou palcos `sticky` rígidos que cortem conteúdo em janelas baixas).
  - Captura artificial da rolagem que bloqueie a barra nativa do navegador, overflow horizontal em `< 768px` ou swipe lateral para trocar de mês no mobile.

## Key Flows

As jornadas abaixo cobrem as superfícies comercial, interativa e técnica em desktop (`>= 768px`) e mobile (`< 768px`) usando protagonistas nomeados (`Mariana`, `André` e `Felipe`).

### Flow 1: Descobrir o Produto pelo Celular, Abrir o Leque 3D e Simular 1 Mês por Botões (Mariana)
1. Mariana recebe um link `aureus.guilhermepagio.com` no celular (`390×844`) e o navegador redireciona permanentemente para `https://aureus.guilhermepagio.com.br` direto na aba `Visão Geral`, sem qualquer rolagem lateral.
2. Na primeira cena comercial, ela lê em segundos a proposta de enxergar 24 meses antes da próxima compra; ao rolar o dedo verticalmente, o quadro 3D nivela e, na cena de categorias, o monte fechado de cartas gira e se abre em um leque vertical 3D revelando `Essencial`, `Investimentos`, `Lazer`, `Não Essencial` e a carta central `+ Suas Categorias`, sem nenhum termo técnico na tela.
3. Curiosa, Mariana toca na aba `Testar` na `LandingTopBar` e entra imediatamente no shell mobile real do Aureus com a `Bottom Navigation` de 5 abas e a Consolidação de 1 mês exibindo os 4 cartões `Data Block Card` (`Resumo Geral` no topo).
4. Ela toca no menu do avatar, abre `Categorias`, cria a categoria personalizada `"Pet"` pelo `Bottom Sheet` real, depois vai em `Despesas Variáveis` na `Bottom Navigation`, toca em `+ Nova Despesa` e lança uma compra em `4x` no `Cartão Banco XPTO` vendo o `Calculation Preview` atualizar na hora.
5. **Clímax:** Mariana volta para `Consolidação` na barra inferior, avança os meses tocando apenas no botão `>` (sem conflito com o gesto lateral do navegador), vê `"Pet"` somada na linha unificada `R$ + %` durante os 4 meses e a `Sobra do Mês` subir automaticamente no 5º mês — convencida, toca em `"Acessar app"` para entrar com sua conta Google em `https://aureus.guilhermepagio.dev`.
- *Falha / Caso de borda:* se Mariana tentar salvar a despesa no `Bottom Sheet` sem preencher `Valor Parcela`, o diálogo permanece aberto e o campo `Valor Parcela` exibe borda vermelha com alerta inline (`role="alert"`); se seu celular estiver em modo paisagem (`< 640px` de altura) ou com redução de movimento ativada, as cenas de `Visão Geral` aparecem abertas em fluxo natural sem rotação 3D nem cortes.

### Flow 2: Avaliar Portfólio Técnico, Testar a Grade de 24 Meses e Inspecionar Engenharia no Desktop (André)
1. André, líder técnico avaliando o currículo de Guilherme no computador (`1440×900`), abre `https://aureus.guilhermepagio.com.br`.
2. Ao rolar a aba `Visão Geral`, ele experimenta os três palcos `sticky` 3D — o voo do painel de 24 meses, a distribuição das cartas de parcelas pelos meses até o cartão verde de quitação e a abertura em arco largo do pacote de cartas de categorias — percebendo foco total em quem vai usar o aplicativo no dia a dia, sem jargão técnico.
3. André clica em `Testar o Aureus` na `LandingTopBar` e reconhece o aplicativo real completo com as 5 abas na `Pill Navigation`; ele navega por `Despesas Fixas`, `Receitas Fixas` e `Receitas Variáveis` (vendo o `Empty State Block`), adiciona um parcelamento pelo `Modal` centralizado de `Despesas Variáveis` e confere o recálculo imediato nos 5 blocos da matriz `<table>` de 24 meses em `Consolidação`, testando em seguida `"Restaurar exemplo"` na `DemoModeBar`.
4. Em seguida, André clica na 3ª aba `Engenharia` na `LandingTopBar` e lê de forma direta os 4 blocos de decisões de engenharia (Monólito Modular Java 21 + Spring Boot + Flyway + `@TenantId`, Google OAuth2 em cookie `HttpOnly` + CSRF + `Idempotency-Key`, pirâmide de 4 camadas com Testcontainers e Playwright E2E no CI e processo Spec-Driven AI-First com `BMad Method`).
5. **Clímax:** Sem precisar criar conta Google só para conhecer o sistema, André valida tanto a fluidez real do produto quanto a maturidade da engenharia e clica nos links diretos para abrir o repositório `https://github.com/guilhermepagio/projeto-aureus` e o perfil `https://www.linkedin.com/in/guilhermepagio/`.
- *Falha / Caso de borda:* se André tentar excluir a conta `Cartão Banco XPTO` enquanto houver despesas vinculadas a ela na simulação, o `DeleteConfirmModal` bloqueia a exclusão exibindo o erro referencial inline (`role="alert"`); se ele excluir todas as despesas e depois remover todas as categorias para testar o limite do sistema, a guarda real `RequiresDependencies` assume a área principal oferecendo cadastro imediato ou recuperação em um clique por `"Restaurar exemplo"` na `DemoModeBar`.

### Flow 3: Compartilhar Link Direto da Aba de Engenharia ou Simulador com Integridade de Estado (Felipe)
1. Felipe copia e envia para um colega o endereço `https://aureus.guilhermepagio.com/?tab=engenharia` em um aplicativo de mensagens.
2. A prévia do link exibe os metadados Open Graph em Português BR do Aureus; ao clicar, o colega é redirecionado permanentemente de `.com` para `https://aureus.guilhermepagio.com.br/?tab=engenharia`, abrindo direto na aba `Engenharia`.
3. O colega alterna na `LandingTopBar` para `Testar o Aureus`, cria uma despesa simulada, consulta rapidamente `Visão Geral` e retorna para `Testar o Aureus`.
4. **Clímax:** Sua simulação local continua intacta em memória durante a navegação entre as 3 abas da sessão aberta (reiniciando limpa apenas se ele recarregar a página com `F5`), e um clique em `"Usar com meus dados (.dev)"` o leva diretamente ao login oficial com Google em `https://aureus.guilhermepagio.dev`.
- *Falha / Caso de borda:* se alguém acessar uma rota inexistente em `aureus.guilhermepagio.com.br/rota-invalida`, a aplicação redireciona automaticamente (`replace`) para `Visão Geral` (`/`) mantendo a `LandingTopBar` funcional.
