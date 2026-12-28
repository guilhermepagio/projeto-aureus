# Auditoria Independente — Acessibilidade (WCAG 2.2 AA), Segurança de Movimento 3D e Ergonomia Mobile

- **Escopo auditado:** `DESIGN.md`, `EXPERIENCE.md`, `mockups/key-landing-desktop.html`, `mockups/key-landing-mobile.html`, cruzados com `ARCHITECTURE-SPINE.md` (`AD-13` e `AD-14`).
- **Critérios avaliados:** WCAG 2.2 Níveis A e AA (`1.3.1`, `1.4.3`, `1.4.4`, `1.4.10`, `1.4.11`, `1.4.13`, `2.2.2`, `2.3.3`, `2.4.3`, `2.4.7`, `2.4.11`, `2.5.3`, `2.5.8`, `4.1.2`), segurança vestibular em cenas 3D e ergonomia responsiva (`320px`, `360px`, `390px`, `768px`, `1024px`, `1160px`, `1280px`, `1440px`, `1600px` e altura `640px`).
- **Histórico de rodadas:**
  - **Rodada 1 (2026-12-15):** `REPROVADO COM CORREÇÕES OBRIGATÓRIAS` (`3 Critical`, `3 High`, `6 Medium`, `2 Low`).
  - **Rodada 2 — Reauditoria Pós-Correção (2026-12-15):** **`APROVADO` (`APPROVED — WCAG 2.2 AA`)** — todos os 14 achados encerrados sem regressões (`0 Critical`, `0 High`, `0 Medium`, `0 Low` em aberto).

---

## Veredito Geral (Pós-Correção)

**`APROVADO` (`APPROVED — WCAG 2.2 AA`)**

Na reauditoria completa de `DESIGN.md`, `EXPERIENCE.md`, `mockups/key-landing-desktop.html` e `mockups/key-landing-mobile.html`, **todos os 14 achados** da Rodada 1 (`C-1`..`C-3`, `H-1`..`H-3`, `M-1`..`M-6`, `L-1`..`L-2`) foram confirmados como resolvidos de forma estrutural — nos contratos de design/experiência e nos dois esboços estáticos — **sem introdução de regressões** e mantendo conformidade integral com `AD-13` e `AD-14`.

| Severidade | Originais (Rodada 1) | Resolvidos (Rodada 2) | Em Aberto | IDs |
| :--- | :---: | :---: | :---: | :--- |
| **Critical** | 3 | 3 | **0** | `C-1`, `C-2`, `C-3` |
| **High** | 3 | 3 | **0** | `H-1`, `H-2`, `H-3` |
| **Medium** | 6 | 6 | **0** | `M-1`, `M-2`, `M-3`, `M-4`, `M-5`, `M-6` |
| **Low** | 2 | 2 | **0** | `L-1`, `L-2` |
| **Total** | **14** | **14** | **0** | |

---

## Matriz de Verificação Pós-Correção (Rodada 2)

