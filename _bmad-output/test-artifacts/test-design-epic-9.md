---
runScope: 'epic-level'
runKey: 'epic-9'
workflowStatus: 'completed'
totalSteps: 5
stepsCompleted:
  - 'step-01-detect-mode'
  - 'step-02-load-context'
  - 'step-03-risk-and-testability'
  - 'step-04-coverage-plan'
  - 'step-05-generate-output'
lastStep: 'step-05-generate-output'
nextStep: ''
lastSaved: '2026-12-08T01:10:00-03:00'
inputDocuments:
  - '_bmad-output/planning-artifacts/roteiro-epicos-v1-finalizacao.md'
  - '_bmad-output/planning-artifacts/epics.md'
  - '_bmad-output/planning-artifacts/architecture/architecture-projeto-aureus-docs-2026-08-14/ARCHITECTURE-SPINE.md'
  - '_bmad-output/specs/spec-epico-8/SPEC.md'
  - '_bmad-output/planning-artifacts/ux-designs/ux-aureus-product-2026-08-14/DESIGN.md'
  - '_bmad-output/planning-artifacts/ux-designs/ux-aureus-product-2026-08-14/EXPERIENCE.md'
  - 'aureus-docs/architecture/testing.md'
  - 'aureus-docs/por-que-o-projeto-e-assim.md'
  - '_bmad-output/test-artifacts/test-design-architecture.md'
  - '_bmad-output/test-artifacts/test-design-qa.md'
---

# Test Design: Epic 9 - Testes E2E com Playwright (Desktop e Mobile)

**Date:** 2026-12-07 (revisado e aprovado em 2026-12-08)
**Author:** Guilherme (com Murat — Master Test Architect)
**Status:** Aprovado para entrada no `[SPC] Spec` do Épico 9 (Fase 1 — Planejamento Completo)

---

## Executive Summary

**Scope:** Planejamento de testes em nível de épico (`epic-level`, `run_key: epic-9`) para o **Épico 9 — Testes E2E com Playwright (Desktop e Mobile)**, cobrindo `FR59`, `FR60`, `C-3`, `AD-8` a `AD-11` e Stories `9.1` a `9.3` sobre a aplicação responsiva planejada no Épico 8 (`SPEC.md`, `DESIGN.md`, `EXPERIENCE.md`).

**Risk Summary:**

- Total risks identified: 9
- High-priority risks (score ≥ 6): 5
- Critical categories: `SEC`, `TECH`, `DATA`, `BUS`

**Coverage Summary:**

- P0 scenarios: 6
- P1 scenarios: 11
- P2 scenarios: 5
- P3 scenarios: 2
- **Total:** 24 cenários atômicos, esforço estimado em **~36–58 horas** distribuídas em **~1,5–2,5 semanas** (incluindo infraestrutura `docker-compose.e2e.yml`, `aureus-backend-api/Dockerfile`, gateway Nginx `1.30-alpine`, `loginPagePath` do Mock OIDC, fixtures em `aureus-e2e/` e atualização documental em `aureus-docs/`).

**Confidence Assessment:**

- **Confidence:** 8/10
- **Rationale:** Baseado diretamente nos contratos arquiteturais aprovados (`C-3`, `AD-8`–`AD-11` em `ARCHITECTURE-SPINE.md`), nas rotas/headers reais de `SecurityConfig.java`, `AuthController.java`, `SessionCookieSupport.java`, `AbstractIdempotentCrudController.java`, `IdempotencyKeySupport.java`, `apiEndpoints.ts`, `apiClient.ts`, `useIdempotencyKey.ts`, e nos contratos de interface de `spec-epico-8/SPEC.md`, `DESIGN.md` e `EXPERIENCE.md`.
- **Unknowns (a resolver na implementação da Fase 2):**
  1. Utilitário exato disponível na imagem `ghcr.io/navikt/mock-oauth2-server:7.0.2` para o `healthcheck` de `GET /isalive` sem assumir `curl` (Story 9.1).
  2. Seletores finais (`role`, `aria-label` ou eventuais `data-testid`) dos novos cards mobile, tabela 24m nativa e skeletons após a implementação do Épico 8 em `aureus-frontend-web/`, a serem confirmados via `playwright-cli snapshot` antes da geração da suíte Playwright.

---

## Not in Scope

| Item | Reasoning | Mitigation |
| --- | --- | --- |
| **Autenticação real contra Google OAuth 2.0** | Sujeita a CAPTCHA, bloqueios anti-bot e limites de taxa em CI (`AD-8`, `testing.md`). | Substituída por `mock-oauth2-server:7.0.2` desacoplado via env vars em `docker-compose.e2e.yml` com `loginPagePath` customizado; fluxo real fica validado em smoke pós-deploy no Épico 13. |
| **Regras matemáticas puras de parcelas, centavos e resolver Hibernate** | Já garantidas com feedback em milissegundos na Camada 1 (`DespesaVariavelTest`, `ConsolidacaoServiceTest`, `CurrentTenantIdentifierResolverImplTest`). | Manter no E2E apenas validação ponta a ponta UI → API → DB → Consolidação sem duplicar casos combinatórios de arredondamento. |
| **Matriz exaustiva cross-tenant e expiração de 24h de `Idempotency-Key`** | Já cobertas com PostgreSQL real na Camada 2 (`MultiTenancyIT`, `IdempotencyIT`, `SecurityIT`, `IndexMigrationIT`). | E2E valida isolamento real entre 2 usuários no mesmo ambiente e contratos ativos de `XSRF-TOKEN` + `Idempotency-Key` através do proxy Nginx. |
| **Inclusão do Playwright em `aureus-scripts/run-unit-tests.sh` ou `.githooks/pre-push`** | Quebraria a regra de inner loop rápido (`< 30s`, sem Docker) estabelecida em `testing.md` e `AD-10`. | `aureus-e2e/` possui `package.json` e comandos dedicados acionados sob demanda localmente e no pipeline do Épico 12. |
| **Testes de contrato Pact (`@seontechnologies/pactjs-utils`)** | Frontend e backend residem no mesmo monorepo e implantam acoplados sob contrato único (`/api/v1`); não há fronteira independente de provedores/microsserviços (`AD-2`, gate de relevância de `pactjs-utils-mandate.md`). | Contrato REST JSON validado por DTOs tipados, `RestContractAndIntegrityIT` e fixtures `apiRequest` em `aureus-e2e/`. |
| **Simulador (`Épico 10`), Landing Page (`Épico 11`), Workflows CI (`Épico 12`) e Produção (`Épico 13`)** | Pertencem a épicos subsequentes na fila de planejamento e implementação (`roteiro-epicos-v1-finalizacao.md`). | Este Test Design define contratos e ganchos (`E2E_PORT`, `C-3`, artefatos em `aureus-e2e/`) compatíveis com consumo direto pelos Épicos 12 e 13. |

---

## Risk Assessment

### High-Priority Risks (Score ≥ 6)

