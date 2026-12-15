# Revisão adversária — AD-12 a AD-16 (Épico 10, landing autônoma e versionamento independente)

Revisor independente (Reviewer Gate do `bmad-architecture`). Alvo revisado: `_bmad-output/planning-artifacts/architecture/architecture-projeto-aureus-docs-2026-08-14/ARCHITECTURE-SPINE.md` (`updated: 2026-12-13`, decisões `AD-12`–`AD-16`, `Consistency Conventions`, `Structural Seed`, `Capability Map` e `Deferred`). O spine **não** foi editado.

Legenda de unidades: **10.1** = seções comerciais 3D, Engenharia, cabeçalho/rodapé e `SectionIndex`/`src/scroll/`; **10.3** = normalização de rotas, SEO estático, acessibilidade, smoke tests Vitest e `vercel.json`; **11.1/11.2** = CI Quality Gates e Branch Protection na `main`; **12.3** = CD Vercel + KVM1 e DNS/headers de produção.

## Veredito

**REQUER REVISÃO antes de fechar o SPEC do Épico 10:** embora o pivô para `aureus-landing-page/` autônoma elimine o acoplamento de build e estado com `aureus-frontend-web/`, há **5 buracos de severidade Alta** (conflito de posicionamento/z-index/`scroll-padding-top` do cabeçalho e `SectionIndex` contra cenas `sticky`, contrato aberto de `activeSectionId`/`--p` em trilhos `245vh` e fim de página, ambiguidades na normalização de `/?tab=` + clique com `replaceState` + foco, redirect `/:path*` falhando no `/` e teste de `vercel.json` quebrando no Épico 12, e colisões de versionamento/tags/CI em `AD-16` × `AD-15`) que permitem construir unidades incompatíveis mesmo obedecendo o texto atual das ADs à risca.

---

## Resumo dos achados

| # | Sev. | Buraco | Par em conflito |
| --- | --- | --- | --- |
| H1 | Alta | Sobreposição entre cabeçalho fixo, `SectionIndex` (`>= 768px` e `< 768px`), cenas `sticky` e `scroll-padding-top` / recorte em `640px` | 10.1 vs 10.1 / 10.3 |
| H2 | Alta | Cálculo de `activeSectionId` e `--p` sem contrato para fim de página, múltiplas seções curtas, lacunas e `id` em filho `sticky` | 10.1 (`sections/`) vs 10.1 (`scroll/`) |
| H3 | Alta | Normalização omite `/?tab=` na raiz `/`, e clique no `SectionIndex` com `replaceState` + `smooth` + `focus()` aborta rolagem ou entra em corrida | 10.1 vs 10.3 |
| H4 | Alta | `vercel.json`: `/:path*` pode não casar `/`, validação sem parser da Vercel e proibição de `headers` quebra a Story 12.3 | 10.3 vs 12.3 |
| H5 | Alta | `AD-16` × `AD-15`: conflito de fonte da versão (`pom.xml`/`package.json` vs tags), gatilho de CD, `Dockerfile` sem `finalName` e deadlock de `paths:` na `main` | 11.1/11.2 vs 12.3 vs `C-3` |
| H6 | Média | `<StrictMode>`: deadlock de `rAF`, corrida `matchMedia` × `resize` sobrescrevendo `--p` inline e ambiguidade de `"na raiz"` | 10.1 vs 10.1 |
| H7 | Média | `overflow-x: clip` restrito só às cenas 3D vaza scroll horizontal em seções planas, e `overflow-x-hidden` quebra `sticky` | 10.1 vs 10.3 |
| H8 | Média | Regra `../aureus-frontend-web/**` no `oxlint` deixa vazar `../../aureus-frontend-web/**` e `@import` CSS; `pre-push` aprova landing quebrada | 10.1 (`lint`) vs 11.1 (CI) |
| H9 | Baixa | `SECTIONS` sem lista fechada de `id`s públicos nem papel explícito do `ClosingConversionBanner` | 10.1 vs 10.3 |
| H10 | Baixa | Caminhos de assets no `index.html` pré-normalização e `run-security-audit.sh` omitindo a landing e engolindo falha de `npm audit` | 10.3 vs 11.1 |

---

## H1 — Alta — Posicionamento, `z-index`, altura útil em `640px` e `scroll-padding-top` entre topo fixo, `SectionIndex` e cenas `sticky`