| ID | Severidade | Status Pós-Correção | Evidência Verificada na Reauditoria |
| :--- | :--- | :---: | :--- |
| **`C-1`** | Critical | **RESOLVIDO** | `DESIGN.md` declara `focusRing` / `focusRingOnDark` / `closing-conversion-banner.focusRing: "{colors.surface-raised}"` (`9,83:1`, L134, L149–150, L170–171, L234, L265, L335); ambos os mockups aplicam `outline: 2px solid var(--surface-raised)` em `.closing-stage a:focus-visible` (`desktop:529–532`) e `.m-closing a:focus-visible` (`mobile:193`). |
| **`C-2`** | Critical | **RESOLVIDO** | `EXPERIENCE.md` (L39, L112) remove a sobrescrita `aria-label="Parcelamento"` sobre `"Parcelas"`, mantendo o texto visível como nome acessível (WCAG 2.5.3 Nível A cumprido); `mobile:256` usa `<a href="#parcelamento" class="m-idx-link">Parcelas</a>`; `"Testar"`/`"Acessar"` (`mobile:249–250`) preservam o texto visível como prefixo exato do `aria-label`. |
| **`C-3`** | Critical | **RESOLVIDO** | Mobile `#categorias` (`mobile:170–189, 306–332`) usa cascata vertical limpa sem sobreposição de texto (`0%` de oclusão). Desktop `768px..1159px` (`desktop:450–472`, `DESIGN.md:292, 321–323`, `EXPERIENCE.md:123`) alterna baralhos para grade 3 colunas sem recorte, zera offsets negativos do hero em `< 1024px` e oculta `.col-extra` em `< 960px`. Em `1160px` mesmo com scrollbar de `17px` (`cw = 1143px`), verificado matematicamente: `dc-1` inicia em `+38,8px`, `dc-6` termina em `1071,2px` (`+15,8px` livres do trilho em `1087px`), `pk-1` inicia em `+9,7px` e `pk-5` termina em `1069,3px` (`+17,7px` livres do trilho). |
| **`H-1`** | High | **RESOLVIDO** | `justify-content: safe center` especificado em `DESIGN.md:292, 320` e `EXPERIENCE.md:111`, e aplicado em `desktop:293` e `mobile:139`, impedindo deslocamento ascendente de `<h1>`/`<h2>` focados sob o topo fixo. Ritmo compacto `@media (min-height: 640px) and (max-height: 759.98px)` (`desktop:475–485`, `mobile:220–226`) reduz desktop `#visao-geral` para `~514px <= 572px`, desktop `#categorias` para `~464px <= 572px`, mobile `#visao-geral` para `~435px <= 540px` e mobile `#parcelamento` (6 cartas) para `~505px <= 540px`. |
| **`H-2`** | High | **RESOLVIDO** | `DESIGN.md` (L114, L281, L285–286, L333) unifica `container-max: 1200px` e introduz `section-index-reserve-wide: 168px` para `1440px..1599px` (`padding-right: 0` apenas em `>= 1600px`). `desktop:205–206, 237–239, 287, 523, 546, 566` reflete o contrato integralmente. Verificação matemática com scrollbar de `17px`: em `1440px` (`cw = 1423px`) folga externa `+39,5px` e interna `+75,5px`; em `1600px` (`cw = 1583px`) folga externa `+35,5px` e interna `+71,5px`. |
| **`H-3`** | High | **RESOLVIDO** | `EXPERIENCE.md` (L72, L90, L112, L123, L163) e `DESIGN.md` (L287, L318) exigem dispensa por `Escape` (*Dismissible*), área hover contígua sem lacuna morta (*Hoverable*) e faixa `sticky` rotulada em `@media (hover: none)` para tablets touch. `desktop:168–200` remove `pointer-events: none` e conecta `.idx-label` (`right: 100%; padding-right: 8px`) ao link com `.idx-label:hover`; `desktop:242–266` implementa a faixa rotulada para `(hover: none)`. |
| **`M-1`** | Medium | **RESOLVIDO** | `DESIGN.md` (L150, L293) e `mobile:123–130` adotam foco interno (`outline-offset: -2px`) e anel duplo interno branco/primário no item ativo (`9,83:1`), eliminando o corte sob `.m-topbar` (`z-40`). *(Nota de implementação para a Story 11.1: manter `outline: 2px solid transparent; outline-offset: -2px;` junto ao `box-shadow` para preservar foco também no modo Windows Forced Colors.)* |
| **`M-2`** | Medium | **RESOLVIDO** | Todos os tokens de `typography:` em `DESIGN.md` (L41–89, L272, L334) foram convertidos para `rem` com piso `0.75rem` (`12px`); ambos os mockups eliminaram fontes de `10px`/`11px` e substituíram `height` rígido por `min-height` nas barras e cartas (`desktop:86, 364, 370, 408, 414`, `mobile:85, 110`). |
| **`M-3`** | Medium | **RESOLVIDO** | `DESIGN.md:292` e `EXPERIENCE.md:86, 91, 114, 131` registram `<html lang="pt-BR" data-stage="static">` na pré-hidratação e a supressão obrigatória de `animation: none`/`transition: none` sob `[data-stage="static"]` inclusive sobre `@supports (animation-timeline: ...)`, alinhados a `AD-14`. Ambos os mockups implementam `:root[data-stage="static"]` espelhando `@media` (`desktop:575–594`, `mobile:229–240`), mantêm `fly-hero-3d` nivelado em `55%, 100%` (`desktop:492`) e ocultam `.scroll-hint` em modo estático (`desktop:582, 593`). |
| **`M-4`** | Medium | **RESOLVIDO** | `EXPERIENCE.md` (L74, L76–77, L87) e `DESIGN.md:320` definem bordas aparentes no monte inicial, revelação legível precoce (~metade do trilho) mantida estável até a próxima seção e dica de rolagem ocultada em modo estático. `desktop:391–396, 437–441, 496–518, 712, 771` reflete o espelhamento de bordas, a abertura concluída entre `55%–68%` e dicas de rolagem em `#parcelamento` e `#categorias`. |
| **`M-5`** | Medium | **RESOLVIDO** | `DESIGN.md` (L266, L287, L318, L333) e `EXPERIENCE.md:163` tornam `railBg` (`rgba(255, 255, 255, 0.88)`) obrigatório também no trilho compacto `768px..1439px`; `desktop:128–133` aplica o fundo translúcido e borda diretamente na classe base `.section-index` (`>= 7,71:1` no dot ativo e `>= 3,23:1` na borda inativa mesmo sobre `#1a1a2e`/`#004d40`). |
| **`M-6`** | Medium | **RESOLVIDO** | `role="group"` aplicado às arenas 3D (`desktop:680, 725`; `mobile:287, 306`); tabela hero com `<caption class="sr-only">`, `scope="col"` e `<th scope="row">` (`desktop:646–664`); mobile `#parcelamento` com todas as 6 cartas `<article>` + `<h3>` (`mobile:288–293`) e `#categorias` com `<h3>` (`mobile:307–331`); todas as 4 `<section>` vinculadas por `aria-labelledby` em ambos os mockups (`desktop:628, 673, 718, 790`; `mobile:262, 281, 299, 347`) e documentadas em `EXPERIENCE.md:110, 113`. |
| **`L-1`** | Low | **RESOLVIDO** | `DESIGN.md` (L248, L326) padroniza `linkMinHeight: 40px` em todos os viewports; `desktop:572` aplica `.footer-links a { min-height: 40px; display: inline-flex; align-items: center; }`. |
| **`L-2`** | Low | **RESOLVIDO** | `mobile:86–87` sincronizado em `rgba(248, 249, 250, 0.88)` + `blur(16px)`; `desktop:275` unificado em `245vh`; estados `:hover` de `.btn-on-dark` (`8,94:1`) e `.btn-ghost-dark` (`5,41:1` texto / `4,80:1` borda) definidos em `DESIGN.md:168, 228, 231, 324` e em ambos os mockups (`desktop:541, 543`; `mobile:200, 202`); aviso acessível `"(abre em nova aba)"` padronizado em `EXPERIENCE.md:100` e em todos os links `target="_blank"`. |

