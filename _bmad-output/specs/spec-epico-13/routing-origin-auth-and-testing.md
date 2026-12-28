# Roteamento HTTPS, Autenticação de Origem, Segurança e Matriz de Testes

Companion normativo de [SPEC.md](SPEC.md) (`CAP-2`, `CAP-3`). Fecha os contratos exatos de `aureus-frontend-web/vercel.ts`, `aureus-deploy/kvm1/caddy/Caddyfile`, `aureus-landing-page/vercel.json`, compatibilidade com a Suíte S6 do Épico 11, cabeçalhos de segurança/cache, matriz de testes Vitest (`R1`–`R10`) e política de cookies/OAuth2 em mesma origem (`AD-1`, `AD-7`, `AD-15`, `AD-17`, `AD-18`, `AD-26`, `AD-29`, `AD-30`, `AD-32`).

---

## 1. Cabeçalhos de Segurança V1 (App `.dev` e Landing `.com.br`)

Aplicados uniformemente nas duas propriedades Vercel (mantendo paridade entre `aureus-frontend-web/vercel.ts` e `aureus-landing-page/vercel.json`):

| Cabeçalho | Valor Exato na V1 | Propósito |
| :--- | :--- | :--- |
| `Strict-Transport-Security` | `max-age=31536000; includeSubDomains` | Força HTTPS por 1 ano em `.dev`/`.com.br` e subdomínios, **sem `preload`** para evitar travamento irreversível na lista HSTS. |
| `X-Content-Type-Options` | `nosniff` | Impede MIME-sniffing no navegador. |
| `X-Frame-Options` | `DENY` | Bloqueia clickjacking via `<iframe>`. |
| `Referrer-Policy` | `strict-origin-when-cross-origin` | Preserva origem em navegações cross-origin sem vazar caminho/query. |
| `Permissions-Policy` | `camera=(), microphone=(), geolocation=()` | Desabilita APIs de hardware desnecessárias no Aureus. |

- **Content-Security-Policy (CSP):** explicitamente **omitida/diferida pós-V1** (`AD-29`, `AD-30`) para não quebrar carregamento de Google Fonts (`fonts.googleapis.com` / `fonts.gstatic.com`) nem avatares Google (`lh3.googleusercontent.com`) sem uma etapa prévia dedicada em `Content-Security-Policy-Report-Only`.

---

## 2. Contrato Exato de `aureus-frontend-web/vercel.ts` (Story `13.2`, `AD-29`)

### 2.1 Dependências, Override de Segurança e TypeScript

- **`aureus-frontend-web/package.json`:**
  - Adicionar em `devDependencies`:
    - `"@vercel/config": "^0.16.5"`
    - `"@vercel/routing-utils": "^6.6.6"`
  - Adicionar no nível raiz do `package.json`:
    ```json
    "overrides": {
      "path-to-regexp": "6.3.0"
    }
    ```
    Elimina a dependência transitiva vulnerável `path-to-regexp@6.1.0` (`GHSA-9wv6-86v2-598j`) de `@vercel/routing-utils@6.6.6`, mantendo `npm audit --audit-level=high` (`AD-26`) com `0 vulnerabilities` sem enfraquecer `CI Gate` (removível quando o pacote upstream eliminar `6.1.0`).
- **`aureus-frontend-web/tsconfig.node.json`:**
  - Alterar `"include": ["vite.config.ts"]` para `"include": ["vite.config.ts", "vercel.ts"]`.
  - Mantém `tsconfig.app.json` restrito a `["src"]`, assegurando que `npm run build` (`tsc -b && vite build`) valide `vercel.ts` com `module: "nodenext"`, `verbatimModuleSyntax: true` e `erasableSyntaxOnly: true`, preservando verde o build multi-stage de `aureus-e2e/nginx/Dockerfile`.
- **Proibição de arquivo paralelo:** é **proibido** criar ou manter `aureus-frontend-web/vercel.json` ao lado de `aureus-frontend-web/vercel.ts`.
- **`.gitignore` raiz e contextos Docker:** adicionar `.vercel/` ao `.gitignore` raiz (`AD-32`) e confirmar que `.vercel/` permanece excluído dos `.dockerignore` relevantes (`aureus-e2e/nginx/Dockerfile.dockerignore` / `aureus-backend-api/.dockerignore`).

### 2.2 Estrutura Canônica Ordenada de `aureus-frontend-web/vercel.ts`