**Evidência (`ARCHITECTURE-SPINE.md`, `AD-13` linha 137 e `AD-14` linha 143; `DESIGN.md` linhas 125–137).** `AD-13` proíbe a barra de abas no topo, mas exige `"posiciona foco acessível sem ocultar sob o topo fixo (scroll-padding-top)"`, `"Em >= md (768px), exibe-se como índice lateral flutuante sem sobrepor conteúdo nem causar overflow horizontal (compactando rótulos quando a largura lateral útil for estreita)"` e `"em < md (< 768px), apresenta-se como indicador compacto dentro da moldura mantendo scrollWidth <= innerWidth"`. O spine não define se há `<header>` fixo/sticky, sua altura por breakpoint, onde fica o indicador compacto `< 768px`, como o índice lateral evita sobrepor conteúdo entre `768px` e `1400px` (`container-max: 1200px` em `DESIGN.md` deixa apenas `36px` laterais em `768px–1272px`), nem a hierarquia de `z-index` contra cenas `sticky` com `transform`/`perspective` (que criam novos contextos de empilhamento).

**Par em conflito (10.1 vs 10.1 / 10.3).**
- **Desktop (`768px–1360px`):** `sections/` usa contêiner `max-w-[1200px]` com `36px` de margem lateral (`DESIGN.md`); `SectionIndex` implementa índice `position: fixed; right: 16px` (`~44px` mesmo em pílula/ícones com alvo mínimo `40px`). Entre `768px` e `~1320px`, o índice flutua sobre os cartões 3D, a grade de Engenharia e o banner final — violando `"sem sobrepor conteúdo"` e ocultando elementos focáveis (WCAG 2.4.11) — ou, com `z-index` menor, fica atrás do palco `sticky`.
- **Mobile (`< 768px`) e `min-height: 640px`:** 10.1-A coloca o indicador compacto `sticky` abaixo do cabeçalho fixo (somando `~100px–120px` de topo fixo); 10.1-B fixa no rodapé (`bottom-0`); 10.3 define `scroll-padding-top` apenas para `68px` (altura do cabeçalho desktop). No caso A, o foco/âncora em `< 768px` cai escondido sob o indicador compacto e, exatamente em `640px` de altura (onde `min-height: 640px` ainda mantém `sticky` ativo), `~116px` de topo deixam `<= 524px` para o palco `sticky`, cortando a base do `CategoryBoosterPack3D` vertical; no caso B, a barra inferior cobre links de `LandingFooter`/`ClosingConversionBanner`.

**Correção exata proposta no spine (acrescentar ao final de `AD-13` e ajustar `AD-14`):**

> Em `AD-13`: A landing possui um único `<header>` `position: sticky; top: 0; z-index: 40` (marca + CTA para `https://aureus.guilhermepagio.dev`, altura fixa `--header-h`: `68px` em `>= 768px` e linha única `<= 56px` em `< 768px`). Em `< 768px`, o `SectionIndex` compacto é renderizado como faixa `position: sticky; top: var(--header-h); z-index: 30` (altura `<= 44px`, nunca fixo no rodapé), definindo uma única variável CSS `--top-chrome-h` (`68px` em `>= 768px`; soma exata `<= 100px` em `< 768px`) aplicada tanto em `html { scroll-padding-top: var(--top-chrome-h) }` quanto no `top` dos palcos `sticky`. Em `>= 768px`, o `SectionIndex` permanece em `position: fixed; right: 12px; top: 50%; z-index: 30` com largura máxima `--index-rail-w` (`<= 44px` em `768px..1439px` exibindo apenas marcadores/ícones de alvo tátil `>= 40px` com `aria-label` e rótulo em hover/foco; rótulos visíveis apenas em `>= 1536px` com largura `<= 144px`), e `<main>` reserva `padding-right: 64px` em `768px..1439px` para garantir zero sobreposição em qualquer viewport. As cenas `ScrollStage3D` permanecem em `z-index: 10` (`< 30` e `< 40`) com altura interna limitada a `max-height: calc(100dvh - var(--top-chrome-h))` para não sofrer corte vertical em `640px`.

---

## H2 — Alta — Cálculo puro de `activeSectionId` e `--p` falha no fim da página, com seções curtas, lacunas e `id` no filho `sticky`

**Evidência (`ARCHITECTURE-SPINE.md`, `AD-13` linha 137 e `AD-14` linha 143).** `AD-13` exige usar `"faixa de referência na viewport em vez de IntersectionObserver com threshold >= 0.5"`, e `AD-14` delega a duas funções puras: `(1)` progresso `--p` `0..1` de cada cena 3D e `(2)` `activeSectionId`. Nenhuma regra matemática, ponto de referência, tratamento de fim de página, desempate ou elemento-âncora (`<section>` externo vs filho `sticky`) é especificada.

