---
name: Aureus V1
type: architecture-spine
purpose: build-substrate
altitude: feature
paradigm: Monolito Modular (Backend) + SPA Responsiva (Frontend) + Harness E2E Isolado em Mesma Origem + Vitrine Estática Desacoplada (Landing Page)
scope: Arquitetura do produto Aureus V1 evoluída com ambiente/suíte E2E (Épico 9), base de arquitetura para Simulador `/demonstracao/*` (Épico 10), Landing Page estática desacoplada (Épico 11) e versionamento independente entre pacotes
status: final
created: "2026-08-14"
updated: "2026-12-14"
binds:
  - FR1-FR65
  - NFR1-NFR4
  - UX-DR19
  - UX-DR20
sources:
  - ../../roteiro-epicos-v1-finalizacao.md
  - ../../epics.md
  - .memlog.md
companions:
  - ../../ux-designs/ux-aureus-product-2026-08-14/DESIGN.md
  - ../../ux-designs/ux-aureus-product-2026-08-14/EXPERIENCE.md
  - ../../ux-designs/ux-aureus-landing-2026-12-08/DESIGN.md
  - ../../ux-designs/ux-aureus-landing-2026-12-08/EXPERIENCE.md
  - ../../../../aureus-docs/architecture/testing.md
  - ../../../../aureus-docs/por-que-o-projeto-e-assim.md
---

# Architecture Spine — Aureus V1

## Design Paradigm

Monolito Modular em Java Spring Boot (`aureus-backend-api/`, organizado por camadas e responsabilidades `controller`, `service`, `domain`, `repository`, `security`, `idempotency`, `exception`) acoplado a uma SPA React em Vite + Tailwind CSS v4 (`aureus-frontend-web/`), estendido no Épico 9 por um harness E2E isolado (`aureus-e2e/` + `docker-compose.e2e.yml`) que replica produção localmente via gateway Nginx em mesma origem com Mock OIDC externo, e no Épico 11 por uma Landing Page estática totalmente desacoplada (`aureus-landing-page/`, sem backend, login ou acoplamento de código com `aureus-frontend-web/`) com vitrine comercial + Engenharia em página única rolável (ficando o simulador sem login `/demonstracao/*` em `aureus-frontend-web/` reservado ao Épico 10 da V1).

## Inherited Constraints

- **C-1:** A arquitetura atua como contrato técnico único para desenvolvedores e agentes de IA implementarem o Aureus V1.
- **C-2:** `[ADOPTED]` `application.yaml` mantém placeholders das 7 variáveis obrigatórias (`DB_URL`, `DB_USER`, `DB_PASS`, `GOOGLE_CLIENT_ID`, `GOOGLE_CLIENT_SECRET`, `JWT_SECRET`, `FRONTEND_URL`) sem fallback padrão (garantido por `ApplicationYamlContractTest`) e `spring.jpa.hibernate.ddl-auto=validate` por padrão sob controle do Flyway.
- **C-3:** `aureus-backend-api/Dockerfile` é artefato único compartilhado entre E2E (Épico 9) e produção (Épico 13), com build multi-stage em Java 21, `context: ./aureus-backend-api`, `aureus-backend-api/.dockerignore` obrigatório excluindo `.env`, `.env.*`, `target/`, `.idea/` e `.vscode/`, execução com usuário não-root, parâmetros de JVM injetados exclusivamente via `JAVA_TOOL_OPTIONS` (nunca `JAVA_OPTS` com `ENTRYPOINT` em exec-form) e healthcheck em `/actuator/health` via utilitário nativo não-JVM compatível com a imagem base escolhida (ex.: `wget` em JRE Alpine — proibido `HEALTHCHECK` executando `java` quando `JAVA_TOOL_OPTIONS` limita heap, evitando segunda JVM e OOM-kill).

## Invariants & Rules

```mermaid
flowchart LR
  E2E["aureus-e2e (Playwright Host/Runner)"] -->|HTTP mesma origem localhost| GW["aureus-e2e (Gateway Nginx)"]
  E2E -->|Login interativo /authorize| OIDC["Mock OIDC (porta host)"]
  GW -->|Build multi-stage estático| FE["aureus-frontend-web (dist/)"]
  GW -->|/api/** e /login/oauth2/code/**| BE["aureus-backend-api (Dockerfile Produção)"]
  BE -->|JDBC + Flyway| PG["PostgreSQL 16"]
  BE -.->|OIDC runtime env vars: discovery, token, JWKS, userinfo| OIDC
```

### AD-1 — Paradigma de Comunicação

- **Binds:** Comunicação entre `aureus-frontend-web` e `aureus-backend-api`.
- **Prevents:** Mistura de REST com GraphQL ou acoplamento via renderização server-side (SSR/Thymeleaf).
- **Rule:** `[ADOPTED]` REST API estrita (JSON sobre HTTP). Endpoints de negócio e sessão usam o prefixo `/api/v1` (`/api/v1/auth/me`, `/api/v1/auth/logout`, recursos de domínio), mantendo `/api/oauth2/authorization/**`, `/login/oauth2/code/**`, `/actuator/health` e `/error` fora de `/v1` para aderência ao Spring Security.

### AD-2 — Modularidade do Backend

- **Binds:** Organização interna do código Java em `aureus-backend-api`.
- **Prevents:** Monólito emaranhado ("big ball of mud") ou fragmentação prematura em microsserviços.
- **Rule:** `[ADOPTED]` Monolito Modular em um único `.jar` implantável, separado estritamente por responsabilidades e subpacotes (`domain`, `repository`, `service`, `controller`, `security`, `idempotency`, `exception`).

### AD-3 — Isolamento de Dados (Multi-Tenancy)

- **Binds:** Todas as entidades, consultas de negócio e registros operacionais por usuário em `aureus-backend-api` e PostgreSQL.
- **Prevents:** Vazamento de dados entre usuários e complexidade operacional de múltiplos bancos ou schemas.
- **Rule:** `[ADOPTED]` Isolamento lógico obrigatório pela coluna `usuario_id` com `@TenantId` do Hibernate (`TenantAwareEntity`) nas 6 entidades de domínio e validação explícita de titularidade em relacionamentos cruzados; queries SQL nativas de consolidação e operações JDBC em `idempotency_keys` (`IdempotencyService`) filtram explicitamente por `WHERE usuario_id = :usuarioId` usando o identificador extraído do token autenticado.

### AD-4 — Versionamento de Banco de Dados

