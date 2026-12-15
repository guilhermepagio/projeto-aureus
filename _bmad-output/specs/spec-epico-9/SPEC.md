---
id: SPEC-epico-9
companions:
  - ../../planning-artifacts/architecture/architecture-projeto-aureus-docs-2026-08-14/ARCHITECTURE-SPINE.md
  - ../../test-artifacts/test-design-epic-9.md
  - ../spec-epico-8/SPEC.md
  - ../../../aureus-docs/architecture/testing.md
  - ../../../aureus-docs/por-que-o-projeto-e-assim.md
sources:
  - ../../planning-artifacts/roteiro-epicos-v1-finalizacao.md
  - ../../planning-artifacts/epics.md
---

> **Contrato canônico.** Este SPEC e os arquivos em `companions:` formam o contrato completo para implementação, testes e validação do Épico 9. As fontes em `sources:` registram a rastreabilidade de planejamento. Derivado das decisões em `.memlog.md`.

# Épico 9 — Testes E2E com Playwright (Desktop e Mobile)

## Why

As três camadas atuais de teste (`*Test.java`, `*IT.java` e Vitest/`jsdom`) garantem domínio, persistência e componentes isolados, mas não validam em navegador real a integração ponta a ponta entre SPA responsiva (Épico 8), gateway HTTP, cookies `HttpOnly`, proteção CSRF, `Idempotency-Key`, cálculo na Consolidação e contratos visuais desktop/mobile (`< 768px`) sem depender do Google OAuth real (sujeito a CAPTCHA e limites de taxa). O Épico 9 institui o ambiente e a suíte E2E determinísticos em `aureus-e2e/` e `docker-compose.e2e.yml`, compartilha o `aureus-backend-api/Dockerfile` de produção com o Épico 13 e registra a nova arquitetura de 4 camadas em `aureus-docs/`.

## Capabilities

- **CAP-1 — Empacotamento único de produção da API (`C-3`, `AD-8`)**
  - **intent:** Empacotar a API backend em imagem de produção única e autocontida reutilizável tanto pelo ambiente E2E quanto pelo deploy em produção.
  - **success:** `aureus-backend-api/Dockerfile` e `aureus-backend-api/.dockerignore` constroem imagem multi-stage em Java 21 executando como usuário não-root, excluem `.env`, `.env.*`, `target/`, `.idea/` e `.vscode/`, aceitam parâmetros de JVM exclusivamente via `JAVA_TOOL_OPTIONS` e passam em healthcheck nativo não-JVM em `/actuator/health` sem alterar código Java, `application.yaml` ou migrações Flyway (`9.1-INFRA-001` verde).

- **CAP-2 — Harness E2E em mesma origem com Mock OIDC desacoplado (`FR59`, `AD-8`, `AD-9`, `AD-10`)**
  - **intent:** Executar a aplicação completa localmente e em CI com login OIDC determinístico e proxy em mesma origem, sem depender do Google OAuth real nem afetar o loop rápido de testes.
  - **success:** `docker-compose.e2e.yml` sobe `postgres:16-alpine` e `ghcr.io/navikt/mock-oauth2-server:7.0.2` com `condition: service_healthy` (sem assumir `curl`) antes do backend; o gateway `nginx:1.30-alpine` compila `aureus-frontend-web/` em build multi-stage autocontido, serve a SPA em `http://localhost:<E2E_PORT>` (padrão `18088`, fallback `/login`) e encaminha `/api/**` e `/login/oauth2/code/**` sem barra final preservando `Host`, `X-Forwarded-Proto`, `X-Forwarded-Host` e `X-Forwarded-Port` (`NGINX_ENVSUBST_FILTER` + `FORWARD_HEADERS_STRATEGY=native`); o Mock OIDC (`OIDC_PORT` padrão `18089`, split-horizon entre `http://mock-oidc:8080/default` e `http://localhost:<OIDC_PORT>/default/authorize`) autentica usuários inéditos/recorrentes e recusa `access_denied` via `loginPagePath` versionado (`9.1-INFRA-001`, `9.1-E2E-001`–`005`, `9.1-API-001`–`003`); o ciclo `docker compose up/down` fica encapsulado nos scripts locais (`test` limpo e `test:dev` persistente) mantendo `playwright.config.ts` agnóstico apontando para o endereço ativo e `./aureus-scripts/run-unit-tests.sh` inalterado (< 30s sem Docker).

