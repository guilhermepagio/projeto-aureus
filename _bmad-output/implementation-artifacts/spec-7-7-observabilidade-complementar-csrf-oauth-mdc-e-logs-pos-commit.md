---
title: 'Observabilidade Complementar: Rejeições CSRF 403, Falha OAuth2, MDC Pré-CsrfFilter e Logs Pós-Commit'
type: 'feature'
story_key: '7-7-observabilidade-complementar-csrf-oauth-mdc-e-logs-pos-commit'
epic: 7
capability: 'CAP-12'
dw: 'nenhum'
action_items:
  - 'epic-7-retro-item-7-provar-por-teste-se-rejeicoes-csrf-403-e'
created: '2026-11-26'
status: 'done'
baseline_commit: '9e72466db82aa282fbc9725461d6f130b7be9c14'
review_loop_iteration: 1
context:
  - '_bmad-output/implementation-artifacts/epic-7-context.md'
  - '_bmad-output/specs/spec-epico-7/observabilidade.md'
  - '_bmad-output/specs/spec-epico-7/rastreabilidade.md'
---

<frozen-after-approval reason="human-owned intent — do not modify unless human renegotiates">

## Intent

**Problem:** `JwtAuthenticationFilter` executa antes de `UsernamePasswordAuthenticationFilter`, deixando `CsrfFilter` e `OAuth2LoginAuthenticationFilter` sem `MDC` (`requestId`/`tenantId`), rejeições CSRF `403` e falhas OAuth2 saem sem log `WARN`, e os 6 serviços de negócio logam `INFO` antes do commit transacional (arriscando falso positivo em rollback).

**Approach:** Antecipar `JwtAuthenticationFilter` para antes de `CsrfFilter`, registrar `AccessDeniedHandler` dedicado e log `WARN` sanitizado em `OAuth2LoginFailureHandler`, e adiar os logs `INFO` mutantes nos 6 serviços para `afterCommit` via `TransactionSynchronizationManager`.

## Boundaries & Constraints

**Always:**
- **Escopo:** `CAP-12` (`OBS-06..08`); `DW`: `nenhum`; `Action items`: `epic-7-retro-item-7-provar-por-teste-se-rejeicoes-csrf-403-e`.
- Popular `MDC` (`requestId` e `tenantId` resolvido ou `"anon"`) antes de `CsrfFilter` e `OAuth2LoginAuthenticationFilter`, limpando `MDC`, `TenantContext` e `SecurityContextHolder` em `finally`.
- Logar `WARN` estruturado em rejeições CSRF `403` e falhas OAuth2 com método, URI sem query string, status/resultado, motivo seguro e `excecao`, sem vazar tokens, códigos/states OAuth2, cookies ou perfil.
- Emitir `INFO` de sucesso (`CRIAR`/`ATUALIZAR`/`EXCLUIR`) nos 6 serviços apenas em `afterCommit` quando houver sincronização ativa, preservando `MDC` e omitindo log em rollback.
- Preservar contratos HTTP (`403`, `302`, `400`), construtores dos 6 serviços e `./scripts/run-unit-tests.sh --with-integration` verde.
- Atualizar `epic-7-retro-item-7-provar-por-teste-se-rejeicoes-csrf-403-e` para `done` em `sprint-status.yaml` antes de concluir.

**Ask First:**
- Tabela de auditoria em banco, alteração de `V1`/`V2` ou antecipação de `Idempotency-Key` (Story 7.8).
- Mudança de endpoints públicos, fluxo OAuth2 de sucesso ou formato de `ApiErrorResponse`.

**Never:**
- Logar `getQueryString()`, `ex.getMessage()` bruto em CSRF/OAuth2, JWT, cookies, códigos/states OAuth2, valores monetários ou dados pessoais.
- Adicionar stack externa de observabilidade ou alterar `A10`/`A13`.

## I/O & Edge-Case Matrix