**Par em conflito (10.1 `sections/` vs 10.1 `scroll/`).**
- **Armadilha do `id` no palco `sticky`:** Se `sections/` colocar `id={section.id}` no contêiner interno `position: sticky` (onde está o título) em vez de no `<section>` externo (`245vh`), durante toda a rolagem interna da cena `getBoundingClientRect().top` do filho `sticky` fica congelado em `var(--top-chrome-h)` e `scrollIntoView()` sobre o item do `SectionIndex` enquanto o visitante já está na cena rola `0px` (preso no `--p` atual).
- **Fim da página com seção curta (`Engenharia`):** Se a última seção tiver altura `< (1 - refRatio) * innerHeight` (ex.: `480px` numa viewport `1080px`, seguida apenas do `<footer>`), mesmo no fim da página (`scrollY + innerHeight === scrollHeight`) o `top` da última seção fica abaixo da linha/faixa de `30%–40%`. O clique no último item de `SectionIndex` rola até o limite da página, mas `aria-current="location"` fica preso na penúltima seção.
- **Múltiplas seções curtas em `data-stage="static"` e lacunas:** Abaixo de `640px` ou com `prefers-reduced-motion: reduce`, 2 ou 3 seções curtas entram simultaneamente numa `"faixa"` da viewport; uma implementação que pega o primeiro item da faixa e volta ao item 0 quando a referência cai no `margin`/`gap` entre `<section>`s diverge de outra que pega o último `top <= refY`.
- **Fórmula de `--p` desalinhada de `--top-chrome-h`:** Se o cálculo de `--p` usar `(-rect.top) / (rect.height - innerHeight)` enquanto o CSS usa `top: var(--top-chrome-h)`, `--p` não fecha `0..1` nos limites exatos do travamento `sticky`.

**Correção exata proposta no spine (inserir em `AD-14`):**

> Cada entrada de `SECTIONS` vincula o `id` e a `ref` exclusivamente ao elemento `<section>` externo (o trilho completo `245vh`/`210vh` nas cenas 3D, nunca ao filho `position: sticky`). As duas funções puras do hook único obedecem às fórmulas determinísticas: (1) `computeStageProgress({ top, height }, { innerHeight, topOffset }) = clamp(0, 1, (topOffset - top) / Math.max(1, height - (innerHeight - topOffset)))`; (2) `computeActiveSectionId(sections, { innerHeight, topOffset, scrollY, scrollHeight })` fixa a linha de referência `refY = topOffset + (innerHeight - topOffset) * 0.35`, retornando `sections[0].id` quando `scrollY <= 2`, `sections[sections.length - 1].id` quando `scrollY + innerHeight >= scrollHeight - 2` e, nos demais casos, a **última** seção na ordem de `SECTIONS` cujo `top <= refY` (com fallback para `sections[0].id`, imune a lacunas entre seções e a seções curtas simultâneas no modo estático).

---

## H3 — Alta — Normalização de URL omite `/?tab=` na raiz `/`, e clique no `SectionIndex` com `replaceState` + `smooth` + `focus()` entra em conflito

**Evidência (`ARCHITECTURE-SPINE.md`, `AD-13` linha 137; `EXPERIENCE.md` linhas 32–34 e Flow 3).** `AD-13` diz: `"Na montagem inicial, qualquer caminho diferente de / normaliza via window.history.replaceState para / removendo eventual ?tab= legado e preservando demais parâmetros de query (ex.: UTM) e #<sectionId> válido (rolando até a seção na montagem); hashes inválidos não quebram a página"` e `"ao ativar um item rola até a seção (behavior: 'auto' sob prefers-reduced-motion: reduce), atualiza o #hash via replaceState (nunca pushState) e posiciona foco acessível sem ocultar sob o topo fixo (scroll-padding-top)."`.

