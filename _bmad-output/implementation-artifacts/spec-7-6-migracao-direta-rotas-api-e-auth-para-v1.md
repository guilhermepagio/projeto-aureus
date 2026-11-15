---
title: 'Migração direta de rotas da API de negócio e sessão (/api/v1) preservando OAuth2'
type: 'story'
story_key: '7-6-migracao-direta-rotas-api-e-auth-para-v1'
epic: 7
capability: 'CAP-11'
created: '2026-11-14'
status: 'done'
baseline_commit: '3254091fb1dd0711a9807f516c97a485b5623219'
review_loop_iteration: 0
context:
  - '_bmad-output/implementation-artifacts/retomada-v1-pendencias-tecnicas-2026-11-14.md'
  - '_bmad-output/planning-artifacts/epics.md'
  - '_bmad-output/specs/spec-epico-7/SPEC.md'
  - '_bmad-output/specs/spec-epico-7/stories.yaml'
---

<frozen-after-approval reason="human-owned intent — do not modify unless human renegotiates">

## Intent

**Problem:** Todos os 7 recursos de negócio (`contas`, `categorias`, `despesas-fixas`, `despesas-variaveis`, `receitas-fixas`, `receitas-variaveis`, `consolidacao`) e os endpoints de sessão (`auth/me`, `auth/logout`) estão expostos sob `/api/...` sem prefixo de versão, com literais repetidos em controllers, configuração de segurança, logs e frontend. Antes de implementar trilha de auditoria, observabilidade pré-`CsrfFilter` e idempotência na preparação da V1 desktop, o contrato HTTP versionado `/api/v1` precisa ser estabelecido.

**Approach:** Executar um corte direto (sem aliases legados) dos 7 recursos de negócio e de `AuthController` para `/api/v1/...`, centralizando as rotas em constantes Java estáticas de compilação (`ApiPaths`) no backend e em um módulo único de endpoints no frontend, enquanto as rotas OAuth2 (`/api/oauth2/authorization/**` e `/login/oauth2/code/**`) e operacionais (`/actuator/health`, `/error`) permanecem fora de `/v1`.

## Boundaries & Constraints

**Always:**
- Realizar corte direto sem manter rotas legadas (`/api/contas`, `/api/auth/me`, etc.) funcionando em paralelo ao `/api/v1`.
- Centralizar os prefixos e caminhos de rota no backend em constantes Java `public static final String` (`ApiPaths`) compatíveis com anotações `@RequestMapping`, `SecurityConfig`, logs/fallbacks de `AuthController` e testes unitários com `MockMvcBuilders.standaloneSetup` (sem exigir `ApplicationContext` ou `@Value`).
- Centralizar o prefixo `/api/v1` e os endpoints de negócio e sessão no frontend em módulo dedicado de endpoints consumido por `App.tsx`, `Header.tsx` e todos os 8 hooks.
- Manter inalterados fora de `/v1`: `/api/oauth2/authorization/**` (incluindo `Login.tsx` apontando para `/api/oauth2/authorization/google` e `authorizationEndpoint().baseUri(...)` no `SecurityConfig`), `/login/oauth2/code/**` (incluindo fallback `/login/oauth2/code/google` em `OAuth2LoginSuccessHandler`), `/actuator/health` e `/error`.
- Manter `.requestMatchers("/api/**").authenticated()` e `.anyRequest().denyAll()` em `SecurityConfig`, atualizando na allowlist apenas `/api/auth/me` e `/api/auth/logout` para `/api/v1/auth/me` e `/api/v1/auth/logout`.
- Garantir que o corte direto não quebre mensagens, payloads de erro (`ApiErrorResponse`), isolamento multi-tenant, políticas CSRF, atributos de cookie `AUREUS_SESSION` nem limpeza de contexto `MDC`/`TenantContext`.

**Ask First:**
- Qualquer decisão de versionar OAuth2 (`/api/v1/oauth2/...`) ou alterar redirect URI no Google Cloud Console.
- Mudança no comportamento HTTP para rotas aposentadas além do padrão da cadeia (`401` anônimo, `403` sem CSRF em mutação, `404` autenticado).
- Alterações de payload, validação DTO ou mensagens de erro de domínio.