- **CAP-3 — Isolamento multi-tenant determinístico e fixtures Playwright (`FR59`, `AD-10`, `AD-11`)**
  - **intent:** Garantir execução paralela e repetível dos testes E2E sem vazamento de dados entre usuários ou contaminação por tentativas anteriores.
  - **success:** `aureus-e2e/support/merged-fixtures.ts` centraliza `{ test, expect, log }` sobre `@seontechnologies/playwright-utils` (`apiRequest`, `interceptNetworkCall`, `network-error-monitor`, `recurse`) com a exceção documentada de `tenantAuth` efêmero por cenário e `retry` (sem `storageState` compartilhado) gerando `(sub, email)` únicos via `OAuth2LoginSuccessHandler`, e `aureusApi` garantindo `GET /api/v1/auth/me` antes de mutações para extrair `XSRF-TOKEN` (`X-XSRF-TOKEN`) e injetar `Idempotency-Key` UUID; `9.1-API-001`, `9.1-API-002` e execução paralela (`--repeat-each=3 --workers=2`) passam sem vazamento entre inquilinos nem `403`/`400` indevidos.

- **CAP-4 — Suíte E2E Desktop cobrindo jornadas financeiras, matriz 24m e skeletons (`FR60`, `Story 9.2`)**
  - **intent:** Validar de ponta a ponta em navegador desktop real os fluxos financeiros críticos, cálculos, integridade referencial, idempotência, consolidação de 24 meses e estados de carregamento.
  - **success:** Os cenários desktop (`9.2-E2E-001`–`008` com variante desktop de skeletons em `9.2-E2E-006`, mais `9.2-PERF-001` em `test-design-epic-9.md` com massa de referência pragmática, ex.: ~4 contas, ~8 categorias e ~40 movimentações em 24 meses) passam em `1280x800` sobre `SPEC-epico-8` sem `page.reload()`, cobrindo bloqueio `RequiresDependencies`, CRUD das 6 entidades com erro inline de `ON DELETE RESTRICT` no `DeleteConfirmModal`, parcelamento (`N = 1` e `N > 1`) com preservação de `Idempotency-Key` após `503` simulado, sincronização de `selectedMonth` e `"Ver Todos"`, semântica nativa de `<table>` na matriz 24m (5 blocos, `0,0%`, `Sobra Retroativa Acumulada`, colapsos e barra acoplada), fallback `404` e skeletons `role="status"` sem `"Carregando..."`.

- **CAP-5 — Suíte E2E Mobile zero-overflow, skeletons mobile e perfis de execução (`FR60`, `Story 9.3`)**
  - **intent:** Validar em navegadores mobile reais (`< 768px`) toda a jornada financeira com zero rolagem horizontal, ergonomia de overlays, skeletons e navegação mensal exclusiva por botões, com perfis de execução para suíte completa local e PR Gate.
  - **success:** Os cenários mobile (`9.3-E2E-001`–`005`, variante mobile de skeletons `UX-DR15` de `9.2-E2E-006` e `9.3-EXP-001` em `test-design-epic-9.md`) passam sobre `SPEC-epico-8` comprovando `document.documentElement.scrollWidth <= window.innerWidth` em `360x800` e `390x844` (todas as rotas e overlays: `Bottom Sheet`, `Picker Dialog`, `ActionMenu` acima da `Bottom Navigation` e `DeleteConfirmModal`), 3 variantes de `CRUD Mobile Card`, 4 `Data Block Card`s sem linhas zeradas, ausência de FAB e prova negativa de swipe horizontal; `aureus-e2e/` disponibiliza modos locais limpo (`test`) e persistente (`test:dev`) cobrindo os 24 cenários multi-resolução e o recorte PR Gate (`Desktop Chromium 1280x800` + `Mobile WebKit 390x844` com `P0` + `P1` incluindo skeletons desktop/mobile + `9.2-PERF-001` + contrato `viewport-fit=cover`/`100dvh`).