| Scenario | Input / State | Expected Output / Behavior | Error Handling |
|---|---|---|---|
| CSRF 403 anônimo | `POST /api/v1/contas` sem sessão e sem CSRF | `403`; `WARN` `[req:<id> tenant:anon]`, `status=403`, `method=POST`, `uri=/api/v1/contas`, `motivo=csrf_token_ausente|csrf_token_invalido`; limpeza em `finally` | Delega a `AccessDeniedHandlerImpl` |
| CSRF 403 autenticado | `AUREUS_SESSION` válido (`user-42`), `PUT`/`DELETE`/`POST` sem CSRF | `403`; `WARN` `[req:<id> tenant:42]`; zero cookies/tokens no log; contextos limpos | Sem mutação no banco |
| CSRF 403 + JWT inválido | Cookie expirado/adulterado sem CSRF | Filtro expira cookie e marca `tenant:anon`; CSRF `403` usa o mesmo `requestId` e `tenant:anon` | Ambos correlacionados |
| Falha OAuth2 callback | `GET /login/oauth2/code/google?error=access_denied&code=sec&state=st` | `302` `<frontendUrl>/login?error=true`; `WARN` `[req:<id> tenant:anon]`, `resultado=falha_autenticacao`, `motivo` seguro; `code`/`state` ausentes | Fallback `falha_autenticacao_oauth2` |
| Mutação com commit | `criar`/`atualizar`/`excluir` válido nos 6 serviços | `INFO` emitido somente após commit no PostgreSQL com `requestId` e `tenantId` preservados no `MDC` | Excluir inexistente (`false`) não loga |
| Mutação com rollback | `DataIntegrityViolationException`, exceção pré/no commit ou `setRollbackOnly()` | Zero logs `INFO` operacionais; apenas log de erro do `GlobalExceptionHandler` | Sincronização descartada |
| Teste unitário sem Spring TX | `isSynchronizationActive() == false` | Fallback executa log imediatamente mantendo `ContextAndMdcLifecycleTest` | Se `initSynchronization()`, aguarda `afterCommit` |

</frozen-after-approval>

## Code Map

- `backend-api/src/main/java/com/guilhermepagio/aureus/backend/security/SecurityConfig.java` (L40-62) -- Antecipar `JwtAuthenticationFilter` para `addFilterBefore(..., CsrfFilter.class)` e registrar `SecurityAccessDeniedHandler` em `exceptionHandling()`.
- `backend-api/src/main/java/com/guilhermepagio/aureus/backend/security/SecurityAccessDeniedHandler.java` *(novo)* -- `AccessDeniedHandler` `@Slf4j` distinguindo `CsrfException` (`MissingCsrfTokenException`/`InvalidCsrfTokenException`) de `AccessDeniedException` de filtro, delegando a `AccessDeniedHandlerImpl`.
- `backend-api/src/main/java/com/guilhermepagio/aureus/backend/security/SecurityLogSupport.java` *(novo)* -- Helper para resolver `method`, `uri` sanitizada (sem query/CRLF) e `excecao`.
- `backend-api/src/main/java/com/guilhermepagio/aureus/backend/security/OAuth2LoginFailureHandler.java` (L14-33) -- Log `WARN` estruturado com allowlist segura de códigos OAuth2 e sem query string.
- `backend-api/src/main/java/com/guilhermepagio/aureus/backend/service/TransactionAfterCommitExecutor.java` *(novo)* -- Registra `TransactionSynchronization.afterCommit()` quando ativo, com fallback direto quando inativo.
- `backend-api/src/main/java/com/guilhermepagio/aureus/backend/service/{ContaService,CategoriaService,DespesaFixaService,ReceitaFixaService,DespesaVariavelService,ReceitaVariavelService}.java` -- Envolver logs `INFO` de `criar`, `atualizar`, `excluir` com `TransactionAfterCommitExecutor`.
- `backend-api/src/test/java/com/guilhermepagio/aureus/backend/security/{OAuth2LoginFailureHandlerTest,ContextAndMdcLifecycleTest,SecurityIT,SecurityCsrfRealFilterChainIT}.java` -- Cobertura unitária/IT de CSRF `403` (na cadeia real sem `.with(csrf())`), falha OAuth2, isolamento do callback OAuth2, ordem `MDC` e sigilo.
- `backend-api/src/test/java/com/guilhermepagio/aureus/backend/service/TransactionAfterCommitExecutorTest.java` *(novo)* & `backend-api/src/test/java/com/guilhermepagio/aureus/backend/integration/TransactionalLogAfterCommitIT.java` *(novo)* -- Provar `afterCommit` com `MDC` e silêncio em rollback nos 6 serviços.
- `_bmad-output/implementation-artifacts/sprint-status.yaml` (L200-207) -- Marcar `epic-7-retro-item-7-provar-por-teste-se-rejeicoes-csrf-403-e` como `done`.

