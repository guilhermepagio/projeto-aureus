---
title: "Handoff de retomada — V1 e pendências técnicas"
date: "2026-11-14"
status: "ativo"
branch: "feature/epico-7"
---

# Retomada da V1 — Pendências Técnicas, Arquiteturais e de Segurança

## Objetivo vigente

Concluir a V1 desktop do Aureus para uso pessoal e portfólio, resolvendo pendências técnicas, arquiteturais e de segurança antes de iniciar novas funcionalidades.

## Estado ao encerrar a sessão

- Épicos 1 a 7 estão concluídos no rastreador; o Épico 7 foi aceito com itens abertos.
- A branch local `feature/epico-7` está 17 commits à frente de `main`.
- O PR [#60](https://github.com/guilhermepagio/projeto-aureus/pull/60) para `main` permanece aberto.
- O commit local `d1cccb6d76de1349b76f4797b1dba00fd71677bb` padroniza 11 loggers de produção com `@Slf4j`. A validação passou com 222 testes unitários e 70 testes de integração.

## Decisões fechadas

### Auditoria e observabilidade operacional da V1

Por decisão de escopo em `2026-11-16`, a V1 **não** terá uma tabela separada de auditoria operacional no PostgreSQL. A rastreabilidade de operações da V1 é integralmente atendida pelos logs estruturados da aplicação no Logback (`CAP-10`, já entregues na Story 7.2 com `requestId`, `tenantId`, ação `CRIAR`/`ATUALIZAR`/`EXCLUIR`, entidade e `id` técnico, sem valores financeiros ou dados sensíveis), complementados pela **Story 7.7 (`CAP-12`)**:

- `MDC` (`requestId` + `tenantId`) populado antes do `CsrfFilter` e do filtro de callback OAuth2, com limpeza garantida em `finally`;
- rejeições CSRF `403` e falhas de login em `OAuth2LoginFailureHandler` registradas em `WARN` estruturado sem dados sensíveis (`epic-7-retro-item-7-provar-por-teste-se-rejeicoes-csrf-403-e`);
- logs `INFO` de sucesso das operações mutantes nos 6 serviços de negócio emitidos exclusivamente após o commit transacional (`afterCommit`), nunca em caso de rollback.

### Contratos e evolução

Adotar prefixo `/api/v1` para os recursos de negócio e de sessão (`/api/v1/auth/me`, `/api/v1/auth/logout`) em corte direto dentro do Épico 7 (`feature/epico-7`, PR #60), preparando uma futura convivência com `/api/v2` caso seja necessária uma quebra incompatível de contrato. As rotas OAuth2 (`/api/oauth2/authorization/**` e `/login/oauth2/code/**`), `/actuator/health` e `/error` permanecem fora de `/v1`.

### Histórias da retomada V1 (Épico 7)

Cada especificação detalhada de execução (`spec-7-*`) deve ser escrita sob demanda apenas após a conclusão e validação da história anterior (`7.6 → 7.7 → 7.8`), para manter o mapa de arquivos e a linha de base alinhados ao código real:

- Story 7.6 (`done` em `_bmad-output/implementation-artifacts/spec-7-6-migracao-direta-rotas-api-e-auth-para-v1.md` — `CAP-11`): migração direta de negócios e `/api/v1/auth/*` para `/api/v1`, mantendo OAuth2 fora de `/v1` e centralizando rotas no backend (`ApiPaths`) e no frontend (`apiEndpoints.ts`).
- *(Antiga previsão 7.7 — descartada em `2026-11-16`):* trilha de auditoria em tabela de banco descartada por escopo; suprida para a V1 pelos logs estruturados do Logback (`CAP-10`) somados à emissão pós-commit da Story 7.7 (`CAP-12`).
- Story 7.7 (`done` em `_bmad-output/implementation-artifacts/spec-7-7-observabilidade-complementar-csrf-oauth-mdc-e-logs-pos-commit.md` — `CAP-12`, antiga previsão 7.8): observabilidade complementar — provar cobertura e log `WARN` de CSRF `403` e falha OAuth2, antecipar `MDC` para antes do `CsrfFilter` e emitir sucesso operacional nos 6 serviços apenas após commit transacional (`afterCommit`).
- Story 7.8 (`done` em `_bmad-output/implementation-artifacts/spec-7-8-idempotencia-nos-posts-financeiros-com-idempotency-key.md` — `CAP-13`, antiga previsão 7.9): idempotência com `Idempotency-Key` nos 6 `POST`s de negócio em `/api/v1` e ciclo de chave no `frontend-web`.

### Critérios fechados para a Story 7.8 (`Idempotency-Key` — `CAP-13`)

Decisões fechadas em `2026-11-16` (com refinamentos aprovados na revisão de `2026-11-29`):

- **Escopo de métodos e obrigatoriedade:** cobrir exclusivamente os 6 `POST`s de negócio (`/api/v1/contas`, `/api/v1/categorias`, `/api/v1/despesas-fixas`, `/api/v1/despesas-variaveis`, `/api/v1/receitas-fixas`, `/api/v1/receitas-variaveis`) com cabeçalho `Idempotency-Key` **obrigatório** em formato UUID (`400 Bad Request` se ausente, vazio ou fora do formato UUID). `POST /api/v1/auth/logout`, todos os `GET`, `PUT /{id}` e `DELETE /{id}` ficam isentos (`PUT` e `DELETE` mantêm apenas a idempotência natural HTTP, onde o segundo `DELETE` continua respondendo `404`).
- **Chave composta no banco isolada por tenant (Flyway `V3`):** `(usuario_id, metodo, rota, idempotency_key)` para impedir colisão ou vazamento entre usuários ou recursos distintos, preservando `V1` e `V2` imutáveis.
- **Armazenamento sem dados sensíveis e replay:** persistir apenas o `request_hash` (SHA-256 canônico do corpo) e, após sucesso, `recurso_tipo` e `recurso_id` (sem JSON de resposta, valores monetários, descrições ou observações). No replay com mesmo `request_hash`, consultar e devolver o estado atual do recurso com `200 OK` (ou `404 Not Found` se já tiver sido excluído).
- **Conflito, concorrência e falha (semântica IETF):** mesma chave com payload diferente (`request_hash` divergente) → `422 Unprocessable Content`; mesma chave ainda em processamento concorrente → `409 Conflict`; falha na tentativa original (`400`/`403`/`404`/`500`) não retém a chave como concluída, liberando nova tentativa.
- **Retenção, parametrização e observabilidade:** TTL das chaves, intervalo da rotina de limpeza (padrão `24h`) e lease em processamento (`in-progress-lease`, padrão `5m`) parametrizados em `application.yaml` (com suporte a variáveis de ambiente e sem valores fixos no código Java), com execução automática na inicialização do `backend-api` (após o Flyway) e repetição periódica conforme o intervalo configurado; replay atendido não emite novo log de criação, registra um log `INFO` distinto de replay e nunca expõe o valor bruto da `Idempotency-Key` nos logs (`OBS-09`).
- **Ciclo no `frontend-web`:** gerar UUID novo ao abrir o modal de criação, ao alterar qualquer campo (inclusive `observacoes`), após sucesso (`200`) e após respostas HTTP definitivas (`4xx`/`5xx`); reaproveitar o mesmo UUID somente quando o usuário clicar em Salvar novamente após falha de rede (`ApiError` `0`/`TypeError`), timeout (`408`), conflito em voo (`409`) ou erro transitório de gateway (`502`/`503`/`504`) sem ter alterado os dados, sem retentativa automática no `apiClient`.

## Ordem de retomada recomendada

1. *(Story 7.6 — concluída em `spec-7-6-migracao-direta-rotas-api-e-auth-para-v1.md`)* Migração de rotas para `/api/v1`, incluindo frontend, testes e os limites de OAuth/autenticação.
2. *(Story 7.7 — concluída em `spec-7-7-observabilidade-complementar-csrf-oauth-mdc-e-logs-pos-commit.md`)* Completar observabilidade (`CAP-12`): antecipar `MDC` para antes do `CsrfFilter` e callback OAuth2, registrar e provar com testes os fluxos CSRF `403` e falha OAuth2 (`epic-7-retro-item-7-provar-por-teste-se-rejeicoes-csrf-403-e`) e emitir sucesso operacional nos 6 serviços apenas após o commit transacional.
3. *(Story 7.8 — concluída em `spec-7-8-idempotencia-nos-posts-financeiros-com-idempotency-key.md`)* Implementar idempotência (`CAP-13`) nos 6 `POST`s de negócio em `/api/v1` e nos formulários/hooks do `frontend-web` conforme os critérios fechados acima.
4. Tomar a decisão formal sobre desempenho: A10/DW-139 (consolidação), resíduo de A13/DW-155 (índices de FK) e as investigações de N+1/listagens já medidas.

## Pendências formais já abertas

- `A10` / `DW-139`: consolidação ainda agrega em memória; a investigação não é implementação.
- `A13`: índices obrigatórios de tenant foram entregues, mas os oito índices de FK dependem de perfil real de exclusões e orçamento de escrita.
- Item 5 da retrospectiva do Épico 7: decidir implementar ou renegociar A10 e o resíduo de A13 com gatilho explícito.
- Item 6: reconciliar os documentos de rastreabilidade do Épico 7.
- Item 9: registrar regra de parada para histórias investigativas e ensaio da Flyway V2 em base com dados reais antes de deploy.

## Como recomeçar

1. Conferir a árvore de trabalho e o estado do PR #60.
2. Ler este handoff, a retrospectiva do Épico 7 e `sprint-status.yaml`.
3. Criar uma especificação focada apenas no primeiro item da ordem de retomada; não combinar versionamento, auditoria, observabilidade e idempotência em uma única história.
4. Para cada mudança, manter os testes de contrato, multi-tenancy e ausência de dados sensíveis nos logs/auditoria.