**Never:**
- Manter endpoints de negócio ou `/api/auth/*` respondendo com sucesso em `/api/...` sem `/v1` como camada de compatibilidade.
- Usar `${...}` ou `@Value` dentro de `@RequestMapping` se isso inviabilizar `MockMvcBuilders.standaloneSetup` ou alterar comportamento sem Spring Boot.
- Misturar nesta história: trilha de auditoria persistente, resolução de MDC pré-`CsrfFilter`, idempotência (`Idempotency-Key` / `POST`), `A10` (otimização de consolidação) ou `A13` (índice composto).
- Modificar `vite.config.ts` de forma que pare de encaminhar `/api/v1/...` ou `/api/oauth2/...` para o backend (o prefixo `/api` já cobre ambos).

## I/O & Edge-Case Matrix

| Cenário / Rota | Entrada / Condição | Comportamento Esperado |
|---|---|---|
| Recursos de negócio autenticados (GET/POST/PUT/DELETE) | `/api/v1/{contas,categorias,despesas-fixas,despesas-variaveis,receitas-fixas,receitas-variaveis}` e `/api/v1/consolidacao/{por-conta,por-categoria}` | Mesmo contrato anterior de status HTTP, payload e CSRF; `401` se anônimo. |
| Sessão atual `/api/v1/auth/me` | `GET` anônimo vs autenticado | `401` anônimo (com `log.debug` citando `/api/v1/auth/me`); `200` com `{ subjectId, fotoPerfil }` se autenticado. |
| Logout `/api/v1/auth/logout` | `POST` com CSRF válido (anônimo ou autenticado) vs sem CSRF | `204` expirando cookie `AUREUS_SESSION` com CSRF válido (`403` sem CSRF); fallback de log em `AuthController` usa `/api/v1/auth/logout`. |
| Rotas aposentadas `/api/{recurso}` e `/api/auth/{me,logout}` | Anônimo (`GET`/`POST`), autenticado `GET`, autenticado `POST` sem/com CSRF | Sem alias: `401` anônimo; `403` se `POST` autenticado sem CSRF; `404` se autenticado `GET` ou `POST` com CSRF válido. |
| OAuth2 Google (início e callback) | `/api/oauth2/authorization/google` e `/login/oauth2/code/google` | Mantidos sem `/v1`; permitidos na allowlist; fallback em `OAuth2LoginSuccessHandler` preservado como `/login/oauth2/code/google`. |
| OAuth2 subpath inválido autenticado | `GET /api/oauth2/invalido` com sessão válida | Continua respondendo `404` (preservado por `.requestMatchers("/api/**").authenticated()`). |
| Frontend `apiClient` e hooks | Chamada de hooks em uso autenticado + `401` em qualquer hook ou `/api/v1/auth/me` | Hooks invocam `/api/v1/...`; `App.tsx` usa `/api/v1/auth/me` com `skipUnauthorizedHandler: true`; `Header.tsx` usa `/api/v1/auth/logout` com `skipUnauthorizedHandler: true`; `Login.tsx` mantém `/api/oauth2/authorization/google`. |

</frozen-after-approval>

## Code Map