---

## Registro Histórico da Auditoria Original (Rodada 1 — 2026-12-15)

*Veredito original da Rodada 1: `REPROVADO COM CORREÇÕES OBRIGATÓRIAS` (`3 Critical`, `3 High`, `6 Medium`, `2 Low`). Todos os 14 itens abaixo constam preservados para rastreabilidade e encontram-se **RESOLVIDOS** conforme a matriz da Rodada 2 acima.*

### Critical

#### [C-1] Anel de foco invisível (`1,00:1`) nos CTAs do `ClosingConversionBanner` (`WCAG 2.4.7` / `1.4.11` AA) — **[RESOLVIDO na Rodada 2]**

- **Localização (Rodada 1):**
  - `DESIGN.md` (L118–119 `spacing.focus-ring-width/offset`, L211–222 `components.closing-conversion-banner`, L247, L272)
  - `mockups/key-landing-desktop.html` (L68–71, L442–455, L668–675)
  - `mockups/key-landing-mobile.html` (L64, L179–186, L299–306)
- **Problema original:** `DESIGN.md` definia largura (`2px`) e offset (`2px`) do anel `focus-visible`, mas não especificava token de cor para foco nem inversão sobre superfícies escuras. Em consequência, ambos os mockups aplicavam globalmente `outline: 2px solid var(--primary); outline-offset: 2px;` (`#004d40`). Dentro do `ClosingConversionBanner` (`background: #004d40`), os dois CTAs de conversão (`.btn-on-dark` e `.btn-ghost-dark`) recebiam contorno `#004d40` deslocado `2px` para fora sobre fundo `#004d40`, produzindo contraste **`1,00:1`** — completamente invisível para navegação por teclado.
- **Correção aplicada e verificada:** Tokens `focusRing` / `focusRingOnDark` (`{colors.surface-raised}`, `9,83:1`) adicionados em `DESIGN.md` e sobrescrita `.closing-stage a:focus-visible` / `.m-closing a:focus-visible` aplicada em ambos os mockups.

#### [C-2] Violação de WCAG 2.5.3 (*Label in Name* — Nível A) no item `"Parcelas"` do `SectionIndex` mobile — **[RESOLVIDO na Rodada 2]**

- **Localização (Rodada 1):**
  - `EXPERIENCE.md` (L101 `## Accessibility Floor`)
  - `mockups/key-landing-mobile.html` (L226)
- **Problema original:** O link `<a href="#parcelamento" class="m-idx-link" aria-label="Parcelamento">Parcelas</a>` exibia o rótulo visível `"Parcelas"`, mas sobrescrevia seu nome acessível com `"Parcelamento"`. Como `"Parcelas"` não está contido em `"Parcelamento"`, usuários de controle por voz falhavam ao ditar *"Clicar em Parcelas"*.
- **Correção aplicada e verificada:** Sobrescrita `aria-label="Parcelamento"` removida em `EXPERIENCE.md:112` e `key-landing-mobile.html:256`, mantendo `"Parcelas"` como nome acessível coincidente com o rótulo visível.

