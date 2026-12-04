---
title: "Roteiro de Planejamento e Execução — Épicos 8 a 12 (Fechamento da V1)"
date: "2026-11-30"
status: "ativo"
branch_base: "planning/epicos-v1-finalizacao"
---

# Roteiro de Finalização da V1 (Épicos 8 a 12)

> **Para agentes (incluindo `/bmad-help`) e para o mantenedor:** os Épicos 1 a 7 estão concluídos (`done` em `../implementation-artifacts/sprint-status.yaml`). Os **Épicos 8 a 12** em [`epics.md`](./epics.md) são apenas um **esboço inicial de escopo** — ainda **não** estão prontos para `bmad-sprint-planning` nem `bmad-build` antes de cumprir os passos de preparação marcados abaixo, um épico por vez.

## Como retomar sem lembrar de cabeça

1. Abra este arquivo e localize a **primeira caixa `[ ]` desmarcada**.
2. Abra uma **nova janela de contexto** e chame a skill indicada na linha.
3. Ao concluir o passo, marque `[x]` aqui e atualize a observação se alguma decisão mudar.
4. Respeite o fluxo de branches do [`CONTRIBUTING.md`](../../CONTRIBUTING.md): planejamento/spec em `planning/...`; código em `feature/...` aberta a partir da `main`.

> **Nota opcional transversal (`anytime`):** se quiser que todo agente de código conheça comandos e regras do monorepo ao abrir a conversa, rode `[PC] Project Context` (`bmad-project-context`) uma vez para criar o `AGENTS.md` na raiz.

---

## Ordem definida: `8 → 9 → 10 → 11 → 12`

### Bloco 1 — Épico 8: Responsividade Mobile Completa e Loading Skeletons

*Escopo puramente de interface em `aureus-frontend-web/` (sem mudanças de API ou banco; dispensa `bmad-architecture` e `bmad-prd`).*

- [x] **1. Atualizar UX Mobile e Skeletons** — `[CU] Create UX` (`bmad-ux` ou Sally via `bmad-agent-ux-designer`) em modo atualização sobre [`DESIGN.md`](./ux-designs/ux-aureus-product-2026-08-14/DESIGN.md) e [`EXPERIENCE.md`](./ux-designs/ux-aureus-product-2026-08-14/EXPERIENCE.md): consolidação mobile 1 mês/vez só por botões (Resumo Geral no topo e Despesas por Categoria unificado R$ + %), cards das 6 telas de CRUD com observações expansíveis e `ActionMenu`, criação por botão no cabeçalho (sem FAB), modais/pickers com `viewport-fit=cover`/`100dvh`/`safe-area-inset-bottom`, contraste WCAG AA, tabela semântica somente leitura na matriz 24m e skeletons estruturais (`UX-DR15`). *(Concluído e validado em 2026-12-01.)*
- [x] **2. Fechar Spec e quebrar histórias do Épico 8** — `[SPC] Spec` (`bmad-spec`, passando [`epics.md`](./epics.md) e os docs de UX atualizados) para gerar `_bmad-output/specs/spec-epico-8/SPEC.md` e `stories.yaml` via `"break this into stories"`. *(Concluído em 2026-12-02: `SPEC.md`, `.memlog.md` e `stories.yaml` gerados em `../specs/spec-epico-8/` com companions `DESIGN.md`/`EXPERIENCE.md` e alinhamentos aplicados em `epics.md`.)*
- [x] **3. Registrar Épico 8 no tracking** — `[SP] Sprint Planning` (`bmad-sprint-planning`, comando `"run sprint planning"`): validar prontidão do Épico 8 e adicionar suas histórias ao `sprint-status.yaml`. *(Concluído em 2026-12-02: prontidão validada (`PASS`) sobre `SPEC.md`, `stories.yaml`, `DESIGN.md` e `EXPERIENCE.md`; `epic-8`, histórias `8-1` a `8-4` e `epic-8-retrospective` registrados em `sprint-status.yaml`.)*
- [ ] **4. Implementar Épico 8** — `[BD] Build` (`bmad-build` ou Amelia via `bmad-agent-dev`, em branch `feature/epico-8` criada da `main`): Stories 8.1 a 8.4.

---

### Bloco 2 — Épico 9: Testes E2E com Playwright (Desktop e Mobile)

*Depende do Épico 8 concluído para validar viewport desktop e mobile (`< 768px`, zero scroll horizontal).*