### Backend — Produção
- `backend-api/src/main/java/com/guilhermepagio/aureus/backend/controller/ApiPaths.java` *(novo)* — Constantes públicas estáticas de compilação: `API_V1_PREFIX`, subcaminhos `SUBPATH_ME`, `SUBPATH_LOGOUT`, `SUBPATH_POR_CONTA`, `SUBPATH_POR_CATEGORIA`, rotas v1 (`V1_AUTH`, `V1_AUTH_ME`, `V1_AUTH_LOGOUT`, `V1_CONTAS`, `V1_CATEGORIAS`, `V1_DESPESAS_FIXAS`, `V1_DESPESAS_VARIAVEIS`, `V1_RECEITAS_FIXAS`, `V1_RECEITAS_VARIAVEIS`, `V1_CONSOLIDACAO`, `V1_CONSOLIDACAO_POR_CONTA`, `V1_CONSOLIDACAO_POR_CATEGORIA`) e constantes OAuth2 fora de `/v1` (`OAUTH2_AUTHORIZATION_BASE`, `OAUTH2_AUTHORIZATION_PATTERN`, `OAUTH2_GOOGLE_AUTHORIZATION`, `OAUTH2_LOGIN_CALLBACK_BASE`, `OAUTH2_LOGIN_CALLBACK_PATTERN`, `OAUTH2_GOOGLE_CALLBACK`).
- `backend-api/src/main/java/com/guilhermepagio/aureus/backend/controller/AuthController.java` (`@RequestMapping` L24, `@GetMapping` L31, `@PostMapping` L46, logs/cookie/status L34-35, L50, L61, L64) — Usa `ApiPaths.V1_AUTH`, `ApiPaths.SUBPATH_ME`, `ApiPaths.SUBPATH_LOGOUT`, log `uri=` com `ApiPaths.V1_AUTH_ME`, `.secure(request != null && request.isSecure())`, fallback de URI com `ApiPaths.V1_AUTH_LOGOUT` e resposta `204 No Content` (`ResponseEntity.noContent()`).
- `backend-api/src/main/java/com/guilhermepagio/aureus/backend/controller/{ContaController,CategoriaController,DespesaFixaController,DespesaVariavelController,ReceitaFixaController,ReceitaVariavelController}.java` — `@RequestMapping` migrado para as respectivas constantes `/api/v1/...` de `ApiPaths`.
- `backend-api/src/main/java/com/guilhermepagio/aureus/backend/controller/ConsolidacaoController.java` (L19, L28, L39) — Usa `@RequestMapping(ApiPaths.V1_CONSOLIDACAO)`, `@GetMapping(ApiPaths.SUBPATH_POR_CONTA)` e `@GetMapping(ApiPaths.SUBPATH_POR_CATEGORIA)`.
- `backend-api/src/main/java/com/guilhermepagio/aureus/backend/security/SecurityConfig.java` (L43-50, L51, L52, L55) — Allowlist usa `ApiPaths.V1_AUTH_ME`, `ApiPaths.V1_AUTH_LOGOUT`, `ApiPaths.OAUTH2_AUTHORIZATION_PATTERN`, `ApiPaths.OAUTH2_LOGIN_CALLBACK_PATTERN`, `"/actuator/health"`, `"/error"`; `.requestMatchers("/api/**").authenticated()` (L51); `.anyRequest().denyAll()` (L52); `oauth2Login` `baseUri(ApiPaths.OAUTH2_AUTHORIZATION_BASE)` (L55) preservado sem `/v1`.
- `backend-api/src/main/java/com/guilhermepagio/aureus/backend/security/OAuth2LoginSuccessHandler.java` (L67, L79) — Guarda nula `.secure(request != null && request.isSecure())` na emissão do cookie e fallback `ApiPaths.OAUTH2_GOOGLE_CALLBACK` fora de `/v1`.