#### [C-3] Oclusão de `50%–53%` das cartas de categorias no mobile e recorte horizontal dos baralhos 3D em `768px..1100px` (`WCAG 1.4.10` Reflow AA) — **[RESOLVIDO na Rodada 2]**

- **Localização (Rodada 1):**
  - `DESIGN.md` (L269–270, L301–302)
  - `EXPERIENCE.md` (L74, L112–113, L145)
  - `mockups/key-landing-mobile.html` (L155–176, L273–294)
  - `mockups/key-landing-desktop.html` (L296–311, L318–359, L362–403, L415–432)
- **Problema original:** No mobile `#categorias`, 5 cartas de `128px` espaçadas a cada `66px` ocultavam `50,5%–53,2%` de cada carta vizinha (escondendo `"Essencial"` e `"Investimentos"`). Em `768px..1100px`, deslocamentos fixos `±430px`/`±410px` amputavam `Jan 2027`, `100% Quitado`, `Essencial` e `Não Essencial` sob `overflow-x: clip`, e em `768px` os cartões flutuantes do hero invadiam o trilho e a borda esquerda.
- **Correção aplicada e verificada:** Cascata vertical sem sobreposição no mobile (`0%` de oclusão); grade responsiva em `768px..1159px`, abertura 3D contida com folga verificada em `>= 1160px`, remoção de offsets negativos do hero em `< 1024px` e ocultação de colunas extras da tabela hero em `< 960px`.

---

### High

#### [H-1] Estouro vertical nos palcos `sticky` entre `640px` e `~720px` de altura encobrindo headings focados (`WCAG 2.4.11` Focus Not Obscured) — **[RESOLVIDO na Rodada 2]**

- **Localização (Rodada 1):**
  - `DESIGN.md` (L124, L271); `EXPERIENCE.md` (L77, L100, L103); `mockups/key-landing-desktop.html` (L238–252); `mockups/key-landing-mobile.html` (L122–127); `AD-14`.
- **Problema original:** Entre `640px` e `~720px` de altura (`data-stage="dynamic"` ainda ativo), `justify-content: center` empurrava o topo do palco (`<h1>`/`<h2>` focados) para trás do topo fixo `z-40`/`z-30`.
- **Correção aplicada e verificada:** `justify-content: safe center` e orçamento vertical compacto para `640px..759px` adicionados em `DESIGN.md`, `EXPERIENCE.md` e ambos os mockups.

#### [H-2] Folga zero ou colisão em `1440px` entre o contêiner `1200px` e o trilho largo do `SectionIndex` (`144px` + `12px`) (`WCAG 1.4.10` / `2.4.11`) — **[RESOLVIDO na Rodada 2]**

- **Localização (Rodada 1):**
  - `DESIGN.md` (L111–116, L268); `EXPERIENCE.md` (L111); `mockups/key-landing-desktop.html` (L188–200, L243–245 vs L441, L458, L478); `AD-13`.
- **Problema original:** Em `1440px` com `main { padding-right: 0 }`, o contêiner de `1200px` (+ `36px` gutter) deixava `0px` de folga (e `-7,5px` a `-8,5px` de sobreposição com barra de rolagem de `15px–17px`), enquanto o mockup divergia usando `1160px` nas seções inferiores.
- **Correção aplicada e verificada:** `section-index-reserve-wide: 168px` aplicado em `1440px..1599px` (`padding-right: 0` em `>= 1600px`) e `max-width: 1200px` unificado em todas as seções/rodapé (`+39,5px` de folga externa e `+75,5px` interna mesmo com scrollbar de `17px`).

#### [H-3] Tooltips compactos do `SectionIndex` (`768px..1439px`) falhando WCAG 1.4.13 (*Dispensável* e *Sobreponível*) e ergonomia touch em tablets — **[RESOLVIDO na Rodada 2]**

- **Localização (Rodada 1):**
  - `DESIGN.md` (L269, L297); `EXPERIENCE.md` (L59, L101, L112, L145); `mockups/key-landing-desktop.html` (L113–183).
- **Problema original:** `.idx-label` sobrepunha o conteúdo sem fechamento por `Escape` (*Dismissible*), possuía lacuna morta de `6px` + `pointer-events: none` (*Hoverable*), e tablets touch (`hover: none`) exibiam apenas 4 bolinhas sem rótulo.
- **Correção aplicada e verificada:** Dispensa via `Escape`, ponte contígua hoverable sem `pointer-events: none` e faixa superior `sticky` rotulada em `@media (hover: none)` especificados em `DESIGN.md`/`EXPERIENCE.md` e aplicados no mockup desktop.