- **Binds:** Evolução de schema relacional no PostgreSQL (`aureus-backend-api/src/main/resources/db/migration`).
- **Prevents:** Geração ou mutação automática imprevisível de tabelas pelo Hibernate em runtime (`ddl-auto=update`).
- **Rule:** `[ADOPTED]` Flyway. Toda alteração estrutural de banco deve ser escrita exclusivamente como migração SQL versionada explícita (`V1__init.sql` e subsequentes).

### AD-5 — Gerenciamento de Estado Global (Frontend)

- **Binds:** Estado compartilhado entre abas e rotas em `aureus-frontend-web`.
- **Prevents:** Overengineering com Redux ou prop-drilling entre páginas.
- **Rule:** `[ADOPTED]` Zustand exclusivamente para estado global transversal (sessão em `authStore` e mês selecionado em `monthStore`); estado local de interface permanece no componente (`useState`).

### AD-6 — Consumo de API e Cache (Frontend)

- **Binds:** Chamadas HTTP, recuperação de erros e cache de servidor em `aureus-frontend-web`.
- **Prevents:** Chamadas manuais de dados em `useEffect` reinventando loading/erro/retentativas, retentativas automáticas silenciosas em mutações e omissão de cabeçalhos de segurança.
- **Rule:** `[ADOPTED]` TanStack Query (`QueryClient` + `QueryErrorResetBoundary`/`ErrorBoundary` em `App.tsx`) para consultas e invalidação de cache com retentativas apenas em leituras (`GET`) e preservação manual de `Idempotency-Key` sem retry automático em mutações `POST`, pareado exclusivamente ao cliente HTTP centralizado `apiClient` (Fetch API com `credentials: 'same-origin'`, envio automático de `X-XSRF-TOKEN` em mutações de mesma origem e handler global de `401`); apenas bootstrap de sessão (`/api/v1/auth/me`) e logout (`/api/v1/auth/logout`) podem acionar `apiClient` diretamente fora de hooks React Query.

### AD-7 — Armazenamento de Credencial e Sessão Stateless

- **Binds:** Transporte do token de autenticação após login OAuth2/OIDC e proteção contra CSRF.
- **Prevents:** Exposição do JWT a scripts maliciosos via `localStorage` (XSS) e uso de estado de sessão de API em memória do servidor.
- **Rule:** `[ADOPTED]` JWT stateless transportado exclusivamente em cookie `AUREUS_SESSION` com flags `HttpOnly`, `Path=/`, `SameSite=Lax` (e `Secure` condicionado a transporte HTTPS via `request.isSecure()`), validado em `JwtAuthenticationFilter` (`SessionCreationPolicy.STATELESS`, ignorando JWT no callback OAuth2) e pareado ao mecanismo double-submit CSRF (`XSRF-TOKEN` / `X-XSRF-TOKEN`). O handshake OAuth2 (`/api/oauth2/authorization/**` → `/login/oauth2/code/**`) utiliza temporariamente `HttpSession` (`JSESSIONID`) para validar `state`/`nonce` antes da emissão do cookie JWT, e `XSRF-TOKEN` é emitido apenas quando a requisição atravessa `CsrfCookieFilter` (ex.: `GET /api/v1/auth/me`, não em redirects `302` nem na entrega estática da SPA).

### AD-8 — Desacoplamento do Mock OIDC, Protocolo de Login e Imagem Única da API

- **Binds:** Empacotamento de `aureus-backend-api`, configuração de runtime e protocolo do Mock OIDC em `docker-compose.e2e.yml` (`FR59`, `Story 9.1`, `Story 13.1`; substitui menção a "perfil de teste dedicado" em `epics.md`).
- **Prevents:** Vazamento de dependências de mock, rotas artificiais de login ou arquivo `application-e2e.yaml` no `.jar`/imagem de produção, perda de `CurrentTenantIdentifierResolverImpl` por substituição de `application.yaml` e falha em testes de erro OAuth2 por ausência de recusa nativa no `mock-oauth2-server`.
- **Rule:** O código Java, o `.jar` e `aureus-backend-api/Dockerfile` (`C-3`) são estritamente de produção, sem perfil `e2e` empacotado, sem biblioteca de mock e sem endpoint de bypass de autenticação. O `docker-compose.e2e.yml` reutiliza essa mesma imagem e injeta exclusivamente via **variáveis de ambiente** sobre `application.yaml` (proibido `SPRING_CONFIG_LOCATION`) as 7 variáveis obrigatórias (`FRONTEND_URL` HTTP não vazia, evitando fallback silencioso para `:5173`) e o override OIDC completo: `SPRING_SECURITY_OAUTH2_CLIENT_PROVIDER_GOOGLE_ISSUER_URI` obrigatório (pois `CommonOAuth2Provider.GOOGLE` mantém `accounts.google.com` sem ele) junto a `AUTHORIZATION_URI`, `TOKEN_URI`, `JWK_SET_URI` e `USER_INFO_URI` apontando para o `mock-oidc` (`mock-oauth2-server` com `interactiveLogin: true` e página customizada `loginPagePath` versionada em `aureus-e2e/` oferecendo `username` para `sub`, JSON `claims` para `email` e ação explícita de recusa via script que redireciona usando `redirect_uri` e `state` da URL para `error=access_denied`).

### AD-9 — Topologia de Mesma Origem, Split-Horizon OIDC e Proxy Reverso no E2E