### Backend — Testes Unitários e Integração
- `backend-api/src/test/java/com/guilhermepagio/aureus/backend/controller/ApiPathsTest.java` *(novo)* — Valida com literais exatos todas as 23 constantes públicas estáticas de `ApiPaths` (subcaminhos, `/api/v1/...` e OAuth2 `/api/oauth2/...` + `/login/oauth2/code/...`), garantindo que qualquer alteração acidental de prefixo ou slug falhe imediatamente.
- `backend-api/src/test/java/com/guilhermepagio/aureus/backend/controller/AuthControllerTest.java` *(novo)* — Garante mapeamento de `/api/v1/auth/me` e `/api/v1/auth/logout`, emissão de log com URI `/api/v1/auth/me` na consulta anônima, status `204 No Content` e expiração de cookie no logout (incluindo fallback quando URI ausente).
- `backend-api/src/test/java/com/guilhermepagio/aureus/backend/controller/{ContaControllerTest,CategoriaControllerTest,DespesaFixaControllerTest,DespesaVariavelControllerTest,ReceitaFixaControllerTest,ReceitaVariavelControllerTest,ConsolidacaoControllerTest}.java` — URLs `MockMvcBuilders.standaloneSetup` atualizadas para `/api/v1/...` (usando `ApiPaths`).
- `backend-api/src/test/java/com/guilhermepagio/aureus/backend/security/ContextAndMdcLifecycleTest.java` — URIs de exemplo e asserções de log atualizadas para `/api/v1/...` (incluindo `ApiPaths.OAUTH2_GOOGLE_CALLBACK` e `ApiPaths.API_V1_PREFIX + "/inexistente"`).
- `backend-api/src/test/java/com/guilhermepagio/aureus/backend/exception/GlobalExceptionHandlerTest.java` — `deveTratarNoResourceFoundExceptionComStatus404` atualizado para `ApiPaths.V1_CONTAS + "/99999"` em `request.setRequestURI(...)`, `body.message()` e `body.path()`.
- `backend-api/src/test/java/com/guilhermepagio/aureus/backend/security/SecurityIT.java` — Testes de integração usando `ApiPaths` e teste dedicado `rotasAtivasV1DevemResponderNosLiteraisExatos` com strings literais `"/api/v1/..."` (incluindo `POST /api/v1/auth/logout` `204` com log `"uri=/api/v1/auth/logout"` e `GET` autenticado em `/api/v1/consolidacao/por-conta` e `/api/v1/consolidacao/por-categoria` validando `200 OK` e payload JSON); OAuth2 (`/api/oauth2/authorization/google`, `/login/oauth2/code/google`, `/api/oauth2/invalido`) sem `/v1`; cobertura expandida `rotasLegadasForaDeV1DevemSerRejeitadas` (`GET` das 9 rotas legadas e `POST`/`PUT`/`DELETE` dos 6 CRUDs legados + `POST /api/auth/me` e `POST /api/auth/logout` verificando `401` anônimo, `403` sem CSRF e `404` autenticado).
- `backend-api/src/test/java/com/guilhermepagio/aureus/backend/integration/{MultiTenancyIT,RestContractAndIntegrityIT}.java` — Chamadas MockMvc migradas para `/api/v1/...`.

### Frontend — Produção e Testes
- `frontend-web/src/services/apiEndpoints.ts` *(novo)* — Centraliza `API_V1_PREFIX = '/api/v1'` e `API_ENDPOINTS` (`AUTH.ME`, `AUTH.LOGOUT`, 8 endpoints `/api/v1/...` de negócio e `OAUTH2.GOOGLE_LOGIN = '/api/oauth2/authorization/google'`).
- `frontend-web/src/services/apiEndpoints.test.ts` *(novo)* — Valida com literais exatos `API_V1_PREFIX` e todas as propriedades de `API_ENDPOINTS`.
- `frontend-web/src/hooks/{useContas,useCategorias,useDespesasFixas,useDespesasVariaveis,useReceitasFixas,useReceitasVariaveis,useConsolidacao,useConsolidacaoCategoria}.ts` — Consomem `API_ENDPOINTS.*` sob `/api/v1/...`.
- `frontend-web/src/App.tsx` (L65) e `frontend-web/src/components/Header/Header.tsx` (L28) — Usam `API_ENDPOINTS.AUTH.ME` e `API_ENDPOINTS.AUTH.LOGOUT`.
- `frontend-web/src/components/Login/Login.tsx` (L24) — Usa `API_ENDPOINTS.OAUTH2.GOOGLE_LOGIN` mantendo `/api/oauth2/authorization/google` sem `/v1`.
- `frontend-web/vite.config.ts` (L10) — Proxy `/api` preservado (sem alteração destrutiva).
- `frontend-web/src/App.test.tsx`, `frontend-web/src/components/Header/Header.test.tsx`, `frontend-web/src/services/apiClient.test.ts` — URIs atualizadas para `/api/v1/...` com asserções literais em `App.test.tsx` e `Header.test.tsx`, verificação de `skipUnauthorizedHandler: true` no `401` inicial em `App.test.tsx`, e preservação dos casos de URL externa / SSRF / `apiClient`.
- `frontend-web/src/hooks/apiEndpoints.hooks.test.ts` *(novo)* — Valida os 8 hooks de negócio contra `API_ENDPOINTS.*` e literais exatos `'/api/v1/...'` (incluindo `[url, 'GET']` e guarda `null` em `useConsolidacao` e `useConsolidacaoCategoria`), com limpeza de cookie CSRF via `Max-Age=0` no `afterEach`.
- `frontend-web/src/components/Login/Login.test.tsx` *(novo)* — Valida com dupla asserção (`API_ENDPOINTS.OAUTH2.GOOGLE_LOGIN` e literal `'/api/oauth2/authorization/google'`) que o fluxo de login OAuth2 permanece fora de `/v1`.