---

### Medium

#### [M-1] Anel de foco cortado no `SectionIndex` mobile sob a `LandingTopBar` (`WCAG 2.4.7` / `2.4.11`) — **[RESOLVIDO na Rodada 2]**

- **Localização (Rodada 1):** `mockups/key-landing-mobile.html` (L64, L78, L100–117); `DESIGN.md` (L108, L117–119, L270, L297).
- **Problema original:** `outline-offset: 2px` expandia `2px` acima dos `44px` da faixa, sendo cortado por `.m-topbar` (`z-40`).
- **Correção aplicada e verificada:** Foco interno (`outline-offset: -2px`) e anel duplo interno branco no item ativo (`DESIGN.md:150, 293`; `mobile:123–130`).

#### [M-2] Tipografia em `px`, tamanhos abaixo de `12px` nos mockups e alturas rígidas ameaçando zoom de texto a 200% (`WCAG 1.4.4`) — **[RESOLVIDO na Rodada 2]**

- **Localização (Rodada 1):** `DESIGN.md` (L40–89, L106–109); `mockups/key-landing-desktop.html`; `mockups/key-landing-mobile.html`.
- **Problema original:** Tokens tipográficos em `px`, ocorrências de `10px`/`11px` nos mockups e `height` rígido em barras e cartas.
- **Correção aplicada e verificada:** Todos os tokens em `rem` com piso `0.75rem` (`12px`) e uso de `min-height` em barras e cartas.

#### [M-3] Omissão da supressão obrigatória de `@supports (animation-timeline)` sob `[data-stage="static"]` nos Spines de UX e no mockup (`WCAG 2.3.3` / `AD-14`) — **[RESOLVIDO na Rodada 2]**

- **Localização (Rodada 1):** `DESIGN.md` (L271, L311); `EXPERIENCE.md` (L61, L77, L103); `mockups/key-landing-desktop.html` (L407–438, L486–495); `mockups/key-landing-mobile.html` (L203–210); `AD-14`.
- **Problema original:** Ausência da regra explícita de `animation: none` sobre `@supports (animation-timeline)` sob `[data-stage="static"]`, falta de seletor `:root[data-stage="static"]`, reinclinação do hero em `100%` e `.scroll-hint` visível em modo estático.
- **Correção aplicada e verificada:** Regra documentada em `DESIGN.md` e `EXPERIENCE.md` (incluindo pré-hidratação `data-stage="static"`), seletores `:root[data-stage="static"]` adicionados aos dois mockups, hero nivelado em `55%–100%` e `.scroll-hint` oculto em modo estático.

#### [M-4] Salto via `SectionIndex` para `#parcelamento` e `#categorias` pousando em baralho fechado (`--p = 0`) sem indicação de rolagem — **[RESOLVIDO na Rodada 2]**

- **Localização (Rodada 1):** `EXPERIENCE.md` (L59, L74–76, L102); `mockups/key-landing-desktop.html` (L565–664); `AD-13`/`AD-14`.
- **Problema original:** Chegada via `block: 'start'` em `--p = 0` mostrava pilhas fechadas sem dica de rolagem, levando usuários de teclado (`Tab`) a saltar para `ClosingConversionBanner`.
- **Correção aplicada e verificada:** Bordas aparentes no estado inicial, abertura legível precoce (~metade do trilho) mantida estável até `100%` e dicas de rolagem adicionadas a `#parcelamento` e `#categorias` (ocultas em modo estático).

#### [M-5] `SectionIndex` compacto (`768px..1439px`) sem superfície translúcida (`railBg`) (`WCAG 1.4.11`) — **[RESOLVIDO na Rodada 2]**

- **Localização (Rodada 1):** `DESIGN.md` (L134, L250, L297); `mockups/key-landing-desktop.html` (L113–158).
- **Problema original:** Trilho compacto transparente permitia queda de contraste do dot ativo `#004d40` até `1,00:1` sobre elementos escuros.
- **Correção aplicada e verificada:** `railBg` (`rgba(255, 255, 255, 0.88)` + `blur(12px)`) obrigatório e aplicado também ao trilho compacto (`DESIGN.md:266, 287, 318`; `desktop:128–133`).

#### [M-6] Defeitos semânticos ARIA/HTML e divergências estruturais nos mockups (`WCAG 4.1.2` / `1.3.1`) — **[RESOLVIDO na Rodada 2]**

