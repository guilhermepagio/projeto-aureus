# Spine Pair Review — Aureus Landing Page

## Overall verdict

Após a aplicação das correções do Reviewer Gate, todos os 14 achados anteriores (3 médios e 11 baixos) foram resolvidos com consistência em `DESIGN.md`, `EXPERIENCE.md`, `mockups/key-landing-desktop.html` e `mockups/key-landing-mobile.html`. O par de spines apresenta cobertura mecânica e estrutural limpa — `24/24` cores com hex válido e contrastes WCAG 2.2 AA verificados (incluindo superfícies translúcidas sobre fundos escuros), `242/242` referências `{path.to.token}` resolvidas sem tokens órfãos, paridade exata `10/10` de componentes, proteção explícita de pré-hidratação em `<html lang="pt-BR" data-stage="static">`, 6 cartas completas em `#parcelamento` no mockup mobile, delegação limpa de detalhes internos para `AD-12`–`AD-16` e zero resquícios pré-pivô. Resta apenas 1 achado `low` (divergência de `--top-chrome-h` em tablets touch `768px..1439px` sob `hover: none` entre `DESIGN.md:287` e `key-landing-desktop.html:243`), sem qualquer bloqueio para promoção a `status: final` e avanço para `bmad-spec` do Épico 11.

## 1. Flow coverage — strong

Extraídos os requisitos da landing nas `sources:` (`epics.md`: `FR61`, `UX-DR19`, `Story 11.1`, `Story 11.2`; `roteiro-epicos-v1-finalizacao.md`: Bloco 4; `ARCHITECTURE-SPINE.md`: `AD-12`–`AD-16`; e fronteira explícita com `FR65`/`UX-DR20` do Épico 10). As 3 jornadas em `EXPERIENCE.md` (`L146–L170`) cobrem integralmente o escopo com protagonistas nomeados (`Mariana`, `André`, `Felipe`), passos numerados, clímax explícito e caminhos de falha/borda:

- **Flow 1 (Mariana, mobile `390×844`):** cobre redirect `308` `.com` → `.com.br`, `LandingTopBar` em linha única, faixa `sticky` do `SectionIndex`, narrativa comercial sem jargão, 6 cartas em `#parcelamento`, cascata vertical legível em `#categorias` sem oclusão, CTA no `ClosingConversionBanner` para `.dev/demonstracao`, degradação estática (`data-stage="static"`) e foco programático com `scroll-padding-top`.
- **Flow 2 (André, desktop `1440×900`):** cobre `SectionIndex` amplo com folga livre, cenas 3D, salto para `#engenharia` via `SectionIndex` (`replaceState` + `focus({ preventScroll: true })`), leitura dos 4 pilares técnicos, abertura dos 4 destinos externos em nova aba e casos de borda em `1024×768` (trilho compacto translúcido, tooltip dispensável por `Escape`, leques proporcionais) e zoom `200%` (`data-stage="static"`).
- **Flow 3 (Felipe, link legado via `.com`):** cobre prévia Open Graph estática em `pt_BR`, redirect `308` preservando caminho e query UTM, normalização de `?tab=engenharia` / `/engenharia` para `#engenharia`, limpeza de rotas/hashes legados ou inválidos (`/?tab=testar`, `/testar`, `/rota-invalida`, `/#invalido`) para `/` e `404` real para assets ausentes.

### Findings

Nenhum achado.

## 2. Token completeness — strong

Auditados todos os `210` tokens folha do frontmatter YAML de `DESIGN.md` (`24` em `colors`, `9` estilos em `typography`, `6` em `rounded`, `28` em `spacing` incluindo `section-index-reserve-wide: "168px"`, e `10` blocos em `components`) e todas as `242` ocorrências de `{path.to.token}` (`107` no frontmatter de `DESIGN.md`, `129` no corpo de `DESIGN.md` e `6` no corpo de `EXPERIENCE.md`):

