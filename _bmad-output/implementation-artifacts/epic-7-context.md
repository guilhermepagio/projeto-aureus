# Epic 7 Context: Segurança, Desempenho e Observabilidade da Aplicação

<!-- Compiled from planning artifacts. Edit freely. Regenerate with compile-epic-context if planning docs change. -->

## Goal

Consolidar segurança, desempenho e observabilidade do Aureus e concluir a preparação técnica da V1: restringir o fallback de autorização à allowlist pública explícita, validar cookies de sessão e a matriz residual de CSRF/vínculos cruzados, limpar estado privado no frontend em logout ou `401` em uso, instrumentar `MDC` e logs estruturados sem vazamento sensível, garantir índices de `usuario_id` em todas as tabelas multi-tenant via Flyway `V2` e produzir evidências reproduzíveis para investigações de sessão e banco. Na extensão sequencial V1 (`7.6 → 7.7 → 7.8`), cortar diretamente negócios e sessão para `/api/v1` preservando OAuth2 fora de `/v1`, antecipar `MDC` para antes do `CsrfFilter` com logs `WARN` de CSRF `403`/falha OAuth2 e emissão operacional apenas pós-commit (dispensando tabela de auditoria na V1), e proteger os 6 `POST`s de criação com `Idempotency-Key` isolada por tenant via Flyway `V3` e ciclo de chave no frontend.

## Stories

- Story 7.1: Hardening de Autorização, Cookies de Sessão e Matriz Residual CSRF/Multi-Tenancy (Backend)
- Story 7.2: Isolamento de Contexto, Correlação MDC e Logs Estruturados de Troubleshooting (Backend)
- Story 7.3: Tratamento de Sessão Inválida (401 em Uso) e Limpeza de Estado Privado no Logout (Frontend)
- Story 7.4: Migração Flyway V2 (Índices de Tenant Obrigatórios e Redundâncias) e Avaliação de Índices/FKs
- Story 7.5: Investigações Técnicas de Segurança (Revogação JWT e Ausência de Tenant) e Desempenho (Consolidação, N+1 e Listagens)
- Story 7.6: Migração Direta de Rotas da API de Negócio e Sessão (`/api/v1`) Preservando OAuth2
- Story 7.7: Observabilidade Complementar — Cobertura de Rejeições CSRF 403 e Falha OAuth, Correlação MDC Pré-CsrfFilter e Emissão de Sucesso Operacional Pós-Commit (Backend)
- Story 7.8: Idempotência nos 6 POSTs de Negócio em `/api/v1` com `Idempotency-Key` e Ciclo de Chave no Frontend

## Requirements & Constraints

- **Autorização e `/api/v1` (CAP-1, CAP-11 / DW-13, DW-177, DW-178):** Substituir fallback permissivo por negação padrão após allowlist pública restrita por método/rota (início/callback OAuth2, `/actuator/health` sem detalhes, `/error`, `GET /api/v1/auth/me`, `POST /api/v1/auth/logout`). Migrar os 7 recursos de negócio e sessão para `/api/v1` com constantes centralizadas, rejeitando rotas `/api/*` aposentadas sem aliases e mantendo OAuth2 fora de `/v1`. Em `/api/v1/auth/me`, sessão ausente retorna `401`, e principal inválido/não canônico ou usuário inexistente retornam `401` expirando `AUREUS_SESSION`.
- **Cookies de sessão e limpeza no cliente (CAP-2, CAP-3, CAP-6 / DW-14, DW-26, DW-36, DW-60, DW-2):** Exigir em `AUREUS_SESSION` flags `HttpOnly`, `Path=/`, `SameSite=Lax`, `Secure` conforme transporte e `Max-Age` coerente com `jwt.expiration / 1000` (valor vazio e `Max-Age=0` na expiração). No frontend, limpar `authStore` e cache do `QueryClient` retornando ao login no logout (sucesso ou falha de rede) e em `401` durante uso autenticado, preservando `403`, `404` e `400`. Distinguir limpeza local da invalidação no servidor; não implementar revogação antecipada, tabela de sessões ou renovação automática antes da decisão de `DW-2`.
- **Multi-tenancy e matriz residual CSRF (CAP-4, CAP-5 / DW-35, DW-37, DW-160, DW-176):** Comprovar população/limpeza de `TenantContext` e `SecurityContextHolder` em `finally` (inclusive em exceções e reuso de thread) e o contrato atual do resolver (`public` para nulo/em branco), sem alterá-lo antes da investigação `DW-160` (que absorve `DW-38`). Completar apenas casos faltantes de `PUT`/`DELETE` sem CSRF (`403` sem mutação) e vínculos cruzados de conta/categoria (`403` vínculo alheio, `404` recurso inacessível).
- **Observabilidade e sigilo em logs (CAP-10, CAP-12 / OBS-01..09 / `epic-7-retro-item-7-provar-por-teste-se-rejeicoes-csrf-403-e`):** Usar SLF4J/Logback nativo sem stack externa nem tabela de auditoria em banco. Popular `MDC` (`requestId` e `tenantId`, iniciando com `"anon"`) antes do `CsrfFilter` e do callback OAuth2, limpando em `finally`. Logar `WARN` estruturado em rejeições CSRF `403` e falhas OAuth2; emitir `INFO` de sucesso (`CRIAR`, `ATUALIZAR`, `EXCLUIR`) nos 6 serviços apenas pós-commit (`afterCommit`, nunca em rollback); emitir `INFO` distinto em replay idempotente sem reexecutar criação. Proibir estritamente logar JWT, cookies, códigos/states OAuth2, valor bruto de `Idempotency-Key`, valores monetários, descrições financeiras ou dados de perfil.
- **Banco de dados e investigações (CAP-7, CAP-8, CAP-9 / DW-155, DW-161, DW-139, DW-117, DW-147, DW-153 / A10, A13):** Manter migrações já aplicadas (`V1`, `V2`) imutáveis. Na `V2`, criar `idx_contas_usuario_id` e `idx_categorias_usuario_id` sem duplicar índice simples `(usuario_id)` nas 4 tabelas de movimentações; avaliar FKs e índices de data sem tenant por catálogo/planos e remover índice secundário em `usuarios.google_subject_id` apenas com redundância confirmada e `UNIQUE` preservada. Medir consolidação, listagens, DTOs `LAZY` e titularidade antes de decidir paginação, `JOIN FETCH` ou SQL agregado, preservando totais de 24 meses e saldo histórico pré-grade.
- **Idempotência nos 6 `POST`s de negócio (CAP-13 / OBS-09):** Exigir cabeçalho `Idempotency-Key` (UUID; `400` se ausente/inválido) apenas nos 6 `POST`s de negócio sob `/api/v1` (`GET`, `PUT`, `DELETE` e logout isentos). Persistir via Flyway `V3` sob chave `(usuario_id, metodo, rota, idempotency_key)` apenas `request_hash` (SHA-256 canônico), `recurso_tipo`, `recurso_id` e timestamps UTC — proibido reter payload JSON, valores monetários ou descrições. Replay idêntico devolve `200` com estado atual do recurso (`404` se excluído); payload divergente retorna `422`; concorrência retorna `409`; falha na tentativa original libera a chave. Parametrizar TTL, intervalo de limpeza (padrão `24h`, executando após Flyway na subida e periodicamente) e lease de processamento (`in-progress-lease`, padrão `5m`) externamente em `application.yaml`.
- **Rastreabilidade obrigatória:** Declarar capacidades, `DW-*` e action items por história e atualizar `_bmad-output/implementation-artifacts/deferred-work.md` e `_bmad-output/implementation-artifacts/sprint-status.yaml` com data ISO, evidência, revisão e pendências antes de `done`; investigações não encerram compromissos de implementação (`A10`, `A13`).