- **Localização (Rodada 1):** `mockups/key-landing-desktop.html` (L547–556, L572, L616, L680); `mockups/key-landing-mobile.html` (L257–261, L273–294, L309).
- **Problema original:** `aria-label` em `<div>` genérico sem `role`, tabela hero sem `<caption>`/`scope`, mobile `#parcelamento` reduzido a 3 `<div>` em vez de 6 `<article>`, ausência de `<h3>` nas cartas mobile de `#categorias` e rotulagem assimétrica das `<section>`.
- **Correção aplicada e verificada:** `role="group"` nas arenas, `<caption>`/`scope="col"`/`<th scope="row">` na tabela hero, 6 `<article>` com `<h3>` no `#parcelamento` mobile, `<h3>` no `#categorias` mobile e `aria-labelledby` uniforme nas 4 `<section>`.

---

### Low

#### [L-1] Inconsistência na altura mínima de alvo (`40px`) dos links do `LandingFooter` no desktop/tablet (`WCAG 2.5.8` / Ergonomia) — **[RESOLVIDO na Rodada 2]**

- **Localização (Rodada 1):** `DESIGN.md` (L272 vs L305); `mockups/key-landing-desktop.html` (L481–483, L740–745).
- **Correção aplicada e verificada:** `linkMinHeight: 40px` padronizado para todos os viewports em `DESIGN.md:248, 326` e aplicado em `desktop:572`.

#### [L-2] Discrepâncias menores de tokens entre `DESIGN.md` e mockups + indicação de abertura em nova aba — **[RESOLVIDO na Rodada 2]**

- **Localização (Rodada 1):** `DESIGN.md` (L122, L127, L211–222); `mockups/key-landing-desktop.html` (L234–236, L454–455); `mockups/key-landing-mobile.html` (L80–81).
- **Correção aplicada e verificada:** Transparência mobile sincronizada (`0.88` + `blur(16px)`), trilho desktop unificado (`245vh`), estados `:hover` de `ClosingConversionBanner` especificados/aplicados e aviso `"(abre em nova aba)"` padronizado em todos os links `target="_blank"`.

---

## Tabela de Verificação Matemática de Contraste (WCAG 2.2 AA — Pós-Correção)

Cálculos executados sobre luminância relativa sRGB (fórmula normativa WCAG 2.2). Superfícies translúcidas foram compostas por *alpha-blending* sobre os piores fundos escuros possíveis da página (`#004d40` do `ClosingConversionBanner` e `#1a1a2e` de manchetes).