## Tasks & Acceptance

**Execution:**
- [x] `backend-api/src/test/java/com/guilhermepagio/aureus/backend/security/{OAuth2LoginFailureHandlerTest,SecurityIT}.java` & `backend-api/src/test/java/com/guilhermepagio/aureus/backend/service/TransactionAfterCommitExecutorTest.java` & `backend-api/src/test/java/com/guilhermepagio/aureus/backend/integration/TransactionalLogAfterCommitIT.java` -- **Red:** Criar testes falhando provando ausência atual de `MDC`/`WARN` em CSRF `403`, ausência de `WARN` em falha OAuth2 e log `INFO` prematuro antes do commit/rollback -- Garantir TDD.
- [x] `backend-api/src/main/java/com/guilhermepagio/aureus/backend/security/{SecurityLogSupport,SecurityAccessDeniedHandler,SecurityConfig,OAuth2LoginFailureHandler}.java` -- **Green (Segurança/MDC):** Criar `SecurityLogSupport` e `SecurityAccessDeniedHandler`, antecipar `JwtAuthenticationFilter` antes de `CsrfFilter`, configurar `accessDeniedHandler` e logar `WARN` seguro em `OAuth2LoginFailureHandler` -- Atender `OBS-06`/`OBS-07`.
- [x] `backend-api/src/main/java/com/guilhermepagio/aureus/backend/service/{TransactionAfterCommitExecutor,ContaService,CategoriaService,DespesaFixaService,ReceitaFixaService,DespesaVariavelService,ReceitaVariavelService}.java` -- **Green (Pós-commit):** Implementar `TransactionAfterCommitExecutor` e migrar logs `INFO` mutantes dos 6 serviços para `afterCommit` -- Atender `OBS-08`.
- [x] `backend-api/src/test/java/com/guilhermepagio/aureus/backend/security/{ContextAndMdcLifecycleTest,SecurityIT}.java` & `backend-api/src/test/java/com/guilhermepagio/aureus/backend/service/*ServiceTest.java` -- **Refactor & Cobertura:** Verificar não vazamento (`code`, `state`, `XSRF-TOKEN`, `AUREUS_SESSION`, valores), sanitização de erro OAuth2, limpeza pós-erro e suítes existentes verdes -- Prevenir regressão.
- [x] `_bmad-output/implementation-artifacts/sprint-status.yaml` & spec atual -- Atualizar `epic-7-retro-item-7-provar-por-teste-se-rejeicoes-csrf-403-e` para `done` com data ISO, evidência e revisão e registrar `Verification` -- Cumprir `rastreabilidade.md`.

**Acceptance Criteria:**
- Given `SecurityFilterChain`, when uma requisição chega a `CsrfFilter` ou `OAuth2LoginAuthenticationFilter`, then `MDC` já contém `requestId` e `tenantId` (`<id>` ou `"anon"`) e é limpo em `finally` com `TenantContext` e `SecurityContextHolder`.
- Given rejeição CSRF `403` ou falha OAuth2, when tratadas, then emitem `WARN` correlacionado (`[req:<id> tenant:<id>]`), método, URI segura, status/resultado e motivo técnico seguro sem expor segredos.
- Given os 6 serviços sob `@Transactional`, when ocorre commit ou rollback no PostgreSQL, then o `INFO` operacional (`CRIAR`/`ATUALIZAR`/`EXCLUIR`) só dispara após commit com `MDC` preservado, nunca em rollback.

