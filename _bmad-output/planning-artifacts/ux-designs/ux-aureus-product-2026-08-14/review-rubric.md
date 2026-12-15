# Spine Pair Review — Aureus

## Overall verdict

A revalidação pós-correção confirma que o par de spines (`DESIGN.md` + `EXPERIENCE.md`) fechou integralmente todos os achados críticos, altos e médios da rodada anterior (ordem das abas `FR-32`, ciclo de saída voluntária de `/demonstracao/*`, `ErrorBoundary`, matriz `404` em 4 cenários, `Idempotency-Key` em `Modal / Bottom Sheet`, tokens de estado faltantes, `UJ-3`/`UJ-4`/`FR33` e adequações WCAG 2.2 AA), elevando 7 das 8 categorias a **strong** sem introduzir regressões visuais, de contraste ou de comportamento. Resta apenas um achado **low** em *Inheritance discipline* (rastreabilidade incorreta do identificador `UJ-6` nos cabeçalhos de `Flow 0`, `Flow 3` e `Flow 4` contra `prd.md` §2.3), que não bloqueia o contrato operacional mas convém ajustar antes de selar o par para Arquitetura e Spec do Épico 10.

## 1. Flow coverage — strong

Verificadas todas as jornadas (`UJ-1`–`UJ-6` em `prd.md` §2.3) e requisitos aplicáveis das fontes em `sources` (`prd.md`, `brief.md`, `epics.md`, `roteiro-epicos-v1-finalizacao.md`, `ARCHITECTURE-SPINE.md` e `ux-aureus-landing-2026-12-08/EXPERIENCE.md`) contra `## Key Flows` (`EXPERIENCE.md`, linhas 194–255). Todos os 8 fluxos (`Flow 0`–`Flow 7`) possuem protagonista nomeado (`Marina`, `Rafael`, `Camila`, `Lucas`, `Beatriz`, `Tiago`, `Helena`), passos numerados, clímax explícito e caminho de falha/caso de borda. Os achados anteriores foram fechados: `Flow 5` agora cobre `Despesas Fixas`, `Receitas Fixas` / `Receitas Variáveis` à vista (`Nº Parcelas = 1`, `FR33`, badge `"À vista"`, `Calculation Preview` em paleta teal sem campos de compra) e a matriz de 24 meses no desktop; `Flow 4` explicita a exclusão direta de uma movimentação via `ActionMenu` → `DeleteConfirmModal` com retorno de foco e recálculo na Consolidação; `Flow 0` cobre integralmente login Google OAuth, primeiro acesso sem dependências e logout (`UJ-6` + `UJ-1`; a troca de rótulo de `UJ-6` nos cabeçalhos está registrada na Categoria 7); e `Flow 6`/`Flow 7` cobrem de ponta a ponta o Épico 10 (`FR65`, `UX-DR20`, Stories `10.1`–`10.2`), incluindo saída voluntária via `"Voltar ao login"`, `404` em `/demonstracao/inexistente` e restauração a partir de `404`.

### Findings

- Nenhum achado.

## 2. Token completeness — strong

Extraídos e validados todos os tokens do frontmatter YAML de `DESIGN.md` (33 cores, 7 papéis tipográficos, 4 raios, 14 espaçamentos e 24 blocos em `components:`), todas as 157 referências `{path.to.token}` no YAML e todas as 306 referências `{path.to.token}` na prosa do corpo, conferindo tipos contra `design-md-spec.md`, deltas contra `aureus-frontend-web/src/index.css` e razões de contraste WCAG 2.2 AA por cálculo direto de luminância. Todos os achados anteriores foram fechados: `components.picker-dialog` agora declara `todayBg`, `todayBorder`, `todayForeground` e as três cores de seleção por domínio; `components.bottom-navigation` declara `activeConsolidaColor`, `activeDespesaColor`, `activeReceitaColor` e `activeIndicatorHeight`; `components.requires-dependencies` declara `buttonConsolidaBg`, `buttonDespesaBg`, `buttonReceitaBg` e `buttonForeground`; `components.demo-restore-modal` e `components.delete-confirm-modal` declaram `cancelForeground` e `cancelHoverBg`; `components.error-boundary` foi adicionado com todos os tokens; `typography.numeric` removeu a chave fora da spec (`fontVariantNumeric`) restringindo todos os 7 papéis tipográficos às chaves canônicas em `rem`; e `{colors.text-secondary}` está restrito explicitamente a `{colors.surface-raised}` em `## Colors` e `## Do's and Don'ts`. Todos os 33 tokens de cor possuem hexadecimal de 6 dígitos (dark mode fora da V1), 100% das referências `{path.to.token}` resolvem sem quebra e todas as razões de contraste declaradas conferem matematicamente.