| Elemento / Componente | Cor de Frente | Cor de Fundo (ou Composta) | Razão | Meta AA | Status Pós-Correção |
| :--- | :--- | :--- | :---: | :---: | :---: |
| **Botão Primário** (`PrimaryCtaButton`) | `#ffffff` (`surface-raised`) | `#004d40` (`primary`) | **9,83:1** | ≥ 4,5:1 | PASS |
| **Botão Primário (Hover)** | `#ffffff` (`surface-raised`) | `#00695c` (`primary-light`) | **6,61:1** | ≥ 4,5:1 | PASS |
| **Botão Secundário (Texto)** | `#1a1a2e` (`text-heading`) | `#ffffff` (`surface-raised`) | **17,06:1** | ≥ 4,5:1 | PASS |
| **Botão Secundário (Hover Texto)** | `#1a1a2e` (`text-heading`) | `#f3f4f6` (`surface-muted`) | **15,50:1** | ≥ 4,5:1 | PASS |
| **Botão Secundário (Borda sobre base)** | `#767e86` (`border-control`) | `#f8f9fa` (`surface-base`) | **3,91:1** | ≥ 3,0:1 | PASS |
| **Botão Secundário (Borda sobre raised)** | `#767e86` (`border-control`) | `#ffffff` (`surface-raised`) | **4,12:1** | ≥ 3,0:1 | PASS |
| **Manchetes (`h1`/`h2`) sobre base** | `#1a1a2e` (`text-heading`) | `#f8f9fa` (`surface-base`) | **16,18:1** | ≥ 3,0:1 | PASS |
| **Corpo de texto sobre base** | `#212529` (`text-primary`) | `#f8f9fa` (`surface-base`) | **14,63:1** | ≥ 4,5:1 | PASS |
| **Texto secundário / rodapé sobre base** | `#5a6268` (`text-muted`) | `#f8f9fa` (`surface-base`) | **5,89:1** | ≥ 4,5:1 | PASS |
| **Texto secundário sobre cartão** | `#5a6268` (`text-muted`) | `#ffffff` (`surface-raised`) | **6,21:1** | ≥ 4,5:1 | PASS |
| **Cabeçalho da tabela hero (`thead`)** | `#5a6268` (`text-muted`) | `#f3f4f6` (`surface-muted`) | **5,64:1** | ≥ 4,5:1 | PASS |
| **Links do rodapé (`LandingFooter`)** | `#004d40` (`primary`) | `#f8f9fa` (`surface-base`) | **9,33:1** | ≥ 4,5:1 | PASS |
| **LandingTopBar (vidro `0,88` sobre `#004d40`) — Marca** | `#004d40` (`primary`) | `rgb(218,228,228)` | **7,61:1** | ≥ 3,0:1 | PASS |
| **LandingTopBar (vidro `0,88` sobre `#1a1a2e`) — Marca** | `#004d40` (`primary`) | `rgb(221,222,226)` | **7,33:1** | ≥ 3,0:1 | PASS |
| **LandingTopBar (vidro `0,88` sobre `#1a1a2e`) — Borda CTA** | `#767e86` (`border-control`) | `rgb(221,222,226)` | **3,07:1** | ≥ 3,0:1 | PASS |
| **SectionIndex largo/compacto (`railBg 0,88` sobre `#1a1a2e`) — Rótulo inativo** | `#5a6268` (`text-muted`) | `rgb(228,228,230)` | **4,87:1** | ≥ 4,5:1 | PASS |
| **SectionIndex largo/compacto (`railBg 0,88` sobre `#1a1a2e`) — Dot inativo** | `#767e86` (`border-control`) | `rgb(228,228,230)` | **3,23:1** | ≥ 3,0:1 | PASS |
| **SectionIndex compacto (`railBg 0,88` sobre `#1a1a2e`) — Dot ativo (`M-5` resolvido)** | `#004d40` (`primary`) | `rgb(228,228,230)` | **7,71:1** | ≥ 3,0:1 | **PASS** *(era FAIL 1,00:1)* |
| **SectionIndex largo — Item ativo (`teal-bg`/`teal-text`)** | `#134e4a` (`teal-text`) | `#ccfbf1` (`teal-bg`) | **8,41:1** | ≥ 4,5:1 | PASS |
| **SectionIndex largo — Dot ativo sobre `teal-bg`** | `#004d40` (`primary`) | `#ccfbf1` (`teal-bg`) | **8,73:1** | ≥ 3,0:1 | PASS |
| **SectionIndex compacto — Tooltip inativo (texto / borda)** | `#1a1a2e` / `#767e86` | `#ffffff` (`surface-raised`) | **17,06:1** / **4,12:1** | ≥ 4,5 / ≥ 3,0 | PASS |
| **SectionIndex compacto — Tooltip ativo** | `#ffffff` (`surface-raised`) | `#004d40` (`primary`) | **9,83:1** | ≥ 4,5:1 | PASS |
| **SectionIndex mobile (`0,94` sobre `#1a1a2e`) — Inativo** | `#5a6268` (`text-muted`) | `rgb(241,241,242)` | **5,51:1** | ≥ 4,5:1 | PASS |
| **SectionIndex mobile — Item ativo e anel de foco interno (`M-1` resolvido)** | `#ffffff` (`surface-raised`) | `#004d40` (`primary`) | **9,83:1** | ≥ 4,5 / ≥ 3,0 | **PASS** |
| **KPI Positivo / Sobra sobre cartão** | `#15803d` (`positive`) | `#ffffff` (`surface-raised`) | **5,02:1** | ≥ 4,5:1 | PASS |
| **Selo Quitado (`InstallmentDeck3D`)** | `#ffffff` (`surface-raised`) | `#15803d` (`positive`) | **5,02:1** | ≥ 4,5:1 | PASS |
| **Carta Quitada (`positive-bg`/`positive-text`)** | `#064e3b` (`positive-text`) | `#dcfce7` (`positive-bg`) | **8,85:1** | ≥ 4,5:1 | PASS |
| **Carta Quitada (Borda `positive` sobre `positive-bg`)** | `#15803d` (`positive`) | `#dcfce7` (`positive-bg`) | **4,57:1** | ≥ 3,0:1 | PASS |
| **Selo Parcela / Carta `Não Essencial`** | `#881337` (`negative-text`) | `#ffe4e6` (`negative-bg`) | **7,97:1** | ≥ 4,5:1 | PASS |
| **Alívio Hero / Carta `Essencial` / Badge Closing** | `#78350f` (`amber-text`) | `#fef3c7` (`amber-bg`) | **8,15:1** | ≥ 4,5:1 | PASS |
| **Kickers / Carta `Investimentos` / Tags Engenharia** | `#134e4a` (`teal-text`) | `#ccfbf1` (`teal-bg`) | **8,41:1** | ≥ 4,5:1 | PASS |
| **Carta `Lazer`** | `#1e40af` (`accent-blue-text`) | `#dbeafe` (`accent-blue-bg`) | **7,15:1** | ≥ 4,5:1 | PASS |
| **Carta `+ Suas Categorias` (texto `text-muted` no gradiente)** | `#5a6268` (`text-muted`) | `#fef3c7` / `#ccfbf1` | **5,58:1** / **5,51:1** | ≥ 4,5:1 | PASS |
| **Carta `+ Suas Categorias` (arte `+ Criar`, `0,72` branco)** | `#004d40` (`primary`) | `rgb(255,252,239)` / `rgb(241,254,251)` | **9,54:1** / **9,50:1** | ≥ 4,5:1 | PASS |
| **ClosingConversionBanner — Título** | `#ffffff` (`surface-raised`) | `#004d40` (`primary`) | **9,83:1** | ≥ 3,0:1 | PASS |
| **ClosingConversionBanner — Subtítulo** | `#ccfbf1` (`teal-bg`) | `#004d40` (`primary`) | **8,73:1** | ≥ 4,5:1 | PASS |
| **ClosingConversionBanner — CTA Invertido (normal / hover)** | `#004d40` (`primary`) | `#ffffff` / `#f3f4f6` | **9,83:1** / **8,94:1** | ≥ 4,5:1 | PASS |
| **ClosingConversionBanner — CTA Secundário (normal / hover texto)** | `#ffffff` (`surface-raised`) | `rgb(31,98,87)` / `rgb(56,116,106)` | **7,11:1** / **5,41:1** | ≥ 4,5:1 | PASS |
| **ClosingConversionBanner — CTA Secundário (borda normal / hover)** | `#ccfbf1` (`teal-bg`) | `rgb(31,98,87)` / `rgb(56,116,106)` | **6,31:1** / **4,80:1** | ≥ 3,0:1 | PASS |
| **Anel de foco em superfícies claras** | `#004d40` (`primary`) | `#f8f9fa` / `#ffffff` | **9,33:1** / **9,83:1** | ≥ 3,0:1 | PASS |
| **Anel de foco em `ClosingConversionBanner` (`C-1` resolvido)** | `#ffffff` (`surface-raised`) | `#004d40` (`primary`) | **9,83:1** | ≥ 3,0:1 | **PASS** *(era FAIL 1,00:1)* |
| **Ponto decorativo da marca / Filete custom (`aria-hidden` / não controle)** | `#ffb300` (`secondary`) | `#f8f9fa` / `#ffffff` | **1,70:1** / **1,79:1** | Decorativo (N/A) | PASS (regra cumprida) |

