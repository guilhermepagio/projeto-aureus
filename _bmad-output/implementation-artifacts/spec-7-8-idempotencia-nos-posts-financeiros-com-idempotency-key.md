---
title: 'Idempotência nos 6 POSTs de Negócio em /api/v1 com Idempotency-Key e Ciclo de Chave no Frontend'
type: 'feature'
story_key: '7-8-idempotencia-nos-posts-financeiros-com-idempotency-key'
epic: 7
capability: 'CAP-13'
dw: 'nenhum'
action_items: []
created: '2026-11-28'
status: 'done'
baseline_commit: '486997445e3bd92986ddd7198273120d6f5bac4c'
review_loop_iteration: 0
context:
  - '_bmad-output/implementation-artifacts/epic-7-context.md'
  - '_bmad-output/specs/spec-epico-7/observabilidade.md'
  - '_bmad-output/implementation-artifacts/retomada-v1-pendencias-tecnicas-2026-11-14.md'
---

<frozen-after-approval reason="human-owned intent — do not modify unless human renegotiates">

## Intent

**Problem:** Reenvios após queda de rede ou timeout nos 6 `POST`s de negócio sob `/api/v1` duplicam registros, e o `frontend-web` não gerencia o ciclo de `Idempotency-Key`.

**Approach:** Exigir `Idempotency-Key` (UUID) nos 6 `POST`s de negócio com controle persistente isolado por tenant via Flyway `V3` (apenas hash SHA-256 canônico e referência técnica), limpeza parametrizada em `application.yaml` e ciclo determinístico de UUID nos hooks `useCreate*` e modais do `frontend-web`.

## Boundaries & Constraints

**Always:**
- **Escopo:** `CAP-13` e `OBS-09`; `DW`: `nenhum`; `Action items`: `nenhum`.
- Exigir `Idempotency-Key` (UUID 8-4-4-4-12) nos 6 `POST`s de negócio (`/api/v1/{contas,categorias,despesas-fixas,despesas-variaveis,receitas-fixas,receitas-variaveis}`); isentar `POST /api/v1/auth/logout`, `GET`, `PUT` e `DELETE`.
- Manter `V1`/`V2` imutáveis; criar `V3__create_idempotency_keys.sql` com `UNIQUE (usuario_id, metodo, rota, idempotency_key)` sem FK para `usuarios`.
- Persistir apenas `request_hash` (SHA-256 hex canônico), `status`, `recurso_tipo`, `recurso_id`, `criado_em`, `expira_em` (UTC); proibir payload JSON, valores monetários, descrições ou observações na tabela.
- Parametrizar `app.idempotency.{ttl,cleanup-interval}` em `application.yaml` (env vars, padrão `24h`, sem padrão fixo em Java); limpar expirados em `ApplicationReadyEvent` (pós-Flyway) e `@Scheduled`.
- Logar `INFO` distinto no replay (`OBS-09`) sem reexecutar `CRIAR` e sem expor `Idempotency-Key` bruta em nenhum log.
- No frontend, gerar novo UUID ao abrir modal, ao editar qualquer campo (inclusive `observacoes`), após `200` e após HTTP `4xx`/`5xx`; reaproveitar UUID apenas após erro de rede (`ApiError` `0`/`TypeError`) ou timeout (`408`) sem edição, sem retry no `apiClient`.

**Ask First:**
- Mudar retorno `200 OK` dos 6 `POST`s, alterar constantes de `ApiPaths` (testado por `ApiPathsTest`), mudar `400`/`409`/`422` ou criar tabela de auditoria.

**Never:**
- Alterar `V1`/`V2`, construtores dos 6 serviços ou gravar JSON de resposta/valores financeiros na tabela de idempotência.

## I/O & Edge-Case Matrix

