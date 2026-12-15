# Revisão Independente (Reviewer Gate — Rubric Walker): Épico 10 (Pivô Landing Page + AD-16)

- **Alvo:** `_bmad-output/planning-artifacts/architecture/architecture-projeto-aureus-docs-2026-08-14/ARCHITECTURE-SPINE.md` (`AD-12` a `AD-16`, `Consistency Conventions`, `Stack`, `Structural Seed`, `Capability → Architecture Map` e `Deferred`)
- **Contexto verificado:**
  - `_bmad-output/planning-artifacts/architecture/architecture-projeto-aureus-docs-2026-08-14/.memlog.md` (linhas 47–53: pivô pós-simulador, `aureus-landing-page/` autônoma via `create-vite 9.4.0`, página única rolável com índice lateral e `AD-16`)
  - `epics.md` (`UX-DR19`, `FR61`, Épicos 10–12), `roteiro-epicos-v1-finalizacao.md` (Bloco 3), `ux-designs/ux-aureus-landing-2026-12-08/` (`DESIGN.md`, `EXPERIENCE.md`), `SPEC-epico-8`
  - Arquivos e tooling reais: `aureus-backend-api/pom.xml`, `aureus-frontend-web/` (`package.json`, `src/index.css`, `tsconfig.app.json`, `.oxlintrc.json`), `aureus-scripts/run-unit-tests.sh`, `.githooks/pre-push`, `lint_spine.py`, `oxlint 1.78.0`, `@vercel/routing-utils 6.6.2`, `create-vite 9.4.0` e registry npm em Node `v24.14.1`
- **Data da revisão:** 2026-12-14
- **Veredito:** **REQUER REVISÃO antes de aprovar o gate** — o pivô arquitetural eliminou os acoplamentos que geravam risco de build/CSS com `aureus-frontend-web/`, mas a revisão identificou **1 achado `critical`** (regra de redirect `/:path*` em `AD-15` não casa a raiz `/` na Vercel), **2 achados `high`** (regra de lint em `AD-12` não bloqueia imports de subpastas/CSS e `AD-16` não fixa manifestos, prefixos normativos nem gatilho de CD) e **3 achados `medium`** (escopo de path no CI vs branch protection, ambiguidade sobre `"topo fixo"` / `preventDefault()` / `@supports` em `AD-13`–`AD-14`, e lacunas residuais de sincronização em `Deferred`).

---

## Avaliação por Critério do Checklist

### 1. Pontos reais de divergência para o nível abaixo (histórias da landing e CI/CD)

O spine fecha bem o núcleo da landing estática desacoplada: pacote autônomo via `create-vite` sem workspaces (`AD-12`), página única com catálogo `SECTIONS` e normalização via `replaceState` (`AD-13`), loop único passivo rAF gravando `--p` e `activeSectionId` com degradação estática via `matchMedia` (`AD-14`) e metadados SEO estáticos em `index.html` (`AD-15`).

Contudo, **quatro pontos concretos permitem divergência entre histórias ou falham em produção**:

1. **Redirect `.com` → `.com.br` com `source: "/:path*"` falha na raiz `/` e em trailing slashes (`AD-15`, `Critical-1`):** validado diretamente com `@vercel/routing-utils@6.6.2`, `"source": "/:path*"` compila para `^(?:/((?:[^/]+?)(?:/(?:[^/]+?))*))?$` e retorna `null` para `/` e `/engenharia/`. A entrada principal `https://aureus.guilhermepagio.com/` não sofreria `308` via `vercel.json`.
2. **Governança prática de versionamento vs gatilho de CD (`AD-16`, `High-1`):** `AD-16` cita prefixos apenas como exemplo (`ex.:`), não indica em quais arquivos vive a versão (`pom.xml` hoje `0.0.1-SNAPSHOT`, `package.json` hoje `0.0.0`) e não esclarece se a Story 12.3 dispara deploy por merge na `main` (como prevê `epics.md`) ou por tag SemVer (`landing-v*`, `web-v*`, `backend-v*`).
3. **CI path-scoped em `AD-15` vs checks obrigatórios na `main` (`Story 11.1`/`11.2`, `Medium-1`):** declarar que o CI (`Story 11.1`) observa *exclusivamente* `aureus-landing-page/**` sem distinguir disparo de workflow de execução condicional de job leva a travamento de PRs de backend/app se o check da landing for marcado como obrigatório na `main` (`Story 11.2`).
4. **Existência de barra superior fixa (`AD-13`, `Medium-2`):** `AD-13` remove a barra de abas (`"sem barra de abas no topo"`), mas exige `"sem ocultar sob o topo fixo (scroll-padding-top)"` sem registrar nenhum header no `Structural Seed` nem esclarecer se há `LandingTopBar` reduzida (logo + CTA `.dev`) ou se o indicador compacto mobile fica fixo no topo — afetando `scroll-padding-top`, `top` do palco `sticky` (`AD-14`) e posicionamento de CTA.