**Par em conflito (10.1 vs 10.3).**
- **`/?tab=engenharia` na raiz `/`:** A condição literal `"qualquer caminho diferente de /"` não dispara em `https://aureus.guilhermepagio.com.br/?tab=engenharia`. A unidade 10.3-A escreve `if (pathname !== '/')` e mantém `?tab=engenharia` na URL sem rolar para `#engenharia`; 10.3-B normaliza também na raiz `/` removendo `?tab=`, mas se montar `'/' + '?' + params.toString()` após deletar o último parâmetro cria `"/?#..."` com `?` órfão; além disso, o spine não define se `/engenharia` e `/?tab=engenharia` (sem `#hash`) rolam para `#engenharia` ou vão para o topo `/`, nem se hashes inválidos (`/x#nao-existe`) são apagados da barra de endereços ou apenas ignorados na rolagem.
- **Clique em `<a href="#...">` + `focus()` cancelando `smooth` scroll:** Sem `e.preventDefault()` (para cliques normais sem `Ctrl/Cmd/Shift/Alt`), `<a href="#...">` grava uma entrada no histórico (violando `"nunca pushState"`). Com `e.preventDefault()`, chamar `section.scrollIntoView({ behavior: 'smooth' })` seguido de `heading.focus()` **sem `{ preventScroll: true }`** faz o navegador cancelar a rolagem suave no mesmo instante para pular ao foco; se o foco for no `<section tabIndex={-1}>` (`245vh`), desenha foco em um bloco gigante; se for no heading dentro do filho `sticky` sem `preventScroll: true`, salta errado quando a cena está fora da posição inicial.
- **`replaceState` no scroll passivo e `hashchange`:** Se uma unidade atualizar `#hash` via `replaceState` a cada mudança de `activeSectionId` durante a rolagem passiva, o Safari lança `SecurityError` após 100 chamadas em 30s; além disso, sem tratar `hashchange` (ou usar o mesmo helper em links internos), edição manual de `#hash` ou links para seções no rodapé/Hero usam `pushState` nativo.

**Correção exata proposta no spine (substituir os trechos de normalização e ativação de `AD-13`):**

> Na montagem inicial, uma função pura `normalizeLandingUrl(pathname, search, hash)` é executada **independentemente de `pathname === '/'`** sempre que `pathname !== '/'`, existir o parâmetro `tab` na query ou o `hash` não pertencer a `SECTIONS`: (1) o caminho resultante é sempre `/`; (2) todas as ocorrências de `tab` são removidas (omitindo `?` quando não restarem parâmetros e preservando demais parâmetros como UTM na ordem original); (3) na ausência de `#<sectionId>` válido, `/engenharia` ou `?tab=engenharia` mapeia para `#engenharia`, enquanto `/testar`, `?tab=testar`, `?tab=visao-geral`, caminhos desconhecidos e hashes inválidos são normalizados sem `#hash` (removendo hash inválido da URL); (4) quando a URL resultante diferir da atual, aplica `window.history.replaceState` antes da primeira rolagem, e se houver `#<sectionId>` válido na montagem, rola até `<section id>` com `behavior: 'auto'`. No `SectionIndex` e em qualquer link interno `#...`, o `onClick` preserva modificadores (`metaKey || ctrlKey || shiftKey || altKey || button !== 0`), chama `e.preventDefault()`, atualiza somente via `window.history.replaceState(null, '', `/${location.search}#${id}`)` (**proibido** chamar `replaceState` durante o scroll passivo), rola o `<section id>` externo com `scrollIntoView({ block: 'start', behavior: reducedMotion ? 'auto' : 'smooth' })` e move o foco para o heading principal da seção (`h1`/`h2` com `tabIndex={-1}`) usando **`focus({ preventScroll: true })`**; o listener `hashchange` aplica a mesma normalização e rolagem.

---

## H4 — Alta — `vercel.json`: `/:path*` no root `/`, validação de regex e conflito entre testes da Story 10.3 e `headers` da Story 12.3

**Evidência (`ARCHITECTURE-SPINE.md`, `AD-15` linha 149 e `Deferred` linha 286; documentação oficial da Vercel para `@vercel/routing-utils`).** `AD-15` determina: `"aureus-landing-page/vercel.json contém exclusivamente redirects e rewrites (proibidos routes, cleanUrls, trailingSlash e headers até o Épico 12): redirects usa source: "/:path*", has: [{ "type": "host", "value": "^aureus\\.guilhermepagio\\.com$" }], destination: "https://aureus.guilhermepagio.com.br/:path*" e permanent: true ... rewrites usa source: "/((?!assets/|.*\\.[\\w]+$).*)" → "/index.html" ... Testes na Story 10.3 usam Vitest + @testing-library/react ... e validam vercel.json"`. Já `Deferred` (linha 286) posterga `"cabeçalhos de segurança/cache em vercel.json"` para a Story 12.3.

