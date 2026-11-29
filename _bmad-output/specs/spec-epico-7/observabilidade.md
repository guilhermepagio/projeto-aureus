# Observabilidade e logs de troubleshooting

Companion de `SPEC.md`, derivado da decisão de 2026-10-19. Define os contratos de correlação, instrumentação de logs e proteção de dados sensíveis no backend para diagnóstico e troubleshooting.

## CAP-10 — Correlação por requisição e logs operacionais

**Evidência atual:** apenas `GlobalExceptionHandler.java` declara `Logger` no `backend-api`, registrando dois eventos (`warn` em integridade relacional e `error` em exceção genérica). Filtros de autenticação, login/logout OAuth, rejeições 401/403/404 e serviços de negócio não registram trilha de diagnóstico nem contexto no `MDC`.

### Correlação e ciclo de vida (`MDC`)

- **OBS-01:** Preencher o `MDC` (SLF4J) no início do processamento da requisição com um identificador curto de requisição (`requestId`) e, após resolução da autenticação/tenant, com `tenantId` (ou marcador explícito de requisição anônima).
- **OBS-02:** Garantir limpeza integral do `MDC` (`remove`/`clear`) em bloco `finally` ao término da requisição, inclusive após falha de autenticação, token inválido/expirado ou exceção não tratada, em conjunto com a verificação de `TenantContext` e `SecurityContextHolder` (`DW-35`).
- **OBS-03:** Configurar o padrão de saída do Logback (`application.yaml`) para exibir `requestId` e `tenantId` presentes no `MDC` sem exigir infraestrutura externa de coleta.

### Pontos de instrumentação e níveis de severidade

| Componente | Evento e nível | Conteúdo obrigatório |
|---|---|---|
| **Autenticação e sessão (`OAuth2LoginSuccessHandler`, `AuthController`, `JwtAuthenticationFilter`)** | `INFO` em login OAuth e logout concluídos; `DEBUG`/`WARN` em token JWT ausente/inválido/expirado e em `/api/v1/auth/me` com principal inválido (`motivo=subject_invalido`, sem logar o valor bruto) ou usuário inexistente (`motivo=usuario_nao_encontrado`) | Rota, resultado da operação e motivo técnico da rejeição (sem expor o token, principal bruto ou cookie). |
| **Erros e rejeições (`GlobalExceptionHandler`)** | `WARN` em violações de domínio/integridade, acesso negado (`403`) e entradas inválidas relevantes; `DEBUG` em `404`; `ERROR` (com stack trace) em falhas `500` | Código HTTP, tipo da exceção/regra acionada, método e URI da requisição. |
| **Serviços financeiros e consolidação (`*Service`)** | `INFO`/`DEBUG` em operações mutantes (criação, atualização, exclusão) e medição de tempo/volume na consolidação | Entidade, operação, IDs técnicos (`id`, `contaId`, `categoriaId`) e, na consolidação, contagem de itens/duração em `DEBUG`. |

### Proteção de dados sensíveis e verificação

- **OBS-04:** Proibir o registro em log de tokens JWT, valores de cookies (`AUREUS_SESSION`, `XSRF-TOKEN`), valores monetários (`valor`, `valorParcela`, saldos), descrições pessoais de lançamentos/contas/categorias e dados pessoais de perfil (`email`, `nome`, `fotoPerfil`).
- **OBS-05:** Verificar por testes automatizados que o `MDC` é populado durante a requisição e limpo ao final (sem vazamento entre threads reutilizadas) e que os fluxos de erro/autenticação não vazam segredos ou valores financeiros nas mensagens registradas.

## CAP-12 e CAP-13 — Observabilidade complementar (pré-`CsrfFilter`, falha OAuth, pós-commit e replay de idempotência)

Derivado da retomada técnica V1 (`2026-11-14`) e da decisão de escopo de `2026-11-16` (que descartou tabela de auditoria separada no banco, mantendo os logs estruturados do Logback como trilha operacional única da V1).

- **OBS-06:** Antecipar o preenchimento do `MDC` (`requestId` e `tenantId`, iniciando com marcador anônimo `"anon"` antes da resolução do JWT e limpando integralmente em `finally`) para antes da execução do `CsrfFilter` e do `OAuth2LoginAuthenticationFilter`, garantindo que qualquer rejeição na camada de filtros já carregue correlação no `MDC`.
- **OBS-07:** Registrar evento `WARN` estruturado nas rejeições CSRF `403` da camada de filtros (via `AccessDeniedHandler` configurado em `SecurityConfig`) e nas falhas de login OAuth2 (`OAuth2LoginFailureHandler`), informando método HTTP, URI, resultado/status e motivo técnico seguro, com testes automatizados comprovando a presença de `requestId`/`tenantId` no `MDC` e a ausência de tokens, códigos/states OAuth2 ou cookies nos logs (`epic-7-retro-item-7-provar-por-teste-se-rejeicoes-csrf-403-e`).
- **OBS-08:** Emitir os logs `INFO` de conclusão das operações mutantes (`CRIAR`, `ATUALIZAR`, `EXCLUIR`) nos 6 serviços de negócio (`ContaService`, `CategoriaService`, `DespesaFixaService`, `DespesaVariavelService`, `ReceitaFixaService`, `ReceitaVariavelService`) somente após a confirmação do commit transacional (`afterCommit`), preservando `requestId` e `tenantId` no `MDC` e garantindo por teste que transações revertidas (rollback) não emitam log de sucesso operacional.
- **OBS-09:** Na idempotência dos 6 `POST`s de negócio (`CAP-13`), registrar log `INFO` específico quando uma requisição for atendida por replay de `Idempotency-Key` (sem reexecutar nem logar nova operação `CRIAR`) e proibir o registro do valor bruto do cabeçalho `Idempotency-Key` em qualquer nível de log.

## Referências de execução

- Backend: `backend-api/src/main/java/com/guilhermepagio/aureus/backend/security/{SecurityConfig,JwtAuthenticationFilter,SecurityAccessDeniedHandler,SecurityLogSupport,OAuth2LoginSuccessHandler,OAuth2LoginFailureHandler}.java`, `controller/{ApiPaths,AuthController}.java`, `exception/GlobalExceptionHandler.java`, `idempotency/{IdempotencyService,IdempotencyCleanupScheduler}.java`, `service/{TransactionAfterCommitExecutor,ConsolidacaoService,ContaService,CategoriaService,DespesaFixaService,ReceitaFixaService,DespesaVariavelService,ReceitaVariavelService}.java` e `backend-api/src/main/resources/application.yaml`.