- **Binds:** Roteamento HTTP entre navegador Playwright, gateway Nginx, backend Java e Mock OIDC em `docker-compose.e2e.yml` (`FR59`, `Story 9.1`, `Story 13.2`).
- **Prevents:** Omissão de `X-XSRF-TOKEN`/`401` em `apiClient.ts`, captura da rota `/login` da SPA ou stripping de prefixo no `proxy_pass`, perda de `E2E_PORT` pelo `RemoteIpValve` do Tomcat 11 (`$server_port` interno `80` ou `envsubst` sem filtro), mismatch de cookies entre `127.0.0.1` e `localhost`, rejeição de `id_token` pelo `OidcIdTokenValidator`, e falha de `healthcheck` assumindo `curl` no backend ou `mock-oidc`.
- **Rule:** Um gateway `nginx:1.30-alpine` exclusivo do E2E serve a SPA estática compilada (`dist/`, fallback SPA incluindo `/login` para `index.html`) e encaminha `/api/**` e `/login/oauth2/code/**` para `backend:8080` **sem barra final no `proxy_pass`** (preservando prefixos e cookies `JSESSIONID`, `AUREUS_SESSION` e `XSRF-TOKEN`). Uma única variável compartilhada `E2E_PORT` (mesmo padrão default idêntico em `docker-compose.e2e.yml` e `aureus-e2e/playwright.config.ts`) define a origem literal `http://localhost:<E2E_PORT>` (nunca `127.0.0.1`) usada em `FRONTEND_URL` e `baseURL`, e propaga para o `X-Forwarded-Port` do Nginx via template `/etc/nginx/templates/default.conf.template` com `NGINX_ENVSUBST_FILTER` restrito à variável de porta (ou listener na própria porta) junto de `Host $http_host`, `X-Forwarded-Proto $scheme`, `X-Forwarded-Host $http_host` e `FORWARD_HEADERS_STRATEGY=native` em HTTP (`Secure` desabilitado em `AUREUS_SESSION`). Para o split-horizon OIDC, o backend consome `ISSUER_URI`, `TOKEN_URI`, `JWK_SET_URI` e `USER_INFO_URI` via `http://mock-oidc:8080/default` (mantendo `Host` e `iss` iguais a `ISSUER_URI`), enquanto `AUTHORIZATION_URI` aponta direto para `http://localhost:<OIDC_PORT>/default/authorize` no host (sem subpath `/oidc/` nem `host.docker.internal`). O `docker-compose.e2e.yml` exige `healthcheck` sem assumir `curl` (compatível com a imagem `mock-oauth2-server` em `GET /isalive`, ex.: `wget`) e `depends_on: condition: service_healthy` em `postgres` e `mock-oidc` antes da subida do backend.

### AD-10 — Pacote Isolado `aureus-e2e/`, Build Autocontido e Execução no Host/Runner

- **Binds:** Localização do projeto Playwright, contexto de build de `dist/` no gateway E2E, artefatos de execução e separação dos scripts rápidos (`FR59`, `FR60`, `Stories 9.1–9.3`, `Story 12.2`).
- **Prevents:** Contaminação da validação rápida (`aureus-scripts/run-unit-tests.sh` e hook `pre-push`) ou de `aureus-frontend-web` com binários Playwright, falhas de build por `COPY ../aureus-frontend-web` fora de contexto, vazamento de `.env`/`node_modules` do host para o container E2E e `dist/` ausente no CI ou obsoleto localmente.
- **Rule:** Os testes Playwright, `playwright.config.ts`, `package.json` e a configuração/Dockerfile/template OIDC do ambiente E2E vivem isolados em `aureus-e2e/` na raiz (convenção `aureus-*`), fora de `aureus-frontend-web/` e excluídos de `run-unit-tests.sh`; `docker-compose.e2e.yml` reside na raiz orquestrando `aureus-backend-api/`, `aureus-frontend-web/` e `aureus-e2e/`. O container Nginx E2E compila `aureus-frontend-web/` via build multi-stage autocontido (Node 24 + `npm ci` + `npm run build` com `context: .` pareado a `aureus-e2e/nginx/Dockerfile.dockerignore`, ou `additional_contexts` apontando para `./aureus-frontend-web` com `.dockerignore` próprio), proibindo cópia ou bind-mount de `node_modules/`, `dist/` ou `.env*` do host. Os navegadores Playwright (desktop e mobile abaixo do breakpoint `md`, atualmente `769px` em `index.css` — validado com viewports inequívocos `>= 1024px` vs `<= 430px`) executam no host local ou runner GitHub Actions (Node 24 LTS) contra `http://localhost:<E2E_PORT>`, gravando relatórios/traces em diretórios gitignorados dentro de `aureus-e2e/`.

### AD-11 — Isolamento Determinístico Multi-Tenant por Cenário e Retry no E2E

- **Binds:** Gestão de usuários, estado limpo de sessão/CSRF e paralelismo na suíte Playwright (`FR59`, `FR60`, `Story 9.1`).
- **Prevents:** Condições de corrida por `TRUNCATE` global, contaminação entre testes sequenciais do mesmo worker (`RequiresDependencies` ou `Logout`), colisão em reexecuções sobre banco persistente, backdoors de limpeza e `403`/`400` em fixtures HTTP diretas.
- **Rule:** O isolamento E2E é estritamente **por cenário e por tentativa (`retry`)**, nunca compartilhando `storageState` entre testes que criam dados, testam `Logout` ou exigem usuário sem dependências. Cada teste inicia um `BrowserContext` limpo e autentica no Mock OIDC usando `(sub, email)` únicos com identificador exclusivo por execução, cenário e tentativa, provisionando um usuário inédito via `OAuth2LoginSuccessHandler` isolado por `usuario_id` (zero-leakage alinhado ao padrão de `MultiTenancyIT`). Fluxos ou fixtures que realizam mutações HTTP diretas após login fora do `apiClient.ts` (ex.: `APIRequestContext`) devem aguardar/executar `GET /api/v1/auth/me` para emitir o cookie `XSRF-TOKEN`, extrair seu valor para o cabeçalho `X-XSRF-TOKEN` e enviar `Idempotency-Key` UUID nos 6 `POST`s de domínio.

### Fronteira de Desacoplamento da Landing (Épico 11)

```mermaid
flowchart LR
  LP["aureus-landing-page (estático: cenas 3D + Engenharia + índice lateral)"] -->|CTAs HTTP externos| DEV["https://aureus.guilhermepagio.dev (aureus-frontend-web + /demonstracao/*)"]
  LP -.->|proibido importar código, CSS ou deps| APP["aureus-frontend-web/"]
  LP -.->|zero chamada /api ou auth| API["aureus-backend-api/"]
```

### AD-12 — Pacote Independente `aureus-landing-page/` e Desacoplamento Total