**Par em conflito (10.3 vs 12.3 / plataforma Vercel).**
- **Risco real em `/` (`https://aureus.guilhermepagio.com/`):** Conforme documentação oficial da Vercel sobre wildcards em `vercel.json`/`@vercel/routing-utils`, `source: "/:path*"` tem o conhecido caso em que não casa a raiz vazia `/` (exigindo regra separada `/` + `/:path*` ou `source: "/(.*)"` → `"https://aureus.guilhermepagio.com.br/$1"`). Como a Story 10.3 valida `vercel.json` apenas em Vitest/jsdom sem o roteador real da Vercel, `https://aureus.guilhermepagio.com/` pode retornar `200 OK` na `.com` em produção enquanto subpaths redirecionam!
- **Quebra de contrato entre Story 10.3 e Story 12.3:** Se o teste automatizado da Story 10.3 validar literalmente `"contém exclusivamente redirects e rewrites"` (`Object.keys(vercelJson)` igual a `['redirects', 'rewrites']`), ao implementar a Story 12.3 adicionando `"headers"` de segurança/cache em `vercel.json`, o teste da Story 10.3 passa a quebrar no CI (Story 11.1)!
- **Redirect duplicado no painel da Vercel (Story 12.3):** Ao anexar `.com` ao projeto da Vercel na Story 12.3, se o redirect nativo de domínio da Vercel for ativado junto com `vercel.json`, o painel responde antes de `vercel.json` (podendo emitir `307` ou mascarar a regra versionada); além disso, `rewrites` usando `\\w` dentro de `path-to-regexp` precisa ser validado por parser compatível com Vercel (não apenas por `new RegExp()` do JS, onde a sintaxe de grupos/lookahead diverge de `path-to-regexp`).

**Correção exata proposta no spine (substituir o trecho de `vercel.json` em `AD-15`):**

> `aureus-landing-page/vercel.json` proíbe `routes`, `cleanUrls` e `trailingSlash` e declara obrigatoriamente `redirects` e `rewrites` (permitindo a adição da chave `headers` exclusivamente no Épico 12 / Story 12.3, sem teste na Story 10.3 que bloqueie essa chave futura): `redirects` usa `source: "/(.*)"`, `has: [{ "type": "host", "value": "^aureus\\.guilhermepagio\\.com$" }]`, `destination: "https://aureus.guilhermepagio.com.br/$1"` e `permanent: true` (garantindo `308` tanto para `/` quanto para subcaminhos, preservando query string); `rewrites` usa `source: "/((?!assets/|.*\\.[a-zA-Z0-9]+$).*)"` → `"/index.html"`. Os testes da Story 10.3 validam a sintaxe dos padrões de `vercel.json` contra o contrato de rotas da Vercel (`path-to-regexp`/schema oficial) cobrindo `/`, `/rota?utm=1`, `/assets/missing.js` e `/robots.txt`; na Story 12.3, `.com` é anexado sem redirect automático de painel divergente (deixando o `308` sob controle do `vercel.json`) e `curl -I` valida obrigatoriamente `https://aureus.guilhermepagio.com/` e `https://aureus.guilhermepagio.com/qualquer?utm=1`.

---

## H5 — Alta — Colisão entre `AD-16` (versionamento/tags), `AD-15` (CI/CD exclusivo), `pom.xml`/`package.json` e Branch Protection

**Evidência (`ARCHITECTURE-SPINE.md`, `AD-15`, `AD-16`, `C-3`; `aureus-backend-api/pom.xml` linhas 17 e 149–208; `aureus-frontend-web/package.json` linha 4; `epics.md` Stories 11.1–11.2 e 12.3; `CONTRIBUTING.md`).**
- `aureus-backend-api/pom.xml` hoje declara `<version>0.0.1-SNAPSHOT</version>` sem `<finalName>` em `<build>`; `aureus-frontend-web/package.json` declara `"version": "0.0.0"`.
- `AD-16` usa `"ex.: backend-vX.Y.Z, web-vX.Y.Z, landing-vX.Y.Z"` sem definir se manifestos (`pom.xml`/`package.json`) mudam ou quem dispara o CD.
- `AD-15` exige que CI (11.1) e CD Vercel (12.3) observem **exclusivamente** `aureus-landing-page/**`, enquanto `epics.md` (Story 11.2) torna os checks obrigatórios na `main` e a Story 12.3 dispara CD após merge na `main`.

