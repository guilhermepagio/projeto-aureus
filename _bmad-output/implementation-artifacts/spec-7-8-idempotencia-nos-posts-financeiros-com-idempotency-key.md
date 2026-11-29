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
review_loop_iteration: 1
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
- Parametrizar `app.idempotency.{ttl,cleanup-interval,in-progress-lease}` em `application.yaml` (env vars, padrão `24h` para TTL/limpeza e `5m` para lease em processamento, sem padrão fixo em Java); limpar expirados em `ApplicationReadyEvent` (pós-Flyway) e `@Scheduled`.
- Logar `INFO` distinto no replay (`OBS-09`) sem reexecutar `CRIAR` e sem expor `Idempotency-Key` bruta em nenhum log.
- No frontend, gerar novo UUID ao abrir modal, ao editar qualquer campo (inclusive `observacoes`), após `200` e após HTTP `4xx`/`5xx` definitivos; reaproveitar UUID apenas após erro de rede (`ApiError` `0`/`TypeError`), timeout (`408`), conflito em voo (`409`) ou erro transitório de gateway (`502`/`503`/`504`) sem edição, sem retry no `apiClient`.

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
| Ciclo UUID UI | Abrir / editar / `200` / `4xx`-`5xx` definitivos vs `0`/`408`/`409`/`502`-`504` | Renova UUID nos 4 primeiros; mantém apenas em rede/timeout/`409`/`502`-`504` sem edição | Preserva campos, erros e toast |

</frozen-after-approval>

## Code Map

- `backend-api/src/main/resources/db/migration/V3__create_idempotency_keys.sql` *(novo)* -- Tabela `idempotency_keys` (`UNIQUE (usuario_id, metodo, rota, idempotency_key)`, índice `expira_em`).
- `backend-api/src/main/resources/application.yaml` (L35-42), `backend-api/.env.example` (L22-25) & `BackendApplication.java` (L5-11) -- `app.idempotency.{ttl,cleanup-interval,in-progress-lease}` (`${IDEMPOTENCY_TTL:24h}`, `${IDEMPOTENCY_CLEANUP_INTERVAL:24h}`, `${IDEMPOTENCY_IN_PROGRESS_LEASE:5m}`), `@EnableScheduling`, `@ConfigurationPropertiesScan`.
- `backend-api/src/main/java/com/guilhermepagio/aureus/backend/idempotency/{IdempotencyProperties,IdempotencyKeySupport,IdempotencyService,IdempotencyCleanupScheduler}.java` *(novos)* -- Props validadas, header/UUID/SHA-256 Jackson 3, claim `REQUIRES_NEW` + conclusão atômica + replay/limpeza e scheduler boot/periódico.
- `backend-api/src/main/java/com/guilhermepagio/aureus/backend/exception/{InvalidIdempotencyKeyException,IdempotencyConflictException,IdempotencyPayloadMismatchException}.java` *(novos)* & `GlobalExceptionHandler.java` (L251-328) -- Mapear `400`, `409`, `422` (`HttpStatus.UNPROCESSABLE_CONTENT`) e `MissingRequestHeaderException`.
- `backend-api/src/main/java/com/guilhermepagio/aureus/backend/controller/{Conta,Categoria,DespesaFixa,DespesaVariavel,ReceitaFixa,ReceitaVariavel}Controller.java` -- Exigir `Idempotency-Key` nos 6 `POST`s e delegar a `IdempotencyService`.
- `backend-api/src/test/java/com/guilhermepagio/aureus/backend/{controller/*ControllerTest,exception/GlobalExceptionHandlerTest,security/ContextAndMdcLifecycleTest,integration/MultiTenancyIT,integration/RestContractAndIntegrityIT,integration/TransactionalLogAfterCommitIT,integration/IndexMigrationIT,security/SecurityIT,security/SecurityCsrfRealFilterChainIT}.java` -- Enviar `Idempotency-Key` nos 6 `POST`s; cobrir logs/fallbacks de erro; fixar `flyway("2")` nos testes V2 de `IndexMigrationIT`.
- `backend-api/src/test/java/com/guilhermepagio/aureus/backend/{idempotency/IdempotencyPropertiesTest,idempotency/IdempotencyKeySupportTest,idempotency/IdempotencyServiceTest,idempotency/IdempotencyCleanupSchedulerTest,integration/IdempotencyIT}.java` *(novos)* -- Suíte unitária e Testcontainers completa.
- `frontend-web/src/{utils/idempotencyKey.ts,hooks/useIdempotencyKey.ts}` *(novos)* & `hooks/use{Contas,Categorias,DespesasFixas,DespesasVariaveis,ReceitasFixas,ReceitasVariaveis}.ts` -- UUID/erro transporte e header `'Idempotency-Key'` nos 6 `useCreate*` (`{ data, idempotencyKey }`).
- `frontend-web/src/{pages/Contas/components/ContaFormModal.tsx,pages/Categorias/components/CategoriaFormModal.tsx,components/MovimentacaoForm/MovimentacaoFixaFormModal.tsx,components/MovimentacaoForm/MovimentacaoVariavelFormModal.tsx,pages/DespesasFixas/components/DespesaFixaFormModal.tsx,pages/ReceitasFixas/components/ReceitaFixaFormModal.tsx,pages/DespesasVariaveis/components/DespesaVariavelFormModal.tsx,pages/ReceitasVariaveis/components/ReceitaVariavelFormModal.tsx}` -- Ciclo `useIdempotencyKey` (abrir, `onChange` inclusive `observacoes`, `onSuccess`, `onError` HTTP definitivos vs `0`/`TypeError`/`408`/`409`/`502`-`504`).
- `frontend-web/src/{utils/idempotencyKey.test.ts,hooks/useIdempotencyKey.test.ts,services/apiClient.test.ts,hooks/apiEndpoints.hooks.test.ts,components/MovimentacaoForm/MovimentacaoForm.test.tsx,pages/Contas/components/ContaFormModal.test.tsx,pages/Categorias/components/CategoriaFormModal.test.tsx}` -- Atualizar asserts (corpo `data`, `Header` logout, `toasts`/invalidação e não retentativa) e cobrir fallback UUID, `0`/`TypeError`/`408`/`409`/`502`-`504` vs `4xx`/`5xx`, edição, `200`, sessão tardia e proteção anti-duplo envio.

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
- Given os 6 modais e `useCreate*` no frontend, when ocorre abertura, edição de campo, `200`, `4xx`/`5xx` definitivos ou `0`/`408`/`409`/`502`-`504`, then reutiliza o UUID apenas após rede/timeout/`409`/`502`-`504` sem edições e gera novo UUID nos demais casos.