| Scenario | Input / State | Expected Output / Behavior | Error Handling |
|---|---|---|---|
| Header inválido/ausente | `POST` autenticado + CSRF sem `Idempotency-Key`, branco ou não-UUID | Rejeita antes de persistir (`ApiErrorResponse`) | `400 Bad Request` |
| Criação inédita/expirada | Chave UUID nova ou `expira_em <= agora` | Claim `EM_PROCESSAMENTO`, cria entidade, conclui atomicamente, retorna `200 OK` | Falha (`400`/`403`/`404`/`500`) libera chave; sem `CRIAR` |
| Replay idêntico válido | Chave `CONCLUIDO`, mesmo `request_hash`, não expirada | Consulta `buscarPorId(recurso_id)` do tenant -> `200 OK` atual; log `INFO` replay | Sem novo `CRIAR`; sem chave bruta no log |
| Replay pós-exclusão | Chave `CONCLUIDO`, mesmo `request_hash`, recurso excluído | `buscarPorId` vazio; log `INFO` replay sem recriar | `404 Not Found` (`ApiErrorResponse`) |
| Payload divergente | Mesma chave válida, `request_hash` distinto | Não cria nem altera registros | `422 Unprocessable Content` (`ApiErrorResponse`) |
| Concorrência em voo | Mesma chave/hash com execução simultânea `EM_PROCESSAMENTO` | Segunda requisição falha rápido sem lock longo | `409 Conflict` (`ApiErrorResponse`) |
| Isolamento tenant/rota | Mesmo UUID em outro `usuario_id` ou outra rota | Execuções independentes sem colisão nem vazamento | Chaves distintas |
| Limpeza TTL `24h` | Registros com `expira_em <= agora` no boot ou intervalo | Startup e `@Scheduled` removem expirados | Loga apenas quantidade |
| Ciclo UUID UI | Abrir / editar / `200` / `4xx`-`5xx` vs `408` ou erro de rede (`0`) | Renova UUID nos 4 primeiros; mantém apenas em rede/timeout sem edição | Preserva campos, erros e toast |

</frozen-after-approval>

## Code Map

- `backend-api/src/main/resources/db/migration/V3__create_idempotency_keys.sql` *(novo)* -- Tabela `idempotency_keys` (`UNIQUE (usuario_id, metodo, rota, idempotency_key)`, índice `expira_em`).
- `backend-api/src/main/resources/application.yaml` (L35-41) & `BackendApplication.java` (L5-11) -- `app.idempotency.{ttl,cleanup-interval}` (`${IDEMPOTENCY_TTL:24h}`, `${IDEMPOTENCY_CLEANUP_INTERVAL:24h}`), `@EnableScheduling`, `@ConfigurationPropertiesScan`.
- `backend-api/src/main/java/com/guilhermepagio/aureus/backend/idempotency/{IdempotencyProperties,IdempotencyKeySupport,IdempotencyService,IdempotencyCleanupScheduler}.java` *(novos)* -- Props validadas, header/UUID/SHA-256 Jackson 3, claim `REQUIRES_NEW` + conclusão atômica + replay/limpeza e scheduler boot/periódico.
- `backend-api/src/main/java/com/guilhermepagio/aureus/backend/exception/{InvalidIdempotencyKeyException,IdempotencyConflictException,IdempotencyPayloadMismatchException}.java` *(novos)* & `GlobalExceptionHandler.java` (L251-328) -- Mapear `400`, `409`, `422` (`HttpStatus.UNPROCESSABLE_CONTENT`) e `MissingRequestHeaderException`.
- `backend-api/src/main/java/com/guilhermepagio/aureus/backend/controller/{Conta,Categoria,DespesaFixa,DespesaVariavel,ReceitaFixa,ReceitaVariavel}Controller.java` -- Exigir `Idempotency-Key` nos 6 `POST`s e delegar a `IdempotencyService`.
- `backend-api/src/test/java/com/guilhermepagio/aureus/backend/{controller/*ControllerTest,integration/MultiTenancyIT,integration/RestContractAndIntegrityIT,integration/TransactionalLogAfterCommitIT,integration/IndexMigrationIT,security/SecurityIT,security/SecurityCsrfRealFilterChainIT}.java` -- Enviar `Idempotency-Key` nos 6 `POST`s; fixar `flyway("2")` nos testes V2 de `IndexMigrationIT`.
- `backend-api/src/test/java/com/guilhermepagio/aureus/backend/{idempotency/IdempotencyPropertiesTest,idempotency/IdempotencyKeySupportTest,idempotency/IdempotencyServiceTest,idempotency/IdempotencyCleanupSchedulerTest,integration/IdempotencyIT}.java` *(novos)* -- Suíte unitária e Testcontainers completa.
- `frontend-web/src/{utils/idempotencyKey.ts,hooks/useIdempotencyKey.ts}` *(novos)* & `hooks/use{Contas,Categorias,DespesasFixas,DespesasVariaveis,ReceitasFixas,ReceitasVariaveis}.ts` -- UUID/erro transporte e header `'Idempotency-Key'` nos 6 `useCreate*` (`{ data, idempotencyKey }`).
- `frontend-web/src/{pages/Contas/components/ContaFormModal.tsx,pages/Categorias/components/CategoriaFormModal.tsx,components/MovimentacaoForm/MovimentacaoFixaFormModal.tsx,components/MovimentacaoForm/MovimentacaoVariavelFormModal.tsx,pages/DespesasFixas/components/DespesaFixaFormModal.tsx,pages/ReceitasFixas/components/ReceitaFixaFormModal.tsx,pages/DespesasVariaveis/components/DespesaVariavelFormModal.tsx,pages/ReceitasVariaveis/components/ReceitaVariavelFormModal.tsx}` -- Ciclo `useIdempotencyKey` (abrir, `onChange` inclusive `observacoes`, `onSuccess`, `onError` HTTP vs rede/`408`).
- `frontend-web/src/{utils/idempotencyKey.test.ts,hooks/useIdempotencyKey.test.ts,services/apiClient.test.ts,hooks/apiEndpoints.hooks.test.ts,components/MovimentacaoForm/MovimentacaoForm.test.tsx,pages/Contas/components/ContaFormModal.test.tsx,pages/Categorias/components/CategoriaFormModal.test.tsx}` -- Atualizar asserts e cobrir fallback UUID, erro transporte (`status 0`, `408`, `4xx`/`5xx`), edição, `200`, sessão tardia e proteção anti-duplo envio.