**Par em conflito (11.1/11.2 vs 12.3 vs `C-3`).**
- **Deadlock de Branch Protection com `paths:` na Story 11.1/11.2:** Se os workflows de `pull_request` usarem filtro `paths: ['aureus-landing-page/**']` / `paths: ['aureus-backend-api/**']` para cumprir o isolamento de `AD-15`, e a Story 11.2 exigir os jobs de backend, app web e landing como status checks obrigatórios na `main`, nenhum PR consegue ser mergeado: um PR só da landing deixa os checks do backend/E2E em `Expected` infinito e vice-versa.
- **Conflito de gatilho de CD (merge na `main` × tags `AD-16` × auto-deploy Vercel):** 12.3-A dispara CD por push na `main` com `paths` (`AD-15`) — e a tag `landing-vX.Y.Z` fica fora do fluxo ou causa segundo deploy; 12.3-B dispara CD por tag `landing-v*` — violando `"observam exclusivamente aureus-landing-page/**"` e arriscando publicar tag fora da `main`; enquanto a integração nativa Git da Vercel (`Root Directory: aureus-landing-page`) dispara deploy automático em todo push na `main` em paralelo ao GitHub Actions.
- **Manifestos divergentes e quebra no `Dockerfile` (`C-3`):** Sem fixar prefixos nominais nem sincronizar manifestos, uma unidade cria `aureus-landing-v1.0.0` deixando `package.json` em `0.0.0`; outra atualiza `pom.xml` para `1.0.0` (trocando `target/backend-0.0.1-SNAPSHOT.jar` para `backend-1.0.0.jar`) e quebra um `Dockerfile` que copie o nome antigo do `.jar`.

**Correção exata proposta no spine (substituir a Rule de `AD-16` e complementar `AD-15`):**

> Em `AD-16`: Cada pacote implantável adota SemVer independente com prefixos de tag **normativos e fixos**: `backend-vX.Y.Z` (`aureus-backend-api/`), `web-vX.Y.Z` (`aureus-frontend-web/`), `landing-vX.Y.Z` (`aureus-landing-page/`), e futuros `mobile-vX.Y.Z` / `desktop-vX.Y.Z` em Flutter com `buildNumber` próprio de loja. Termos como `"V1"`/`"V2"` nomeiam marcos do produto no planejamento, nunca versão única de artefato. A versão declarada em `aureus-backend-api/pom.xml`, `aureus-frontend-web/package.json` (+ `package-lock.json`) e `aureus-landing-page/package.json` (+ `package-lock.json`) é atualizada no PR que prepara a release para `main`; `aureus-backend-api/pom.xml` fixa `<finalName>app</finalName>` (ou equivalente imutável no `Dockerfile` de `C-3`) para que bumps de versão no POM nunca quebrem o empacotamento Docker. Tags Git são criadas **exclusivamente sobre commits já aprovados na `main`**: o CD contínuo de produção (Story 12.3) dispara no `push` para `main` filtrado por diretório do pacote (com auto-deploy Git nativo da Vercel desabilitado ou controlado via *Ignored Build Step* para evitar deploy duplicado com o GitHub Actions), e a tag prefixada registra o marco auditável do release (ou, caso a Story 12.3 opte por CD guiado por tag, exige tag estritamente em commit ancestral da `main`). A compatibilidade cliente-servidor segue exclusivamente `/api/v1` (`AD-1`).

> Em `AD-15` (ao final): Na Story 11.1, o gate de PR na `main` avalia filtros de caminho (`paths-filter`) dentro de jobs que sempre reportam status final conclusivo (ou job agregador único obrigatório na branch protection), impedindo deadlock quando apenas `aureus-landing-page/**` ou apenas app/API é alterado.

---

## H6 — Média — `<StrictMode>`: deadlock de `rAF`, corrida `matchMedia` × `resize` sobre `--p` inline e ambiguidade de `"na raiz"`

**Evidência (`ARCHITECTURE-SPINE.md`, `AD-13` e `AD-14` linha 143).** `AD-13` fixa `<StrictMode>`; `AD-14` exige um único hook de scroll (`scroll` passivo + `resize` com `requestAnimationFrame` e cleanup para `<StrictMode>`) e listeners ao vivo de `matchMedia('(prefers-reduced-motion: reduce)')` e `matchMedia('(min-height: 640px)')` que `"ativam data-stage="static" na raiz ... limpando --p inline e fixando --p: 1 em fluxo natural"`.

