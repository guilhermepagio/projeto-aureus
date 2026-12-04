# Revisão da Rubrica (Good-Spine Checklist) — Architecture Spine Aureus V1 (Reavaliação)

**Alvo revisado:** `_bmad-output/planning-artifacts/architecture/architecture-projeto-aureus-docs-2026-08-14/ARCHITECTURE-SPINE.md` (`status: draft`, `updated: "2026-12-03"`) e `.memlog.md` (`updated: 2026-12-03T21:20`)  
**Linter mecânico (`lint_spine.py`):** `ok: true` (`total_findings: 0` — zero placeholders, IDs `AD-1`..`AD-11` monotônicos sem renumeração, todos os blocos com `Binds`/`Prevents`/`Rule` e todas as 19 versões preenchidas em `## Stack`).

## Verdict

**PASS (APROVADO COM RESSALVAS MENORES — 0 Critical, 0 High, 1 Medium, 3 Low):** Todas as lacunas Críticas, Altas, Médias e Baixas da revisão anterior (`C-1`, `H-1`, `H-2`, `M-1`–`M-3`, `L-1`–`L-3`) e todos os achados do *Tech Currency Review* (`H-1`, `H-2`, `M-1`, `M-2`, `L-1`, `L-2`) foram resolvidos de forma limpa e executável, restando apenas **1 esclarecimento Médio** sobre o mecanismo de simulação de `access_denied` no Mock OIDC entre Story 9.1 e Story 9.2 e **3 ajustes Baixos** de precisão operacional, Mermaid e fechamento do `.memlog.md`.

---

## Verificação das Correções Anteriores

### Achados da Revisão Anterior da Rubrica (`review-rubric.md`)

| ID Anterior | Status Atual | Evidência na Versão Atual (`ARCHITECTURE-SPINE.md` e `.memlog.md`) |
| --- | --- | --- |
| **`C-1`** (Split-horizon OIDC em `AD-9` e contradição com Mermaid) | **Resolvido** | `AD-8` (L95) torna `SPRING_SECURITY_OAUTH2_CLIENT_PROVIDER_GOOGLE_ISSUER_URI` obrigatório junto de `AUTHORIZATION_URI`, `TOKEN_URI`, `JWK_SET_URI` e `USER_INFO_URI`. `AD-9` (L101) fecha o mecanismo split-horizon: o backend consome `http://mock-oidc:8080/default` na rede Docker (mantendo `Host` e `iss` idênticos a `ISSUER_URI`), enquanto `AUTHORIZATION_URI` aponta direto para `http://localhost:<OIDC_PORT>/default/authorize` no host (sem `/oidc/` nem `host.docker.internal`), com `depends_on: condition: service_healthy` (`GET /isalive`). Ambos os diagramas Mermaid (L40–47, L151–166) agora refletem esse fluxo sem contradição. |
| **`H-1`** (`Deferred` item 2 incompatível com `AD-11` e sem contrato `baseURL`) | **Resolvido** | `AD-8` (L95) fixa `mock-oauth2-server` com `interactiveLogin: true` aceitando `username` (`sub`) e JSON `claims` (`email`). `AD-9` (L101) e `Deferred` item 2 (L204) fecham a origem canônica única `http://localhost:<E2E_PORT>` (nunca `127.0.0.1`) entre `FRONTEND_URL`, `baseURL` do Playwright e `X-Forwarded-Port`. `AD-11` (L113) restringe o isolamento estritamente a **por cenário e tentativa (`retry`)**, sem `storageState` compartilhado por worker, e exige aguardar/executar `GET /api/v1/auth/me` para obter `XSRF-TOKEN` antes de mutações HTTP pós-login. |
| **`H-2`** (Build/montagem de `dist/` no Nginx E2E e envelope de execução) | **Resolvido** | `AD-10` (L107), Mermaid (L155), `Envelope Operacional` (L174) e `Árvore Mínima na Raiz` (L184) definem build multi-stage autocontido de `aureus-frontend-web/` no container Nginx E2E em `aureus-e2e/` (Node 24 + `npm ci` + `npm run build`, sem bind-mount de `dist/` do host), com artefatos de relatório/trace gitignorados em `aureus-e2e/` e comandos/limpeza local delimitados em `Deferred` item 2 (L204). *(Ver nota residual `L-1` sobre o contexto Docker do build).* |
| **`M-1`** (Ratificação brownfield de `AD-3`, `AD-6`, `AD-7`, `AD-8`) | **Resolvido** | `AD-3` (L65) explicita a exceção de queries nativas (`DespesaFixaRepository`, `ContaRepository`) e JDBC em `idempotency_keys` (`IdempotencyService`) filtrando por `WHERE usuario_id = :usuarioId`; `AD-6` (L82–83) inclui `QueryErrorResetBoundary`/`ErrorBoundary` em `App.tsx` e proíbe retry automático em mutações `POST` (preservação manual de `Idempotency-Key`); `AD-7` (L89) e `AD-9` (L101) explicitam `HttpSession` (`JSESSIONID`) no handshake OAuth2 e emissão de `XSRF-TOKEN` apenas via `CsrfCookieFilter`; `AD-8` (L93) registra a substituição de *"perfil de teste dedicado"* em `epics.md`. |
| **`M-2`** (`Capability → Architecture Map`: `FR45–FR46`, `ErrorBoundary`, `FR51`, `FR53`) | **Resolvido** | Linhas 2 e 3 do mapa (L194–195) posicionam corretamente `FR45–FR46` e `ErrorBoundary` na camada de cliente HTTP/formulários do frontend e `FR51`/`FR53` na linha de autenticação, segurança e observabilidade/hardening, cobrindo `FR1–FR60` e `NFR1–NFR4` integralmente (com `FR41` substituído por `FR59–FR60` e `FR61–FR64` em `Deferred`). |
| **`M-3`** (Omissões em `## Stack`) | **Resolvido** | `## Stack` (L129, L132, L141–142) agora lista e pina `Lombok 1.18.36`, `Testcontainers 2.0.5`, `Vitest ^4.1.11` e `Oxlint ^1.75.0` alinhados a `pom.xml` e `package.json`. |
| **`L-1`** (Interação `AD-8`, `C-2` e `ApplicationYamlContractTest`) | **Resolvido** | `C-2` (L34) lista as 7 variáveis obrigatórias verificadas por `ApplicationYamlContractTest`, e `AD-8` (L95) deixa claro que a injeção via env vars preserva `application.yaml` (proibindo `SPRING_CONFIG_LOCATION`) com `FRONTEND_URL` HTTP não vazia para evitar o fallback silencioso para `:5173` em `OAuth2LoginSuccessHandler`/`OAuth2LoginFailureHandler`. |
| **`L-2`** (Pin de `Node.js` e duplicação `Consistency Conventions` / `Deferred`) | **Resolvido** | `## Stack` (L143) pina `Node.js 24 LTS` (coerente com `AD-10` e Épico 11), e a linha duplicada *"Rastreabilidade de decisões"* foi removida de `Consistency Conventions` (L117–121), permanecendo apenas em `Deferred` item 3 (L205). |
| **`L-3`** (Higiene de `.memlog.md`) | **Resolvido c/ nota** | `.memlog.md` (L24–30) agora registra os endurecimentos de `C-3`, `AD-8`–`AD-11` e a entrada `--type version` completa com as 19 tecnologias de `## Stack`. *(Ver nota residual `L-3` ao finalizar para `status: final`).* |