## Tasks & Acceptance

**Execution:**
- [x] `backend-api/src/test/java/.../idempotency/{IdempotencyKeySupportTest,IdempotencyServiceTest}.java`, `integration/IdempotencyIT.java` & `frontend-web/src/hooks/useIdempotencyKey.test.ts` -- **Red:** Testar UUID `400`, replay `200`/`404`, `422`, `409`, liberação em falha, isolamento tenant/rota, TTL/limpeza, `OBS-09` e ciclo UI -- Garantir TDD.
- [x] `backend-api/src/main/resources/{db/migration/V3__create_idempotency_keys.sql,application.yaml}`, `BackendApplication.java` & `idempotency/*` & `exception/*` & `GlobalExceptionHandler.java` -- **Green (Backend Núcleo):** Criar `V3`, config YAML, scheduler boot/periódico, `IdempotencyKeySupport`, `IdempotencyService` e handlers `400`/`409`/`422` -- Atender IETF, sigilo e TTL.
- [x] `backend-api/src/main/java/.../controller/{Conta,Categoria,DespesaFixa,DespesaVariavel,ReceitaFixa,ReceitaVariavel}Controller.java` -- **Green (Controllers):** Validar `Idempotency-Key` e delegar os 6 `POST`s a `IdempotencyService` -- Proteger somente os 6 endpoints.
- [x] `backend-api/src/test/java/.../{controller/*ControllerTest,integration/*IT,security/*IT}.java` -- **Refactor (Testes Backend):** Enviar `Idempotency-Key` nos `POST`s existentes e ajustar `IndexMigrationIT` (`flyway("2")`) -- Eliminar regressões.
- [x] `frontend-web/src/{utils/idempotencyKey.ts,hooks/*,pages/*/components/*FormModal.tsx,components/MovimentacaoForm/*}` -- **Green (Frontend):** Propagar `{ data, idempotencyKey }` nos 6 `useCreate*` e aplicar ciclo UUID nos 6 modais e `observacoes` -- Garantir reenvio seguro sem retry no `apiClient`.
- [x] `frontend-web/src/{services/apiClient.test.ts,hooks/apiEndpoints.hooks.test.ts,components/MovimentacaoForm/MovimentacaoForm.test.tsx,pages/*/components/*FormModal.test.tsx}` -- **Refactor (Testes Frontend):** Atualizar asserts existentes e validar rotação/reuso nos 6 fluxos -- Cobrir todos os cenários UI.

**Acceptance Criteria:**
- Given requisição `POST` autenticada com CSRF válido em qualquer dos 6 endpoints de negócio, when `Idempotency-Key` está ausente/inválida, then responde `400` (`ApiErrorResponse`) antes de persistir; `POST /api/v1/auth/logout`, `GET`, `PUT` e `DELETE` seguem isentos.
- Given `Idempotency-Key` válida, when ocorrem falha (`400`/`403`/`404`/`500`), concorrência, replay idêntico/divergente ou expiração, then libera em falha, retorna `409` em voo, `422` em divergência, `200`/`404` no replay com log `INFO` sem chave bruta (`OBS-09`) e limpa expirados no boot e periodicamente.
- Given os 6 modais e `useCreate*` no frontend, when ocorre abertura, edição de campo, `200`, `4xx`/`5xx` ou `408`/erro de rede, then reutiliza o UUID apenas após rede/timeout sem edições e gera novo UUID nos demais casos.

### Review Findings