| Risk ID | Category | Description | Probability | Impact | Score | Mitigation | Owner | Timeline |
| --- | --- | --- | :---: | :---: | :---: | --- | --- | --- |
| **R-001** | **SEC** | Contaminação ou colisão multi-tenant entre workers paralelos e reexecuções (`retry`) por reaproveitamento de `sub`/`email`, `storageState` compartilhado ou `TRUNCATE` global concorrente (`AD-11`). | 2 | 3 | **6** | `BrowserContext` limpo por cenário e `retry` gerando `(sub, email)` determinísticos únicos, zero `storageState` compartilhado, zero `TRUNCATE` global e teste dedicado de isolamento entre 2 usuários no mesmo Postgres. | QA / Dev | Story 9.1 (pré-suíte funcional) |
| **R-002** | **TECH** | Falha silenciosa do handshake OIDC, cookie `AUREUS_SESSION` ou proteção CSRF (`403`) por divergência de origem (`127.0.0.1` vs `localhost`), perda de `E2E_PORT` no proxy Nginx ou split-horizon incorreto (`AD-7`, `AD-8`, `AD-9`). | 2 | 3 | **6** | Variável compartilhada `E2E_PORT` em `http://localhost:<E2E_PORT>`, `proxy_pass` sem barra final + `NGINX_ENVSUBST_FILTER` + `FORWARD_HEADERS_STRATEGY=native`, `AUTHORIZATION_URI` na porta host e endpoints backend em `mock-oidc:8080`, validados por cenários P0 de sucesso, `access_denied`, logout e `XSRF-TOKEN`. | Dev / Arch | Story 9.1 |
| **R-003** | **TECH** | Quebra de empacotamento ou subida do harness (`C-3`, `AD-8`, `AD-10`): `SPRING_CONFIG_LOCATION` removendo `CurrentTenantIdentifierResolverImpl`, `JAVA_OPTS` ignorada, `HEALTHCHECK` Java estourando heap ou `curl` ausente no `mock-oidc`. | 2 | 3 | **6** | Uso estrito de env vars sobre `application.yaml`, `JAVA_TOOL_OPTIONS`, healthcheck nativo não-JVM em `/actuator/health`, `GET /isalive` compatível com a imagem `mock-oidc` e build multi-stage autocontido de `dist/` em `aureus-e2e/nginx/`. | Dev / Arch | Story 9.1 |
| **R-004** | **BUS** | Regressão mobile (`< 768px`) provocando rolagem horizontal (`scrollWidth > innerWidth`), obstrução de botões/menus pela `Bottom Navigation` ou reintrodução de swipe/FAB na UI real (`FR60`, `UX-DR18`, `SPEC.md`). | 2 | 3 | **6** | Asserção automática `scrollWidth <= innerWidth` em todas as rotas e overlays em `360x800` e `390x844`, verificação de posicionamento do `ActionMenu` no último card acima do rodapé e prova negativa explícita de swipe na Consolidação mobile. | QA / Frontend | Story 9.3 |
| **R-005** | **DATA** | Quebra ponta a ponta da idempotência nos 6 `POST`s (`Idempotency-Key` ausente/duplicada em retry de rede), divergência de `Sobra Retroativa Acumulada` / percentuais na Consolidação ou falha no bloqueio `ON DELETE RESTRICT` (`FR54`, `FR4`, `FR8`, `FR30`). | 2 | 3 | **6** | Cenários P0/P1 validando ciclo `useIdempotencyKey` na UI com erro transitório `503` simulado, contratos `400`/`200`/`422`/`409` via `apiRequest`, bloqueio inline de exclusão vinculada e fechamento contábil nos 24 meses (desktop) e 1 mês (mobile). | QA / Fullstack | Stories 9.1–9.2 |

### Medium-Priority Risks (Score 3–4)

| Risk ID | Category | Description | Probability | Impact | Score | Mitigation | Owner |
| --- | --- | --- | :---: | :---: | :---: | --- | --- |
| **R-006** | **OPS** | Flakiness por corrida entre carregamentos assíncronos (`GET /api/v1/auth/me`, skeletons, invalidação TanStack Query) e interações rápidas no Playwright. | 2 | 2 | **4** | Padrão network-first com `interceptNetworkCall` registrado antes da navegação, proibição de `waitForTimeout`, esperas explícitas de transição dos skeletons `role="status"` e monitoramento via `network-error-monitor`. | QA |
| **R-007** | **TECH** | Descasamento de seletores entre a especificação do Épico 8 (`<table>` nativa na matriz 24m, `CRUD Mobile Card`, skeletons) e o DOM final entregue na Fase 2. | 2 | 2 | **4** | Adotar locators semânticos por role/label acessível previstos em `EXPERIENCE.md` e executar inspeção via `playwright-cli snapshot` após o Épico 8 antes de implementar Stories `9.2` e `9.3`. | QA / Dev |
| **R-008** | **PERF** | Tempo excessivo da suíte E2E no PR (`> 15 min`) por login interativo repetido ou criação de massa via UI em vez de API seeding. | 2 | 2 | **4** | Restringir UI ao fluxo sob teste, semear pré-condições (`Contas`, `Categorias`, movimentações base) via `apiRequest` dentro do contexto do cenário e habilitar execução paralela segura por isolamento de tenant. | QA |

### Low-Priority Risks (Score 1–2)

| Risk ID | Category | Description | Probability | Impact | Score | Action |
| --- | --- | --- | :---: | :---: | :---: | --- |
| **R-009** | **OPS** | Contaminação de `run-unit-tests.sh` ou ausência da atualização documental em `aureus-docs/` ao final do Épico 9. | 1 | 2 | **2** | Manter `aureus-e2e/` isolado na raiz e incluir atualização de `testing.md` e `por-que-o-projeto-e-assim.md` como critério bloqueante de saída (Exit Criteria). |

### Risk Category Legend

- **TECH:** Riscos técnicos, integração entre containers, proxy reverso, empacotamento e seletores.
- **SEC:** Riscos de segurança, autenticação OIDC, cookies `HttpOnly`, CSRF e isolamento multi-tenant.
- **PERF:** Riscos de desempenho de execução da suíte e renderização sob volume.
- **DATA:** Riscos de integridade referencial, idempotência e consistência numérica financeira.
- **BUS:** Riscos de impacto direto na experiência do usuário desktop/mobile e contratos de UX.
- **OPS:** Riscos operacionais de ambiente, flakiness, manutenção e governança documental.

**Residual Risk:** Mesmo com Mock OIDC (`mock-oauth2-server:7.0.2`), características específicas do provedor Google real (telas de consentimento, latência externa e cabeçalhos HTTPS de produção na KVM1/Vercel) permanecem como risco residual externo ao Épico 9, mitigado pelos smoke tests de produção no Épico 13 (`ARCHITECTURE-SPINE.md` Deferred).

---

## NFR Planning

Este planejamento define os critérios mensuráveis e fontes de evidência esperadas para o Épico 9. A decisão formal `PASS` / `CONCERNS` / `FAIL` sobre evidências implementadas pertence ao workflow futuro `/bmad-testarch-nfr` (`nfr-assess`) após a execução da Fase 2.

| NFR Category | Requirement / Threshold | Risk Link | Planned Validation | Evidence Needed |
| --- | --- | --- | --- | --- |
| **Security** | Cookie `AUREUS_SESSION` (`HttpOnly`, `SameSite=Lax`, `Path=/`), CSRF double-submit (`XSRF-TOKEN` / `X-XSRF-TOKEN`) obrigatório em mutações, isolamento lógico `usuario_id` com zero vazamento entre tenants e limpeza total em logout/`401`. | R-001, R-002 | Testes API (`apiRequest`) validando `403` sem CSRF, `401` sem sessão e `404`/ausência entre 2 tenants reais; testes E2E de login sucesso, `access_denied`, logout e `401` em uso. | Relatório HTML/JUnit Playwright + traces de falha retidos (`test-results/`) + logs backend com `MDC` (`requestId`/`tenantId`) sem vazar JWT/PII. |
| **Reliability** | Idempotência nos 6 `POST`s de negócio (`400` chave ausente/inválida, `200` replay, `422` payload divergente, `409` conflito concorrente, reuso de UUID na UI após `503`); `docker-compose.e2e.yml` com boot determinístico via `service_healthy`; zero erro `4xx/5xx` silencioso em fluxos felizes. | R-003, R-005, R-006 | `network-error-monitor` ativo por padrão nos specs; testes de idempotência UI + API; verificação de `/actuator/health` e `/isalive` antes dos testes. | Relatório Playwright + artefato `network-errors.json` (vazio em fluxos felizes) + logs de saúde do Compose. |
| **Unknowns / Pendente de medição** | Limiares numéricos de latência da grade de 24 meses e duração total exata do gate no GitHub Actions sem teto rígido prévio (`< 15 min` como meta operacional); exceção de isolamento sem `storageState` (`AD-11`) aprovada pelo mantenedor em 2026-12-08. | Medição baseline na execução real da suíte no Épico 9 (incluindo `9.2-PERF-001` no PR de código, sujeito a revisão caso onere o runner) e calibração final no Épico 12. | Relatório JUnit XML (`results.xml`) + Trace Viewer Playwright + revisão de custos/tempos pós-Épico 9/12. |
| **Performance** | Portas padrão de 5 dígitos (`E2E_PORT=18088`, `OIDC_PORT=18089`) abaixo da faixa efêmera Linux (`32768–60999`); preservação do inner loop `run-unit-tests.sh` em **< 30s** e execução em 2 modos locais (`test` limpo e `test:dev` persistente). | R-008 | Verificação da suíte E2E nas portas `18088`/`18089`, medição de duração total no PR Gate (Desktop Chromium `1280x800` + Mobile WebKit `390x844`) e execução completa multi-resolução local. | JUnit XML (`results.xml`) com timings por spec + Trace Viewer Playwright do cenário `9.2-PERF-001` e medição de `run-unit-tests.sh`. |
| **Maintainability & UX Compliance** | Pacote `aureus-e2e/` isolado de `aureus-frontend-web/`, breakpoint `md = 768px`, `scrollWidth <= innerWidth` em `360x800` (local) e `390x844` (Chromium local + WebKit PR/local), `input >= 16px` no mobile, semântica nativa `<table>` no desktop e documentação atualizada em `aureus-docs/`. | R-004, R-007, R-009 | Fixture `assertNoHorizontalOverflow` acoplada às jornadas mobile, verificação de `specs` usando exclusivamente `merged-fixtures.ts` (`playwright-utils`) e revisão de `testing.md` + `por-que-o-projeto-e-assim.md`. | Relatório Playwright + diff revisado de `aureus-e2e/` e `aureus-docs/` + resultado `run-unit-tests.sh` inalterado. |

