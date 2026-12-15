# Review — Versão e Realidade (AD-12 a AD-16 e Stack Landing, Épico 10)

Lente: cada decisão comprometida foi verificada na web, no registro npm ou por execução real, e não assumida de memória.
Spine revisado: `ARCHITECTURE-SPINE.md` (`status: final`, `updated: "2026-12-13"`). O spine não foi editado.

Legenda: **CONFIRMADO** (fonte oficial web, `npm view` ou inspeção do tarball npm), **CONFIRMADO-LOCAL** (lido no repositório local), **EXPERIMENTO** (executado em ambiente isolado fora do repositório), **NÃO CONFIRMADO**.

## Veredito

As decisões AD-12 a AD-16 e a linha Landing da tabela Stack estão quase todas alinhadas com as versões e comportamentos reais, mas há **1 falha alta no redirect da Vercel** (`source: "/:path*"` não casa com a raiz `/`) e **2 riscos médios** (`jsdom ^31.3.0` exige Node `>=24.15.0` acima do `v24.14.1` local, e a regra de lint `../aureus-frontend-web/**` no Oxlint não bloqueia imports de subpastas como `../../aureus-frontend-web/...`).

## Achados

### F1 — ALTA — `redirects` com `source: "/:path*"` em `vercel.json` (AD-15) não casa com a raiz `/` nem com barra final

- **O que o spine diz:** AD-15 especifica `redirects` com `source: "/:path*"`, `has: [{ "type": "host", "value": "^aureus\\.guilhermepagio\\.com$" }]`, `destination: "https://aureus.guilhermepagio.com.br/:path*"` e `permanent: true`.
- **Realidade (`EXPERIMENTO` com `@vercel/routing-utils@6.6.2` / `path-to-regexp@6.1.0` e `6.3.0` + `CONFIRMADO` na documentação da Vercel):** `sourceToRegex` na Vercel compila com `strict: true`, transformando `"/:path*"` em `^(?:/((?:[^/]+?)(?:/(?:[^/]+?))*))?$`. Essa regex exige ao menos um segmento após a barra: **retorna `false` para `"/"`** e **`false` para `"/sobre/"`**, casando apenas com `"/sobre"`, `"/a/b"`, etc. A própria documentação/base de conhecimento da Vercel alerta que `/:path*` não casa com a raiz `/` (onde `https://aureus.guilhermepagio.com/` ficaria em `200` sem redirecionar).
- **O que funciona no mesmo rule:** `permanent: true` gera `status: 308`; `has` com `"^aureus\\.guilhermepagio\\.com$"` casa `.com` (`true`) e rejeita `.com.br` (`false`, sem loop); query string é preservada por padrão (confirmado na doc oficial `vercel.com/docs/redirects` e no `replaceSegments` do `@vercel/routing-utils`).
- **Correção sugerida:** trocar em AD-15 para `source: "/:path(.*)"` com `destination: "https://aureus.guilhermepagio.com.br/:path"` (ou `source: "/(.*)"` com `destination: "https://aureus.guilhermepagio.com.br/$1"`). Ambos compilam no `@vercel/routing-utils@6.6.2` para `^(?:/(.*))$` → `https://aureus.guilhermepagio.com.br/$1` (`status: 308`) e casam `/`, `/sobre`, `/sobre/` e `/a/b` em uma única regra (alternativamente, usar duas regras explícitas para `"/"` e `"/:path+"`).

### F2 — MÉDIA — `jsdom ^31.3.0` exige Node `>= 24.15.0`, acima do Node `v24.14.1` deste ambiente (AD-12 / Stack)