**Par em conflito (10.1 vs 10.1).**
- **Deadlock de `rAF` no remount do `<StrictMode>`:** Na primeira desmontagem em dev, se o cleanup remover os listeners sem chamar `cancelAnimationFrame(rafId)` e resetar o controle de frame pendente, a segunda montagem herda a trava de frame pendente e nunca mais agenda atualizações de `--p` ou `activeSectionId`.
- **Corrida `matchMedia` × `resize`:** Ao reduzir a janela abaixo de `640px`, disparam `change` do `matchMedia` e `resize`. Se o hook de `matchMedia` limpa `--p` inline antes de o frame `rAF` do `resize` executar (ou no mount inicial estático), o `rAF` grava `style="--p: 0"` inline, **sobrepondo** a regra CSS `[data-stage="static"] { --p: 1; }` e travando as cartas fechadas. No sentido inverso (`< 640px` → `>= 640px`), `--p` fica ausente até o usuário rolar se a saída do modo estático não recalcular de imediato.
- **Ambiguidade de `"na raiz"`:** Uma unidade aplica `data-stage="static"` em `document.documentElement` (`<html>`) e outra em uma `<div>` dentro de `App.tsx`, quebrando seletores CSS e testes que leem `document.documentElement.dataset.stage` (além de `Element.prototype.scrollIntoView` inexistente no `jsdom`).

**Correção exata proposta no spine (acrescentar em `AD-14`):**

> O atributo `data-stage="static" | "dynamic"` é aplicado exclusivamente em `document.documentElement` (`<html>`), espelhado por `@media (prefers-reduced-motion: reduce), (max-height: 639.98px)` no CSS para cobrir pré-hidratação. O hook único `useLandingScroll` unifica `scroll`, `resize` e ambos os `matchMedia`: no `cleanup` (compatível com `<StrictMode>`), cancela `requestAnimationFrame` e zera o identificador pendente; enquanto o modo estático estiver ativo, o loop `rAF` limpa e **proíbe** escrita inline de `--p` (calculando apenas `activeSectionId`); ao sair do modo estático, dispara recálculo imediato de `--p` e `activeSectionId`. Testes em `jsdom` stubam `matchMedia` e `Element.prototype.scrollIntoView`.

---

## H7 — Média — `overflow-x: clip` restrito só às cenas 3D vaza scroll horizontal em seções planas, e `overflow-x-hidden` quebra `sticky`

**Evidência (`ARCHITECTURE-SPINE.md`, `AD-14` linha 143 e `AD-13` linha 137).** `AD-14` determina: `"html, body e o contêiner raiz mantêm overflow: visible; contenção lateral de cartas rotacionadas aplica overflow-x: clip apenas no contêiner do trilho de cada cena."`.

**Par em conflito (10.1 vs 10.3).**
- Se 10.1 usar a classe utilitária `overflow-x-hidden` (comum no Tailwind) no trilho em vez de `overflow-x-clip`, pela especificação CSS Overflow o eixo Y computa para `overflow-y: auto` e **quebra `position: sticky`** da cena 3D.
- Mantendo `overflow-x: clip` apenas nos trilhos 3D e `overflow: visible` em `html`/`body`/raiz, qualquer estouro horizontal acidental em seções não-3D (`EngineeringCardGrid` com URL/token longo sem `min-w-0` ou `ClosingConversionBanner` em `360px`) propaga para `document.documentElement.scrollWidth > innerWidth`, falhando o critério mobile da Story 10.3.
- Além disso, aplicar `scroll-padding-top` em `body` ou `<main>` em vez de `html` (`:root`) é ignorado por `scrollIntoView()` e âncoras `#` quando o scroller é o documento raiz.

**Correção exata proposta no spine (ajustar `AD-14`):**

> `html`, `body` e `#root` mantêm `overflow: visible`, ficando `scroll-padding-top: var(--top-chrome-h)` exclusivamente em `html`; todas as `<section>` da landing (tanto os trilhos das cenas 3D quanto `ClosingConversionBanner` e `Engineering`) aplicam `overflow-x: clip` (nunca `overflow-x: hidden`, que invalida `position: sticky`), e filhos em flex/grid usam `min-w-0` para assegurar `document.documentElement.scrollWidth <= window.innerWidth` em `< 768px` e `>= 768px`.

---

## H8 — Média — Regra `../aureus-frontend-web/**` no `oxlint` deixa escapar `../../aureus-frontend-web/**` e `@import` CSS; `pre-push` aprova landing quebrada

