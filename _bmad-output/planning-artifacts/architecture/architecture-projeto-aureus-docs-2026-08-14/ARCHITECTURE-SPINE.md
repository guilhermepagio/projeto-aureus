---
name: Aureus V1
type: architecture-spine
purpose: build-substrate
altitude: feature
paradigm: Monolito Modular (Backend) + SPA Responsiva (Frontend) + Harness E2E Isolado em Mesma Origem
scope: Arquitetura do produto Aureus V1 evoluída com ambiente e suíte E2E (Épico 9)
status: final
created: "2026-08-14"
updated: "2026-12-03"
binds:
  - FR1-FR60
  - NFR1-NFR4
sources:
  - ../../roteiro-epicos-v1-finalizacao.md
  - ../../epics.md
  - .memlog.md
companions:
  - ../../ux-designs/ux-aureus-product-2026-08-14/DESIGN.md
  - ../../ux-designs/ux-aureus-product-2026-08-14/EXPERIENCE.md
  - ../../../../aureus-docs/architecture/testing.md
  - ../../../../aureus-docs/por-que-o-projeto-e-assim.md
---

# Architecture Spine — Aureus V1

## Design Paradigm

Monolito Modular em Java Spring Boot (`aureus-backend-api/`, organizado por camadas e responsabilidades `controller`, `service`, `domain`, `repository`, `security`, `idempotency`, `exception`) acoplado a uma SPA React em Vite + Tailwind CSS v4 (`aureus-frontend-web/`), estendido no Épico 9 por um harness E2E isolado (`aureus-e2e/` + `docker-compose.e2e.yml`) que replica produção localmente via gateway Nginx em mesma origem com Mock OIDC externo.

## Inherited Constraints

- **C-1:** A arquitetura atua como contrato técnico único para desenvolvedores e agentes de IA implementarem o Aureus V1.
- **C-2:** `[ADOPTED]` `application.yaml` mantém placeholders das 7 variáveis obrigatórias (`DB_URL`, `DB_USER`, `DB_PASS`, `GOOGLE_CLIENT_ID`, `GOOGLE_CLIENT_SECRET`, `JWT_SECRET`, `FRONTEND_URL`) sem fallback padrão (garantido por `ApplicationYamlContractTest`) e `spring.jpa.hibernate.ddl-auto=validate` por padrão sob controle do Flyway.
- **C-3:** `aureus-backend-api/Dockerfile` é artefato único compartilhado entre E2E (Épico 9) e produção (Épico 12), com build multi-stage em Java 21, `context: ./aureus-backend-api`, `aureus-backend-api/.dockerignore` obrigatório excluindo `.env`, `.env.*`, `target/`, `.idea/` e `.vscode/`, execução com usuário não-root, parâmetros de JVM injetados exclusivamente via `JAVA_TOOL_OPTIONS` (nunca `JAVA_OPTS` com `ENTRYPOINT` em exec-form) e healthcheck em `/actuator/health` via utilitário nativo não-JVM compatível com a imagem base escolhida (ex.: `wget` em JRE Alpine — proibido `HEALTHCHECK` executando `java` quando `JAVA_TOOL_OPTIONS` limita heap, evitando segunda JVM e OOM-kill).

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

