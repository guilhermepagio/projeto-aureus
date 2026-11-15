---
title: 'Migração direta de rotas da API de negócio e sessão (/api/v1) preservando OAuth2'
type: 'story'
story_key: '7-6-migracao-direta-rotas-api-e-auth-para-v1'
epic: 7
capability: 'CAP-11'
created: '2026-11-14'
status: 'ready-for-dev'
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
- `backend-api/src/main/java/com/guilhermepagio/aureus/backend/controller/ApiPaths.java` *(novo)* — Constantes públicas estáticas de compilação (`API_V1_PREFIX`, `V1_AUTH`, `V1_CONTAS`, `V1_CATEGORIAS`, `V1_DESPESAS_FIXAS`, `V1_DESPESAS_VARIAVEIS`, `V1_RECEITAS_FIXAS`, `V1_RECEITAS_VARIAVEIS`, `V1_CONSOLIDACAO`, constantes completas de `/api/v1/auth/me`, `/api/v1/auth/logout` e constantes OAuth2 `/api/oauth2/authorization`, `/login/oauth2/code`).
- `backend-api/src/main/java/com/guilhermepagio/aureus/backend/controller/AuthController.java` (`@RequestMapping`, logs L34 e L60) — Migrar para `ApiPaths.V1_AUTH` e atualizar literal de log `uri=/api/v1/auth/me` e fallback de URI para `/api/v1/auth/logout`.
- `backend-api/src/main/java/com/guilhermepagio/aureus/backend/controller/{ContaController,CategoriaController,DespesaFixaController,DespesaVariavelController,ReceitaFixaController,ReceitaVariavelController,ConsolidacaoController}.java` — Atualizar `@RequestMapping` para as respectivas constantes `/api/v1/...` de `ApiPaths` (mantendo `/por-conta` e `/por-categoria` em `ConsolidacaoController`).
- `backend-api/src/main/java/com/guilhermepagio/aureus/backend/security/SecurityConfig.java` (L42-45, L49, L53) — Allowlist usa `ApiPaths.V1_AUTH_ME`, `ApiPaths.V1_AUTH_LOGOUT`, `/api/oauth2/authorization/**`, `/login/oauth2/code/**`, `/actuator/health`, `/error`; `.requestMatchers("/api/**").authenticated()`; `oauth2Login` `baseUri` preservado sem `/v1`.
- `backend-api/src/main/java/com/guilhermepagio/aureus/backend/security/OAuth2LoginSuccessHandler.java` (L78) — Preservar fallback `"/login/oauth2/code/google"` fora de `/v1`.

### Backend — Testes Unitários e Integração
- `backend-api/src/test/java/com/guilhermepagio/aureus/backend/controller/AuthControllerTest.java` *(novo)* — Garantir mapeamento de `/api/v1/auth/me` e `/api/v1/auth/logout`, emissão de log com URI `/api/v1/auth/me` na consulta anônima e expiração de cookie no logout (incluindo fallback quando URI ausente).
- `backend-api/src/test/java/com/guilhermepagio/aureus/backend/controller/{ContaControllerTest,CategoriaControllerTest,DespesaFixaControllerTest,DespesaVariavelControllerTest,ReceitaFixaControllerTest,ReceitaVariavelControllerTest,ConsolidacaoControllerTest}.java` — Atualizar URLs `MockMvcBuilders.standaloneSetup` para `/api/v1/...` (usando `ApiPaths`).
- `backend-api/src/test/java/com/guilhermepagio/aureus/backend/security/ContextAndMdcLifecycleTest.java` — Atualizar URIs de exemplo e asserções de log para `/api/v1/...` (e `uri=/api/v1/inexistente` se aplicável).
- `backend-api/src/test/java/com/guilhermepagio/aureus/backend/exception/GlobalExceptionHandlerTest.java` (L180 e eventuais URIs de recurso reais) — Atualizar `NoResourceFoundException` de `/api/contas/99999` para `/api/v1/contas/99999`.
- `backend-api/src/test/java/com/guilhermepagio/aureus/backend/security/SecurityIT.java` — Atualizar `/api/auth/*` e `/api/{recursos}` para `/api/v1/...`; manter testes de `/api/oauth2/**` e `/login/oauth2/code/**` sem `/v1`; adicionar/verificar cenários explícitos provando que rotas aposentadas (`/api/contas`, `/api/auth/me`, `/api/auth/logout`) não respondem mais no contrato antigo (`401` anônimo, `403` sem CSRF em `POST`, `404` autenticado).
- `backend-api/src/test/java/com/guilhermepagio/aureus/backend/integration/{MultiTenancyIT,RestContractAndIntegrityIT}.java` — Migrar todas as chamadas MockMvc para `/api/v1/...`.