**Evidência (`aureus-frontend-web/.oxlintrc.json`; `oxlint 1.78.0 --rules` confirmado localmente; `aureus-scripts/run-unit-tests.sh` linhas 34–35; `.githooks/pre-push`; `AD-12` linha 131).** `AD-12` afirma: `"regra de lint bloqueia ../aureus-frontend-web/**"` e `"aureus-scripts/run-unit-tests.sh permanece restrito a backend e frontend web"`. Porém, `oxlint` não verifica CSS (`@import`) e arquivos dentro de `src/sections/` ou `src/scroll/` (dois níveis abaixo de `aureus-landing-page/`) importam o app via `../../aureus-frontend-web/...`, que não casa o prefixo único `../`. Ademais, o hook `.githooks/pre-push` chama apenas `run-unit-tests.sh` — ou seja, alterações quebradas em `aureus-landing-page/` passam no `pre-push` local sem rodar `lint`/`test`/`build` da landing.

**Correção exata proposta no spine (ajustar `AD-12`):**

> A regra `no-restricted-imports` no `.oxlintrc.json` da landing bloqueia o padrão amplo `["**/aureus-frontend-web/**", "*aureus-frontend-web*"]` (não apenas `../aureus-frontend-web/**`), complementada por um teste automatizado em `npm test` que falha se qualquer arquivo em `src/**`, `index.html` ou CSS contiver referência a `aureus-frontend-web`. `aureus-scripts/run-unit-tests.sh` permanece rápido para backend e frontend web por padrão, aceitando flag opcional `--with-landing` (e `.githooks/pre-push` executa a validação da landing automaticamente sempre que houver alterações pendentes em `aureus-landing-page/`).

---

## H9 — Baixa — `SECTIONS` sem lista fechada de `id`s públicos nem papel explícito do `ClosingConversionBanner`

**Evidência (`ARCHITECTURE-SPINE.md`, `AD-13` linha 137 e `Deferred` linhas 283–284).** `AD-13` diz que `SECTIONS` é fonte única dos `id`s e que os `#<sectionId>` aparecem nas URLs compartilháveis, mas relega a divisão das seções para o SPEC (`Deferred` linha 283). Como o `ClosingConversionBanner` (Cena 4 em `EXPERIENCE.md`) fica entre a Cena 3 (`Categorias`) e `Engenharia`, se uma unidade o incluir como entrada separada em `SECTIONS` e outra o embutir na cena anterior ou fora de `SECTIONS`, os links `#...` públicos, a contagem de itens no `SectionIndex` e o foco/scroll-spy de fim de página divergem entre o código e os testes da Story 10.3.

**Correção exata proposta no spine (acrescentar em `AD-13`):**

> O catálogo `SECTIONS` possui exatamente 4 entradas na ordem visual da página (`visao-geral`, `parcelamento`, `categorias`, `engenharia`), ficando `ClosingConversionBanner` como fechamento comercial imediatamente anterior a `engenharia` sem entrada própria no `SectionIndex` (ou, se promovido a seção própria no `SPEC.md`, fechado lá como lista imutável antes da implementação das Stories 10.1 e 10.3 para preservar compatibilidade perpétua das âncoras `#`).

---

## H10 — Baixa — Caminhos de assets no `index.html` em subpaths pré-normalização e `run-security-audit.sh` omitindo a landing e engolindo falhas

**Evidência (`aureus-scripts/run-security-audit.sh` linhas 40 e 134–140; `AD-15` linha 149; `Deferred` linha 288).**
1. Em `AD-15`, se `index.html` referenciar `./favicon.svg` (relativo) ao acessar `/sub/rota` antes do `replaceState`, o browser solicita `/sub/favicon.svg` (que cai em `404` pela exclusão de extensões em `vercel.json`).
2. `run-security-audit.sh` aponta apenas para `aureus-frontend-web` e, quando `AUDIT_BACKEND=true` (padrão), não aborta nem propaga o código de erro quando `npm audit` falha (`if [ "${AUDIT_BACKEND}" = false ]; then exit "${EXIT_CODE}"; fi`). Se a Story 11.1 confiar no script atual para cobrir os pacotes npm, `aureus-landing-page/` fica sem auditoria de CVEs e vulnerabilidades do frontend passam despercebidas.

**Correção exata proposta no spine (acrescentar em `AD-15` e `Deferred` linha 288):**

> Em `AD-15`: `index.html` referencia apenas caminhos absolutos na raiz (`/favicon.svg`, `og:image:width="1200"`, `og:image:height="630"`, `og:image:alt`) com `base: '/'` no Vite. Em `Deferred` (linha 288): a Story 11.1 estende `aureus-scripts/run-security-audit.sh` para auditar também `aureus-landing-page/` (`npm audit`) e propagar corretamente falha de `npm audit` mesmo quando a auditoria backend também estiver habilitada.