- **Binds:** `aureus-landing-page/` (`FR61`, `UX-DR19`, `Stories 11.1`–`11.2`).
- **Prevents:** Acoplamento de build/CSS/dependências entre vitrine e aplicativo, npm workspaces na raiz (`AD-10`), simulação financeira duplicada na landing, escape de imports relativos em subpastas e regressão silenciosa na landing fora do fluxo local.
- **Rule:** `aureus-landing-page/` nasce na raiz (convenção `aureus-*`) como pacote npm autônomo via starter oficial `npm create vite@latest aureus-landing-page -- --template react-ts --no-interactive` (`create-vite 9.4.0`, React/React DOM 19, TypeScript, Vite 8, Oxlint) acrescido de `@tailwindcss/vite` (Tailwind CSS v4), `lucide-react`, Vitest (`jsdom ^29.1.1`, compatível com Node `>=24.0.0`) e `@testing-library/react`, executando em Node 24 LTS (`AD-10`) com scripts `lint`, `test` (`vitest run --environment jsdom`) e `build` (`tsc -b && vite build`, com `"exclude": ["src/**/*.test.ts", "src/**/*.test.tsx", "src/**/*.spec.ts", "src/**/*.spec.tsx"]` em `tsconfig.app.json`) e saída estática `dist/`. É **estritamente proibido** usar npm workspaces na raiz ou importar código, CSS, hooks, stores ou dependências de `aureus-frontend-web/`. O `.oxlintrc.json` da landing configura `no-restricted-imports` bloqueando `["**/aureus-frontend-web/**", "*aureus-frontend-web*", "react-router-dom"]` e `no-restricted-globals` bloqueando `localStorage`, `sessionStorage` e `indexedDB`; um teste automatizado em `npm test` falha se qualquer arquivo em `src/**` (inclusive `.css`) ou `index.html` referenciar `aureus-frontend-web`, `/api/` ou `document.cookie`. A consistência visual (cores `#004d40`, `#00695c`, `#ffb300`, `#f8f9fa`, `#ffffff`, fonte `Plus Jakarta Sans` via `<link>` em `index.html`, raios e `--breakpoint-md: 768px` alinhado ao Épico 8) é mantida via `@theme` próprio em `aureus-landing-page/src/index.css`. Zero chamadas `/api`, zero backend, zero login e zero simulador embutido (o simulador sem login `/demonstracao/*` pertence ao `aureus-frontend-web/` no Épico 10). `aureus-scripts/run-unit-tests.sh` executa Backend, Frontend Web e Landing Page (`lint`, `test`, `build` sempre que `aureus-landing-page/` existir), mantendo Playwright `aureus-e2e/` excluído (`AD-10`), preservando `-i`/`--with-integration` e oferecendo flags para pular etapas (`--skip-backend`, `--skip-frontend`, `--skip-landing`).

### AD-13 — Página Única Rolável, Topo Fixo, Normalização de Rota e Índice Lateral Scroll-Spy

- **Binds:** Estrutura de navegação, cabeçalho, seções e indicador de scroll de `aureus-landing-page/` (`Story 11.1`, `Story 11.2`).
- **Prevents:** Barra de abas multi-página, dependência de `react-router-dom`, caminhos/queries legados mantidos na URL, sobreposição entre cabeçalho/índice/cenas `sticky`, índice lateral falhando em trilhos 3D altos (`> 200vh`) e corrida entre scroll suave, `replaceState` e foco.
- **Rule:** A landing opera como **página única contínua** na rota `/` unindo as cenas comerciais e a seção de Engenharia na mesma rolagem (sem barra de abas, sem `react-router-dom`, sob `<StrictMode>`, com `<main>` e `<h1>` únicos). Possui um único `<header>` `position: sticky; top: 0; z-index: 40` (marca `Aureus.` + CTAs para `https://aureus.guilhermepagio.dev` / `https://aureus.guilhermepagio.dev/demonstracao`, altura fixa `--header-h`: `68px` em `>= 768px` e linha única `<= 56px` em `< 768px`). Um catálogo estático `SECTIONS` fechado com exatamente 4 entradas na ordem visual (`visao-geral`, `parcelamento`, `categorias`, `engenharia`, ficando `ClosingConversionBanner` imediatamente antes de `engenharia` sem entrada própria no índice) vincula `id` e `ref` exclusivamente ao elemento `<section>` externo (nunca ao filho `position: sticky`). Na montagem inicial, `normalizeLandingUrl(pathname, search, hash)` executa **independentemente de `pathname === '/'`** sempre que `pathname !== '/'`, existir `tab` na query ou o `hash` não pertencer a `SECTIONS`: resulta sempre em `/`, remove todas as ocorrências de `tab` (omitindo `?` vazio e preservando demais parâmetros como UTM em ordem), mapeia `/engenharia` ou `?tab=engenharia` sem `#<sectionId>` válido para `#engenharia`, limpa `/testar`, `?tab=testar`, `?tab=visao-geral`, caminhos desconhecidos e hashes inválidos, aplica `window.history.replaceState` antes da rolagem e rola até `<section id>` válido com `behavior: 'auto'`. O indicador `SectionIndex` lê `activeSectionId` do loop único (`AD-14`), expõe `<nav aria-label="Índice da página">` com `<a href="#...">` e `aria-current="location"` na seção ativa; no `onClick` (preservando `metaKey || ctrlKey || shiftKey || altKey || button !== 0`), chama `e.preventDefault()`, atualiza somente via `window.history.replaceState` preservando a query (`"/" + location.search + "#" + id`) (**proibido** chamar `replaceState` durante o scroll passivo), rola o `<section>` externo (`block: 'start'`, `behavior: reducedMotion ? 'auto' : 'smooth'`), e move foco para o heading da seção (`tabIndex={-1}`) com **`focus({ preventScroll: true })`**; `hashchange` aplica a mesma normalização e rolagem. Em `< 768px`, `SectionIndex` compacto fica em faixa `position: sticky; top: var(--header-h); z-index: 30` (altura `<= 44px`, nunca no rodapé), compondo `--top-chrome-h` (`68px` em `>= 768px`; soma `<= 100px` em `< 768px`) aplicada a `html { scroll-padding-top: var(--top-chrome-h) }` e ao `top` dos palcos `sticky`. Em `>= 768px`, `SectionIndex` fica em `position: fixed; right: 12px; top: 50%; z-index: 30` com largura `<= 44px` (`768px..1439px`: marcadores `>= 40px` com `aria-label` e rótulo em hover/foco; rótulos fixos apenas em `>= 1440px` com `<= 144px`), reservando `<main>` `padding-right: 64px` em `768px..1439px` para zero sobreposição e `scrollWidth <= innerWidth`.

### AD-14 — Coreografia 3D Guiada por Scroll, Degradação Estática e Contexto de Empilhamento

