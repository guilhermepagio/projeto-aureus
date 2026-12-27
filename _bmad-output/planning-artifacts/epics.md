---
stepsCompleted: ["step-01-validate-prerequisites", "step-02-design-epics", "step-03-create-stories"]
inputDocuments:
  - "prds/prd-projeto-aureus-docs-2026-08-02/prd.md"
  - "architecture/architecture-projeto-aureus-docs-2026-08-14/ARCHITECTURE-SPINE.md"
  - "ux-designs/ux-aureus-product-2026-08-14/DESIGN.md"
  - "ux-designs/ux-aureus-product-2026-08-14/EXPERIENCE.md"
---

# Aureus - Epic Breakdown

## Overview

Este documento apresenta a decomposição completa de requisitos do PRD, UX Design e Arquitetura do Aureus em Épicos e Histórias de Usuário implementáveis, refinado com base em revisões adversariais, tratamento de casos de borda e critérios de integridade técnica.

> **Estado de prontidão (2026-12-27):** os Épicos 1 a 7 estão concluídos (`done` no `sprint-status.yaml`). **Regra de execução (decisão de 2026-12-07; atualizada em 2026-12-25):** planejar 100% dos Épicos 8 a 13 primeiro (incluindo geração do `AGENTS.md` via `bmad-project-context` no fechamento da Fase 1) — **nenhum deles será iniciado em `bmad-build` antes que todos os 6 estejam especificados e registrados no `sprint-status.yaml` e o `AGENTS.md` esteja gerado**. Situação atual: os Épicos 8, 9, 10, 11 e 12 concluíram planejamento (`_bmad-output/specs/spec-epico-8/`, `_bmad-output/specs/spec-epico-9/`, `_bmad-output/specs/spec-epico-10/`, `_bmad-output/specs/spec-epico-11/`, `_bmad-output/specs/spec-epico-12/` + `sprint-status.yaml`); o Épico 13 concluiu arquitetura (`AD-28`–`AD-33` em `ARCHITECTURE-SPINE.md`) e especificação (`_bmad-output/specs/spec-epico-13/`), estando pronto para `bmad-sprint-planning` (restam registrar o Épico 13 em `sprint-status.yaml` e gerar o `AGENTS.md` para encerrar a Fase 1 antes de qualquer `bmad-build`). A fila passo a passo em duas fases (Fase 1 na ordem `8 → 9 → 10 → 11 → 12 → 13 → AGENTS.md` e Fase 2 bloqueada até o fim da Fase 1) está registrada em [`roteiro-epicos-v1-finalizacao.md`](./roteiro-epicos-v1-finalizacao.md).

## Requirements Inventory

### Functional Requirements

FR1: Criar Conta informando Descrição e Observações.
FR2: Visualizar todas as Contas em formato de lista.
FR3: Editar Descrição e Observações de uma Conta existente.
FR4: Excluir Conta existente (bloqueado se tiver movimentações vinculadas).
FR5: Criar Categoria macro informando Descrição e Observações.
FR6: Visualizar Categorias macro em formato de lista.
FR7: Editar Descrição e Observações de Categoria existente.
FR8: Excluir Categoria existente (bloqueado se tiver movimentações vinculadas).
FR9: Criar Despesa Variável (com campos parcelamento calculados e opcionais).
FR10: Visualizar Despesas Variáveis em lista.
FR11: Editar Despesa Variável existente com recálculo automático.
FR12: Excluir Despesa Variável existente.
FR13: Criar Despesa Fixa (valor projetado para 24 meses).
FR14: Visualizar Despesas Fixas em lista.
FR15: Editar Despesa Fixa projetando novo valor.
FR16: Excluir Despesa Fixa.
FR17: Criar Receita Variável (com campos parcelamento calculados).
FR18: Visualizar Receitas Variáveis em lista.
FR19: Editar Receita Variável com recálculo automático.
FR20: Excluir Receita Variável.
FR21: Criar Receita Fixa (valor projetado para 24 meses).
FR22: Visualizar Receitas Fixas em lista.
FR23: Editar Receita Fixa projetando novo valor.
FR24: Excluir Receita Fixa.
FR25: Selecionar mês inicial da grade de Consolidação (manual ou botão Mês Atual).
FR26: Bloco Receitas por Conta exibe totais de receitas mensais por conta.
FR27: Bloco Despesas por Conta exibe totais de despesas mensais por conta.
FR28: Bloco Categorias (R$) exibe totais absolutos de despesas por categoria.
FR29: Bloco Categorias (%) exibe percentual de cada categoria sobre o total gasto no mês.
FR30: Bloco Resumo Geral exibe Total Gasto no Mês, Sobra do Mês e Sobra Retroativa Acumulada.
FR31: Impedir cadastro de Movimentação se Contas ou Categorias não estiverem cadastradas.
FR32: Barra de Navegação no topo com 5 abas em ordem fixa.
FR33: Aceitar Nº Parcelas = 1 (à vista) onde Valor Total = Valor Parcela.
FR34: Entrar com Google usando OAuth 2.0 (OpenID Connect).
FR35: Criar conta local na primeira entrada ou reconhecer conta existente via Identidade Externa.
FR36: Isolar dados por Usuário para que só acesse seus próprios registros.
FR37: Encerrar sessão pelo comando "Sair".
FR38: Testes de Integração e Isolamento Multi-Tenancy no Backend (MockMvc + Testcontainers PostgreSQL).
FR39: Testes Unitários de Domínio e Cálculos Financeiros no Backend (JUnit 5 + Mockito).
FR40: Testes de Componentes e Fluxos Críticos no Frontend (Vitest + React Testing Library).
~~FR41: Testes End-to-End Cirúrgicos (Playwright - Smoke/Auth e Golden Path Consolidação).~~ *(Substituído por `FR59` e `FR60` no Epic 9, conforme `ARCHITECTURE-SPINE.md`.)*
FR42: Infraestrutura de Testes e Validação Contínua Local / CI Gate.

### NonFunctional Requirements

NFR1: A aplicação deve rodar localmente com backend construído em Java Spring Boot e banco de dados PostgreSQL rodando via Docker.
NFR2: O sistema deve isolar dados por usuário (Multi-Tenancy lógico).
NFR3: A sincronização de estado (mês selecionado) deve persistir entre as diferentes abas.
NFR4: Respostas rápidas e assíncronas do frontend para o backend, sem full-page reloads durante a navegação em abas.

### Additional Requirements

*(Sincronizado com [`ARCHITECTURE-SPINE.md`](./architecture/architecture-projeto-aureus-docs-2026-08-14/ARCHITECTURE-SPINE.md) em `2026-12-27`.)*

- `[C-2]` `application.yaml` mantém placeholders obrigatórios sem valores padrão de fallback (`ApplicationYamlContractTest`) e `ddl-auto=validate` por padrão sob Flyway.
- `[C-3]` `aureus-backend-api/Dockerfile` é artefato único compartilhado entre E2E (Épico 9) e produção (Épico 13), com build multi-stage em Java 21, `context: ./aureus-backend-api`, `.dockerignore` obrigatório (`.env*`, `target/`), usuário não-root, `JAVA_TOOL_OPTIONS` (nunca `JAVA_OPTS`) e healthcheck nativo não-JVM em `/actuator/health`.
- `[AD-1]` A comunicação Frontend-Backend é estritamente via REST API (JSON sobre HTTP) com prefixo `/api/v1` para negócio e sessão, mantendo `/api/oauth2/authorization/**`, `/login/oauth2/code/**`, `/actuator/health` e `/error` fora de `/v1`.
- `[AD-2]` O Backend segue Monolito Modular em único `.jar`, separado por responsabilidades (`domain`, `repository`, `service`, `controller`, `security`, `idempotency`, `exception`).
- `[AD-3]` Isolamento lógico obrigatório por `usuario_id` (`@TenantId` nas 6 entidades de domínio, validação cruzada de titularidade e filtro explícito `WHERE usuario_id = :usuarioId` em SQL nativo/JDBC).
- `[AD-4]` Todas as alterações de schema do banco usam scripts SQL versionados no Flyway (`V1__init.sql` e subsequentes).
- `[AD-5]` O Frontend gerencia estado global transversal (`authStore` e `monthStore`, com ação `reset(baseMonth?)` dinâmica no Épico 10) exclusivamente com Zustand, proibindo novo store Zustand para os dados do Modo Demonstração (`AD-18`, `AD-19`).
- `[AD-6]` O Frontend utiliza TanStack Query (`QueryClient` + `ErrorBoundary`/`QueryErrorResetBoundary`) sem retry automático em `POST` preservando `Idempotency-Key`; no modo autenticado, toda chamada HTTP de dados passa exclusivamente por `apiClient` via `httpDataClient` (`same-origin`, `X-XSRF-TOKEN`, `401` global), enquanto `/demonstracao/*` consome `demoDataClient` em memória sobre `QueryClient` isolado com zero chamadas HTTP (`AD-18`).
- `[AD-7]` O JWT stateless trafega exclusivamente no cookie `AUREUS_SESSION` (`HttpOnly`, `Path=/`, `SameSite=Lax`, `Secure` condicionado a HTTPS via `request.isSecure()`), pareado a CSRF double-submit (`XSRF-TOKEN` / `X-XSRF-TOKEN`) emitido após `CsrfCookieFilter` (ex.: `GET /api/v1/auth/me`) e `JSESSIONID` temporário durante o handshake OAuth2.
- `[AD-8]` O backend não contém dependência de mock, rota de atalho ou arquivo `application-e2e.yaml`; `docker-compose.e2e.yml` sobe `aureus-backend-api/Dockerfile` inalterado injetando apenas variáveis de ambiente (proibido `SPRING_CONFIG_LOCATION`, obrigatório `_ISSUER_URI`) para o `mock-oidc` (`mock-oauth2-server` com `interactiveLogin: true` e `loginPagePath` customizado em `aureus-e2e/`).
- `[AD-9]` Gateway `nginx:1.30-alpine` E2E serve `dist/` (fallback SPA cobrindo `/login` e `/demonstracao/*`) e encaminha `/api/**` e `/login/oauth2/code/**` (sem trailing slash) na mesma origem literal `http://localhost:<E2E_PORT>` com `X-Forwarded-Port` alinhado, `FORWARD_HEADERS_STRATEGY=native`, `service_healthy` pré-boot em `postgres`/`mock-oidc` (sem assumir `curl`) e no próprio gateway Nginx (`depends_on: backend: service_healthy` + healthcheck sem `curl`), além de split-horizon OIDC (`ISSUER_URI`/`TOKEN_URI`/`JWK_SET_URI`/`USER_INFO_URI` internos vs `AUTHORIZATION_URI` na porta do host).
- `[AD-10]` Suíte Playwright e configs exclusivos de E2E ficam isolados em `aureus-e2e/` (fora de `aureus-frontend-web/` e `run-unit-tests.sh`), com build multi-stage autocontido de `dist/` no gateway Nginx, execução dos navegadores no host/runner do CI (Node 24 LTS) e script canônico `test:ci` em `aureus-e2e/package.json` estritamente Compose-free para o PR Gate (`AD-25`).
- `[AD-11]` Isolamento multi-tenant no E2E estritamente por cenário e `retry` (`BrowserContext` limpo com `sub` e `email` únicos, sem `TRUNCATE` global nem `storageState` compartilhado; fixtures `APIRequestContext` obtêm `XSRF-TOKEN` via `GET /api/v1/auth/me`, enviam `X-XSRF-TOKEN` e `Idempotency-Key` UUID).
- `[AD-12]`–`[AD-16]` Landing Page estática autônoma em `aureus-landing-page/` (`create-vite` + Tailwind v4, página única rolável em `/` com índice lateral scroll-spy e coreografia 3D via `--p`, SEO estático, redirect `308` `.com` → `.com.br` em `vercel.json`, inclusão em `run-unit-tests.sh` com flags `--skip-*`, CI/CD desacoplados) e versionamento SemVer independente por pacote com contrato `/api/v1`.
- `[AD-17]` Simulador sem login `/demonstracao/*` compartilha as mesmas 7 páginas, `AppShell`, `Header`, `Navigation` (ordem fixa `FR32`), `RequiresDependencies` e 8 hooks sem duplicar UI, guiado por tabela canônica de rotas + `AppModeContext` (default `'auth'`), rota layout aninhada `<Outlet />`, `isDemoPath` por fronteira de segmento, retorno automático prefix-safe em `onCreateSuccess` de Contas/Categorias (`resolveSafeReturnPath`), fallback `404` por prefixo, `<Toaster>` reposicionado na base (`DESIGN.md`) e atualizador de `<title>` no nível do roteador.
- `[AD-18]` Isolamento estrito de sessão, cache e transporte na mesma origem `.dev`: `DemoRouteGuard` aguarda `GET /api/v1/auth/me` em skeleton neutro, redireciona `AUREUS_SESSION` válida imediatamente para `/` (inclusive em `404` demo, sem alterar `monthStore`) e libera `DemoScope` quando anônimo ou em erro de rede (sem nunca marcar `isAuthenticated = true`); os 8 hooks consomem `DataClient` assíncrono via Context síncrono (`httpDataClient` default vs `demoDataClient` em memória sem `fetch`/`apiClient`/`Idempotency-Key`), `DemoScope` isola seu próprio `QueryClient` (`retry: false`) e `ErrorBoundary`, `useUpdateConta`/`useUpdateCategoria` invalidam também as 4 chaves de movimentações, o handler `401` ignora apenas `isDemoPath(pathnameRef)` e qualquer saída sem `F5` descarta estado efêmero + `monthStore.reset()`.
- `[AD-19]` Motor em memória efêmera normalizado por `contaId`/`categoriaId` (zero `localStorage`, `sessionStorage`, `IndexedDB`, `caches` ou `document.cookie`), `F5` preservando a rota `/demonstracao/*` sem `beforeunload`, `DemoRestoreModal` reiniciando via `resetQueries()` (proibido `queryClient.clear()` no TanStack Query v5) sem desmontar `DemoBanner` e redirecionando `404` → `/demonstracao/consolidacao`, validações alinhadas aos DTOs (`400` vs `404` em FK inexistente) + `ON DELETE RESTRICT` verificando vínculos nas 4 coleções com a mesma mensagem literal `400` de `GlobalExceptionHandler` mantendo `aureus-backend-api/` intocado, e preservação intencional de `dataInicio` em `PUT` de fixas da carga inicial.
- `[AD-20]` Aritmética em centavos inteiros + `BigInt` `HALF_UP` exato (normalizando `-0 → 0`) e helpers inteiros `(year, month)` sem `new Date(iso)`/`setMonth`; carga inicial determinística `createDemoSeed(M0)` (3 contas com `"Reserva"` livre, 4 categorias sugeridas da landing, fixas desde `M-2` com `saldoHistoricoPreGrade > 0`, receita variável `M0`–`M+1`, à vista `1x`, parcelada curta quitando em `M+3`/`M+4` e parcelada longa `10x`–`12x` com observação `> 2` linhas) e 5 *golden cases* obrigatórios (`GC-1`–`GC-5`) de paridade contra `aureus-backend-api`.
- `[AD-21]` Verificação automatizada sem duplicação: Vitest em `aureus-frontend-web/` (spies em `fetch`/`apiClient`/`Storage.prototype`/`document.cookie` setter + Oxlint `no-restricted-globals`/`no-restricted-properties` em `src/demo/**` + `GC-1`–`GC-5` + ciclo de sessão/cache/saída/restauração) e 2–3 cenários Playwright cirúrgicos em `aureus-e2e/` (anotados com `skipNetworkMonitoring` + listener passivo permitindo só `GET /api/v1/auth/me` `401`, preservando `AD-8`–`AD-11` e alinhados ao PR Gate).
- `[AD-22]` Topologia de CI PR Gate: `.gitignore` substitui `.github/` por `.github/*` + `!.github/workflows/`; workflow único `.github/workflows/ci-pr-gate.yml` em `pull_request` para `main` sem `paths:` no gatilho, `permissions` mínimas (`contents: read` no topo; `pull-requests: read` restrito ao job `changes`), `concurrency` por PR (`cancel-in-progress: true`), `dorny/paths-filter@v4` REST-only (sem checkout/`base:`/`list-files`) emitindo 5 flags (`backend`, `frontend`, `landing`, `e2e` excluindo landing, `security` restrito aos 3 pacotes entregáveis + `run-security-audit.sh` + `.github/workflows/**`, mantendo `planning/*`/docs-only todos `false`), execução em 2 ondas (Onda 1 paralela; Onda 2 `e2e-playwright` com `needs: [changes, backend-unit, frontend-web]` e `if` seguro contra skip) e agregador conclusivo `ci-gate` (`name: CI Gate`, `if: always()` proibindo `&& !cancelled()`, com prova anti-burla de skip), evoluído incrementalmente entre Story 12.1 (Onda 1 + `ci-gate` inicial + `ci-cache-warm.yml`) e Story 12.2 (Onda 2 + wiring final + Ruleset).
- `[AD-23]` Padronização CI: runner `ubuntu-24.04` fixado (proibido `ubuntu-latest`), `timeout-minutes` por step cuja soma acumulada fique 3–5 min abaixo do limite do job (preservando `if: failure()`), `retention-days` limitado + `if-no-files-found: ignore`/`warn` em todo `upload-artifact@v7`, Actions Node 24 (`checkout@v7`, `setup-java@v6` Temurin 21, `setup-node@v7` Node 24, `cache@v6` `/restore`+`/save`, `upload-artifact@v7`, `dorny/paths-filter@v4`), caches segregados (Maven por job via `actions/cache@v6` sem `cache: 'maven'` embutido; npm por pacote + `npm ci`; `setup-node@v7` sem `cache: 'npm'` no `security-audit`; Playwright `restore`/`save` sob chave literal `playwright-<runner.os>-<ver>` + `install-deps` sempre; OWASP NVD fora de `~/.m2` em `~/.cache/owasp-dependency-check-data` com chave diária UTC + `restore-keys` por versão salvo apenas quando `dependency-check-report.json` existir) e workflow read-only `.github/workflows/ci-cache-warm.yml` aquecendo `refs/heads/main` (Maven `base`, npm por pacote, Playwright na Story 12.2 e NVD diário via `-Psecurity-audit` `update-only`).
- `[AD-24]` Validação paralela da Onda 1 usando comandos nativos sem acionar `run-unit-tests.sh`: `backend-unit` (`./mvnw -B test`), `backend-it` (`./mvnw -B verify -Pintegration-test -Dtest='!*' -Dsurefire.failIfNoSpecifiedTests=false` sobre Docker do runner, publicando relatórios Surefire/Failsafe em falha), `frontend-web` (`npm ci`, `lint`, `test`, `build`) e `landing-page` (`npm ci`, `lint`, `test`, `build` autônomo).
- `[AD-25]` Job Onda 2 `e2e-playwright` (`E2E_PORT=18088`, `OIDC_PORT=18089`) subindo `docker compose -f docker-compose.e2e.yml up -d --build --wait --wait-timeout <N>` (com healthcheck no Nginx — `AD-9`), executando `npm run test:ci` Compose-free (`AD-10`) no recorte PR Gate selado (`Desktop Chromium 1280x800` + `Mobile WebKit 390x844`: `P0`+`P1`+`9.2-PERF-001`+`viewport-fit=cover`/`100dvh`+smokes demo `10.1-E2E-001`, `10.1-E2E-002`, `10.2-E2E-001`), HTML `open: 'never'` em `playwright-report/` + JUnit em `test-results/results.xml`, capturando `docker-compose.log` + relatórios em falha antes de `down -v` (`if: always()`).
- `[AD-26]` Migração de `aureus-backend-api/pom.xml` para `<nvdApiKeyEnvironmentVariable>NVD_API_KEY</nvdApiKeyEnvironmentVariable>` (`GHSA-qqhq-8r2c-c3f5`, mantendo `<failBuildOnCVSS>0</failBuildOnCVSS>` + supressões) e evolução de `aureus-scripts/run-security-audit.sh` (`100755`) cobrindo os 3 pacotes entregáveis (excluindo `aureus-e2e/`), acumulando falhas (`AUDIT_FAILED`), com flags exclusivas `-b`/`-f`/`-l` + aditivas `--skip-*`, `--audit-level`, `--data-dir` (`mkdir -p`), `--nvd-valid-hours`, `--ci` (rejeitando `--skip-update` com `--ci`, fail-closed para diretórios/manifestos ausentes e validação fail-fast de `NVD_API_KEY` no início quando backend ativo); no CI roda auditoria completa dos 3 pacotes em todo PR de código entregável com `--ci --audit-level=high` (`npm audit` direto sobre `package-lock.json` sem `npm ci`) e publica relatórios OWASP HTML/JSON em falha.
- `[AD-27]` Proteção da `main` via GitHub Ruleset solo-dev (PR obrigatório com `required_approving_review_count: 0`, check único `CI Gate` vinculado a `integration_id: 15368` e `strict_required_status_checks_policy: true`, bloqueio de force-push/deleção, sem bypass silencioso, pressupondo repo público no Free ou Pro+) e fronteira rígida CI vs CD (workflows de Épico 12 somente leitura com no máximo `secrets.NVD_API_KEY`, zero segredos/ações de produção; CD em `push` para `main` isolado no Épico 13 sem reutilizar `CI Gate`).
- `[AD-28]` Topologia de produção na Hostinger KVM1 (`/opt/aureus` via `docker-compose.prod.yml` na raiz + `aureus-deploy/kvm1/caddy/Caddyfile` montado como diretório `./aureus-deploy/kvm1/caddy:/etc/caddy:ro` + `aureus-deploy/kvm1/.env.example`): 3 serviços (`caddy:2.11-alpine` TCP `80`/`443` com `/data` e `/config` persistentes, `backend` imagem imutável GHCR sem `build:`/`ports:` coordenando `<finalName>app</finalName>` com o `Dockerfile` de `C-3` + `JAVA_TOOL_OPTIONS` `-Xmx <= 65%` + `FORWARD_HEADERS_STRATEGY=native` + cookies `JSESSIONID` `HttpOnly; Secure; SameSite=Lax`, e `postgres:16-alpine` em rede interna sem `ports:` com `shm_size` e `max_connections >= 30`), soma `deploy.resources.limits.memory < 3 GB`, UFW `22/80/443`, `pg_dump` diário + pré-deploy, migrações Flyway expand-contract e troubleshooting via `docker compose logs` + monitor externo de uptime (sem APM na KVM1).
- `[AD-29]` Roteamento HTTPS e autenticação de origem em mesma origem `.dev`: `aureus-frontend-web/vercel.ts` (`@vercel/config` `^0.16.5` + `@vercel/routing-utils` `^6.6.6` com `"overrides": { "path-to-regexp": "6.3.0" }` para manter `AD-26` verde, incluído em `tsconfig.node.json` sem `vercel.json` paralelo) usando exclusivamente `git: { deploymentEnabled: false }` e `routes: [...]` ordenados (`headers` segurança/assets/`^/(?:index\.html)?$` `no-cache` com `continue: true` → proxies `/api/(.*)` e `/login/oauth2/code/(.*)` com `x-aureus-origin-secret: deploymentEnv('AUREUS_ORIGIN_SECRET')` expandido server-side → `{ handle: 'filesystem' }` → fallback SPA `/index.html` com `no-cache`, validado em Vitest); na KVM1 (`api.aureus.guilhermepagio.dev` DNS direto sem proxy MITM), `Caddyfile` bloqueia `/actuator*` via `handle @actuator` antes de `handle @valid_origin`, valida igualdade exata via CEL `{http.request.header.X-Aureus-Origin-Secret}` (suportando rotação dual-secret `AUREUS_ORIGIN_SECRET_PREVIOUS`), remove o segredo antes do upstream e sobrescreve literalmente `Host`/`X-Forwarded-Host: aureus.guilhermepagio.dev`, `X-Forwarded-Proto: https` e `X-Forwarded-Port: 443`, mantendo `RemoteIpValve` restrito aos `internalProxies` RFC1918 padrão e cookies host-only `Secure`.
- `[AD-30]` Projeto Vercel isolado para `aureus-landing-page/` (`Root Directory: aureus-landing-page`, Node `24.x`, zero env vars/segredos/proxy `/api`), `.com.br` primário e `.com` sem redirect conflitante no painel; `aureus-landing-page/vercel.json` preserva `redirects` `308` e `rewrites` da Story `11.2` e adiciona `"git": { "deploymentEnabled": false }` + `"headers"` (segurança em `/(.*)`, cache imutável em `/assets/(.*)` e `no-cache` em `/` e `/index.html`, mantendo Suíte S6 verde com projeção de chaves de roteamento e `continue: true`), validado por smoke `curl -I` em `.com/`, `.com/<subpath>?<query>`, `.com.br/` e `/assets/inexistente.js` (`404`).
- `[AD-31]` Três workflows de CD separados em `push` para `main` (`cd-backend.yml`, `cd-frontend-web.yml`, `cd-landing-page.yml`, `ubuntu-24.04`, Actions Node 24, `concurrency` própria com `cancel-in-progress: false`, GitHub Environment `production`, fora do Ruleset e proibidos de usar `CI Gate`): `cd-backend.yml` valida offline (`docker compose config` + `caddy validate` em 2 passagens), publica `sha-<github.sha>` no GHCR (pacote público, pulando build se `workflow_dispatch` receber `image_tag`), sincroniza via OpenSSH/`scp` com snapshot prévio dos 3 artefatos, `pg_dump` condicional pré-deploy, `--env-file .env --env-file .image.env`, `caddy reload --force` com retry, smokes autocontidos na KVM1 (`403` sem segredo, `401` com segredo local no SSH, `/actuator/health` interno `UP` e público `!= 200`), rollback atômico completo dos 3 artefatos em falha e smoke cruzado `.dev/api/v1/auth/me == 401` (pulável em `bootstrap=true`); `cd-frontend-web.yml` e `cd-landing-page.yml` executam Vercel CLI `69.10.0` da raiz do repo (`pull`/`build`/`deploy --prebuilt --prod` sem cachear `.vercel/`) com smokes HTTPS e rollback via `vercel rollback`.
- `[AD-32]` Custódia e rotação de segredos sem credenciais versionadas (`.vercel/` adicionado ao `.gitignore`, apenas `aureus-deploy/kvm1/.env.example` no Git): GitHub Environment `production` com `deployment_branch_policy` restrito à `main` (repo público Free ou Pro+), `/opt/aureus/.env` (`chmod 600`, usuário `deploy`, SSH `ed25519` sem `root`/senha), `AUREUS_ORIGIN_SECRET` write-only na Vercel (`aureus-frontend-web`), rotação zero-downtime via `AUREUS_ORIGIN_SECRET_PREVIOUS` recriando o container `caddy` (`run --rm caddy validate` + `up -d --no-deps caddy`), `ALTER USER` coordenado para `DB_PASS` e Google Cloud Console com redirect URI estrito `https://aureus.guilhermepagio.dev/login/oauth2/code/google`.
- `[AD-33]` Publicação automatizada de GitHub Releases em `.github/workflows/release.yml` sobre tags prefixadas (`backend-v*`, `web-v*`, `landing-v*`) protegidas por GitHub Tag Ruleset (`deletion`, `non_fast_forward`, `update`): valida ancestralidade na `main` (disciplina Squash/Merge commit), paridade exata tag ↔ manifesto (sem `-SNAPSHOT`), idempotência/conflito de digest, re-tagueamento imutável no GHCR (`docker buildx imagetools create` sem rebuild) e `gh release create --notes-file --latest=false` com notas filtradas exclusivamente pelo diretório do pacote sobre `PREVIOUS_TAG` ancestral em ordenação numérica SemVer.