### 2. Executabilidade e verificabilidade das Rules (`AD-12`–`AD-16`)

- **Passam com folga:** `lint_spine.py` (`ok: true`, `0` achados); em `AD-14`, loop único com duas funções puras testáveis, degradação ao vivo via `matchMedia`, limpeza de `--p` inline e `overflow: visible` no ancestral + `overflow-x: clip` por trilho; em `AD-15`, regex de `rewrites` `"/((?!assets/|.*\\.[\\w]+$).*)"` testada e confirmada para `/`, `/engenharia`, `/engenharia/` e exclusão de `/assets/*` e arquivos com extensão.
- **Lacunas de executabilidade:**
  - `AD-12` (`High-2`): `"regra de lint bloqueia ../aureus-frontend-web/**"` **não funciona** para arquivos dentro de `src/` ou `src/sections/` (comprovado com `oxlint 1.78.0`: `import ... from "../../../aureus-frontend-web/src/App"` passa com 0 erros e 0 avisos porque `no-restricted-imports` casa a string literal, não o caminho resolvido). Também não cobre `@import` em CSS nem `fetch('/api/...')`, `localStorage`, `sessionStorage`, `IndexedDB`, `document.cookie` ou `react-router-dom`.
  - `AD-13` (`Medium-2`): `<a href="#...">` combinado com `"atualiza o #hash via replaceState (nunca pushState)"` só é executável se o handler de clique chamar `e.preventDefault()` (senão o browser empurra entrada no histórico nativamente) e o alvo tiver `tabIndex={-1}` para receber foco programático.
  - `AD-14` (`Medium-2`): permitir `animation-timeline` via `@supports` sem exigir sua neutralização quando `data-stage="static"` (ou garantia de não competir com `transform`/`opacity` de `--p`) permite regressão silenciosa em viewports `< 640px` em browsers com suporte (ex.: Chromium).
  - `AD-15` (`Critical-1`): `source: "/:path*"` não casa `/` no compilador da Vercel.
  - `AD-16` (`High-1`): exemplos não normativos (`ex.:`), ausência de fonte da versão nos manifestos e regra conceitual de retrocompatibilidade `/api/v1` sem mecanismo de verificação nem remessa clara da automação para o Épico 12.

### 3. Análise de `Deferred`

- Os detalhes de implementação adiados da landing (nomes de componentes internos, subdivisão de `SECTIONS`, curvas `--p`, arte `og-image.png`, visual do indicador `< 768px`, casos Vitest) e a transferência do simulador `/demonstracao/*` para épico pós-V1 em `aureus-frontend-web/` não geram divergência entre histórias do Épico 10 — desde que a ambiguidade sobre o `"topo fixo"` de `AD-13` seja fechada antes da spec.
- **Lacuna de sincronização (`Medium-3`):** `Deferred` (linha 284) lista corretamente `epics.md` (antiga `Story 10.2` e `aureus-landing-web`) e `ux-aureus-landing-2026-12-08/` como pré-requisito antes do `bmad-spec`, mas omite `roteiro-epicos-v1-finalizacao.md` (Bloco 3 passos 1–2 ainda descrevem `aureus-landing-web/` e simulador 1:1) e as citações residuais ao simulador em `epics.md` (`FR61`, `UX-DR19`, `Epic List` e cabeçalho do `Epic 10`). Além disso, a operação de release/tagging de `AD-16` não aparece nem decidida nem explicitada em `Deferred` (Épico 12).

### 4. Conformidade com `AD-1..AD-11` e `C-1..C-3`