## Tasks & Acceptance

**Execution (TDD / Red-Green-Refactor):**
- [x] **Red (Frontend & Backend Unit/IT):** Escrever ou atualizar primeiro os testes de `AuthControllerTest`, os 7 `*ControllerTest`, `SecurityIT` (incluindo rejeição das rotas aposentadas e preservação OAuth2), os testes de hooks do frontend e `Login.tsx` falhando contra as rotas antigas.
- [x] **Green (Backend):** Criar `ApiPaths.java`, atualizar os 7 controllers de negócio, `AuthController.java` (mapeamento e strings de log/fallback) e `SecurityConfig.java`; garantir compilação e passagem de todos os testes unitários e de integração.
- [x] **Green (Frontend):** Criar `apiEndpoints.ts`, atualizar os 8 hooks, `App.tsx`, `Header.tsx`, `Login.tsx` e os testes `App.test.tsx`, `Header.test.tsx`, `apiClient.test.ts`.
- [x] **Refactor & Varredura Residual:** Executar `grep` em `backend-api/src/` e `frontend-web/src/` para confirmar que não restaram referências acidentais a `/api/{recurso}` ou `/api/auth/` fora de contextos de teste de regressão/rejeição de rota aposentada; conferir `vite.config.ts` e OAuth2.
- [x] **Finalização:** Atualizar `sprint-status.yaml` e a seção `Verification` desta spec após execução verde completa.

**Acceptance Criteria:**
- Dados os 7 controllers de negócio e o `AuthController`, quando consultados ou mutados sob `/api/v1/...`, então respondem exatamente com os contratos, status e payloads anteriores e usam constantes compartilhadas de `ApiPaths` sem duplicação divergente em anotações, `SecurityConfig` ou logs.
- Dadas as rotas legadas `/api/contas`, `/api/categorias`, `/api/despesas-fixas`, `/api/despesas-variaveis`, `/api/receitas-fixas`, `/api/receitas-variaveis`, `/api/consolidacao/**`, `/api/auth/me` e `/api/auth/logout`, quando acionadas diretamente, então são rejeitadas (`401` anônimo, `403` sem CSRF em mutação, `404` autenticado).
- Dadas as rotas OAuth2 e operacionais (`/api/oauth2/authorization/**`, `/login/oauth2/code/**`, `/actuator/health`, `/error`), quando o fluxo de login é iniciado ou o callback é recebido, então continuam funcionando fora de `/v1` conforme o contrato anterior.
- Dado o `frontend-web`, quando executa inicialização de sessão, logout, login Google ou qualquer operação dos 8 hooks de negócio, então usa `/api/v1/...` para sessão e negócio e `/api/oauth2/authorization/google` para OAuth2, com cobertura Vitest verde para os 8 hooks, `App`, `Header`, `Login` e `apiClient`.

## Spec Change Log
- *(2026-11-15 — decisão do usuário após Matrix Test Audit)* `POST /api/v1/auth/logout` alterado de `200 OK` para `204 No Content` (`ResponseEntity.noContent()`) em `AuthController`, `AuthControllerTest` e `SecurityIT`, alinhando código e testes à linha da I/O & Edge-Case Matrix congelada (`frontend-web/src/services/apiClient.ts` já trata `204` corretamente).

## Verification

**Commands previstos:**
- `cd frontend-web && npm test -- --run` (e `npm run build` / lint se configurado)
- `./scripts/run-unit-tests.sh --with-integration` (unitários backend + Failsafe integration tests + Vitest frontend)
- Varredura estática de rotas `/api/` residuais em `backend-api/src/` e `frontend-web/src/`
- `git diff --check`

