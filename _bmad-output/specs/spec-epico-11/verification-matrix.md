# Matriz de Verificação — Vitest, `@vercel/routing-utils`, Anti-Acoplamento e `run-unit-tests.sh`

Companion normativo de [SPEC.md](SPEC.md) (`CAP-1`, `CAP-4`, `CAP-5`, `CAP-6`). Fecha os itens `Deferred` de `ARCHITECTURE-SPINE.md` (`AD-10`, `AD-12`–`AD-15`) relativos aos casos de teste Vitest + `@testing-library/react`, regras Oxlint/TS, validação de `vercel.json`, prova anti-acoplamento e atualização de `aureus-scripts/run-unit-tests.sh`.

---

## 1. Matriz de Suítes Vitest + `@testing-library/react` (`aureus-landing-page/`)

Executada em `jsdom` (`vitest run --environment jsdom`, compatível com Node 24 LTS e `jsdom ^29.1.1`), sem Docker e sem Playwright (`AD-10`, `AD-15`). Todos os testes que exercitam `matchMedia` ou rolagem stubam `window.matchMedia` e `Element.prototype.scrollIntoView` dentro de `beforeEach` (compatível com `clearMocks: true` do Vitest 5 — `AD-14`).

| Suíte | Escopo | Casos e Critérios Objetivos Obrigatórios |
| :-: | :--- | :--- |
| **S1** | Funções puras de scroll e scroll-spy (`scrollMath`) | **`computeStageProgress`:** retorna `0` antes do topo (`top > topOffset`), `0.5` na metade exata do percurso útil, `1` após o fim e protege denominador com `Math.max(1, ...)` quando `height <= innerHeight - topOffset`. **`computeActiveSectionId`:** usa `refY = topOffset + (innerHeight - topOffset) * 0.35`; retorna `sections[0].id` quando `scrollY <= 2`; retorna `sections[last].id` quando `scrollY + innerHeight >= scrollHeight - 2`; retorna a **última** seção de `SECTIONS` com `top <= refY` em posições intermediárias (inclusive dentro de trilhos `> 200vh`); retorna `sections[0].id` como fallback se nenhuma atender `top <= refY`. |
| **S2** | Normalização de URLs legadas (`normalizeLandingUrl` + montagem + `hashchange`) | Executa mesmo quando `pathname === '/'` se houver `tab` ou hash inválido; sempre produz caminho `/`; remove **todas** as chaves `tab` (ex.: `?tab=a&utm_source=linkedin&tab=engenharia` → `/?utm_source=linkedin#engenharia`), omite `?` quando vazio e preserva ordem dos parâmetros restantes; mapeia `/engenharia`, `/engenharia/` e `?tab=engenharia` (sem hash válido) para `#engenharia`; preserva hash válido existente sobre `tab` (ex.: `/?tab=engenharia#categorias` → `/#categorias`); normaliza `/testar`, `?tab=testar`, `?tab=visao-geral`, `/rota-desconhecida`, `/#` e `/#invalido` para `/` no topo (`#visao-geral`); chama `history.replaceState` **antes** do scroll com `behavior: 'auto'`; reage igualmente ao evento `hashchange`. |
| **S3** | Ciclo `useLandingScroll`, `<StrictMode>` e degradação estática | Montagem sob `<StrictMode>` limpa `rAF` pendente no unmount sem deadlock; múltiplos eventos `scroll`/`resize` no mesmo frame consolidam em 1 cálculo por `rAF`; nunca chama `history.replaceState` durante scroll passivo; em `prefers-reduced-motion: reduce` OU `min-height: 640px` (`matches: false`), aplica `data-stage="static"` em `document.documentElement`, remove `--p` inline (`getPropertyValue('--p') === ''`) e impede novas escritas inline de `--p`; ao alternar dinamicamente o listener `matchMedia` para altura `>= 640px` sem redução de movimento, promove `document.documentElement.dataset.stage === 'dynamic'` e recalcula `--p` e `activeSectionId` imediatamente. |
| **S4** | Estrutura, narrativa, `SectionIndex` e acessibilidade WCAG 2.2 AA | Renderiza `<header>`, `<nav aria-label="Índice da página">`, `<main>` único, `<footer>` único e `<h1>` único em `#visao-geral`; confirma exatamente 4 entradas em `SECTIONS` (`#visao-geral`, `#parcelamento`, `#categorias`, `#engenharia`) com `id` na `<section>` externa ligada via `aria-labelledby` ao heading (`tabIndex={-1}`), `ClosingConversionBanner` antes de `#engenharia` fora de `SECTIONS`, 6 `<article>` em `InstallmentDeck3D` e 5 `<article>` em `CategoryBoosterPack3D` (com `"+ Suas Categorias"` e sem `tabIndex >= 0` nas cartas), tabela acessível no hero (`caption`, `scope="col"`, `scope="row"`). Valida fronteira de voz: termos técnicos (`Java 21`, `Spring Boot`, `@TenantId`, `HttpOnly`, `Flyway`, `Playwright`, `BMad`) ausentes fora de `#engenharia` e presentes nos 4 pilares de `#engenharia`. Valida `SectionIndex`: `aria-current="location"`, clique primário atualizando `history.replaceState` preservando `location.search`, chamando `scrollIntoView` (`auto` sob reduced motion / `smooth` normal) e `focus({ preventScroll: true })` no heading; clique com `ctrlKey`/`metaKey`/`shiftKey`/`altKey` ou `button !== 0` não chama `preventDefault()`; tecla `Escape` dispensa tooltip compacto mantendo foco no link; todos os links externos apontam para os 4 destinos canônicos com `target="_blank"`, `rel="noopener noreferrer"` e indicação `"(abre em nova aba)"`; valida conformidade Label in Name nos rótulos compactos mobile (`"Testar"` → `"Testar sem login..."`, `"Acessar"` → `"Acessar o Aureus..."`, `"Parcelas"` mantendo seu texto visível). |
| **S5** | Metadados estáticos (`index.html`) e integridade de `public/` | Lê `index.html` do disco (sem depender de JS): confirma `<html lang="pt-BR" data-stage="static">`, `<title>` não vazio, `meta[name="description"]`, `link[rel="canonical"][href="https://aureus.guilhermepagio.com.br/"]`, `link[rel="icon"][href="/favicon.svg"]`, Google Fonts `Plus Jakarta Sans`, `og:title`, `og:description`, `og:type="website"`, `og:locale="pt_BR"`, `og:url="https://aureus.guilhermepagio.com.br/"`, `og:image="https://aureus.guilhermepagio.com.br/og-image.png"`, `og:image:width="1200"`, `og:image:height="630"`, `og:image:alt` não vazio e `twitter:card="summary_large_image"`. Verifica existência de `public/og-image.png` validando assinatura PNG + dimensões `1200 × 630` no chunk `IHDR`, `public/favicon.svg` contendo `#004d40` e `#ffb300`, `public/robots.txt` com `Sitemap: https://aureus.guilhermepagio.com.br/sitemap.xml`, e `public/sitemap.xml` contendo apenas `https://aureus.guilhermepagio.com.br/`. |
| **S6** | Contrato de roteamento `vercel.json` com `@vercel/routing-utils` | Lê `aureus-landing-page/vercel.json`, afirma ausência das chaves proibidas `routes`, `cleanUrls` e `trailingSlash` (sem proibir a futura chave `headers` da Story 13.3 — inclusive inclui asserção explícita passando `{ ...vercelJson, headers: [{ source: "/(.*)", headers: [] }] }` em `getTransformedRoutes` para provar tolerância futura!), executa `getTransformedRoutes(vercelJson)` de `@vercel/routing-utils` exigindo `error === null` e simula a avaliação das rotas geradas nos 7 cenários da tabela da Seção 2 abaixo. |
| **S7** | Prova anti-acoplamento e zero persistência | Varre recursivamente todos os arquivos de produto em `aureus-landing-page/src/**` (incluindo `.ts`, `.tsx` e `.css`, **excluindo** `*.test.*` e `*.spec.*` para não autodetectar os padrões literais do próprio teste) e `aureus-landing-page/index.html`, falhando se encontrar qualquer ocorrência de `aureus-frontend-web`, `/api/`, `document.cookie`, `react-router-dom`, `localStorage`, `sessionStorage` ou `indexedDB`; também verifica que `aureus-landing-page/package.json` não declara `react-router-dom` nem dependências de animação externa (`framer-motion`, `gsap`, `three`) e que o `package.json` da raiz não existe / não cria npm workspaces. |