- **`C-2`, `C-3` e `AD-1`–`AD-11` preservados:** o isolamento de `aureus-e2e/` e a proibição de npm workspaces na raiz (`AD-10`) seguem intactos; `AD-12` alinha `--breakpoint-md: 768px` ao Épico 8; `AD-1` (`/api/v1`) é reforçado por `AD-16`; `AD-5`–`AD-7` não são tocados pela landing sem backend/auth/storage.
- **Tensões pontuais:**
  - `C-1` (contrato técnico único): tensionado enquanto `companions:` (linhas 22–23) e `Capability Map` (linha 274) apontam para `DESIGN.md` da landing ainda pré-pivô (mitigado apenas pelo aviso de pré-requisito em `Deferred` linha 284) e enquanto `AD-16` deixa prefixos e fluxo de CD ambíguos.
  - `AD-7` vs `AD-16`: `AD-16` cita compatibilidade de contrato `/api/v1` com futuros clientes Flutter sem explicitar que a extensão do transporte de autenticação além do cookie `AUREUS_SESSION` (`AD-7`) pertence ao futuro épico nativo e não altera a V1 web.

### 5. Cobertura de `FR61`, `UX-DR19` e escopo pós-pivô do `.memlog.md`

- Todas as decisões pós-pivô registradas no `.memlog.md` (linhas 47–53) estão refletidas: `aureus-landing-page/` autônoma via `create-vite 9.4.0`, zero simulador, página única rolável (cenas comerciais 3D + Engenharia), `SectionIndex` scroll-spy via loop único rAF, SEO/OG estático, redirect `.com` → `.com.br` e `AD-16`.
- A `Stack` (linha 190) foi conferida no registry npm e no tarball do `create-vite@9.4.0`: versões exatas (`React ^19.3.1`, `TypeScript ~7.0.2`, `Vite ^8.4.0`, `@vitejs/plugin-react ^6.3.0`, `@tailwindcss/vite ^4.3.5`, `lucide-react ^1.91.0`, `oxlint ^1.94.0`, `Vitest ^5.1.2`, `@testing-library/react ^16.3.3`, `@testing-library/dom ^10.4.2`). Único ajuste de compatibilidade observado: `jsdom@31.3.0` declara `engines.node` `^22.22.2 || ^24.15.0 || >=26.0.0`, acima do Node `v24.14.1` deste ambiente (`Low-1`).

### 6. Completude do Envelope Operacional

- **Decidido ou explicitamente adiado:** ambientes locais, testes rápidos, E2E, landing estática (sem backend/auth/env vars), provedor Vercel com projeto separado e domínios `.com.br`/`.com` (com `www.` e `*.vercel.app` fora de escopo), `curl -I` pós-deploy, headers de segurança/cache em `vercel.json`, workflow CI (Épico 11) e KVM1/CD (Épico 12).
- **Lacuna:** a dimensão de **operação de versionamento/release (`AD-16`)** está incompleta — não define como tags por pacote, bump de manifestos e deploy contínuo na `main` (`Story 12.3`) se relacionam, nem remete essa automação explicitamente a `Deferred` (Épico 12). Também falta mencionar fixação de Node `24.x` nas configurações do projeto Vercel (Épico 12).

---

## Achados Detalhados

### [CRITICAL-1] Regra de `redirects` em `vercel.json` (`source: "/:path*"`) não casa a raiz `/` nem caminhos com trailing slash (`AD-15`)

- **Evidência verificada:** Executando `getTransformedRoutes` de `@vercel/routing-utils@6.6.2` sobre a especificação literal de `AD-15` (`"source": "/:path*"`, `"destination": "https://aureus.guilhermepagio.com.br/:path*"`), a saída compilada é:
  - `src: "^(?:/((?:[^/]+?)(?:/(?:[^/]+?))*))?$"`
  - Em teste direto com essa regex em Node 24, `"/"`, `"/engenharia/"` e `"/a/b/"` retornam `null` (não casam); apenas caminhos sem trailing slash como `"/engenharia"` casam.
- **Impacto:** O acesso principal `https://aureus.guilhermepagio.com/` (e URLs com `/` final) não receberia o redirect `308` via `vercel.json`, deixando o domínio `.com` responder diretamente sem redirecionar para o canônico `.com.br` na camada declarada pela Story 10.3.
- **Correção sugerida:** Alterar `AD-15` para usar `"source": "/(.*)"` com `"destination": "https://aureus.guilhermepagio.com.br/$1"` (compila em `@vercel/routing-utils` para `^(?:/(.*))$`, casando `/`, `/engenharia` e `/engenharia/` com preservação de query string) — ou o par explícito `"source": "/"` + `"source": "/:path*"`.

### [HIGH-1] `AD-16` não fixa manifestos canônicos, prefixos normativos de tag nem relação com o gatilho de CD (`Story 12.3`)