**Decisão de thresholds (2026-12-08):** Sem SLA numérico rígido antes da primeira medição real; `< 15 min` permanece como meta operacional para o PR Gate, enquanto `9.2-PERF-001` e WebKit Mobile (`390x844`) entram no gate de PR de código para validação prática inicial e eventual recalibração.

---

## Entry Criteria

- [x] **Gate de decisões de planejamento do Épico 9 aprovado (2026-12-08):** Portas 5 dígitos (`18088`/`18089`), recorte PR Gate (críticos + Mobile WebKit `390x844` + `9.2-PERF-001`, pulando `planning/*`) vs suíte completa local, exceção `tenantAuth` (`AD-11`) e medição empírica antes de tetos rígidos aprovados por Guilherme.
- [ ] **Gate da Fase 1 concluído:** Todos os passos de planejamento dos Épicos 8 a 13 marcados como `[x]` em `roteiro-epicos-v1-finalizacao.md` e registrados em `sprint-status.yaml` antes de abrir qualquer branch `feature/epico-*`.
- [ ] **Épico 8 implementado e aprovado na `main`:** Responsividade mobile (`< 768px`), cards nas 6 telas CRUD, Consolidação 1 mês/vez via botões sem swipe, tabela 24m semântica nativa e Loading Skeletons (`UX-DR15`) entregues em `aureus-frontend-web/`.
- [ ] **Harness E2E operacional (Story 9.1):** `aureus-backend-api/Dockerfile` + `.dockerignore`, `docker-compose.e2e.yml`, `aureus-e2e/nginx/` e `aureus-e2e/mock-oidc/login-page.html` subindo com `postgres` e `mock-oidc` `healthy` e backend respondendo `200` em `/actuator/health`.
- [ ] **Infraestrutura de fixtures pronta:** `aureus-e2e/package.json` instalado com `@playwright/test` (`1.65.2`) e `@seontechnologies/playwright-utils`, `support/merged-fixtures.ts`, helpers de login Mock OIDC, fixture API com `XSRF-TOKEN` + `Idempotency-Key` e factories com IDs únicos por cenário e tentativa (`retry`).
- [ ] **Inspeção pós-Épico 8 realizada:** Seletores reais de Desktop (`1280x800`) e Mobile (`360x800` / `390x844`) verificados contra a UI entregue (preferencialmente via `playwright-cli snapshot`) antes de consolidar os specs `9.2` e `9.3`.

## Exit Criteria

- [ ] **100%** dos cenários **P0** aprovados em execução limpa do zero (`docker compose -f docker-compose.e2e.yml up --build`) sem `test.only` nem skips sem justificativa.
- [ ] **≥ 95%** dos cenários **P1** aprovados, com eventuais falhas triadas e sem defeitos abertos de severidade alta/crítica.
- [ ] Todos os riscos de score **≥ 6** (`R-001` a `R-005`) com mitigação implementada e evidenciada em execução real.
- [ ] **0 regressões** nas Camadas 1–3 (`./aureus-scripts/run-unit-tests.sh --with-integration` verde e `< 30s` no modo rápido sem Docker).
- [ ] **Documentação canônica atualizada (obrigatório no fechamento do Épico 9):** `aureus-docs/architecture/testing.md` (pirâmide de 4 camadas, decisão adotada para E2E e comandos locais) e `aureus-docs/por-que-o-projeto-e-assim.md` (`aureus-e2e/`, `Dockerfile` único, Mock OIDC externo e isolamento por cenário/retry).
- [ ] Fontes de evidência NFR coletadas para futura avaliação em `/bmad-testarch-nfr` e rastreabilidade em `/bmad-testarch-trace`.

---

## Test Coverage Plan

> **Nota de prioridade:** `P0`, `P1`, `P2` e `P3` classificam **criticidade de negócio, risco e disponibilidade de contorno** — **não** definem o cronograma de execução no CI (definido na seção *Execution Strategy*). O foco da Camada 4 (E2E) evita duplicar testes unitários/componentes/Testcontainers já existentes nas Camadas 1–3.

### P0 (Critical)

**Criteria:** Bloqueia jornada central, segurança de sessão/multi-tenancy ou contrato estrutural V1 (`FR59`, `FR60`, `C-3`, `AD-8`–`AD-11`) sem contorno alternativo aceitável.

| Test ID | Requirement | Test Level | Risk Link | Notes |
| --- | --- | --- | --- | --- |
| `9.1-INFRA-001` | Subida do `docker-compose.e2e.yml` com `postgres` e `mock-oidc` `service_healthy` (sem `curl`), `aureus-backend-api/Dockerfile` sem perfil `e2e`/`SPRING_CONFIG_LOCATION`, `/actuator/health` `200` e Nginx servindo `dist/` em `http://localhost:<E2E_PORT>` | Infra / Smoke | R-002, R-003 | Prova que o ambiente replica produção (`C-3`, `AD-8`, `AD-9`) antes da suíte funcional. |
| `9.1-E2E-001` | Login OIDC interativo de usuário inédito na `loginPagePath` (`username` = `sub` único, `claims` com `email` único), emissão de `AUREUS_SESSION` (`HttpOnly`, `SameSite=Lax`) e `XSRF-TOKEN` após `GET /api/v1/auth/me` e entrada autenticada em `/` | E2E (Desktop) | R-001, R-002 | Valida `FR34`, `FR35`, `AD-7`, `AD-8` e `AD-9` no navegador real em mesma origem. |
| `9.1-API-001` | Isolamento determinístico multi-tenant por cenário e tentativa (`retry`) via `apiRequest` + `XSRF-TOKEN` + `Idempotency-Key` entre 2 usuários criados no Mock OIDC no mesmo PostgreSQL (sem `TRUNCATE` global, `zero-leakage` e `404` cruzado) | API (E2E Harness) | R-001, R-002 | Simula execução concorrente/retry garantindo inquilinos independentes (`AD-11`, `FR36`). |
| `9.2-E2E-001` | Golden Path Desktop (`1280x800`): `RequiresDependencies` bloqueia `/` e redireciona para criar Conta e Categoria com retorno automático, cria Receita Fixa + Despesa Variável parcelada (`N > 1`) e confirma atualização na Consolidação 24m (`<table>` nativa: blocos por Conta, Categorias R$/% e Resumo Geral) | E2E (Desktop) | R-005, R-007 | Valida integração ponta a ponta de `FR1`–`FR31`, `NFR3` e `NFR4` sem `page.reload()`. |
| `9.3-E2E-001` | Contrato universal Mobile (`360x800` e `390x844`): `document.documentElement.scrollWidth <= window.innerWidth` em `/login`, `RequiresDependencies`, `/` e nas 6 telas CRUD, inclusive com `Bottom Sheet`, `Picker Dialog`, `ActionMenu` e `DeleteConfirmModal` abertos; `Bottom Navigation` com 5 abas e ausência de FAB | E2E (Mobile) | R-004 | Contrato obrigatório de `FR55`, `FR60`, `UX-DR18` e `SPEC.md` (`CAP-1`–`CAP-3`). |
| `9.3-E2E-002` | Consolidação Mobile (`360x800` e `390x844`) 1 mês por vez: grade 24m ausente, 4 `Data Block Card`s na ordem (`Resumo Geral` no topo, `Receitas por Conta`, `Despesas por Conta`, `Despesas por Categoria` R$ + %), navegação por `<`, `Mês Ano`, `>`, `"Mês Atual"` e **prova negativa de swipe horizontal** | E2E (Mobile) | R-004, R-005 | Assegura troca mensal apenas por botões (`FR57`, `UX-DR14` revogado) e cálculo coerente no celular. |

