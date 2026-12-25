---
title: "Roteiro de Planejamento e Execução — Épicos 8 a 13 (Fechamento da V1)"
date: "2026-11-30"
updated: "2026-12-25"
status: "ativo"
branch_base: "planning/epicos-v1-finalizacao"
---

# Roteiro de Finalização da V1 (Épicos 8 a 13)

> **Para agentes (incluindo `/bmad-help`) e para o mantenedor:** os Épicos 1 a 7 estão concluídos (`done` em `../implementation-artifacts/sprint-status.yaml`).
>
> **Regra de execução (decisão de 2026-12-07; atualizada em 2026-12-25):** **planejar 100% dos Épicos 8 a 13 e gerar o `AGENTS.md` na raiz antes de iniciar qualquer implementação**. Nenhum dos Épicos 8 a 13 (nem mesmo o Épico 8, já pronto para código) pode ser iniciado em `[BD] Build` enquanto existir qualquer passo pendente na **Fase 1 — Planejamento Completo** (todos os 6 épicos devem concluir UX/Arquitetura/Testes/CI aplicáveis, `SPEC.md` + `stories.yaml` e registro em `sprint-status.yaml`, encerrando a fase com `[PC] Project Context` para gerar `AGENTS.md`).

## Como retomar sem lembrar de cabeça

1. Abra este arquivo e localize a **primeira caixa `[ ]` desmarcada** na **Fase 1 — Planejamento Completo** (só avance para a **Fase 2 — Implementação** quando toda a Fase 1 estiver `[x]`).
2. Abra uma **nova janela de contexto** e chame a skill indicada na linha.
3. Ao concluir o passo, marque `[x]` aqui e atualize a observação se alguma decisão mudar.
4. Respeite o fluxo de branches do [`CONTRIBUTING.md`](../../CONTRIBUTING.md): planejamento/spec em `planning/...`; código em `feature/...` aberta a partir da `main`.

---

## Fase 1 — Planejamento Completo (`8 → 9 → 10 → 11 → 12 → 13 → AGENTS.md`)

*Regra obrigatória: concluir todas as caixas desta fase (os 6 épicos e a geração do `AGENTS.md` na raiz) antes de iniciar qualquer implementação da Fase 2.*

### Bloco 1 — Épico 8: Responsividade Mobile Completa e Loading Skeletons

*Escopo puramente de interface em `aureus-frontend-web/` (sem mudanças de API ou banco; dispensa `bmad-architecture` e `bmad-prd`). Planejamento concluído; aguarda fechamento da Fase 1 dos Épicos 9 a 13 para liberar implementação na Fase 2.*

- [x] **1. Atualizar UX Mobile e Skeletons** — `[CU] Create UX` (`bmad-ux` ou Sally via `bmad-agent-ux-designer`) em modo atualização sobre [`DESIGN.md`](./ux-designs/ux-aureus-product-2026-08-14/DESIGN.md) e [`EXPERIENCE.md`](./ux-designs/ux-aureus-product-2026-08-14/EXPERIENCE.md): consolidação mobile 1 mês/vez só por botões (Resumo Geral no topo e Despesas por Categoria unificado R$ + %), cards das 6 telas de CRUD com observações expansíveis e `ActionMenu`, criação por botão no cabeçalho (sem FAB), modais/pickers com `viewport-fit=cover`/`100dvh`/`safe-area-inset-bottom`, contraste WCAG AA, tabela semântica somente leitura na matriz 24m e skeletons estruturais (`UX-DR15`). *(Concluído e validado em 2026-12-01.)*
- [x] **2. Fechar Spec e quebrar histórias do Épico 8** — `[SPC] Spec` (`bmad-spec`, passando [`epics.md`](./epics.md) e os docs de UX atualizados) para gerar `_bmad-output/specs/spec-epico-8/SPEC.md` e `stories.yaml` via `"break this into stories"`. *(Concluído em 2026-12-02: `SPEC.md`, `.memlog.md` e `stories.yaml` gerados em `../specs/spec-epico-8/` com companions `DESIGN.md`/`EXPERIENCE.md` e alinhamentos aplicados em `epics.md`.)*
- [x] **3. Registrar Épico 8 no tracking** — `[SP] Sprint Planning` (`bmad-sprint-planning`, comando `"run sprint planning"`): validar prontidão do Épico 8 e adicionar suas histórias ao `sprint-status.yaml`. *(Concluído em 2026-12-02: prontidão validada (`PASS`) sobre `SPEC.md`, `stories.yaml`, `DESIGN.md` e `EXPERIENCE.md`; `epic-8`, histórias `8-1` a `8-4` e `epic-8-retrospective` registrados em `sprint-status.yaml`.)*