- **Realidade (`CONFIRMADO` no npm + `EXPERIMENTO`):** `jsdom@30.0.0` até `31.3.0` (e sua dependência `w3c-xmlserializer@6.0.0`) declaram `engines.node: "^22.22.2 || ^24.15.0 || >=26.0.0"`. Este ambiente local roda **`v24.14.1`** (`npm 11.19.0`). Ao rodar `npm install -D vitest @testing-library/react @testing-library/dom jsdom` sem fixar versão, o `npm` instalou **`jsdom@^29.1.1`** (mesma versão já usada em `aureus-frontend-web/package.json`, cujo `engines` aceita `>=24.0.0`). Ao instalar explicitamente `jsdom@^31.3.0`, o `npm` emitiu `npm warn EBADENGINE Unsupported engine` (apesar de o teste no Vitest ter rodado normalmente porque `engine-strict` está `false`). No upstream, Node 24 LTS já está em `v24.24.0`, e tanto GitHub Actions (`24.x`) quanto Vercel (`24.x`) entregam `>=24.15.0`.
- **Correção sugerida:** registrar `Node >= 24.15.0` (atualizar o Node 24 LTS local e fixar `.nvmrc`/`engines` na landing) ao adotar `jsdom@^31.3.0`, ou alinhar com `jsdom@^29.1.1` (como em `aureus-frontend-web/`) caso o ambiente local permaneça em `24.14.1`.

### F3 — MÉDIA — Regra literal `../aureus-frontend-web/**` no Oxlint (AD-12) não bloqueia imports de subpastas

- **O que o spine diz:** AD-12 exige `(regra de lint bloqueia ../aureus-frontend-web/**)`.
- **Realidade (`EXPERIMENTO` com `oxlint@1.97.0`):** `no-restricted-imports` existe nativamente no Oxlint e aceita `patterns` estilo gitignore, no qual `*` não atravessa `/`. Configurando `"patterns": ["../aureus-frontend-web/**"]`, o Oxlint bloqueou `import ... from '../aureus-frontend-web/src/foo'`, mas **deixou passar sem erro nem aviso** `import ... from '../../aureus-frontend-web/src/foo'` — que é exatamente a profundidade relativa a partir de `src/App.tsx` (ou `../../../` em `src/sections/` e `src/scroll/`). Além disso, o Oxlint não inspeciona `@import` em arquivos `.css`.
- **Correção sugerida:** configurar `"patterns": ["**/aureus-frontend-web/**"]` em `.oxlintrc.json` (confirmado bloqueando qualquer nível `../`, `../../`, `../../../` em `oxlint@1.97.0`), e complementar a Story 10.3 com verificação simples em `.css` caso se queira barrar `@import` externo também em CSS.

### F4 — BAIXA — Detalhes práticos do starter `create-vite 9.4.0`, `tsconfig.app.json` e `vitest 5.x`

- **Prompt interativo do `create-vite 9.4.0` (`CONFIRMADO` no tarball):** em terminal interativo (TTY), `npm create vite@latest aureus-landing-page -- --template react-ts` ainda pergunta o linter (`Oxlint` vs `ESLint` — escolher `ESLint` faz downgrade do `typescript` para `~6.0.3`!), se deseja `Vite DevTools` e instalação imediata. Para automação determinística, usar `--no-interactive`.
- **`tsconfig.app.json` (`CONFIRMADO` no tarball + `EXPERIMENTO` com `typescript@7.0.2`):** o template `react-ts` do `create-vite@9.4.0` traz `"include": ["src"]` **sem** `"exclude"` e contém comentários JSONC (`/* ... */`). Sem `"exclude"`, `tsc -b` tipo-checa arquivos de teste em `src/` com `noUnusedLocals`/`noUnusedParameters` e `types: ["vite/client"]` (e falhou no experimento com `TS6133` quando o teste tinha símbolo não usado/auxiliar de teste). Adicionando `"exclude": ["src/**/*.test.ts", "src/**/*.test.tsx", "src/**/*.spec.ts", "src/**/*.spec.tsx"]` (como em `aureus-frontend-web/tsconfig.app.json`), `tsc -b && vite build` concluiu com saída 0 usando o compilador nativo TypeScript 7.0.2.
- **Lacunas na linha Stack:** a célula lista `React ^19.3.1` omitindo `react-dom ^19.3.1`, `@types/react ^19.3.0`, `@types/react-dom ^19.3.0` e `@types/node ^26.6.6` (que o `create-vite@9.4.0` instala por padrão em `devDependencies`). Vale ao menos incluir `React / React DOM ^19.3.1` para consistência com a linha de `aureus-frontend-web`.
- **Vitest 5.1.2 (`CONFIRMADO` no tarball):** `clearMocks` passou a ser `true` por padrão (`defaults.B1FCaFfh.js:57`), limpando o histórico de chamadas de `vi.fn()` antes de cada teste (atenção ao stubar `window.matchMedia` fora de `beforeEach`). Caso se adicione `@testing-library/jest-dom`, a versão compatível com Vitest 5 é `^8.0.0` (`peerDependencies.vitest: ">=5 <6"`).