### Review Findings

Revisão de 2026-11-26 sobre o diff desde `9e72466db82aa282fbc9725461d6f130b7be9c14` (incluindo arquivos novos), com `blind-hunter`, `edge-case-hunter` e `verification-gap` concluídos em paralelo (`0` `intent_gap`, `0` `bad_spec`, `6` pacotes de `patch` aplicados e verificados, `2` `defer` registrados em `deferred-work.md`, `4` rejeitados):

- [x] [Review][Patch] **Média** — Sanitizar parâmetros de matriz (`;...`), `#fragment`, espaços/Unicode (`\u2028`, `\u2029`), `=`, fallbacks nulos/em branco, cadeias de superclasses anônimas/`$` e aplicar teto de comprimento em `SecurityLogSupport` ([SecurityLogSupport.java:25-102](../../backend-api/src/main/java/com/guilhermepagio/aureus/backend/security/SecurityLogSupport.java#L25-L102))
- [x] [Review][Patch] **Média** — Normalizar `baseFrontendUrl` no construtor, incluir `"invalid_token_response"` e unwrap de causa `OAuth2AuthenticationException`, guardar `request == null || response == null || response.isCommitted()` e logar `status=302` apenas após `sendRedirect` ([OAuth2LoginFailureHandler.java:47-112](../../backend-api/src/main/java/com/guilhermepagio/aureus/backend/security/OAuth2LoginFailureHandler.java#L47-L112))
- [x] [Review][Patch] **Média** — Distinguir explicitamente `InvalidCsrfTokenException` (`csrf_token_invalido`) de `CsrfException` genérica (`csrf_rejeitado`), guardar `response == null || response.isCommitted()` e emitir `WARN` `status=403` após `delegate.handle` ([SecurityAccessDeniedHandler.java:35-71](../../backend-api/src/main/java/com/guilhermepagio/aureus/backend/security/SecurityAccessDeniedHandler.java#L35-L71))
- [x] [Review][Patch] **Baixa** — Resolver `method`/`uri` apenas nos ramos `catch`/`DEBUG` e guardar `response != null` antes de `addHeader` ([JwtAuthenticationFilter.java:63-92](../../backend-api/src/main/java/com/guilhermepagio/aureus/backend/security/JwtAuthenticationFilter.java#L63-L92))
- [x] [Review][Patch] **Média** — Capturar/restaurar snapshot de `MDC` no registro e isolar `RuntimeException` dentro de `afterCommit()` ([TransactionAfterCommitExecutor.java:21-50](../../backend-api/src/main/java/com/guilhermepagio/aureus/backend/service/TransactionAfterCommitExecutor.java#L21-L50))
- [x] [Review][Patch] **Média** — Completar cobertura unitária e de integração (rollback no serviço em `ContextAndMdcLifecycleTest`, ordem/`beforeCommit`/snapshot `MDC`/isolamento em `TransactionAfterCommitExecutorTest`, `invalid_token_response`/causa/committed em `OAuth2LoginFailureHandlerTest`, `CookieCsrfTokenRepository` real sem string mágica + limpeza por subcaso em `SecurityIT`, `setRollbackOnly()` em `atualizar`/`excluir` dos 6 serviços + ciclo HTTP `POST`/`PUT`/`DELETE` sem dados financeiros em `TransactionalLogAfterCommitIT`) ([SecurityIT.java:602-1045](../../backend-api/src/test/java/com/guilhermepagio/aureus/backend/security/SecurityIT.java#L602-L1045))
- [x] [Review][Defer] Adotar `SecurityLogSupport` em `OAuth2LoginSuccessHandler`, `AuthController` e `GlobalExceptionHandler` para sanitização uniforme de `method`, `uri` e `excecao` ([OAuth2LoginSuccessHandler.java:74-81](../../backend-api/src/main/java/com/guilhermepagio/aureus/backend/security/OAuth2LoginSuccessHandler.java#L74-L81)) — deferred, pre-existing
- [x] [Review][Defer] Evitar `Set-Cookie` duplicado de expiração e atualizar `MDC[tenantId]` quando callback OAuth2 bem-sucedido chega com `AUREUS_SESSION` expirado/inválido ([SecurityConfig.java:62](../../backend-api/src/main/java/com/guilhermepagio/aureus/backend/security/SecurityConfig.java#L62)) — deferred, edge interaction outside Story 7.7 scope

#### Revisão independente de 2026-11-27 (`9e72466..HEAD` — 4 camadas: `blind-hunter`, `edge-case-hunter`, `verification-gap`, `acceptance-auditor`)

- [x] [Review][Patch] Isolar callback OAuth2 (`/login/oauth2/code/**`) da leitura e expiração de `AUREUS_SESSION` em `JwtAuthenticationFilter`, mantendo `requestId` e `tenantId=anon` no `MDC` (decisão do usuário em 2026-11-27 para evitar `Set-Cookie` duplicado e `tenantId` alheio em falhas OAuth2) ([JwtAuthenticationFilter.java:49-125](../../backend-api/src/main/java/com/guilhermepagio/aureus/backend/security/JwtAuthenticationFilter.java#L49-L125))
- [x] [Review][Patch] Adicionar guarda `request == null` e garantir `log.warn` mesmo se `delegate.handle` lançar exceção em `SecurityAccessDeniedHandler` ([SecurityAccessDeniedHandler.java:47-70](../../backend-api/src/main/java/com/guilhermepagio/aureus/backend/security/SecurityAccessDeniedHandler.java#L47-L70))
- [x] [Review][Patch] Fazer `trim()` antes de remover barras finais, tratar `frontendUrl` composto apenas por barras como fallback e garantir `log.warn` mesmo se `sendRedirect` lançar `IOException` em `OAuth2LoginFailureHandler` (com cobertura em `OAuth2LoginFailureHandlerTest`) ([OAuth2LoginFailureHandler.java:65-105](../../backend-api/src/main/java/com/guilhermepagio/aureus/backend/security/OAuth2LoginFailureHandler.java#L65-L105))
- [x] [Review][Patch] Verificar `!response.isCommitted()` antes de adicionar `Set-Cookie` de expiração em `JwtAuthenticationFilter` ([JwtAuthenticationFilter.java:90-100](../../backend-api/src/main/java/com/guilhermepagio/aureus/backend/security/JwtAuthenticationFilter.java#L90-L100))
- [x] [Review][Patch] Filtrar espaços Unicode (`isSpaceChar`) e caracteres `Character.FORMAT` (ex.: BIDI override/ZWSP), truncar sem partir pares substitutos UTF-16 e tornar sanitização de fallback lazy em `SecurityLogSupport` ([SecurityLogSupport.java:25-115](../../backend-api/src/main/java/com/guilhermepagio/aureus/backend/security/SecurityLogSupport.java#L25-L115))
- [x] [Review][Patch] Isolar `RuntimeException` no ramo sem sincronização ativa, guardar chamada aninhada dentro de `afterCommit()` e usar `SecurityLogSupport.resolveExceptionType(ex)` no erro de `TransactionAfterCommitExecutor` ([TransactionAfterCommitExecutor.java:21-98](../../backend-api/src/main/java/com/guilhermepagio/aureus/backend/service/TransactionAfterCommitExecutor.java#L21-L98))
- [x] [Review][Patch] Centralizar boilerplate repetido de log pós-commit (`CRIAR`/`ATUALIZAR`/`EXCLUIR`) entre os 6 serviços mantendo loggers e construtores originais ([ContaService.java:42-67](../../backend-api/src/main/java/com/guilhermepagio/aureus/backend/service/ContaService.java#L42-L67))
- [x] [Review][Patch] Adicionar testes diretos em `JwtAuthenticationFilter` para sanitização via `SecurityLogSupport` (ramos `WARN` e `DEBUG`), exceção anônima/`$` e guardas de `response` em `ContextAndMdcLifecycleTest` ([ContextAndMdcLifecycleTest.java:1051-1135](../../backend-api/src/test/java/com/guilhermepagio/aureus/backend/security/ContextAndMdcLifecycleTest.java#L1051-L1135))
- [x] [Review][Patch] Estender cobertura unitária de `afterCommit`/rollback para os 6 serviços (`criar`/`atualizar`/`excluir`) em `ContextAndMdcLifecycleTest` e cobrir falha no fallback/aninhamento em `TransactionAfterCommitExecutorTest` ([ContextAndMdcLifecycleTest.java:1200-1325](../../backend-api/src/test/java/com/guilhermepagio/aureus/backend/security/ContextAndMdcLifecycleTest.java#L1200-L1325))
- [x] [Review][Patch] Remover sobrescrita de `CsrfTokenRepository` via `WebTestUtils.setCsrfTokenRepository` em `SecurityIT` (isolando os testes de cadeia real em `SecurityCsrfRealFilterChainIT`), usar tenant único com limpeza `try/finally` e cobrir lacunas CSRF/`AuthorizationFilter`/callback OAuth2 ([SecurityCsrfRealFilterChainIT.java](../../backend-api/src/test/java/com/guilhermepagio/aureus/backend/security/SecurityCsrfRealFilterChainIT.java))
- [x] [Review][Patch] Cobrir ciclo HTTP das demais entidades (`ReceitaFixa`, `DespesaVariavel` com `localCompra`, `ReceitaVariavel`, `Categoria` `PUT`/`DELETE` `400`), falha de restrição no flush do commit e correlação individual por linha de console em `TransactionalLogAfterCommitIT` ([TransactionalLogAfterCommitIT.java:142-661](../../backend-api/src/test/java/com/guilhermepagio/aureus/backend/integration/TransactionalLogAfterCommitIT.java#L142-L661))
- [x] [Review][Patch] Reconciliar status da Story 7.7 (`spec-7-7`, `sprint-status.yaml`, `rastreabilidade.md`, `retomada-v1-pendencias-tecnicas-2026-11-14.md`), adicionar hash do commit avaliado em `epic-7-retro-item-7` e incluir `SecurityAccessDeniedHandler`, `SecurityLogSupport` e `TransactionAfterCommitExecutor` em `observabilidade.md` ([rastreabilidade.md:89-95](../../_bmad-output/specs/spec-epico-7/rastreabilidade.md#L89-L95))
- [x] [Review][Defer] Adotar `SecurityLogSupport` em `OAuth2LoginSuccessHandler`, `AuthController` e `GlobalExceptionHandler` ([OAuth2LoginSuccessHandler.java:74-81](../../backend-api/src/main/java/com/guilhermepagio/aureus/backend/security/OAuth2LoginSuccessHandler.java#L74-L81)) — deferred, pre-existing (já registrado em `deferred-work.md:1271-1273`)
- [x] [Review][Defer] Unificar helper de emissão/expiração do cookie `AUREUS_SESSION` entre `JwtAuthenticationFilter`, `AuthController` e `OAuth2LoginSuccessHandler` ([JwtAuthenticationFilter.java:90-99](../../backend-api/src/main/java/com/guilhermepagio/aureus/backend/security/JwtAuthenticationFilter.java#L90-L99)) — deferred, pre-existing (já registrado em `deferred-work.md:1265`)

## Spec Change Log

- **2026-11-27 (revisão independente `9e72466..HEAD`):** Após revisão em 4 camadas (`blind-hunter`, `edge-case-hunter`, `verification-gap`, `acceptance-auditor`), por decisão explícita de Guilherme (`1`), `JwtAuthenticationFilter` passou a isolar o callback `/login/oauth2/code/**` da leitura/expiração de `AUREUS_SESSION` mantendo `requestId` e `tenantId=anon` no `MDC`; aplicados e verificados 12 itens `patch` (guardas e `try/catch` com log em handlers, sanitização Unicode/surrogates em `SecurityLogSupport`, isolamento de exceção/aninhamento e centralização de logs em `TransactionAfterCommitExecutor`, separação da suíte de cadeia CSRF real em `SecurityCsrfRealFilterChainIT` e reconciliação documental).

## Design Notes

- `CsrfConfigurer.getDefaultAccessDeniedHandler(http)` reutiliza o handler de `ExceptionHandlingConfigurer` (`exceptionHandling().accessDeniedHandler(...)`), cobrindo `CsrfFilter` e `AuthorizationFilter` na camada de filtros sem duplicar `GlobalExceptionHandler`.
- Em `OAuth2LoginAuthenticationFilter`, `?error=...` vem da query string; logo `OAuth2LoginFailureHandler` restringe códigos a uma allowlist RFC/Spring (`motivo=oauth2_<codigo>`) com fallback `falha_autenticacao_oauth2`, ignorando query string e `getMessage()`.
- `TransactionAfterCommitExecutor` preserva construtores dos 6 serviços e executa na thread da requisição dentro de `afterCommit()` (antes do `finally` do filtro), mantendo o `MDC`.

## Verification

**Commands:**
- `./scripts/run-unit-tests.sh --with-integration` -- expected: exit code `0` (unitários backend, lint/Vitest/build frontend e Failsafe `*IT`).
- `git diff --check` -- expected: saída vazia.

**Results (2026-11-26 — entrega inicial):**
- **Fase Red (antes da implementação de produção):**
  - `./mvnw -B test -Dtest=OAuth2LoginFailureHandlerTest`: `Tests run: 5, Failures: 2` (ausência de log `WARN` na falha OAuth2).
  - `./mvnw -B verify -Pintegration-test -Dit.test=SecurityIT,TransactionalLogAfterCommitIT -Dtest=none`: `Tests run: 19, Failures: 4, Errors: 2` (ausência de `WARN`/`MDC` em CSRF `403` e falha OAuth2; sem expiração de cookie JWT em CSRF `403` com token inválido; emissão prematura de `INFO` antes do commit e durante rollback nos 6 serviços).
- **Fase Green inicial (`./scripts/run-unit-tests.sh --with-integration` — exit code `0`, duração `51s`):**
  - `[1/5]` Backend unitários (`./mvnw -B test`): `Tests run: 244, Failures: 0, Errors: 0, Skipped: 0`.
  - `[5/5]` Backend integração (`./mvnw -B verify -Pintegration-test`): Failsafe `*IT` `Tests run: 80, Failures: 0, Errors: 0, Skipped: 0`.

**Results (2026-11-27 — pós-patches da revisão em 4 camadas):**
- `./scripts/run-unit-tests.sh --with-integration` (exit code `0`, duração `60s`):
  - `[1/5]` Backend unitários (`./mvnw -B test`): `Tests run: 247, Failures: 0, Errors: 0, Skipped: 0` (inclui `OAuth2LoginFailureHandlerTest`: `6`, `ContextAndMdcLifecycleTest`: `13`, `TransactionAfterCommitExecutorTest`: `7`, `GlobalExceptionHandlerTest`: `19`, 6 `*ServiceTest` + `TenantValidationTest` + `ConsolidacaoServiceTest` + controllers/domínio).
  - `[2/5]` Frontend lint (`npm run lint` / `oxlint`): `Found 0 warnings and 0 errors.`
  - `[3/5]` Frontend Vitest (`npm test`): `Test Files 23 passed (23)`, `Tests 214 passed (214)`.
  - `[4/5]` Frontend build (`npm run build`): `1912 modules transformed.`, `built in 239ms`.
  - `[5/5]` Backend integração (`./mvnw -B verify -Pintegration-test` com Testcontainers): Surefire `Tests run: 247, Failures: 0, Errors: 0, Skipped: 0`; Failsafe `*IT` `Tests run: 81, Failures: 0, Errors: 0, Skipped: 0` (`SecurityIT`: `15`, `SecurityCsrfRealFilterChainIT`: `3`, `BackendApplicationIT`: `1`, `TransactionalLogAfterCommitIT`: `3`, `MultiTenancyIT`: `22`, `IndexMigrationIT`: `33`, `RestContractAndIntegrityIT`: `4`).
- `git diff --check`: saída vazia (exit code `0`).

## Suggested Review Order

**Correlação MDC pré-CsrfFilter e rejeições na camada de filtros**

- Antecipa o filtro JWT/MDC antes de `CsrfFilter` e registra o handler `403` compartilhado.
  [`SecurityConfig.java:41`](../../backend-api/src/main/java/com/guilhermepagio/aureus/backend/security/SecurityConfig.java#L41)

- Resolve `requestId`/`tenantId` lazy apenas em falha/debug e limpa contextos em `finally`.
  [`JwtAuthenticationFilter.java:41`](../../backend-api/src/main/java/com/guilhermepagio/aureus/backend/security/JwtAuthenticationFilter.java#L41)

- Classifica CSRF ausente/inválido vs acesso negado de filtro com `WARN` pós-delegação.
  [`SecurityAccessDeniedHandler.java:35`](../../backend-api/src/main/java/com/guilhermepagio/aureus/backend/security/SecurityAccessDeniedHandler.java#L35)

**Falhas OAuth2 e sanitização de logs de segurança**

- Emite `WARN` `status=302` com allowlist de códigos OAuth2 e guarda de resposta comprometida.
  [`OAuth2LoginFailureHandler.java:65`](../../backend-api/src/main/java/com/guilhermepagio/aureus/backend/security/OAuth2LoginFailureHandler.java#L65)

- Sanitiza matriz/fragmento/query, Unicode/controle, superclasses `$` e teto de tamanho em logs.
  [`SecurityLogSupport.java:25`](../../backend-api/src/main/java/com/guilhermepagio/aureus/backend/security/SecurityLogSupport.java#L25)

**Logs operacionais pós-commit nos 6 serviços de negócio**

- Adia callbacks para `afterCommit()` preservando snapshot do `MDC` e isolando `RuntimeException`.
  [`TransactionAfterCommitExecutor.java:21`](../../backend-api/src/main/java/com/guilhermepagio/aureus/backend/service/TransactionAfterCommitExecutor.java#L21)

- Encapsula logs `INFO` de `CRIAR`/`ATUALIZAR`/`EXCLUIR` mantendo construtores intactos nos 6 serviços.
  [`ContaService.java:43`](../../backend-api/src/main/java/com/guilhermepagio/aureus/backend/service/ContaService.java#L43)

- Aplica o mesmo padrão `afterCommit` nas operações financeiras com `contaId` e `categoriaId`.
  [`DespesaFixaService.java:91`](../../backend-api/src/main/java/com/guilhermepagio/aureus/backend/service/DespesaFixaService.java#L91)

**Testes e rastreabilidade**

- Prova CSRF `403` real com `CookieCsrfTokenRepository` (em cadeia isolada), falha OAuth2 e limpeza de `MDC`/contextos.
  [`SecurityCsrfRealFilterChainIT.java:53`](../../backend-api/src/test/java/com/guilhermepagio/aureus/backend/security/SecurityCsrfRealFilterChainIT.java#L53)
  [`SecurityIT.java:602`](../../backend-api/src/test/java/com/guilhermepagio/aureus/backend/security/SecurityIT.java#L602)

- Valida commit vs rollback real no PostgreSQL (`setRollbackOnly`, exceção e FK) nos 6 serviços.
  [`TransactionalLogAfterCommitIT.java:142`](../../backend-api/src/test/java/com/guilhermepagio/aureus/backend/integration/TransactionalLogAfterCommitIT.java#L142)

- Cobre sanitização, `SecurityAccessDeniedHandler`, rollback em serviço, `OAuth2LoginFailureHandler` e `TransactionAfterCommitExecutor`.
  [`TransactionAfterCommitExecutorTest.java:51`](../../backend-api/src/test/java/com/guilhermepagio/aureus/backend/service/TransactionAfterCommitExecutorTest.java#L51)

- Encerra `epic-7-retro-item-7-provar-por-teste-se-rejeicoes-csrf-403-e` e registra dois itens `defer`.
  [`sprint-status.yaml:200`](sprint-status.yaml#L200)