- **Binds:** Cenas 3D roláveis (`ScrollStage3D`), loop único de scroll e estilos raiz de `aureus-landing-page/` (`Story 11.1`, `Story 11.2`).
- **Prevents:** Dependência de CSS `animation-timeline` ou biblioteca de animação externa (GSAP/Framer Motion), sequestro da rolagem nativa, deadlock de `rAF` em `<StrictMode>`, corrida entre `matchMedia` e `resize` sobre `--p` inline, cartas presas fechadas em telas baixas ou movimento reduzido e quebra de `position: sticky` por `overflow` no ancestral.
- **Rule:** Um único hook `useLandingScroll` registra um único listener `scroll` passivo + `resize` acoplado a `requestAnimationFrame` (1 cálculo por frame; cleanup em `<StrictMode>` cancela `rAF` e zera o flag pendente) e executa duas funções puras testadas por unidade: (1) `computeStageProgress({ top, height }, { innerHeight, topOffset }) = clamp(0, 1, (topOffset - top) / Math.max(1, height - (innerHeight - topOffset)))` gravado apenas em `--p` na cena; (2) `computeActiveSectionId(sections, { innerHeight, topOffset, scrollY, scrollHeight })` fixa `refY = topOffset + (innerHeight - topOffset) * 0.35`, retornando `sections[0].id` se `scrollY <= 2`, `sections[sections.length - 1].id` se `scrollY + innerHeight >= scrollHeight - 2` e, nos demais casos, a **última** seção em `SECTIONS` com `top <= refY` (fallback `sections[0].id`). Transforms e opacidade usam apenas `calc()` sobre `--p` em `transform` e `opacity` (sem WebGL; qualquer `@supports (animation-timeline: ...)` só como melhoria progressiva e obrigatoriamente desativado via `animation: none` sob `[data-stage="static"]`). O atributo `data-stage="static" | "dynamic"` é aplicado exclusivamente em `document.documentElement` (`<html>`), espelhado por `@media (prefers-reduced-motion: reduce), (max-height: 639.98px)` no CSS para pré-hidratação, com listeners ao vivo de `matchMedia('(prefers-reduced-motion: reduce)')` e `matchMedia('(min-height: 640px)')`: enquanto estático, o hook limpa e **proíbe** escrita inline de `--p` (forçando `--p: 1` e fluxo `height: auto`, sem `sticky`), e ao sair recalcula `--p` e `activeSectionId` imediatamente. Cenas `ScrollStage3D` operam em `z-index: 10` (`< 30` e `< 40`) com altura interna limitada a `max-height: calc(100dvh - var(--top-chrome-h))`. `html`, `body` e `#root` mantêm `overflow: visible` e `scroll-padding-top: var(--top-chrome-h)` fica em `html`; todas as `<section>` usam `overflow-x: clip` (nunca `overflow-x: hidden`, mantendo `overflow-x: clip` fora do wrapper `flex`/`grid` imediato do bloco `sticky` e com `min-w-0` nos filhos). Testes em `jsdom` stubam `matchMedia` e `Element.prototype.scrollIntoView` por teste (`beforeEach`, compatível com `clearMocks: true` do Vitest 5).

### AD-15 — SEO Estático, Deploy Independente na Vercel, CI/CD Desacoplado e Redirect `.com` → `.com.br`

- **Binds:** `aureus-landing-page/index.html`, `public/`, `vercel.json` e workflows de CI/CD (`Story 11.2`, `Story 12.1`, `Story 12.2`, `Story 13.3`).
- **Prevents:** Metadados dependentes de JavaScript, múltiplas URLs canônicas, redirect falhando na raiz `/` ou com loop em `.com.br`, `200 text/html` para assets ausentes, quebra de testes entre Story 11.2 e `headers` da Story 13.3 e deadlock de branch protection por workflows `paths:`.
- **Rule:** Metadados estáticos escritos no `aureus-landing-page/index.html` com `base: '/'` no Vite e caminhos de assets absolutos na raiz (sem biblioteca de head): `lang="pt-BR"`, `<title>`, `meta description`, `og:title`, `og:description`, `og:type="website"`, `og:locale="pt_BR"`, `og:url` (`https://aureus.guilhermepagio.com.br/`), `og:image` em `https://aureus.guilhermepagio.com.br/og-image.png` (`og:image:width="1200"`, `og:image:height="630"`, `og:image:alt`, arquivo em `public/`), `twitter:card="summary_large_image"`, `<link rel="canonical" href="https://aureus.guilhermepagio.com.br/" />` fixa, `/favicon.svg` em `public/`, além de `robots.txt` e `sitemap.xml` listando apenas `https://aureus.guilhermepagio.com.br/`. CTAs externos apontam para `https://aureus.guilhermepagio.dev`, `https://aureus.guilhermepagio.dev/demonstracao`, `https://github.com/guilhermepagio/projeto-aureus` e `https://www.linkedin.com/in/guilhermepagio/` (`rel="noopener noreferrer"` em nova aba). O projeto Vercel é isolado (`Root Directory: aureus-landing-page`, runtime Node `24.x`, saída `dist/`, sem env vars, segredos ou proxy `/api`), com `.com.br` primário e `aureus.guilhermepagio.com` anexado sem redirect automático conflitante no painel (`www.` e `*.vercel.app` fora de escopo). `aureus-landing-page/vercel.json` proíbe `routes`, `cleanUrls` e `trailingSlash`, e declara `redirects` e `rewrites` (permitindo adicionar `headers` na Story 13.3 sem teste na Story 11.2 bloqueando a futura chave): `redirects` usa `source: "/(.*)"`, `has: [{ "type": "host", "value": "^aureus\\.guilhermepagio\\.com$" }]`, `destination: "https://aureus.guilhermepagio.com.br/$1"`, `permanent: true` (`308` em `/` e subpaths, preservando query string; `#hash` não trafega ao servidor, aceito); `rewrites` usa `source: "/((?!assets/|.*\\.[a-zA-Z0-9]+$).*)"` → `"/index.html"`. Testes na Story 11.2 usam Vitest + `@testing-library/react` (Playwright exclusivo de `aureus-e2e/` — `AD-10`) e validam metadados e `vercel.json` via parser compatível com `@vercel/routing-utils` cobrindo `/`, `/engenharia/`, `/rota?utm=1`, `/assets/missing.js` e `/robots.txt`. No CI (Story 12.1–12.2), o PR Gate executa `lint`, `test` e `build` da landing via filtro de caminho (`paths-filter` para `aureus-landing-page/**` ou `.github/workflows/**`) dentro de job/agregador que sempre emite status conclusivo na `main` (evitando deadlock em PRs de outros pacotes); o CD na Vercel (Story 13.3) implanta a landing exclusivamente quando `aureus-landing-page/**` muda na `main` (com auto-deploy Git nativo da Vercel desabilitado ou controlado por *Ignored Build Step* para evitar deploy duplo) e valida `curl -I` em `https://aureus.guilhermepagio.com/` e subpath com query string.