- **Validação de tipos e spec (`design-md-spec.md`):** `24/24` cores usam chaves kebab-case e hex válidos de 6 dígitos (`#rrggbb`), com tema claro único da V1 justificado em `DESIGN.md:255`; `9/9` estilos de `typography` usam estritamente o conjunto canônico de 5 chaves (`fontFamily`, `fontSize` em `rem` com piso `0.75rem`, `fontWeight`, `lineHeight`, `letterSpacing`), com `tabular-nums` documentado na prosa (`DESIGN.md:277`); todas as dimensões de `rounded` e `spacing` são válidas.
- **Resolução e órfãos:** `0` referências `{path.to.token}` quebradas; `0` tokens órfãos em `colors` (`24/24`), `rounded` (`6/6`), `spacing` (`28/28`) e estilos de `typography` (`9/9`). As variantes secundária (`secondaryHoverBg`), invertida (`invertedBg`, `invertedHoverBg`, `invertedForeground`) e de foco (`focusRing`, `focusRingOnDark`) estão integralmente tokenizadas em `components.primary-cta-button` (`DESIGN.md:159–174`).
- **Contraste WCAG 2.2 AA:** todas as razões informadas em `DESIGN.md:263–268` conferem matematicamente com superfície base explicitada, incluindo `{colors.primary}` sobre `{colors.surface-base}`/`{colors.surface-raised}` (`9,33:1`/`9,83:1`), `{colors.text-heading}`/`{colors.text-primary}`/`{colors.text-muted}` sobre `{colors.surface-base}` (`16,18:1`/`14,63:1`/`5,89:1`) e os piores casos de vidro translúcido sobre `#1a1a2e` (`4,87:1` para `text-muted` em `railBg` e `3,07:1` para `border-control` em `landing-top-bar`).

### Findings

Nenhum achado.

## 3. Component coverage — strong

Paridade exata **10-para-10-para-10** verificada entre `DESIGN.md` frontmatter (`components:`), `DESIGN.md §Components` (`L315–L326`) e `EXPERIENCE.md §Component Patterns` (`L69–L80`):

`LandingTopBar` (`landing-top-bar`), `SectionIndex` (`section-index`), `PrimaryCtaButton` (`primary-cta-button`), `ScrollStage3D` (`scroll-stage-3d`), `HeroProjectionRig3D` (`hero-projection-rig-3d`), `InstallmentDeck3D` (`installment-deck-3d`), `CategoryBoosterPack3D` (`category-booster-pack-3d`), `ClosingConversionBanner` (`closing-conversion-banner`), `EngineeringCardGrid` (`engineering-card-grid`) e `LandingFooter` (`landing-footer`).

Todas as 10 entradas contam com anatomia visual completa em `DESIGN.md` e regras comportamentais reais em `EXPERIENCE.md`. O rótulo informal `"CTA large"` foi corrigido para `PrimaryCtaButton (variante ampla)` (`DESIGN.md:305`), e a política de abertura de links externos em nova aba (`target="_blank" rel="noopener noreferrer"` + indicação acessível `"(abre em nova aba)"`) está fechada sem ambiguidade para os 4 destinos canônicos (`EXPERIENCE.md:73, 100–104`).

### Findings

Nenhum achado.

## 4. State coverage — strong

Percorridas as 3 superfícies de `EXPERIENCE.md §Information Architecture` (`Redirecionamento .com`, `Página Única (/)`, `Normalização de URL`): todas as `9` linhas de `## State Patterns` (`EXPERIENCE.md:84–94`) cobrem sem lacunas os estados aplicáveis a uma landing estática sem `/api` nem autenticação:

