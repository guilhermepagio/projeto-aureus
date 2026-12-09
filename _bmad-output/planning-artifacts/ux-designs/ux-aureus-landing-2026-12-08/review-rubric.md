# Spine Pair Review — projeto-aureus (Landing Page Interativa — Épico 10)

## Overall verdict

O par de spines da Landing Page (`DESIGN.md` e `EXPERIENCE.md`) estabelece um contrato claro, coeso e diretamente implementável para o Épico 10 (`FR61`, `UX-DR19`, Stories `10.1` a `10.3`), separando com precisão a vitrine comercial 3D guiada por scroll (`Visão Geral`), o simulador sem login com reuso 1:1 dos componentes reais do Aureus (`Testar o Aureus`) e a vitrine técnica (`Engenharia`). Todas as referências `{path.to.token}` e caminhos em `sources:` resolvem sem órfãos, mas há ajustes de severidade **medium** antes do selo `final`: um hex de 8 dígitos (`surface-glass`) fora da convenção de 6 dígitos da spec Google Labs, falta de tokens para o botão secundário do `ClosingConversionBanner`, ausência de contrato explícito de persistência ao recarregar a página (`F5`) no simulador e falta de cobertura nos `Key Flows` para o estado `RequiresDependencies` quando o visitante exclui todas as contas ou categorias da demo.

## 1. Flow coverage — adequate

Extraídos `FR61`, `UX-DR19` e Stories `10.1`–`10.3` de `epics.md`, o passo 1 do Bloco 3 de `roteiro-epicos-v1-finalizacao.md` e todas as 26 entradas de `.memlog.md`. Os três fluxos (`Flow 1` Mariana no mobile, `Flow 2` André no desktop e `Flow 3` Felipe com deep-link e redirect `.com` → `.com.br`) possuem protagonistas nomeados, passos numerados, clímax e caminho de falha/borda.

### Findings

- **[medium]** O estado `Dependências removidas pelo visitante no simulador` (`EXPERIENCE.md §State Patterns`) prevê que `RequiresDependencies` bloqueia o `<main>` caso o visitante exclua todas as contas ou categorias livres, mas nenhum dos três `Key Flows` exercita esse desvio ou sua recuperação via `"Restaurar exemplo"` (`EXPERIENCE.md §Key Flows`). *Fix:* incluir no caminho de borda do `Flow 2` o cenário em que o visitante remove as categorias/contas sem vínculo e recupera o ambiente pela `DemoModeBar` ou por novo cadastro.

## 2. Token completeness — adequate

Verificados todos os 31 tokens de `colors`, 11 de `typography`, 6 de `rounded`, 18 de `spacing` e 12 objetos em `components` no frontmatter de `DESIGN.md`, além de todas as referências `{path.to.token}` nos dois documentos. Zero referências quebradas e zero tokens ociosos.

### Findings

- **[medium]** `colors.surface-glass: "#f8f9fae0"` utiliza hexadecimal de 8 dígitos com canal alfa (`DESIGN.md` frontmatter `colors`), divergindo de `references/design-md-spec.md` (que padroniza hex de 6 dígitos em `colors`) e dificultando consumo direto por ferramentas que esperam `#RRGGBB`. *Fix:* manter `colors` estritamente em hex de 6 dígitos e mover `rgba(248, 249, 250, 0.88)` para `components.landing-top-bar.background`.
- **[medium]** `ClosingConversionBanner` menciona na tabela `DESIGN.md §Components` um `"botão translúcido claro"` ao lado do `PrimaryCtaButton` invertido, mas `components.closing-conversion-banner` no YAML declara apenas `buttonBg` e `buttonForeground` do botão primário invertido (`DESIGN.md` frontmatter `components.closing-conversion-banner` e `§Components`). *Fix:* declarar `secondaryButtonBg`, `secondaryButtonBorder` (com contraste `>= 3,0:1` sobre `{colors.primary}`) e `secondaryButtonForeground` no frontmatter.

## 3. Component coverage — strong

Todos os 12 componentes próprios da landing (`LandingTopBar`, `LandingTabSwitcher`, `PrimaryCtaButton`, `ScrollStage3D`, `HeroProjectionRig3D`, `InstallmentDeck3D`, `CategoryBoosterPack3D`, `ClosingConversionBanner`, `EngineeringCardGrid`, `DemoModeBar`, `EmbeddedAureusSandbox` e `LandingFooter`) aparecem com nomes idênticos no YAML de `DESIGN.md`, em `DESIGN.md §Components` e em `EXPERIENCE.md §Component Patterns`, com regras visuais e comportamentais reais.

### Findings

- **[low]** `EXPERIENCE.md §Component Patterns` (`LandingFooter`) indica que o rodapé aparece na *"Base de `Visão Geral` e `Engenharia`"*, sem explicitar em `DESIGN.md §Components` nem em `EXPERIENCE.md` que sua omissão na aba `Testar o Aureus` é intencional para preservar a altura total do `EmbeddedAureusSandbox` e a `Bottom Navigation` fixa no mobile. *Fix:* registrar explicitamente a omissão intencional de `LandingFooter` na aba `Testar o Aureus`.

## 4. State coverage — adequate

Percorridas todas as 5 superfícies de `EXPERIENCE.md §Information Architecture` (`Redirecionamento .com`, `Visão Geral`, `Testar o Aureus`, `Engenharia` e `Fallback de rota desconhecida`).