### AD-16 — Versionamento Independente por Pacote e Contrato por Versão da API (`/api/v1`)

- **Binds:** Governança de versionamento entre `aureus-backend-api/`, `aureus-frontend-web/`, `aureus-landing-page/` e futuros clientes nativos (Flutter mobile/desktop).
- **Prevents:** Versionamento único acoplado que força bump e publicação de aplicativos em loja a cada hotfix de web/landing, divergência entre manifestos e tags, quebra do `Dockerfile` (`C-3`) por mudança de versão no `pom.xml` e conflito entre tags e fluxo contínuo de CD.
- **Rule:** Cada pacote implantável adota SemVer independente com prefixos de tag **normativos e fixos**: `backend-vX.Y.Z` (`aureus-backend-api/`), `web-vX.Y.Z` (`aureus-frontend-web/`), `landing-vX.Y.Z` (`aureus-landing-page/`), e futuros `mobile-vX.Y.Z` / `desktop-vX.Y.Z` em Flutter com `buildNumber` próprio de loja; `"V1"`/`"V2"` designam marcos de produto no planejamento, nunca versão única de artefato. As versões canônicas residem em `aureus-backend-api/pom.xml`, `aureus-frontend-web/package.json` (+ lockfile) e `aureus-landing-page/package.json` (+ lockfile), atualizadas no PR que prepara a release para `main`; `aureus-backend-api/pom.xml` fixa `<finalName>app</finalName>` (ou cópia imutável equivalente no `Dockerfile` de `C-3`) para que bumps de versão nunca quebrem o empacotamento Docker. Tags Git são criadas estritamente sobre commits já aprovados na `main`: o CD de produção (`Story 13.3`) dispara em `push` para `main` filtrado por diretório do pacote, mantendo tags prefixadas como marcos auditáveis de release. A compatibilidade entre todos os clientes (web e futuros clientes Flutter) e o servidor é governada exclusivamente pelo prefixo da API (`AD-1`: `/api/v1` mantido retrocompatível para adições opcionais; `/api/v2` reservado a quebras inevitáveis; autenticação nativa futura não flexibiliza `AD-7` na SPA web).

## Consistency Conventions

| Concern | Convention |
| --- | --- |
| Nomenclatura de pacotes na raiz | Prefixo `aureus-*` (`aureus-backend-api/`, `aureus-frontend-web/`, `aureus-landing-page/`, `aureus-e2e/`, `aureus-docs/`, `aureus-scripts/`) |
| Formatos e contratos HTTP | JSON em `/api/v1/**`; erros padronizados via `GlobalExceptionHandler` (`ApiErrorResponse`); UUID obrigatório em `Idempotency-Key` nos 6 `POST`s de negócio |
| Segurança e cabeçalhos | `AUREUS_SESSION` (`HttpOnly`, `SameSite=Lax`) + CSRF `XSRF-TOKEN` / `X-XSRF-TOKEN`; `FORWARD_HEADERS_STRATEGY=native` com preservação de `Host` e `X-Forwarded-Port` |
| Landing: domínios, links e tokens | Canônica única `https://aureus.guilhermepagio.com.br/`; CTA do app `https://aureus.guilhermepagio.dev`; links em nova aba com `rel="noopener noreferrer"`; tokens próprios em `@theme` alinhados à marca (`--breakpoint-md: 768px`) e fonte `Plus Jakarta Sans` |
| Versionamento de entregas | SemVer independente por pacote implantável com prefixo de tag (`AD-16`); compatibilidade cliente-servidor via prefixo `/api/v1` (`AD-1`) |

## Stack

| Name | Version |
| --- | --- |
| Java (JDK) | 21 |
| Spring Boot | 4.1.1 |
| Lombok | 1.18.36 |
| JJWT (`io.jsonwebtoken`) | 0.12.5 |
| Flyway (via `spring-boot-starter-flyway`) | Gerenciado pelo Spring Boot 4.1.1 |
| Testcontainers (`testcontainers-bom`) | 2.0.5 |
| PostgreSQL (Docker / Testcontainers) | 16-alpine |
| React / React DOM | ^19.2.8 |
| TypeScript | ~6.0.2 |
| Vite | ^8.2.0 |
| Tailwind CSS | ^4.3.3 |
| TanStack Query (`@tanstack/react-query`) | ^5.101.4 |
| Zustand | ^5.0.15 |
| React Router DOM | ^7.18.2 |
| Vitest | ^4.1.11 |
| Oxlint | ^1.75.0 |
| Playwright (`@playwright/test`) | 1.65.2 (Node.js 24 LTS) |
| Mock OIDC (`ghcr.io/navikt/mock-oauth2-server`) | 7.0.2 |
| Nginx (Gateway E2E Docker) | 1.30-alpine |
| Landing (`aureus-landing-page`, starter `create-vite` 9.4.0 `react-ts` em Node 24 LTS) | React / React DOM `^19.3.1`, TypeScript `~7.0.2`, Vite `^8.4.0`, `@vitejs/plugin-react` `^6.3.0`, `@tailwindcss/vite` / `tailwindcss` `^4.3.5`, `lucide-react` `^1.91.0`, `oxlint` `^1.94.0`, Vitest `^5.1.2`, `@testing-library/react` `^16.3.3`, `@testing-library/dom` `^10.4.2`, `jsdom` `^29.1.1`, `@types/react` `^19.3.0`, `@types/react-dom` `^19.3.0`, `@types/node` `^26.6.6` |

## Structural Seed

### Topologia de Execução E2E (Épico 9)

```mermaid
flowchart TB
  PW["Playwright Host / CI Runner<br/>(Desktop >= 1024px e Mobile <= 430px)"]
  GW["Nginx 1.30-alpine Gateway<br/>(http://localhost:E2E_PORT)"]
  SPA["Bundle Estático dist/<br/>(Build Multi-Stage em aureus-e2e)"]
  API["aureus-backend-api<br/>(Dockerfile Produção + Env Vars)"]
  DB[("PostgreSQL 16<br/>(Flyway V1+, healthy)")]
  OIDC["Mock OIDC 7.0.2<br/>(healthy via GET /isalive)"]

  PW -->|SPA, /api/** e /login/oauth2/code/**| GW
  PW <-->|Redirect e loginPagePath HTML http://localhost:OIDC_PORT/default/authorize| OIDC
  GW -->|Arquivos estáticos e fallback /login| SPA
  GW -->|Host + X-Forwarded-Proto/Host/Port| API
  API -->|SQL tenant-isolated| DB
  API <-->|http://mock-oidc:8080/default discovery, token, JWKS, userinfo| OIDC
```

