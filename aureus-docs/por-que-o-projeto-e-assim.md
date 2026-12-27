# 🧭 Por que o projeto é assim?

Este documento registra, em linguagem direta, as escolhas técnicas e de organização do **Aureus V1** — não só *o que* foi implementado, mas *por que* cada decisão foi tomada para equilibrar rigor de engenharia com a rotina de um projeto mantido por um desenvolvedor solo.

## 📁 Nomenclatura das pastas (`aureus-*`)

Embora tudo viva no mesmo monorepo (`projeto-aureus`), cada pasta principal leva o prefixo `aureus-`:

- `aureus-backend-api/`
- `aureus-frontend-web/`
- `aureus-docs/`
- `aureus-scripts/`

O motivo é prático: no dia a dia, é comum abrir apenas uma subpasta em uma janela isolada do VS Code ou do IntelliJ. Sem o prefixo, o título da janela e o workspace aparecem apenas como `docs`, `scripts` ou `backend-api`; com o prefixo `aureus-*`, qualquer janela aberta isoladamente continua identificando o projeto de imediato.

## 🧱 Monólito modular em vez de microsserviços

O backend é um único serviço Spring Boot dividido internamente por responsabilidades (`domain`, `repository`, `service`, `controller`, `security`, `idempotency`). Para um sistema de finanças pessoais mantido por uma pessoa, microsserviços trariam latência de rede, deploy distribuído e duplicação de contratos sem ganho real de escala ou autonomia de times.

## ☕ Java 21 LTS + Spring Boot + Lombok

A base da API usa Java 21 LTS com Spring Boot e Lombok para manter entidades, controllers e serviços enxutos sem excesso de código repetitivo. Uma tentativa anterior com Java 25 foi descartada após incompatibilidade de bytecode (JEP 513) com o Lombok, priorizando estabilidade de build e concisão do código na V1.

## 🔐 Multi-tenancy lógico por `usuario_id`

Todos os registros financeiros pertencem a um único banco PostgreSQL, isolados logicamente pela coluna `usuario_id` com `@TenantId` do Hibernate (`TenantAwareEntity`) e validação explícita de titularidade entre contas, categorias e movimentações. Essa abordagem evita gerenciar múltiplos bancos ou schemas por usuário enquanto preserva isolamento estrito entre contas.

## 🪪 Google OAuth2 + JWT em cookie `HttpOnly` (sem senha local)

Na V1, o Aureus delega a identidade ao Google via OAuth 2.0 / OpenID Connect (Authorization Code), evitando armazenar e proteger senhas próprias. Após o login, o JWT é emitido em cookie `HttpOnly` (`SameSite=Lax` e `Secure` condicionado ao transporte), impedindo acesso via JavaScript (`localStorage`). Refresh token e lista de revogação antecipada no servidor ficaram intencionalmente fora da V1 por critério de escopo.

## 🔀 Versionamento `/api/v1` seletivo

As rotas de negócio e de sessão (`/api/v1/auth/me`, `/api/v1/auth/logout`) usam o prefixo `/api/v1` para permitir evolução futura sem quebrar clientes, enquanto o handshake OAuth2 (`/api/oauth2/authorization/**` e `/login/oauth2/code/**`), `/actuator/health` e `/error` permanecem fora de `/v1` para respeitar as convenções do Spring Security e integrações externas.

## 📜 Auditoria via logs estruturados pós-commit (sem dados sensíveis)

Em vez de criar uma tabela de auditoria no banco na V1, a rastreabilidade usa logs estruturados com `MDC` (`requestId` e `tenantId`), emitidos para operações de escrita apenas após o commit da transação (`afterCommit`). Os logs registram somente ação, entidade e identificador técnico — nunca valores monetários, descrições de lançamentos, tokens ou PII — mantendo o escopo enxuto e reduzindo exposição de dados.

## 🔁 Idempotência nos `POST`s sem armazenar payload

Os seis endpoints de criação em `/api/v1` exigem cabeçalho `Idempotency-Key` em formato UUID. A tabela `idempotency_keys` guarda apenas um hash SHA-256 da requisição, status, tipo e ID do recurso criado — sem duplicar dados financeiros ou JSON de resposta — para garantir segurança contra reenvios acidentais de rede mantendo privacidade mínima no banco.

## 🗄️ Schema sob controle do Flyway (consolidado no marco da V1)

A aplicação roda com `spring.jpa.hibernate.ddl-auto=validate` por padrão para impedir alterações implícitas de schema pelo Hibernate. Ao final da V1, as migrações incrementais acumuladas durante o desenvolvimento foram consolidadas em um único [V1__init.sql](../aureus-backend-api/src/main/resources/db/migration/V1__init.sql), deixando uma base limpa para a evolução a partir da V2.

## 🧪 Feedback rápido no `pre-push` e Docker sob demanda

A validação de rotina (`./aureus-scripts/run-unit-tests.sh` e o hook `.githooks/pre-push`) roda apenas verificações em memória (~20–30s: unitários Java, Oxlint, Vitest e build Vite) para não travar o fluxo diário. Testes de integração com PostgreSQL real via Testcontainers ficam isolados na flag `--with-integration`, e testes E2E com navegador foram adiados para pós-V1 conforme detalhado em [Arquitetura de Testes](./architecture/testing.md).

## 🌿 Fluxo solo-dev e foco Desktop na V1

O fluxo Git usa apenas três prefixos de branch (`planning/`, `feature/`, `hotfix/`) convergindo por Pull Request para `main`, sem branches de `release/` ou cerimônia pensada para grandes equipes. Da mesma forma, a V1 prioriza a experiência desktop web de uso pessoal e portfólio — deixando o aplicativo multiplataforma (`frontend-app` em Flutter) e o Dark Mode reservados para a V2.

## 🎨 Mockups de alta fidelidade no Paper antes do código

As primeiras telas desktop do Aureus nasceram a partir de um protótipo HTML inicial e evoluíram diretamente no código. Para ganhar previsibilidade visual antes de implementar novas interfaces (como o layout mobile, skeletons, modo demonstração e landing page), o projeto adota um fluxo híbrido no **Paper** (`paper.design`) via MCP:

- **Baseline por molde:** o desktop atual foi levado para o Paper com 62 tokens de design e 1 tela representativa por família estrutural (Login, Consolidação, Lançamentos Variáveis, Cadastros Simples e Modal de Lançamento), evitando duplicar telas idênticas e economizando chamadas na cota semanal do plano gratuito.
- **Visual antes do código:** nos épicos que introduzem novas interfaces (Épicos 8, 10 e 11), as telas passam primeiro por mockup de alta fidelidade e aprovação no Paper antes de virar código React/Tailwind.
- **Fonte de verdade clara:** o Paper guia o desenho antes da implementação; depois do merge na `main`, o código em produção é a fonte de verdade, evitando retrabalho para sincronizar microajustes de CSS.

A organização do workspace no Paper e os mockups exportados estão documentados em [Design e Mockups no Paper](./design/README.md).