Exporta `config: VercelConfig` utilizando **exclusivamente `git` e `routes: [...]`** (proibido declarar chaves de topo `headers`, `rewrites`, `redirects`, `cleanUrls` ou `trailingSlash`; proibido usar `createRoutes().getConfig()`, que reordena o fallback SPA à frente dos proxies e omite `{ handle: 'filesystem' }`; proibido ler `process.env.AUREUS_ORIGIN_SECRET`):

```ts
import type { VercelConfig } from '@vercel/config/v1';
import { deploymentEnv, routes } from '@vercel/config/v1';

const API_ORIGIN = 'https://api.aureus.guilhermepagio.dev';
const ORIGIN_SECRET = deploymentEnv('AUREUS_ORIGIN_SECRET');

export const config: VercelConfig = {
  git: {
    deploymentEnabled: false,
  },
  routes: [
    // 1. Cabeçalhos globais de segurança (continue: true)
    {
      src: '^/(.*)$',
      headers: {
        'Strict-Transport-Security': 'max-age=31536000; includeSubDomains',
        'X-Content-Type-Options': 'nosniff',
        'X-Frame-Options': 'DENY',
        'Referrer-Policy': 'strict-origin-when-cross-origin',
        'Permissions-Policy': 'camera=(), microphone=(), geolocation=()',
      },
      continue: true,
    },
    // 2. Cache imutável para assets com hash de build Vite (continue: true)
    {
      src: '^/assets/(.*)$',
      headers: {
        'Cache-Control': 'public, max-age=31536000, immutable',
      },
      continue: true,
    },
    // 3. Revalidação obrigatória de / e /index.html ANTES de { handle: 'filesystem' }
    {
      src: '^/(?:index\\.html)?$',
      headers: {
        'Cache-Control': 'no-cache',
      },
      continue: true,
    },
    // 4. Proxies CDN externos para a KVM1 com segredo expandido server-side
    routes.rewrite('/api/(.*)', `${API_ORIGIN}/api/$1`, {
      requestHeaders: {
        'x-aureus-origin-secret': ORIGIN_SECRET,
      },
    }),
    routes.rewrite('/login/oauth2/code/(.*)', `${API_ORIGIN}/login/oauth2/code/$1`, {
      requestHeaders: {
        'x-aureus-origin-secret': ORIGIN_SECRET,
      },
    }),
    // 5. Entrega de arquivos estáticos compilados em dist/ (preserva 404 real para assets ausentes)
    {
      handle: 'filesystem',
    },
    // 6. Fallback SPA (/login, /demonstracao/* e demais rotas client-side)
    {
      src: '^/((?!assets/|api(?:/|$)|login/oauth2/code(?:/|$)|.*\\.[a-zA-Z0-9]+$).*)$',
      dest: '/index.html',
      headers: {
        'Cache-Control': 'no-cache',
      },
    },
  ],
};
```

*(Nota de implementação na Story `13.2`: caso o tipo exato retornado por `routes.rewrite(...)` na versão instalada de `@vercel/config` exigir spread ou helper equivalente, manter exatamente a mesma ordem das 6 entradas lógicas acima e validar integralmente via `tsc -b` + `normalizeRoutes` em Vitest + `vercel build --prod`.)*

### 2.3 Matriz de Testes Vitest em `aureus-frontend-web/` (Story `13.2`)

Arquivo sugerido: `aureus-frontend-web/src/config/vercelConfig.test.ts` (importando `config` de `../../vercel.ts` e `normalizeRoutes` de `@vercel/routing-utils`; executa no `npm test` local e no job `frontend-web` do CI sem precisar de nenhum segredo produtivo).