**Total P0:** 6 cenários, ~14–22 horas (inclui construção do harness e fixtures base).

### P1 (High)

**Criteria:** Jornadas frequentes, fronteiras de segurança HTTP/CSRF/Idempotência, tratamento de erro em fluxos principais e acessibilidade mobile/desktop crítica.

| Test ID | Requirement | Test Level | Risk Link | Notes |
| --- | --- | --- | --- | --- |
| `9.1-E2E-002` | Recusa OIDC (`access_denied`) na `loginPagePath` redireciona para `/login?error=true`, exibe Toast `"Autorização falhou ou foi cancelada."`, limpa query param e mantém sessão anônima (`401` em `/api/v1/auth/me`) | E2E (Desktop) | R-002 | Garante script de recusa com `redirect_uri`/`state` em `AD-8` e recuperação do card de login. |
| `9.1-E2E-003` | Reconhecimento de usuário recorrente (segundo login com mesmo `(sub, email)` em novo `BrowserContext` preserva seus dados) e Logout pelo menu do avatar `"Sair"` (`POST /api/v1/auth/logout` `204`, expiração de `AUREUS_SESSION`, limpeza de cache e redirect `/login`) | E2E (Desktop) | R-001, R-002 | Cobre `FR35`, `FR37` e isolamento após encerramento de sessão. |
| `9.1-E2E-004` | Sessão expirada ou cookie removido em uso (`401` durante navegação ativa) limpa estado privado (`authStore` + `QueryClient`) e redireciona imediatamente para `/login` sem expor dados residuais | E2E (Desktop) | R-002 | Prova integração real de `apiClient.ts` (`setUnauthorizedHandler`) com `JwtAuthenticationFilter`. |
| `9.1-API-002` | Contrato de borda Nginx → Spring via `apiRequest`: rejeição `403` sem `X-XSRF-TOKEN` em mutações, `400` sem/com `Idempotency-Key` inválida, replay `200` com mesmo payload/chave sem duplicar e `422` com payload divergente | API (E2E Harness) | R-002, R-005 | Garante que o proxy Nginx não remove headers nem cookies críticos (`AD-9`, `AD-11`). |
| `9.2-E2E-002` | CRUD completo das 6 entidades (`Contas`, `Categorias`, `Despesas Fixas`, `Receitas Fixas`, `Despesas Variáveis`, `Receitas Variáveis`) na `CRUD Table` desktop + bloqueio `ON DELETE RESTRICT` mantendo `DeleteConfirmModal` aberto com erro `role="alert"` até remoção do lançamento vinculado | E2E (Desktop) | R-005, R-006 | Semeia dados auxiliares via `apiRequest` para focar a UI em editar/excluir e proteção referencial. |
| `9.2-E2E-003` | Fluxo UI de parcelamento (`N = 1` à vista e `N > 1`), `Calculation Preview` em tempo real, validação de campo mantendo modal aberto e resiliência de `Idempotency-Key` sob erro transitório `503` simulado via `interceptNetworkCall` (segundo clique em `"Salvar"` reaproveita a mesma UUID sem duplicar) | E2E (Desktop) | R-005, R-006 | Prova o ciclo de `useIdempotencyKey` (`MovimentacaoVariavelFormModal.tsx`) contra o backend real. |
| `9.2-E2E-004` | Sincronização de `selectedMonth` entre `Consolidação`, `Despesas Variáveis` e `Receitas Variáveis` sem `page.reload()`, alternância do switch `"Ver Todos"` e exibição do `Empty State Block` quando mês filtrado não possui itens | E2E (Desktop) | R-005, R-006 | Valida `NFR3`, `NFR4`, `FR25` e integração `monthStore` + TanStack Query. |
| `9.2-E2E-005` | Semântica nativa de `<table>` na matriz 24m desktop (`<caption class="sr-only">`, `<th scope>`, zero `role="grid"` / `<tr role="button">`), proteção `0,0%` em categorias sem despesa, colapso individual por `<button>` e switch `"Ocultar tudo"` + barra horizontal acoplada | E2E (Desktop) | R-005, R-007 | Valida `EXPERIENCE.md` e regressão de `UX-DR17` atualizado. |
| `9.3-E2E-003` | Visão em `CRUD Mobile Card` nas 3 variantes (`Contas/Categorias`, `Fixas`, `Variáveis` com badge `Nx`/`À vista`) em `360x800`, verificando ausência de edição ao tocar no corpo do card, omissão de observações vazias, toggle `"Ver mais"`/`"Ver menos"` (`aria-expanded`) e toolbar de 2 linhas com `"Ver Todos"` | E2E (Mobile) | R-004, R-007 | Cobre `FR56` e `SPEC.md CAP-3` no menor viewport suportado. |
| `9.3-E2E-004` | Ergonomia mobile em overlays (`360x800` e `390x844`): `ActionMenu` no último card da lista abre acima da `Bottom Navigation` permitindo clicar em `"Editar"`/`"Excluir"`, `Bottom Sheet` exibe inputs `>= 16px` e pares largos empilhados em 1 coluna, `Escape` fecha `Picker Dialog` antes do sheet pai e `DeleteConfirmModal` exibe erro inline `ON DELETE RESTRICT` | E2E (Mobile) | R-004, R-007 | Valida `SPEC.md CAP-2` e regras de z-index/portal/teclado em celular. |
| `9.2-E2E-006` | Loading Skeletons estruturais (`FR58`, `UX-DR15`) sob latência controlada via `interceptNetworkCall`: ausência de textos `"Carregando..."` e presença de regiões `role="status"` em Consolidação e CRUDs (desktop e mobile) antes da resolução dos dados | E2E (Desktop & Mobile) | R-006, R-007 | Valida `SPEC.md CAP-5` com controle determinístico de rede sem `waitForTimeout`. |

**Total P1:** 11 cenários, ~14–22 horas.

### P2 (Medium)

**Criteria:** Casos de borda secundários e fluxos complementares com risco limitado ou validação parcial já apoiada nas Camadas 1–3.

| Test ID | Requirement | Test Level | Risk Link | Notes |
| --- | --- | --- | --- | --- |
| `9.1-API-003` | Concorrência de `Idempotency-Key` (`409 Conflict`) com dois `POST`s simultâneos na mesma chave e replay após exclusão do recurso (`404 Not Found`) via `apiRequest` | API (E2E Harness) | R-005 | Confirma comportamento transacional do `IdempotencyService` via proxy Nginx. |
| `9.2-E2E-007` | Rota protegida inexistente (`*`) exibe `"404 - Página não encontrada"` no shell autenticado e retorno a `/` pelo logotipo `"Aureus"` no `Header` | E2E (Desktop) | R-007 | Cobre fallback protegido em `App.tsx` e link do header (`SPEC.md CAP-1`). |
| `9.2-E2E-008` | Apuração de `Sobra Retroativa Acumulada` no desktop com lançamentos anteriores ao mês inicial da grade (`saldoHistoricoPreGrade != 0`) e preservação de contas zeradas na matriz desktop | E2E (Desktop) | R-005 | Massa histórica semeada via `apiRequest` antes de abrir `/`. |
| `9.3-E2E-005` | Consolidação mobile com mês sem receitas/despesas exibindo aviso discreto dentro do `Data Block Card` vazio (ocultando linhas zeradas) e sincronia do colapso de `Despesas por Categoria` com `"Ocultar tudo"` | E2E (Mobile) | R-004, R-007 | Valida regra de ocultação de zerados exclusiva do mobile (`SPEC.md CAP-4`). |
| `9.1-E2E-005` | Navegação por teclado no `Header` (avatar menu com setas/`Escape`/`Tab`) e trap de foco no `Modal` com retorno de foco ao gatilho, pareados ao `network-error-monitor` ativo em fluxos felizes | E2E (Desktop) | R-006, R-007 | Complementa acessibilidade real de navegador além do `jsdom`. |

**Total P2:** 5 cenários, ~6–10 horas.