---

### Bloco 2 — Épico 9: Testes E2E com Playwright (Desktop e Mobile)

*A implementação (Fase 2) depende do Épico 8 implementado para validar viewport desktop e mobile (`< 768px`, zero scroll horizontal); o planejamento completo ocorre aqui na Fase 1.*

- [x] **1. Fechar Arquitetura do ambiente E2E** — `[CA] Architecture` (`bmad-architecture` ou Winston via `bmad-agent-architect`): registrar no [`ARCHITECTURE-SPINE.md`](./architecture/architecture-projeto-aureus-docs-2026-08-14/ARCHITECTURE-SPINE.md) o `docker-compose.e2e.yml` e o Mock OIDC desacoplado da imagem de produção. *(Concluído em 2026-12-03: `ARCHITECTURE-SPINE.md` e `.memlog.md` atualizados e validados via Reviewer Gate com `C-3` e `AD-8`–`AD-11` — imagem única compartilhada `aureus-backend-api/Dockerfile`, Mock OIDC externo via env vars + `loginPagePath`, gateway `nginx:1.30-alpine` em mesma origem, `aureus-e2e/` isolado no host/runner e isolamento multi-tenant por cenário/retry.)*
- [x] **2. Desenhar estratégia e matriz E2E** — `[TD] Test Design` (`bmad-testarch-test-design` ou Murat via `bmad-tea`): definir isolamento determinístico por usuário/tenant, cenários Desktop e Mobile e estrutura Playwright (complementável com `[TF]` `bmad-testarch-framework`). *(Concluído e aprovado em 2026-12-08 em [`test-design-epic-9.md`](../test-artifacts/test-design-epic-9.md): 24 cenários sem duplicar Camadas 1–3; portas padrão `18088`/`18089` com modo local limpo e modo persistente; PR Gate em `feature/*`/`hotfix/*` com `P0`+`P1`+`9.2-PERF-001`, `Desktop Chromium 1280x800` e `Mobile WebKit 390x844` para cobertura iOS, pulando `planning/*`/docs-only; suíte multi-resolução completa reservada para execução local; exceção `tenantAuth` sem `storageState` e tetos rígidos só após medição.)*
- [x] **3. Fechar Spec e histórias do Épico 9** — `[SPC] Spec` (`bmad-spec`) → `_bmad-output/specs/spec-epico-9/` (`SPEC.md` + `stories.yaml`), incorporando `C-3` (`aureus-backend-api/Dockerfile`), `AD-8`–`AD-11` e critério explícito de atualização da documentação de decisões em `aureus-docs/`. *(Concluído em 2026-12-08: `SPEC.md`, `.memlog.md` e `stories.yaml` com histórias `9-1` a `9-4` gerados em `../specs/spec-epico-9/`; `epics.md` e `test-design-epic-9.md` alinhados ao corte final e ao aceite técnico.)*
- [x] **4. Registrar Épico 9 no tracking** — `[SP] Sprint Planning` (`bmad-sprint-planning`, `"run sprint planning"`). *(Concluído em 2026-12-08: prontidão validada (`PASS`) sobre `SPEC.md`, `stories.yaml`, `ARCHITECTURE-SPINE.md`, `test-design-epic-9.md` e `epics.md`; `epic-9`, histórias `9-1` a `9-4` e `epic-9-retrospective` registrados em `sprint-status.yaml`.)*

---

### Bloco 3 — Épico 10: Simulador Interativo Sem Login no App (`aureus.guilhermepagio.dev/demonstracao/*`)

*Acesso estritamente sem login (se o usuário já estiver autenticado, redireciona para `/`). Executa após os Épicos 8 e 9 para herdar o layout mobile, skeletons e rede E2E prontos, e antes da Landing Page e Produção para que o botão `"Testar sem login"` da landing aponte para `/demonstracao` ativo desde o primeiro dia.*