### UX Design Requirements

UX-DR1: Implementar tokens de Cores da Marca (Deep Teal primário, Warm Amber secundário).
UX-DR2: Implementar estilo tipográfico unificado com a fonte Plus Jakarta Sans e suporte a tabular-nums.
UX-DR3: Implementar padronização de bordas arredondadas (`rounded.sm` 8px, `rounded.md` 12px, `rounded.lg` 16px e `rounded.full` 9999px em substituição ao antigo `--radius-pill`, conforme `DESIGN.md` atualizado em 2026-12-01).
UX-DR4: Criar Barra de Navegação Principal em formato Pill (Desktop).
UX-DR5: Criar Bottom Navigation fixo com 5 ícones (Mobile).
UX-DR6: ~~Criar Floating Action Button (FAB) para adição de itens.~~ *(Substituído em `DESIGN.md`/`EXPERIENCE.md` de 2026-12-01 por `Page Action Button` no cabeçalho dos 6 cadastros; FAB banido na V1).*
UX-DR7: Criar Componente Data Block Card com cabeçalhos de cores semânticas.
UX-DR8: Criar Form Input com estilos unificados para focus, hover e error.
UX-DR9: Criar Componente Modal (Desktop) e Bottom Sheet (Mobile) para exibição dos formulários com trapping de teclado.
UX-DR10: Desenvolver Componente Empty State visual (ícone esmaecido + texto secundário) para listas vazias.
UX-DR11: Adicionar componente Global Filter Toggle na header das listas (alternar entre mês atual e visão total).
UX-DR12: Criar visualização de Calculation Preview assíncrona exibida dentro dos formulários de movimentação parcelada.
UX-DR13: Adicionar Notificações em Toast para confirmar ações concluídas e erros não contornáveis.
UX-DR14: ~~Garantir capacidade de interação via Swipe para mudar o mês visualizado na Consolidação Mobile.~~ *(Substituído por decisão explícita de 2026-11-29: navegação estritamente por botões para evitar conflito com gestos nativos do navegador).*
UX-DR15: Adicionar transição com Skeleton Loaders no lugar de textos simples/spinners bloqueantes durante o fetch *(pendente no código atual — absorvido no Epic 8).*
UX-DR16: Implementar confirmação através de janela interativa explícita para prevenir perda de dados em deleções.
UX-DR17: ~~Utilizar atributos ARIA (grid, row, gridcell) obrigatórios na matriz 24-meses para Screen Readers.~~ *(Substituído em `EXPERIENCE.md` de 2026-12-01 por semântica nativa de `<table>` somente leitura — `<caption class="sr-only">`, `<th scope="col|colgroup|row">`, `<button type="button" aria-expanded aria-controls>` nos cabeçalhos recolhíveis em vez de `<tr role="button">` e separadores `aria-hidden="true"`).*
UX-DR18: Experiência Mobile (`< 768px` / `md`) com zero scroll horizontal em todas as telas: Consolidação exibindo 1 mês por vez via botões e listagens CRUD em layout de cards.
UX-DR19: Landing Page em `aureus.guilhermepagio.com.br` (`.com` redirecionando para `.com.br`) em página única rolável com índice lateral scroll-spy e CTAs para `aureus.guilhermepagio.dev` e `aureus.guilhermepagio.dev/demonstracao`.
UX-DR20: Modo Demonstração interativo sem login em `aureus.guilhermepagio.dev/demonstracao/*` (`aureus-frontend-web/`), acessível exclusivamente por usuários não autenticados (`"Testar sem login"` no `/login` e redirecionamento imediato para `/` se já autenticado), reutilizando integralmente a UI com `DemoBanner` plano no extremo topo, `DemoRestoreModal`, `Toast` reposicionado na base, menu do avatar visitante (`"Entrar com Google"` e `"Voltar ao login"`, sem `"Sair"`), descarte imediato ao sair sem `F5` e cenário inicial `M0` em memória efêmera reiniciado ao recarregar (`F5`).

### FR Coverage Map

FR34: Epic 1 - Entrar com Google usando OAuth 2.0
FR35: Epic 1 - Criar conta local ou reconhecer existente
FR36: Epic 1 - Isolar dados por Usuário
FR37: Epic 1 - Encerrar sessão
FR32: Epic 1 - Barra de Navegação no topo com 5 abas

FR1: Epic 2 - Criar Conta
FR2: Epic 2 - Visualizar Contas
FR3: Epic 2 - Editar Conta
FR4: Epic 2 - Excluir Conta
FR5: Epic 2 - Criar Categoria
FR6: Epic 2 - Visualizar Categorias
FR7: Epic 2 - Editar Categoria
FR8: Epic 2 - Excluir Categoria
FR31: Epic 2 - Impedir cadastro se faltam dependências

FR9: Epic 3 - Criar Despesa Variável
FR10: Epic 3 - Visualizar Despesas Variáveis
FR11: Epic 3 - Editar Despesa Variável
FR12: Epic 3 - Excluir Despesa Variável
FR13: Epic 3 - Criar Despesa Fixa
FR14: Epic 3 - Visualizar Despesas Fixas
FR15: Epic 3 - Editar Despesa Fixa
FR16: Epic 3 - Excluir Despesa Fixa
FR17: Epic 3 - Criar Receita Variável
FR18: Epic 3 - Visualizar Receitas Variáveis
FR19: Epic 3 - Editar Receita Variável
FR20: Epic 3 - Excluir Receita Variável
FR21: Epic 3 - Criar Receita Fixa
FR22: Epic 3 - Visualizar Receitas Fixas
FR23: Epic 3 - Editar Receita Fixa
FR24: Epic 3 - Excluir Receita Fixa
FR33: Epic 3 - Aceitar Parcela Única

FR25: Epic 4 - Selecionar mês inicial da grade
FR26: Epic 4 - Bloco Receitas por Conta
FR27: Epic 4 - Bloco Despesas por Conta
FR28: Epic 4 - Bloco Categorias (R$)
FR29: Epic 4 - Bloco Categorias (%)
FR30: Epic 4 - Bloco Resumo Geral

FR43: Epic 5 - Service Layer e DTOs (Records) no Backend
FR44: Epic 5 - Tratamento Global de Erros, Validação de Tenant e Índices
FR45: Epic 5 - Centralização de Cliente HTTP e Resiliência no Frontend
FR46: Epic 5 - Abstração e Reuso de Formulários de Movimentação (DRY)

FR39: Epic 6 - Testes Unitários de Domínio e Serviços Financeiros
FR38: Epic 6 - Testes de Integração e Isolamento Multi-Tenancy (Surefire/Failsafe)
FR40: Epic 6 - Testes de Componentes Frontend (Vitest)
FR42: Epic 6 - Infraestrutura de Validação Contínua e Documentação Canônica

