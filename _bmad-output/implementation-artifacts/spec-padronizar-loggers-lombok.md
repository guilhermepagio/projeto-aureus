---
title: 'Padronizar loggers com Lombok'
type: 'refactor'
created: '2026-11-13'
status: 'done'
baseline_commit: '521ab7fd41a498c0a3cab7cf6cf8ebd559ad1a3d'
review_loop_iteration: 0
context: []
---

<frozen-after-approval reason="human-owned intent — do not modify unless human renegotiates">

## Intent

**Problem:** Classes do backend declaram manualmente loggers SLF4J, embora o projeto já utilize Lombok. Guilherme também pediu verificar o uso de construtores gerados.

**Approach:** Substituir as declarações manuais elegíveis de logger pelo `@Slf4j` e verificar se construtores manuais podem ser gerados sem alterar o comportamento.

## Boundaries & Constraints

**Always:** Preservar a categoria de cada logger, mensagens, níveis, contexto MDC, comportamento e contratos públicos. Manter a injeção Spring e a inicialização de segredos. Verificar cada construtor manual antes de decidir por Lombok.

**Ask First:** Alterações de comportamento, configuração global de Lombok ou novos mecanismos de injeção.

**Never:** Alterar rotas, tratamento de exceções, regras financeiras, configuração ou conteúdo dos logs; trocar construtores com transformação, sobrecarga ou anotação de parâmetro por equivalentes não demonstrados. Alterar loggers capturados explicitamente em testes.

</frozen-after-approval>

## Code Map

- `backend-api/src/main/java/com/guilhermepagio/aureus/backend/service/{CategoriaService,ContaService,ConsolidacaoService,DespesaFixaService,DespesaVariavelService,ReceitaFixaService,ReceitaVariavelService}.java` — sete loggers manuais; serviços já usam `@RequiredArgsConstructor`.
- `backend-api/src/main/java/com/guilhermepagio/aureus/backend/controller/AuthController.java` — logger manual; construtor já gerado.
- `backend-api/src/main/java/com/guilhermepagio/aureus/backend/exception/GlobalExceptionHandler.java` — logger manual usado por tratamentos de erros.
- `backend-api/src/main/java/com/guilhermepagio/aureus/backend/security/JwtAuthenticationFilter.java` — logger manual e construtor já gerado; estende classe com campo `logger` de nome diferente.
- `backend-api/src/main/java/com/guilhermepagio/aureus/backend/security/OAuth2LoginSuccessHandler.java` — logger manual; construtor injeta valor de configuração em parâmetro.
- `backend-api/src/main/java/com/guilhermepagio/aureus/backend/security/{OAuth2LoginFailureHandler,JwtUtil}.java` — construtores explicitamente necessários para `@Value` e, no segundo, transformação da chave.
- `backend-api/src/main/java/com/guilhermepagio/aureus/backend/domain/dto/ConsolidacaoPorContaDTO.java`, `exception/{ApiErrorResponse,ResourceNotFoundException}.java` — construtores com sobrecarga, normalização ou chamada a superclasse.
- `backend-api/src/test/java/com/guilhermepagio/aureus/backend/security/ContextAndMdcLifecycleTest.java` — captura loggers por categoria e verifica contexto MDC.

## Tasks & Acceptance

**Execution:**
- [x] Nos 11 arquivos com logger manual, aplicar `@Slf4j` e remover apenas imports e campos substituídos.
- [x] Verificar todos os construtores manuais de produção; preservar os que não têm substituição inequívoca sem configuração ou mudança de comportamento.
- [x] Executar testes unitários do backend e revisar o diff e os loggers gerados; testar integração se o ambiente a suportar.

**Acceptance Criteria:**
- Dadas as classes que registram mensagens, quando compiladas, então cada logger mantém nome da classe, mensagens, níveis e contexto anteriores.
- Dados os construtores com propriedades, transformação ou sobrecarga, quando a aplicação os utiliza, então seus contratos e inicialização permanecem preservados.
- Dado o backend após a alteração, quando executados os testes adequados, então as verificações passam ou limitações são relatadas.

## Spec Change Log

## Verification

**Commands:**
- `cd backend-api && ./mvnw test` — testes unitários aprovados no Java 21.
- `git diff --check` — sem erros de espaços.

**Resultados em 2026-11-13:** `./mvnw test` passou com 222 testes; `./mvnw -Pintegration-test verify` passou com 222 unitários e 70 integrações, sem falhas ou testes ignorados. `git diff --check` passou. A inspeção de bytecode com `javap -c -p` nas 11 classes confirmou o campo `private static final org.slf4j.Logger log` e `LoggerFactory.getLogger` com a classe respectiva. As três lentes de revisão não encontraram problema de código; a evidência foi registrada após apontamento da revisão.

## Suggested Review Order

- Logger e construtor em filtro com contexto de requisição preservado.
  [JwtAuthenticationFilter.java:23](../../backend-api/src/main/java/com/guilhermepagio/aureus/backend/security/JwtAuthenticationFilter.java#L23)

- Logger em tratamento central de erros sem mudar mensagens.
  [GlobalExceptionHandler.java:36](../../backend-api/src/main/java/com/guilhermepagio/aureus/backend/exception/GlobalExceptionHandler.java#L36)

- Exemplo representativo da mudança nos serviços financeiros.
  [DespesaVariavelService.java:25](../../backend-api/src/main/java/com/guilhermepagio/aureus/backend/service/DespesaVariavelService.java#L25)

- Construtor explícito preserva injeção da URL de frontend.
  [OAuth2LoginSuccessHandler.java:25](../../backend-api/src/main/java/com/guilhermepagio/aureus/backend/security/OAuth2LoginSuccessHandler.java#L25)