### F5 — BAIXA — Efeito colateral de `overflow-x: clip` no Safari iOS 16–18

- **`CONFIRMADO` (web / especificação CSS Overflow 3):** diferentemente de `overflow-x: hidden` (que computa `overflow-y: auto` e cria um scroll container que quebra `position: sticky`), `overflow-x: clip` com `overflow-y: visible` mantém `clip`/`visible` e **não** cria scroll container, preservando `position: sticky` em Chrome 90+, Firefox 81+ e Safari 16+.
- **Ressalva prática:** há relatos conhecidos no Safari iOS 16–18 de *sub-pixel jitter* (tremor de 1–2 px) em elementos `position: sticky` quando o ancestral tem `overflow-x: clip` combinado com `display: flex`/`grid`. Recomenda-se não aplicar `overflow-x: clip` no mesmo elemento `flex`/`grid` do palco sticky e, se observar tremor em dispositivo iOS real, promover o bloco sticky com `transform: translateZ(0)` (ou `will-change: transform`).

## Verificações por item pedido

| Item | Resultado |
| --- | --- |
| (a) `create-vite@latest` é `9.4.0`; versões `react ^19.3.1`, `react-dom ^19.3.1`, `typescript ~7.0.2`, `vite ^8.4.0` (`8.4.2`), `@vitejs/plugin-react ^6.3.0` (`6.3.1`), `oxlint ^1.94.0` (`1.97.0`) | **CONFIRMADO** (tarball `create-vite@9.4.0` e `npm view`) |
| (a) Versões `@tailwindcss/vite` / `tailwindcss ^4.3.5`, `lucide-react ^1.91.0`, `vitest ^5.1.2`, `@testing-library/react ^16.3.3`, `@testing-library/dom ^10.4.2`, `jsdom ^31.3.0` | **CONFIRMADO** (`npm view`, todas batem com `latest` na tabela Stack) |
| (a) Compatibilidade com Node 24 LTS (`v24.14.1` local vs `v24.24.0` upstream) | **PARCIAL — F2**: Vite 8.4, TS 7.0, Vitest 5.1, Oxlint 1.97 e Tailwind 4.3.5 suportam `>=24.0.0` (e Vercel/CI `24.x` suportam Node 24); porém `jsdom ^31.3.0` exige `^24.15.0` e gera `EBADENGINE` em `v24.14.1` |
| (a) `tsconfig.app.json` (`exclude` de testes) | **CONFIRMADO + EXPERIMENTO** (F4): template não traz `exclude`; adicionar `exclude` evita erro do `tsc -b` (`typescript@7.0.2`) em testes dentro de `src/` |
| (b) `vercel.json` `redirects`: `source: "/:path*"` + `has` host `^aureus\\.guilhermepagio\\.com$` + `permanent: true` → `308` com query preservada | **FALHA NA RAIZ — F1**: `308`, regex de host sem loop e preservação de query confirmados (doc oficial + `@vercel/routing-utils@6.6.2`), porém `/:path*` **não casa com `/`** nem com `/rota/` |
| (b) `vercel.json` `rewrites`: `source: "/((?!assets/\|.*\\.[\\w]+$).*)"` → `"/index.html"` na sintaxe `path-to-regexp` da Vercel (`[\\w]` vs `[a-zA-Z0-9]` e grupo obrigatório) | **CONFIRMADO (`@vercel/routing-utils@6.6.2` + doc oficial)** — ver detalhamento abaixo |
| (c) `overflow-x: clip` no contêiner do trilho mantendo `position: sticky` funcional | **CONFIRMADO (web)** com ressalva de jitter no iOS 16–18 (F5) |
| (c) `matchMedia('(prefers-reduced-motion: reduce)')` e `(min-height: 640px)` + `animation-timeline` apenas via `@supports` | **CONFIRMADO (web + EXPERIMENTO)**: `prefers-reduced-motion` (Chrome 74+, Firefox 63+, Safari 10.1+) e `addEventListener('change')` (Safari 14+) são universais; `jsdom` não implementa `matchMedia` (stub exigido no AD-14 confirmado); `animation-timeline` atrás de `@supports` é seguro (Chrome/Edge 115+, Safari 26+, Firefox recente) |
| (d) Google Fonts `Plus Jakarta Sans` | **CONFIRMADO (`curl -sI` e CSS2 API HTTP 200)**: URL estática `wght@400;500;600;700` (já usada em `aureus-frontend-web/index.html`) e eixo variável `200..800` / `400..800` servem `woff2` válidos |
| (d) Compatibilidade `vitest 5.x` (`5.1.2`) + `@testing-library/react` (`16.3.3`) + `@testing-library/dom` (`10.4.2`) + `react 19.3.x` (`19.3.1`) + `jsdom 31.x` (`31.3.0`) | **CONFIRMADO + EXPERIMENTO**: peerDependencies todas compatíveis; teste de componente React 19.3.1 com `lucide-react` 1.91.0, `@testing-library/react` 16.3.3, `vitest` 5.1.2 e `jsdom` 31.3.0 passou em 667ms; `vite build` com `@tailwindcss/vite` 4.3.5 (`overflow-x: clip`, `@supports (animation-timeline: scroll())`) passou em 114ms |