FR47: Epic 7 - Hardening de Autorização, Cookies de Sessão e Matriz Residual CSRF/Multi-Tenancy
FR48: Epic 7 - Isolamento de Contexto, Correlação MDC e Logs Estruturados de Troubleshooting
FR49: Epic 7 - Tratamento de Sessão Inválida (401 em Uso) e Limpeza de Estado Privado no Logout
FR50: Epic 7 - Migração Flyway V2 (Índices de Tenant Obrigatórios e Redundâncias) e Avaliação de Índices/FKs
FR51: Epic 7 - Investigações Técnicas de Segurança e Desempenho
FR52: Epic 7 - Versionamento Direto da API de Negócio e Sessão (`/api/v1`) Preservando OAuth2
FR53: Epic 7 - Observabilidade Complementar (Cobertura de Rejeições CSRF 403 e Falha OAuth, Correlação MDC Pré-CsrfFilter e Emissão de Sucesso Operacional Pós-Commit)
FR54: Epic 7 - Idempotência nos 6 POSTs de Negócio em `/api/v1` com `Idempotency-Key` Isolada por Tenant e Ciclo de Chave no Frontend

FR55: Epic 8 - Shell, Login, Toolbars, Pickers e Modais Responsivos (`< 768px`) com Zero Scroll Horizontal
FR56: Epic 8 - Visão Mobile em Cards para as 6 Telas de CRUD (`Contas`, `Categorias`, `Despesas` e `Receitas`)
FR57: Epic 8 - Consolidação Mobile 1 Mês por Vez com Navegação por Botões (sem Swipe e sem Scroll Horizontal)
FR58: Epic 8 - Loading Skeletons Estruturais em Substituição aos Textos `"Carregando..."` (`UX-DR15`)
FR59: Epic 9 - Ambiente E2E Reproduzível com Docker Compose, Mock OIDC e Isolamento de Dados
FR60: Epic 9 - Suíte Playwright Ponta a Ponta (Desktop e Mobile) Cobrindo Fluxos Financeiros, Multi-Viewport e Zero Overflow
FR61: Epic 11 - Landing Page Estática (`aureus.guilhermepagio.com` -> `.com.br`) Apresentando Proposta e Engenharia em Página Única com Índice Lateral e Ponte para `.dev` e `/demonstracao`
FR62: Epic 12 - Quality Gates Bloqueantes em Pull Requests no GitHub Actions (Backend Unit/IT, Frontend Lint/Vitest/Build, Landing, Playwright E2E e Auditoria)
FR63: Epic 13 - Containerização de Produção (`Dockerfile` Multi-Stage + `docker-compose.prod.yml` para KVM1 com Limites de Memória e Proxy TLS)
FR64: Epic 13 - Deploy Contínuo (CD) via GitHub Actions para Vercel (Landing `.com.br` + App `.dev`) e Hostinger KVM1 (API `/api` + Postgres)
FR65: Epic 10 - Simulador Interativo Sem Login no App (`aureus.guilhermepagio.dev/demonstracao/*`) com Memória Efêmera e Acesso Exclusivo para Visitantes Não Autenticados

## Epic List

* **Epic 1: Autenticação e Navegação Segura (Auth & Shell)** — Permitir que o usuário acesse o sistema de forma segura via Google e que seus dados fiquem completamente isolados por usuário, fornecendo a casca visual e navegação principal (Pill Nav Desktop e Bottom Nav Mobile).
* **Epic 2: Configuração Financeira Básica (Contas e Categorias)** — Permitir que o usuário configure suas origens financeiras e categorias macro com integridade referencial protegida contra exclusões acidentais.
* **Epic 3: Lançamentos Financeiros (Despesas e Receitas)** — Permitir o registro, edição, listagem e exclusão de receitas e despesas (fixas e variáveis), com pré-visualização de parcelas e sincronização de filtros.
* **Epic 4: Consolidação e Projeção Mensal (Painel de 24 Meses)** — Matriz analítica de projeção de 24 meses com subtotais por conta, despesas por categoria (R$ e %), resumo mensal, saldo histórico acumulado e ~~navegação por Swipe mobile~~ *(navegação por swipe substituída por troca exclusiva via botões na Consolidação mobile no Épico 8 / `UX-DR14`)*.
* **Epic 5: Saneamento Arquitetural e Resolução de Débitos Técnicos (Hardening)** — Resolução definitiva dos débitos técnicos acumulados: Service Layer e DTOs Records no backend, `@RestControllerAdvice` global, validação de propriedade multi-tenant em relacionamentos, índices de banco, cliente HTTP centralizado no frontend e abstração compartilhada de formulários (DRY).
* **Epic 6: Testes Automatizados e Qualidade Contínua (Testing Strategy)** — Suíte robusta de testes em 3 camadas sobre a base saneada (Unitários Backend com JUnit 5/Mockito, Integração com Testcontainers e Failsafe, e Componentes Frontend com Vitest), complementada por pipeline unificado e documentação canônica.
* **Epic 7: Segurança, Desempenho e Observabilidade da Aplicação** — Fechamento dos itens ativos da triagem de segurança e desempenho, instrumentação de observabilidade e preparação técnica V1: restrição de fallback de rotas, garantias de cookie e limpeza de sessão local em 401/logout, correlação `MDC` e logs estruturados, migração Flyway V2 com índices obrigatórios de `usuario_id` em `contas` e `categorias`, investigações técnicas reproduzíveis de sessão e banco de dados, e extensão V1 em sequência (`7.6 → 7.7 → 7.8`): corte direto para `/api/v1` preservando OAuth2, observabilidade complementar (CSRF 403, falha OAuth, `MDC` pré-`CsrfFilter` e emissão de sucesso operacional apenas após commit transacional) e idempotência nos 6 `POST`s de negócio com `Idempotency-Key` e ciclo de chave no frontend.
* **Epic 8: Responsividade Mobile Completa e Loading Skeletons** — Tornar toda a V1 utilizável no celular (`< 768px`) com zero scroll horizontal: adaptação de shell/login/modais/pickers, transformação das 6 listagens CRUD em cards mobile, Consolidação exibindo 1 mês por vez via botões (preservando a grade de 24 meses em tablet/desktop) e implementação dos Loading Skeletons (`UX-DR15`).
* **Epic 9: Testes E2E com Playwright (Desktop e Mobile)** — Viabilizar validação ponta a ponta determinística em navegador real via `docker-compose.e2e.yml`, `aureus-backend-api/Dockerfile` compartilhado de produção, gateway Nginx em mesma origem, Mock OIDC externo por variáveis de ambiente e suíte isolada em `aureus-e2e/` (sem depender do Google OAuth real), cobrindo todos os fluxos críticos, cálculos, idempotência, isolamento por cenário/retry e contratos visuais/anti-overflow em desktop e mobile, além de atualizar a documentação canônica de testes e decisões em `aureus-docs/`.
* **Epic 10: Simulador Interativo Sem Login no App (`aureus.guilhermepagio.dev/demonstracao/*`)** — Disponibilizar o aplicativo completo do Aureus para experimentação sem cadastro sob o prefixo `/demonstracao/*` (acessível pelo `/login` via `"Testar sem login"` ou link direto da landing, e estritamente restrito a usuários não autenticados), operando com dados iniciais de exemplo em memória efêmera (zerados ao `F5`) e paridade matemática com o backend.
* **Epic 11: Landing Page (`aureus.guilhermepagio.com` / `.com.br`)** — Vitrine pública autônoma em `aureus-landing-page/` apresentando em página única rolável (com coreografia 3D, seção de Engenharia e índice lateral scroll-spy) a proposta do Aureus e seu rigor técnico, com redirecionamento `308` `.com` → `.com.br` e CTAs para `aureus.guilhermepagio.dev` e `aureus.guilhermepagio.dev/demonstracao`.
* **Epic 12: CI Quality Gates em Pull Requests (GitHub Actions)** — Automação de integração contínua via workflow único em duas ondas (`.github/workflows/ci-pr-gate.yml` + aquecedor read-only `ci-cache-warm.yml` em `ubuntu-24.04` / Node 24 LTS) bloqueando PRs para a `main` pelo check agregador único `CI Gate` em GitHub Ruleset (`integration_id: 15368`, solo-dev) caso falhem unitários/Testcontainers no backend, lint/Vitest/build no frontend e na landing (`dorny/paths-filter@v4` sem deadlock), recorte PR Gate Playwright (Desktop Chromium + Mobile WebKit) ou auditoria completa de segurança dos 3 pacotes entregáveis.
* **Epic 13: CD & Produção (Hostinger KVM1 + Vercel)** — Empacotamento da API (reutilizando `aureus-backend-api/Dockerfile`) e Postgres via `docker-compose.prod.yml` na Hostinger KVM1 com proxy TLS e limites de memória ajustados (`JAVA_TOOL_OPTIONS`), deploy contínuo via GitHub Actions para Vercel (Landing `.com.br` em projeto próprio + App `.dev`) e KVM1 (`/api`), mantendo rewrite explícito de `/api/*` e `/login/oauth2/code/*` preservando o host externo `aureus.guilhermepagio.dev` para cookies `HttpOnly` e OAuth2 em HTTPS.

---

## Epic 1: Autenticação e Navegação Segura (Auth & Shell)

Permitir que o usuário acesse o sistema de forma segura via Google e que seus dados fiquem completamente isolados por usuário. Fornece a casca visual unificada (shell e barra de navegação) com os tokens de design do sistema.

### Story 1.1: Esqueleto Visual e Barra de Navegação

As a Usuário,
I want visualizar a aplicação com o tema visual correto e acessar a barra de navegação principal,
So that eu possa me familiarizar com a interface e navegar facilmente entre as 5 áreas funcionais do sistema.

**Acceptance Criteria:**

**Given** que o usuário acessa o sistema via Desktop ou Mobile
**When** a interface básica é renderizada
**Then** os tokens de cores (Deep Teal, Warm Amber), tipografia (Plus Jakarta Sans, tabular-nums) e bordas arredondadas devem estar aplicados
**And** no Desktop deve haver uma "Pill Navigation" superior, e no Mobile um "Bottom Navigation" com 5 abas em ordem fixa (Consolidação, Despesas Variáveis, Despesas Fixas, Receitas Variáveis, Receitas Fixas)

### Story 1.2: Autenticação via Google (OAuth 2.0) e Tratamento de Erros

As a Usuário não autenticado,
I want entrar com minha conta do Google,
So that eu possa acessar o Aureus com segurança e sem senha manual, criando ou vinculando minha conta local.

**Acceptance Criteria:**

**Given** que o usuário não está autenticado e está na tela de login
**When** ele clica em "Entrar com Google" e autoriza o acesso
**Then** o sistema valida o token OpenID Connect emitido pelo Google
**And** cria uma conta local (se for o primeiro acesso) ou reconhece a conta existente via subject ID externo
**And** redireciona o usuário para a aba "Consolidação" de forma autenticada
**Given** que o usuário cancela a autorização no Google ou ocorre erro de comunicação
**When** o callback OAuth falha
**Then** uma notificação Toast de erro amigável é exibida e o usuário permanece na tela de login de forma segura

### Story 1.3: Proteção de Sessão e Isolamento de Dados

As a Usuário autenticado,
I want que minhas requisições sejam feitas sob uma sessão segura e isolada,
So that nenhum outro usuário do sistema possa visualizar ou modificar meus dados.

**Acceptance Criteria:**

**Given** um usuário autenticado com sucesso
**When** o backend emite o token JWT de sessão
**Then** o token deve ser armazenado exclusivamente em um Cookie seguro com flags `HttpOnly`, `SameSite=Lax` e `Secure` (em ambiente de produção)
**And** todas as consultas e comandos no backend devem filtrar e validar obrigatoriamente a posse do registro pela chave estrangeira `usuario_id`

### Story 1.4: Encerrar Sessão (Logout) e Limpeza de Estado

As a Usuário autenticado,
I want ter a opção de encerrar minha sessão através de um menu de perfil,
So that eu possa proteger meus dados ao deixar o dispositivo sem que o botão de sair ocupe espaço na navegação principal.

**Acceptance Criteria:**

**Given** que o usuário está autenticado na interface principal
**When** ele visualiza o canto superior direito da tela (no Header mobile ou no Desktop)
**Then** deve ser exibida a sua foto de perfil recebida através da conta do Google
**When** o usuário clica na sua foto de perfil
**Then** um menu dropdown (ou Bottom Sheet no Mobile) é aberto exibindo a opção de "Sair"
**Given** que o usuário clica em "Sair"
**Then** o backend invalida o Cookie de sessão e o frontend limpa todos os dados em cache (Zustand e React Query)
**And** o usuário é redirecionado para a tela de login inicial sem retenção de estado anterior

---

## Epic 2: Configuração Financeira Básica (Contas e Categorias)

Permitir que o usuário configure suas origens de dinheiro e suas categorias macro, preparando o sistema para que as movimentações possam ser cadastradas com integridade referencial.

### Story 2.1: Gestão de Contas (CRUD) com Proteção de Vínculo

As a Usuário,
I want criar, visualizar, editar e excluir minhas Contas financeiras,
So that eu possa cadastrar locais de origem ou destino (ex: Conta Corrente, Carteira, Cartão) para minhas movimentações.

**Acceptance Criteria:**

**Given** que o usuário está autenticado
**When** ele acessa o gerenciamento de Contas e preenche Descrição (obrigatório) e Observações (opcional)
**Then** ele cria a Conta e a visualiza na listagem ordenada
**And** ele pode editar a Descrição e Observações posteriormente
**Given** que o usuário solicita a exclusão de uma Conta
**When** a Conta possui movimentações ativas vinculadas
**Then** o backend rejeita a exclusão via regra `ON DELETE RESTRICT` e retorna a contagem de movimentações associadas
**And** o frontend exibe um modal explicativo informando a quantidade de lançamentos vinculados e bloqueando a remoção até que eles sejam realocados ou excluídos

### Story 2.2: Gestão de Categorias (CRUD) com Proteção de Vínculo

As a Usuário,
I want criar, visualizar, editar e excluir Categorias financeiras,
So that eu possa classificar minhas receitas e despesas de forma organizada.

**Acceptance Criteria:**

**Given** que o usuário está autenticado
**When** ele acessa o gerenciamento de Categorias e preenche Descrição e Observações
**Then** ele cria e visualiza a listagem de Categorias
**And** pode atualizar os dados a qualquer momento
**Given** uma Categoria vinculada a lançamentos financeiros
**When** o usuário tenta excluí-la
**Then** a exclusão é bloqueada com mensagem explícita e contagem de itens que utilizam a categoria

### Story 2.3: Restrição Granular de Cadastro sem Dependências

As a Usuário com conta recém-criada,
I want ser orientado sobre quais dependências (Contas ou Categorias) preciso cadastrar antes de fazer lançamentos,
So that eu não enfrente formulários com seletores vazios ou erros de validação.

**Acceptance Criteria:**

**Given** que o usuário abre o formulário de cadastro de Movimentação
**When** não há Contas cadastradas (mas existem Categorias)
**Then** o seletor de Contas exibe estado vazio e um botão/link com CTA direto para "Criar Conta"
**When** não há Categorias cadastradas (mas existem Contas)
**Then** o seletor de Categorias exibe estado vazio e um botão/link com CTA direto para "Criar Categoria"
**When** não há nem Contas nem Categorias
**Then** o formulário exibe um Empty State orientando a criação inicial de ambas as dependências

---

## Epic 3: Lançamentos Financeiros (Despesas e Receitas)

Permitir que o usuário registre, edite, visualize e exclua todos os tipos de entrada e saída financeira, com pré-visualização de cálculos e sincronização de filtros.

### Story 3.1: Lançamentos Fixos (Despesas e Receitas) com Vigência

As a Usuário,
I want registrar receitas e despesas fixas recorrentes,
So that valores mensais contínuos sejam projetados automaticamente ao longo de toda a grade.

**Acceptance Criteria:**

**Given** que existem Contas e Categorias cadastradas
**When** o usuário preenche e salva o formulário Modal/Bottom Sheet de itens Fixos informando Valor, Descrição, Conta, Categoria e Data de Início
**Then** o registro é salvo com sua competência inicial e projetado nos meses subsequentes
**And** ao editar o valor de um item fixo, a alteração define o novo valor projetado a partir da data de vigência editada
**And** o usuário pode excluir o registro fixo permanentemente com confirmação via modal

### Story 3.2: Lançamentos Variáveis e Parcelados

As a Usuário,
I want registrar compras e entradas parceladas com cálculo em tempo real,
So that o sistema projete com exatidão as parcelas sem divergências de arredondamento.

**Acceptance Criteria:**

**Given** que o usuário preenche o formulário de itens Variáveis
**When** ele informa Valor Total, Nº de Parcelas (>= 1) e Primeira Parcela (mês/ano)
**Then** o componente Calculation Preview calcula e exibe em tempo real o Valor da Parcela e a Última Parcela no formato `YearMonth`
**And** parcelamentos com duração superior a 24 meses são persistidos integralmente e projetados na grade de acordo com a janela de meses visualizada

### Story 3.3: Lançamentos Variáveis à Vista (Parcela Única) [DESCARTADA/ABSORVIDA]