### P3 (Low)

**Criteria:** Verificações exploratórias, movimento reduzido e baseline de volume/emulação adicional.

| Test ID | Requirement | Test Level | Risk Link | Notes |
| --- | --- | --- | --- | --- |
| `9.2-PERF-001` | Baseline da Consolidação 24m desktop com massa volumosa semeada via `apiRequest` (ex.: múltiplas contas/categorias e dezenas de movimentações em 24 meses) coletando timings no trace Playwright | E2E / Perf | R-008 | **Incluído no PR Gate de código** por decisão de 2026-12-08 (sujeito a revisão pós-medição caso onere o CI). |
| `9.3-EXP-001` | Verificação de `viewport-fit=cover`, `100dvh` e `prefers-reduced-motion: reduce` em emulação WebKit mobile (`390x844`) | E2E (Mobile WebKit) | R-004, R-008 | `viewport-fit=cover` e `100dvh` em WebKit `390x844` entram no PR Gate para proteção iOS; `prefers-reduced-motion` e matriz completa (`360x800`/`390x844` Chromium + WebKit) rodam na suíte completa local. |

**Total P3:** 2 cenários, ~2–4 horas.

---

## Arquitetura do Harness, Estrutura `aureus-e2e/` e Padrões de Fixtures

### 1. Estrutura Isolada em `aureus-e2e/` e Contratos do Ambiente (`C-3`, `AD-8`–`AD-11`)

Os artefatos E2E vivem isolados na raiz sem contaminar `aureus-frontend-web/` nem o script rápido `aureus-scripts/run-unit-tests.sh`:

```text
projeto-aureus/
├── docker-compose.e2e.yml                # Orquestrador E2E: postgres (healthy), mock-oidc (healthy), backend (C-3), gateway nginx
├── aureus-backend-api/
│   ├── Dockerfile                        # Artefato único compartilhado (Épico 9 + Épico 13): Java 21 multi-stage, non-root, JAVA_TOOL_OPTIONS, /actuator/health não-JVM
│   └── .dockerignore                     # Exclui .env, .env.*, target/, .idea/, .vscode/
└── aureus-e2e/
    ├── package.json                      # @playwright/test 1.65.2, @seontechnologies/playwright-utils, typescript (Node 24 LTS)
    ├── tsconfig.json
    ├── playwright.config.ts              # baseURL http://localhost:${E2E_PORT} (default 18088), projetos desktop-chromium (1280x800), mobile-webkit (390x844, PR + local) e mobile-chromium (360x800 / 390x844, suíte completa local)
    ├── .gitignore                        # Ignora node_modules/, test-results/, playwright-report/, blob-report/
    ├── nginx/
    │   ├── Dockerfile                    # Build multi-stage autocontido de aureus-frontend-web/ (Node 24 + npm ci + npm run build) -> nginx:1.30-alpine
    │   ├── Dockerfile.dockerignore       # Exclui node_modules/, dist/, .env* do host
    │   └── default.conf.template         # Fallback SPA (/login -> index.html) + proxy_pass sem barra final (/api/** e /login/oauth2/code/**) + NGINX_ENVSUBST_FILTER
    ├── mock-oidc/
    │   └── login-page.html               # loginPagePath versionado (username -> sub, claims JSON -> email/name, botão recusar -> redirect_uri + error=access_denied + state)
    ├── support/
    │   ├── merged-fixtures.ts            # Único ponto de exportação { test, expect, log } via mergeTests()
    │   ├── factories/
    │   │   └── tenant-and-finance.ts     # Identidade única (runId + workerIndex + testId + retry) e builders com overrides de Conta/Categoria/Movimentações
    │   ├── helpers/
    │   │   ├── oidc-login.ts             # Login UI interativo e recusa access_denied na loginPagePath + handshake HTTP para pure-API
    │   │   ├── csrf-idempotency.ts       # Leitura de XSRF-TOKEN após GET /api/v1/auth/me e injeção de X-XSRF-TOKEN + Idempotency-Key UUID
    │   │   └── overflow-assertions.ts    # Contrato mobile scrollWidth <= innerWidth e cálculo de bounding box acima da Bottom Navigation
    │   └── fixtures/
    │       ├── tenant-auth.fixture.ts    # BrowserContext limpo por cenário/retry (sem storageState compartilhado)
    │       ├── aureus-api.fixture.ts     # Wrapper sobre apiRequest conectado ao cookie jar da sessão (ou context.request) + CSRF + Idempotency-Key
    │       └── mobile-viewport.fixture.ts# Helpers de verificação automática de zero overflow
    └── tests/
        ├── infra/                        # 9.1-INFRA-001
        ├── auth/                         # 9.1-E2E-001..005
        ├── api/                          # 9.1-API-001..003
        ├── desktop/                      # 9.2-E2E-001..008 e 9.2-PERF-001
        └── mobile/                       # 9.3-E2E-001..005 e 9.3-EXP-001
```

### 2. Isolamento Determinístico por Cenário e Retry (`AD-11`)

- **Identidade por tentativa:** cada execução gera `tenantIdentity` derivado de `${runId}-w${testInfo.workerIndex}-${shortHash(testInfo.testId)}-r${testInfo.retry}` produzindo `sub` e `email` únicos (ex.: `e2e-<slug>@aureus.test`), gravados na `loginPagePath` (`username` e `claims`).
- **Contexto limpo obrigatório:** nenhum projeto `setup` gera `storageState` compartilhado; cada teste inicia com `BrowserContext` zerado e autentica seu próprio usuário inédito via `OAuth2LoginSuccessHandler`, permitindo paralelismo no mesmo PostgreSQL sem `TRUNCATE` global e tornando retries 100% imunes a sujeira da tentativa anterior.
- **Autenticação de usuários recorrentes ou multi-tenant:** cenários específicos (`9.1-API-001` e `9.1-E2E-003`) criam explicitamente `identityA` / `identityB` ou abrem um segundo `BrowserContext` reutilizando a mesma `identity` para comprovar persistência após novo login.

### 3. Mandato `@seontechnologies/playwright-utils`, Cookies `HttpOnly` e Fixtures `XSRF-TOKEN` + `Idempotency-Key`

Com `tea_use_playwright_utils: true` em `_bmad/tea/config.yaml`, `aureus-e2e/` adota `@seontechnologies/playwright-utils` por padrão e exporta uma única composição em `aureus-e2e/support/merged-fixtures.ts`:

- **Composição obrigatória (`REQUIRED`):** `mergeTests(apiRequestFixture, interceptFixture, networkErrorFixture, recurseFixture, tenantAuthFixture, aureusApiFixture)`, com `expect` reexportado de `@playwright/test` e `log` de `@seontechnologies/playwright-utils`.
- **Proibições nos specs:** não importar `test` de `@playwright/test`, não usar `page.route` / `page.waitForResponse` em endpoints da aplicação (usar `interceptNetworkCall`), não usar `page.waitForTimeout` (usar `recurse` ou web-first assertions), não usar `console.log` (usar `log.step`/`log.info`), e usar `annotation: [{ type: 'skipNetworkMonitoring' }]` apenas nos cenários que provocam `4xx/5xx` intencionais (`400`, `401`, `403`, `404`, `409`, `422`, `503`).
- **Ponte `apiRequest` + Cookie Jar do Cenário (`AD-7`, `AD-11`):** como `AUREUS_SESSION` é cookie `HttpOnly` (lido por `JwtAuthenticationFilter` exclusivamente via cookie, não por `Authorization: Bearer`) e o `apiRequest` fixture padrão utiliza o `APIRequestContext` isolado do `request`, a fixture `aureusApi`:
  1. Garante `GET /api/v1/auth/me` após o login para que `CsrfCookieFilter` emita o cookie `XSRF-TOKEN`;
  2. Lê `XSRF-TOKEN` do `context.cookies()` (aplicando `decodeURIComponent`) e o envia no cabeçalho `X-XSRF-TOKEN` em `POST`/`PUT`/`DELETE`;
  3. Injeta `Idempotency-Key: crypto.randomUUID()` por padrão nos 6 `POST`s de domínio (permitindo override explícito para testar `400`, replay `200`, `422` e `409`);
  4. Repassa a chamada ao `apiRequest` do `@seontechnologies/playwright-utils` usando `request: context.request` (ou compartilhamento de cookies dentro do **mesmo** cenário), preservando parsing JSON automático, retry configurável (`retryConfig: { maxRetries: 0 }` em testes de erro) e `validateSchema` quando aplicável.