## Technical Decisions

- **Contratos REST e imutabilidade:** API JSON estrita em `/api/v1` com Service Layer, Java Records e `ApiErrorResponse` (`400`, `401`, `403`, `404`, `409`, `422`); schema evolui apenas via Flyway incremental (`V2` índices, `V3` idempotência), sem DDL automático.
- **Sessão stateless e OAuth2:** Google OIDC (Authorization Code no servidor) permanece fora de `/v1`; sessões usam JWT em cookie `HttpOnly` e proteção CSRF por token.
- **Auditoria operacional V1 via logs:** Logs estruturados com `MDC` (`requestId`, `tenantId`) e disparo `afterCommit` atendem a trilha operacional da V1 sem tabela dedicada no PostgreSQL.
- **Estado no frontend:** Zustand mantém sessão/mês e TanStack Query coordena cache/invalidação; o cliente HTTP centralizado injeta CSRF, trata `401` em uso e não faz retentativa automática silenciosa.

## UX & Interaction Patterns

- **Sessão expirada e falha OAuth2:** Logout manual ou `401` em uso limpam dados privados locais e retornam ao login (checagem inicial na subida suprime redirecionamento). Falhas OAuth2 redirecionam ao login com toast de erro sem detalhes internos.
- **Ciclo de `Idempotency-Key` nos 6 modais de criação:** Gerar novo UUID ao abrir o modal, ao editar qualquer campo (inclusive `observacoes`), após `200` e após resposta HTTP `4xx`/`5xx` definitivos; reaproveitar o mesmo UUID somente em reenvio manual após falha de rede (`ApiError` `0`/`TypeError`), timeout (`408`), conflito em voo (`409`) ou erro transitório de gateway (`502`/`503`/`504`) sem edição, preservando erros inline e toasts.
- **Integridade de seletores:** Eventuais paginações futuras em listagens não podem truncar opções completas de Contas e Categorias nos formulários.

## Cross-Story Dependencies

- **Ordem V1 (`7.6 → 7.7 → 7.8`):** `7.7` depende das rotas `/api/v1` e constantes centralizadas (`ApiPaths`) de `7.6`; `7.8` depende de `7.7` para integrar `MDC` pré-`CsrfFilter`, logs `CRIAR` pós-commit e log `INFO` de replay.
- **Resolução de tenant (`7.2` → `7.5`):** `7.2` valida limpeza de contextos e o contrato atual (`public`) antes de `7.5` investigar bootstrap e acessos sem contexto (`DW-160`).
- **Índices e medições (`7.4` ↔ `7.5`):** `7.4` entrega os índices obrigatórios na `V2` e avalia catálogo/FKs, enquanto `7.5` mede consolidação, listagens, `LAZY` e titularidade para embasar decisões futuras sobre `A10` e `A13`.