| Caso | Aspecto Verificado | Critério Objetivo Obrigatório |
| :-: | :--- | :--- |
| **R1** | Integridade estrutural e chaves proibidas | `config.git?.deploymentEnabled === false`; ausência de chaves de topo `headers`, `rewrites`, `redirects`, `cleanUrls` e `trailingSlash`; `normalizeRoutes(config.routes)` retorna `error === null`. |
| **R2** | Ordenação canônica das fases | Todas as 3 rotas de cabeçalhos (`continue: true`) — inclusive `^/(?:index\.html)?$` (`Cache-Control: no-cache`) — e as 2 rotas de proxy externo precedem `{ handle: 'filesystem' }`, e `{ handle: 'filesystem' }` precede o fallback SPA; nenhum `{ handle: 'hit' }` inserido entre `filesystem` e fallback SPA. |
| **R3** | Cabeçalhos de segurança e cache | `^/(.*)$` declara os 5 cabeçalhos da Seção 1 sem CSP; `^/assets/(.*)$` declara `public, max-age=31536000, immutable`; `^/(?:index\.html)?$` e o fallback SPA declaram `Cache-Control: no-cache`. |
| **R4** | Injeção server-side de `AUREUS_ORIGIN_SECRET` | As rotas `/api/(.*)` e `/login/oauth2/code/(.*)` apontam para `https://api.aureus.guilhermepagio.dev/api/$1` e `.../login/oauth2/code/$1` e contêm `transforms` setando `x-aureus-origin-secret` com referência simbólica `$AUREUS_ORIGIN_SECRET` e `env` contendo `'AUREUS_ORIGIN_SECRET'`; scan estático do texto de `vercel.ts` falha se houver `process.env`. |
| **R5** | Roteamento de `/api/v1/auth/me` e `/api/oauth2/authorization/google` | Simulação sobre `routes` normalizadas casa o proxy `/api/(.*)` (nunca cai no fallback SPA) preservando prefixo `/api/...`. |
| **R6** | Roteamento de `/login/oauth2/code/google` | Casa o proxy `/login/oauth2/code/(.*)` (nunca cai no fallback SPA nem captura `/login`). |
| **R7** | Roteamento de `/`, `/index.html`, `/login`, `/demonstracao` e `/demonstracao/consolidacao` | `/` e `/index.html` recebem os 5 headers de segurança + `Cache-Control: no-cache` antes da fase `filesystem`; `/login`, `/demonstracao` e `/demonstracao/consolidacao` caem no fallback SPA `/index.html` com `no-cache`. |
| **R8** | Exclusão de assets, arquivos com extensão e bordas `/api` / `/login/oauth2/code` | `/assets/inexistente.js`, `/favicon.ico`, `/robots.txt`, `/api` (sem barra) e `/login/oauth2/code` (sem barra) **não** casam o fallback SPA (preservam `404` real após `filesystem`). |
| **R9** | Checagem de tipos `tsc -b` | `npm run build` (`tsc -b && vite build`) passa com `vercel.ts` incluído em `tsconfig.node.json` (sem erros `TS2322` ou `verbatimModuleSyntax`). |
| **R10** | Compatibilidade com `aureus-e2e/` e `AD-26` | `npm audit --audit-level=high` retorna `exit 0` (`0 vulnerabilities`) com `overrides.path-to-regexp: "6.3.0"`; build do container Nginx E2E (`docker compose -f docker-compose.e2e.yml build`) permanece verde. |

---

## 3. Contrato Exato de `aureus-deploy/kvm1/caddy/Caddyfile` (Story `13.2`, `AD-28`, `AD-29`)

Montado como diretório somente leitura `./aureus-deploy/kvm1/caddy:/etc/caddy:ro` no container `caddy:2.11-alpine`:

```caddyfile
{
	email {$ACME_EMAIL}
}

{$API_ORIGIN_HOST} {
	@actuator path /actuator /actuator/*
	handle @actuator {
		respond 403
	}

	@valid_origin expression `{http.request.header.X-Aureus-Origin-Secret} == '{$AUREUS_ORIGIN_SECRET}' || ('{$AUREUS_ORIGIN_SECRET_PREVIOUS:}' != '' && {http.request.header.X-Aureus-Origin-Secret} == '{$AUREUS_ORIGIN_SECRET_PREVIOUS:}')`

	handle @valid_origin {
		@allowed_paths path /api/* /login/oauth2/code/*
		handle @allowed_paths {
			reverse_proxy backend:8080 {
				header_up -X-Aureus-Origin-Secret
				header_up Host aureus.guilhermepagio.dev
				header_up X-Forwarded-Host aureus.guilhermepagio.dev
				header_up X-Forwarded-Proto https
				header_up X-Forwarded-Port 443
			}
		}

		handle {
			respond 404
		}
	}

	handle {
		respond 403
	}
}
```

### 3.1 Regras Inegociáveis do `Caddyfile`

