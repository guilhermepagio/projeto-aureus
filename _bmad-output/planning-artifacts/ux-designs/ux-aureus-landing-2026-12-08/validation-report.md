# Validation Report — Aureus Landing Page (Épico 11)

- **DESIGN.md:** `_bmad-output/planning-artifacts/ux-designs/ux-aureus-landing-2026-12-08/DESIGN.md`
- **EXPERIENCE.md:** `_bmad-output/planning-artifacts/ux-designs/ux-aureus-landing-2026-12-08/EXPERIENCE.md`
- **Run at:** `2026-12-14T23:25:00-03:00`
- **Post-review status:** Todos os achados críticos, altos, médios e baixos das 4 lentes (`rubric`, `accessibility`, `structure` e `prose`) — inclusive o ajuste residual de `--top-chrome-h` em tablets touch (`hover: none`) — foram integralmente resolvidos antes da promoção de `DESIGN.md` e `EXPERIENCE.md` para `status: final`.

## Overall verdict

O par de spines da Landing Page (`DESIGN.md` e `EXPERIENCE.md`) foi atualizado para o pivô em página única rolável do Épico 11 (`FR61`, `UX-DR19`, `AD-12`–`AD-16`, pacote autônomo `aureus-landing-page/`), removendo a navegação em 3 abas e o simulador embutido (movido ao Épico 10 em `aureus-frontend-web/` sob `/demonstracao/*`) e unificando as 3 cenas comerciais 3D, `ClosingConversionBanner` e `#engenharia` com o indicador scroll-spy `SectionIndex`. Na revalidação pós-correções, a rubrica alcançou **7 dimensões `strong` e 1 `adequate`** (`24/24` cores WCAG AA verificadas, `242/242` referências `{path.to.token}` válidas sem órfãos, paridade `10/10` de componentes, `8/8` `sources:` resolvidas e zero resquícios pré-pivô), e o único ajuste baixo restante em `Visual reference coverage` (`--top-chrome-h = 112px` em tablets touch `hover: none`) foi aplicado antes do fechamento.

A auditoria independente de acessibilidade (WCAG 2.2 AA), segurança de movimento 3D e ergonomia mobile identificou na primeira passagem **3 achados críticos, 3 altos, 6 médios e 2 baixos** — todos corrigidos nos spines e nos protótipos HTML (`key-landing-desktop.html` e `key-landing-mobile.html`) e confirmados **APROVADO (`APPROVED — WCAG 2.2 AA`, 0 abertos, 0 regressões)** na revalidação independente. As lentes editoriais (`structure` e `prose`) trouxeram 13 recomendações estruturais e 38 correções de precisão/prosa em Português BR (incluindo correções de sentido sobre desacoplamento, `overflow-x: clip` e fallback SPA), igualmente incorporadas na versão selada.

## Category verdicts

- Flow coverage — strong
- Token completeness — strong
- Component coverage — strong
- State coverage — strong
- Visual reference coverage — adequate *(único ajuste baixo residual sobre `--top-chrome-h` em `hover: none` aplicado antes do selo final)*
- Bloat & overspecification — strong
- Inheritance discipline — strong
- Shape fit — strong
- Extra reviewer: Accessibility, 3D Motion Safety & Mobile Ergonomics — **APROVADO** após revalidação (0 abertos, 0 regressões)
- Extra reviewer: Editorial Structure — 13 recomendações aplicadas (MECE, eliminação de duplicação entre spines e promoção de `"Parcelas"`)
- Extra reviewer: Editorial Prose — 38 correções de clareza, precisão técnica e Português BR aplicadas

## Findings by severity (all resolved in `status: final`)

### Critical (3 — Accessibility, 3/3 resolved & re-verified)

**[Accessibility — C-1]** — Anel de foco invisível (`1,00:1`) nos CTAs do `ClosingConversionBanner` (`DESIGN.md §Colors`, `components.closing-conversion-banner`, mockups desktop e mobile)
O foco global `#004d40` sobre o fundo `#004d40` do banner zerava o contraste para navegação por teclado (WCAG 2.4.7 / 1.4.11).
Fix aplicado: Adicionados tokens `focusRingOnDark` / `focusRing: "{colors.surface-raised}"` (`9,83:1`), regra obrigatória de inversão em `DESIGN.md §Colors` e foco branco nos dois mockups.