- **Pré-hidratação segura:** `<html lang="pt-BR" data-stage="static">` fechado tanto em `§State Patterns` (`L86`) quanto em `§SEO` (`L131`), garantindo cartas abertas e legíveis antes da hidratação ou sem JS, promovendo para `data-stage="dynamic"` apenas quando `altura >= {spacing.sticky-stage-min-height}` sem `prefers-reduced-motion: reduce`, e espelhado pelas regras `[data-stage="static"]` em `DESIGN.md:292` e nos mockups.
- **Demais estados:** progresso de scroll 3D (`0 → 1`) com abertura legível precoce, sincronização passiva do `SectionIndex` sem `replaceState`, navegação explícita por âncora/`hashchange`, foco/hover interativo no tooltip compacto (WCAG 1.4.13 Hoverable + `Escape` Dismissible), degradação estática com retomada ao vivo via `matchMedia`, redirect `308` `.com` (incluindo `#hash` client-side), normalização de rotas/parâmetros/hashes legados ou inválidos para `/` (ou `#engenharia`), e resposta `404` real para assets estáticos ausentes.

### Findings

Nenhum achado.

## 5. Visual reference coverage — adequate

Todos os 3 artefatos visuais do workspace (`imports/` inexistente; `0` arquivos órfãos) estão linkados inline nas seções correspondentes, nomeiam claramente o que ilustram e refletem 100% o pivô de página única com `SectionIndex` e zero resquícios de 3 abas ou simulador embutido, com regra *"spines vencem em conflito"* declarada (`DESIGN.md:257`, `EXPERIENCE.md:22`):

1. `wireframes/ia-2026-12-08.excalidraw` — linkado em `EXPERIENCE.md:26` (JSON Excalidraw válido com `36` elementos).
2. `mockups/key-landing-desktop.html` — linkado em `DESIGN.md:281, 313` e `EXPERIENCE.md:26, 118`; paridade exata `24/24` de variáveis de cor com `DESIGN.md` (`--border-default` removido), trilhos unificados em `245vh`, contêineres em `1200px`, reserva `168px` em `1440..1599px`, modo touch `hover: none`, foco invertido branco no `ClosingConversionBanner`, `role="group"`, `<caption class="sr-only">` / `scope`, `rem` com piso `0.75rem` e regras `:root[data-stage="static"]`.
3. `mockups/key-landing-mobile.html` — linkado em `DESIGN.md:281, 313` e `EXPERIENCE.md:26, 118`; paridade exata `24/24` de variáveis de cor (`--border-default` removido), `rgba(248, 249, 250, 0.88)` alinhado no header, `6` cartas `<article>` individuais em `#parcelamento` (`1/5`–`5/5` + `Quitado`), `5` cartas `<article>` com `<h3>` sem oclusão de texto em `#categorias`, rótulo `"Parcelas"` aderente a WCAG 2.5.3 Label in Name e regras `:root[data-stage="static"]`.

### Findings

- **[low]** Em `768px..1439px` para dispositivos touch (`@media (hover: none)`), `mockups/key-landing-desktop.html:242–243` soma a faixa `sticky` superior do `SectionIndex` elevando `--top-chrome-h` para `112px` (`68px + 44px`), enquanto `DESIGN.md:287` mantém `(--top-chrome-h = 68px)` na coluna `Topo fixo` da linha `768px..1439px` sem mencionar o acréscimo de `{spacing.section-index-height-mobile}` sob `hover: none`. Como os spines prevalecem em conflito, seguir `DESIGN.md:287` literalmente deixaria `scroll-padding-top` e `top` dos palcos `sticky` `44px` abaixo do topo real em tablets touch. *Fix:* complementar a coluna `Topo fixo` da faixa `768px..1439px` em `DESIGN.md:287` indicando `(--top-chrome-h = {spacing.topbar-height}; ou soma de {spacing.topbar-height} + {spacing.section-index-height-mobile} = 112px sob @media (hover: none))`.

## 6. Bloat & overspecification — strong