**Resultados:**
- Fase Red observada antes da implementação de produção: `./mvnw -B test` (`Tests run: 229, Failures: 75, Errors: 1`) e `npm test` (`Test Files 3 failed | 19 passed (22)`, `Tests 9 failed | 204 passed (213)`). Após decisão por `204 No Content` no logout, fase Red em `AuthControllerTest` (`Tests run: 7, Failures: 3`, esperado `204`, recebido `200`).
- `./scripts/run-unit-tests.sh --with-integration` (após os patches 1–8 de código e testes com `204` no logout, duração `48s`, exit code `0`):
  - `[1/5]` Backend unitários (`./mvnw -B test`): `Tests run: 230, Failures: 0, Errors: 0, Skipped: 0` (inclui `ApiPathsTest`: 1, `AuthControllerTest`: 7, `ContaControllerTest`: 11, `CategoriaControllerTest`: 9, `DespesaFixaControllerTest`: 11, `DespesaVariavelControllerTest`: 11, `ReceitaFixaControllerTest`: 11, `ReceitaVariavelControllerTest`: 11, `ConsolidacaoControllerTest`: 7, `ContextAndMdcLifecycleTest`: 9, `GlobalExceptionHandlerTest`: 19).
  - `[2/5]` Frontend lint (`npm run lint` / `oxlint`): `Found 0 warnings and 0 errors.`
  - `[3/5]` Frontend Vitest (`npm test`): `Test Files 23 passed (23)`, `Tests 214 passed (214)` (inclui `apiEndpoints.test.ts`, `apiEndpoints.hooks.test.ts` cobrindo os 8 hooks, `Login.test.tsx`, `App.test.tsx`, `Header.test.tsx` e `apiClient.test.ts`).
  - `[4/5]` Frontend build (`npm run build` / `tsc -b && vite build`): `1912 modules transformed.`, `built in 240ms`.
  - `[5/5]` Backend integração (`./mvnw -B verify -Pintegration-test` com Testcontainers): Surefire `Tests run: 230, Failures: 0, Errors: 0, Skipped: 0`; Failsafe `*IT` `Tests run: 72, Failures: 0, Errors: 0, Skipped: 0` (`SecurityIT`: 12 — incluindo `rotasAtivasV1DevemResponderNosLiteraisExatos` e `rotasLegadasForaDeV1DevemSerRejeitadas`, `BackendApplicationIT`: 1, `MultiTenancyIT`: 22, `IndexMigrationIT`: 33, `RestContractAndIntegrityIT`: 4).
- Varredura estática (`grep -rnE '/api/|/login/oauth2|/actuator' backend-api/src frontend-web/src frontend-web/vite.config.ts scripts/`): zero rotas legadas residuais em produção; únicas ocorrências restantes fora de `/api/v1/...` são OAuth2 (`/api/oauth2/authorization/**`, `/login/oauth2/code/**`), `/actuator/health`, `.requestMatchers("/api/**")`, proxy `/api` em `vite.config.ts`, URLs externas de teste SSRF, caminho sintético `/api/test` em testes de handler, e asserções explícitas de rejeição `401`/`403`/`404` das rotas aposentadas em `SecurityIT` e `AuthControllerTest`.
- `git diff --check`: saída vazia (exit code `0`).

## Suggested Review Order

**Contrato centralizado de rotas no backend**