- **Evidência:**
  - `AD-16` (linha 155) usa `"(ex.: backend-vX.Y.Z, web-vX.Y.Z, landing-vX.Y.Z, e futuros mobile-vX.Y.Z / desktop-vX.Y.Z)"` em caráter exemplificativo, sem fixar nomes normativos nem manifestos de origem (`aureus-backend-api/pom.xml` em `0.0.1-SNAPSHOT`, `aureus-frontend-web/package.json` em `0.0.0`, `aureus-landing-page/package.json` em `0.0.0`).
  - `epics.md` (`Story 12.3`, linhas 1023–1025) descreve o CD disparando a cada merge aprovado na `main`, e `AD-15` afirma que o CD Vercel observa `aureus-landing-page/**`, enquanto `AD-16` introduz SemVer independente e tags Git por pacote sem dizer se produção implanta por push na `main` (sendo tags apenas marcos opcionais/de release) ou por tag, nem delegar essa mecânica ao Épico 12 em `Deferred`.
- **Correção sugerida:**
  1. Remover `"ex.:"` de `AD-16`, fixando exatamente os prefixos de tag (`backend-vX.Y.Z`, `web-vX.Y.Z`, `landing-vX.Y.Z`, e futuros `mobile-vX.Y.Z`/`desktop-vX.Y.Z`) e a fonte canônica de versão de cada pacote (`pom.xml` e `package.json`).
  2. Definir (ou explicitar em `Deferred` para o Épico 12) que o CD da `main` continua disparando por pacote modificado (sem exigir tag a cada merge, ou definindo explicitamente política de bump/tag) e como será verificada a retrocompatibilidade `/api/v1` vs `/api/v2`.

### [HIGH-2] Regra de lint `../aureus-frontend-web/**` em `AD-12` é ineficaz em subpastas de `src/` e não cobre CSS nem APIs proibidas

- **Evidência verificada:** Testando `oxlint` `1.78.0` com `"no-restricted-imports": ["error", { "patterns": ["../aureus-frontend-web/**"] }]`, um arquivo dentro de `src/sections/` importando `"../../../aureus-frontend-web/src/App"` passa com **0 warnings e 0 errors** porque o padrão é comparado à string do import e não ao caminho resolvido. Só `"**/aureus-frontend-web/**"` bloqueou o import. Adicionalmente, `oxlint` não analisa `@import` em `src/index.css` e a proibição de `/api`, `localStorage`, `sessionStorage`, `IndexedDB`, cookies e `react-router-dom` fica sem mecanismo verificável declarado.
- **Correção sugerida:** Em `AD-12`, exigir `"**/aureus-frontend-web/**"` e `"react-router-dom"` em `no-restricted-imports` + `no-restricted-globals` (`localStorage`, `sessionStorage`, `indexedDB`) no `oxlint`, e acrescentar verificação automatizada (em `npm test` ou script de build) sobre `src/**` (incluindo `.css`) barrando referências a `aureus-frontend-web`, `/api/` e `document.cookie`.

### [MEDIUM-1] Escopo de path do CI (`AD-15`) pode bloquear PRs em branch protection (`Story 11.1` / `Story 11.2`)

- **Evidência:** `AD-15` exige que `CI (Story 11.1: lint, test, build) ... observam exclusivamente aureus-landing-page/**`, enquanto `Story 11.2` (`epics.md`) e `Deferred` (linha 288) instituem status checks obrigatórios na `main`. Se o workflow da landing usar `on.pull_request.paths: ['aureus-landing-page/**']` e for configurado como required check, PRs que alteram apenas `aureus-backend-api/` ou `aureus-frontend-web/` nunca recebem o status e ficam travados no GitHub.
- **Correção sugerida:** Esclarecer em `AD-15` que o filtro de caminho no **CI** da Story 11.1 controla a execução condicional dos passos/build da landing dentro do PR Gate (garantindo que o check obrigatório não trave PRs sem mudanças na landing e que alterações em `.github/workflows/**` também o acionem), enquanto a observação exclusiva para **deploy** na Vercel pertence ao CD (`Story 12.3`).

### [MEDIUM-2] Ambiguidade sobre `"topo fixo"`, clique sem `pushState` em `SectionIndex` (`AD-13`) e `@supports (animation-timeline)` (`AD-14`)