### Detalhamento do `rewrites` do `vercel.json` (item b)

- **Grupo obrigatório em negative lookahead (`CONFIRMADO` no `path-to-regexp@6.1.0/6.3.0` e doc Vercel):** `/(?!...)` sem grupo externo falha no lexer do `path-to-regexp` com `TypeError: Pattern cannot start with "?"` (no `@vercel/routing-utils@6.6.2` retorna erro `invalid_rewrite`, link `vercel.link/invalid-route-source-pattern`). Envolver em `((?!...).*)` resolve.
- **Compilação de `"/((?!assets/|.*\\.[\\w]+$).*)"` (`EXPERIMENTO` em `@vercel/routing-utils@6.6.2`):** compila com `error: null` e sem divergência entre `path-to-regexp@6.1.0` e `6.3.0` para `{ src: "^(?:/((?!assets/|.*\\.[\\w]+$).*))$", dest: "/index.html", check: true }`, precedido por `{ handle: "filesystem" }`.
- **Casos testados na regex compilada:**
  - Casam (vão para `/index.html`): `/`, `/sobre`, `/engenharia`, `/engenharia/`, `/foo.bar/baz`.
  - Não casam (vão para `filesystem` e retornam `404` se ausentes): `/assets/`, `/assets/index-abc.js`, `/assets/missing.js`, `/og-image.png`, `/missing.png`, `/robots.txt`, `/sitemap.xml`, `/favicon.ico`, `/app.tar.gz`, `/file.PNG`, `/.env`.
  - Casos de borda aceitáveis: `/assets` (sem barra final) casa com o rewrite porque Vite gera arquivos em `/assets/...`; `/og-image.png/` (com barra final) também casa por causa do `$`.