---

## 2. Matriz de Validação de `vercel.json` via `@vercel/routing-utils` (Suíte S6)

| Caso | Host | Caminho + Query de Entrada | Resultado Esperado após `getTransformedRoutes` |
| :-: | :--- | :--- | :--- |
| **V1** | `aureus.guilhermepagio.com` | `/` | Redirect HTTP `308` → `https://aureus.guilhermepagio.com.br/` |
| **V2** | `aureus.guilhermepagio.com` | `/engenharia/` | Redirect HTTP `308` → `https://aureus.guilhermepagio.com.br/engenharia/` |
| **V3** | `aureus.guilhermepagio.com` | `/rota?utm=1` | Redirect HTTP `308` → `https://aureus.guilhermepagio.com.br/rota?utm=1` (query preservada) |
| **V4** | `aureus.guilhermepagio.com.br` | `/` | Sem redirect (zero loop em `.com.br`); resolve para `/index.html` |
| **V5** | `aureus.guilhermepagio.com.br` | `/engenharia/` e `/rota?utm=1` | Sem redirect; rewrite SPA para `/index.html` |
| **V6** | `aureus.guilhermepagio.com.br` | `/assets/missing.js` | Sem redirect e **sem match no rewrite SPA** (preserva `404` real para assets ausentes) |
| **V7** | `aureus.guilhermepagio.com.br` | `/robots.txt` (e `/og-image.png`, `/favicon.svg`, `/sitemap.xml`) | Sem redirect e **sem match no rewrite SPA** (entregues como arquivos estáticos reais) |