### Findings

- Nenhum achado.

## 3. Component coverage — strong

Extraídos todos os nomes de componentes no frontmatter YAML `components:` (24), na tabela `DESIGN.md` `## Components` (24), na tabela `EXPERIENCE.md` `## Component Patterns` (24) e nas menções em prosa e fontes (`prd.md`, `epics.md`, `ARCHITECTURE-SPINE.md`). Os dois achados anteriores foram fechados: `ErrorBoundary` foi adicionado com especificação visual, tokens YAML e regras comportamentais/de estado em ambos os spines; e a regra de bloqueio de fechamento/duplo envio (`aria-disabled="true"`, `aria-busy="true"`) e ciclo de `Idempotency-Key` (modo autenticado) vs memória efêmera (Modo Demonstração) foi movida corretamente de `Calculation Preview` para `Modal / Bottom Sheet` (`EXPERIENCE.md`, linhas 101–102). Há paridade 1:1 exata em nome e ordem entre os 24 componentes do YAML e das duas tabelas, todos com regras substantivas e acionáveis.

### Findings

- Nenhum achado.

## 4. State coverage — strong

Percorridas todas as 10 superfícies de `## Information Architecture` (`EXPERIENCE.md`, linhas 30–41) contra as 18 linhas de `## State Patterns` (linhas 129–148) e os contratos transversais de foco/acessibilidade (`## Interaction Primitives` e `## Accessibility Floor`). Todos os achados anteriores foram fechados sem regressões: `Saída voluntária da demonstração` (linha 145, alinhada a `§Demo Mode & Initial Scenario`, linha 48) define o descarte imediato do estado efêmero, de `selectedMonth` (`monthStore`) e de `"Ver Todos"` ao acionar `"Voltar ao login"` ou `"Entrar com Google"`; `Rota inexistente (404)` (linha 147) distingue explicitamente os 4 cenários (anônimo/autenticado × prefixo raiz/demonstração); `Erro inesperado de renderização` (linha 148) cobre `ErrorBoundary` em ambos os modos; `Restauração do cenário de exemplo` (linha 144) define a política de permanência em rotas válidas `/demonstracao/*` e redirecionamento para `/demonstracao/consolidacao` quando acionada a partir de `404`; e os botões primários de `Modal / Bottom Sheet` e `DeleteConfirmModal` especificam `aria-disabled="true"`/`aria-busy="true"` durante envio e limpeza em erro (linhas 102–103 e 140). Todas as superfícies têm seus estados aplicáveis (cold-load/skeleton, vazio, foco, erro, offline, exclusividade de sessão/401, destrutivo/vínculo referencial, restauração, saída, `F5`, `404` e falha de renderização) integralmente cobertos.

### Findings

- Nenhum achado.

## 5. Visual reference coverage — strong

Verificados os diretórios `mockups/`, `wireframes/` (inexistente) e `imports/` (inexistente) sob `ux-aureus-product-2026-08-14/`. Os 3 arquivos presentes em `mockups/` (`consolidacao-desktop.html`, `consolidacao-mobile.html` e `registro-despesas-mobile.html`) continuam vinculados inline nas seções relevantes de `DESIGN.md` (`## Brand & Style`, linha 298; `## Components`, linhas 358, 365, 366 e 368) e `EXPERIENCE.md` (`## Component Patterns`, linhas 95, 96 e 98), nomeando exatamente o que cada protótipo ilustra e quais decisões históricas foram substituídas. A regra de precedência (`spines win on conflict`) segue declarada uma única vez em `DESIGN.md` (linha 298) e referenciada sem duplicação em `EXPERIENCE.md` (linha 24), junto ao registro explícito de que nenhum novo HTML foi gerado para o Épico 10. Zero arquivos órfãos e zero referências vagas.

### Findings

- Nenhum achado.

## 6. Bloat & overspecification — strong