- **Desvio documentado de `auth-session` (`RECOMMENDED`):** `@seontechnologies/playwright-utils/auth-session` (`setAuthProvider` + `createAuthFixtures`) persiste `storageState` em disco para reuso entre testes. Conforme `AD-11`, o Épico 9 proíbe compartilhar `storageState` entre cenários/retries e exige criação de usuário inédito por tentativa via fluxo real do OAuth2/OIDC (`AD-8`). Portanto, `aureus-e2e` implementa a fixture efêmera `tenantAuth` por cenário/retry e registra explicitamente essa exceção segundo o protocolo de desvio de `playwright-utils-mandate.md`.

```typescript
// Padrão ilustrativo para specs em aureus-e2e/tests/... (conforme playwright-utils-mandate.md)
import { test, expect, log } from '../../support/merged-fixtures';

test(
  '[P1] @desktop @idempotency reenvio apos 503 preserva Idempotency-Key sem duplicar',
  { annotation: [{ type: 'skipNetworkMonitoring' }] },
  async ({ page, tenantAuth, aureusApi, interceptNetworkCall }) => {
    await log.step('Autenticar tenant isolado e semear Conta/Categoria via API com CSRF + Idempotency-Key');
    await tenantAuth.loginAsFreshTenant();
    const conta = await aureusApi.post<{ id: number }>('/api/v1/contas', { descricao: 'Cartão Teste' });
    const categoria = await aureusApi.post<{ id: number }>('/api/v1/categorias', { descricao: 'Mercado' });

    await page.goto('/despesas-variaveis');
    await page.getByRole('button', { name: '+ Nova Despesa' }).click();
    await page.getByLabel(/Descrição/).fill('Compra Supermercado');
    await page.getByLabel(/Conta/).selectOption(String(conta.body.id));
    await page.getByLabel(/Categoria/).selectOption(String(categoria.body.id));
    // Preenchimento dos campos obrigatórios de parcelamento (Valor Parcela, Qtd. Parcelas, Primeira Parcela)

    // Network-first: intercepta falha transitória 503 antes de clicar em Salvar
    const failedAttempt = interceptNetworkCall({
      method: 'POST',
      url: '**/api/v1/despesas-variaveis',
      fulfillResponse: { status: 503, body: { message: 'Indisponível' } },
    });

    await page.getByRole('button', { name: 'Salvar' }).click();
    const firstCall = await failedAttempt;
    const firstKey = firstCall.request.headers()['idempotency-key'];

    const retryAttempt = interceptNetworkCall({ method: 'POST', url: '**/api/v1/despesas-variaveis' });
    await page.getByRole('button', { name: 'Salvar' }).click();
    const secondCall = await retryAttempt;

    expect(secondCall.status).toBe(200);
    expect(secondCall.request.headers()['idempotency-key']).toBe(firstKey);
  }
);
```

*(Nota para schema validation no `apiRequest`: não há arquivo OpenAPI/Zod compartilhado no repositório; as asserções iniciais cobrem explicitamente status e campos de contrato derivados dos `*ResponseDTO.java`, podendo evoluir para schemas Zod locais em `aureus-e2e/` na implementação.)*

---

## Execution Strategy

**Philosophy:** Em Pull Requests de código para a `main` (`feature/*`, `hotfix/*`), validar todas as camadas nos cenários críticos com orçamento controlado pensando em eventual uso futuro de repositório privado (além do modo público gratuito atual), deixando a suíte completa com todas as resoluções e casos secundários para execução local antes de grandes entregas.

- **PR de Código (`feature/*`, `hotfix/*` → `main` — Épico 9 / futuro Épico 12):**
  - Executa todas as camadas rápidas e de integração (`./mvnw test`, `./mvnw verify` com Testcontainers, `npm run lint`, `npm test`, `npm run build` e `run-security-audit.sh`).
  - No Playwright (`docker-compose.e2e.yml`), executa os **cenários críticos (`P0` + `P1`, 17 cenários) + `9.2-PERF-001`** (incluído no PR por decisão do mantenedor, passível de revisão caso se mostre oneroso no runner) **+ contrato iOS (`viewport-fit=cover` e `100dvh` de `9.3-EXP-001`)**.
  - **Recorte de navegador/viewport no PR (1 por plataforma):** Desktop em **Chromium (`1280x800`)** e Mobile em **WebKit (`390x844`)** para proteger todos os navegadores iOS desde o PR sem multiplicar engines/resoluções no CI; artifacts (`playwright-report/` + `test-results/`) publicados apenas em falha.
- **PR de Planejamento ou Somente Documentação (`planning/*`, docs-only):**
  - Não executa Maven, Testcontainers, Docker Compose nem Playwright; no Épico 12 será protegido por detector de caminhos que devolve status leve aprovado para não bloquear a branch protection da `main`.
- **Suíte Completa Local (`aureus-e2e/`):**
  - Executa **todos os 24 cenários (`P0 + P1 + P2 + P3`)** cobrindo **todas as resoluções e motores** (`Desktop 1280x800` Chromium, `Mobile 360x800` Chromium, `Mobile 390x844` Chromium e `Mobile 390x844` WebKit, incluindo `prefers-reduced-motion: reduce`), em dois modos em `aureus-e2e/package.json`: comando padrão limpo (sobe stack, executa e derruba containers/volumes ao final) e comando iterativo (mantém containers ativos entre reexecuções locais).
- **Inner Loop Local Rápido (inalterado):** `./aureus-scripts/run-unit-tests.sh` continua exclusivamente com as Camadas 1 e 3 sem Docker (< 30s).

---

## Resource Estimates

| Priority | Scenarios | Effort Range | Complexity Drivers |
| --- | :---: | --- | --- |
| **P0** | 6 | **~14–22 horas** | Setup `docker-compose.e2e.yml`, `aureus-backend-api/Dockerfile`, Nginx `1.30-alpine`, `loginPagePath` Mock OIDC, fixtures de isolamento `AD-11` e suíte base Desktop/Mobile |
| **P1** | 11 | **~14–22 horas** | Cobertura completa das 6 telas CRUD em Desktop e Cards Mobile, ciclo UI de `Idempotency-Key`, skeletons e overlays (`Bottom Sheet`, `Picker Dialog`, `ActionMenu`) |
| **P2** | 5 | **~6–10 horas** | Concorrência `409`, `Sobra Retroativa Acumulada` histórica, estados vazios discretos e navegação por teclado |
| **P3** | 2 | **~2–4 horas** | Massa volumosa na Consolidação 24m, `prefers-reduced-motion` e exploração opcional WebKit |
| **Total** | **24** | **~36–58 horas** | **~1,5–2,5 semanas** (incluindo atualização de `testing.md` e `por-que-o-projeto-e-assim.md`) |

### Prerequisites

- **Test data:** Factories em `aureus-e2e/support/factories/` gerando `(sub, email)` determinísticos únicos por cenário e retry, sem `TRUNCATE` global, mais helpers `aureusApi` enviando `X-XSRF-TOKEN` + `Idempotency-Key` UUID para seeding rápido.
- **Tooling:** Node.js `24` LTS no host/runner, `@playwright/test` `1.65.2`, `@seontechnologies/playwright-utils`, Docker Engine + Docker Compose v2, `nginx:1.30-alpine` e `ghcr.io/navikt/mock-oauth2-server:7.0.2`.
- **Environment:** Variáveis compartilhadas `E2E_PORT` (default **`18088`**) e `OIDC_PORT` (default **`18089`**), escolhidas com 5 dígitos abaixo da faixa efêmera padrão do Linux (`32768–60999`), configurando origem literal `http://localhost:<E2E_PORT>` em `FRONTEND_URL` e `baseURL` sem conflitar com o ambiente dev (`5173`/`8080`). Comandos locais em dois modos: limpeza automática por padrão (`down -v` após execução) e modo persistente para iteração rápida.

---

## Quality Gate Criteria