1. **Bloqueio prioritário de `/actuator*`:** `handle @actuator { respond 403 }` precede `handle @valid_origin`, bloqueando `/actuator` e `/actuator/*` na borda pública mesmo se a requisição trouxer um segredo de origem válido (a checagem de saúde interna continua operando via `http://127.0.0.1:8080/actuator/health` dentro do container `backend`).
2. **Expressão CEL dual-secret válida no Caddy `2.11`:** utiliza `{http.request.header.X-Aureus-Origin-Secret}` com igualdade estrita `==` (estritamente **proibido** `header('...')`, que falha na compilação CEL, ou matcher `header` com wildcard `*`). O formato dos segredos é restrito a `[0-9a-f]{64}` (sem aspas ou metacaracteres), e quando `AUREUS_ORIGIN_SECRET_PREVIOUS` está vazio/unset, a cláusula `'' != ''` avalia `false`, impedindo bypass por cabeçalho ausente.
3. **Allowlist de caminhos e códigos de rejeição:** sem segredo válido → **`403`**; com segredo válido mas fora de `/api/*` e `/login/oauth2/code/*` → **`404`**; com segredo válido dentro da allowlist → encaminha para `backend:8080` preservando prefixo integralmente.
4. **Higienização e sobrescrita literal de cabeçalhos upstream:** remove `X-Aureus-Origin-Secret` (`header_up -X-Aureus-Origin-Secret`) para nunca vazar o segredo à JVM/logs, e sobrescreve literalmente `Host`, `X-Forwarded-Host`, `X-Forwarded-Proto` e `X-Forwarded-Port` para `aureus.guilhermepagio.dev` / `https` / `443` (nunca ecoando cabeçalhos vindos do cliente).
5. **Validação offline obrigatória em 2 passagens (Story `13.2` local e `cd-backend.yml`):**
   - **Passagem 1 (`AUREUS_ORIGIN_SECRET_PREVIOUS` vazio/unset):**
     ```bash
     docker run --rm \
       -v "$PWD/aureus-deploy/kvm1/caddy:/etc/caddy:ro" \
       -e API_ORIGIN_HOST=api.aureus.guilhermepagio.dev \
       -e ACME_EMAIL=validate@example.com \
       -e AUREUS_ORIGIN_SECRET=0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef \
       caddy:2.11-alpine caddy validate --config /etc/caddy/Caddyfile
     ```
   - **Passagem 2 (`AUREUS_ORIGIN_SECRET_PREVIOUS` preenchido com 64-hex):** mesmo comando acrescentando `-e AUREUS_ORIGIN_SECRET_PREVIOUS=fedcba9876543210fedcba9876543210fedcba9876543210fedcba9876543210`.

---

## 4. Contrato Ponta a Ponta de OAuth2, Cookies e Tomcat 11 (`AD-1`, `AD-7`, `AD-29`)

| Elemento | Configuração em Produção | Efeito Comprovável |
| :--- | :--- | :--- |
| **DNS `api.aureus.guilhermepagio.dev`** | Registro `A` direto para o IPv4 público da KVM1 (`AAAA` somente se IPv6 estiver ativo), **sem proxy CDN/MITM intermediário** | Certificado ACME Let's Encrypt emitido direto pelo Caddy sem interferência e sem duplo proxy. |
| **Tomcat 11 `RemoteIpValve`** | `FORWARD_HEADERS_STRATEGY=native`; `internalProxies` padrão RFC1918 (`172.28.0.0/24` da rede Docker); **proibido** abrir `trustedProxies`/`internalProxies` para IPs públicos | `request.isSecure() === true`, `request.getServerName() === "aureus.guilhermepagio.dev"`, `request.getServerPort() === 443`. |
| **Google Cloud Console OAuth2** | Authorized redirect URI estrito: `https://aureus.guilhermepagio.dev/login/oauth2/code/google` | Spring Security constrói exatamente essa URI de callback; `api.` e HTTP são proibidos em produção. |
| **`FRONTEND_URL` (`C-2`)** | `https://aureus.guilhermepagio.dev` | Redirects `302` pós-login (sucesso ou erro) permanecem integralmente em `https://aureus.guilhermepagio.dev`. |
| **Cookie `AUREUS_SESSION`** | `SessionCookieSupport`: host-only (sem `Domain=`), `Path=/`, `HttpOnly`, `Secure`, `SameSite=Lax` | JWT stateless inacessível a JS; enviado apenas em HTTPS para `.dev`. |
| **Cookie `JSESSIONID`** | Env vars `SERVER_SERVLET_SESSION_COOKIE_{SECURE=true,HTTP_ONLY=true,SAME_SITE=lax}` | Handshake OAuth2 (`state`/`nonce`) protegido sem alterar `application.yaml` (`C-2`). |
| **Cookie `XSRF-TOKEN`** | `CookieCsrfTokenRepository.withHttpOnlyFalse()`: host-only, `Path=/`, `Secure` (sem `SameSite=` explícito no wire, sob padrão `Lax` dos navegadores) | Legível pelo `apiClient` em mesma origem para envio em `X-XSRF-TOKEN`, mantendo `CsrfCookieFilter` intacto (`AD-7`). |