> **Nota de Implementação:** Esta história foi absorvida pela **Story 3.2**. O conceito de lançamentos à vista foi implementado nativamente suportando "Nº Parcelas = 1" no mesmo fluxo.

As a Usuário,
I want informar compras ou entradas pontuais não parceladas,
So that a movimentação incida de forma isolada em um único mês da minha grade.

**Acceptance Criteria:**

**Given** que o usuário está no formulário de itens Variáveis
**When** ele define o Nº Parcelas como "1"
**Then** o sistema valida a entrada como compra à vista
**And** o Valor Total reflete instantaneamente o Valor Parcela, e a Última Parcela é preenchida com o mesmo mês da Primeira Parcela
**And** o registro é salvo afetando exclusivamente o mês selecionado

### Story 3.4: Sincronização de Visão Mensal, Invalidação de Cache e Filtro Global

As a Usuário,
I want que minhas listagens mostrem os itens do mês ativo com atualização imediata após mutações,
So that meus dados estejam sempre sincronizados entre as abas sem recarregamento de página.

**Acceptance Criteria:**

**Given** que o usuário visualiza a lista de Despesas ou Receitas
**When** o mês X está ativo no estado global (Zustand)
**Then** a lista exibe apenas as movimentações vigentes no mês X
**And** se não houver registros no mês X, um componente `EmptyState` contextualizado é renderizado
**When** o usuário clica no toggle "Filtro Global / Ver Todos", a restrição de mês é desligada e todas as transações são listadas
**Given** que uma movimentação é criada, editada ou excluída
**When** a mutação conclui com sucesso
**Then** as queries do React Query para a listagem e para o painel de Consolidação são invalidadas automaticamente, refletindo as alterações em tempo real

---

## Epic 4: Consolidação e Projeção Mensal (Painel de 24 Meses)

Dar ao usuário o poder de visualizar o impacto de suas decisões financeiras 24 meses no futuro, através de uma matriz consolidada com totais, categorias, sobras acumuladas e navegação responsiva.

### Story 4.1: Seleção de Mês, Navegação Temporal e Grid com Suporte a Gestos Mobile

As a Usuário,
I want selecionar um mês inicial e navegar em uma grade de 24 colunas com suporte a scroll e gestos mobile,
So that eu possa visualizar o horizonte financeiro com fluidez no Desktop e Mobile.

**Acceptance Criteria:**

**Given** que o usuário acessa a aba "Consolidação"
**When** a tela carrega ou o usuário seleciona um mês no Month Picker (limitado operacionalmente entre -5 anos e +5 anos)
**Then** a matriz renderiza horizontalmente 24 colunas de meses a partir do mês escolhido
**And** a primeira coluna lateral com os nomes de Contas e Categorias permanece fixa (`sticky`) durante a rolagem horizontal
**And** no Mobile, o usuário pode realizar gestos de Swipe horizontal para avançar ou recuar o mês de foco da visualização

### Story 4.2: Bloco de Consolidação por Conta (Receitas e Despesas)

As a Usuário,
I want visualizar blocos consolidados que agrupam meus ganhos e gastos por Conta,
So that eu conheça o fluxo mensal de cada uma das minhas contas cadastradas.

**Acceptance Criteria:**

**Given** a grade de 24 meses carregada
**When** os dados financeiros são processados
**Then** o "Bloco Receitas por Conta" exibe a soma de receitas fixas e variáveis mês a mês para cada Conta
**And** o "Bloco Despesas por Conta" exibe a soma de despesas fixas e variáveis mês a mês para cada Conta
**And** células de meses sem movimentação para determinada Conta exibem o valor `R$ 0,00`

### Story 4.3: Bloco Analítico de Categorias (Valores e Percentuais com Proteção Zero)

As a Usuário,
I want visualizar as despesas somadas por Categoria e sua representação percentual em relação ao total gasto,
So that eu identifique quais áreas concentram a maior fatia do meu orçamento.

**Acceptance Criteria:**

**Given** a renderização da seção de Categorias na Consolidação
**When** os cálculos por categoria são efetuados para cada mês
**Then** o "Bloco Categorias (R$)" exibe o valor total gasto por categoria
**And** o "Bloco Categorias (%)" calcula e exibe a proporção percentual `(Gasto da Categoria / Gasto Total do Mês) * 100`
**And** se o Total Gasto do mês for igual a R$ 0,00, todas as categorias exibem `0%`, prevenindo divisão por zero (`NaN`)

### Story 4.4: Bloco de Resumo Geral com Sobra Histórica Acumulada

As a Usuário,
I want visualizar a sobra líquida mensal e a sobra retroativa acumulada desde o histórico pré-grade,
So that eu saiba a real evolução patrimonial e a sustentabilidade das minhas finanças ao longo dos 24 meses.

**Acceptance Criteria:**

**Given** todos os blocos anteriores calculados
**When** as linhas de resumo da Consolidação são renderizadas
**Then** a linha "Total Gasto" exibe a somatória de todas as despesas do mês
**And** a linha "Sobra do Mês" exibe a diferença `Receitas do Mês - Despesas do Mês`
**And** o backend calcula e envia o saldo acumulado histórico anterior ao primeiro mês da grade
**And** a linha "Sobra Retroativa Acumulada" computa no primeiro mês `Saldo Histórico Pré-Grade + Sobra do Mês 1` e, para os meses subsequentes `n`, `Sobra Retroativa Mês n = Sobra Retroativa Mês n-1 + Sobra do Mês n`

---

## Epic 5: Saneamento Arquitetural e Resolução de Débitos Técnicos (Hardening)

Resolver os débitos técnicos e pendências arquiteturais acumulados ao longo dos Épicos 1 a 4, desacoplando o backend com Service Layer e DTOs Records, estabelecendo tratamento centralizado de erros, garantindo validação estrita de tenant nos relacionamentos, unificando o cliente de API no frontend e eliminando a duplicação dos formulários de movimentações.

### Story 5.1: Backend Service Layer e DTOs (Records) para Entidades Financeiras

As a Desenvolvedor / Arquiteto do Sistema,
I want criar uma Service Layer dedicada e DTOs imutáveis (Records) para todas as entidades financeiras legadas (Conta, Categoria, DespesaFixa, ReceitaFixa, DespesaVariavel, ReceitaVariavel),
So that os controllers atuem estritamente como receptadores e validadores de requisições HTTP, eliminando o acoplamento direto a Repositories e o vazamento de entidades JPA para o frontend.

**Acceptance Criteria:**

**Given** os controllers e repositories de Contas, Categorias, Despesas e Receitas
**When** a refatoração for implementada
**Then** deve assegurar:
- Criação de classes de serviço dedicadas (`ContaService`, `CategoriaService`, `DespesaFixaService`, `ReceitaFixaService`, `DespesaVariavelService`, `ReceitaVariavelService`), encapsulando todas as operações de negócio e acesso a dados
- Remoção completa de injeções diretas de `Repository` de dentro dos Controllers
- Extermínio de `@Entity` JPA nas assinaturas de métodos (parâmetros de entrada e retornos) de todos os Controllers, adotando Java Records como DTOs imutáveis de Request e Response
- Validações de entrada via Bean Validation (`@Valid`, `@NotNull`, `@Positive`, etc.) aplicadas diretamente aos Records de Request
- Todos os endpoints mantêm compatibilidade com o contrato JSON consumido pelo frontend

### Story 5.2: Tratamento Global de Erros, Validação de Tenant em Relacionamentos e Índices

As a Desenvolvedor / Mantenedor do Sistema,
I want um handler global de exceções, validação de propriedade nos relacionamentos financeiros e criação de índices no banco de dados,
So that a API retorne erros estruturados padronizados, nenhuma transação viole o isolamento multi-tenant de dados e as consultas críticas de consolidação tenham alta performance.

**Acceptance Criteria:**

**Given** o backend Spring Boot e a base de dados PostgreSQL
**When** a camada de resiliência e integridade for aplicada
**Then** deve assegurar:
- Criação de classe `@RestControllerAdvice` global interceptando:
  - `DataIntegrityViolationException` (retornando `400 Bad Request` com mensagem explicativa amigável sobre restrição de integridade ou violação de FK)
  - `MethodArgumentNotValidException` (retornando `400 Bad Request` com mapa detalhado de campos inválidos e mensagens)
  - `ResourceNotFoundException` / recursos não encontrados (retornando `404 Not Found`)
  - Erros inesperados genéricos (retornando `500 Internal Server Error` sem vazar stacktrace interna)
- Validação estrita de Multi-Tenancy em relacionamentos: ao salvar ou atualizar uma Despesa ou Receita vinculada a uma Conta e/ou Categoria, o Service deve validar se a Conta e a Categoria pertencem ao mesmo usuário autenticado, rejeitando tentativas cruzadas com `403 Forbidden` ou `404 Not Found`
- Padronização da regra de negócio para movimentações sem conta associada na Consolidação (agrupamento consistente sem divergência entre contas e categorias)
- Migração Flyway adicionando índices de banco de dados para queries de alto impacto: `google_subject_id` em `usuarios`, e `data_inicio`/`data_fim` nas tabelas de movimentações

### Story 5.3: Centralização do Cliente HTTP/API e Resiliência no Frontend

As a Desenvolvedor Frontend,
I want um cliente de API centralizado com interceptação de erros e um Error Boundary global na aplicação,
So that o código frontend elimine chamadas raw de fetch duplicadas, gerencie CSRF/headers automaticamente e impeça que erros de renderização quebrem a aplicação inteira em tela branca.

**Acceptance Criteria:**

**Given** a aplicação React e os hooks de consumo de dados
**When** a infraestrutura de comunicação for refatorada
**Then** deve assegurar:
- Criação de um módulo centralizado de cliente de API (`apiClient` / fetcher wrapper) responsável por:
  - Configuração automática de base URL, headers padrão (`Content-Type: application/json`) e credenciais de sessão
  - Extração e envio automático do cabeçalho CSRF em todas as mutações (`POST`, `PUT`, `DELETE`)
  - Interceptação de respostas de erro da API com extração do payload estruturado e suporte a timeout via `AbortSignal`
- Refatoração de todos os hooks de dados (`useContas`, `useCategorias`, `useDespesasFixas`, `useReceitasFixas`, `useDespesasVariaveis`, `useReceitasVariaveis`, `useConsolidacao`) para consumir exclusivamente o novo cliente de API centralizado
- Criação de um `ErrorBoundary` global na raiz da aplicação React com UI de fallback limpa e botão "Tentar Novamente", garantindo que falhas em componentes não desmontem toda a interface

### Story 5.4: Abstração e Unificação dos Formulários de Movimentações Financeiras (DRY)

As a Desenvolvedor Frontend,
I want componentes base reutilizáveis para formulários e modais de movimentações financeiras e acessibilidade aprimorada nos modais,
So that possamos eliminar centenas de linhas de código duplicadas entre Despesas e Receitas e garantir navegação acessível por teclado.

**Acceptance Criteria:**

**Given** as telas e modais de Despesas Fixas, Receitas Fixas, Despesas Variáveis e Receitas Variáveis
**When** a refatoração de UI for implementada
**Then** deve assegurar:
- Criação de componentes base compartilhados para formulários de movimentações (campos comuns: descrição, valor, conta, categoria, data/mês, observações), reduzindo a duplicação entre as 4 páginas
- Implementação de `Focus Trap` acessível no componente genérico `Modal` (restringindo o foco do teclado dentro do modal aberto, fechamento com ESC e restauração do foco no elemento acionador ao fechar)
- Padronização dos atributos semânticos de acessibilidade (`aria-labelledby`, `aria-describedby`, `role="dialog"`) nos modais e seletores

---

## Epic 6: Testes Automatizados e Qualidade Contínua (Testing Strategy)

Garantir a confiabilidade, robustez matemática e segurança da V1 através de uma suíte de testes em três camadas (Unitários Backend, Integração/Multitenancy Backend com Testcontainers e Componentes Frontend) sobre a arquitetura saneada, complementada por um pipeline unificado e documentação canônica.

### Story 6.1: Testes Unitários de Domínio e Serviços Financeiros (Backend)

As a Desenvolvedor / Mantenedor do Sistema,
I want uma suíte abrangente de testes unitários isolados para os Services criados no Épico 5 e para as regras matemáticas do domínio,
So that possamos garantir a precisão dos cálculos e a estabilidade das fórmulas financeiras sem depender de banco de dados ou infraestrutura externa.

**Acceptance Criteria:**

**Given** os Services de Contas, Categorias, Despesas, Receitas e Consolidação
**When** os testes unitários são executados via JUnit 5 e Mockito
**Then** devem cobrir com precisão:
- Testes unitários para todos os Services criados (`ContaService`, `CategoriaService`, `DespesaFixaService`, `ReceitaFixaService`, `DespesaVariavelService`, `ReceitaVariavelService`, `ConsolidacaoService`)
- Cálculo de Valor Total (`Valor Parcela × Nº Parcelas`) e de Última Parcela (`Primeira Parcela + (Nº Parcelas - 1) meses`)
- Regra de parcela única (`Nº Parcelas = 1`)
- Lógica analítica do `ConsolidacaoService`: agregação por Conta, agrupamento por Categoria (valores absolutos em R$ e proporções em %)
- Edge cases de cálculo: prevenção de divisão por zero (`NaN`) quando total de despesas for zero, saldos negativos e histórico acumulado pré-grade
- Todos os testes unitários (`*Test.java`) devem rodar via Maven Surefire (`mvn test`) de forma isolada em milissegundos, sem necessidade de Docker ativo

### Story 6.2: Testes de Integração REST e Isolamento Multi-Tenancy (Backend)

As a Desenvolvedor / Arquiteto do Sistema,
I want configurar a separação do ciclo de testes no Maven (Surefire vs Failsafe) e implementar testes de integração com MockMvc e Testcontainers (PostgreSQL),
So that possamos validar o ciclo de vida completo das APIs REST, segurança JWT e o isolamento multi-tenant de dados em um banco real, sem impactar a velocidade dos testes unitários diários.

**Acceptance Criteria:**

**Given** o backend Spring Boot com segurança e persistência ativas
**When** os testes de integração forem configurados e executados
**Then** devem assegurar:
- Configuração canônica no `pom.xml`: `maven-surefire-plugin` executa `*Test.java` na fase `test` (`mvn test`) e `maven-failsafe-plugin` executa `*IT.java` na fase `verify` (`mvn verify`)
- Testes de integração (`*IT.java`) utilizando MockMvc e banco de dados real via Testcontainers (PostgreSQL)
- Validação de segurança REST: rejeição `401 Unauthorized` para requisições sem token ou com JWT expirado/inválido
- Validação estrita de Multi-Tenancy: Usuário A não consegue visualizar, alterar ou excluir recursos pertencentes ao Usuário B (retornando `404 Not Found` sem vazar a existência do dado)
- Validação dos contratos REST com os novos DTOs Records e respostas estruturadas do `@RestControllerAdvice`
- Proteção de integridade referencial: rejeição de exclusão de Conta ou Categoria que possua movimentações ativas vinculadas (`400 Bad Request`)

### Story 6.3: Testes de Componentes e Fluxos Críticos no Frontend (Frontend)

As a Usuário / Desenvolvedor Frontend,
I want uma suíte de testes de componentes para os formulários refatorados, modais, seletores e tabelas da aplicação,
So that as interações do usuário, validações de interface e estados visuais funcionem perfeitamente sem regressões visuais ou de usabilidade.

**Acceptance Criteria:**

**Given** os componentes da interface do Aureus
**When** os testes forem executados via Vitest e React Testing Library (`npm test`)
**Then** devem assegurar:
- Funcionamento reativo dos formulários de movimentação: recálculo automático de Valor Total e Última Parcela à medida que o usuário digita valores e parcelas
- Abertura, fechamento (via backdrop, botão fechar e tecla ESC) e trapping de foco nos modais
- Componentes seletores personalizados: `MonthPicker` e `DatePicker`
- Alternância de visão do filtro global (mês atual vs histórico total) com reflexo imediato na exibição das listas
- Confirmação explícita de exclusão via dialog antes de disparar mutações destrutivas
- Exibição adequada de Empty States e Skeleton Loaders durante estados assíncronos

### Story 6.4: Infraestrutura de Validação Contínua Local e Documentação Canônica de Testes

As a Engenheiro de Software,
I want um script unificado de validação local e uma documentação canônica de testes no repositório,
So that qualquer desenvolvedor compreenda a arquitetura de testes, consiga rodar a suíte completa com um único comando e tenha visibilidade dos débitos e visões futuras.

**Acceptance Criteria:**

**Given** as camadas de teste implementadas no backend e frontend
**When** o script de checagem unificada for executado
**Then** deve executar ordenadamente com feedback claro:
- Backend unitário: `mvn test` (rápido, sem Docker)
- Frontend: `npm run lint`, `npm run build` e `npm test`
- Backend integração opcional: `mvn verify` (quando o desenvolvedor desejar subir Testcontainers)
**And** criação do documento canônico de testes (`docs/architecture/testing.md` ou integrado às docs oficiais) contendo:
- Estrutura das 3 camadas de teste e responsabilidades de cada uma
- Matriz qualitativa de testes (regras de negócio, segurança e UX garantidas)
- Guia de execução de comandos para desenvolvedor solo
- Registro formal do adiamento do Playwright (E2E) para pós-V1 (após a consolidação do Modo Escuro e da experiência Mobile)

