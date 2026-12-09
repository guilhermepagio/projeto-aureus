# Validation Report — Aureus Landing Page (Épico 10)

- **DESIGN.md:** `_bmad-output/planning-artifacts/ux-designs/ux-aureus-landing-2026-12-08/DESIGN.md`
- **EXPERIENCE.md:** `_bmad-output/planning-artifacts/ux-designs/ux-aureus-landing-2026-12-08/EXPERIENCE.md`
- **Run at:** `2026-12-09T00:45:00-03:00`
- **Post-review status:** Todos os achados abaixo foram integralmente corrigidos e incorporados na versão `status: final` dos dois spines.

## Overall verdict

O par de spines da Landing Page (`DESIGN.md` e `EXPERIENCE.md`) estabelece um contrato coeso e diretamente implementável para o Épico 10 (`FR61`, `UX-DR19`, Stories `10.1` a `10.3`), separando a vitrine comercial 3D guiada por scroll (`Visão Geral`), o simulador sem login com reuso 1:1 dos componentes reais do Aureus sobre memória local (`Testar o Aureus`) e a vitrine técnica (`Engenharia`). Todas as referências `{path.to.token}` e caminhos em `sources:` resolvem sem órfãos, com 2 dimensões **strong** e 6 **adequate**.

A lente independente de acessibilidade (WCAG 2.2 AA), segurança de movimento 3D e ergonomia mobile registrou **0 críticos, 2 altos, 3 médios e 1 baixo**: degradação obrigatória dos palcos `sticky` 3D em janelas com altura `< 640px` (zoom de 200% e celular em paisagem), prevenção de `100dvh` duplicado ao empilhar `LandingTopBar` + `DemoModeBar` sobre `EmbeddedAureusSandbox` (com `scroll-padding-top` contra foco oculto), borda `{colors.teal-bg}` (`8,73:1`) no botão secundário escuro e semântica determinística `<nav>` + `aria-current="page"`. As lentes editoriais (`structure` e `prose`) trouxeram 6 ajustes estruturais (~205 palavras enxugadas) e 13 correções objetivas de precisão e terminologia.

## Category verdicts

- Flow coverage — adequate
- Token completeness — adequate
- Component coverage — strong
- State coverage — adequate
- Visual reference coverage — adequate
- Bloat & overspecification — adequate
- Inheritance discipline — adequate
- Shape fit — strong
- Extra reviewer: Accessibility, 3D Motion Safety & Mobile Ergonomics — Aprovado após ajustes (0 critical, 2 high, 3 medium, 1 low)
- Extra reviewer: Editorial Structure — 6 recomendações (~205 palavras enxugadas, -3,4%)
- Extra reviewer: Editorial Prose — 13 correções objetivas de precisão e terminologia

## Findings by severity (all resolved in `status: final`)

### High (2 — Accessibility & 3D Reflow)

**[Accessibility]** — Palcos `sticky` de altura fixa cortam texto e cartas 3D em zoom de 200% e modo paisagem móvel — WCAG 1.4.4 / 1.4.10 (`DESIGN.md §Layout & Spacing`, `§Components — ScrollStage3D`; `EXPERIENCE.md §State Patterns`, `§Responsive & Platform`)
Em janelas com menos de `640px` de altura útil, somar cabeçalho da cena + CTAs + arena 3D excede `calc(100vh - 68px)` e corta parte das cartas antes da troca de cena.
Fix aplicado: Exigido `min-height: 640px` (`{spacing.sticky-stage-min-height}`) para ativar o modo `sticky` e trilhos longos; abaixo de `640px` de altura, `ScrollStage3D` degrada automaticamente para fluxo vertical natural (`position: static; height: auto`) com cartas abertas sem corte.

**[Accessibility]** — Colisão de `100dvh` aninhado no sandbox e risco de foco oculto sob barras fixas — WCAG 2.4.11 (`DESIGN.md §Layout & Spacing`; `EXPERIENCE.md §Component Patterns`, `§Accessibility Floor`, `§Responsive & Platform`)
Empilhar `LandingTopBar` + `DemoModeBar` acima de um `EmbeddedAureusSandbox` com `100dvh` próprio estouraria a altura da viewport em ~`136px`; além disso, faltava `scroll-padding-top` para elementos focados por `Tab`.
Fix aplicado: Contêiner externo da aba `Testar o Aureus` gerencia `min-h-[100dvh]` em coluna flexível enquanto `EmbeddedAureusSandbox` ocupa `flex-1 min-h-0` sem `100dvh` duplicado; exigido `scroll-padding-top` equivalente às barras `sticky` ativas e cartas 3D mantidas como `<article>` narrativos não focáveis por `Tab`.

### Medium (8 — 5 Rubric, 3 Accessibility)