### Itens do *Tech Currency Review* (`review-tech-currency.md`)

| Item Tech Currency | Status Atual | Evidência na Versão Atual |
| --- | --- | --- |
| **`[H-1]`** `ISSUER_URI` obrigatório + healthcheck pré-boot + alinhamento de `Host` no `mock-oauth2-server` | **Resolvido** | Explicitado em `AD-8` (L95) e `AD-9` (L101), incluindo `depends_on: condition: service_healthy` para `postgres` e `mock-oidc` (`GET /isalive`). |
| **`[H-2]`** `FORWARD_HEADERS_STRATEGY=native` e preservação de porta não-80 via `X-Forwarded-Port` | **Resolvido** | `AD-9` (L101), `Consistency Conventions` (L121), Diagrama 2 (L163) e `Deferred` item 2 (L204) exigem explicitamente `X-Forwarded-Port` igual à porta externa no host junto de `Host $http_host`, `X-Forwarded-Proto $scheme` e `X-Forwarded-Host $http_host`. |
| **`[M-1]`** Preenchimento explícito de `email` em `mock-oauth2-server` (`AD-11` / `OAuth2LoginSuccessHandler`) | **Resolvido** | `AD-8` (L95) exige `interactiveLogin: true` aceitando `username` (`sub`) e JSON `claims` (`email`), e `AD-11` (L113) exige `(sub, email)` únicos por cenário e retry. |
| **`[M-2]`** Tag flutuante `nginx:stable-alpine` | **Resolvido** | `## Stack` (L145), `AD-9` (L101), Diagrama 2 (L154) e `Envelope Operacional` (L174) pinam `nginx:1.30-alpine`; `postgres:16-alpine` permanece alinhado a `AbstractIntegrationTest.java` (L39). |
| **`[L-1]`** Breakpoint mobile `< 768px` vs `--breakpoint-md: 769px` em `index.css` | **Resolvido** | `AD-10` (L107) e Diagrama 2 (L153) reconhecem `769px` em `index.css` e exigem validação com viewports inequívocos (`>= 1024px` vs `<= 430px`). |
| **`[L-2]`** Playwright `1.65.2` requer Node `24 LTS` (drop do Node 20) | **Resolvido** | `## Stack` (L143), `AD-10` (L107) e `Deferred` Épico 11 (L207) padronizam `Node.js 24 LTS`. |