- **CAP-6 — Atualização da documentação canônica de engenharia (`aureus-docs/`)**
  - **intent:** Atualizar a documentação permanente de engenharia em `aureus-docs/` com a pirâmide de testes em 4 camadas e o racional arquitetural do ambiente E2E ao concluir o épico, refletindo apenas comandos e resultados reais validados.
  - **success:** Executada exclusivamente no encerramento do épico após validação das suítes, `aureus-docs/architecture/testing.md` evolui a pirâmide para 4 camadas (adicionando a Camada 4 E2E em `aureus-e2e/`), atualiza a Seção 4 com o histórico do adiamento V1 e os motivos da adoção controlada no Épico 9, atualiza a Matriz Qualitativa de Cobertura e o Guia Prático do Desenvolvedor Solo com os comandos reais de `aureus-e2e/` separados de `run-unit-tests.sh`; e `aureus-docs/por-que-o-projeto-e-assim.md` inclui `aureus-e2e/` na convenção `aureus-*` e registra os porquês de `C-3` (`Dockerfile` único), `AD-8` (Mock OIDC externo), `AD-9` (Nginx mesma origem + split-horizon), `AD-10` (isolamento fora do `pre-push`) e `AD-11` (isolamento por cenário/retry sem `TRUNCATE`).

## Constraints

- Proibido incluir dependências de mock, endpoints de atalho, perfil `e2e` (`application-e2e.yaml`), `SPRING_CONFIG_LOCATION` ou alterações em código Java, `application.yaml` e Flyway de `aureus-backend-api/`; parâmetros OIDC no E2E entram estritamente via variáveis de ambiente sobre `aureus-backend-api/Dockerfile` (`C-3`, `AD-8`).
- Origem canônica única `http://localhost:<E2E_PORT>` (proibido `127.0.0.1`) com portas padrão de 5 dígitos abaixo da faixa efêmera Linux (`E2E_PORT=18088`, `OIDC_PORT=18089`), `proxy_pass` sem barra final, `NGINX_ENVSUBST_FILTER`, `FORWARD_HEADERS_STRATEGY=native` e split-horizon OIDC (`http://mock-oidc:8080/default` interno vs `http://localhost:<OIDC_PORT>/default/authorize` no host, sem `host.docker.internal`) (`AD-9`, `test-design-epic-9.md`).
- Todos os artefatos Playwright, gateway Nginx E2E e templates Mock OIDC vivem isolados em `aureus-e2e/` (fora de `aureus-frontend-web/` e excluídos de `aureus-scripts/run-unit-tests.sh` e `.githooks/pre-push`); o container Nginx compila `dist/` em build multi-stage autocontido, proibindo bind-mount ou cópia de `node_modules/`, `dist/` e `.env*` do host (`AD-10`).
- O ciclo de vida do Docker Compose (`up --build`/`down -v` no modo `test` e subida persistente no modo `test:dev`) é orquestrado pelos scripts de `aureus-e2e/package.json` (ou script auxiliar), mantendo `playwright.config.ts` agnóstico apontando para `http://localhost:${E2E_PORT}` já ativo sem `webServer` gerenciando Docker.
- Proibido `TRUNCATE` global, `storageState` compartilhado (`tenantAuth` substitui `auth-session`), `page.waitForTimeout`, `page.route` em endpoints da aplicação, `test.only` e import direto de `test` de `@playwright/test` nos specs; todos os specs usam `aureus-e2e/support/merged-fixtures.ts` (`@seontechnologies/playwright-utils` em Node 24 LTS e `@playwright/test` `1.65.2`) e `aureusApi` enviando `X-XSRF-TOKEN` + `Idempotency-Key` (`AD-11`, `test-design-epic-9.md`).
- Recorte de execução (`test-design-epic-9.md`): PR Gate de código (para consumo no Épico 12) executa `P0` + `P1` + `9.2-PERF-001` + `viewport-fit=cover`/`100dvh` em `Desktop Chromium 1280x800` e `Mobile WebKit 390x844` (com skip de checks pesados em `planning/*`/docs-only); a suíte completa de 24 cenários multi-resolução (`360x800` Chromium, `390x844` Chromium/WebKit, `1280x800` Chromium e `prefers-reduced-motion`) roda localmente em modos `test` e `test:dev`; nenhum SLA numérico rígido é imposto antes da primeira medição empírica (meta operacional `< 15 min`).
- Governança de fases (`roteiro-epicos-v1-finalizacao.md`): esta especificação não altera `sprint-status.yaml` nem cria Dockerfile, Compose ou código Playwright; na Fase 2, o Épico 9 só inicia após fechamento de toda a Fase 1 (Épicos 8–13) e merge do Épico 8 na `main`, com confirmação dos seletores finais pós-Épico 8 (ex.: via `playwright-cli snapshot`) antes dos specs `9.2`/`9.3`, e atualização obrigatória de `aureus-docs/` exclusivamente ao encerramento do épico após validação das suítes.