---

## Epic 7: Segurança, Desempenho e Observabilidade da Aplicação

Consolidar as garantias operacionais de segurança, desempenho e observabilidade do Aureus a partir do contrato canônico `_bmad-output/specs/spec-epico-7/SPEC.md` (e sua extensão V1 a partir de `_bmad-output/implementation-artifacts/retomada-v1-pendencias-tecnicas-2026-11-14.md`): restringir o fallback de autorização à allowlist pública explícita, validar atributos de cookies e matriz residual de CSRF/vínculos cruzados, instrumentar correlação por requisição (`MDC`) e logs estruturados sem vazamento de dados sensíveis, limpar o estado privado do frontend ao detectar `401` em uso ou falha de rede no logout, garantir índices de `usuario_id` em todas as tabelas filtradas por `TenantContext` via migração Flyway V2, produzir relatórios reproduzíveis para as investigações técnicas e executar em sequência (`7.6 → 7.7 → 7.8`) as histórias técnicas de preparação da V1: corte direto de rotas de negócio e sessão para `/api/v1` (preservando OAuth2 fora de `/v1`), observabilidade complementar (cobertura de CSRF 403 e falha OAuth, `MDC` pré-`CsrfFilter` e emissão de sucesso operacional somente após commit transacional, suprindo a necessidade de auditoria da V1 sem tabela dedicada no banco) e idempotência nos 6 `POST`s de negócio com `Idempotency-Key` isolada por tenant e ciclo de chave no `frontend-web`.

### Story 7.1: Hardening de Autorização, Cookies de Sessão e Matriz Residual CSRF/Multi-Tenancy (Backend)

As a Engenheiro de Segurança / Desenvolvedor Backend,
I want restringir o fallback de autorização à allowlist pública explícita e completar as verificações de atributos de cookie OAuth/logout, CSRF em `PUT`/`DELETE` e vínculos cruzados entre tenants,
So that nenhum endpoint fora da política pública fique exposto a acesso anônimo e os contratos de sessão e integridade multi-tenant estejam integralmente comprovados por testes automatizados.

**Acceptance Criteria:**

**Given** o contrato de segurança definido em `_bmad-output/specs/spec-epico-7/SPEC.md` (`CAP-1`, `CAP-2`, `CAP-5`) e `seguranca.md` (`SEG-01` a `SEG-06`, `SEG-14` a `SEG-16`)
**When** a configuração de segurança e a suíte de testes de integração forem atualizadas
**Then** devem assegurar:
- **Escopo rastreado:** `DW-13`, `DW-14`, `DW-36`, `DW-176` | **Action items:** `nenhum`
- Inventário das rotas públicas necessárias (incluindo início/callback OAuth e política explícita para endpoints do Actuator) e substituição do fallback `anyRequest().permitAll()` em `SecurityConfig.java` pela restrição correspondente (`DW-13`)
- Preservação do fluxo OAuth legítimo, retorno `401` em `/api/auth/me` anônimo e manutenção do contrato de logout com CSRF (`SEG-01` a `SEG-03`)
- Verificação automatizada dos atributos do cookie `AUREUS_SESSION` na emissão OAuth (`HttpOnly`, `Path=/`, `SameSite=Lax`, `Secure` conforme transporte e `Max-Age` coerente com `jwt.expiration / 1000` — `DW-36`) e na expiração do logout (valor vazio, `Max-Age=0` e mesmos atributos de segurança — `DW-14`)
- Inventário da cobertura existente em `SecurityIT`, `MultiTenancyIT` e `RestContractAndIntegrityIT` e adição exclusiva dos testes residuais faltantes para `PUT`/`DELETE` sem token CSRF (`403` sem mutação) e vínculos cruzados de conta/categoria entre tenants (`403` para vínculo alheio e `404` para recurso não acessível — `DW-176`)
- Atualização obrigatória de `DW-13`, `DW-14`, `DW-36` e `DW-176` em `_bmad-output/implementation-artifacts/deferred-work.md` com data ISO, evidência e revisão antes de marcar a história como `done`

### Story 7.2: Isolamento de Contexto, Correlação MDC e Logs Estruturados de Troubleshooting (Backend)

As a Desenvolvedor / Operador do Sistema,
I want verificar o isolamento e limpeza de `TenantContext` e `SecurityContextHolder` em reutilização de threads e instrumentar correlação `MDC` (`requestId` + `tenantId`) com logs estruturados nos fluxos críticos,
So that possamos diagnosticar falhas de autenticação, erros de validação e gargalos com rastreabilidade ponta a ponta sem vazar contexto entre requisições nem expor dados financeiros ou segredos nos logs.

**Acceptance Criteria:**

**Given** o contrato definido em `_bmad-output/specs/spec-epico-7/SPEC.md` (`CAP-4 parcial`, `CAP-10`), `seguranca.md` (`SEG-10`, `SEG-11`) e `observabilidade.md` (`OBS-01` a `OBS-05`)
**When** o filtro de autenticação, o resolver de tenant, o handler global de exceções e os serviços forem instrumentados e testados
**Then** devem assegurar:
- **Escopo rastreado:** `DW-35`, `DW-37`, `CAP-10` (`OBS-01..05`) | **Action items:** `nenhum`
- Testes automatizados comprovando população e limpeza de `TenantContext` e `SecurityContextHolder` após requisição válida, token inválido/expirado, erro e exceção na cadeia, incluindo reuso da mesma thread por outro tenant ou chamada anônima (`DW-35`)
- Testes unitários do contrato atual de `CurrentTenantIdentifierResolverImpl` para tenant preenchido, nulo, vazio e apenas espaços (`DW-37`, sem alterar o fallback antes da investigação `DW-160`)
- Preenchimento do `MDC` (SLF4J) com `requestId` e `tenantId` (ou marcador anônimo) por requisição e remoção/limpeza garantida em bloco `finally` no filtro, configurando o padrão de console no `application.yaml` (`OBS-01` a `OBS-03`)
- Instrumentação de logs padronizados em `OAuth2LoginSuccessHandler`, `AuthController` e `JwtAuthenticationFilter` (`INFO` em login/logout; `DEBUG`/`WARN` em rejeição de token), `GlobalExceptionHandler` (`WARN` em `403`/violações, `DEBUG` em `404`, `ERROR` em `500`) e serviços financeiros/consolidação (`INFO`/`DEBUG` com IDs técnicos e duração/contagem na consolidação)
- Proibição estrita e verificada por testes de registrar tokens JWT, cookies (`AUREUS_SESSION`, `XSRF-TOKEN`), valores monetários, descrições financeiras pessoais ou dados de perfil nas mensagens de log (`OBS-04`, `OBS-05`)
- Atualização obrigatória de `DW-35` e `DW-37` em `_bmad-output/implementation-artifacts/deferred-work.md` com data ISO, evidência e revisão antes de marcar a história como `done`

### Story 7.3: Tratamento de Sessão Inválida (401 em Uso) e Limpeza de Estado Privado no Logout (Frontend)

As a Usuário do Aureus,
I want que a aplicação limpe imediatamente qualquer estado e cache privado local e retorne à tela de login tanto no logout (mesmo com falha de rede) quanto ao receber `401 Unauthorized` durante o uso,
So that meus dados financeiros não permaneçam visíveis ou em memória no navegador quando minha sessão expirar ou for encerrada.

**Acceptance Criteria:**

**Given** o contrato definido em `_bmad-output/specs/spec-epico-7/SPEC.md` (`CAP-3`) e `seguranca.md` (`SEG-07` a `SEG-09`)
**When** o cliente HTTP (`apiClient.ts`), o fluxo de autenticação e os testes de frontend forem atualizados
**Then** devem assegurar:
- **Escopo rastreado:** `DW-26`, `DW-60` | **Action items:** `nenhum`
- Tratamento centralizado de respostas `401 Unauthorized` durante o uso da aplicação (após a inicialização), disparando limpeza imediata do `authStore` e do cache privado do `QueryClient` e redirecionamento para a tela de login, preservando o comportamento normal de erros `403`, `404` e `400` (`DW-60` / `SEG-08`)
- Testes automatizados no frontend verificando que o acionamento de logout em `Header.tsx` com cache privado preenchido limpa `authStore` e `QueryClient` e navega ao login tanto em resposta `200/204` quanto em erro de rede (`DW-26` / `SEG-07`)
- Registro claro na evidência distinguindo limpeza local no cliente da invalidação de cookie/sessão no servidor (`SEG-09`)
- Atualização obrigatória de `DW-26` e `DW-60` em `_bmad-output/implementation-artifacts/deferred-work.md` com data ISO, evidência e revisão antes de marcar a história como `done`

### Story 7.4: Migração Flyway V2 (Índices de Tenant Obrigatórios e Redundâncias) e Avaliação de Índices/FKs

As a Arquiteto de Sistema / Desenvolvedor Backend,
I want criar a migração incremental Flyway V2 garantindo índices em `usuario_id` para `contas` e `categorias`, avaliar pelo catálogo/planos do PostgreSQL os índices de FKs e os índices de data sem `usuario_id`, e remover eventual índice secundário redundante em `usuarios` preservando `UNIQUE`,
So that todas as tabelas filtradas pelo `TenantContext` possuam índice adequado sem quebrar o checksum da migração `V1` e sem manter índices redundantes comprovados.

**Acceptance Criteria:**

**Given** o contrato definido em `_bmad-output/specs/spec-epico-7/SPEC.md` (`CAP-8`) e `desempenho.md` (`PERF-07` a `PERF-11`)
**When** o catálogo do PostgreSQL for inspecionado e a migração `V2` for implementada e testada
**Then** devem assegurar:
- **Escopo rastreado:** `DW-155`, `DW-161` | **Action items:** `A13` (`epic-5-retro-item-13-criar-migração-flyway-v2-para-limpeza-de`)
- Preservação integral e imutável de `V1__create_performance_indexes.sql` e ausência de índice simples duplicado em `(usuario_id)` nas 4 tabelas de movimentações (que já possuem `usuario_id` como primeira coluna de índices compostos na `V1` — `PERF-07`)
- Criação obrigatória na migração Flyway `V2` dos índices `idx_contas_usuario_id` em `contas(usuario_id)` e `idx_categorias_usuario_id` em `categorias(usuario_id)` (`PERF-07`)
- Inspeção do catálogo (`pg_indexes` / `pg_constraint`) para `usuarios.google_subject_id`: somente se confirmado que `idx_usuarios_google_subject_id` é secundário redundante ao índice da constraint `UNIQUE`, removê-lo na `V2` comprovando por teste que a unicidade continua imposta (`DW-161` / `PERF-09` a `PERF-11`)
- Avaliação documentada com catálogo, planos de execução e trade-off de escrita/leitura para os índices de FKs (`conta_id`, `categoria_id`) nas tabelas de movimentações e para os 4 índices de data da `V1` sem `usuario_id`, aplicando na `V2` apenas o que for sustentado por evidência (`DW-155` / `PERF-08`)
- Atualização obrigatória de `DW-155` e `DW-161` em `_bmad-output/implementation-artifacts/deferred-work.md` e do action item `A13` em `_bmad-output/implementation-artifacts/sprint-status.yaml` com data ISO, evidência e revisão antes de marcar a história como `done`

### Story 7.5: Investigações Técnicas de Segurança (Revogação JWT e Ausência de Tenant) e Desempenho (Consolidação, N+1 e Listagens)

As a Arquiteto de Sistema / Engenheiro de Software,
I want conduzir e documentar as investigações técnicas reproduzíveis sobre revogação de sessão JWT, comportamento sem contexto de tenant/bootstrap e medição de custos de consolidação, listagens, conversão LAZY de DTOs e validação de titularidade,
So that qualquer decisão futura de mudança arquitetural ou otimização de consultas seja tomada com base em métricas reais e contratos comprovados, sem otimização prematura.

**Acceptance Criteria:**

**Given** o contrato definido em `_bmad-output/specs/spec-epico-7/SPEC.md` (`CAP-4 investigação`, `CAP-6`, `CAP-7`, `CAP-9`), `seguranca.md` (`SEG-12`, `SEG-13`, `SEG-17`, `SEG-18`) e `desempenho.md` (`PERF-01` a `PERF-06`, `PERF-12` a `PERF-14`)
**When** os testes exploratórios, inspeções e medições reproduzíveis forem executados
**Then** devem produzir evidência documentada e recomendações rastreáveis cobrindo:
- **Escopo rastreado:** `DW-2`, `DW-160` (absorvendo `DW-38`), `DW-139`, `DW-117`, `DW-147`, `DW-153` | **Action items:** `A10` (`epic-4-retro-item-10-otimizar-agregação-de-transações-no-back`)
- **Investigação `DW-160` (`DW-38`):** verificação de consultas/persistência sem contexto de tenant, operações legítimas de bootstrap e ciclo de vida do resolver na configuração Hibernate atual (`SEG-12`, `SEG-13`)
- **Investigação `DW-2`:** avaliação de necessidade, risco, alternativas e custo de revogação de JWT antes da expiração, sem implementar renovação automática nem tabela de sessões (`SEG-17`, `SEG-18`)
- **Investigação `DW-139` (`A10`):** medição de tempo, memória, volume e consultas da consolidação por conta/categoria e saldo histórico pré-grade sob carga de referência definida (`Q-4`), exigindo preservação da equivalência financeira de 24 meses e histórico anterior (`PERF-04` a `PERF-06`)
- **Investigações `DW-117`, `DW-147` e `DW-153`:** medição de volume/bytes/latência das listagens preservando opções completas dos seletores (`PERF-12`), contagem de SQL real no caminho completo dos DTOs que acessam descrição/observações LAZY de conta/categoria (`PERF-13`), e medição de custo da validação de propriedade + `findById` com prioridade menor preservando contratos `403`/`404` (`PERF-14`)
- Respeito estrito ao limite investigativo: não aplicar refatorações de código/queries não autorizadas nesta história nem encerrar `A10` como implementação concluída sem decisão explícita; atualizar `DW-2`, `DW-160`, `DW-139`, `DW-117`, `DW-147`, `DW-153` em `deferred-work.md` e `A10` em `sprint-status.yaml` antes de marcar a história como `done`

---

### Story 7.6: Migração Direta de Rotas da API de Negócio e Sessão (`/api/v1`) Preservando OAuth2

As a equipe de engenharia preparando o Aureus V1 desktop,
I want migrar diretamente todos os recursos de negócio e os endpoints de sessão (`/api/v1/auth/me` e `/api/v1/auth/logout`) para o prefixo `/api/v1`, mantendo OAuth2 fora de `/v1` e eliminando duplicação de literais de rota no backend e no frontend,
So that a V1 tenha contrato versionado estável desde a largada, preservando o fluxo Google OAuth2 já homologado e permitindo evoluir para `/api/v2` sem compatibilidade legada.

**Acceptance Criteria:**

**Given** os 7 controllers de negócio (`ContaController`, `CategoriaController`, `DespesaFixaController`, `DespesaVariavelController`, `ReceitaFixaController`, `ReceitaVariavelController`, `ConsolidacaoController`) e o `AuthController`,
**When** uma requisição válida autenticada (ou pública permitida para `GET /api/v1/auth/me` e `POST /api/v1/auth/logout`) é enviada para `/api/v1/...`,
**Then** os recursos de negócio respondem pelos novos caminhos versionados mantendo integralmente status HTTP, payloads de resposta e formato `ApiErrorResponse` (e `ConsolidacaoController` preserva `/por-conta` e `/por-categoria` sob `/api/v1/consolidacao`), enquanto `AuthController` retorna `204 No Content` expirando `AUREUS_SESSION` no logout e `401` expirando `AUREUS_SESSION` em `/api/v1/auth/me` para sessão ausente, principal inválido/não canônico ou usuário inexistente (`DW-177`),
**And** caminhos e prefixos compartilhados no backend estão centralizados em constantes Java estáticas de compilação (`ApiPaths`) reutilizadas por `@RequestMapping`, `SecurityConfig`, logs/fallbacks do `AuthController` e testes unitários sem contexto Spring.

**Given** a decisão de corte direto e a preservação das rotas OAuth2 fora de `/v1`,
**When** requisições atingem `/api/oauth2/authorization/**`, `/login/oauth2/code/**`, `/actuator/health` ou `/error`,
**Then** os endpoints OAuth2 e operacionais permanecem inalterados e acessíveis conforme a política vigente,
**And** requisições às rotas antigas aposentadas (`/api/contas`, `/api/categorias`, `/api/despesas-fixas`, `/api/despesas-variaveis`, `/api/receitas-fixas`, `/api/receitas-variaveis`, `/api/consolidacao/**`, `/api/auth/me`, `/api/auth/logout`) são rejeitadas pela cadeia padrão (`401` anônima, `403` em mutação sem CSRF, `404` autenticada GET ou com CSRF válido) sem manter aliases paralelos.