- [x] **1. Definir UX do Modo Demonstração no App** — `[CU] Create UX` (`bmad-ux` ou Sally via `bmad-agent-ux-designer`) em modo atualização sobre [`DESIGN.md`](./ux-designs/ux-aureus-product-2026-08-14/DESIGN.md) e [`EXPERIENCE.md`](./ux-designs/ux-aureus-product-2026-08-14/EXPERIENCE.md): botão `"Testar sem login"` no `/login` junto ao Google, rotas `/demonstracao/consolidacao`, `/demonstracao/despesas-variaveis`, `/demonstracao/despesas-fixas`, `/demonstracao/receitas-variaveis`, `/demonstracao/receitas-fixas`, `/demonstracao/contas`, `/demonstracao/categorias`, redirecionamento para `/` se autenticado, banner discreto de demonstração com `"Restaurar exemplo"` e `"Entrar com Google"`, cenário inicial e comportamento ao `F5`. *(Concluído e selado em `status: final` em 2026-12-15 em [`DESIGN.md`](./ux-designs/ux-aureus-product-2026-08-14/DESIGN.md) e [`EXPERIENCE.md`](./ux-designs/ux-aureus-product-2026-08-14/EXPERIENCE.md): entrada `"Testar sem login"` em `/login` e `/demonstracao` → `/demonstracao/consolidacao`, exclusividade para não autenticados, cobertura espelhada das 7 rotas + fallback `404` sem duplicar UI, `DemoBanner` plano em âmbar no extremo topo com `DemoRestoreModal` + `Toast` na base, menu do avatar de visitante com `"Entrar com Google"` e `"Voltar ao login"` descartando estado efêmero/`selectedMonth`, cenário inicial `M0` alinhado à Landing Page, `mockups/` históricos registrados como referência base e aprovação no Reviewer Gate nas 4 lentes — rubrica e acessibilidade WCAG 2.2 AA revalidadas, estrutura e prosa.)*
- [x] **2. Fechar Arquitetura do Simulador `/demonstracao/*`** — `[CA] Architecture` (`bmad-architecture` ou Winston via `bmad-agent-architect`): estratégia anti-duplicação de rotas/componentes entre `/` e `/demonstracao/*`, isolamento estrito de sessão/transporte na mesma origem `.dev` (sem vazar `AUREUS_SESSION` nem chamar `/api`), motor em memória efêmera (sem web storage, `AD-5` preservado) e casos dourados de paridade matemática com `aureus-backend-api`. *(Concluído e selado em `status: final` em 2026-12-20 em [`ARCHITECTURE-SPINE.md`](./architecture/architecture-projeto-aureus-docs-2026-08-14/ARCHITECTURE-SPINE.md) e `.memlog.md` após Reviewer Gate em 2 rodadas — 0 achados críticos/altos/médios — com `AD-17`–`AD-21` e sincronização de `epics.md`, ajustado em 2026-12-25 para paridade literal de `ON DELETE RESTRICT` com `GlobalExceptionHandler`: rotas espelhadas sem duplicação via `AppModeContext` + `<Outlet />`, `DataClient` via Context + `QueryClient` isolado sem `fetch`/`Idempotency-Key`/`401` e descarte completo com `monthStore.reset()` ao sair sem `F5`, motor normalizado em centavos inteiros + `BigInt HALF_UP` + `DemoRestoreModal` via `resetQueries()` sem web storage/cookies e `ON DELETE RESTRICT` nas 4 coleções retornando a mesma mensagem `400` do backend mantendo backend intocado, carga inicial relativa a `M0` + 5 golden cases `GC-1`–`GC-5`, Vitest com spies `Storage.prototype`/Oxlint e smoke Playwright cirúrgico em `aureus-e2e/` preservando `AD-8`–`AD-11`.)*
- [x] **3. Fechar Spec e histórias do Épico 10** — `[SPC] Spec` (`bmad-spec`) → `_bmad-output/specs/spec-epico-10/` (`SPEC.md` + `stories.yaml`). *(Concluído em 2026-12-21 em [`SPEC.md`](../specs/spec-epico-10/SPEC.md), [`.memlog.md`](../specs/spec-epico-10/.memlog.md), [`stories.yaml`](../specs/spec-epico-10/stories.yaml) e companions [`demo-seed-catalog.md`](../specs/spec-epico-10/demo-seed-catalog.md) e [`verification-matrix.md`](../specs/spec-epico-10/verification-matrix.md), alinhado em 2026-12-25: 6 capacidades `CAP-1`–`CAP-6` herdando `AD-5`–`AD-11`, `AD-17`–`AD-21`, `DESIGN.md` e `EXPERIENCE.md`; fechamento dos itens `Deferred` com composição numérica literal de `createDemoSeed(M0)` (`saldoHistoricoPreGrade = +4.620,20`, salto `+480,00` de `M+3` para `M+4`, observação de `257` chars e `"Reserva"` livre), bloqueio `400` de `ON DELETE RESTRICT` nas 4 coleções espelhando a mensagem literal do `GlobalExceptionHandler` mantendo backend intocado, 5 *golden cases* `GC-1`–`GC-5`, spies Vitest + overrides Oxlint em `src/demo/**` e 3 cenários Playwright cirúrgicos em `aureus-e2e/tests/demo/`; quebra em 2 histórias `10-1` e `10-2` alinhadas a [`epics.md`](./epics.md).)*
- [x] **4. Registrar Épico 10 no tracking** — `[SP] Sprint Planning` (`bmad-sprint-planning`, `"run sprint planning"`). *(Concluído em 2026-12-21 e consolidado em 2026-12-25: prontidão validada (`PASS`) sobre `SPEC.md`, `stories.yaml`, `demo-seed-catalog.md`, `verification-matrix.md`, `ARCHITECTURE-SPINE.md` (`AD-5`–`AD-11`, `AD-17`–`AD-21`), `DESIGN.md`, `EXPERIENCE.md` e `epics.md`; `epic-10`, histórias `10-1` e `10-2` e `epic-10-retrospective` registrados em `sprint-status.yaml`, nota da regra de execução atualizada para Épicos 8 a 13 / 6, títulos `8.1`, `8.3` e `9.1`–`9.3` alinhados em `epics.md` e `ON DELETE RESTRICT` da demonstração alinhado à mensagem real do backend.)*