**[Accessibility — C-2]** — Violação de WCAG 2.5.3 (*Label in Name* — Nível A) no item `"Parcelas"` do `SectionIndex` mobile (`EXPERIENCE.md §Accessibility Floor`, `mockups/key-landing-mobile.html`)
Texto visível `"Parcelas"` sobrescrito por `aria-label="Parcelamento"` impedia acionamento por controle de voz.
Fix aplicado: `"Parcelas"` promovido como rótulo oficial mobile (em `§Information Architecture` e `§Responsive & Platform`) usando o próprio texto visível como nome acessível, preservando `"Testar"` → `"Testar sem login"` e `"Acessar"` → `"Acessar o Aureus"` como prefixos literais.

**[Accessibility — C-3]** — Oclusão de `50%–53%` das cartas de categorias no mobile e recorte horizontal 3D em `768px..1100px` (`DESIGN.md`, `EXPERIENCE.md`, mockups)
Cartas sobrepostas no mobile escondiam títulos/descrições; deslocamentos fixos `±430px`/`±410px` recortavam cartas externas e colidiam com o trilho em `768px` e `1024px` (WCAG 1.4.10).
Fix aplicado: Cascata vertical mobile sem oclusão de texto no estado aberto, abertura proporcional em `768px..1159px` (`3+3` / `2+1+2`), zeragem de offsets negativos externos no hero `< 1024px` e tabela hero enxuta `< 960px`.

### High (3 — Accessibility, 3/3 resolved & re-verified)

**[Accessibility — H-1]** — Estouro vertical nos palcos `sticky` entre `640px` e `720px` de altura encobrindo headings focados (`DESIGN.md §Layout & Spacing`, mockups)
`justify-content: center` empurrava `h1`/`h2` focados para trás do topo fixo em alturas `640px..720px` (WCAG 2.4.11).
Fix aplicado: Trocado para `justify-content: safe center` e definido orçamento vertical fluido (`clamp()`) para `640px..759px` de altura.

**[Accessibility — H-2]** — Folga zero/negativa em `1440px` com trilho largo do `SectionIndex` e barra de rolagem clássica (`DESIGN.md §Layout & Spacing`, `mockups/key-landing-desktop.html`)
Contêiner de `1200px` + `padding-right: 0` em `1440px` colidia com `right: 12px` + `144px` sob scrollbar de `15–17px`.
Fix aplicado: Adicionado `section-index-reserve-wide: "168px"` no `<main>` em `1440px..1599px` (retornando a `0` em `>= 1600px`) e unificados todos os contêineres em `1200px`.

**[Accessibility — H-3]** — Tooltips compactos do `SectionIndex` (`768px..1439px`) falhando WCAG 1.4.13 e uso touch em tablets (`EXPERIENCE.md`, `DESIGN.md`, `mockups/key-landing-desktop.html`)
Lacuna morta de `6px` + `pointer-events: none` quebrava *Hoverable*, faltava fechamento por `Escape` (*Dismissible*), e tablets touch (`hover: none`) viam pontos sem rótulo.
Fix aplicado: Tooltip contíguo *Hoverable*, dispensa por `Escape` mantendo foco no link (*Dismissible*), e fallback para faixa superior `sticky` rotulada sob `@media (hover: none)` (`--top-chrome-h = 112px`).

### Medium (9 — 3 Rubric + 6 Accessibility, 9/9 resolved)