- **P0 pass rate:** **100%** (sem exceções).
- **P1 pass rate:** **≥ 95%** (falhas apenas com waiver formal e plano corretivo).
- **P2/P3 pass rate:** **≥ 90%** (informativo em P3).
- **High-risk mitigations (score ≥ 6):** **100%** implementadas e verificadas antes do fechamento do Épico 9.
- **Coverage target:** **≥ 80%** dos critérios de aceitação de `FR59`, `FR60` e Stories `9.1`–`9.3` mapeados e cobertos sem duplicação desnecessária das Camadas 1–3.
- **Security scenarios (`SEC`):** **100%** aprovados.
- **NFR evidence:** Fontes de evidência coletadas para Segurança, Confiabilidade, Desempenho e Manutenibilidade (avaliação final deferida para `/bmad-testarch-nfr`).

---

## Mitigation Plans

### R-001: Contaminação ou Colisão Multi-Tenant no Ambiente E2E Compartilhado (Score: 6)

- **Mitigation Strategy:**
  1. Implementar `tenantAuth` criando `BrowserContext` novo a cada teste e a cada `retry`, sem ler nem gravar `storageState` global.
  2. Derivar `(sub, email)` de `runId`, `workerIndex`, hash curto do `testId` e `retry` (`testInfo.retry`), garantindo provisionamento inédito via `OAuth2LoginSuccessHandler`.
  3. Proibir qualquer `TRUNCATE` ou limpeza global no banco durante a suíte.
  4. Executar `9.1-API-001` com dois usuários paralelos comprovando `zero-leakage`.
- **Owner:** QA / Dev
- **Timeline:** Story 9.1 (antes da liberação dos specs `9.2` e `9.3`)
- **Status:** Planned
- **Verification:** Reexecutar `9.1-API-001` e suíte paralela com `--repeat-each=3` e `--workers=2` sem falhas de estado residual.

### R-002: Quebra do Handshake OIDC, Cookie `AUREUS_SESSION` ou CSRF na Borda Nginx → Spring (Score: 6)

- **Mitigation Strategy:**
  1. Fixar origem canônica única `http://localhost:<E2E_PORT>` em `FRONTEND_URL` e `baseURL` (proibido `127.0.0.1`).
  2. Configurar template Nginx `default.conf.template` com `NGINX_ENVSUBST_FILTER` restrito à porta, `proxy_pass` sem barra final para `/api/**` e `/login/oauth2/code/**`, preservando `Host`, `X-Forwarded-Proto`, `X-Forwarded-Host` e `X-Forwarded-Port` pareado a `FORWARD_HEADERS_STRATEGY=native`.
  3. Configurar split-horizon OIDC (`AUTHORIZATION_URI` em `http://localhost:<OIDC_PORT>/default/authorize` vs `ISSUER_URI`/`TOKEN_URI`/`JWK_SET_URI`/`USER_INFO_URI` em `http://mock-oidc:8080/default`) e `loginPagePath` com fluxo de sucesso e recusa `access_denied`.
  4. Garantir `GET /api/v1/auth/me` antes de mutações em `aureusApi` para emitir `XSRF-TOKEN`.
- **Owner:** Dev / Arch
- **Timeline:** Story 9.1
- **Status:** Planned
- **Verification:** `9.1-E2E-001`, `9.1-E2E-002`, `9.1-E2E-003` e `9.1-API-002` verdes.

### R-003: Contaminação do `aureus-backend-api/Dockerfile` ou Falha de Healthcheck no `docker-compose.e2e.yml` (Score: 6)

- **Mitigation Strategy:**
  1. Construir `aureus-backend-api/Dockerfile` estritamente de produção (`context: ./aureus-backend-api`, `.dockerignore` excluindo `.env*`/`target/`, usuário não-root, `JAVA_TOOL_OPTIONS`, healthcheck em `/actuator/health` via utilitário nativo não-JVM).
  2. Injetar overrides OIDC somente via variáveis de ambiente (proibido `SPRING_CONFIG_LOCATION` ou perfil `e2e`).
  3. Definir `healthcheck` compatível no `mock-oidc` (`GET /isalive` sem assumir `curl`) e `depends_on: condition: service_healthy` em `postgres` e `mock-oidc`.
  4. Compilar `dist/` do frontend dentro do build multi-stage de `aureus-e2e/nginx/Dockerfile` sem bind-mount do host.
- **Owner:** Dev / Arch
- **Timeline:** Story 9.1
- **Status:** Planned
- **Verification:** `9.1-INFRA-001` subindo stack limpa (`docker compose -f docker-compose.e2e.yml down -v && up --build`) e validando ausência de perfil `e2e` nos logs de boot.

### R-004: Overflow Horizontal ou Obstrução pela `Bottom Navigation` no Mobile (Score: 6)

- **Mitigation Strategy:**
  1. Emular perfis `360x800` e `390x844` (`hasTouch: true, isMobile: true`) abaixo do breakpoint `md = 768px`.
  2. Executar asserção sistemática `document.documentElement.scrollWidth <= window.innerWidth` após cada navegação e abertura de `Bottom Sheet`, `Picker Dialog`, `ActionMenu` e `DeleteConfirmModal`.
  3. Validar interação do `ActionMenu` no último card da lista acima da barra fixa inferior, empilhamento de 1 coluna, ausência de FAB e prova negativa de swipe horizontal na Consolidação.
- **Owner:** QA / Frontend
- **Timeline:** Story 9.3
- **Status:** Planned
- **Verification:** `9.3-E2E-001`, `9.3-E2E-002`, `9.3-E2E-003` e `9.3-E2E-004` verdes nos dois viewports mobile.

### R-005: Inconsistência Ponta a Ponta de `Idempotency-Key`, Proteção Referencial e Consolidação (Score: 6)

- **Mitigation Strategy:**
  1. Validar `useIdempotencyKey` em navegador real simulando falha `503` via `interceptNetworkCall` e confirmando preservação da mesma `Idempotency-Key` no segundo clique em `"Salvar"`, sem registro duplicado na listagem nem na Consolidação.
  2. Exercitar `400`/`200`/`422`/`409` diretamente na borda Nginx → Spring via `aureusApi`.
  3. Validar `ON DELETE RESTRICT` mantendo o `DeleteConfirmModal` aberto com erro inline até remoção da movimentação dependente, além do fechamento contábil entre lançamentos e Consolidação desktop/mobile.
- **Owner:** QA / Fullstack
- **Timeline:** Stories 9.1–9.2
- **Status:** Planned
- **Verification:** `9.1-API-002`, `9.1-API-003`, `9.2-E2E-001`, `9.2-E2E-002` e `9.2-E2E-003` verdes.

---

## Assumptions and Dependencies

### Assumptions

1. O Épico 8 será implementado antes da Fase 2 do Épico 9 conforme os contratos finais de `spec-epico-8/SPEC.md`, `DESIGN.md` e `EXPERIENCE.md` (`md = 768px`, `viewport-fit=cover`, `<table>` nativa na 24m, `CRUD Mobile Card`, Consolidação mobile de 1 mês via botões sem swipe e skeletons `UX-DR15`).
2. O desenvolvedor solo executa a suíte E2E em Linux/WSL2 ou GitHub Actions Ubuntu com Docker Engine e Node.js `24` LTS disponíveis no host/runner.
3. Os endpoints `/api/v1/**`, `/api/oauth2/authorization/google` e `/login/oauth2/code/google` permanecem estáveis durante os Épicos 8 e 9.

### Dependencies

1. **Planejamento completo Fase 1 (`roteiro-epicos-v1-finalizacao.md`):** Spec do Épico 9 (`bmad-spec`), `sprint-status.yaml` e planejamento dos Épicos 10–13 concluídos antes do início de código na Fase 2.
2. **Conclusão do Épico 8 (`feature/epico-8` mergeada em `main`):** Pré-requisito direto para as Stories `9.2` e `9.3` (especialmente viewports mobile `< 768px` e skeletons).
3. **Harness Story 9.1 (`C-3`, `AD-8`–`AD-11`):** Pré-requisito para execução de qualquer cenário `api/`, `desktop/` ou `mobile/`.

### Risks to Plan

- **Risk:** `mock-oauth2-server:7.0.2` exigir ajuste fino nos parâmetros de `interactiveLogin` / `loginPagePath` ou não possuir `wget`/`curl` para o `healthcheck` de `/isalive`.
  - **Impact:** Atraso no fechamento da Story `9.1` e falha em `9.1-INFRA-001`.
  - **Contingency:** Inspecionar os binários da imagem `ghcr.io/navikt/mock-oauth2-server:7.0.2` logo no início da Story `9.1` e validar a página customizada com `GET /default/.well-known/openid-configuration` e `/isalive`.