### Envelope Operacional e Ambientes

| Ambiente | Frontend | Backend & Banco | Autenticação OIDC | Governança |
| --- | --- | --- | --- | --- |
| Desenvolvimento local | `vite dev` com proxy `/api` | JVM local + PostgreSQL local/Docker | Google OAuth2 via `.env` local | `AD-1`–`AD-7` |
| Testes rápidos & Integração | Vitest (`jsdom`) + Oxlint + build | Surefire + Failsafe (`Testcontainers` PostgreSQL 16) | MockMvc / `SecurityIT` com JWT local | `aureus-scripts/run-unit-tests.sh` |
| E2E local & CI (`docker-compose.e2e.yml`) | Build multi-stage `dist/` servido por `nginx:1.30-alpine` em `localhost` | `aureus-backend-api/Dockerfile` + `postgres:16-alpine` (healthy) | `mock-oauth2-server:7.0.2` (healthy) via env runtime | `AD-8`–`AD-11`, `C-3` |
| Landing local e CI (Épico 11) | `vite dev` e `dist/` estático de `aureus-landing-page/`, sem backend nem proxy `/api` | Nenhum | Nenhuma | `AD-12`–`AD-15` |
| Produção (alvo Épico 13) | Vercel (App `.dev` `dist/` + rewrites `/api/*` e `/login/oauth2/code/*`; Landing em projeto próprio `aureus-landing-page`: `.com.br` primário e `.com` com redirect `308` via `vercel.json`) | Hostinger KVM1 (`aureus-backend-api/Dockerfile` + `docker-compose.prod.yml` + proxy TLS) | Google OAuth2 oficial | `AD-1`, `AD-7`, `AD-15`, `AD-16`, `C-3` + detalhamento diferido para Épico 13 |

### Árvore Mínima na Raiz

```text
projeto-aureus/
  docker-compose.e2e.yml      # Orquestrador E2E na raiz (planejado — Épico 9)
  aureus-backend-api/         # Monolito modular Spring Boot + Dockerfile e .dockerignore (planejados — Épico 9)
  aureus-frontend-web/        # SPA React + Vite + Tailwind v4 (recebe /demonstracao/* no Épico 10)
  aureus-e2e/                 # Suíte Playwright, Dockerfile/template Nginx E2E, loginPagePath Mock OIDC e artefatos locais gitignorados (planejado — Épico 9)
  aureus-landing-page/        # Landing estática autônoma via create-vite (planejado — Épico 11), layout interno é seed:
    index.html                #   metadados SEO/OG estáticos e fonte Plus Jakarta Sans (AD-15)
    vercel.json               #   redirect 308 .com → .com.br + rewrite SPA (AD-15)
    public/                   #   og-image.png 1200x630, favicon, robots.txt, sitemap.xml
    src/sections/             #   catálogo único SECTIONS, cenas comerciais 3D e seção Engenharia (AD-13, AD-14)
    src/scroll/               #   hook único rAF (--p + activeSectionId), SectionIndex lateral e matchMedia estático (AD-13, AD-14)
    src/App.tsx               #   cabeçalho sticky (marca + CTA .dev), página única em /, normalização via replaceState (AD-13)
  aureus-docs/                # Documentação humana e arquitetura de testes
  aureus-scripts/             # Validação rápida local (run-unit-tests.sh) e auditoria (run-security-audit.sh)
```

### Topologia da Landing (Épico 11)

```mermaid
flowchart TB
  V["Visitante"]
  COM["aureus.guilhermepagio.com/*"]
  BR["aureus.guilhermepagio.com.br (Vercel, dist/ estático)"]
  PAGE["Página única / (cenas comerciais 3D + Engenharia)"]
  LOOP["Loop único rAF (--p por cena + activeSectionId)"]
  IDX["SectionIndex lateral (>=768px) / compacto (<768px)"]
  DEV["https://aureus.guilhermepagio.dev (app independente)"]

  V --> COM
  COM -->|308 preservando caminho e query| BR
  V --> BR
  BR --> PAGE
  PAGE --> LOOP
  LOOP --> IDX
  PAGE -->|CTAs externos| DEV
```

## Capability → Architecture Map

| Capability / Area | Lives in | Governed by |
| --- | --- | --- |
| Domínio financeiro, isolamento multi-tenant, Flyway, `/api/v1` e idempotência (`FR1–FR31`, `FR33`, `FR36`, `FR43–FR44`, `FR50`, `FR52`, `FR54` backend, `NFR1–NFR2`) | `aureus-backend-api/` (`domain`, `service`, `repository`, `controller`, `idempotency`, `db/migration`) | `AD-1`, `AD-2`, `AD-3`, `AD-4`, `C-2` |
| Cliente HTTP resiliente, `ErrorBoundary`, formulários DRY e ciclo frontend de idempotência (`FR45–FR46`, `FR54` frontend) | `aureus-frontend-web/` (`services/apiClient`, `components/ErrorBoundary`, `components/MovimentacaoForm`, `hooks/useIdempotencyKey`) | `AD-1`, `AD-6` |
| Autenticação OAuth2/OIDC, cookie `AUREUS_SESSION`, CSRF e observabilidade/hardening (`FR34–FR37`, `FR47–FR49`, `FR51`, `FR53`) | `aureus-backend-api/` (`security`, `exception`, `service`, `AuthController`) e `aureus-frontend-web/` (`apiClient`, `authStore`, `Login`) | `AD-1`, `AD-6`, `AD-7` |
| UI SPA, navegação, estado global de mês/sessão, responsividade mobile e skeletons (`FR32`, `FR55–FR58`, `NFR3–NFR4`; Épico 8 precede Épico 9) | `aureus-frontend-web/` (`pages`, `components`, `store`, `hooks`) | `AD-5`, `AD-6`, `DESIGN.md`, `EXPERIENCE.md` |
| Validação automatizada de 3 camadas pré-E2E (`FR38–FR40`, `FR42`; `FR41` substituído por `FR59–FR60`) | `aureus-backend-api/src/test`, `aureus-frontend-web/**/*.test.*`, `aureus-scripts/run-unit-tests.sh` | `AD-3`, `C-2`, `aureus-docs/architecture/testing.md` |
| Ambiente E2E reproduzível, Mock OIDC desacoplado e gateway mesma origem (`FR59`, `Story 9.1`) | `docker-compose.e2e.yml`, `aureus-backend-api/Dockerfile`, `aureus-e2e/` | `AD-8`, `AD-9`, `AD-10`, `AD-11`, `C-3` |
| Suíte E2E Desktop e Mobile zero-overflow (`FR60`, `Stories 9.2–9.3`; executa após Épico 8) | `aureus-e2e/` (specs Playwright Desktop + Mobile) | `AD-10`, `AD-11`, `DESIGN.md`, `EXPERIENCE.md` |
| Landing: vitrine comercial 3D, seção Engenharia unificada e índice lateral scroll-spy (`FR61`, `UX-DR19`, `Story 11.1`) | `aureus-landing-page/src/` (`sections`, `scroll`, `App.tsx`) | `AD-12`, `AD-13`, `AD-14`, `DESIGN.md`, `EXPERIENCE.md` (landing) |
| Landing: SEO/Open Graph estático, redirect `308` `.com` → `.com.br` e pipeline isolado (`FR61`, `Story 11.2`) | `aureus-landing-page/` (`index.html`, `public/`, `vercel.json`) e CI/CD (Épicos 12–13) | `AD-12`, `AD-15` |
| Governança de releases por pacote e compatibilidade com futuros clientes Flutter | `aureus-backend-api/`, `aureus-frontend-web/`, `aureus-landing-page/` | `AD-1`, `AD-16` |