- [x] **1. Fechar Arquitetura do ambiente E2E** — `[CA] Architecture` (`bmad-architecture` ou Winston via `bmad-agent-architect`): registrar no [`ARCHITECTURE-SPINE.md`](./architecture/architecture-projeto-aureus-docs-2026-08-14/ARCHITECTURE-SPINE.md) o `docker-compose.e2e.yml` e o Mock OIDC desacoplado da imagem de produção. *(Concluído em 2026-12-03: `ARCHITECTURE-SPINE.md` e `.memlog.md` atualizados e validados via Reviewer Gate com `C-3` e `AD-8`–`AD-11` — imagem única compartilhada `aureus-backend-api/Dockerfile`, Mock OIDC externo via env vars + `loginPagePath`, gateway `nginx:1.30-alpine` em mesma origem, `aureus-e2e/` isolado no host/runner e isolamento multi-tenant por cenário/retry.)*
- [ ] **2. Desenhar estratégia e matriz E2E** — `[TD] Test Design` (`bmad-testarch-test-design` ou Murat via `bmad-tea`): definir isolamento determinístico por usuário/tenant, cenários Desktop e Mobile e estrutura Playwright (complementável com `[TF]` `bmad-testarch-framework`).
- [ ] **3. Fechar Spec e histórias do Épico 9** — `[SPC] Spec` (`bmad-spec`) → `_bmad-output/specs/spec-epico-9/` (`SPEC.md` + `stories.yaml`), incorporando `C-3` (`aureus-backend-api/Dockerfile`), `AD-8`–`AD-11` e critério explícito de atualização da documentação de decisões em `aureus-docs/`.
- [ ] **4. Registrar Épico 9 no tracking** — `[SP] Sprint Planning` (`bmad-sprint-planning`, `"run sprint planning"`).
- [ ] **5. Implementar Épico 9** — `[BD] Build` (`bmad-build` em branch `feature/epico-9` criada da `main`): Stories 9.1 a 9.3, **incluindo atualização obrigatória de [`testing.md`](../../aureus-docs/architecture/testing.md) e [`por-que-o-projeto-e-assim.md`](../../aureus-docs/por-que-o-projeto-e-assim.md) registrando os motivos das decisões de testes e arquitetura E2E** (para preservar o histórico para futuras leituras).

---

### Bloco 3 — Épico 10: Landing Page Interativa (`aureus.guilhermepagio.com` → `.com.br`)

- [ ] **1. Definir UX e demonstração interativa sem login** — `[CU] Create UX` (`bmad-ux` ou Sally via `bmad-agent-ux-designer`): narrativa, simulação local de lançamento parcelado/grade 24m (desktop) e 1 mês (mobile) e CTA para `aureus.guilhermepagio.dev`.
- [ ] **2. Registrar pacote estático e redirecionamento na Arquitetura** — `[CA] Architecture` (`bmad-architecture` ou Winston via `bmad-agent-architect`): estrutura de `aureus-landing-web/`, SEO/Open Graph e redirect `.com` → `.com.br`.
- [ ] **3. Fechar Spec e histórias do Épico 10** — `[SPC] Spec` (`bmad-spec`) → `_bmad-output/specs/spec-epico-10/` (`SPEC.md` + `stories.yaml`).
- [ ] **4. Registrar Épico 10 no tracking** — `[SP] Sprint Planning` (`bmad-sprint-planning`, `"run sprint planning"`).
- [ ] **5. Implementar Épico 10** — `[BD] Build` (`bmad-build` em branch `feature/epico-10` criada da `main`): Stories 10.1 a 10.3.

---

### Bloco 4 — Épico 11: CI Quality Gates em Pull Requests (GitHub Actions)

- [ ] **1. Definir pipeline de CI e proteções de branch** — `[CI] CI Setup` (`bmad-testarch-ci` / Murat `bmad-tea`) e/ou `[CA] Architecture` (`bmad-architecture` / Winston): jobs paralelos, Node 24 LTS (`AD-10`), exceção `!.github/workflows/**` no `.gitignore`, cache Maven/npm, Testcontainers, Playwright em `docker-compose.e2e.yml`, uso de `aureus-scripts/run-security-audit.sh` com código de saída confiável no CI e checks obrigatórios na `main`.
- [ ] **2. Fechar Spec e histórias do Épico 11** — `[SPC] Spec` (`bmad-spec`) → `_bmad-output/specs/spec-epico-11/` (`SPEC.md` + `stories.yaml`).
- [ ] **3. Registrar Épico 11 no tracking** — `[SP] Sprint Planning` (`bmad-sprint-planning`, `"run sprint planning"`).
- [ ] **4. Implementar Épico 11** — `[BD] Build` (`bmad-build` em branch `feature/epico-11` criada da `main`): Stories 11.1 e 11.2.

---

### Bloco 5 — Épico 12: CD & Produção (Hostinger KVM1 + Vercel)

- [ ] **1. Fechar Arquitetura de produção e roteamento OAuth2/Cookies** — `[CA] Architecture` (`bmad-architecture` ou Winston via `bmad-agent-architect`): reutilizar o `aureus-backend-api/Dockerfile` multi-stage definido no Épico 9 (`C-3`), fechar `docker-compose.prod.yml` com limites de memória na KVM1 (`JAVA_TOOL_OPTIONS`), `FORWARD_HEADERS_STRATEGY=native`, proxy TLS (preservando `aureus.guilhermepagio.dev` e origem Vercel sem replicar `$http_host`), rewrite Vercel → KVM1 cobrindo `/api/*` e `/login/oauth2/code/*` para cookies `HttpOnly`/`Secure`/`SameSite=Lax`, e gestão de segredos.
- [ ] **2. Fechar Spec e histórias do Épico 12** — `[SPC] Spec` (`bmad-spec`) → `_bmad-output/specs/spec-epico-12/` (`SPEC.md` + `stories.yaml`).
- [ ] **3. Registrar Épico 12 no tracking** — `[SP] Sprint Planning` (`bmad-sprint-planning`, `"run sprint planning"`).
- [ ] **4. Implementar Épico 12** — `[BD] Build` (`bmad-build` em branch `feature/epico-12` criada da `main`): Stories 12.1 a 12.3 e validação de saúde em `/actuator/health`.