- Centraliza constantes de compilação para prefixo `/api/v1`, subcaminhos, auth e OAuth2.
  [`ApiPaths.java:6`](../../backend-api/src/main/java/com/guilhermepagio/aureus/backend/controller/ApiPaths.java#L6)

- Aplica allowlist v1 e OAuth2 fora de `/v1` mantendo `/api/**` autenticado.
  [`SecurityConfig.java:43`](../../backend-api/src/main/java/com/guilhermepagio/aureus/backend/security/SecurityConfig.java#L43)

**Controllers v1, sessão e fronteira OAuth2**

- Mapeia `/api/v1/auth/{me,logout}`, emite `204` no logout e usa guarda nula.
  [`AuthController.java:24`](../../backend-api/src/main/java/com/guilhermepagio/aureus/backend/controller/AuthController.java#L24)

- Migra consolidação para `/api/v1/consolidacao` preservando subcaminhos via constantes estáticas.
  [`ConsolidacaoController.java:19`](../../backend-api/src/main/java/com/guilhermepagio/aureus/backend/controller/ConsolidacaoController.java#L19)

- Migra `ContaController` (e os demais 5 CRUDs) para `ApiPaths.V1_*`.
  [`ContaController.java:25`](../../backend-api/src/main/java/com/guilhermepagio/aureus/backend/controller/ContaController.java#L25)

- Preserva fallback `/login/oauth2/code/google` fora de `/v1` com guarda nula em cookie.
  [`OAuth2LoginSuccessHandler.java:67`](../../backend-api/src/main/java/com/guilhermepagio/aureus/backend/security/OAuth2LoginSuccessHandler.java#L67)

**Frontend: catálogo único de endpoints e consumidores**

- Centraliza `/api/v1/...` para sessão e negócio e mantém Google login fora de `/v1`.
  [`apiEndpoints.ts:3`](../../frontend-web/src/services/apiEndpoints.ts#L3)

- Bootstrap de sessão passa a consultar `/api/v1/auth/me` com `skipUnauthorizedHandler`.
  [`App.tsx:65`](../../frontend-web/src/App.tsx#L65)

- Logout consome `/api/v1/auth/logout` tolerando resposta `204 No Content`.
  [`Header.tsx:28`](../../frontend-web/src/components/Header/Header.tsx#L28)

- Botão Google preserva redirecionamento fora de `/v1` via `API_ENDPOINTS.OAUTH2.GOOGLE_LOGIN`.
  [`Login.tsx:24`](../../frontend-web/src/components/Login/Login.tsx#L24)

- Hooks CRUD substituem literais antigos pelas constantes centralizadas de `API_ENDPOINTS`.
  [`useContas.ts:12`](../../frontend-web/src/hooks/useContas.ts#L12)

- Hooks de consolidação consultam `/api/v1/consolidacao/por-conta` e `por-categoria` via `API_ENDPOINTS`.
  [`useConsolidacao.ts:19`](../../frontend-web/src/hooks/useConsolidacao.ts#L19)

**Verificação ponta a ponta e periféricos**

- Exerce `/api/v1/...` com strings literais, incluindo consolidação autenticada e logout `204`.
  [`SecurityIT.java:461`](../../backend-api/src/test/java/com/guilhermepagio/aureus/backend/security/SecurityIT.java#L461)

- Prova rejeição (`401`/`403`/`404`) de `GET`, `POST`, `PUT` e `DELETE` nas rotas aposentadas.
  [`SecurityIT.java:521`](../../backend-api/src/test/java/com/guilhermepagio/aureus/backend/security/SecurityIT.java#L521)

- Impede deriva nas 23 constantes estáticas de `ApiPaths` contra literais exatos.
  [`ApiPathsTest.java:13`](../../backend-api/src/test/java/com/guilhermepagio/aureus/backend/controller/ApiPathsTest.java#L13)

- Cobre mapeamento `/api/v1/auth/*`, log v1, cookie e status `204` no unitário.
  [`AuthControllerTest.java:83`](../../backend-api/src/test/java/com/guilhermepagio/aureus/backend/controller/AuthControllerTest.java#L83)

- Pina valores literais de `API_ENDPOINTS` no módulo compartilhado do frontend.
  [`apiEndpoints.test.ts:5`](../../frontend-web/src/services/apiEndpoints.test.ts#L5)

- Valida os 8 hooks com literais `/api/v1/...` e expiração correta do cookie CSRF.
  [`apiEndpoints.hooks.test.ts:110`](../../frontend-web/src/hooks/apiEndpoints.hooks.test.ts#L110)

- Registra pendências de baixa prioridade postergadas durante a revisão de código.
  [`deferred-work.md:222`](../../_bmad-output/implementation-artifacts/deferred-work.md#L222)