Avaliados ambos os spines quanto a literais substituíveis por tokens, redeclaração de fontes, redundâncias entre seções, fronteira entre visual (`DESIGN.md`, 392 linhas) e comportamental (`EXPERIENCE.md`, 255 linhas) e controle de voz editorial. Ambos os achados anteriores foram fechados: em `EXPERIENCE.md`, `## Foundation` (linha 22) delega isolamento/memória efêmera/carga inicial a `§Demo Mode & Initial Scenario`, `DemoRestoreModal` em `## Component Patterns` (linha 92) delega os efeitos pós-confirmação a `§State Patterns` e `## Accessibility Floor`/`## Responsive & Platform` delegam geometria e tokens a `DESIGN.md` sem duplicar regras; em `DESIGN.md`, os quatro literais apontados antes foram substituídos por `{components.modal-bottom-sheet.backdrop}` (linha 342), `{spacing.8}` (linha 363), `calc(100vw - 2 * {spacing.gutter-mobile})` (linhas 374 e 379) e remoção de `(piso mínimo de 12px)` (linha 321). Os valores numéricos exatos da carga inicial e casos dourados matemáticos permanecem delegados a Arquitetura e Spec (`EXPERIENCE.md`, linha 63), e a prosa de `EXPERIENCE.md` permanece estritamente funcional.

### Findings

- Nenhum achado.

## 7. Inheritance discipline — adequate

Conferidos os 6 caminhos em `sources:` nos dois spines, todos os links relativos (incluindo `aureus-frontend-web/src/index.css` e `ux-aureus-landing-2026-12-08/EXPERIENCE.md`), o alinhamento com `Navigation.tsx` e `prd.md`, o glossário de domínio e a consistência de nomes de componentes. O achado **high** anterior foi integralmente corrigido: `EXPERIENCE.md` agora preserva exatamente a ordem fixa de `FR-32` (`prd.md` e `Navigation.tsx`), com Aba 4 = `Receitas Fixas` e Aba 5 = `Receitas Variáveis` tanto em `## Information Architecture` (linhas 34–38) quanto nos rótulos compactos da `Bottom Navigation` em `## Voice and Tone` (linha 79). A normalização de rótulos (`"Observações"`, `"Local da Compra"`, `"Data da Compra"` substituindo `Notas`, `Local Compra`, `Data Compra`) foi registrada em `## Foundation` (linha 20), e o contrato com a Landing Page (`"Testar sem login"` → `https://aureus.guilhermepagio.dev/demonstracao`, `"Entrar com Google"` e as 4 categorias sugeridas) segue 100% alinhado. Entretanto, a adição das etiquetas `UJ-1`–`UJ-6` em `## Key Flows` introduziu uma regressão de mapeamento envolvendo `UJ-6`.

### Findings

- **[low]** Regressão de rastreabilidade nominal de `UJ-6` contra `prd.md` §2.3 (`EXPERIENCE.md`, `## Key Flows`, linhas 198, 221 e 228). No `prd.md`, `UJ-6` é *"Guilherme entra no Aureus usando sua conta Google"* (login OAuth 2.0, sessão autenticada, logout `"Sair"` e falha de autenticação), mas `EXPERIENCE.md` omitiu `UJ-6` de `Flow 0` (`Autenticação, Primeiro Acesso sem Dependências e Logout — UJ-1`, linha 198) e atribuiu `UJ-6` incorretamente a `Flow 3` (`Consultar Cards Mobile, Expandir Observações e Alternar Filtro — UJ-6`, linha 221) e `Flow 4` (`Editar e Excluir Movimentação e Excluir Conta com Segurança — UJ-2 / UJ-6`, linha 228), que tratam de consulta/filtro mobile e edição/exclusão CRUD sem relação com login Google. *Fix:* Atualizar o cabeçalho de `Flow 0` para `UJ-6 / UJ-1`, remover `UJ-6` de `Flow 3` (associando-o a `UJ-2` ou `UX-DR11` / `UX-DR18`) e substituir `UJ-6` em `Flow 4` por `UJ-1` (`UJ-2 / UJ-1`, cobrindo edição/exclusão de despesa variável e exclusão segura de conta).

## 8. Shape fit — strong

Verificada a estrutura integral de ambos os documentos contra `design-md-spec.md` e `validate.md`:
- `DESIGN.md` mantém as 8 seções canônicas na ordem travada exata (`Brand & Style` → `Colors` → `Typography` → `Layout & Spacing` → `Elevation & Depth` → `Shapes` → `Components` → `Do's and Don'ts`), sem seções inventadas.
- `EXPERIENCE.md` mantém os 8 padrões obrigatórios (`Foundation`, `Information Architecture`, `Voice and Tone`, `Component Patterns`, `State Patterns`, `Interaction Primitives`, `Accessibility Floor`, `Key Flows`) e ambas as seções condicionais aplicáveis (`Responsive & Platform` pelo breakpoint `768px`; `Inspiration & Anti-patterns` pelas referências Duolingo/Apple e rejeições da V1).
- A única seção inventada (`## Demo Mode & Initial Scenario`, linhas 43–63) justifica plenamente seu lugar ao centralizar as regras transversais do simulador e a subseção `### Composição do Cenário Inicial (Relativo ao Mês Corrente M0)`, agora sem a redundância anterior com `Foundation` e `State Patterns`.