- **Risk:** Alteração de textos acessíveis ou estrutura DOM durante o build do Épico 8.
  - **Impact:** Quebra pontual dos locators planejados para `9.2` e `9.3`.
  - **Contingency:** Executar `playwright-cli -s=tea-explore snapshot` sobre o build do Épico 8 antes de escrever os arquivos `.spec.ts`.

---

## Previsão de Atualização Documental na Execução do Épico 9 (`aureus-docs/`)

Conforme definido no `roteiro-epicos-v1-finalizacao.md`, no `ARCHITECTURE-SPINE.md` (`Deferred`) e na `Story 9.1` (`epics.md`), ao concluir a implementação do Épico 9 (na **Fase 2**, fora deste turno de planejamento), o entregável deve atualizar obrigatoriamente dois documentos humanos:

1. **`aureus-docs/architecture/testing.md`:**
   - Evoluir a seção da pirâmide de **3 camadas** para **4 camadas**, adicionando a **Camada 4: Testes Ponta a Ponta (E2E) Desktop e Mobile (Playwright + Docker Compose + Mock OIDC)** em `aureus-e2e/`.
   - Atualizar a **Seção 4 (Registro Formal de Decisão Técnica)** para registrar o histórico do adiamento na V1 inicial e os motivos da adoção controlada no Épico 9 (`docker-compose.e2e.yml`, Mock OIDC desacoplado sem dependências no `.jar`, isolamento por cenário/retry e cobertura mobile zero-overflow).
   - Atualizar a **Matriz Qualitativa de Cobertura** (incluindo OAuth2/OIDC Mock, CSRF/Idempotency-Key no navegador real, zero scroll horizontal `< 768px`, Consolidação mobile sem swipe e skeletons) e o **Guia Prático do Desenvolvedor Solo** com os comandos de `aureus-e2e/` separados de `aureus-scripts/run-unit-tests.sh`.
2. **`aureus-docs/por-que-o-projeto-e-assim.md`:**
   - Adicionar `aureus-e2e/` à convenção `aureus-*`.
   - Registrar os porquês arquiteturais das decisões do Épico 9: imagem única compartilhada `aureus-backend-api/Dockerfile` entre E2E e produção (`C-3`), Mock OIDC externo via variáveis de ambiente sem perfil de teste no código Java (`AD-8`), gateway Nginx em mesma origem com split-horizon OIDC (`AD-9`), isolamento de `aureus-e2e/` fora do `pre-push` rápido (`AD-10`) e isolamento determinístico por cenário/retry sem `TRUNCATE` global (`AD-11`).

---

## Follow-on Workflows (Manual)

- Fechar a especificação e histórias do Épico 9 em `_bmad-output/specs/spec-epico-9/` via `/bmad-spec` e registrar no `sprint-status.yaml` via `/bmad-sprint-planning` (concluindo o Bloco 2 da Fase 1).
- Após a conclusão de toda a Fase 1 (Épicos 8 a 13) e a entrega do Épico 8 na Fase 2:
  - Executar `/bmad-testarch-framework` (opcional, se desejar gerar o esqueleto inicial de `aureus-e2e/`) ou implementar diretamente pela `Story 9.1`.
  - Executar `/bmad-testarch-atdd` para gerar os testes P0 em fase Red, ou `/bmad-testarch-automate` para expandir a suíte completa Desktop + Mobile.
  - Ao final do Épico 9, executar `/bmad-testarch-test-review`, `/bmad-testarch-nfr` e `/bmad-testarch-trace`.

---

## Approval

**Test Design Approved By:**

- [x] Mantenedor / Product Owner: Guilherme — Date: 2026-12-08 (decisões fechadas: portas `18088`/`18089`, PR Gate com cenários críticos + Mobile WebKit `390x844` + `9.2-PERF-001` e skip em `planning/*`, suíte multi-resolução completa local em 2 modos, exceção `tenantAuth` sem `storageState` e definição de tetos rígidos após medição)
- [x] Tech Lead / Architect: Consolidado em `spec-epico-9/SPEC.md` (alinhado a `C-3` e `AD-8`–`AD-11`) — Date: 2026-12-08
- [x] QA Lead / TEA: Murat (elaborado em 2026-12-07, revisado em 2026-12-08) — Date: 2026-12-08

---

## Interworking & Regression

| Service / Component | Impact | Regression Scope |
| --- | --- | --- |
| **`aureus-backend-api/`** | Recebe `Dockerfile` + `.dockerignore` de produção (`C-3`), sem alterar código Java, `application.yaml` ou migrações Flyway (`AD-8`). | `./mvnw test`, `./mvnw verify` (`ApplicationYamlContractTest`, `MultiTenancyIT`, `SecurityIT`, `IdempotencyIT`, `RestContractAndIntegrityIT`). |
| **`aureus-frontend-web/`** | Sem alterações de código neste épico; é compilado via multi-stage dentro de `aureus-e2e/nginx/Dockerfile` (`AD-10`). | `npm run lint`, `npm test`, `npm run build` e `./aureus-scripts/run-unit-tests.sh` (< 30s). |
| **`aureus-e2e/` e `docker-compose.e2e.yml`** | Novo harness isolado na raiz orquestrando Nginx, Mock OIDC, Backend e Postgres. | Smoke `9.1-INFRA-001` + suíte Playwright Desktop/Mobile completa. |
| **Épico 12 (CI) e Épico 13 (Produção)** | Épico 12 consumirá `docker-compose.e2e.yml` + `aureus-e2e/` no GitHub Actions; Épico 13 reutilizará `aureus-backend-api/Dockerfile` (`C-3`). | Manter `E2E_PORT`, variáveis de ambiente obrigatórias e `Dockerfile` compatíveis com ambos os pipelines. |
| **`aureus-docs/`** | Atualização obrigatória de `testing.md` e `por-que-o-projeto-e-assim.md` ao encerrar o Épico 9. | Revisão de consistência com `ARCHITECTURE-SPINE.md` e `run-unit-tests.sh`. |

---

## Appendix

### Knowledge Base References

- `library-integration-mandate.md` & `playwright-utils-mandate.md` — contrato de uso obrigatório de `@seontechnologies/playwright-utils` (`mergeTests`, `apiRequest`, `interceptNetworkCall`, `recurse`, `log`, `network-error-monitor`) e protocolo de desvio de `auth-session` para `AD-11`
- `risk-governance.md` & `probability-impact.md` — matriz P × I, limiares ≥ 6 e governança de mitigação
- `test-levels-framework.md` & `test-priorities-matrix.md` — pirâmide de testes sem duplicação e critérios P0–P3
- `nfr-criteria.md` — planejamento de evidências de Segurança, Confiabilidade, Desempenho e Manutenibilidade
- `fixture-architecture.md`, `network-first.md`, `data-factories.md`, `test-quality.md`, `evidence-integrity.md`, `confidence-gate.md`, `playwright-cli.md`

### Related Documents

- Roteiro V1: [`roteiro-epicos-v1-finalizacao.md`](../planning-artifacts/roteiro-epicos-v1-finalizacao.md)
- Épicos & Stories: [`epics.md`](../planning-artifacts/epics.md)
- Architecture Spine: [`ARCHITECTURE-SPINE.md`](../planning-artifacts/architecture/architecture-projeto-aureus-docs-2026-08-14/ARCHITECTURE-SPINE.md)
- Spec Épico 8: [`SPEC.md`](../specs/spec-epico-8/SPEC.md)
- UX Design & Experience: [`DESIGN.md`](../planning-artifacts/ux-designs/ux-aureus-product-2026-08-14/DESIGN.md) e [`EXPERIENCE.md`](../planning-artifacts/ux-designs/ux-aureus-product-2026-08-14/EXPERIENCE.md)
- Baseline de Testes V1: [`testing.md`](../../aureus-docs/architecture/testing.md), [`test-design-architecture.md`](./test-design-architecture.md) e [`test-design-qa.md`](./test-design-qa.md)

---

**Generated by**: BMad TEA Agent — Murat (Master Test Architect)
**Workflow**: `bmad-testarch-test-design` (`run_key: epic-9`)
**Version**: 4.0 (BMad v6)