---

## 3. Regras Estáticas de Lint e TypeScript em `aureus-landing-page/`

- **`aureus-landing-page/.oxlintrc.json`:**
  - `plugins`: `["react", "typescript", "oxc"]`
  - `rules`:
    - `"react/rules-of-hooks": "error"`
    - `"react/only-export-components": ["warn", { "allowConstantExport": true }]`
    - `"no-restricted-imports": ["error", { "patterns": ["**/aureus-frontend-web/**", "*aureus-frontend-web*", "react-router-dom"] }]` (ou lista equivalente suportada pela versão instalada do Oxlint `^1.94.0` validada por teste negativo real durante `npm run lint`)
    - `"no-restricted-globals": ["error", "localStorage", "sessionStorage", "indexedDB"]`
    - `"no-restricted-properties": ["error", ...]` bloqueando `window`/`globalThis` `.localStorage`/`.sessionStorage`/`.indexedDB` e `document.cookie` (se necessário, override final liberando exclusivamente arquivos `src/**/*.test.{ts,tsx}` caso algum teste crie spies).
- **`aureus-landing-page/tsconfig.app.json`:** mantém `"exclude": ["src/**/*.test.ts", "src/**/*.test.tsx", "src/**/*.spec.ts", "src/**/*.spec.tsx"]` para que `npm run build` (`tsc -b && vite build`) nunca compile arquivos de teste no bundle de produção (`AD-12`).

---

## 4. Contrato de Atualização de `aureus-scripts/run-unit-tests.sh` (Story 11.2)

Preserva integralmente o comportamento atual (`set -eo pipefail`, fail-fast com `trap`, execução agnóstica de diretório, auto-detecção do JDK 21 e exclusão de `aureus-e2e/` — `AD-10`), adicionando suporte à landing e flags seletivas (`AD-12`):

- **Flags CLI suportadas:**
  - `-i`, `--with-integration`: inclui `./mvnw -B verify -Pintegration-test` (Testcontainers) no backend.
  - `--skip-backend`: pula todas as etapas do backend (inclusive integração, emitindo aviso explícito se `-i` foi passado junto).
  - `--skip-frontend`: pula `lint`, `test` e `build` de `aureus-frontend-web/`.
  - `--skip-landing`: pula `lint`, `test` e `build` de `aureus-landing-page/`.
  - `-h`, `--help`: exibe ajuda atualizada documentando todas as flags e encerra com código `0`.
  - Flag desconhecida: exibe erro no `stderr`, mostra ajuda e encerra com código `1`.