- **Evidência:**
  - `AD-13` suprime a barra de abas (`"sem barra de abas no topo"`), mas menciona `"sem ocultar sob o topo fixo (scroll-padding-top)"`; porém nem `AD-13`, nem `Structural Seed` (linhas 231–261), nem `Capability Map` definem se existe cabeçalho fixo/sticky (ex.: logo + CTA `.dev`) ou se o indicador compacto `< 768px` ocupa o topo fixo.
  - Em `AD-13`, links `<a href="#...">` com atualização de hash via `replaceState (nunca pushState)` necessitam `e.preventDefault()` explícito no handler e `tabIndex={-1}` nos alvos de seção/heading para mover foco programático.
  - Em `AD-14`, `"animation-timeline permitido apenas como melhoria progressiva atrás de @supports"` não restringe sua desativação sob `[data-stage="static"]`, permitindo conflito com `data-stage="static"` em janelas `< 640px` ou competição com `calc()` sobre `--p` em navegadores com suporte.
- **Correção sugerida:** Explicitar em `AD-13` (e no `Structural Seed`) a presença ou ausência de barra superior fixa (`LandingTopBar` sem abas vs topo livre), registrar `e.preventDefault()` + `tabIndex={-1}` para `SectionIndex`, e em `AD-14` exigir que qualquer uso de `@supports (animation-timeline: ...)` seja desativado em `[data-stage="static"]` e não dispute propriedades com `--p` (ou remover a exceção).

### [MEDIUM-3] Lista de sincronização pré-`bmad-spec` em `Deferred` omite `roteiro-epicos-v1-finalizacao.md` e trechos residuais de `epics.md`

- **Evidência:** `Deferred` (linha 284) cita apenas `epics.md` (`Story 10.2` e `aureus-landing-web`) e `ux-aureus-landing-2026-12-08/` antes do `SPEC.md`, deixando sem menção `roteiro-epicos-v1-finalizacao.md` (Bloco 3 passos 1–2 ainda descrevem `aureus-landing-web/` e simulador 1:1) e os enunciados pré-pivô em `epics.md` (`UX-DR19` linha 110, `FR61` linha 180, `Epic List` linha 196 e introdução do `Epic 10` linhas 911–913). Além disso, `Capability Map` (linha 274) já vincula `DESIGN.md da landing` antes da atualização.
- **Correção sugerida:** Incluir explicitamente `roteiro-epicos-v1-finalizacao.md` (Bloco 3) e `FR61`/`UX-DR19`/`Epic 10` em `Deferred` linha 284, deixando claro que `DESIGN.md` da landing só passa a reger após esse alinhamento.

### [LOW] Ajustes menores (não bloqueantes)

- **`jsdom ^31.3.0` vs Node `v24.14.1` (`Stack`, linha 190):** `jsdom@31.3.0` declara `engines.node` `^22.22.2 || ^24.15.0 || >=26.0.0`, acima do `v24.14.1` local (enquanto `aureus-frontend-web` usa `jsdom ^29.1.1`, que aceita `>=24.0.0`). Pode gerar `EBADENGINE` localmente se Node `24` não estiver em `>=24.15.0`.
- **Hook `.githooks/pre-push` e `run-unit-tests.sh` (`AD-12`):** Como `AD-12` mantém `run-unit-tests.sh` restrito a backend e frontend web, pushes que alterem só `aureus-landing-page/` não rodam validação local pelo `pre-push` (decisão coerente com a independência, mas merece nota explícita ou verificação manual/opcional antes de PR).
- **Normalização inicial de `#<sectionId>` e `?tab=` (`AD-13`):** Esclarecer que o scroll para `#<sectionId>` na montagem inicial também usa `behavior: 'auto'` sob `prefers-reduced-motion: reduce`, e confirmar que `?tab=engenharia` (antigo Flow 3) é intencionalmente descartado para `/` (ou redirecionado para `#engenharia`, se desejado).
- **Runtime Node na Vercel (`AD-15` / `Deferred` Épico 12):** Fixar `Node 24.x` em `engines` ou na configuração do projeto Vercel no Épico 12 (`Story 12.3`).
- **`AD-16` vs `AD-7` (futuro Flutter):** Registrar que o transporte de autenticação de futuros clientes nativos Flutter (fora da V1, hoje `AD-7` exige cookie `AUREUS_SESSION`) não flexibiliza `AD-7` para a SPA web.
- **Documentação humana (`aureus-docs/`):** `aureus-docs/por-que-o-projeto-e-assim.md` ainda lista apenas as 4 pastas iniciais `aureus-*` e trata V1/V2 de forma monolítica; considerar atualização pós-implementação em Épico 10 ou 12 alinhando `aureus-landing-page/` e `AD-16`.
