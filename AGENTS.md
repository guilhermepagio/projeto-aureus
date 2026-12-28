<!-- bmad:context -->
<!-- Verified 2026-12-27 against a3c7b02. Managed by bmad-project-context; edits inside this block are replaced on refresh. Keep anything you want preserved outside the markers. -->

## projeto-aureus

Aureus é uma plataforma fullstack de finanças pessoais, desenvolvida até então como portfólio pessoal (sem fins comerciais no momento) e mantida por um desenvolvedor solo em Português BR. A base implementada (Épicos 1 a 7) usa Java 21 + Spring Boot 4.1.1 + PostgreSQL 16/Flyway em `aureus-backend-api/` e React 19 + Vite 8 + Tailwind CSS v4 + Zustand + TanStack Query em `aureus-frontend-web/`. Planejamento, arquitetura e specs vivem em `_bmad-output/`, e a documentação humana em `aureus-docs/`.

## Policy

- Nunca faça push direto em `main`; toda mudança entra por Pull Request a partir de `planning/`, `feature/` ou `hotfix/`, com commits em Conventional Commits em português, minúsculas e verbos no presente (`CONTRIBUTING.md`).
- Nunca versione segredos nem `.env` reais; use apenas templates `.env.example` (ex.: `aureus-backend-api/.env.example`) e nunca adicione valores default às 7 variáveis obrigatórias de `aureus-backend-api/src/main/resources/application.yaml` (travado por `ApplicationYamlContractTest`).
- Nunca altere `aureus-backend-api/src/main/resources/db/migration/V1__init.sql` (consolidada e travada por `IndexMigrationIT`) nem o histórico em `_bmad-output/implementation-artifacts/archive/`; toda evolução de schema exige nova migração incremental (`V2__...`) sob `ddl-auto=validate`.
- Nunca adicione npm workspaces na raiz nem crie pastas principais fora da convenção `aureus-*`; cada subprojeto mantém seu próprio manifesto e lockfile.
- Não trate como existentes pastas ou pipelines planejados apenas para a Fase 2 (`aureus-e2e/`, `aureus-landing-page/`, `aureus-deploy/`, `docker-compose.e2e.yml`, `docker-compose.prod.yml`, `.github/workflows/`); consulte os contratos planejados em `_bmad-output/planning-artifacts/architecture/architecture-projeto-aureus-docs-2026-08-14/ARCHITECTURE-SPINE.md` e `_bmad-output/specs/spec-epico-8/` a `spec-epico-13/`.

## Where things are

- Ordem de execução dos Épicos 8 a 13 e estado atual: `_bmad-output/planning-artifacts/roteiro-epicos-v1-finalizacao.md` e `_bmad-output/implementation-artifacts/sprint-status.yaml`.
- Antes de implementar qualquer história dos Épicos 8 a 13, leia `SPEC.md` e `stories.yaml` em `_bmad-output/specs/spec-epico-<N>/` junto ao `ARCHITECTURE-SPINE.md`.
- Rotas canônicas e segurança no backend (`aureus-backend-api/src/main/java/com/guilhermepagio/aureus/backend/`): `controller/ApiPaths.java`, `security/SecurityConfig.java` e `security/SessionCookieSupport.java`.
- Endpoints, cliente HTTP e ciclo de idempotência no frontend (`aureus-frontend-web/src/`): `services/apiEndpoints.ts`, `services/apiClient.ts` e `hooks/useIdempotencyKey.ts`; formulários de movimentação compartilham `aureus-frontend-web/src/components/MovimentacaoForm/`.
- Racional arquitetural e pirâmide de testes: `aureus-docs/por-que-o-projeto-e-assim.md` e `aureus-docs/architecture/testing.md`.

## Running and verifying

- Runtimes declarados: Java 21 (`aureus-backend-api/pom.xml`, Maven Wrapper `3.9.16`) e Node 24 LTS (`@types/node ^24` em `aureus-frontend-web/package.json` e `ARCHITECTURE-SPINE.md`).
- Validação rápida obrigatória antes de PR (sem Docker, ~20–30s; também acionada por `.githooks/pre-push`): `./aureus-scripts/run-unit-tests.sh`.
- Ao alterar JPA, Flyway, SQL nativo, idempotência ou segurança, rode a suíte completa com Docker ativo: `./aureus-scripts/run-unit-tests.sh --with-integration`.
- Em `aureus-backend-api/`, `./mvnw verify` sozinho pula todos os `*IT.java` (`skipITs=true` por padrão); rode `./mvnw verify -Pintegration-test`, ou para um único IT `./mvnw verify -Pintegration-test -Dit.test=MultiTenancyIT -Dtest='!*' -Dsurefire.failIfNoSpecifiedTests=false`.
- Em `aureus-frontend-web/`, rode teste isolado com `npm test -- <caminho>` (não `npx vitest run <caminho>`, pois 21 dos 27 arquivos não declaram `@vitest-environment jsdom` e falham em `node`); `npm run build` (`tsc -b`) não checa tipos em `*.test.*`/`*.spec.*` (`tsconfig.app.json` os exclui).
- Auditoria local de CVEs (fora do `pre-push`): execute `bash aureus-scripts/run-security-audit.sh` (o arquivo hoje está sem bit `+x`, e no modo combinado mascara falha de `npm audit` — rode `--frontend-only` separado até a correção da Story 12.1).