## Deferred

- **Estratégia detalhada de suíte, viewports e fixtures Playwright (Épico 9, passos 2–3):** seleção exata de viewports (ex.: `1280x800` desktop e `360x800`/`390x844` mobile), Page Objects/fixtures de login no formulário `loginPagePath` do Mock OIDC, matriz de cenários e política de traces/retries pertencem ao `bmad-testarch-test-design` (com eventual complemento `bmad-testarch-framework`) e ao `bmad-spec` do Épico 9.
- **Parametrização numérica de portas e comandos locais (Story 9.1):** valores numéricos default de `E2E_PORT` (ex.: `8088`) e `OIDC_PORT`, script npm em `aureus-e2e/package.json` e política de limpeza local ficam na especificação/implementação da Story 9.1, respeitando o contrato único `AD-8`–`AD-10`.
- **Atualização da documentação humana de racional (fechamento do Épico 9):** tarefa obrigatória registrada no roteiro/spec/build do Épico 9 para documentar o racional das decisões E2E e a pirâmide de testes de 4 camadas em `aureus-docs/architecture/testing.md` e `aureus-docs/por-que-o-projeto-e-assim.md` após fechamento da suíte.
- **Épico 10 — Simulador `/demonstracao/*` em `aureus-frontend-web/` (`FR65`, `UX-DR20`):** desenho detalhado do modo demonstração **exclusivo para usuários não autenticados** (usuário já logado que acessar `/demonstracao/*` redireciona para `/`), botão `"Testar sem login"` em `/login`, estratégia anti-duplicação de rotas/componentes entre `/` e `/demonstracao/*`, isolamento entre transporte em memória efêmera (`F5` zera) e sessão/cache real (`AUREUS_SESSION` / `QueryClient`), carga inicial relativa ao mês corrente e casos dourados de paridade matemática contra `aureus-backend-api` serão decididos no passo de arquitetura do Bloco 3.
- **Épico 11 — Landing Page (`FR61`), detalhes de implementação:** nomes exatos de componentes de código, curvas/valores numéricos de transformação `--p`, arte do `og-image.png` e casos específicos de teste Vitest ficam na especificação e histórias do Épico 11, respeitando `AD-12`–`AD-15` e `DESIGN.md`/`EXPERIENCE.md` da landing.
- **Épico 11 — pontos entregues a outros épicos:** job CI da landing (com `paths-filter` e status conclusivo na `main`) e extensão de `aureus-scripts/run-security-audit.sh` para auditar `aureus-landing-page/` e propagar falha de `npm audit` com auditoria backend habilitada fecham no Épico 12 (`Story 12.1`–`12.2`); criação do projeto Vercel da landing (runtime `Node 24.x`, auto-deploy nativo desabilitado/filtrado), DNS `.com`/`.com.br`, verificação `curl -I` em `/` e subpath+query e cabeçalhos de segurança/cache em `vercel.json` ficam no Épico 13 (`Story 13.3`).
- **Épico 11 — revisitar se virar requisito:** pré-renderização (SSG) do corpo HTML caso indexação textual completa da página passe a ser exigida (hoje apenas os metadados em `index.html` são estáticos) e atualização de `aureus-docs/por-que-o-projeto-e-assim.md` com `aureus-landing-page/` e `AD-16`.
- **Épico 12 — CI Quality Gates (`FR62`):** jobs paralelos no GitHub Actions com Node 24 LTS, exceção `!.github/workflows/**` no `.gitignore` raiz (pré-requisito da Story 12.1), cache Maven/npm, Testcontainers (`./mvnw verify`), lint/Vitest/build do frontend e da landing, Playwright no `docker-compose.e2e.yml`, integração com exit code confiável de `aureus-scripts/run-security-audit.sh` e regras de branch protection / status checks obrigatórios na `main` serão fechados no passo do Bloco 5.
- **Épico 13 — CD e Produção (`FR63`, `FR64`):** `docker-compose.prod.yml` na Hostinger KVM1 (reutilizando `aureus-backend-api/Dockerfile` via `JAVA_TOOL_OPTIONS` e limites explícitos de memória JVM/Postgres), proxy TLS na KVM1 fixando explicitamente `X-Forwarded-Host: aureus.guilhermepagio.dev` e `X-Forwarded-Proto: https` com autenticação/restrição de origem da Vercel (sem copiar `X-Forwarded-Host $http_host` do E2E nem abrir `SERVER_TOMCAT_REMOTEIP_TRUSTED_PROXIES` para IPs públicos), rewrites de produção na Vercel (`/api/*` e `/login/oauth2/code/*`), gestão de segredos e pipeline CD no GitHub Actions com validação pós-deploy em `/actuator/health` ficam reservados ao passo de arquitetura do Bloco 6.