- **Binds:** Empacotamento de `aureus-backend-api`, configuração de runtime e protocolo do Mock OIDC em `docker-compose.e2e.yml` (`FR59`, `Story 9.1`, `Story 12.1`; substitui menção a "perfil de teste dedicado" em `epics.md`).
- **Prevents:** Vazamento de dependências de mock, rotas artificiais de login ou arquivo `application-e2e.yaml` no `.jar`/imagem de produção, perda de `CurrentTenantIdentifierResolverImpl` por substituição de `application.yaml` e falha em testes de erro OAuth2 por ausência de recusa nativa no `mock-oauth2-server`.
- **Rule:** O código Java, o `.jar` e `aureus-backend-api/Dockerfile` (`C-3`) são estritamente de produção, sem perfil `e2e` empacotado, sem biblioteca de mock e sem endpoint de bypass de autenticação. O `docker-compose.e2e.yml` reutiliza essa mesma imagem e injeta exclusivamente via **variáveis de ambiente** sobre `application.yaml` (proibido `SPRING_CONFIG_LOCATION`) as 7 variáveis obrigatórias (`FRONTEND_URL` HTTP não vazia, evitando fallback silencioso para `:5173`) e o override OIDC completo: `SPRING_SECURITY_OAUTH2_CLIENT_PROVIDER_GOOGLE_ISSUER_URI` obrigatório (pois `CommonOAuth2Provider.GOOGLE` mantém `accounts.google.com` sem ele) junto a `AUTHORIZATION_URI`, `TOKEN_URI`, `JWK_SET_URI` e `USER_INFO_URI` apontando para o `mock-oidc` (`mock-oauth2-server` com `interactiveLogin: true` e página customizada `loginPagePath` versionada em `aureus-e2e/` oferecendo `username` para `sub`, JSON `claims` para `email` e ação explícita de recusa via script que redireciona usando `redirect_uri` e `state` da URL para `error=access_denied`).

### AD-9 — Topologia de Mesma Origem, Split-Horizon OIDC e Proxy Reverso no E2E

- **Binds:** Roteamento HTTP entre navegador Playwright, gateway Nginx, backend Java e Mock OIDC em `docker-compose.e2e.yml` (`FR59`, `Story 9.1`, `Story 12.2`).
- **Prevents:** Omissão de `X-XSRF-TOKEN`/`401` em `apiClient.ts`, captura da rota `/login` da SPA ou stripping de prefixo no `proxy_pass`, perda de `E2E_PORT` pelo `RemoteIpValve` do Tomcat 11 (`$server_port` interno `80` ou `envsubst` sem filtro), mismatch de cookies entre `127.0.0.1` e `localhost`, rejeição de `id_token` pelo `OidcIdTokenValidator`, e falha de `healthcheck` assumindo `curl` no backend ou `mock-oidc`.
- **Rule:** Um gateway `nginx:1.30-alpine` exclusivo do E2E serve a SPA estática compilada (`dist/`, fallback SPA incluindo `/login` para `index.html`) e encaminha `/api/**` e `/login/oauth2/code/**` para `backend:8080` **sem barra final no `proxy_pass`** (preservando prefixos e cookies `JSESSIONID`, `AUREUS_SESSION` e `XSRF-TOKEN`). Uma única variável compartilhada `E2E_PORT` (mesmo padrão default idêntico em `docker-compose.e2e.yml` e `aureus-e2e/playwright.config.ts`) define a origem literal `http://localhost:<E2E_PORT>` (nunca `127.0.0.1`) usada em `FRONTEND_URL` e `baseURL`, e propaga para o `X-Forwarded-Port` do Nginx via template `/etc/nginx/templates/default.conf.template` com `NGINX_ENVSUBST_FILTER` restrito à variável de porta (ou listener na própria porta) junto de `Host $http_host`, `X-Forwarded-Proto $scheme`, `X-Forwarded-Host $http_host` e `FORWARD_HEADERS_STRATEGY=native` em HTTP (`Secure` desabilitado em `AUREUS_SESSION`). Para o split-horizon OIDC, o backend consome `ISSUER_URI`, `TOKEN_URI`, `JWK_SET_URI` e `USER_INFO_URI` via `http://mock-oidc:8080/default` (mantendo `Host` e `iss` iguais a `ISSUER_URI`), enquanto `AUTHORIZATION_URI` aponta direto para `http://localhost:<OIDC_PORT>/default/authorize` no host (sem subpath `/oidc/` nem `host.docker.internal`). O `docker-compose.e2e.yml` exige `healthcheck` sem assumir `curl` (compatível com a imagem `mock-oauth2-server` em `GET /isalive`, ex.: `wget`) e `depends_on: condition: service_healthy` em `postgres` e `mock-oidc` antes da subida do backend.

### AD-10 — Pacote Isolado `aureus-e2e/`, Build Autocontido e Execução no Host/Runner