---

### Bloco 4 — Épico 11: Landing Page (`aureus.guilhermepagio.com` → `.com.br`)

- [x] **1. Ajustar UX da Landing Page ao pivô aprovado** — `[CU] Create UX` (`bmad-ux` ou Sally via `bmad-agent-ux-designer`) em modo atualização sobre [`DESIGN.md`](./ux-designs/ux-aureus-landing-2026-12-08/DESIGN.md) e [`EXPERIENCE.md`](./ux-designs/ux-aureus-landing-2026-12-08/EXPERIENCE.md): página única rolável `/` com cabeçalho `sticky` enxuto, catálogo fechado de 4 seções (`#visao-geral`, `#parcelamento`, `#categorias` + `ClosingConversionBanner` e `#engenharia`), indicador scroll-spy `SectionIndex` (trilho lateral fixo no desktop / faixa `sticky` compacta no mobile), degradação estática (`data-stage="static"`), SEO/OG estático, normalização de URLs legadas e CTAs externos para `https://aureus.guilhermepagio.dev`, `https://aureus.guilhermepagio.dev/demonstracao`, GitHub e LinkedIn. *(Concluído e selado em `status: final` em 2026-12-14 com [`DESIGN.md`](./ux-designs/ux-aureus-landing-2026-12-08/DESIGN.md), [`EXPERIENCE.md`](./ux-designs/ux-aureus-landing-2026-12-08/EXPERIENCE.md), wireframe e mockups HTML atualizados e aprovados no Reviewer Gate pelas 4 lentes — rubrica, acessibilidade WCAG 2.2 AA revalidada, estrutura e prosa.)*
- [x] **2. Registrar pacote estático e redirecionamento na Arquitetura** — `[CA] Architecture` (`bmad-architecture` ou Winston via `bmad-agent-architect`): pacote autônomo `aureus-landing-page/`, página única com índice lateral scroll-spy e coreografia 3D, SEO/Open Graph, redirect `308` `.com` → `.com.br`, inclusão em `run-unit-tests.sh` com flags `--skip-*` e versionamento independente. *(Concluído e validado em 2026-12-13/14 em [`ARCHITECTURE-SPINE.md`](./architecture/architecture-projeto-aureus-docs-2026-08-14/ARCHITECTURE-SPINE.md) com `AD-12`–`AD-16` após Reviewer Gate e alinhamento com o Épico 10.)*
- [x] **3. Fechar Spec e histórias do Épico 11** — `[SPC] Spec` (`bmad-spec`) → `_bmad-output/specs/spec-epico-11/` (`SPEC.md` + `stories.yaml`). *(Concluído em 2026-12-25 em [`SPEC.md`](../specs/spec-epico-11/SPEC.md), [`.memlog.md`](../specs/spec-epico-11/.memlog.md), [`stories.yaml`](../specs/spec-epico-11/stories.yaml) e companions [`choreography-and-og-assets.md`](../specs/spec-epico-11/choreography-and-og-assets.md) e [`verification-matrix.md`](../specs/spec-epico-11/verification-matrix.md): 6 capacidades `CAP-1`–`CAP-6` herdando `AD-10`, `AD-12`–`AD-16`, `DESIGN.md` e `EXPERIENCE.md`; fechamento dos itens `Deferred` com marcos/curvas `--p` das 3 cenas 3D e degradação estática, diretrizes de composição de `og-image.png` (`1200×630` sem jargão) + ativos `public/`, manutenção de SEO/OG estáticos em `index.html` sem SSG na V1, 7 suítes Vitest + Testing Library incluindo `vercel.json` via `@vercel/routing-utils` (tolerando futura chave `headers` da Story 13.3) e prova anti-acoplamento + `.oxlintrc.json`, contrato de atualização de `aureus-scripts/run-unit-tests.sh` com `--skip-backend`/`--skip-frontend`/`--skip-landing` e sincronização obrigatória de `aureus-docs/por-que-o-projeto-e-assim.md` e `aureus-docs/architecture/testing.md` na Story `11.2`; quebra em 2 histórias `11-1` e `11-2` com títulos idênticos aos de [`epics.md`](./epics.md).)*
- [x] **4. Registrar Épico 11 no tracking** — `[SP] Sprint Planning` (`bmad-sprint-planning`, `"run sprint planning"`). *(Concluído em 2026-12-25: prontidão validada (`PASS`) sobre `SPEC.md`, `stories.yaml`, `choreography-and-og-assets.md`, `verification-matrix.md`, `ARCHITECTURE-SPINE.md` (`AD-10`, `AD-12`–`AD-16` e `Deferred`), `DESIGN.md`, `EXPERIENCE.md` e `epics.md`; `epic-11`, histórias `11-1` e `11-2` e `epic-11-retrospective` registrados em `sprint-status.yaml`, preservando integralmente o restante do arquivo e a nota de bloqueio da Fase 1, com nota de prontidão sincronizada em `epics.md`.)*