### Findings

- Nenhum achado.

## Mechanical notes

- **Frontmatter:** `DESIGN.md` e `EXPERIENCE.md` possuem YAML válido com `name: Aureus`, `status: draft` (promover para `final` no fechamento), `updated: "2026-12-15"` e lista idêntica de 6 `sources:`. Em `DESIGN.md`, `spacing.2` (`8px`) integra a escala contínua `{spacing.1}`–`{spacing.8}` referenciada em intervalo na linha 331.
- **Cross-references e links:** 6/6 caminhos em `sources:` (ambos os spines), 11/11 links Markdown relativos em `DESIGN.md`, 11/11 links relativos em `EXPERIENCE.md`, 5/5 referências internas `§...` (H2), 2/2 referências `### ...` (H3) e 2/2 referências `## ...` para `DESIGN.md` resolvem sem falhas.
- **Resolução de tokens:** 157/157 referências `{path.to.token}` no YAML de `DESIGN.md` e 306/306 no corpo de `DESIGN.md` resolvem sem quebra (0 quebradas); `EXPERIENCE.md` não contém `{path.to.token}` (0 quebradas).
- **Nomenclatura e ordem de componentes:** 24/24 componentes têm correspondência 1:1 exata em nome e ordem entre `DESIGN.md` YAML `components:`, `DESIGN.md` `## Components` e `EXPERIENCE.md` `## Component Patterns` (a divergência cosmética anterior de ordem de `global-filter-toggle` e `calculation-preview` foi eliminada). Notas cosméticas residuais em `EXPERIENCE.md`: a linha 166 menciona `` `Toaster` `` uma única vez para o contêiner de live region do componente canônico `Toast` (demais 21 menções nos dois arquivos usam `Toast`), e a notação de requisitos mescla `FR-32` com hífen (`prd.md`, linhas 28 e 88) e `FR33`/`FR65` sem hífen (`epics.md`, linhas 18, 45, 196, 235, 242 e 250).
- **Verificação matemática de contraste (WCAG 2.2 AA):** Todas as razões declaradas em `DESIGN.md` conferem com duas casas decimais (`primary`/`surface-raised` `9,83:1`; `primary-light`/`surface-raised` `6,61:1`; `primary`/`amber-bg` `8,83:1`; `accent-blue`/`surface-raised` `5,17:1`; `accent-red`/`surface-raised` `4,83:1`; `accent-rose`/`surface-raised` `8,02:1`; `text-heading`/`surface-raised` `17,06:1`; `text-heading`/`surface-muted` `15,50:1`; `text-secondary`/`surface-raised` `4,69:1`; `text-secondary`/`surface-base` `4,45:1`; `text-secondary`/`surface-muted` `4,26:1`; `text-muted`/`surface-muted` `5,64:1`; `border-control`/`surface-raised` `4,12:1`; `border-control`/`surface-base` `3,91:1`; `border-subtle`/`surface-raised` `1,24:1`; `positive`/`surface-base` `4,76:1`; `negative`/`surface-base` `4,58:1`; `negative`/`surface-muted` `4,39:1`; `negative-text`/`negative-bg` `7,97:1`; `negative-text`/`surface-sep` `8,37:1`; `teal-text`/`teal-bg` `8,41:1`; `primary`/`teal-bg` `8,73:1`; `amber-text`/`amber-bg` `8,15:1`; `amber-text`/`surface-raised` `9,07:1`; `amber-text`/`surface-muted` `8,24:1`; `amber-text`/`surface-base` `8,61:1`; `amber-border`/`amber-bg` `1,93:1`; `surface-raised`/`toast-bg` `17,06:1`; além de `positive`/`toast-bg` `3,40:1` e `negative`/`toast-bg` `3,53:1` atendendo `>= 3,0:1` não textual).
- **Sintaxe Mermaid:** N/A (nenhum diagrama Mermaid nos dois spines).