---

## 5. Atualização de `aureus-landing-page/vercel.json` e Compatibilidade da Suíte S6 (Story `13.3`, `AD-15`, `AD-30`)

### 5.1 Estrutura Final de `aureus-landing-page/vercel.json`

Preserva integralmente `redirects` (`308` `.com` → `.com.br`) e `rewrites` (SPA excluindo `assets/` e arquivos com extensão) entregues na Story `11.2`, continua proibindo `routes`, `cleanUrls` e `trailingSlash`, e adiciona exclusivamente `"git"` e `"headers"`:

```json
{
  "git": {
    "deploymentEnabled": false
  },
  "headers": [
    {
      "source": "/(.*)",
      "headers": [
        { "key": "Strict-Transport-Security", "value": "max-age=31536000; includeSubDomains" },
        { "key": "X-Content-Type-Options", "value": "nosniff" },
        { "key": "X-Frame-Options", "value": "DENY" },
        { "key": "Referrer-Policy", "value": "strict-origin-when-cross-origin" },
        { "key": "Permissions-Policy", "value": "camera=(), microphone=(), geolocation=()" }
      ]
    },
    {
      "source": "/assets/(.*)",
      "headers": [
        { "key": "Cache-Control", "value": "public, max-age=31536000, immutable" }
      ]
    },
    {
      "source": "/",
      "headers": [
        { "key": "Cache-Control", "value": "no-cache" }
      ]
    },
    {
      "source": "/index.html",
      "headers": [
        { "key": "Cache-Control", "value": "no-cache" }
      ]
    }
  ],
  "redirects": [
    {
      "source": "/(.*)",
      "has": [
        {
          "type": "host",
          "value": "^aureus\\.guilhermepagio\\.com$"
        }
      ],
      "destination": "https://aureus.guilhermepagio.com.br/$1",
      "permanent": true
    }
  ],
  "rewrites": [
    {
      "source": "/((?!assets/|.*\\.[a-zA-Z0-9]+$).*)",
      "destination": "/index.html"
    }
  ]
}
```

### 5.2 Compatibilidade Explícita com a Suíte S6 (`spec-epico-11/verification-matrix.md`)

Ao atualizar `aureus-landing-page/vercel.json` na Story `13.3`, ajustar a Suíte S6 em `aureus-landing-page/` preservando integralmente os 7 cenários `V1`–`V7`:
1. **Projeção de chaves de roteamento:** passar `{ redirects: vercelJson.redirects, rewrites: vercelJson.rewrites, headers: vercelJson.headers }` para `getTransformedRoutes(...)` de `@vercel/routing-utils` (evitando rejeição pela chave não-roteadora `"git"`), enquanto asserção explícita confirma `vercelJson.git?.deploymentEnabled === false` e ausência de `routes`, `cleanUrls` e `trailingSlash`.
2. **Suporte a `continue: true` no simulador de rotas:** rotas geradas a partir de `"headers"` emitem `continue: true`; o avaliador da Suíte S6 acumula os cabeçalhos aplicados e continua avaliando as rotas subsequentes até o primeiro destino terminal (redirect `308` ou rewrite `/index.html`), mantendo `V1`–`V7` 100% verdes.
3. **Asserções adicionais de cabeçalhos na Story `13.3`:** confirmar presença dos 5 cabeçalhos de segurança em `/` e `/engenharia/`, `Cache-Control: no-cache` em `/` e `/index.html`, `Cache-Control: public, max-age=31536000, immutable` em `/assets/main-abc.js` e preservação da entrega estática de `/og-image.png`, `/favicon.svg`, `/robots.txt` e `/sitemap.xml`.
4. **Saneamento de `path-to-regexp` (`AD-26`, `AD-29`):** se `aureus-landing-page/package-lock.json` ainda trouxer `path-to-regexp@6.1.0` via `@vercel/routing-utils@6.6.6`, aplicar o mesmo `"overrides": { "path-to-regexp": "6.3.0" }` em `aureus-landing-page/package.json` garantindo `npm audit --audit-level=high` verde no `CI Gate`.