---

### Bloco 5 — Épico 12: CI Quality Gates em Pull Requests (GitHub Actions)

- [ ] **1. Definir pipeline de CI e proteções de branch** — `[CI] CI Setup` (`bmad-testarch-ci` / Murat `bmad-tea`) e/ou `[CA] Architecture` (`bmad-architecture` / Winston): jobs paralelos (`paths-filter` sem deadlock na `main`, `AD-15`), Node 24 LTS (`AD-10`), exceção `!.github/workflows/**` no `.gitignore`, cache Maven/npm, Testcontainers, Playwright em `docker-compose.e2e.yml`, validação da `aureus-landing-page/`, extensão de `aureus-scripts/run-security-audit.sh` cobrindo backend + app web + landing com propagação confiável de falha no CI, e checks obrigatórios na `main`.
- [ ] **2. Fechar Spec e histórias do Épico 12** — `[SPC] Spec` (`bmad-spec`) → `_bmad-output/specs/spec-epico-12/` (`SPEC.md` + `stories.yaml`).
- [ ] **3. Registrar Épico 12 no tracking** — `[SP] Sprint Planning` (`bmad-sprint-planning`, `"run sprint planning"`).

---

### Bloco 6 — Épico 13: CD & Produção (Hostinger KVM1 + Vercel)