**Given** o `frontend-web` consumindo o backend via proxy `/api`,
**When** o usuário autentica, consulta sessão inicial (`/api/v1/auth/me`), navega pelas telas de negócio ou executa logout (`/api/v1/auth/logout`),
**Then** todas as chamadas aos 8 hooks de negócio e aos endpoints de sessão usam o módulo centralizado de endpoints `/api/v1/...`, enquanto `Login.tsx` mantém `/api/oauth2/authorization/google` sem `/v1`,
**And** os testes unitários e de integração do backend (unitários + Failsafe IT) e os testes Vitest do frontend (incluindo verificação explícita das URIs `/api/v1/...` chamadas por todos os 8 hooks) passam integralmente após o corte.

**Escopo e limites da extensão V1 (`CAP-11`):**
- **Escopo rastreado:** `CAP-11`, `DW-177`, `DW-178` | **Action items:** `nenhum`
- Não incluir nesta história trilha de auditoria persistente, MDC/observabilidade pré-`CsrfFilter`, tabela/fluxo de idempotência (`Idempotency-Key`), nem alterações dos itens `A10` e `A13`.

---

### Story 7.7: Observabilidade Complementar — Cobertura de Rejeições CSRF 403 e Falha OAuth, Correlação MDC Pré-CsrfFilter e Emissão de Sucesso Operacional Pós-Commit (Backend)

As a Desenvolvedor / Operador do Sistema preparando o Aureus V1,
I want garantir que o `MDC` (`requestId` e `tenantId`) seja populado antes do `CsrfFilter` e do filtro de callback OAuth2, registrar em log estruturado as rejeições CSRF `403` e as falhas de login OAuth2, e emitir os logs `INFO` de sucesso das operações mutantes nos 6 serviços de negócio somente após a confirmação do commit transacional no PostgreSQL,
So that nenhuma rejeição de segurança na cadeia de filtros saia sem correlação ou rastro de diagnóstico e nenhum log operacional de criação, atualização ou exclusão afirme sucesso caso a transação sofra rollback, suprindo integralmente a rastreabilidade operacional da V1 sem necessidade de tabela de auditoria separada no banco.

**Acceptance Criteria:**

**Given** uma requisição mutante (`POST`, `PUT` ou `DELETE` em `/api/v1/...`) sem token CSRF válido ou uma tentativa de autenticação OAuth2 que falha no callback (`/login/oauth2/code/google`),
**When** o `CsrfFilter` rejeita a requisição com `403 Forbidden` ou o `OAuth2LoginFailureHandler` trata a falha de autenticação e redireciona para `<app.frontend.url>/login?error=true`,
**Then** o `MDC` já está populado com `requestId` (e `tenantId` resolvido ou `"anon"`) antes da execução do `CsrfFilter` e do `OAuth2LoginAuthenticationFilter`, sendo limpo integralmente em bloco `finally` ao término da requisição junto com `TenantContext` e `SecurityContextHolder`,
**And** a rejeição CSRF `403` e a falha OAuth2 produzem eventos `WARN` estruturados contendo rota/URI, método HTTP, status/resultado e motivo técnico seguro (sem expor tokens JWT, códigos/states OAuth2, cookies `AUREUS_SESSION`/`XSRF-TOKEN` ou dados pessoais de perfil), comprovados por testes automatizados unitários e de integração (`OBS-06`, `OBS-07`).

**Given** os 6 serviços de negócio com operações mutantes (`ContaService`, `CategoriaService`, `DespesaFixaService`, `DespesaVariavelService`, `ReceitaFixaService`, `ReceitaVariavelService`),
**When** uma operação `criar`, `atualizar` ou `excluir` é executada dentro de uma transação `@Transactional`,
**Then** o evento `INFO` de operação concluída (`entidade`, `operacao=CRIAR|ATUALIZAR|EXCLUIR`, `id` e, nas movimentações, `contaId` e `categoriaId`) é emitido exclusivamente após a confirmação do commit transacional (`afterCommit`), preservando `requestId` e `tenantId` no `MDC` no momento do disparo (`OBS-08`),
**And** caso a transação sofra rollback (por exemplo, `DataIntegrityViolationException` ao excluir conta/categoria vinculada ou falha antes/durante o commit), nenhum log `INFO` de sucesso operacional é emitido para aquela tentativa, registrando-se apenas o log de erro/rejeição correspondente no `GlobalExceptionHandler`.

**Escopo, dependências e limites da extensão V1 (`CAP-12`):**
- **Ordem e dependências:** Depende da conclusão da **Story 7.6** (`/api/v1` e `ApiPaths` ativos); precede a **Story 7.8** (`Idempotency-Key`), que se apoia no contrato de log pós-commit.
- **Escopo rastreado:** `CAP-12` (`OBS-06` a `OBS-08`) | **DW vinculados:** `nenhum` | **Action items:** `epic-7-retro-item-7-provar-por-teste-se-rejeicoes-csrf-403-e`
- Atualizar obrigatoriamente `epic-7-retro-item-7-provar-por-teste-se-rejeicoes-csrf-403-e` para `done` em `_bmad-output/implementation-artifacts/sprint-status.yaml` com data ISO, evidência e revisão antes de marcar a história como `done`.
- Não criar tabela de auditoria no banco (descartada por decisão de escopo em 2026-11-16 em favor dos logs estruturados de `CAP-10` + `CAP-12`), nem incluir idempotência (`Story 7.8`) ou alterações de `A10`/`A13`.

---

### Story 7.8: Idempotência nos 6 POSTs de Negócio em `/api/v1` com `Idempotency-Key` e Ciclo de Chave no Frontend

As a Usuário do Aureus e equipe de engenharia preparando a V1,
I want exigir e validar o cabeçalho `Idempotency-Key` nos 6 endpoints `POST` de criação sob `/api/v1` com controle persistente isolado por tenant no backend e ciclo determinístico de geração/reuso de UUID no `frontend-web`,
So that reenvios após oscilação de rede ou timeout na criação de contas, categorias, despesas ou receitas nunca dupliquem lançamentos financeiros nem exponham ou retenham valores monetários na tabela de idempotência.

**Acceptance Criteria:**

**Given** os 6 endpoints `POST` de negócio (`/api/v1/contas`, `/api/v1/categorias`, `/api/v1/despesas-fixas`, `/api/v1/despesas-variaveis`, `/api/v1/receitas-fixas`, `/api/v1/receitas-variaveis`),
**When** uma requisição `POST` autenticada com CSRF válido chega sem o cabeçalho `Idempotency-Key`, com valor em branco ou com valor que não seja um UUID válido,
**Then** o backend rejeita a requisição com `400 Bad Request` no formato padrão `ApiErrorResponse` antes de criar qualquer registro,
**And** `POST /api/v1/auth/logout`, todos os endpoints `GET`, `PUT /api/v1/{recurso}/{id}` e `DELETE /api/v1/{recurso}/{id}` permanecem isentos de `Idempotency-Key` (mantendo a idempotência natural HTTP, onde `PUT` aplica o estado enviado e o segundo `DELETE` continua respondendo `404 Not Found`).

**Given** uma requisição `POST` válida em um dos 6 endpoints de negócio com `Idempotency-Key` em formato UUID e migração incremental Flyway `V3` aplicada (mantendo `V1` e `V2` imutáveis),
**When** a chave composta `(usuario_id, metodo, rota, idempotency_key)` ainda não existe (ou seu registro anterior já expirou conforme o TTL parametrizado em `application.yaml`, padrão `24h`),
**Then** o backend registra a operação sob a chave composta isolada por tenant com hash SHA-256 canônico do corpo da requisição (`request_hash`), executa a criação e, ao concluir com sucesso, grava apenas o tipo e o `id` técnico do recurso criado (`recurso_tipo`, `recurso_id`) e os carimbos UTC (`criado_em`, `expira_em = criado_em + ttl`) sem persistir payload JSON, valores monetários, descrições ou observações na tabela de idempotência,
**And** caso a execução original falhe (validação `400`, vínculo recusado `403`/`404` ou erro `500`), a chave não fica retida como concluída, permitindo nova tentativa corrigida.

**Given** uma chave composta `(usuario_id, metodo, rota, idempotency_key)` já registrada e dentro da janela de validade configurada para o mesmo tenant,
**When** o cliente reenvia a requisição,
**Then** o backend aplica a semântica IETF do `Idempotency-Key`:
- se o `request_hash` for idêntico e a primeira requisição já tiver concluído, não cria novo registro, consulta o recurso atual (`recurso_id`) do próprio tenant e retorna `200 OK` com seu `ResponseDTO` (ou `404 Not Found` se o recurso tiver sido excluído nesse meio-tempo), emitindo log `INFO` específico de replay sem disparar novo log de criação e sem expor o valor bruto da `Idempotency-Key` nos logs (`OBS-09`);
- se o `request_hash` divergir do corpo original para a mesma chave composta, rejeita com `422 Unprocessable Content` (`ApiErrorResponse`) sem criar nem alterar registros;
- se a primeira requisição com a mesma chave composta ainda estiver em processamento concorrente, rejeita a requisição concorrente com `409 Conflict` (`ApiErrorResponse`);
- se o mesmo valor de `Idempotency-Key` for enviado por outro `usuario_id` ou em outra `rota`, é tratado de forma independente sem colisão nem vazamento entre tenants;
**And** tanto o TTL de expiração das chaves quanto o intervalo entre execuções da rotina de limpeza ficam parametrizados em `application.yaml` (com suporte a variáveis de ambiente e valor padrão de `24h`, sem constantes fixas no código Java), e a rotina interna do Spring Boot remove automaticamente os registros expirados (`expira_em <= agora`) na inicialização da aplicação (após o Flyway) e periodicamente conforme o intervalo configurado.

**Given** os formulários de criação das 6 entidades no `frontend-web` (`ContaFormModal`, `CategoriaFormModal` e os modais de despesas/receitas fixas e variáveis) e os respectivos hooks `useCreate*` consumindo `apiClient.post`,
**When** o usuário abre o modal de criação e submete o formulário,
**Then** o cliente envia `Idempotency-Key` com um UUID gerado no ciclo da submissão, gera um novo UUID ao abrir o formulário, ao alterar qualquer campo, após sucesso (`200`) ou após qualquer resposta HTTP de erro definitivo do servidor (`4xx`/`5xx`, exceto `408`/`409`/`502`/`503`/`504`), e reaproveita o mesmo UUID exclusivamente quando a submissão anterior falhou por erro de transporte ou falha transitória (`408`/`409`/`502`/`503`/`504`/falha de `fetch`) e o usuário clica em Salvar novamente sem ter alterado os dados, sem retentativa automática silenciosa no `apiClient`.

**Escopo, dependências e limites da extensão V1 (`CAP-13`):**
- **Ordem e dependências:** Depende da conclusão das **Stories 7.6** (`/api/v1`) e **7.7** (observabilidade complementar e logs pós-commit).
- **Escopo rastreado:** `CAP-13`, `OBS-09` | **DW vinculados:** `nenhum` | **Action items:** `nenhum`
- Atualizar todos os testes existentes de controller/integração no backend e Vitest no frontend que exercitam os 6 `POST`s de negócio para incluir o cabeçalho `Idempotency-Key`, além da suíte dedicada cobrindo primeira execução, replay `200`, replay após exclusão `404`, payload divergente `422`, concorrência `409`, ausência/UUID inválido `400`, isolamento multi-tenant, expiração/limpeza de 24h e ciclo de chave no frontend.

---

## Epic 8: Responsividade Mobile Completa e Loading Skeletons

Tornar toda a V1 funcional e confortável em telas de celular (`< 768px`, abaixo do breakpoint `md` do Tailwind), garantindo **zero scroll horizontal** e **zero navegação por gestos de swipe** (uso exclusivo de botões para não conflitar com gestos nativos do navegador), preservando intactas as tabelas e a grade de 24 meses em tablets (`>= 768px`) e desktops, e elevando a percepção de fluidez com Loading Skeletons (`UX-DR15`).

### Story 8.1: Shell, Login, Toolbars, Pickers, Modais e Acessibilidade Base

As a Usuário acessando o Aureus pelo celular,
I want que a navegação, login, cabeçalho, modais de formulário, seletores de data/mês e menus funcionem dentro da largura da tela sem cortes nem barra de rolagem horizontal,
So that toda operação básica (entrar, navegar pelas 5 abas, abrir Contas/Categorias, preencher formulários e sair) seja ergonômica em telas estreitas.

**Acceptance Criteria:**

**Given** que o usuário acessa o aplicativo em viewport mobile (`< 768px`, ex.: `390x844` ou `360x800`)
**When** navega por `Login`, `Header`, `Navigation` (bottom bar), `Modal`, `DeleteConfirmModal`, `DatePicker`, `MonthPicker`, `ActionMenu` e cabeçalhos das páginas
**Then** nenhum componente ultrapassa a largura útil da viewport (`document.documentElement.scrollWidth <= window.innerWidth`)
**And** popovers, modais e pickers respeitam `100dvh`, `env(safe-area-inset-bottom)` e alvos de toque confortáveis sem invadir a barra inferior fixa.

### Story 8.2: Visão Mobile em Cards para as 6 Telas de CRUD

As a Usuário gerenciando suas finanças no celular,
I want visualizar Contas, Categorias, Despesas Fixas, Despesas Variáveis, Receitas Fixas e Receitas Variáveis como cards verticais no mobile (`< 768px`),
So that eu consiga consultar, editar e excluir registros sem enfrentar tabelas largas com scroll horizontal.

**Acceptance Criteria:**

**Given** que o usuário acessa qualquer uma das 6 telas de CRUD em viewport `< 768px`
**When** há registros cadastrados
**Then** a lista é renderizada em **cards verticais** (1 coluna) exibindo os campos essenciais (descrição/título, valor, conta/categoria, status/parcela quando aplicável e `ActionMenu` acessível), mantendo observações longas para edição ou expansão controlada
**And** em viewports `>= 768px` (tablet e desktop) as tabelas atuais continuam sendo exibidas sem regressão, preservando filtros (`Ver Todos`), `EmptyState` e fluxo de criação/edição/exclusão.

### Story 8.3: Consolidação Mobile 1 Mês por Vez por Botões e Tabela 24m Semântica

As a Usuário acompanhando meu orçamento pelo celular,
I want visualizar na Consolidação apenas 1 mês por vez em blocos verticais e trocar de mês por botões,
So that eu tenha leitura imediata do mês sem scroll horizontal e sem conflitar com o gesto de voltar página do navegador móvel.

**Acceptance Criteria:**

**Given** que o usuário acessa a tela de Consolidação em viewport `< 768px`
**When** a tela é renderizada
**Then** a grade horizontal de 24 meses não é exibida no celular; em seu lugar são exibidos blocos verticais exclusivamente do mês selecionado (`Resumo Geral`, `Receitas por Conta`, `Despesas por Conta` e `Despesas por Categoria` com valor e percentual), com scroll apenas vertical quando necessário
**And** a troca de mês ocorre exclusivamente pelos botões da toolbar (`<`, seletor de mês/ano, `>`, `Mês Atual`), sem listeners de swipe horizontal, mantendo a matriz completa de 24 meses em `>= 768px` (tablet e desktop) migrada de `role="grid"` / `<tr role="button">` para semântica nativa de `<table>` somente leitura (`UX-DR17` atualizado em `EXPERIENCE.md`).

### Story 8.4: Loading Skeletons Estruturais (`UX-DR15`)

As a Usuário carregando o Aureus em rede móvel ou ambiente remoto,
I want visualizar placeholders estruturais (skeletons) alinhados ao layout real (cards no mobile, linhas/grade no desktop) no lugar de textos soltos `"Carregando..."`,
So that a interface evite saltos bruscos de layout e transmita fluidez desde o primeiro segundo.

**Acceptance Criteria:**

**Given** que o app está validando sessão (`App`, `Login`, `RequiresDependencies`) ou buscando dados nas páginas de Consolidação e CRUD
**When** `isLoading` está ativo
**Then** são exibidos componentes de skeleton com dimensões compatíveis com cada contexto (mobile cards vs desktop tabelas/grade) e sem causar deslocamento abrupto de layout ao resolver o carregamento, preservando cobertura de testes em Vitest.

---

## Epic 9: Testes E2E com Playwright (Desktop e Mobile)

Viabilizar cobertura ponta a ponta real em navegador via **Microsoft Playwright** sobre a V1 já responsiva, executando de forma determinística tanto localmente quanto no CI via **Docker Compose** dedicado (sem depender de login Google real sujeito a CAPTCHA/bloqueios).

### Story 9.1: Base E2E, Dockerfile Compartilhado, Mock OIDC e Isolamento Multi-Tenant

As a Desenvolvedor solo mantendo o Aureus,
I want um ambiente E2E isolado via `docker-compose.e2e.yml` com PostgreSQL, Backend Java (`aureus-backend-api/Dockerfile` compartilhado de produção), Mock OIDC (desacoplado via configuração externa em runtime) e gateway Nginx em mesma origem servindo o build estático do Frontend web,
So that o Playwright (isolado em `aureus-e2e/`) teste autenticação OAuth2, cookies `HttpOnly`, CSRF e persistência real sem flakiness e sem risco à imagem de produção.

**Acceptance Criteria:**