## Non-goals

- Autenticação contra o Google OAuth 2.0 real (coberta apenas no smoke pós-deploy do Épico 13).
- Duplicação de testes unitários de parcelamento/consolidação ou matriz exaustiva de expiração/cross-tenant já cobertos nas Camadas 1–3 (`*Test.java`, `*IT.java`, Vitest).
- Testes de contrato Pact (`@seontechnologies/pactjs-utils`), pois frontend e backend implantam acoplados no mesmo monorepo.
- Alterações de código de negócio/API em `aureus-backend-api/` ou de UI/funcionalidades em `aureus-frontend-web/`, bem como acoplamento do Playwright em `aureus-scripts/run-unit-tests.sh` ou `.githooks/pre-push`.
- Simulador sem login `/demonstracao/*` (Épico 10), construção da Landing Page (Épico 11), workflows do GitHub Actions e branch protection (Épico 12), ou `docker-compose.prod.yml`/proxy TLS KVM1/rewrites Vercel (Épico 13).
- Modificar `sprint-status.yaml` ou criar código, Dockerfile, Compose ou testes nesta etapa de especificação (Fase 1).

## Success signal

- Após a entrega do Épico 8, `docker compose -f docker-compose.e2e.yml up --build` sobe `postgres` e `mock-oidc` saudáveis e a API de produção (`aureus-backend-api/Dockerfile`) sem perfil `e2e`; a suíte `aureus-e2e/` executa de ponta a ponta em `http://localhost:18088` com 100% dos cenários `P0` e `>= 95%` dos `P1` aprovados, mitigação comprovada de `R-001`–`R-005` (`0` vazamentos multi-tenant em reexecuções paralelas, `scrollWidth <= innerWidth` em `360x800` e `390x844`, skeletons sem `"Carregando..."` e idempotência preservada), `./aureus-scripts/run-unit-tests.sh --with-integration` sem regressão (`< 30s` no modo rápido) e `aureus-docs/architecture/testing.md` + `aureus-docs/por-que-o-projeto-e-assim.md` atualizados no encerramento com a pirâmide de 4 camadas e os porquês de `C-3` e `AD-8`–`AD-11`.

## Assumptions

- **A1 (CAP-4 / CAP-5):** Os cenários `9.2` e `9.3` assumem que a implementação do Épico 8 seguirá fielmente `SPEC-epico-8` (`md = 768px`, `viewport-fit=cover`, `<table>` nativa na 24m, cards CRUD, Consolidação mobile 1 mês/vez sem swipe e skeletons `role="status"`), com conferência dos seletores finais via `playwright-cli snapshot` antes da consolidação dos `.spec.ts`.
- **A2 (CAP-2):** O comando exato de healthcheck para `GET /isalive` dentro de `ghcr.io/navikt/mock-oauth2-server:7.0.2` será verificado na imagem real durante a Story `9.1` sem assumir `curl`.
- **A3 (CAP-4 / CAP-5):** Limiares numéricos rígidos de latência (`9.2-PERF-001`) e duração total do PR Gate permanecem em aberto até a primeira medição empírica na Fase 2 (`< 15 min` atua apenas como meta operacional).