### Review Findings

Revisão independente de 2026-11-28 sobre o diff completo desde `486997445e3bd92986ddd7198273120d6f5bac4c` com `blind-hunter`, `edge-case-hunter` e `verification-gap` em paralelo (`0` `intent_gap`, `0` `bad_spec`, `9` pacotes de `patch` aplicados e revalidados, `1` `defer` registrado em [deferred-work.md](deferred-work.md#L1279), `5` rejeitados):

- [x] [Review][Patch] **Alta** — Vincular conclusão e liberação da chave ao `id` da linha reivindicada (`INSERT ... RETURNING id`), registrar `TransactionSynchronization` para limpeza em rollback de transação externa e validar argumentos/`Locale.ROOT` ([IdempotencyService.java:102](../../backend-api/src/main/java/com/guilhermepagio/aureus/backend/idempotency/IdempotencyService.java#L102))
- [x] [Review][Patch] **Baixa** — Adicionar `chk_idempotency_keys_status_recurso` na `V3` garantindo nulidade/obrigatoriedade de `recurso_tipo` e `recurso_id` por estado ([V3__create_idempotency_keys.sql:16](../../backend-api/src/main/resources/db/migration/V3__create_idempotency_keys.sql#L16))
- [x] [Review][Patch] **Média** — Isolar `RuntimeException` em `limparAoIniciar()` (`ApplicationReadyEvent`) com log `WARN` sanitizado ([IdempotencyCleanupScheduler.java:24](../../backend-api/src/main/java/com/guilhermepagio/aureus/backend/idempotency/IdempotencyCleanupScheduler.java#L24))
- [x] [Review][Patch] **Baixa** — Usar `SecurityLogSupport.resolveMethod` e `resolveUri` nos 4 novos handlers de idempotência ([GlobalExceptionHandler.java:252](../../backend-api/src/main/java/com/guilhermepagio/aureus/backend/exception/GlobalExceptionHandler.java#L252))
- [x] [Review][Patch] **Média** — Limpar `keyRef` ao fechar o modal e isolar callbacks tardios via `sessionRef`/`issuedSessionRef` ([useIdempotencyKey.ts:15](../../frontend-web/src/hooks/useIdempotencyKey.ts#L15))
- [x] [Review][Patch] **Média** — Proteger `handleSubmit` contra duplo envio concorrente pré-renderização via `isSubmittingRef` nos modais ([ContaFormModal.tsx:48](../../frontend-web/src/pages/Contas/components/ContaFormModal.tsx#L48))
- [x] [Review][Patch] **Média** — Cobrir `IdempotencyProperties`, `IdempotencyCleanupScheduler`, `claimId`/rollback em `IdempotencyServiceTest`, replay pós-409 real + atomicidade transacional + catálogo `pg_constraint`/`pg_indexes` em `IdempotencyIT`, `400` nos 6 `*ControllerTest` e fallbacks no `GlobalExceptionHandlerTest` ([IdempotencyIT.java:627](../../backend-api/src/test/java/com/guilhermepagio/aureus/backend/integration/IdempotencyIT.java#L627))
- [x] [Review][Patch] **Média** — Cobrir fallbacks em `idempotencyKey.test.ts`, ciclo de sessão em `useIdempotencyKey.test.ts`, isenção de logout em `apiEndpoints.hooks.test.ts`, rotação em todos os campos e `ReceitaFixaFormModal`/duplo envio nos testes de modais ([MovimentacaoForm.test.tsx:903](../../frontend-web/src/components/MovimentacaoForm/MovimentacaoForm.test.tsx#L903))
- [x] [Review][Defer] Exibir banner inline de erro de servidor em `ContaFormModal` ao falhar `POST`/`PUT` alinhado aos demais modais ([ContaFormModal.tsx:48](../../frontend-web/src/pages/Contas/components/ContaFormModal.tsx#L48)) — deferred, pre-existing

Revisão independente de 2026-11-29 sobre o recorte de código de produção (`4869974..195e8b9` + ajustes pós-revisão no working tree, 33 arquivos, 2167 linhas) com `blind-hunter`, `edge-case-hunter`, `verification-gap` e `acceptance-auditor` em paralelo (`2` decisões convertidas em patch por Guilherme, `13` pacotes de `patch` aplicados e revalidados, `1` `defer` registrado em [deferred-work.md](deferred-work.md#L1286), `6` rejeitados):

- [x] [Review][Patch] Adicionar `app.idempotency.in-progress-lease` (`5m` padrão no YAML) para `EM_PROCESSAMENTO` e gravar `expira_em = now + ttl` em `markCompleted` ([IdempotencyService.java:233](../../backend-api/src/main/java/com/guilhermepagio/aureus/backend/idempotency/IdempotencyService.java#L233))
- [x] [Review][Patch] Preservar `Idempotency-Key` em `409`, `502`, `503` e `504` em `isRetryableTransportError` e reconciliar a spec `7.8` e testes ([idempotencyKey.ts:28](../../frontend-web/src/utils/idempotencyKey.ts#L28))
- [x] [Review][Patch] Validar `recurso_tipo` armazenado antes de atender replay em `IdempotencyService` [IdempotencyService.java:293](../../backend-api/src/main/java/com/guilhermepagio/aureus/backend/idempotency/IdempotencyService.java#L293)
- [x] [Review][Patch] Reaproveitar chave normalizada retornada por `validateAndNormalize` nos 6 controllers em vez de descartá-la e repassar a bruta [ContaController.java:51](../../backend-api/src/main/java/com/guilhermepagio/aureus/backend/controller/ContaController.java#L51)
- [x] [Review][Patch] Rejeitar payload `null` em `hashRequest` e caracteres de controle ASCII em `validateAndNormalize` [IdempotencyKeySupport.java:64](../../backend-api/src/main/java/com/guilhermepagio/aureus/backend/idempotency/IdempotencyKeySupport.java#L64)
- [x] [Review][Patch] Invalidar sessão/estado de `useIdempotencyKey` ao desmontar modal com `isOpen` ativo para ignorar callbacks tardios [useIdempotencyKey.ts:28](../../frontend-web/src/hooks/useIdempotencyKey.ts#L28)
- [x] [Review][Patch] Bloquear fechamento pré-renderização e evitar rotação desnecessária de chave quando campo não muda de valor nos modais [MovimentacaoFixaFormModal.tsx:101](../../frontend-web/src/components/MovimentacaoForm/MovimentacaoFixaFormModal.tsx#L101)
- [x] [Review][Patch] Liberar `isSubmittingRef` em `catch` se `onSubmit` lançar exceção síncrona nos modais de movimentação [MovimentacaoFixaFormModal.tsx:172](../../frontend-web/src/components/MovimentacaoForm/MovimentacaoFixaFormModal.tsx#L172)
- [x] [Review][Patch] Cobrir recuperação de `isSubmittingRef` após falha (`onError`/`onSettled`) em modo edição nos testes de `ContaFormModal` e `CategoriaFormModal` [ContaFormModal.test.tsx:277](../../frontend-web/src/pages/Contas/components/ContaFormModal.test.tsx#L277)
- [x] [Review][Patch] Cobrir `callbacks.onSuccess()` e fechamento/reabertura (`isOpen`) em `MovimentacaoVariavelFormModal` e wrappers variáveis [MovimentacaoForm.test.tsx:1059](../../frontend-web/src/components/MovimentacaoForm/MovimentacaoForm.test.tsx#L1059)
- [x] [Review][Patch] Cobrir isolamento de exceção e sigilo de log `WARN` quando `releaseInProgressSafely` falhar no `DELETE` `REQUIRES_NEW` [IdempotencyServiceTest.java:702](../../backend-api/src/test/java/com/guilhermepagio/aureus/backend/idempotency/IdempotencyServiceTest.java#L702)
- [x] [Review][Patch] Cobrir ramos de retentativa em `claimOrInspect` após colisão com `existingRows.isEmpty()` ou linha expirada [IdempotencyServiceTest.java:737](../../backend-api/src/test/java/com/guilhermepagio/aureus/backend/idempotency/IdempotencyServiceTest.java#L737)
- [x] [Review][Patch] Cobrir corrida simultânea real no PostgreSQL sobre chave inédita com barreira em `IdempotencyIT` [IdempotencyIT.java:733](../../backend-api/src/test/java/com/guilhermepagio/aureus/backend/integration/IdempotencyIT.java#L733)
- [x] [Review][Defer] Associar `<label htmlFor="categoria-descricao">` com `role="alert"` em `CategoriaFormModal` e manter banner inline em `ContaFormModal` já diferido em `deferred-work.md` [CategoriaFormModal.tsx:117](../../frontend-web/src/pages/Categorias/components/CategoriaFormModal.tsx#L117) — deferred, pre-existing

Revisão independente de 2026-11-29 sobre o recorte de testes adaptados do backend (`13` arquivos: `*ControllerTest`, `GlobalExceptionHandlerTest` e testes de integração/segurança existentes; `1296` linhas de diff) com `blind-hunter`, `edge-case-hunter`, `verification-gap` e `acceptance-auditor` em paralelo (`0` `decision-needed`, `3` `patch`, `0` `defer`, `11` rejeitados):

- [x] [Review][Patch] **Média** — Cobrir logs `WARN` estruturados (`status=`, `method=`, `uri=`, `excecao=`, `regra=`) e sanitização via `SecurityLogSupport` para os 4 handlers de idempotência (`handleMissingRequestHeader`, `handleInvalidIdempotencyKey`, `handleIdempotencyConflict`, `handleIdempotencyPayloadMismatch`) [ContextAndMdcLifecycleTest.java:639](../../backend-api/src/test/java/com/guilhermepagio/aureus/backend/security/ContextAndMdcLifecycleTest.java#L639)
- [x] [Review][Patch] **Média** — Verificar normalização de `Idempotency-Key` (maiúsculas e espaços laterais convertidos em UUID minúsculo) ao delegar a `IdempotencyService.execute` nos 6 `*ControllerTest` [ContaControllerTest.java:99](../../backend-api/src/test/java/com/guilhermepagio/aureus/backend/controller/ContaControllerTest.java#L99)
- [x] [Review][Patch] **Média** — Verificar chave em branco (`"   "`), não vazamento da chave bruta em `$.message` e `verifyNoInteractions` com serviço de domínio e `IdempotencyService` nos cenários de rejeição (`400`) nos 6 `*ControllerTest` [ContaControllerTest.java:124](../../backend-api/src/test/java/com/guilhermepagio/aureus/backend/controller/ContaControllerTest.java#L124)

Revisão independente de 2026-11-29 sobre o recorte das novas suítes de idempotência do backend e extensão de `ContextAndMdcLifecycleTest` (`6` arquivos, `2283` linhas de diff desde `4869974`) com `blind-hunter`, `edge-case-hunter`, `verification-gap` e `acceptance-auditor` em paralelo (`0` `decision-needed`, `9` `patch` aplicados e revalidados, `0` `defer`, `3` rejeitados):

- [x] [Review][Patch] **Alta** — Cobrir expiração, reivindicação e limpeza de lease `EM_PROCESSAMENTO` (`in-progress-lease` de `5m` e fronteira `expira_em <= agora`) em PostgreSQL ([IdempotencyIT.java:1129](../../backend-api/src/test/java/com/guilhermepagio/aureus/backend/integration/IdempotencyIT.java#L1129))
- [x] [Review][Patch] **Alta** — Isolar o teste de boot (`ApplicationReadyEvent` com `cleanup-interval=24h`) do agendamento periódico (`150ms`) sem corrida, usar `System.nanoTime()` no polling e validar contagem exata (`removidos=2` para `CONCLUIDO` e `EM_PROCESSAMENTO`) em `IdempotencyIT` ([IdempotencyIT.java:1215](../../backend-api/src/test/java/com/guilhermepagio/aureus/backend/integration/IdempotencyIT.java#L1215))
- [x] [Review][Patch] **Alta** — Verificar replay com payload idêntico e expiração isolada por tenant/rota em `deveIsolarPorTenantERota`, além das colunas da `UNIQUE` e ausência de FK em `idempotency_keys` ([IdempotencyIT.java:1012](../../backend-api/src/test/java/com/guilhermepagio/aureus/backend/integration/IdempotencyIT.java#L1012))
- [x] [Review][Patch] **Média** — Usar templates `REQUIRED`/`REQUIRES_NEW` distintos em `IdempotencyServiceTest`, cobrir ramos/SQL restantes (incluindo guarda `released` pós-exceção/rollback) e isolar `TransactionSynchronizationManager` e `Locale.Category` ([IdempotencyServiceTest.java:73](../../backend-api/src/test/java/com/guilhermepagio/aureus/backend/idempotency/IdempotencyServiceTest.java#L73))
- [x] [Review][Patch] **Média** — Liberar `allowCreatorFinish.countDown()` e aguardar `awaitTermination` em `finally` e ampliar a tolerância de tempo nos testes concorrentes e de TTL de `IdempotencyIT` ([IdempotencyIT.java:627](../../backend-api/src/test/java/com/guilhermepagio/aureus/backend/integration/IdempotencyIT.java#L627))
- [x] [Review][Patch] **Média** — Cobrir `422` em `EM_PROCESSAMENTO` com replay preservado, log `CRIAR` na criação inicial, isenção `GET` dos 6 recursos/duplo `DELETE`, `idempotency_keys` preservada nos `400` iniciais e asserções de resposta/MDC/recuperação nas falhas em `IdempotencyIT` ([IdempotencyIT.java:143](../../backend-api/src/test/java/com/guilhermepagio/aureus/backend/integration/IdempotencyIT.java#L143))
- [x] [Review][Patch] **Média** — Validar resolução de `IDEMPOTENCY_TTL`, `IDEMPOTENCY_CLEANUP_INTERVAL` e `IDEMPOTENCY_IN_PROGRESS_LEASE` via `application.yaml`, duração negativa de `in-progress-lease`, limite `@DurationMin(1ms)` e ausência de padrões fixos em Java em `IdempotencyPropertiesTest` ([IdempotencyPropertiesTest.java:57](../../backend-api/src/test/java/com/guilhermepagio/aureus/backend/idempotency/IdempotencyPropertiesTest.java#L57))
- [x] [Review][Patch] **Média** — Verificar `getThrowableProxy() == null`, atributos estruturados de log (`resultado=replay`/`recurso_nao_encontrado`, `method=`, `uri=`) e canários de chave/cabeçalho/exceção (`OBS-09`/`OBS-04`) nos testes de log, incluindo `ContextAndMdcLifecycleTest` ([ContextAndMdcLifecycleTest.java:639](../../backend-api/src/test/java/com/guilhermepagio/aureus/backend/security/ContextAndMdcLifecycleTest.java#L639))
- [x] [Review][Patch] **Baixa** — Cobrir o método estático `IdempotencyKeySupport.validateAndNormalize`, mensagens distintas ausente vs inválido, caracteres Unicode/hifens incorretos e canonicalização de `BigDecimal` negativo/`1E-7`/DTOs em `IdempotencyKeySupportTest` ([IdempotencyKeySupportTest.java:24](../../backend-api/src/test/java/com/guilhermepagio/aureus/backend/idempotency/IdempotencyKeySupportTest.java#L24))

Revisão independente de 2026-11-29 sobre a fatia final (7 suítes de testes do `frontend-web` e 3 artefatos `_bmad-output`; `10` arquivos, `1875` linhas de diff em 3 lotes) com `blind-hunter`, `edge-case-hunter`, `verification-gap` e `acceptance-auditor` em paralelo (`0` `decision-needed`, `11` `patch` aplicados e revalidados, `0` novos `defer`, `10` rejeitados):

- [x] [Review][Patch] **Alta** — Corrigir verificação quebrada da rotação pós-`200 OK` (`handleSuccess`) nos testes de `ContaFormModal`, `CategoriaFormModal` e nos 4 modais de movimentação, reenviando sem fechar (`isOpen={true}`) nem editar campos após `callbacks.onSuccess()` ([MovimentacaoForm.test.tsx:1031](../../frontend-web/src/components/MovimentacaoForm/MovimentacaoForm.test.tsx#L1031))
- [x] [Review][Patch] **Alta** — Validar `reqInit.body` (`POST` com payload `data` desempacotado), contagem exata de requisições (1 `GET` inicial, 3 mutações e 3 refetches de invalidação) e `instanceof Headers` em `assertChamadasCrud` para os 6 hooks `useCreate*` em `apiEndpoints.hooks.test.ts` ([apiEndpoints.hooks.test.ts:72](../../frontend-web/src/hooks/apiEndpoints.hooks.test.ts#L72))
- [x] [Review][Patch] **Média** — Substituir `.mockImplementation(...)` permanente por `mockImplementationOnce` e resetar os 8 mocks de mutação em `beforeEach`/`afterEach` para evitar vazamento entre testes em `MovimentacaoForm.test.tsx` ([MovimentacaoForm.test.tsx:903](../../frontend-web/src/components/MovimentacaoForm/MovimentacaoForm.test.tsx#L903))
- [x] [Review][Patch] **Média** — Envolver chamadas diretas a `callbacks.onError(...)`/`onSettled(...)` em `act(...)` e validar renderização do erro inline (`role="alert"`) nos testes de concorrência em `CategoriaFormModal.test.tsx` e `MovimentacaoForm.test.tsx` ([CategoriaFormModal.test.tsx:162](../../frontend-web/src/pages/Categorias/components/CategoriaFormModal.test.tsx#L162))
- [x] [Review][Patch] **Média** — Cobrir invalidação de query keys, `toast.success`/`toast.error`, falhas `0`/`408`/`409`/`422`/`500` sem retry automático em `useCreate*` (com `QueryClient` padrão) e fluxo real de `Header` (`/api/v1/auth/logout`) contra `fetch` sem `Idempotency-Key` ([apiEndpoints.hooks.test.ts:404](../../frontend-web/src/hooks/apiEndpoints.hooks.test.ts#L404))
- [x] [Review][Patch] **Média** — Completar cobertura dos ciclos de `Idempotency-Key`, `409`/`502`/`503`/`504`/`TypeError`, simetria para `ReceitaFixa`/`ReceitaVariavel` e `PUT` em `DespesaFixa`/`DespesaVariavel`, `.trim()`/`undefined`, edições no-op, reabertura pós-`0`/`408`, reuso pós-erro síncrono, `onSettled`/`isPending: true`, botão `Fechar modal` (`X`), callbacks tardios e troca de item em edição nos testes de modais ([MovimentacaoForm.test.tsx:1254](../../frontend-web/src/components/MovimentacaoForm/MovimentacaoForm.test.tsx#L1254))
- [x] [Review][Patch] **Média** — Cobrir `expectedKey` em casos positivos, callbacks tardios após `onFieldChange` na mesma sessão, `rotateKey()`, duplicidade/pré-`getKey()`, idempotência de `getKey()`, `StrictMode`, transições de `scope` (`15->16`, `15->null`, `!isOpen`) e limite de `fixedKeys` em `useIdempotencyKey.test.ts` ([useIdempotencyKey.test.ts:24](../../frontend-web/src/hooks/useIdempotencyKey.test.ts#L24))
- [x] [Review][Patch] **Média** — Validar cabeçalhos `Idempotency-Key`/`X-XSRF-TOKEN` e `ApiError` nos testes `500` e `408`, cobrir cancelamento via `AbortSignal` externo e ausência de retentativa em `409`/`422`/`502`/`503`/`504` em `apiClient.test.ts` ([apiClient.test.ts:717](../../frontend-web/src/services/apiClient.test.ts#L717))
- [x] [Review][Patch] **Baixa** — Verificar `IDEMPOTENCY_KEY_HEADER`, bytes extremos `0x00`/`0xff`, `globalThis.crypto = {}` e casos de fronteira em `isRetryableTransportError` (`429`, `NaN`, `undefined`, `Error` com `.status`, primitivos) em `idempotencyKey.test.ts` ([idempotencyKey.test.ts:21](../../frontend-web/src/utils/idempotencyKey.test.ts#L21))
- [x] [Review][Patch] **Média** — Alinhar status/metadados da Story 7.8 (`status: done`, `sprint-status.yaml`, `rastreabilidade.md`, `retomada-v1-pendencias-tecnicas-2026-11-14.md`), preencher `Verification` com data/resultados reais pós-patches e atualizar trechos desatualizados (`409`/`502`-`504`, `in-progress-lease` `5m`, suítes de teste no `Code Map` e `backend-api/.env.example`) ([spec-7-8-idempotencia-nos-posts-financeiros-com-idempotency-key.md:10](spec-7-8-idempotencia-nos-posts-financeiros-com-idempotency-key.md#L10))
- [x] [Review][Patch] **Baixa** — Padronizar entrada `CategoriaFormModal` em `deferred-work.md` (`source_spec`/`summary`/`evidence`), incluir ambos os itens diferidos em `Suggested Review Order` e corrigir números de linha/âncoras deslocados após patches ([deferred-work.md:1286](deferred-work.md#L1286))

## Spec Change Log

- **2026-11-29 (Code Review — recorte produção):** Renegociação aprovada por Guilherme para introduzir `app.idempotency.in-progress-lease` (`${IDEMPOTENCY_IN_PROGRESS_LEASE:5m}`) em registros `EM_PROCESSAMENTO` (renovando `expira_em = now + ttl` em `markCompleted`) e preservar `Idempotency-Key` no frontend em respostas `409`, `502`, `503` e `504` sem edição.

## Design Notes

- **Canonicalização:** `IdempotencyKeySupport` usa Jackson 3 `JsonMapper` (`SORT_PROPERTIES_ALPHABETICALLY`, `WRITE_BIGDECIMAL_AS_PLAIN`) normalizando `BigDecimal` com `stripTrailingZeros()` para `100.0` e `100.00` gerarem o mesmo SHA-256.
- **JDBC sem `@TenantId`:** `IdempotencyService` usa `NamedParameterJdbcTemplate` na tabela `idempotency_keys`, permitindo limpeza global fora de contexto HTTP (`TenantContext == null`) e `INSERT ... ON CONFLICT DO NOTHING` para `409`.
- **Transações:** Claim `EM_PROCESSAMENTO` comita em `REQUIRES_NEW` para visibilidade imediata entre threads; `*Service.criar` e `UPDATE ... SET status='CONCLUIDO'` compartilham a transação de negócio (preservando `afterCommit` do `CRIAR`); falhas removem `EM_PROCESSAMENTO` em `catch`.

## Verification

- **Data:** `2026-11-29`
- **Revisão avaliada:** Diff completo desde `baseline_commit` (`486997445e3bd92986ddd7198273120d6f5bac4c`, incluindo `backend-api/.env.example` e todos os patches aplicados nas 4 fatias de revisão).
- **Comandos e resultados:**
  - `./scripts/run-unit-tests.sh --with-integration` (`exit code 0`, `62s` pós-patches de código e testes):
    - `[1/5]` Backend unitários (`./mvnw -B test`): `Tests run: 286, Failures: 0, Errors: 0, Skipped: 0`.
    - `[2/5]` Linter frontend (`oxlint`): `Found 0 warnings and 0 errors` em `88` arquivos.
    - `[3/5]` Testes frontend (`vitest run --environment jsdom`): `27` arquivos aprovados (`27`), `274` testes aprovados (`274`).
    - `[4/5]` Typecheck e build (`tsc -b && vite build`): concluído em `245ms`.
    - `[5/5]` Integração backend (`failsafe` com Testcontainers PostgreSQL): `Tests run: 93, Failures: 0, Errors: 0, Skipped: 0` (`12` em `IdempotencyIT`, `33` em `IndexMigrationIT`, `22` em `MultiTenancyIT`, `15` em `SecurityIT`, `3` em `SecurityCsrfRealFilterChainIT`, `3` em `TransactionalLogAfterCommitIT`, `4` em `RestContractAndIntegrityIT`, `1` em `BackendApplicationIT`).
  - `git diff --check`: saída vazia (`exit code 0`), verificado após o encerramento dos artefatos.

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

- Gerencia UUID por sessão do modal ignorando callbacks tardios e preservando chave apenas em rede/`0`/`TypeError`/`408`/`409`/`502`-`504`.
  [`useIdempotencyKey.ts:15`](../../frontend-web/src/hooks/useIdempotencyKey.ts#L15)

- Classifica erros de transporte/transitórios (`status 0`, `TypeError`, `408`, `409`, `502`, `503`, `504`) para habilitar reenvio seguro sem retry automático.
  [`idempotencyKey.ts:28`](../../frontend-web/src/utils/idempotencyKey.ts#L28)

- Conecta ciclo UUID, rotação em todos os campos (incluindo `observacoes`) e guarda `isSubmittingRef`.
  [`MovimentacaoVariavelFormModal.tsx:82`](../../frontend-web/src/components/MovimentacaoForm/MovimentacaoVariavelFormModal.tsx#L82)

**Periféricos: configuração, testes e rastreabilidade**

- Parametriza `app.idempotency.{ttl,cleanup-interval,in-progress-lease}` com padrões `24h`/`24h`/`5m` e variáveis de ambiente.
  [`application.yaml:38`](../../backend-api/src/main/resources/application.yaml#L38)
  [`.env.example:22`](../../backend-api/.env.example#L22)

- Verifica os 6 `POST`s reais, `400`/`404`/`409`/`422`, atomicidade, limpeza e sigilo `OBS-09` no PostgreSQL.
  [`IdempotencyIT.java:274`](../../backend-api/src/test/java/com/guilhermepagio/aureus/backend/integration/IdempotencyIT.java#L274)

- Valida rotação/reuso nos modais compartilhados e wrappers de despesas/receitas, incluindo guarda de duplo envio.
  [`MovimentacaoForm.test.tsx:903`](../../frontend-web/src/components/MovimentacaoForm/MovimentacaoForm.test.tsx#L903)

- Registra `done` na história 7.8 e os dois itens pré-existentes diferidos (`ContaFormModal` e `CategoriaFormModal`).
  [`sprint-status.yaml:88`](sprint-status.yaml#L88)
  [`deferred-work.md:1279`](deferred-work.md#L1279)
  [`deferred-work.md:1286`](deferred-work.md#L1286)