**Given** a configuração E2E no repositório (`docker-compose.e2e.yml` na raiz, `aureus-backend-api/Dockerfile` compartilhado com produção sem perfil `e2e` ou dependências de mock no `.jar`, e artefatos E2E isolados em `aureus-e2e/`)
**When** o harness E2E é iniciado localmente ou no GitHub Actions (com healthchecks bloqueantes em PostgreSQL e Mock OIDC e build multi-stage autocontido do frontend no gateway Nginx)
**Then** o fluxo de login OIDC (sucesso e recusa `access_denied` via `loginPagePath`) funciona de ponta a ponta na mesma origem `http://localhost:<E2E_PORT>` (com `X-Forwarded-Port` preservado) emitindo `AUREUS_SESSION` e `XSRF-TOKEN` reais no navegador Playwright
**And** cada cenário e tentativa (`retry`) isola seu usuário/tenant de forma determinística (`sub` e `email` únicos, sem `TRUNCATE` global nem `storageState` compartilhado) sem poluir execuções paralelas ou sequenciais.

### Story 9.2: Suíte E2E Desktop — Fluxos Financeiros, Idempotência, Matriz 24m e Skeletons

As a Desenvolvedor validando regressões antes de publicar,
I want testes Playwright simulando toda a jornada desktop de ponta a ponta no navegador real,
So that regressões de contrato front-back, cálculo de parcelas, idempotência e matriz de 24 meses sejam detectadas automaticamente.

**Acceptance Criteria:**

**Given** o ambiente E2E ativo em viewport desktop
**When** a suíte Playwright executa os cenários completos
**Then** ficam cobertos ponta a ponta: autenticação e logout, bloqueio `RequiresDependencies` sem Contas/Categorias, CRUD completo das 6 entidades com validação de vínculo (`ON DELETE RESTRICT`), criação de parcela única/múltipla e proteção de `Idempotency-Key`, navegação/cálculos/colapsos da Consolidação de 24 meses, fallback `404`, skeletons desktop e coleta baseline de carga (`9.2-PERF-001`).

### Story 9.3: Suíte E2E Mobile Zero-Overflow, Skeletons Mobile e Perfis Local e PR Gate

As a Desenvolvedor garantindo qualidade mobile real,
I want testes Playwright em viewport mobile simulando os mesmos fluxos financeiros e verificando ausência de scroll horizontal,
So that a experiência mobile da V1 permaneça íntegra após qualquer mudança futura.

**Acceptance Criteria:**

**Given** o ambiente E2E ativo em viewport mobile (`< 768px` / `<= 430px` abaixo do breakpoint `md`)
**When** o Playwright percorre Login, Bottom Navigation, CRUD em cards, overlays, skeletons mobile e Consolidação de 1 mês por vez
**Then** todas as rotas e overlays mantêm `scrollWidth <= innerWidth` (zero scroll horizontal)
**And** criação/edição/exclusão em modais, troca de mês pelos botões na Consolidação (sem swipe) e contratos `viewport-fit=cover`/`100dvh`/`prefers-reduced-motion` funcionam integralmente nos perfis local multi-resolução (`test`/`test:dev`) e no recorte de PR Gate (`Desktop Chromium` + `Mobile WebKit`).

### Story 9.4: Atualização da Documentação Canônica de Testes e Decisões (`aureus-docs/`)

As a Mantenedor preservando a memória técnica do projeto,
I want atualizar a documentação humana permanente somente após todas as suítes E2E estarem implementadas e verificadas,
So that os comandos, a pirâmide de 4 camadas e o racional arquitetural reflitam exatamente o que foi entregue.

**Acceptance Criteria:**

**Given** as suítes das Stories `9.1` a `9.3` implementadas e validadas sem regressões nas Camadas 1–3
**When** a documentação de engenharia em `aureus-docs/` é atualizada em sessão dedicada ao fechamento do épico
**Then** `aureus-docs/architecture/testing.md` registra a pirâmide de 4 camadas, o histórico/racional da adoção do E2E, a matriz atualizada e os comandos reais de `aureus-e2e/` separados de `run-unit-tests.sh`
**And** `aureus-docs/por-que-o-projeto-e-assim.md` inclui `aureus-e2e/` na convenção `aureus-*` e documenta os porquês de `C-3` (`Dockerfile` único) e `AD-8` a `AD-11`.

---

## Epic 10: Simulador Interativo Sem Login no App (`aureus.guilhermepagio.dev/demonstracao/*`)

Permitir que visitantes experimentem todas as funcionalidades reais do Aureus em `aureus-frontend-web/` sem criar conta nem autenticar com Google, operando exclusivamente em memória efêmera do navegador sob o prefixo `/demonstracao/*` e com acesso restrito a visitantes não autenticados.

### Story 10.1: Entrada Pública Sem Login, Prefixo `/demonstracao/*` e Isolamento de Sessão

As a Visitante curioso acessando `aureus.guilhermepagio.dev`,
I want clicar em `"Testar sem login"` no `/login` (ou entrar por link direto em `/demonstracao`) para explorar as 5 abas, Contas e Categorias sem autenticar,
So that eu experimente o produto real antes de decidir entrar com minha conta Google.

**Acceptance Criteria:**

**Given** um visitante não autenticado acessando `/login` ou `/demonstracao/*` em desktop ou mobile (inclusive em falha de rede na checagem inicial `/api/v1/auth/me`)
**When** ele aciona `"Testar sem login"` ou navega entre `/demonstracao/consolidacao`, `/demonstracao/despesas-variaveis`, `/demonstracao/despesas-fixas`, `/demonstracao/receitas-fixas`, `/demonstracao/receitas-variaveis`, `/demonstracao/contas` e `/demonstracao/categorias` (ordem fixa `FR32`, com `/demonstracao` redirecionando para `/demonstracao/consolidacao` e fallback `404` preservando o shell de demonstração)
**Then** após skeleton neutro na checagem inicial de sessão, todas as telas carregam reutilizando os mesmos componentes, hooks e shell (`AppModeContext`, `DataClient` via Context e `QueryClient` isolado, sem chamadas `/api/v1/*` de negócio, sem `Idempotency-Key` HTTP nem disparo do handler `401`), exibindo `DemoBanner` no extremo topo acima do `Header`, avatar visitante (`"D"`, sem `"Sair"`, com `"Contas"`, `"Categorias"`, `"Entrar com Google"` e `"Voltar ao login"`), `<Toaster>` na base, `<title>` dinâmico no nível do roteador (incluindo `/login`), `Login` com skeleton de dois botões, retorno automático prefix-safe em `RequiresDependencies` e descarte imediato de estado efêmero + `monthStore` (`selectedMonth` e `"Ver Todos"`) ao sair sem `F5`
**And** se o visitante já estiver autenticado (`AUREUS_SESSION` válida confirmada), qualquer acesso a `/demonstracao` ou `/demonstracao/*` (inclusive `404` demo) redireciona imediatamente para `/` sem montar o simulador nem alterar `monthStore`.

### Story 10.2: Motor em Memória Efêmera, Cenário Inicial, Paridade Matemática e Smoke E2E

As a Visitante simulando lançamentos em `/demonstracao/*`,
I want criar, editar e excluir contas, categorias e movimentações parceladas/fixas vendo a projeção de 24 meses (desktop) ou 1 mês (mobile) recalcular em tempo real,
So that eu comprove a precisão do Aureus sem persistir dados no servidor ou no navegador.

**Acceptance Criteria:**

**Given** o modo demonstração inicializado em memória efêmera normalizada (`createDemoSeed(M0)` conforme `../specs/spec-epico-10/demo-seed-catalog.md`: 3 contas sendo `"Reserva"` sem vínculo, 4 categorias sugeridas da landing `<= 20` chars, receita fixa `M-2`, receita variável `2x` `M0`–`M+1`, 4 despesas fixas `M-2` com `saldoHistoricoPreGrade = +4.620,20`, compra à vista `1x`, parcelada curta `5x` `M-1`–`M+3` com salto `+480,00` em `M+4` e parcelada longa `12x` `M0`–`M+11` com observação de `257` chars e `dataCompra` dia `<= 28`), sem qualquer leitura/escrita em `localStorage`, `sessionStorage`, `IndexedDB`, `caches` ou cookies
**When** o visitante realiza operações CRUD, testa `ON DELETE RESTRICT` em conta/categoria vinculada, confirma `"Restaurar exemplo"` no `DemoRestoreModal` ou recarrega a página (`F5`)
**Then** os cálculos em centavos inteiros + `BigInt` `HALF_UP` (`Valor Total`, `Última Parcela`, `N = 1`, `Total Gasto`, `Sobra do Mês`, `Sobra Retroativa Acumulada`, `Categorias (R$)` e `(%)` com proteção zero) mantêm paridade matemática com `aureus-backend-api` (validada pelos 5 *golden cases* `GC-1`–`GC-5`), `ON DELETE RESTRICT` bloqueia com erro `400` verificando vínculos nas 4 coleções com a mesma mensagem literal de `GlobalExceptionHandler` (`"Não é possível realizar a operação devido a vínculos ativos ou restrições de integridade."`, mantendo `aureus-backend-api/` intocado), `DemoRestoreModal` recarrega observadores montados via `resetQueries()` sem desmontar `DemoBanner` (permanecendo na rota válida ou redirecionando `404` → `/demonstracao/consolidacao`) e `F5` reinicia o cenário limpo preservando a rota `/demonstracao/*` sem `beforeunload`
**And** a cobertura automatizada (`../specs/spec-epico-10/verification-matrix.md`) inclui Vitest (`aureus-frontend-web/` com spies `fetch`/`apiClient`/`Storage.prototype`/`Document.prototype.cookie` setter e regras Oxlint em `src/demo/**`) e 3 cenários Playwright cirúrgicos em `aureus-e2e/tests/demo/` (`10.1-E2E-001`, `10.1-E2E-002` e `10.2-E2E-001`, desktop e mobile, preservando `AD-8`–`AD-11`).

---

## Epic 11: Landing Page (`aureus.guilhermepagio.com` -> `.com.br`)

Construir a vitrine pública estática e autônoma do projeto (`aureus-landing-page/`) para defender a proposta de valor do Aureus (visão de 24 meses, controle real de parcelas e rigor técnico AI-First) e convencer quem visita a testar ou acessar o app em `aureus.guilhermepagio.dev`.

### Story 11.1: Vitrine Comercial 3D, Seção Engenharia Unificada e Índice Lateral Scroll-Spy

As a Visitante ou avaliador conhecendo o Aureus em `aureus.guilhermepagio.com.br`,
I want navegar por uma página única contínua com abertura 3D guiada por scroll, seção de Engenharia e um índice lateral indicando minha posição,
So that eu entenda o valor do produto e sua solidez técnica em segundos e vá direto para o app ou demonstração sem login.

**Acceptance Criteria:**

**Given** o pacote autônomo `aureus-landing-page/` inicializado via `create-vite` (`react-ts`, Node 24 LTS, React 19, TypeScript, Vite 8, Tailwind CSS v4 com `@theme` próprio e `--breakpoint-md: 768px`, `lucide-react`, Oxlint, Vitest + Testing Library e `@vercel/routing-utils`, sem npm workspaces nem acoplamento com `aureus-frontend-web/`, conforme `../specs/spec-epico-11/SPEC.md` e `AD-12`–`AD-14`, `AD-16`)
**When** o visitante rola a página única `/` (sem `react-router-dom` nem barra de abas) em desktop ou mobile
**Then** a vitrine apresenta `LandingTopBar` (`sticky`, `z-40`), o catálogo fechado `SECTIONS` com exatamente 4 `<section>` externas (`#visao-geral` com único `<h1>`, `#parcelamento` com 6 cartas, `#categorias` com 5 cartas destacando `"+ Suas Categorias"` livre e `#engenharia` com os 4 pilares verificados em `EngineeringCardGrid`, preservando fronteira rígida sem jargão técnico antes de `#engenharia`), `ClosingConversionBanner` antes de `#engenharia` fora de `SECTIONS`, `LandingFooter` na base e CTAs externos canônicos (`https://aureus.guilhermepagio.dev`, `https://aureus.guilhermepagio.dev/demonstracao`, GitHub e LinkedIn em nova aba com `rel="noopener noreferrer"`)
**And** o hook único `useLandingScroll` (1 listener passivo `scroll` + `resize` + `rAF` seguro em `<StrictMode>`) conduz a coreografia 3D via `--p` (apenas `transform` e `opacity`, platô legível precoce e formações responsivas conforme `../specs/spec-epico-11/choreography-and-og-assets.md`), sincroniza `SectionIndex` (`aria-current="location"` sem `replaceState` no scroll passivo, clique primário com `replaceState` + scroll + `focus({ preventScroll: true })`, faixas `>= 1600px`, `1440px..1599px`, `768px..1439px` e `< 768px` / `hover: none`) e degrada imediatamente para `data-stage="static"` em `<html>` sob pré-hidratação, `prefers-reduced-motion: reduce` ou altura `< 640px` limpando `--p` inline.

### Story 11.2: Responsividade, Acessibilidade, SEO Estático, Smoke Tests e Redirect .com -> .com.br

As a Mantenedor publicando a vitrine pública,
I want que a landing page carregue rápido, normalize rotas legadas para `/`, tenha metadados SEO/OG estáticos, testes unitários, redirect permanente configurado e documentação canônica sincronizada,
So that links compartilhados em portfólio/currículo tenham apresentação profissional e checagem automatizada no script local e no CI.

**Acceptance Criteria:**

**Given** o build estático de `aureus-landing-page/` (`base: '/'`, sem SSG na V1 — apenas metadados estáticos em `index.html`), os ativos públicos em `public/` (`og-image.png` `1200×630` conforme `../specs/spec-epico-11/choreography-and-og-assets.md`, `favicon.svg`, `robots.txt` e `sitemap.xml` apontando exclusivamente para `https://aureus.guilhermepagio.com.br/`), `vercel.json` versionado e a matriz de verificação em `../specs/spec-epico-11/verification-matrix.md`
**When** acessado via `aureus.guilhermepagio.com` ou `aureus.guilhermepagio.com.br` (inclusive `/engenharia`, `/testar`, `?tab=*`, caminhos desconhecidos ou hashes inválidos) ou validado pela suíte automatizada local
**Then** `vercel.json` (proibindo `routes`, `cleanUrls` e `trailingSlash`, e tolerando futura chave `headers` na Story 13.3) redireciona `.com` com HTTP `308` para `.com.br` preservando caminho e query string sem capturar `/assets/*` nem arquivos com extensão no fallback SPA; `normalizeLandingUrl` reescreve rotas/queries/hashes legados para `/` via `history.replaceState` antes do scroll preservando UTM; todos os viewports e zoom `200%` mantêm zero overflow horizontal e conformidade WCAG 2.2 AA (`Label in Name`, `Escape` no tooltip compacto e foco invertido/interno)
**And** as 7 suítes Vitest + `@testing-library/react` (incluindo leitura PNG IHDR `1200×630`, validação de `vercel.json` via `getTransformedRoutes` de `@vercel/routing-utils` e prova anti-acoplamento sobre `src/**` e `index.html` somada ao `.oxlintrc.json`) passam integradas em `aureus-scripts/run-unit-tests.sh` com flags `--skip-backend`, `--skip-frontend` e `--skip-landing` (mantendo `aureus-e2e/` excluído), e `aureus-docs/por-que-o-projeto-e-assim.md` + `aureus-docs/architecture/testing.md` são atualizados refletindo `aureus-landing-page/`, `AD-12`–`AD-16` e os novos comandos/flags.

---

## Epic 12: CI Quality Gates em Pull Requests (GitHub Actions)

Instituir portões automáticos de qualidade no GitHub Actions bloqueando Pull Requests para a `main` caso critérios objetivos de testes, tipagem, lint, segurança ou E2E falhem.

### Story 12.1: Workflow de PR Gate — Onda 1 (Backend Unit/IT, Frontend, Landing), Cache Base e Auditoria Completa

As a Mantenedor protegendo a branch `main`,
I want um workflow no GitHub Actions executando automaticamente em cada PR a Onda 1 completa (unitários, integração com PostgreSQL real via Testcontainers, frontend web, landing page e auditoria completa de segurança dos 3 pacotes entregáveis) com aquecimento de cache base e agregador inicial `CI Gate`,
So that nenhum código quebrado ou vulnerável passe para a `main` e nenhum PR `planning/*` ou docs-only sofra deadlock.

**Acceptance Criteria:**