- **Regras operacionais e pré-requisitos condicionais:**
  - **Todas puladas (`--skip-backend --skip-frontend --skip-landing`):** falha imediatamente com erro explícito no `stderr` e código de saída `1` (nunca retorna sucesso vazio).
  - **Detecção condicional de `aureus-landing-page/`:** quando `--skip-landing` não é passado e `${PROJECT_ROOT}/aureus-landing-page` existe, executa em sequência `npm run lint`, `npm test` e `npm run build` dentro de `aureus-landing-page/`; se o diretório não existir, registra aviso informativo e segue sem falhar (`AD-12`).
  - **Checagens de ferramentas sob demanda:**
    - `java`, auto-detecção JDK 21, `${BACKEND_DIR}` e `${BACKEND_DIR}/mvnw` são verificados somente quando backend não está pulado; `docker info` somente quando backend não está pulado E `-i`/`--with-integration` está ativo.
    - `node` e `npm` são verificados somente quando pelo menos um de frontend ou landing vai executar.
    - `${FRONTEND_DIR}` e `${FRONTEND_DIR}/node_modules` são verificados somente quando frontend não está pulado.
    - `${LANDING_DIR}/node_modules` é verificado (com instrução de `npm install` em `aureus-landing-page/`) somente quando landing vai executar.
  - **Contagem dinâmica de etapas:** `TOTAL_STEPS` soma exatamente as etapas ativas (Backend unit: `1`; Backend IT: `+1`; Frontend: `+3`; Landing: `+3`), mantendo `[k/N]` consistente em qualquer combinação de flags (padrão completo sem `-i`: `7` etapas; com `-i`: `8` etapas).
  - **Validação manual/automatizada na Story 11.2:** testar `./aureus-scripts/run-unit-tests.sh --help`, `./aureus-scripts/run-unit-tests.sh --skip-backend --skip-frontend` (somente landing), `./aureus-scripts/run-unit-tests.sh --skip-landing` (comportamento anterior preservado), `./aureus-scripts/run-unit-tests.sh --skip-backend --skip-frontend --skip-landing` (exit `1`) e `./aureus-scripts/run-unit-tests.sh` completo verde.

---

## 5. Atualização da Documentação Canônica em `aureus-docs/` (Story 11.2)

Executada no fechamento da Story `11.2`, somente após os testes e comandos reais da landing e de `run-unit-tests.sh` estarem verdes (sem inventar comandos ou resultados não executados):

- **`aureus-docs/por-que-o-projeto-e-assim.md`:**
  - Adicionar `aureus-landing-page/` à lista da seção `Nomenclatura das pastas (aureus-*)`.
  - Documentar em linguagem direta o racional das decisões da landing (`AD-12`–`AD-15`): pacote estático totalmente desacoplado de `aureus-frontend-web/` (sem npm workspaces, sem `/api` ou login), página única rolável com coreografia 3D via `--p` sem bibliotecas externas de animação/WebGL, SEO/Open Graph estáticos sem SSG na V1 (revisitado apenas se escalar) e redirect `308` `.com` → `.com.br`.
  - Documentar o versionamento SemVer independente por pacote implantável (`AD-16`: `backend-vX.Y.Z`, `web-vX.Y.Z`, `landing-vX.Y.Z` e futuros clientes Flutter, governados por `/api/v1`).
  - Atualizar a menção a `./aureus-scripts/run-unit-tests.sh` citando a inclusão da landing e as flags `--skip-*`.
- **`aureus-docs/architecture/testing.md`:**
  - Registrar na Camada 3 e na tabela de comandos rápidos a execução de `npm run lint`, `npm test` e `npm run build` em `aureus-landing-page/` (incluindo validação de `vercel.json` com `@vercel/routing-utils` e prova anti-acoplamento).
  - Atualizar a seção de `aureus-scripts/run-unit-tests.sh` com as etapas reais atualizadas e as flags `--skip-backend`, `--skip-frontend` e `--skip-landing`, mantendo explícito que `aureus-e2e/` permanece fora do script rápido (`AD-10`).