- **[Rubric / State]** Fechada proteção de pré-hidratação com `<html lang="pt-BR" data-stage="static">` em `index.html`, promovendo para `data-stage="dynamic"` apenas em viewport `>= 640px` sem `prefers-reduced-motion` (`EXPERIENCE.md §State Patterns`, `§SEO`).
- **[Rubric / Visual Ref + A11y M-6]** Expandido `#parcelamento` no mockup mobile para todas as 6 cartas `<article>` (`1/5`–`5/5` + `Quitado`), corrigidos `role="group"`, `<h3>` nas cartas, `<caption class="sr-only">` / `scope` na tabela hero e `aria-labelledby` simétrico nas 4 `<section>`.
- **[Rubric / Bloat]** Removidas duplicações de nomes de hooks, fórmulas numéricas e regexes da `ARCHITECTURE-SPINE.md`, delegando por referência limpa a `AD-12`–`AD-16`.
- **[A11y M-1]** Aplicado foco interno (`outline-offset: -2px` + anel duplo branco no ativo) na faixa mobile do `SectionIndex` para nunca ser cortado sob a `LandingTopBar` (`z-40`).
- **[A11y M-2]** Convertidos tokens tipográficos para `rem` com piso `0.75rem` (`12px`), removidos `10px`/`11px` nos mockups e adotado `min-height` em barras e cartas para zoom de texto a `200%`.
- **[A11y M-3]** Explicitação de `animation: none` e `transition: none` sob `[data-stage="static"]` inclusive sobre `@supports (animation-timeline: ...)`, nivelamento final `0deg` no hero e ocultação de `.scroll-hint` no modo estático.
- **[A11y M-4]** Definida abertura legível precoce no trilho, bordas aparentes em `--p = 0` e dica discreta de rolagem nas cenas `#parcelamento` e `#categorias`.
- **[A11y M-5]** Aplicado fundo translúcido `{components.section-index.railBg}` também no trilho compacto (`768px..1439px`).

### Low (14 — 11 Rubric iniciais + 1 Rubric pós-fix + 2 Accessibility, 14/14 resolved)

- Corrigido o único achado pós-fix de `Visual reference coverage` (`--top-chrome-h = 112px` e `padding-right: 0` em `768px..1439px` sob `@media (hover: none)` em `DESIGN.md §Layout & Spacing`), além de substituir literais `#1a1a2e`/`#004d40` por `{colors.text-heading}`/`{colors.primary}`.
- Removida chave não canônica `fontVariantNumeric` do YAML de `typography.numeric` (documentada como regra normativa em `§Typography`), tokenizados hover/variante invertida em `primary-cta-button` e `closing-conversion-banner`, padronizado `PrimaryCtaButton (variante ampla)`, fechada política de `target="_blank" rel="noopener noreferrer"` + `"(abre em nova aba)"` nos 4 destinos externos, garantido `min-height: 40px` nos links de `LandingFooter` em todos os viewports, removido `--border-default` morto dos mockups, explicitado `testing.md` (3 camadas até Story 9.4) vs. 4 camadas em `AD-8`–`AD-11`, e registrada simplificação comercial de `"Sobra Acumulada"` em `Voice and Tone`.

## Editorial findings (structure & prose — applied)

- **`structure` (`review-structure.md`):** 13 recomendações aplicadas (conversão de `DESIGN.md §Colors` e `§Layout & Spacing` para tabelas escaneáveis, condensação de `DESIGN.md §Components`, remoção de escopo editorial em `Do's and Don'ts`, consolidação do fluxo de clique do `SectionIndex` e destinos externos em `EXPERIENCE.md §Interaction Primitives`, separação de geometria vs. adaptação comportamental em `§Responsive & Platform`, reordenação de `§SEO` após `§Responsive & Platform` e promoção do rótulo mobile `"Parcelas"`).
- **`prose` (`review-prose.md`):** 38 correções de precisão e Português BR aplicadas (incluindo correção da inversão de sentido no desacoplamento de `/demonstracao/*`, ambiguidade de `nunca` em `overflow-x: clip`, `arquivos ausentes com extensão`, `borda sólida de 2px`, gênero consistente de `a <section>`, uniformização de rótulos de UI em aspas e remoção de vírgulas seriais).

## Reviewer files

- `review-rubric.md`
- `review-accessibility.md`
- `review-structure.md`
- `review-prose.md`