---

## Novos Achados / Lacunas Residuais

### Critical

Nenhum.

### High

Nenhum.

### Medium

#### M-1 — Mecanismo de simulação de falha OAuth2 (`access_denied`) atribuído ao `mock-oauth2-server` sem fixar contrato entre Story 9.1 e Story 9.2
- **Checklist:** #1 (evitar divergência entre unidades abaixo: `Story 9.1` ↔ `Story 9.2` / `bmad-testarch-test-design`) e #4 (aderência às capacidades reais da tecnologia nomeada).
- **Onde:** `AD-8` (L95) e `Deferred` item 1 (L203).
- **Evidência e problema:**
  - `AD-8` (L95) descreve: *"apontando para o serviço `mock-oidc` (`mock-oauth2-server` com `interactiveLogin: true` aceitando `username` para `sub` e JSON `claims` para `email`, além de simulação de falha OAuth2 como `access_denied`)"*.
  - No `navikt/mock-oauth2-server` (`7.0.2`), a página HTML padrão de `interactiveLogin: true` aceita `username` e `claims` e envia um login bem-sucedido; ela **não** possui um botão nativo de "Cancelar / Negar (`access_denied`)" que redirecione com `error=access_denied` para o `redirect_uri` (e páginas customizadas via `loginPagePath` apenas postam `username`/`claims` para `/authorize`, exigindo link/script próprio na página ou interceptação/redirecionamento no próprio teste Playwright usando o `state` real da sessão OAuth2).
  - Como `Story 9.1` configura o `mock-oidc` no Compose e `Story 9.2` implementa os cenários E2E de falha de login (`Login.tsx` L18 → `/login?error=true`), deixar essa frase como se fosse recurso nativo do formulário padrão pode levar a Story 9.1 a subir o `mock-oidc` padrão enquanto a Story 9.2 (ou o `bmad-testarch-test-design`) espera um botão de negação no formulário HTML — ou vice-versa.
- **Correção recomendada:** Esclarecer em `AD-8` (ou em `Deferred` item 1 para `bmad-testarch-test-design` / `Story 9.1`) se a falha `access_denied` é acionada via página/botão customizado (`loginPagePath` montado em `aureus-e2e/`) **ou** diretamente pela fixture/cenário Playwright interceptando o redirect `/authorize` e devolvendo `?error=access_denied&state=...` ao `/login/oauth2/code/google` real.

---

### Low

#### L-1 — Contexto de build Docker e localização do `.dockerignore` no build multi-stage do Nginx E2E (`AD-10`)
- **Checklist:** #5 / #7 (precisão do envelope operacional).
- **Onde:** `AD-10` (L107) e `Árvore Mínima na Raiz` (L184).
- **Detalhe:** `C-3` fixa explicitamente `context: ./aureus-backend-api` e `aureus-backend-api/.dockerignore`. Já `AD-10` exige que o container Nginx E2E (cujo `Dockerfile` fica em `aureus-e2e/`) compile `aureus-frontend-web/` com `.dockerignore` excluindo `node_modules` e `dist`, sem explicitar o `context` do Compose: se o Dockerfile estiver em `aureus-e2e/` e `context` for `./aureus-e2e`, ele não enxerga `../aureus-frontend-web/`; se usar `context: .` na raiz, um `.dockerignore` colocado dentro de `aureus-frontend-web/` é ignorado (sendo necessário `.dockerignore` na raiz ou `<Dockerfile>.dockerignore` no BuildKit para também não vazar `aureus-backend-api/.env` e `target/`), salvo uso explícito de `additional_contexts` no Compose. Vale mencionar a escolha em 1 frase na Story 9.1 ou em `AD-10`.

#### L-2 — Pequenas omissões de rótulos nos dois diagramas Mermaid (`AD-1`, `AD-8`, `AD-9`)
- **Checklist:** #8 (consistência estrita entre diagramas Mermaid e regras).
- **Onde:** Diagrama 1 (L46) e Diagrama 2 (L160).
- **Detalhe:**
  - No Diagrama 2 (`Topologia de Execução E2E`, L160), a aresta `PW -->|SPA, /api/v1/** e /login/oauth2/code/**| GW` lista `/api/v1/**` em vez de `/api/**`, omitindo a rota inicial do fluxo de login `GET /api/oauth2/authorization/google` (`Login.tsx` L27; `ApiPaths.java` L29–31), que também trafega pelo gateway `GW` (`AD-1` e `AD-9` corretamente usam `/api/**`).
  - No Diagrama 1 (L46), a aresta `BE -.->|OIDC runtime env vars: discovery, token, JWKS| OIDC` omite `userinfo`, presente no Diagrama 2 (L165) e obrigatório em `AD-8` (`USER_INFO_URI`) para evitar chamada à URL padrão do Google.