- [ ] **1. Fechar Arquitetura de produção e roteamento OAuth2/Cookies** — `[CA] Architecture` (`bmad-architecture` ou Winston via `bmad-agent-architect`): reutilizar o `aureus-backend-api/Dockerfile` multi-stage definido no Épico 9 (`C-3` + `<finalName>app</finalName>` da `AD-16`), fechar `docker-compose.prod.yml` com limites de memória na KVM1 (`JAVA_TOOL_OPTIONS`), `FORWARD_HEADERS_STRATEGY=native`, proxy TLS (preservando `aureus.guilhermepagio.dev` e origem Vercel sem replicar `$http_host`), rewrite Vercel → KVM1 cobrindo `/api/*` e `/login/oauth2/code/*` para cookies `HttpOnly`/`Secure`/`SameSite=Lax`, projeto Vercel isolado de `aureus-landing-page/` (`AD-15`: `headers`, verificação `curl -I` em `/` e subpath+query) e gestão de segredos.
- [ ] **2. Fechar Spec e histórias do Épico 13** — `[SPC] Spec` (`bmad-spec`) → `_bmad-output/specs/spec-epico-13/` (`SPEC.md` + `stories.yaml`).
- [ ] **3. Registrar Épico 13 no tracking** — `[SP] Sprint Planning` (`bmad-sprint-planning`, `"run sprint planning"`).

---

### Fechamento da Fase 1 — Contexto do Repositório para Agentes

- [ ] **Gerar `AGENTS.md` na raiz do repositório** — `[PC] Project Context` (`bmad-project-context`): consolidar comandos de build/teste/lint, estrutura dos pacotes `aureus-*` e convenções do monorepo antes de iniciar a Fase 2, para que todas as sessões de implementação dos Épicos 8 a 13 partam do mesmo contexto. *(Passo incluído no fechamento da Fase 1 por decisão de 2026-12-25.)*

---

## Fase 2 — Implementação (`8 → 9 → 10 → 11 → 12 → 13`)

> **Gate obrigatório (decisão de 2026-12-07; atualizada em 2026-12-25):** **nenhum épico abaixo pode ser iniciado** enquanto houver qualquer passo `[ ]` em aberto na **Fase 1**. Todos os Épicos 8 a 13 devem estar 100% planejados, especificados em `_bmad-output/specs/` e registrados no `sprint-status.yaml`, com `AGENTS.md` gerado na raiz, antes de abrir a primeira branch `feature/epico-*` a partir da `main`.

- [ ] **Épico 8 (Bloco 1, passo 4)** — `[BD] Build` (`bmad-build` ou Amelia via `bmad-agent-dev`, em branch `feature/epico-8` criada da `main`): Stories 8.1 a 8.4.
- [ ] **Épico 9 (Bloco 2, passo 5)** — `[BD] Build` (`bmad-build` em branch `feature/epico-9` criada da `main`): Stories 9.1 a 9.4 (**9.4 em sessão dedicada no fechamento** para atualização obrigatória de [`testing.md`](../../aureus-docs/architecture/testing.md) e [`por-que-o-projeto-e-assim.md`](../../aureus-docs/por-que-o-projeto-e-assim.md) registrando os motivos das decisões de testes e arquitetura E2E após validar 9.1–9.3).
- [ ] **Épico 10 (Bloco 3, passo 5)** — `[BD] Build` (`bmad-build` em branch `feature/epico-10` criada da `main`): Modo Demonstração `/demonstracao/*` sem login no app (`aureus-frontend-web/`).
- [ ] **Épico 11 (Bloco 4, passo 5)** — `[BD] Build` (`bmad-build` em branch `feature/epico-11` criada da `main`): Landing Page estática (`aureus-landing-page/`), `vercel.json` e atualização de `aureus-scripts/run-unit-tests.sh` (`--skip-*`).
- [ ] **Épico 12 (Bloco 5, passo 4)** — `[BD] Build` (`bmad-build` em branch `feature/epico-12` criada da `main`): Stories 12.1 e 12.2 (CI Quality Gates + Branch Protection).
- [ ] **Épico 13 (Bloco 6, passo 4)** — `[BD] Build` (`bmad-build` em branch `feature/epico-13` criada da `main`): Stories 13.1 a 13.3 e validação de saúde em `/actuator/health` e redirects `.com` → `.com.br`.