### Frontend — Produção e Testes
- `frontend-web/src/services/apiEndpoints.ts` *(novo)* — Centralizar `API_V1_PREFIX = '/api/v1'` e o mapa `API_ENDPOINTS` para sessão (`AUTH.ME`, `AUTH.LOGOUT`), 8 endpoints de negócio (`CONTAS`, `CATEGORIAS`, `DESPESAS_FIXAS`, `DESPESAS_VARIAVEIS`, `RECEITAS_FIXAS`, `RECEITAS_VARIAVEIS`, `CONSOLIDACAO_POR_CONTA`, `CONSOLIDACAO_POR_CATEGORIA`) e `OAUTH2.GOOGLE_LOGIN = '/api/oauth2/authorization/google'`.
- `frontend-web/src/hooks/{useContas,useCategorias,useDespesasFixas,useDespesasVariaveis,useReceitasFixas,useReceitasVariaveis,useConsolidacao,useConsolidacaoCategoria}.ts` — Consumir `API_ENDPOINTS.*` sob `/api/v1/...`.
- `frontend-web/src/App.tsx` (L64) e `frontend-web/src/components/Header/Header.tsx` (L27) — Usar `API_ENDPOINTS.AUTH.ME` e `API_ENDPOINTS.AUTH.LOGOUT`.
- `frontend-web/src/components/Login/Login.tsx` (L23) — Usar `API_ENDPOINTS.OAUTH2.GOOGLE_LOGIN` mantendo `/api/oauth2/authorization/google` sem `/v1`.
- `frontend-web/vite.config.ts` (L10) — Verificar preservação do proxy `/api` (sem alteração destrutiva).
- `frontend-web/src/App.test.tsx`, `frontend-web/src/components/Header/Header.test.tsx`, `frontend-web/src/services/apiClient.test.ts` — Atualizar URIs para `/api/v1/...` (preservando os casos de URL externa / SSRF / `apiClient`).
- `frontend-web/src/hooks/apiEndpoints.hooks.test.ts` (ou suítes `*.test.ts` por hook) *(novo)* — Garantir via Vitest que **todos os 8 hooks de negócio** disparam requisições nos caminhos `/api/v1/...` esperados, além de teste unitário confirmando que `Login.tsx` mantém `/api/oauth2/authorization/google`.

## Tasks & Acceptance

**Execution (TDD / Red-Green-Refactor):**
- [ ] **Red (Frontend & Backend Unit/IT):** Escrever ou atualizar primeiro os testes de `AuthControllerTest`, os 7 `*ControllerTest`, `SecurityIT` (incluindo rejeição das rotas aposentadas e preservação OAuth2), os testes de hooks do frontend e `Login.tsx` falhando contra as rotas antigas.
- [ ] **Green (Backend):** Criar `ApiPaths.java`, atualizar os 7 controllers de negócio, `AuthController.java` (mapeamento e strings de log/fallback) e `SecurityConfig.java`; garantir compilação e passagem de todos os testes unitários e de integração.
- [ ] **Green (Frontend):** Criar `apiEndpoints.ts`, atualizar os 8 hooks, `App.tsx`, `Header.tsx`, `Login.tsx` e os testes `App.test.tsx`, `Header.test.tsx`, `apiClient.test.ts`.
- [ ] **Refactor & Varredura Residual:** Executar `grep` em `backend-api/src/` e `frontend-web/src/` para confirmar que não restaram referências acidentais a `/api/{recurso}` ou `/api/auth/` fora de contextos de teste de regressão/rejeição de rota aposentada; conferir `vite.config.ts` e OAuth2.
- [ ] **Finalização:** Atualizar `sprint-status.yaml` e a seção `Verification` desta spec após execução verde completa.

**Acceptance Criteria:**
- Dados os 7 controllers de negócio e o `AuthController`, quando consultados ou mutados sob `/api/v1/...`, então respondem exatamente com os contratos, status e payloads anteriores e usam constantes compartilhadas de `ApiPaths` sem duplicação divergente em anotações, `SecurityConfig` ou logs.
- Dadas as rotas legadas `/api/contas`, `/api/categorias`, `/api/despesas-fixas`, `/api/despesas-variaveis`, `/api/receitas-fixas`, `/api/receitas-variaveis`, `/api/consolidacao/**`, `/api/auth/me` e `/api/auth/logout`, quando acionadas diretamente, então são rejeitadas (`401` anônimo, `403` sem CSRF em mutação, `404` autenticado).
- Dadas as rotas OAuth2 e operacionais (`/api/oauth2/authorization/**`, `/login/oauth2/code/**`, `/actuator/health`, `/error`), quando o fluxo de login é iniciado ou o callback é recebido, então continuam funcionando fora de `/v1` conforme o contrato anterior.
- Dado o `frontend-web`, quando executa inicialização de sessão, logout, login Google ou qualquer operação dos 8 hooks de negócio, então usa `/api/v1/...` para sessão e negócio e `/api/oauth2/authorization/google` para OAuth2, com cobertura Vitest verde para os 8 hooks, `App`, `Header`, `Login` e `apiClient`.

## Spec Change Log

## Verification

**Commands previstos:**
- `cd frontend-web && npm test -- --run` (e `npm run build` / lint se configurado)
- `./scripts/run-unit-tests.sh --with-integration` (unitários backend + Failsafe integration tests + Vitest frontend)
- Varredura estática de rotas `/api/` residuais em `backend-api/src/` e `frontend-web/src/`
- `git diff --check`

**Resultados:**
*(Pendente execução na etapa de implementação.)*
