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
  - '.agent/skills/bmad-tea/resources/knowledge/library-integration-mandate.md'
  - '.agent/skills/bmad-tea/resources/knowledge/playwright-utils-mandate.md'
  - '.agent/skills/bmad-tea/resources/knowledge/risk-governance.md'
  - '.agent/skills/bmad-tea/resources/knowledge/probability-impact.md'
  - '.agent/skills/bmad-tea/resources/knowledge/test-levels-framework.md'
  - '.agent/skills/bmad-tea/resources/knowledge/test-priorities-matrix.md'
  - '.agent/skills/bmad-tea/resources/knowledge/nfr-criteria.md'
  - '.agent/skills/bmad-tea/resources/knowledge/evidence-integrity.md'
  - '.agent/skills/bmad-tea/resources/knowledge/confidence-gate.md'
---

# Progresso de Test Design — Épico 9 (`run_key: epic-9`)

## Step 1: Detecção de Modo e Identidade da Execução
- **Modo:** Epic-Level (`epic-level`)
- **Identidade:** `runKey: epic-9`, `epic_num: 9`
- **Escopo:** Épico 9 — Testes E2E com Playwright (Desktop e Mobile), cobrindo `FR59`, `FR60`, `C-3`, `AD-8` a `AD-11` e Stories `9.1` a `9.3` sem sobrescrever `test-design-architecture.md`, `test-design-qa.md`, `testing.md` nem `sprint-status.yaml`.

## Step 2: Contexto e Base de Conhecimento Carregados
- **Configuração TEA (`_bmad/tea/config.yaml`):** `tea_use_playwright_utils: true`, `tea_use_pactjs_utils: true` (não aplicável por ausência de fronteira consumer/provider entre serviços independentes — frontend e backend implantam juntos no mesmo monorepo), `tea_pact_mcp: none`, `test_stack_type: auto` (detectado `fullstack`: Spring Boot 4.1.1 / Java 21 + React 19 / Vite 8 / Tailwind v4).
- **Cobertura pré-existente analisada (Camadas 1–3):**
  - Camada 1 (`aureus-backend-api/src/test` unitários `*Test.java`): matemática de parcelas, `ConsolidacaoServiceTest`, `OAuth2LoginSuccessHandlerTest`, `OAuth2LoginFailureHandlerTest`, `ApplicationYamlContractTest`, `IdempotencyServiceTest`.
  - Camada 2 (`aureus-backend-api/src/test` integração `*IT.java` com Testcontainers PostgreSQL): `MultiTenancyIT`, `RestContractAndIntegrityIT`, `SecurityIT`, `SecurityCsrfRealFilterChainIT`, `IdempotencyIT`, `ConsolidacaoAndListQueryIT`, `IndexMigrationIT`, `TransactionalLogAfterCommitIT`.
  - Camada 3 (`aureus-frontend-web/src/**/*.test.*` Vitest + jsdom): componentes, hooks, `apiClient`, `useIdempotencyKey` (com atualização de responsividade e skeletons prevista no Épico 8).
- **Contratos E2E analisados:** `C-3`, `AD-8`..`AD-11` em `ARCHITECTURE-SPINE.md`; `FR55`–`FR60`, Stories `9.1`–`9.3` em `epics.md`; contratos `< 768px` e `>= 768px` em `spec-epico-8/SPEC.md`, `DESIGN.md` e `EXPERIENCE.md`.

## Step 3: Análise de Risco e Planejamento de NFR
- **9 riscos identificados** (`R-001` a `R-009`), sendo **5 riscos altos (score >= 6)**: isolamento multi-tenant por cenário/retry (`R-001`), handshake OIDC/CSRF/split-horizon (`R-002`), empacotamento/healthcheck `C-3`/`AD-8` (`R-003`), zero overflow e ergonomia mobile (`R-004`), e idempotência/consistência financeira ponta a ponta (`R-005`).
- **Planejamento NFR:** Segurança (`AUREUS_SESSION`, `XSRF-TOKEN`, isolamento `usuario_id`), Confiabilidade (`Idempotency-Key`, skeletons, `401`/logout), Manutenibilidade (`aureus-e2e/` isolado de `run-unit-tests.sh` e atualização de `aureus-docs/`), e Desempenho (limiares de latência de renderização e tempo total de execução marcados como `UNKNOWN` até medição em ambiente real).

## Step 4: Plano de Cobertura e Estratégia de Execução
- **24 cenários atômicos definidos:** 6 P0, 11 P1, 5 P2 e 2 P3 distribuídos entre `Infra/Smoke`, `API` (via `apiRequest` + `XSRF-TOKEN` + `Idempotency-Key`) e `E2E` (`Desktop 1280x800` e `Mobile 360x800` / `390x844`), evitando duplicação das regras matemáticas/unitárias já cobertas nas Camadas 1–3.
- **Estratégia revisada e aprovada pelo mantenedor (2026-12-08):** PR Gate em `feature/*`/`hotfix/*` executando todas as camadas rápidas/integração + Playwright nos cenários críticos (`P0` + `P1`, `9.2-PERF-001` e contrato iOS em `Mobile WebKit 390x844` pareado a `Desktop Chromium 1280x800`), com skip de checks pesados em `planning/*`/docs-only; suíte completa (`P0`–`P3`, `360x800` Chromium e `390x844` Chromium/WebKit) reservada para execução local em 2 modos (`test` limpo e `test:dev` persistente) nas portas padrão `18088` (`E2E_PORT`) e `18089` (`OIDC_PORT`); exceção `tenantAuth` e medição antes de tetos rígidos aprovadas.

## Step 5: Geração e Validação do Artefato
- Documento canônico gerado em `_bmad-output/test-artifacts/test-design-epic-9.md` utilizando a estrutura de `test-design-template.md`, validado contra `.agent/skills/bmad-testarch-test-design/checklist.md` e `playwright-utils-mandate.md`, e aprovado pelo mantenedor em 2026-12-08 para avançar ao `[SPC] Spec` do Épico 9.
- Nenhum arquivo de código Playwright, Dockerfile, Compose, `sprint-status.yaml` ou `aureus-docs/` foi criado ou alterado neste turno de planejamento.