- **Binds:** Localização do projeto Playwright, contexto de build de `dist/` no gateway E2E, artefatos de execução e separação dos scripts rápidos (`FR59`, `FR60`, `Stories 9.1–9.3`, `Story 11.2`).
- **Prevents:** Contaminação da validação rápida (`aureus-scripts/run-unit-tests.sh` e hook `pre-push`) ou de `aureus-frontend-web` com binários Playwright, falhas de build por `COPY ../aureus-frontend-web` fora de contexto, vazamento de `.env`/`node_modules` do host para o container E2E e `dist/` ausente no CI ou obsoleto localmente.
- **Rule:** Os testes Playwright, `playwright.config.ts`, `package.json` e a configuração/Dockerfile/template OIDC do ambiente E2E vivem isolados em `aureus-e2e/` na raiz (convenção `aureus-*`), fora de `aureus-frontend-web/` e excluídos de `run-unit-tests.sh`; `docker-compose.e2e.yml` reside na raiz orquestrando `aureus-backend-api/`, `aureus-frontend-web/` e `aureus-e2e/`. O container Nginx E2E compila `aureus-frontend-web/` via build multi-stage autocontido (Node 24 + `npm ci` + `npm run build` com `context: .` pareado a `aureus-e2e/nginx/Dockerfile.dockerignore`, ou `additional_contexts` apontando para `./aureus-frontend-web` com `.dockerignore` próprio), proibindo cópia ou bind-mount de `node_modules/`, `dist/` ou `.env*` do host. Os navegadores Playwright (desktop e mobile abaixo do breakpoint `md`, atualmente `769px` em `index.css` — validado com viewports inequívocos `>= 1024px` vs `<= 430px`) executam no host local ou runner GitHub Actions (Node 24 LTS) contra `http://localhost:<E2E_PORT>`, gravando relatórios/traces em diretórios gitignorados dentro de `aureus-e2e/`.

### AD-11 — Isolamento Determinístico Multi-Tenant por Cenário e Retry no E2E

- **Binds:** Gestão de usuários, estado limpo de sessão/CSRF e paralelismo na suíte Playwright (`FR59`, `FR60`, `Story 9.1`).
- **Prevents:** Condições de corrida por `TRUNCATE` global, contaminação entre testes sequenciais do mesmo worker (`RequiresDependencies` ou `Logout`), colisão em reexecuções sobre banco persistente, backdoors de limpeza e `403`/`400` em fixtures HTTP diretas.
- **Rule:** O isolamento E2E é estritamente **por cenário e por tentativa (`retry`)**, nunca compartilhando `storageState` entre testes que criam dados, testam `Logout` ou exigem usuário sem dependências. Cada teste inicia um `BrowserContext` limpo e autentica no Mock OIDC usando `(sub, email)` únicos com identificador exclusivo por execução, cenário e tentativa, provisionando um usuário inédito via `OAuth2LoginSuccessHandler` isolado por `usuario_id` (zero-leakage alinhado ao padrão de `MultiTenancyIT`). Fluxos ou fixtures que realizam mutações HTTP diretas após login fora do `apiClient.ts` (ex.: `APIRequestContext`) devem aguardar/executar `GET /api/v1/auth/me` para emitir o cookie `XSRF-TOKEN`, extrair seu valor para o cabeçalho `X-XSRF-TOKEN` e enviar `Idempotency-Key` UUID nos 6 `POST`s de domínio.

## Consistency Conventions

| Concern | Convention |
| --- | --- |
| Nomenclatura de pacotes na raiz | Prefixo `aureus-*` (`aureus-backend-api/`, `aureus-frontend-web/`, `aureus-e2e/`, `aureus-docs/`, `aureus-scripts/`) |
| Formatos e contratos HTTP | JSON em `/api/v1/**`; erros padronizados via `GlobalExceptionHandler` (`ApiErrorResponse`); UUID obrigatório em `Idempotency-Key` nos 6 `POST`s de negócio |
| Segurança e cabeçalhos | `AUREUS_SESSION` (`HttpOnly`, `SameSite=Lax`) + CSRF `XSRF-TOKEN` / `X-XSRF-TOKEN`; `FORWARD_HEADERS_STRATEGY=native` com preservação de `Host` e `X-Forwarded-Port` |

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
| Produção (alvo Épico 12) | Vercel (App `.dev` `dist/` + rewrites `/api/*` e `/login/oauth2/code/*`; Landing `.com` → `.com.br`) | Hostinger KVM1 (`aureus-backend-api/Dockerfile` + `docker-compose.prod.yml` + proxy TLS) | Google OAuth2 oficial | `AD-1`, `AD-7`, `C-3` + detalhamento diferido para Épico 12 |

