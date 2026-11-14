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

### Auditoria inicial

A auditoria da V1 registra somente o fato da operação, sem conteúdo financeiro ou histórico de campos. Cada evento deve conter:

- instante em UTC;
- identificador técnico do usuário e do tenant;
- ação (`CRIAR`, `ATUALIZAR`, `EXCLUIR`);
- tipo e identificador técnico do recurso afetado;
- resultado da operação;
- `requestId` para correlação com os logs técnicos.

Exemplos: usuário criou uma conta; usuário lançou uma despesa variável; usuário excluiu uma categoria.

Não registrar valores, descrições, observações, payloads, campos antes/depois, IP, user agent, JWT, cookies ou dados de perfil. A trilha deve ser persistente e separada dos logs técnicos do Logback.

### Contratos e evolução

Adotar prefixo `/api/v1` para os recursos de negócio antes de novos clientes, preparando uma futura convivência com `/api/v2` caso seja necessária uma quebra incompatível de contrato.

## Ordem de retomada recomendada

1. Planejar a migração de rotas para `/api/v1`, incluindo frontend, testes e os limites de OAuth/autenticação.
2. Implementar a trilha persistente de auditoria operacional no escopo mínimo acima.
3. Completar observabilidade: provar com testes os fluxos CSRF 403 e falha OAuth; se necessário, popular o MDC antes do `CsrfFilter`; emitir sucesso de operações apenas após o commit transacional.
4. Projetar e implementar idempotência nos `POST`s financeiros para impedir duplicação quando houver reenvio após falha de rede.
5. Tomar a decisão formal sobre desempenho: A10/DW-139 (consolidação), resíduo de A13/DW-155 (índices de FK) e as investigações de N+1/listagens já medidas.

## Pendências formais já abertas

- `A10` / `DW-139`: consolidação ainda agrega em memória; a investigação não é implementação.
- `A13`: índices obrigatórios de tenant foram entregues, mas os oito índices de FK dependem de perfil real de exclusões e orçamento de escrita.
- Item 5 da retrospectiva do Épico 7: decidir implementar ou renegociar A10 e o resíduo de A13 com gatilho explícito.
- Item 6: reconciliar os documentos de rastreabilidade do Épico 7.
- Item 7: provar a cobertura de correlação e log para CSRF 403 e falhas OAuth.
- Item 9: registrar regra de parada para histórias investigativas e ensaio da Flyway V2 em base com dados reais antes de deploy.

## Como recomeçar

1. Conferir a árvore de trabalho e o estado do PR #60.
2. Ler este handoff, a retrospectiva do Épico 7 e `sprint-status.yaml`.
3. Criar uma especificação focada apenas no primeiro item da ordem de retomada; não combinar versionamento, auditoria, observabilidade e idempotência em uma única história.
4. Para cada mudança, manter os testes de contrato, multi-tenancy e ausência de dados sensíveis nos logs/auditoria.