Revisão independente de 2026-11-28 sobre o diff completo desde `486997445e3bd92986ddd7198273120d6f5bac4c` com `blind-hunter`, `edge-case-hunter` e `verification-gap` em paralelo (`0` `intent_gap`, `0` `bad_spec`, `9` pacotes de `patch` aplicados e revalidados, `1` `defer` registrado em [deferred-work.md](deferred-work.md#L1279), `5` rejeitados):

- [x] [Review][Patch] **Alta** — Vincular conclusão e liberação da chave ao `id` da linha reivindicada (`INSERT ... RETURNING id`), registrar `TransactionSynchronization` para limpeza em rollback de transação externa e validar argumentos/`Locale.ROOT` ([IdempotencyService.java:102](../../backend-api/src/main/java/com/guilhermepagio/aureus/backend/idempotency/IdempotencyService.java#L102))
- [x] [Review][Patch] **Baixa** — Adicionar `chk_idempotency_keys_status_recurso` na `V3` garantindo nulidade/obrigatoriedade de `recurso_tipo` e `recurso_id` por estado ([V3__create_idempotency_keys.sql:16](../../backend-api/src/main/resources/db/migration/V3__create_idempotency_keys.sql#L16))
- [x] [Review][Patch] **Média** — Isolar `RuntimeException` em `limparAoIniciar()` (`ApplicationReadyEvent`) com log `WARN` sanitizado ([IdempotencyCleanupScheduler.java:24](../../backend-api/src/main/java/com/guilhermepagio/aureus/backend/idempotency/IdempotencyCleanupScheduler.java#L24))
- [x] [Review][Patch] **Baixa** — Usar `SecurityLogSupport.resolveMethod` e `resolveUri` nos 4 novos handlers de idempotência ([GlobalExceptionHandler.java:252](../../backend-api/src/main/java/com/guilhermepagio/aureus/backend/exception/GlobalExceptionHandler.java#L252))
- [x] [Review][Patch] **Média** — Limpar `keyRef` ao fechar o modal e isolar callbacks tardios via `sessionRef`/`issuedSessionRef` ([useIdempotencyKey.ts:15](../../frontend-web/src/hooks/useIdempotencyKey.ts#L15))
- [x] [Review][Patch] **Média** — Proteger `handleSubmit` contra duplo envio concorrente pré-renderização via `isSubmittingRef` nos modais ([ContaFormModal.tsx:41](../../frontend-web/src/pages/Contas/components/ContaFormModal.tsx#L41))
- [x] [Review][Patch] **Média** — Cobrir `IdempotencyProperties`, `IdempotencyCleanupScheduler`, `claimId`/rollback em `IdempotencyServiceTest`, replay pós-409 real + atomicidade transacional + catálogo `pg_constraint`/`pg_indexes` em `IdempotencyIT`, `400` nos 6 `*ControllerTest` e fallbacks no `GlobalExceptionHandlerTest` ([IdempotencyIT.java:555](../../backend-api/src/test/java/com/guilhermepagio/aureus/backend/integration/IdempotencyIT.java#L555))
- [x] [Review][Patch] **Média** — Cobrir fallbacks em `idempotencyKey.test.ts`, ciclo de sessão em `useIdempotencyKey.test.ts`, isenção de logout em `apiEndpoints.hooks.test.ts`, rotação em todos os campos e `ReceitaFixaFormModal`/duplo envio nos testes de modais ([MovimentacaoForm.test.tsx:809](../../frontend-web/src/components/MovimentacaoForm/MovimentacaoForm.test.tsx#L809))
- [x] [Review][Defer] Exibir banner inline de erro de servidor em `ContaFormModal` ao falhar `POST`/`PUT` alinhado aos demais modais ([ContaFormModal.tsx:50](../../frontend-web/src/pages/Contas/components/ContaFormModal.tsx#L50)) — deferred, pre-existing

## Spec Change Log

## Design Notes

- **Canonicalização:** `IdempotencyKeySupport` usa Jackson 3 `JsonMapper` (`SORT_PROPERTIES_ALPHABETICALLY`, `WRITE_BIGDECIMAL_AS_PLAIN`) normalizando `BigDecimal` com `stripTrailingZeros()` para `100.0` e `100.00` gerarem o mesmo SHA-256.
- **JDBC sem `@TenantId`:** `IdempotencyService` usa `NamedParameterJdbcTemplate` na tabela `idempotency_keys`, permitindo limpeza global fora de contexto HTTP (`TenantContext == null`) e `INSERT ... ON CONFLICT DO NOTHING` para `409`.
- **Transações:** Claim `EM_PROCESSAMENTO` comita em `REQUIRES_NEW` para visibilidade imediata entre threads; `*Service.criar` e `UPDATE ... SET status='CONCLUIDO'` compartilham a transação de negócio (preservando `afterCommit` do `CRIAR`); falhas removem `EM_PROCESSAMENTO` em `catch`.

## Verification

**Commands:**
- `./scripts/run-unit-tests.sh --with-integration` -- expected: exit code `0` (unitários backend, `oxlint`, Vitest, `vite build` e `*IT` com Testcontainers).
- `git diff --check` -- expected: saída vazia.

## Suggested Review Order

**Motor de idempotência e isolamento transacional**

- Coordena claim `REQUIRES_NEW` com `claimId`, conclusão atômica, replay `200`/`404` e limpeza em falha/rollback.
  [`IdempotencyService.java:102`](../../backend-api/src/main/java/com/guilhermepagio/aureus/backend/idempotency/IdempotencyService.java#L102)

- Valida UUID 8-4-4-4-12 estrito e calcula SHA-256 canônico via Jackson 3 sem expor segredos.
  [`IdempotencyKeySupport.java:64`](../../backend-api/src/main/java/com/guilhermepagio/aureus/backend/idempotency/IdempotencyKeySupport.java#L64)

- Define schema `idempotency_keys` isolado por tenant/rota/chave e invariantes `CHECK` sem dados financeiros.
  [`V3__create_idempotency_keys.sql:2`](../../backend-api/src/main/resources/db/migration/V3__create_idempotency_keys.sql#L2)

**Agendamento e contratos HTTP de entrada/erro**

- Executa limpeza de expirados no `ApplicationReadyEvent` (pós-Flyway) e em `@Scheduled` isolando falhas transitórias.
  [`IdempotencyCleanupScheduler.java:24`](../../backend-api/src/main/java/com/guilhermepagio/aureus/backend/idempotency/IdempotencyCleanupScheduler.java#L24)

- Exige `Idempotency-Key` nos 6 `POST`s de negócio mantendo `GET`/`PUT`/`DELETE` e logout isentos.
  [`ContaController.java:47`](../../backend-api/src/main/java/com/guilhermepagio/aureus/backend/controller/ContaController.java#L47)

- Mapeia `400`, `409` e `422` (`ApiErrorResponse`) com sanitização de URI sem expor chave bruta.
  [`GlobalExceptionHandler.java:252`](../../backend-api/src/main/java/com/guilhermepagio/aureus/backend/exception/GlobalExceptionHandler.java#L252)

**Ciclo de `Idempotency-Key` e proteção anti-duplo envio no frontend**

- Gerencia UUID por sessão do modal ignorando callbacks tardios e preservando chave apenas em rede/`408`.
  [`useIdempotencyKey.ts:15`](../../frontend-web/src/hooks/useIdempotencyKey.ts#L15)

- Classifica erros de transporte (`status 0`, `408`, `TypeError`) para habilitar reenvio seguro sem retry automático.
  [`idempotencyKey.ts:28`](../../frontend-web/src/utils/idempotencyKey.ts#L28)

- Conecta ciclo UUID, rotação em todos os campos (incluindo `observacoes`) e guarda `isSubmittingRef`.
  [`MovimentacaoVariavelFormModal.tsx:166`](../../frontend-web/src/components/MovimentacaoForm/MovimentacaoVariavelFormModal.tsx#L166)

**Periféricos: configuração, testes e rastreabilidade**

- Parametriza `app.idempotency.{ttl,cleanup-interval}` com padrão `24h` e variáveis de ambiente.
  [`application.yaml:38`](../../backend-api/src/main/resources/application.yaml#L38)

- Verifica os 6 `POST`s reais, `400`/`404`/`409`/`422`, atomicidade, limpeza e sigilo `OBS-09` no PostgreSQL.
  [`IdempotencyIT.java:242`](../../backend-api/src/test/java/com/guilhermepagio/aureus/backend/integration/IdempotencyIT.java#L242)

- Valida rotação/reuso nos modais compartilhados e wrappers de despesas/receitas, incluindo guarda de duplo envio.
  [`MovimentacaoForm.test.tsx:809`](../../frontend-web/src/components/MovimentacaoForm/MovimentacaoForm.test.tsx#L809)

- Registra `review` na história 7.8 e o item `defer` pré-existente de `ContaFormModal`.
  [`sprint-status.yaml:88`](sprint-status.yaml#L88)
  [`deferred-work.md:1279`](deferred-work.md#L1279)