`DESIGN.md` mantém estrutura compacta em tabelas (`Colors`, `Layout & Spacing`, `Components`, `Do's and Don'ts`), substituiu literais `rgba(...)` na prosa pelos tokens `{components.*}` e restringe a voz editorial a `Brand & Style`. `EXPERIENCE.md` eliminou toda a duplicação de identificadores internos de hooks/funções (`useLandingScroll`, `computeStageProgress`, `computeActiveSectionId`, `normalizeLandingUrl`), verificações de teclas modificadoras e fórmulas numéricas de scroll-spy — delegando esses contratos por referência limpa a `AD-12`–`AD-16` —, removeu medições CSS literais de `Key Flows`, enxugou a nota de atualização pré-pivô e eliminou a reenumeração redundante dos 4 pilares técnicos no `Flow 2`.

### Findings

Nenhum achado.

## 7. Inheritance discipline — strong

Todas as `8/8` entradas de `sources:` nos dois spines e `22/22` links Markdown locais (`7` em `DESIGN.md`, `15` em `EXPERIENCE.md`) resolvem para arquivos existentes. `FR61`, `UX-DR19`, `FR65`, `UX-DR20`, `Story 11.1`, `Story 11.2`, `AD-12`–`AD-16` e o Bloco 4 de `roteiro-epicos-v1-finalizacao.md` estão alinhados verbatim. A herança de `ux-aureus-product-2026-08-14/DESIGN.md` preserva `21/21` cores, `4/4` raios e `10/10` espaçamentos compartilhados sem desvio, todas as referências de token em `EXPERIENCE.md` resolvem por nome exato em `DESIGN.md`, a transição de `testing.md` (3 camadas até a Story 9.4 vs. 4 camadas em `AD-8`–`AD-11` e Épicos 9/12) está explicitada em `EXPERIENCE.md:49`, a simplificação comercial do glossário ("Sobra Acumulada" / "Sobra Livre do Mês") está documentada em `EXPERIENCE.md:60`, e não há referências legadas indevidas.

### Findings

Nenhum achado.

## 8. Shape fit — strong

- **`DESIGN.md`:** todas as 8 seções canônicas presentes na ordem travada (`Brand & Style` → `Colors` → `Typography` → `Layout & Spacing` → `Elevation & Depth` → `Shapes` → `Components` → `Do's and Don'ts`), sem seções extras.
- **`EXPERIENCE.md`:** todas as 8 seções obrigatórias presentes (`Foundation`, `Information Architecture`, `Voice and Tone`, `Component Patterns`, `State Patterns`, `Interaction Primitives`, `Accessibility Floor`, `Key Flows`), ambas as condicionais aplicáveis (`Responsive & Platform` e `Inspiration & Anti-patterns`), e a seção inventada `## SEO, Metadata & Domain Canonicalization` (`L126–L132`) enxuta e focada na experiência de descoberta/compartilhamento, delegando detalhes de `vercel.json`, `robots.txt` e `sitemap.xml` para `AD-15`.

### Findings

Nenhum achado.

## Mechanical notes

- **Frontmatter completeness:** `DESIGN.md` (`210` tokens folha, `8` `sources:`) e `EXPERIENCE.md` (`8` `sources:`) têm YAML válido e metadados sincronizados (`updated: "2026-12-14"`), permanecendo em `status: draft` até a promoção pós-Reviewer Gate.
- **Cross-references:** `242/242` referências `{path.to.token}` válidas (`0` quebradas); `8/8` `sources:` válidas; `22/22` links Markdown internos válidos (`0` quebrados).
- **Name consistency:** paridade exata `10/10` de nomes de componentes entre frontmatter (kebab-case), `DESIGN.md §Components` e `EXPERIENCE.md §Component Patterns`, sem apelidos residuais. Observação cosmética: `DESIGN.md:266` cita `#1a1a2e`/`#004d40` como hex literais na coluna de contraste em vez de `{colors.text-heading}`/`{colors.primary}`.
- **Mockups & wireframes:** `0` arquivos órfãos; `24/24` variáveis CSS de cor idênticas a `DESIGN.md` em ambos os mockups HTML; `ia-2026-12-08.excalidraw` válido (`36` elementos).
- **Mermaid syntax:** nenhum bloco Mermaid nos spines (diagrama de IA em `wireframes/ia-2026-12-08.excalidraw`).