### Findings

- **[medium]** `EXPERIENCE.md §State Patterns` (`Mutação local`) garante persistência em memória ao alternar entre as 3 abas na mesma sessão, mas não define o comportamento ao **recarregar a página (`F5`)** ou reabrir a URL em nova guia — deixando ambíguo para a implementação se deve usar memória efêmera de runtime (resetando no `F5`) ou `sessionStorage`/`localStorage`. *Fix:* explicitar que o estado do simulador vive exclusivamente em memória da página aberta (reiniciando limpo ao recarregar com `F5`, sem gravar dados em `localStorage`).
- **[low]** Falta tratamento explícito para **ambiente pré-hidratação ou sem suporte à coreografia de scroll 3D** em `EXPERIENCE.md §State Patterns`: se o observador/timeline de scroll não estiver disponível, os baralhos empilhados (`InstallmentDeck3D` e `CategoryBoosterPack3D`) nunca devem permanecer trancados em um monte fechado ilegível. *Fix:* especificar fallback aberto/legível quando a linha do tempo de scroll não estiver ativa.

## 5. Visual reference coverage — adequate

Listados os artefatos promovidos: `mockups/key-landing-desktop.html`, `mockups/key-landing-mobile.html` e `wireframes/ia-2026-12-08.excalidraw` (`imports/` vazio). Todos estão vinculados inline nas seções pertinentes e a regra de precedência dos spines é declarada uma única vez em `EXPERIENCE.md §Foundation`.

### Findings

- **[low]** Em `mockups/key-landing-mobile.html`, a aba `Testar` ilustra apenas um recorte estático resumido de 2 cards da `Consolidação`, enquanto `EXPERIENCE.md` exige montagem completa das 5 abas, dos 4 `Data Block Card` e do `Bottom Sheet`. Sem qualificação junto ao link inline, um leitor do mockup mobile pode subestimar o escopo da aba `Testar o Aureus`. *Fix:* anotar junto à referência de `mockups/key-landing-mobile.html` em `EXPERIENCE.md §Responsive & Platform` que o esboço ilustra o enquadramento mobile de 3 abas e o booster pack vertical, enquanto o interior de `Testar o Aureus` segue integralmente os componentes reais do produto.

## 6. Bloat & overspecification — adequate

Boa separação entre visual (`DESIGN.md`) e comportamento (`EXPERIENCE.md`), sem repetição de hexadecimais em `EXPERIENCE.md`.

### Findings

- **[medium]** `EXPERIENCE.md §Information Architecture` (item 3, `Engenharia`) concentra um parágrafo de 135 palavras re-detalhando especificações internas do backend (`ddl-auto=validate`, `SameSite=Lax`, `SHA-256`, `MDC`, nomes de ferramentas) que já vivem em `ARCHITECTURE-SPINE.md`, `por-que-o-projeto-e-assim.md` e `testing.md`; paralelamente, `DESIGN.md §Components` repete a lista nominal de 16 componentes internos do produto na linha `EmbeddedAureusSandbox` e fixa medidas literais em pixels (`158×215px`, `224×306px`, `246×134px`) fora do frontmatter. *Fix:* enxugar o item 3 de `Information Architecture` para os 4 temas obrigatórios com referência às `sources:`, resumir a herança 1:1 em `EmbeddedAureusSandbox` e mover ou abstrair dimensões de cartas para tokens.

## 7. Inheritance discipline — adequate

Todos os 9 caminhos em `sources:` resolvem em disco e os tokens herdados coincidem com `ux-aureus-product-2026-08-14/DESIGN.md`.

### Findings

- **[low]** Pequena divergência nominal: `EXPERIENCE.md` grafa `Data Block Cards` (no plural em inglês, L90, L146, L159) onde o contrato do produto define `Data Block Card`, e o `Flow 1` usa o rótulo mobile curto `"Testar"` sem que `LandingTabSwitcher` documente a abreviação responsiva de `"Testar o Aureus"` para `"Testar"` em `< 768px`. *Fix:* padronizar `Data Block Card` e documentar explicitamente o rótulo curto mobile `"Testar"` (com nome acessível completo) em `LandingTabSwitcher`.

## 8. Shape fit — strong

`DESIGN.md` respeita exatamente a ordem travada das 8 seções da spec Google Labs (`Brand & Style` → `Colors` → `Typography` → `Layout & Spacing` → `Elevation & Depth` → `Shapes` → `Components` → `Do's and Don'ts`). `EXPERIENCE.md` inclui todas as 8 seções obrigatórias, as 2 seções condicionais aplicáveis (`Responsive & Platform` e `Inspiration & Anti-patterns`) e uma seção inventada plenamente justificada pelo escopo da Story 10.3 (`SEO, Metadata & Domain Canonicalization`).

### Findings

Nenhum achado.

## Mechanical notes

- **Frontmatter & `sources`:** todos os 9 arquivos referenciados em `sources` de `DESIGN.md` e `EXPERIENCE.md` existem e resolvem corretamente.
- **Resolução de tokens:** 100% das referências `{path.to.token}` resolvem e 0 tokens declarados no YAML estão sem uso.
- **Artefatos visuais:** `mockups/key-landing-desktop.html`, `mockups/key-landing-mobile.html` e `wireframes/ia-2026-12-08.excalidraw` presentes e vinculados sem órfãos.
