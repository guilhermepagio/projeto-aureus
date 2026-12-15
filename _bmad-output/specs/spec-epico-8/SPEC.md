---
id: SPEC-epico-8
companions:
  - ../../planning-artifacts/ux-designs/ux-aureus-product-2026-08-14/DESIGN.md
  - ../../planning-artifacts/ux-designs/ux-aureus-product-2026-08-14/EXPERIENCE.md
sources:
  - ../../planning-artifacts/roteiro-epicos-v1-finalizacao.md
  - ../../planning-artifacts/epics.md
---

> **Contrato canônico.** Este SPEC e os arquivos em `companions:` formam o contrato completo de produto e UX para implementação, testes e validação do Épico 8. As fontes em `sources:` registram a rastreabilidade de planejamento. Derivado das decisões em `.memlog.md`.

# Épico 8 — Responsividade Mobile Completa e Loading Skeletons

## Why

Tornar toda a V1 do Aureus funcional, legível, acessível (meta WCAG 2.2 AA) e ergonômica em celulares (`< 768px`) com zero rolagem horizontal, preservando intactos os fluxos e a matriz analítica de 24 meses em tablets e desktops (`>= 768px`). O código atual em `aureus-frontend-web/` ainda usa breakpoint em `769px`, não declara `viewport-fit=cover` nem área segura inferior no iOS, expõe tabelas largas e grade horizontal no celular, carece de adaptação mobile e isolamento completo de foco/teclado em modais, pickers e menus, apresenta lacunas de contraste/tokens e exibe textos `"Carregando..."` sem esqueletos estruturais (`UX-DR15`), bloqueando o fechamento da experiência V1 e a validação E2E multi-viewport (Épico 9).

## Capabilities

- **CAP-1 — Tema WCAG 2.2 AA, viewport e shell responsivo (`FR55`, `UX-DR18`)**
  - **intent:** Alinhar tokens globais, documento HTML, shell autenticado (`App`, `Header`, `Navigation`, `RequiresDependencies`), tela `/login`, fallback `404` e `Toast` aos contratos de `DESIGN.md` e `EXPERIENCE.md` em `< 768px` e `>= 768px`.
  - **success:** Em `< 768px` (ex.: `360x800` e `390x844`) e `>= 768px`, `document.documentElement.scrollWidth <= window.innerWidth`; `index.html` inclui `viewport-fit=cover`; o breakpoint `md` opera em `768px`; cores, bordas e redução de movimento (`prefers-reduced-motion`) seguem `DESIGN.md` e `EXPERIENCE.md`; shell e login respeitam `100dvh` e área segura inferior; `Header` e `Navigation` atendem navegação por teclado/foco sem overflow; o `<Toaster>` global em `App.tsx` combina duração estendida (`6000ms`) com botão explícito de fechamento acessível em toasts de erro sem alterar chamadas dos hooks; e a suíte Vitest valida os contratos atualizados.

- **CAP-2 — Modais, Bottom Sheets, Pickers, ActionMenu e Toolbars acessíveis (`FR55`, `UX-DR18`)**
  - **intent:** Adaptar `Modal`, `DeleteConfirmModal`, `DatePicker`, `MonthPicker`, `ActionMenu`, formulários de cadastro/movimentação e cabeçalhos/toolbars das 6 páginas CRUD para uso tátil e por teclado em ambos os viewports sem invadir a `Bottom Navigation`.
  - **success:** Em `< 768px`, formulários e exclusões operam como bottom sheet acima da área segura com inputs no padrão mobile (`EXPERIENCE.md` / `DESIGN.md`), empilhamento de pares largos em 1 coluna, criação exclusiva por botão no cabeçalho (sem FAB), alvos táteis conforme `DESIGN.md`, `ActionMenu` ancorado na viewport com inversão acima do rodapé, `DatePicker`/`MonthPicker` em diálogo/sheet compacto com botão `"Limpar data"` irmão, trap de foco, `Escape` fechando apenas a camada superior ativa e retorno de foco ao gatilho, com verificação em Vitest.

- **CAP-3 — Visão mobile em cards para as 6 telas de CRUD (`FR56`, `UX-DR18`)**
  - **intent:** Renderizar as listagens de `Contas`, `Categorias`, `Despesas Fixas`, `Receitas Fixas`, `Despesas Variáveis` e `Receitas Variáveis` em cards verticais de 1 coluna em `< 768px`, mantendo as tabelas completas em `>= 768px`.
  - **success:** Em `< 768px`, cada tela exibe sua variante de `CRUD Mobile Card` definida em `EXPERIENCE.md` sem rolagem horizontal, sem abrir edição ao tocar no corpo do card, omitindo observações vazias e oferecendo toggle inline acessível (`"Ver mais"` / `"Ver menos"`) acima de 2 linhas; filtros (`"Ver Todos"`), `Empty State Block`, criação, edição e exclusão (incluindo erro inline em `DeleteConfirmModal`) permanecem funcionais; e `>= 768px` preserva as `CRUD Table`s sem regressão, com testes Vitest cobrindo ambos os modos.