## Conventions that differ from defaults

- Multi-tenancy: toda nova entidade de negócio estende `TenantAwareEntity` (`@TenantId`), mas queries `nativeQuery = true` e o JDBC de `IdempotencyService` ignoram `@TenantId` e exigem `WHERE usuario_id = :usuarioId` explícito; como `CurrentTenantIdentifierResolverImpl` retorna `"public"` fora de `TenantContext`, nunca persista entidade JPA sem tenant ativo (exija contexto autenticado ou tenant explícito).
- Rotas e auth: negócio e sessão usam `/api/v1/...` (`ApiPaths` / `API_ENDPOINTS`), enquanto `/api/oauth2/authorization/**`, `/login/oauth2/code/**`, `/actuator/health` e `/error` ficam fora de `/v1`; JWT trafega apenas no cookie `HttpOnly` `AUREUS_SESSION` pareado a CSRF (`XSRF-TOKEN`/`X-XSRF-TOKEN`), nunca em `localStorage`.
- Idempotência: os 6 `POST`s de criação em `/api/v1` exigem `Idempotency-Key` UUID via `AbstractIdempotentCrudController` e `useIdempotencyKey` sem retry automático em `POST`; `PUT`, `DELETE`, `GET` e `POST /api/v1/auth/logout` ficam isentos.
- Logs de escrita nos 6 services usam `TransactionAfterCommitExecutor` (apenas após commit, nunca registrando valores monetários, descrições, tokens ou PII).
- Frontend: toda chamada HTTP passa por `apiClient.ts` (não `fetch` direto); para datas `YYYY-MM-DD`, nunca use `new Date('YYYY-MM-DD')` (desloca 1 dia em UTC-3) — use `split('-')` ou `new Date(iso + 'T00:00:00')`; `tsconfig.app.json` exige `import type` (`verbatimModuleSyntax`) e proíbe `enum`/parameter properties (`erasableSyntaxOnly`).

## Known pitfalls

- `JwtAuthenticationFilter` executa antes de `CsrfFilter` (para popular o MDC em rejeições CSRF `403`) e pula leitura de cookie em `/login/oauth2/code/**` (evita conflito com sessão antiga no callback OAuth2); mantenha essa ordem e essa exclusão.
- Documentos antigos do histórico citam pastas sem prefixo (`backend-api/`, `scripts/`) e migrações `V2`–`V4`; use apenas os caminhos `aureus-*` e trate `V1__init.sql` como única migração atual.
- Mantenha Java 21 (Java 25 foi descartado por incompatibilidade JEP 513 com Lombok) e terminação `LF` em `*.sh`, `.githooks/*`, `mvnw` e `.mvn/jvm.config` (`.gitattributes`, após falhas de `CRLF`).

<!-- /bmad:context -->

## Design workflow (Paper MCP — trava obrigatória pré-código)

- **Regra de parada obrigatória:** NUNCA escreva código para histórias ou tarefas que criam novas telas, novos estados visuais ou mudanças estruturais de layout — em especial **Épico 8**, **Épico 10**, **Épico 11** e futuras interfaces da V2 — sem antes verificar em `aureus-docs/design/README.md` e confirmar com o mantenedor que os mockups de alta fidelidade correspondentes foram criados e aprovados no Paper (`projeto-aureus/web/`, organizado por plataforma/tema como `web/desktop/Tema Claro`, `web/mobile/Tema Claro` e `Landing Page`).
- **Dispensa exclusiva do humano:** a etapa do Paper só pode ser dispensada mediante **autorização explícita do usuário (humano)** naquela demanda/sessão; o agente **não tem autonomia** para decidir pular o Paper por conta própria (nem por pressa, conveniência, cota ou suposição de simplicidade).
- Se os mockups ainda não existirem ou não estiverem aprovados (e não houver dispensa explícita do usuário humano): em sessões interativas, **PARE antes de codar** e conduza primeiro a etapa visual no Paper (1 tela representativa por molde estrutural para economizar a cota semanal do plano gratuito do MCP), exportando os WebPs para `aureus-docs/design/mockups/` e atualizando `aureus-docs/design/README.md`; em execuções autônomas (`bmad-build-auto`), acione `HALT` com status `blocked` (salvo dispensa humana explícita pré-registrada no comando da rodada ou na spec da história).
- **Fonte de verdade pós-merge:** antes do código, o Paper é o contrato visual; após o merge na `main`, o código em produção passa a ser a fonte de verdade (atualize o Paper apenas em mudanças estruturais de layout ou telas novas). Os overrides correspondentes do BMad vivem em `_bmad/custom/` (`bmad-build.toml`, `bmad-build-auto.toml`, `bmad-agent-dev.toml`, `bmad-ux.toml`, `bmad-agent-ux-designer.toml`, `bmad-spec.toml`).