- **[Flow coverage]** Incluído no caminho de borda do `Flow 2` o desvio em que o visitante exclui todas as categorias/contas livres na simulação, aciona `RequiresDependencies` e recupera o ambiente via `"Restaurar exemplo"` ou novo cadastro (`EXPERIENCE.md §Key Flows`).
- **[Token completeness]** Removido o hex de 8 dígitos `colors.surface-glass` (`#f8f9fae0`) de `colors` e aplicado `rgba(248, 249, 250, 0.88)` diretamente em `components.landing-top-bar.background`, mantendo `colors` 100% em `#RRGGBB` (`DESIGN.md`).
- **[Token completeness / Accessibility]** Adicionados `secondaryButtonBg`, `secondaryButtonBorder: "{colors.teal-bg}"` (`#ccfbf1` sobre `#004d40` = `8,73:1`) e `secondaryButtonForeground: "{colors.surface-raised}"` em `components.closing-conversion-banner`, e explicitado que `{colors.secondary}` e `{colors.amber-border}` atuam apenas como filetes decorativos combinados a superfície elevada, sombra e badge de alto contraste (`DESIGN.md` e `mockups/key-landing-desktop.html`).
- **[State coverage]** Explicitado que o estado local do simulador vive exclusivamente em memória efêmera de runtime da aba aberta (persistindo ao alternar entre as 3 abas na mesma sessão e reiniciando limpo ao recarregar com `F5`, sem gravar em `localStorage`) (`EXPERIENCE.md §Component Patterns`, `§State Patterns`).
- **[Bloat & overspecification]** Condensada a re-especificação de parâmetros internos de backend em `EXPERIENCE.md §Information Architecture` (`Engenharia`) e a lista repetida de 16 componentes em `DESIGN.md §Components` (`EmbeddedAureusSandbox`).
- **[Accessibility]** Definido padrão único determinístico `<nav aria-label="Seções da vitrine">` com `aria-current="page"` em `LandingTabSwitcher` e foco programático no título principal da superfície ativada por CTAs internos (`EXPERIENCE.md §Interaction Primitives`, `§Accessibility Floor`).
- **[Accessibility]** Restringido `{colors.text-secondary}` (`#6c757d`, `4,69:1` em `#ffffff`) exclusivamente a texto sobre `{colors.surface-raised}`, exigindo `{colors.text-muted}` (`#5a6268`, `5,89:1`) sobre `{colors.surface-base}`, `{colors.surface-muted}` e barra translúcida (`DESIGN.md §Colors`).

### Low (5 — 4 Rubric, 1 Accessibility)

- **[Component coverage]** Documentada a omissão intencional de `LandingFooter` na aba `Testar o Aureus` (`DESIGN.md §Components`, `EXPERIENCE.md §Component Patterns`).
- **[State coverage]** Adicionado fallback com cartas abertas e legíveis quando a linha do tempo de scroll 3D não estiver ativa ou suportada (`EXPERIENCE.md §State Patterns`).
- **[Visual reference coverage]** Qualificado o link inline de `mockups/key-landing-mobile.html` esclarecendo que o esboço estático ilustra um recorte resumido de 2 cards na aba `Testar`, enquanto a aplicação monta todas as 5 abas e os 4 cartões `Data Block Card` (`EXPERIENCE.md §Responsive & Platform`).
- **[Inheritance discipline]** Uniformizada a grafia singular canônica `Data Block Card` e documentado o rótulo curto mobile `"Testar"` (`< 768px`, com nome acessível completo) em `LandingTabSwitcher` (`DESIGN.md`, `EXPERIENCE.md`).
- **[Accessibility]** Confirmado `role="status"` (`aria-live="polite"`) no `Toast` de `"Dados de exemplo restaurados."` (`EXPERIENCE.md §Component Patterns`).

## Editorial findings (structure & prose — applied)

- **`structure` (`review-structure.md`):** 6 recomendações aplicadas (condensação de `§Information Architecture` item 3 e `EmbeddedAureusSandbox`, separação das fórmulas de cálculo local fora da célula da tabela, eliminação de duplicações entre Estado/Acessibilidade/Responsividade e preservação integral de SEO/Domínio e dos 3 `Key Flows`).
- **`prose` (`review-prose.md`):** 13 correções aplicadas (modificador da borda vermelha no `Flow 1`, redirecionamento determinístico `replace` para rotas desconhecidas, `target="_blank" rel="noopener noreferrer"`, uniformização de `Data Block Card` e `"Testar"`, e substituição de `cold load`, `produto consumidor` e `ponte contextual`).

## Reviewer files

- `review-rubric.md`
- `review-accessibility.md`
- `review-structure.md`
- `review-prose.md`