- **CAP-4 — Consolidação mobile de 1 mês por vez via botões e tabela 24m semântica (`FR57`, `UX-DR18`)**
  - **intent:** Exibir na Consolidação em `< 768px` apenas 1 mês por vez em 4 `Data Block Card`s navegáveis exclusivamente por botões da `ConsolidacaoToolbar`, mantendo em `>= 768px` a matriz completa de 24 meses com semântica nativa de `<table>` somente leitura.
  - **success:** Em `< 768px`, a grade de 24 meses é substituída pelos 4 `Data Block Card`s na ordem e regras de `EXPERIENCE.md` (`Resumo Geral`, `Receitas por Conta`, `Despesas por Conta` e bloco único `Despesas por Categoria` com `R$` e `%`), ocultando linhas zeradas do mês (com aviso discreto se vazio), com `ConsolidacaoToolbar` em 2 linhas e troca mensal apenas por `<`, `Mês Ano` (`Picker Dialog`), `>` e `"Mês Atual"`, sem nenhum listener de swipe horizontal; o bloco único mobile `Despesas por Categoria` sincroniza seu estado de colapso com ambos `categoriasVal` e `categoriasPct` do desktop (recolhido quando ambos estão recolhidos e alternando os dois em conjunto, inclusive com `"Ocultar tudo"`); e em `>= 768px`, a matriz preserva os 5 blocos com linhas zeradas, barra horizontal acoplada e semântica nativa de `<table>` (sem `role="grid"` nem `<tr role="button">`, com `<caption class="sr-only">`, `<th scope>`, `<button>` recolhível e separadores `aria-hidden`), validados em Vitest.

- **CAP-5 — Loading Skeletons estruturais (`FR58`, `UX-DR15`)**
  - **intent:** Substituir todos os placeholders `"Carregando..."` por skeletons estruturais planos alinhados ao layout real de cada rota e viewport (`< 768px` e `>= 768px`), sem expor dados privados antes da confirmação de sessão nem provocar saltos bruscos de layout.
  - **success:** Nenhuma string `"Carregando..."` permanece ativa durante carregamentos de `/login`, `App` (`ProtectedRoute`), `RequiresDependencies` (preservando o shell visível), Consolidação (preservando toolbar real, cabeçalho 24m no desktop, skeleton independente em `BlocoCategorias` e 4 cards no mobile) e nas 6 páginas CRUD (preservando cabeçalho real com linhas no desktop e cards no mobile conforme `EXPERIENCE.md`); os skeletons seguem os tokens planos e sem shimmer de `DESIGN.md`, respeitam `prefers-reduced-motion`, usam um único `role="status"` acessível por região e passam na suíte Vitest atualizada.

## Constraints

- Escopo estrito em `aureus-frontend-web/`: proibida qualquer alteração em `aureus-backend-api/`, contratos REST `/api/v1`, migrações Flyway ou banco de dados.
- `DESIGN.md` e `EXPERIENCE.md` (`status: final`, `2026-12-01`) prevalecem sobre quaisquer itens anteriores ou divergentes em `epics.md` ou `mockups/` — incluindo semântica nativa de `<table>` somente leitura na matriz 24m em vez de `role="grid"` (`UX-DR17`), botão de criação no cabeçalho no lugar do FAB (`UX-DR6`), metas WCAG 2.2 AA, `viewport-fit=cover`, breakpoint `md = 768px` e tokens atualizados (`{rounded.lg}` e `{rounded.full}` no lugar de `--radius-pill`).
- Proibido implementar swipe horizontal na Consolidação mobile (`UX-DR14` revogado); navegação mensal é estritamente por botões.
- Preservar integralmente regras financeiras de cálculo, sincronização de `selectedMonth`, filtro `"Ver Todos"`, limpeza de sessão em `401`/logout e ciclo de `Idempotency-Key`.
- Proibidos shimmer gradiente, contadores numéricos animados, formulários inline nas listagens e drawers laterais no lugar de modal/bottom sheet.
- Esta entrega gera apenas especificação (sem alterar `sprint-status.yaml` nem implementar código nesta etapa).

## Non-goals

- Mudanças de API, backend Java ou schema de banco de dados.
- Testes E2E com Playwright e ambiente Docker/Mock OIDC (Épico 9).
- Simulador sem login `/demonstracao/*` (Épico 10), landing page estática (Épico 11) e pipelines de CI/CD (Épicos 12–13).
- Dark mode e internacionalização (`i18n`); idioma exclusivo Português BR.
- Alterar `sprint-status.yaml`, abrir branch `feature/epico-8` ou implementar código agora.

## Success signal

- Em `< 768px` (`360x800` e `390x844`) e `>= 768px`, toda a aplicação em `aureus-frontend-web/` atende aos contratos de `DESIGN.md` e `EXPERIENCE.md` com `scrollWidth <= innerWidth` no mobile, troca mensal exclusiva por botões na Consolidação mobile, semântica nativa de `<table>` na matriz 24m desktop, cards nos 6 CRUDs mobile, skeletons estruturais em todos os estados de carregamento e aprovação de lint, Vitest e build de produção.

## Assumptions

- **A1 (CAP-1 / CAP-3):** Sem mudanças de backend, `DeleteConfirmModal` exibe integralmente via `role="alert"` a mensagem de erro retornada pela API quando houver movimentações vinculadas, incorporando contagem apenas quando o payload/mensagem já a trouxer.
- **A2 (CAP-2 / CAP-3 / CAP-4):** A estratégia técnica de renderização entre `< 768px` e `>= 768px` evita duplicidade acessível para leitores de tela e mantém testabilidade determinística em Vitest e no futuro Playwright (Épico 9).