- **`[\\w]` vs `[a-zA-Z0-9]`:** em JSON `"[\\w]"` decodifica para `[\w]` (equivalente a `[A-Za-z0-9_]`), aceito pelo `@vercel/routing-utils` e compatível com PCRE / V8 JS RegExp documentados pela Vercel. Se quiser evitar `_` na extensão, `[a-zA-Z0-9]` também é válido dentro de `((?!...).*)`; para extensões padrão (`.png`, `.js`, `.css`, `.svg`, `.ico`, `.txt`, `.xml`, `.woff2`, `.webmanifest`) ambos equivalem.

## Conferência rápida com o repositório local

- `aureus-frontend-web/package.json` (`CONFIRMADO-LOCAL`): usa `jsdom@^29.1.1`, `vitest@^4.1.11`, `typescript@~6.0.2`, `vite@^8.2.0` e script `test: "vitest run --environment jsdom"` — confirma por que a landing (novo pacote independente em `create-vite 9.4.0`) traz versões major mais novas (`TS 7.0.2`, `Vitest 5.1.2`, `jsdom 31.3.0`).
- `aureus-frontend-web/tsconfig.app.json` (`CONFIRMADO-LOCAL`): tem `"exclude": ["src/**/*.test.ts", "src/**/*.test.tsx", "src/**/*.spec.ts", "src/**/*.spec.tsx"]`, exatamente o padrão citado em AD-12.
- `aureus-frontend-web/index.html` e `src/index.css` (`CONFIRMADO-LOCAL`): já usam `Plus Jakarta Sans` (`wght@400;500;600;700`), `#004d40`, `#00695c`, `#ffb300`, `#f8f9fa`, `#ffffff`; notar que o app atual tem `--breakpoint-md: 769px` em `index.css:24` enquanto AD-12/AD-13 registram `--breakpoint-md: 768px` (alinhamento intencional ao Épico 8).
- `aureus-scripts/run-unit-tests.sh` (`CONFIRMADO-LOCAL`): executa apenas `aureus-backend-api` e `aureus-frontend-web`, coerente com AD-12.

## O que não consegui confirmar

- **Comportamento ao vivo na infraestrutura da Vercel (produção/preview):** o projeto Vercel e o DNS (`aureus.guilhermepagio.com` / `.com.br`) ainda não existem (Épico 12), portanto não foi possível testar com `curl -I` real o redirect `308` com query string, a avaliação da regex `[\\w]` no Edge Router de produção da Vercel, nem o seletor de Node 24.x no painel da Vercel (apenas documentado em `vercel.com/docs` como suportado).
- **Execução real de `position: sticky` + `overflow-x: clip` em navegadores reais (Desktop e Safari iOS 16–18):** verificado apenas por especificação CSS Overflow 3, documentação MDN/web e compilação do Tailwind CSS v4 (`@tailwindcss/vite 4.3.5`); não foi executado teste em navegador real (Playwright/WebKit).
- **Versão exata de Firefox/Safari em que `animation-timeline` foi habilitada sem flag:** fontes web indicaram Chrome/Edge 115+, Safari 26+ e Firefox recente (`159+`), sem inspeção direta em browser real; irrelevante para o risco porque AD-14 usa `--p` via `rAF` como mecanismo principal e restringe `animation-timeline` atrás de `@supports`.
- **Execução de `jsdom@31.3.0` em Node `>= 24.15.0`:** o experimento rodou em `Node v24.14.1` (com aviso `EBADENGINE`); não foi executado em `v24.24.0` localmente, embora atenda ao `engines` declarado pelo pacote.

Experimentos isolados executados fora do repositório em `/home/guilhermepagio/.gemini/antigravity-cli/brain/d507504d-6acc-4d07-9647-9fc5247993f2/scratch/` (`vercel-check/` e `exp-epico10/`).