---

## Conformidade Final Confirmada

- **Contraste WCAG 2.2 AA (`1.4.3` / `1.4.11`):** 100% dos pares cromáticos — sólidos, gradientes, superfícies translúcidas sobre fundos escuros, estados `:hover` e anéis de foco claros/escuros — atingem ou superam as metas mínimas.
- **Foco, Teclado e Tooltips (`2.4.3` / `2.4.7` / `2.4.11` / `1.4.13`):** foco visível e desobstruído em todos os contextos (`ClosingConversionBanner`, faixa mobile `z-30`, headings sob `justify-content: safe center` e `scroll-padding-top: var(--top-chrome-h)`), tooltips compactos dispensáveis por `Escape` e sobreponíveis sem lacuna morta, e alternativa rotulada em tablets touch (`hover: none`).
- **Reflow, Zoom `200%` e Ergonomia (`1.4.4` / `1.4.10` / `2.5.8`):** tipografia em `rem` com piso `0.75rem`, containers com `min-height`, folga lateral sem colisão de `768px` a `>= 1600px` (mesmo com barra de rolagem de `17px`), zero oclusão de texto nas cartas mobile e alvos `>= 40px` em todos os controles (incluindo rodapé em todos os viewports).
- **Segurança de Movimento 3D (`2.3.3` / `AD-14`):** degradação estática completa sob `<html data-stage="static">`, `prefers-reduced-motion: reduce` e `max-height: 639.98px`, suprimindo inclusive regras `@supports (animation-timeline: ...)`, mantendo `overflow: visible` em `html`/`body`/`#root` e `overflow-x: clip` apenas nas `<section>` externas.
- **Semântica e Nomes Acessíveis (`1.3.1` / `2.5.3` / `4.1.2`):** WCAG 2.5.3 (*Label in Name*) integralmente satisfeito no mobile, `role="group"` nas arenas 3D, tabela hero com `<caption>` e `scope`, 6 `<article>` com `<h3>` no `#parcelamento` mobile e `aria-labelledby` nas 4 `<section>`.