### Árvore Mínima na Raiz

```text
projeto-aureus/
  docker-compose.e2e.yml      # Orquestrador E2E na raiz (planejado — Épico 9)
  aureus-backend-api/         # Monolito modular Spring Boot + Dockerfile e .dockerignore (planejados — Épico 9)
  aureus-frontend-web/        # SPA React + Vite + Tailwind v4
  aureus-e2e/                 # Suíte Playwright, Dockerfile/template Nginx E2E, loginPagePath Mock OIDC e artefatos locais gitignorados (planejado — Épico 9)
  aureus-docs/                # Documentação humana e arquitetura de testes
  aureus-scripts/             # Validação rápida local (run-unit-tests.sh) e auditoria (run-security-audit.sh)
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

## Deferred

- **Estratégia detalhada de suíte, viewports e fixtures Playwright (Épico 9, passos 2–3):** seleção exata de viewports (ex.: `1280x800` desktop e `360x800`/`390x844` mobile), Page Objects/fixtures de login no formulário `loginPagePath` do Mock OIDC, matriz de cenários e política de traces/retries pertencem ao `bmad-testarch-test-design` (com eventual complemento `bmad-testarch-framework`) e ao `bmad-spec` do Épico 9.
- **Parametrização numérica de portas e comandos locais (Story 9.1):** valores numéricos default de `E2E_PORT` (ex.: `8088`) e `OIDC_PORT`, script npm em `aureus-e2e/package.json` e política de limpeza local ficam na especificação/implementação da Story 9.1, respeitando o contrato único `AD-8`–`AD-10`.
- **Atualização da documentação humana de racional (fechamento do Épico 9):** tarefa obrigatória registrada no roteiro/spec/build do Épico 9 para documentar o racional das decisões E2E e a pirâmide de testes de 4 camadas em `aureus-docs/architecture/testing.md` e `aureus-docs/por-que-o-projeto-e-assim.md` após fechamento da suíte.
- **Épico 10 — Landing Page (`FR61`):** estrutura de `aureus-landing-web/`, metadados SEO/Open Graph e redirecionamento `.com` para `.com.br` serão decididos no passo de arquitetura do Bloco 3.
- **Épico 11 — CI Quality Gates (`FR62`):** jobs paralelos no GitHub Actions com Node 24 LTS, exceção `!.github/workflows/**` no `.gitignore` raiz (pré-requisito da Story 11.1), cache Maven/npm, Testcontainers (`./mvnw verify`), lint/Vitest/build do frontend, Playwright no `docker-compose.e2e.yml`, integração com exit code confiável de `aureus-scripts/run-security-audit.sh` e regras de branch protection / status checks obrigatórios na `main` serão fechados no passo do Bloco 4.
- **Épico 12 — CD e Produção (`FR63`, `FR64`):** `docker-compose.prod.yml` na Hostinger KVM1 (reutilizando `aureus-backend-api/Dockerfile` via `JAVA_TOOL_OPTIONS` e limites explícitos de memória JVM/Postgres), proxy TLS na KVM1 fixando explicitamente `X-Forwarded-Host: aureus.guilhermepagio.dev` e `X-Forwarded-Proto: https` com autenticação/restrição de origem da Vercel (sem copiar `X-Forwarded-Host $http_host` do E2E nem abrir `SERVER_TOMCAT_REMOTEIP_TRUSTED_PROXIES` para IPs públicos), rewrites de produção na Vercel (`/api/*` e `/login/oauth2/code/*`), gestão de segredos e pipeline CD no GitHub Actions com validação pós-deploy em `/actuator/health` ficam reservados ao passo de arquitetura do Bloco 5.