#### L-3 — Higiene final do `.memlog.md` ao promover o spine para `status: final`
- **Checklist:** #5 (rastreabilidade entre memlog e spine).
- **Onde:** `.memlog.md` (L8–16, L30) e `ARCHITECTURE-SPINE.md` (`status: draft`, L8).
- **Detalhe:** `.memlog.md` permanece íntegro como log append-only e já incorporou `C-3`, `AD-8`–`AD-11` e `--type version`. Apenas lembrar no fechamento (`Finalize` passo 7 de `bmad-architecture`) de registrar a eventual clarificação de `M-1`, alterar `ARCHITECTURE-SPINE.md` para `status: final` e registrar o novo `--type event --text "spine finalized"` (e, opcionalmente, um `--type decision` resumindo as ratificações brownfield de `AD-1`..`AD-3`, `AD-6`..`AD-7` e `C-2` aplicadas sobre as entradas históricas de 2026-08-14).

---

## Resumo por Critério do Good-Spine Checklist

| Critério | Status | Observação |
| --- | --- | --- |
| 1. Corrige pontos reais de divergência abaixo (`Stories 9.1–9.3` / V1) | **Aprovado c/ ressalva menor** | Split-horizon OIDC (`ISSUER_URI` + healthcheck), `X-Forwarded-Port`, origem única `localhost:<E2E_PORT>`, `dist/` autocontido, isolamento por cenário+retry e bootstrap `XSRF-TOKEN` fechados; apenas o contrato de `access_denied` entre Story 9.1 e 9.2 merece clarificação (`M-1`). |
| 2. Regras executáveis; `AD-1`..`AD-7` preservados e `AD-8`..`AD-11` ascendentes | **Aprovado** | `lint_spine.py`: 0 achados; numeração monotônica preservada e todas as regras de `AD-8`–`AD-11` e `C-3` são concretas e executáveis. |
| 3. `Deferred` sem risco de divergência incompatível entre unidades | **Aprovado** | `Deferred` (L203–208) restringe portas ao contrato único `http://localhost:<E2E_PORT>`, removeu opções de Mock OIDC incompatíveis com `AD-11` e mantém pontes explícitas para Épicos 10, 11 e 12. |
| 4. Tecnologias verificadas e pinadas em `## Stack` | **Aprovado** | Todas as 19 linhas conferem com `pom.xml`, `package.json`, `AbstractIntegrationTest.java` e versões vigentes (`nginx:1.30-alpine`, `mock-oauth2-server:7.0.2`, `@playwright/test 1.65.2`, `Node.js 24 LTS`, `Testcontainers 2.0.5`, `Vitest ^4.1.11`, `Oxlint ^1.75.0`, `Lombok 1.18.36`). |
| 5. Ratifica (não contradiz) a base brownfield | **Aprovado** | Queries nativas/`IdempotencyService` (`AD-3`), `ErrorBoundary`/sem retry em `POST` (`AD-6`), `JSESSIONID`/`CsrfCookieFilter` (`AD-7`), substituição de `epics.md` L857 (`AD-8`) e breakpoint `769px` de `index.css` (`AD-10`) ratificados fielmente. |
| 6. Cobre escopo `FR1–FR60`, `NFR1–NFR4` e Épico 9 | **Aprovado** | Todos os IDs `FR1–FR60` (com `FR41` substituído por `FR59–FR60`) e `NFR1–NFR4` mapeados sem lacunas nas linhas corretas, e `FR61–FR64` cobertos em `Deferred`. |
| 7. Todas as dimensões da altitude cobertas (envelope operacional) | **Aprovado** | Dev local, testes rápidos + Testcontainers, E2E Compose autocontido e produção (Épico 12) cobertos; apenas polimento menor no `context`/`.dockerignore` do build multi-stage Nginx (`L-1`). |
| 8. Mermaid limpos, sem comentários de template e sem bloat | **Aprovado c/ ressalva menor** | Zero comentários de template, prosa enxuta e ambos os diagramas sintaticamente válidos e alinhados ao split-horizon de `AD-9`; apenas dois rótulos de aresta omitindo `/api/oauth2/authorization/**` e `userinfo` (`L-2`). |