**Given** um Pull Request aberto ou atualizado visando a branch `main` (com `.gitignore` substituindo `.github/` por `.github/*` + `!.github/workflows/`, `aureus-backend-api/pom.xml` migrado para `<nvdApiKeyEnvironmentVariable>NVD_API_KEY</nvdApiKeyEnvironmentVariable>` conforme `AD-26`, `aureus-scripts/run-security-audit.sh` com permissão `100755` e vulnerabilidades `high`/`critical` em `aureus-frontend-web/package-lock.json` e `aureus-landing-page/package-lock.json` previamente saneadas via `npm audit fix` não-destrutivo em commit `chore(deps):` dedicado conforme `../specs/spec-epico-12/security-audit-and-governance.md`)
**When** o GitHub Actions dispara `.github/workflows/ci-pr-gate.yml` (sem `paths:` no gatilho `on.pull_request`, `runs-on: ubuntu-24.04`, `permissions` mínimas `contents: read` no topo e `pull-requests: read` apenas em `changes`, `concurrency` por PR com `cancel-in-progress: true`, Actions Node 24 `checkout@v7`/`setup-java@v6`/`setup-node@v7`/`cache@v6`/`upload-artifact@v7`/`dorny/paths-filter@v4` REST-only, e `.github/workflows/ci-cache-warm.yml` read-only aquecendo Maven base, npm por pacote e NVD diário às `06:17 UTC` / `03:17 BRT` via cron `17 6 * * *` com `-Psecurity-audit` `update-only` em `refs/heads/main`, conforme `../specs/spec-epico-12/SPEC.md`, `ci-workflows-and-budgets.md` e `AD-22`–`AD-24`, `AD-26`)
**Then** a Onda 1 executa em paralelo conforme as 4 saídas de `changes` (`backend`, `frontend`, `landing`, `security` restrito aos 3 pacotes entregáveis + `run-security-audit.sh` + `.github/workflows/**`, mantendo `planning/*`/docs-only todos `false`), com `timeout-minutes` em step 3–5 min abaixo do envelope do job, uploads de falha com `retention-days: 7` + `if-no-files-found: warn` e caches segregados por pacote/job: `backend-unit` (`./mvnw -B test`), `backend-it` (`./mvnw -B verify -Pintegration-test -Dtest='!*' -Dsurefire.failIfNoSpecifiedTests=false` com Testcontainers e upload de relatórios Surefire/Failsafe em falha), `frontend-web` (`npm ci`, `lint`, `test`, `build`), `landing-page` (`npm ci`, `lint`, `test`, `build` autônomo) e `security-audit` (invocando `run-security-audit.sh --ci --audit-level=high --data-dir="$HOME/.cache/owasp-dependency-check-data" --nvd-valid-hours=24` cobrindo os 3 pacotes entregáveis sem `aureus-e2e/`, com `AUDIT_FAILED` acumulado, flags `-l`/`--landing-only` e `--skip-*`, rejeição de exclusivas conflitantes e de `--skip-update` em `--ci`, fail-closed para diretórios/manifestos ausentes e validação fail-fast de `secrets.NVD_API_KEY` no início verificada em `SA-1`–`SA-12`, `failBuildOnCVSS=0` + supressões, `npm audit` direto em `package-lock.json`, cache NVD salvo apenas se `dependency-check-report.json` existir e upload HTML/JSON em falha)
**And** o job agregador inicial `ci-gate` (`name: CI Gate`, `if: always()` sem `!cancelled()`, com prova anti-burla de skip) consolida `changes` e os 5 jobs da Onda 1 retornando status conclusivo sem deadlock (garantindo que qualquer falha retorne saída não-zero e que `run-unit-tests.sh` permaneça exclusivo do inner loop local).

### Story 12.2: Gate E2E Playwright (Onda 2), Wiring Final do `CI Gate`, GitHub Ruleset na `main` e Documentação

As a Mantenedor garantindo integridade ponta a ponta contínua,
I want adicionar a Onda 2 com o recorte PR Gate Playwright (Desktop Chromium + Mobile WebKit) ao `ci-pr-gate.yml` com upload de traces/logs em falha, integrá-la ao agregador único `CI Gate` e ativar o GitHub Ruleset solo-dev na `main`,
So that regressões de interface ou integração bloqueiem o merge com diagnóstico imediato e sem deadlocks nem bypass silencioso.

**Acceptance Criteria:**

**Given** um PR para `main` acionando `e2e` em `changes` (`aureus-backend-api/**`, `aureus-frontend-web/**`, `aureus-e2e/**`, `docker-compose.e2e.yml` ou `.github/workflows/**`, nunca em alteração exclusiva de `aureus-landing-page/**`) após a conclusão da Onda 1 aplicável
**When** a Onda 2 `e2e-playwright` executa (`needs: [changes, backend-unit, frontend-web]` com `if` seguro contra skip para rodar direto quando só `aureus-e2e/**` mudar e sem esperar `backend-it`, em `ubuntu-24.04` / Node 24 LTS, cache `restore`/`save` sob chave literal `playwright-<runner.os>-<versao-exata>` compartilhada com `ci-cache-warm.yml` + `npx playwright install-deps chromium webkit` sempre, `E2E_PORT=18088`, `OIDC_PORT=18089`, `docker compose -f docker-compose.e2e.yml up -d --build --wait --wait-timeout 240` sem cache Docker Buildx na V1 e com healthcheck no gateway Nginx per `AD-9` e `../specs/spec-epico-12/ci-workflows-and-budgets.md`)
**Then** o script Compose-free `npm run test:ci` em `aureus-e2e/` (`AD-10`, `AD-25`, soma de timeouts de step `27` min contra job `32` min) executa exclusivamente o recorte PR Gate selado (`Desktop Chromium 1280x800` + `Mobile WebKit 390x844`: `P0` + `P1` + `9.2-PERF-001` + `viewport-fit=cover`/`100dvh` + smokes demo `10.1-E2E-001`, `10.1-E2E-002`, `10.2-E2E-001`), captura `docker-compose.log` + publica `playwright-report/` (`open: 'never'`) e `test-results/` (traces, screenshots, vídeos e `results.xml`) via `actions/upload-artifact@v7` (`retention-days: 7` e `if-no-files-found: warn`) em `if: failure()`, e sempre executa `docker compose -f docker-compose.e2e.yml down -v` (`if: always()`)
**And** `ci-gate` (`name: CI Gate`, `if: always()` sem `!cancelled()`, com prova anti-burla de skip cobrindo todas as 5 saídas de `changes` e os 6 jobs operacionais) atua como **único status check obrigatório** em um **GitHub Ruleset solo-dev na `main`** (`AD-27`: PR obrigatório com `required_approving_review_count: 0`, `context: "CI Gate"` com `integration_id: 15368`, `strict_required_status_checks_policy: true`, bloqueio de force-push/deleção, `bypass_actors: []` e fronteira limpa com zero segredos/ações de produção do Épico 13), validado empiricamente em `PR-1`–`PR-5` + verificação reproduzível (`gh api`) e documentação atualizada em `aureus-docs/architecture/testing.md`, `aureus-docs/por-que-o-projeto-e-assim.md` e `CONTRIBUTING.md` conforme `../specs/spec-epico-12/security-audit-and-governance.md`.

---

## Epic 13: CD & Produção (Hostinger KVM1 + Vercel)

Colocar a V1 completa no ar com arquitetura reproduzível e deploy contínuo via GitHub Actions: Landing Page (`aureus.guilhermepagio.com` -> `.com.br`) e App React (`aureus.guilhermepagio.dev`) na **Vercel**, e API Spring Boot + PostgreSQL + proxy TLS na **Hostinger KVM1** servindo sob `aureus.guilhermepagio.dev/api`.

### Story 13.1: Containerização de Produção (Reuso do `Dockerfile` Multi-Stage + `docker-compose.prod.yml` para KVM1)

As a Operador rodando backend e banco em uma VPS Hostinger KVM1,
I want reutilizar o `aureus-backend-api/Dockerfile` multi-stage enxuto (introduzido no Épico 9) e orquestrar API + PostgreSQL + proxy reverso TLS Caddy via `docker-compose.prod.yml`,
So that o ambiente de produção seja reproduzível, seguro e caiba confortavelmente nos 4 GB de RAM da KVM1 com backups lógicos e rollback viável.

**Acceptance Criteria:**

**Given** os arquivos de containerização de produção no repositório (`aureus-backend-api/Dockerfile` compartilhado de `C-3`, `<finalName>app</finalName>` em `aureus-backend-api/pom.xml` coordenado com o `Dockerfile` conforme `AD-16`/`AD-28`, `docker-compose.prod.yml` na raiz, `aureus-deploy/kvm1/caddy/Caddyfile` e `aureus-deploy/kvm1/.env.example`)
**When** o stack é validado e iniciado em `/opt/aureus` na VPS Hostinger KVM1 (dedicada, `1 vCPU`, `4 GB RAM`, portas `80`/`443` livres)
**Then** o `Dockerfile` compila/empacota com Java 21 sem expor ferramentas de build na imagem final, roda com usuário não-root (sem dependências/perfis de teste) e mantém `docker-compose.e2e.yml` verde
**And** o `docker-compose.prod.yml` orquestra exatamente 3 serviços em rede Docker bridge privada IPv4 RFC1918 (`172.28.0.0/24`) sem `build:` na VPS conforme `../specs/spec-epico-13/kvm1-sizing-and-operations.md`: `caddy:2.11-alpine` (`256M`, único com portas TCP `80`/`443`, diretório `./aureus-deploy/kvm1/caddy:/etc/caddy:ro` evitando desacoplamento de inode, volumes persistentes `/data`/`/config`, fail-fast `:?`), `backend` (`1536M`, imagem imutável do GHCR sem `ports:`, 7 env vars de `C-2`, `FORWARD_HEADERS_STRATEGY=native`, `SERVER_SERVLET_SESSION_COOKIE_{SECURE=true,HTTP_ONLY=true,SAME_SITE=lax}`, HikariCP `maximum-pool-size=8` / `minimum-idle=2`, `JAVA_TOOL_OPTIONS="-Xms512m -Xmx896m -XX:+UseG1GC -XX:+ExitOnOutOfMemoryError"` e healthcheck não-JVM em `/actuator/health`) e `postgres:16-alpine` (`1024M`, sem `ports:` — porta `5432` fechada para a internet e host, volume persistente, `healthcheck` `pg_isready`, `shm_size: 256m`, `shared_buffers=256MB`, `effective_cache_size=768MB`, `work_mem=4MB`, `maintenance_work_mem=64MB` e `max_connections=40`), totalizando `2816 MB` (`2.75 GB < 3 GB`), com rotação de logs JSON (`10m` × `5`), swap `2 GB` (`vm.swappiness=10`), UFW `22/80/443`, `pg_dump -Fc` diário às `06:30 UTC` (`14` dias) + pré-deploy (`10` dumps) e disciplina Flyway expand-contract (`AD-28`).

### Story 13.2: Roteamento e Contrato OAuth2/Cookies para `aureus.guilhermepagio.dev/api` entre Vercel e KVM1

As a Arquiteto garantindo login Google e cookies `HttpOnly` em produção HTTPS,
I want fechar o roteamento da Vercel para a KVM1 via `aureus-frontend-web/vercel.ts` e `Caddyfile` cobrindo `/api/*` e `/login/oauth2/code/*` com segredo de origem e preservando o host público `aureus.guilhermepagio.dev`,
So that `AUREUS_SESSION` (`SameSite=Lax`, `Secure`), `JSESSIONID`, `XSRF-TOKEN` e o redirect do Google OAuth2 funcionem sem erro de origem, protocolo, bypass direto à VPS ou spoofing de headers em `.dev`.

**Acceptance Criteria:**

**Given** o aplicativo hospedado na Vercel em `https://aureus.guilhermepagio.dev` (`aureus-frontend-web/vercel.ts` usando `@vercel/config` `^0.16.5` + `@vercel/routing-utils` `^6.6.6` com `"overrides": { "path-to-regexp": "6.3.0" }` para manter `AD-26` verde, incluído em `tsconfig.node.json` sem `vercel.json` paralelo, e `.vercel/` no `.gitignore`) e o backend atrás do Caddy TLS na KVM1 (`api.aureus.guilhermepagio.dev` com DNS direto sem proxy MITM)
**When** o usuário acessa `/login`, `/demonstracao/*`, inicia login com Google ou navega pelas rotas `/api/v1/*`
**Then** `aureus-frontend-web/vercel.ts` declara exclusivamente `git: { deploymentEnabled: false }` e `routes: [...]` ordenados conforme `../specs/spec-epico-13/routing-origin-auth-and-testing.md` (5 cabeçalhos de segurança sem CSP na V1, cache imutável em `/assets/(.*)` e `^/(?:index\.html)?$` `no-cache` com `continue: true` → proxies `/api/(.*)` e `/login/oauth2/code/(.*)` injetando `x-aureus-origin-secret` via `deploymentEnv('AUREUS_ORIGIN_SECRET')` expandido server-side → `{ handle: 'filesystem' }` → fallback SPA `/index.html` com `no-cache`, sem capturar `/assets/*`, `/api` ou `/login/oauth2/code`), validado pela matriz Vitest `R1`–`R10` (`normalizeRoutes`) e `tsc -b`
**And** `aureus-deploy/kvm1/caddy/Caddyfile` bloqueia `/actuator*` via `handle @actuator` antes de `handle @valid_origin`, exige igualdade exata via CEL `{http.request.header.X-Aureus-Origin-Secret}` (suportando rotação zero-downtime com `AUREUS_ORIGIN_SECRET_PREVIOUS`, retornando `403` sem segredo válido), restringe encaminhamento a `/api/*` e `/login/oauth2/code/*`, remove o segredo antes do upstream e sobrescreve literalmente `Host`/`X-Forwarded-Host: aureus.guilhermepagio.dev`, `X-Forwarded-Proto: https` e `X-Forwarded-Port: 443` sobre `RemoteIpValve` restrito aos `internalProxies` RFC1918 padrão (sem abrir `trustedProxies`), garantindo `AUREUS_SESSION`, `JSESSIONID` e `XSRF-TOKEN` host-only `Secure` em HTTPS same-origin sem CORS ou Mixed Content (`AD-29`, `AD-32`).

### Story 13.3: Pipeline de Deploy Contínuo (CD), Landing Isolada na Vercel, Segredos e GitHub Releases

As a Mantenedor publicando atualizações após aprovação na `main`,
I want workflows de CD separados no GitHub Actions que implantem automaticamente na Hostinger KVM1 (GHCR + SSH nativo) e na Vercel (App `.dev` e projeto isolado da Landing `.com.br`) além de um workflow de GitHub Releases vinculado às tags prefixadas da `AD-16`,
So that toda evolução mergeada chegue à produção de forma repetível, segura, reversível e com verificação automática de saúde pós-deploy.

**Acceptance Criteria:**

**Given** um merge aprovado na branch `main` com o `CI Gate` do Épico 12 verde e os segredos de produção isolados no GitHub Environment `production` (`deployment_branch_policy` restrito à `main`), `/opt/aureus/.env` (`chmod 600`, usuário `deploy`, SSH `ed25519` sem `root`/senha) e Vercel Production Env Vars (zero segredos versionados no Git)
**When** os workflows separados em `push` para `main` (`cd-backend.yml`, `cd-frontend-web.yml`, `cd-landing-page.yml`, em `ubuntu-24.04` com Actions Node 24 e `concurrency` `cancel-in-progress: false`, fora do Ruleset e sem reutilizar `CI Gate`) ou `.github/workflows/release.yml` (em push de tags `backend-v*`/`web-v*`/`landing-v*` protegidas por GitHub Tag Ruleset contra `deletion`, `non_fast_forward` e `update`) são acionados
**Then** `cd-backend.yml` (timeouts `22`/`26` min, `--wait-timeout 180`), `cd-frontend-web.yml` (`11`/`15` min), `cd-landing-page.yml` (`11`/`15` min) e `release.yml` (`7`/`10` min) operam conforme `../specs/spec-epico-13/cd-workflows-releases-and-runbook.md`: `cd-backend.yml` valida offline (`docker compose config` + `caddy validate` em 2 passagens), publica imagem imutável `sha-<github.sha>` no GHCR (pulando build quando `workflow_dispatch` receber `image_tag`; retenção permanente de `backend-v*` + tag ativa e últimas `10` `sha-*` com limpeza manual periódica sob demanda na V1), sincroniza via `scp` com snapshot prévio dos 3 artefatos + `pg_dump -Fc` condicional pré-deploy + pre-pull + `--env-file .env --env-file .image.env` + `caddy reload --force`, executa smokes autocontidos na KVM1 (`/actuator/health` interno `UP`, público `!= 200`, `api.` `403` sem segredo e `401` com segredo local no SSH via stdin) com rollback atômico dos 3 artefatos em falha e smoke cruzado `.dev/api/v1/auth/me == 401` (com modo `bootstrap=true` na ordem `cd-backend` → `cd-frontend-web` → `cd-landing-page`)
**And** `cd-frontend-web.yml` e `cd-landing-page.yml` publicam via Vercel CLI `69.10.0` a partir da raiz (`vercel pull`/`build`/`deploy --prebuilt --prod` sem cachear `.vercel/`), adicionando `"git": { "deploymentEnabled": false }` e `"headers"` (5 cabeçalhos de segurança sem CSP, cache imutável em `/assets/(.*)` e `no-cache` em `/` e `/index.html`) em `aureus-landing-page/vercel.json` (mantendo Suíte S6 verde) com validação `curl -I` de `308` em `.com/` e subpath+query (`AD-30`, `AD-31`), o protocolo de rotação zero-downtime de `AUREUS_ORIGIN_SECRET` recria o container `caddy` (`AD-32`), o runbook único de 15 etapas (`fail2ban` opcional, `gh api` do Environment `production` + Tag Ruleset, bump `1.0.0`, drill `pg_dump`, uptime externo e smoke manual do login Google real) valida produção, `release.yml` publica GitHub Releases (`--latest=false`) com re-tag GHCR sem rebuild (`docker buildx imagetools create`) e notas filtradas por diretório sobre `PREVIOUS_TAG` em ordenação numérica SemVer (`AD-33`), e `aureus-docs/` + `CONTRIBUTING.md` são sincronizados no fechamento.


