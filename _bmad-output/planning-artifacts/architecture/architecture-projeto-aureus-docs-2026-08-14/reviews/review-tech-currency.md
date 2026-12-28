# Tech Currency & Reality-Check Review — `ARCHITECTURE-SPINE.md`

- **Target:** `_bmad-output/planning-artifacts/architecture/architecture-projeto-aureus-docs-2026-08-14/ARCHITECTURE-SPINE.md` (`updated: "2026-12-03"`)
- **Review Lens:** Tech Currency & Reality-Check — verify every committed technology, version, package, symbol, path, and mechanism against existing repository files, compiled dependency artifacts, and live web documentation (`2026-12-03`).
- **Verdict:** **PASS WITH REVISIONS (2 High, 2 Medium, 2 Low)** — All existing codebase references and newly chosen Epic 9 technologies exist, are currently supported, and fit cleanly, but `AD-8`/`AD-9` rely on subtle Spring Boot `4.1.1` OIDC override and Tomcat `11.0.26` `RemoteIpValve` header mechanics that will fail at runtime unless explicitly constrained, `AD-11` requires explicit claim configuration in `mock-oauth2-server`, and `nginx:stable-alpine` introduces floating-tag drift.

---

## Findings

### Critical

None. Every named package, artifact, version, and architectural mechanism in `ARCHITECTURE-SPINE.md` exists, is actively maintained as of December 2026, and is technically viable together.

---

### High

#### [H-1] `AD-8` / `AD-9`: Runtime OIDC Override via `SPRING_SECURITY_OAUTH2_CLIENT_PROVIDER_GOOGLE_*` Requires Mandatory `ISSUER_URI` and Pre-Boot Mock OIDC Readiness
- **Where:** `AD-8` (line 95), `AD-9` (lines 100–101), `aureus-backend-api/src/main/resources/application.yaml` (lines 19–29)
- **What was verified:** Inspection of `OAuth2ClientPropertiesMapper.class` (`spring-boot-security-oauth2-client:4.1.1`), `CommonOAuth2Provider.java` (`spring-security-config:7.1.1`), and `OidcIdTokenValidator.java` (`spring-security-oauth2-client:7.1.1`) shows:
  1. `CommonOAuth2Provider.GOOGLE` hardcodes `issuerUri("https://accounts.google.com")` alongside Google's 4 endpoint URIs.
  2. `OAuth2ClientPropertiesMapper.getBuilder(ClientRegistration.Builder, Provider)` maps the 6 endpoint/attribute properties (`authorizationUri`, `tokenUri`, `userInfoUri`, `userInfoAuthenticationMethod`, `userNameAttribute`, `jwkSetUri`) — it **never copies `provider.issuerUri`**. Only `getBuilderFromIssuerIfPossible(...)` reads `issuerUri`.
  3. Consequently, injecting only `AUTHORIZATION_URI`, `TOKEN_URI`, `JWK_SET_URI`, and `USER_INFO_URI` without `SPRING_SECURITY_OAUTH2_CLIENT_PROVIDER_GOOGLE_ISSUER_URI` silently leaves `issuerUri` as `https://accounts.google.com`, causing `OidcIdTokenValidator` to reject every Mock OIDC `id_token`.
  4. Conversely, setting `SPRING_SECURITY_OAUTH2_CLIENT_PROVIDER_GOOGLE_ISSUER_URI` causes `ClientRegistrations.fromIssuerLocation(issuerUri)` to execute **synchronously at application startup** against `{issuer-uri}/.well-known/openid-configuration`.
- **Risk / Gap:**
  - The backend container will fail to start if `mock-oauth2-server` is not already healthy (`GET /isalive` on port `8080`) and reachable at the exact `ISSUER_URI` before the backend boots (`depends_on: condition: service_healthy` in `docker-compose.e2e.yml` is mandatory, not optional).
  - `mock-oauth2-server:7.0.2` derives both the discovery `"issuer"` field and the `id_token` `"iss"` claim dynamically from the incoming HTTP **`Host` header**. Splitting browser authorization (`localhost:<port>`) and backend token/JWKS/discovery (`mock-oidc:8080`) without aligning `Host` (e.g., proxying Mock OIDC through the same origin or matching `Host` via Docker alias / `host.docker.internal`) will mismatch `issuer` at startup or in `OidcIdTokenValidator`.
- **Recommendation:** Clarify in `AD-8`/`AD-9` (and carry into Story 9.1 `SPEC.md`) that `SPRING_SECURITY_OAUTH2_CLIENT_PROVIDER_GOOGLE_ISSUER_URI` must be included in the runtime override and that `docker-compose.e2e.yml` must gate backend startup on Mock OIDC health (`GET /isalive`).

#### [H-2] `AD-9`: `FORWARD_HEADERS_STRATEGY=native` Behind Nginx Over HTTP Drops Non-80 Ports Without `X-Forwarded-Port`
- **Where:** `AD-9` (line 101), `Consistency Conventions` (line 121), `application.yaml` (line 53)
- **What was verified:** Inspection of `TomcatServerProperties$Remoteip.class`, `TomcatWebServerFactoryCustomizer.class` (`spring-boot-tomcat:4.1.1`), and `RemoteIpValve.java` (`tomcat-embed-core:11.0.26`) shows:
  1. Setting `FORWARD_HEADERS_STRATEGY=native` activates Tomcat's `RemoteIpValve` with `protocolHeader="X-Forwarded-Proto"`, `hostHeader="X-Forwarded-Host"`, `portHeader="X-Forwarded-Port"`, and `internalProxies="192.168.0.0/16, 172.16.0.0/12, ..."` (which already trusts default Docker bridge subnets `172.16–172.31` without overriding `internal-proxies`).
  2. However, in `RemoteIpValve.java` (lines 680–694 and 822–840), whenever `X-Forwarded-Proto: http` is present, `RemoteIpValve` calls `setPorts(request, httpServerPort)` (default `80`) and **reads the port exclusively from `X-Forwarded-Port`**. If Nginx sends `X-Forwarded-Host: $http_host` (e.g., `localhost:8088`) without `X-Forwarded-Port: $server_port`, `RemoteIpValve` **explicitly strips `:8088` from `X-Forwarded-Host`** (logging `remoteIpValve.invalidHostWithPort`) and sets `request.getServerPort()` to `80`. Using `Host $host` instead of `$http_host` also strips non-80 ports.
- **Risk / Gap:** Because the E2E Nginx gateway will typically bind a non-80 host port (e.g., `http://localhost:8088`), omitting `X-Forwarded-Port` will cause Spring Security's `{baseUrl}` in OAuth2 `redirect_uri` to drop the port (`http://localhost/login/oauth2/code/google`), breaking the OAuth2 callback redirect.
- **Recommendation:** In `AD-9` (and Story 9.1 Nginx configuration), explicitly require `X-Forwarded-Proto`, `X-Forwarded-Host` (or `Host $http_host`), **and** `X-Forwarded-Port` so Tomcat `RemoteIpValve` preserves non-80 HTTP gateway ports.

---

### Medium

#### [M-1] `AD-11` / `OAuth2LoginSuccessHandler`: `mock-oauth2-server:7.0.2` Default Interactive Login Does Not Populate `email`, `name`, or `picture` Claims Automatically
- **Where:** `AD-11` (line 113), `## Deferred` (line 200), `OAuth2LoginSuccessHandler.java` (lines 64–67)
- **What was verified:** `OAuth2LoginSuccessHandler` extracts `sub`, `email`, `name`, and `picture`, and `AD-11` specifies authenticating with a unique `sub` **accompanied by unique `email`**. In `navikt/mock-oauth2-server:7.0.2`, `interactiveLogin` is enabled by default (`true`), and its HTML form submits `username` (mapped to `sub`) plus an optional `claims` JSON field; `email`, `name`, and `picture` are not auto-synthesized unless supplied via `claims` in the login form or configured via `JSON_CONFIG` `tokenCallbacks` (e.g., `${subject}` templates). (Also note: in v6+/v7, interactive form claims take precedence over `requestMappings`, and Netty enforces a 1 MiB body limit.)
- **Risk / Gap:** A Playwright login helper that only fills `username` will persist `email = null` in `usuarios`, contradicting `AD-11`'s unique-`email` guarantee.
- **Recommendation:** Carry an explicit requirement into Story 9.1 / `aureus-e2e` fixtures to populate `email` (and optionally `name` / empty or local `picture` to avoid external image fetches) via `claims` or `JSON_CONFIG` `tokenCallbacks`.

#### [M-2] `## Stack`: Floating Tag `nginx:stable-alpine` and Older Pinned Versions (`postgres:16-alpine`, `Spring Boot 4.1.1`, `JJWT 0.12.5`)
- **Where:** `## Stack` (lines 126–143), `aureus-backend-api/pom.xml` (lines 11, 23, 90), `AbstractIntegrationTest.java` (line 39)
- **What was verified against the live web (Dec 2026):**
  - **`nginx: stable-alpine (1.30-alpine)`:** `1.30` (`1.30.8`, released Nov 23, 2026 fixing CVE-2026-132779) is the current stable branch (`1.28` is EOL), and `stable-alpine` currently aliases `1.30-alpine`. However, `stable-alpine` is a rolling tag that will silently advance to `1.32-alpine` when a future stable branch releases.
  - **`postgres:16-alpine`:** Actively supported until **November 9, 2028**, and matches `AbstractIntegrationTest.java` (`new PostgreSQLContainer("postgres:16-alpine")`), preserving Testcontainers parity. Two newer supported majors exist: **PostgreSQL 17** (EOL Nov 8, 2029) and **PostgreSQL 18** (released Sep 25, 2025, current latest major, EOL Nov 14, 2030).
  - **`Spring Boot 4.1.1` / `JJWT 0.12.5` / `Lombok 1.18.36`:** Match `pom.xml`. Spring Boot `4.1.1` (Aug 20, 2026; 4.1.x supported through July 2027) has newer patch **`4.1.3`** (Nov 20, 2026) and newer minor **`4.2.0`** (Nov 19, 2026). `jjwt` `0.12.5` is superseded by **`0.13.0`** (Aug 2025); `lombok` `1.18.36` in `pom.xml` is behind **`1.18.48`**.
  - **Frontend `## Stack`:** Matches `package.json` verbatim; `package-lock.json` resolves `typescript 6.0.3` and `vite 8.2.1`, while newer upstream lines (`react 19.3.x`, `react-router v8`, `typescript 7.0.x`) exist.
- **Recommendation:** Pin `nginx:1.30-alpine` (or `1.30.8-alpine`) rather than `stable-alpine` in `## Stack` and `docker-compose.e2e.yml`. Keep `postgres:16-alpine` for Testcontainers parity (or plan an aligned bump of both `AbstractIntegrationTest.java` and Compose to `17-alpine`/`18-alpine` separately), and treat Spring Boot `4.1.3` / JJWT `0.13.0` as optional maintenance upgrades.

---

### Low

#### [L-1] `AD-10` / `index.css`: Mobile Breakpoint Wording (`< 768px`) Differs by 1px from Tailwind Theme Token (`--breakpoint-md: 769px`)
- **Where:** `AD-10` (line 107), `Structural Seed` (line 150), `Capability Map` (line 195), `aureus-frontend-web/src/index.css` (line 24)
- **What was verified:** `ARCHITECTURE-SPINE.md` repeats `< 768px` (mirroring `epics.md`), whereas `aureus-frontend-web/src/index.css` sets `@theme { --breakpoint-md: 769px; }`. In Tailwind CSS v4, `md:` applies at `min-width: 769px`, so mobile styling (`< md`) applies up to `768px` inclusive (`< 769px`).
- **Impact:** Testing a `768px` viewport in Playwright expecting tablet/desktop layout will render mobile layout under current CSS. Ensure Story 9.2 selects unmistakable desktop (`>= 1024px`) and mobile (`<= 430px`, e.g., `390x844` / `360x800`) viewports or explicitly reconciles `768px` vs `769px` in Epic 8.

#### [L-2] `AD-10` / `## Stack`: Playwright `1.65.2` Drops Node 20 and Introduces `1.65` Breaking Rules Affecting Epic 9/11
- **Where:** `AD-10` (line 107), `## Stack` (line 140)
- **What was verified:** `@playwright/test` `1.65.2` is current on npm and officially supports **Node.js 24.x** (matching local `node -v` `v24.14.1`), having **dropped Node.js 20** in v1.65.0 (Nov 5, 2026; supports Node 22/24/26). Two v1.65 behavior changes matter for implementation:
  1. Epic 11 GitHub Actions workflows must provision Node `24` (or `>= 22`), not `20`.
  2. Playwright 1.65 strictly applies `tsconfig.json` `useDefineForClassFields` to Page Objects (initialize locator fields inside `constructor`), awaits non-`inert` elements on actions, enforces strict RFC 6265 `context.cookies(url)` matching (relevant to `AUREUS_SESSION` / `XSRF-TOKEN`), and requires `--pass-with-no-tests` if sharded runs ever match 0 tests.

---

## Verification Table

### 1. Existing Project Files vs. `ARCHITECTURE-SPINE.md`

| Claim / Artifact in `ARCHITECTURE-SPINE.md` | Project Source Verified | Status | Notes |
| --- | --- | --- | --- |
| Backend layer packages (`controller`, `service`, `domain`, `repository`, `security`, `idempotency`, `exception`) | `aureus-backend-api/src/main/java/.../` | **Match** | Exact 7 packages exist. |
| `application.yaml` strict placeholders + `ddl-auto=validate` (`ApplicationYamlContractTest`) | `application.yaml`, `ApplicationYamlContractTest.java` | **Match** | 7 required vars (`DB_URL`, `DB_USER`, `DB_PASS`, `GOOGLE_CLIENT_ID`, `GOOGLE_CLIENT_SECRET`, `JWT_SECRET`, `FRONTEND_URL`) have no defaults; `JPA_DDL_AUTO:validate` and `FORWARD_HEADERS_STRATEGY:none`. |
| REST `/api/v1` + auth/actuator allowlist (`/api/oauth2/authorization/**`, `/login/oauth2/code/**`, `/actuator/health`, `/error`) | `ApiPaths.java`, `SecurityConfig.java` | **Match** | All paths and `permitAll` rules match verbatim. |
| Multi-tenancy (`usuario_id`, `@TenantId`, `TenantAwareEntity`, `MultiTenancyIT`) | `TenantAwareEntity.java`, `V1__init.sql`, `MultiTenancyIT.java` | **Match** | Uses Hibernate `@TenantId` + `CurrentTenantIdentifierResolverImpl` + UUID-per-test ITs. |
| Flyway SQL migrations (`db/migration/V1__init.sql`) | `aureus-backend-api/src/main/resources/db/migration/V1__init.sql` | **Match** | Consolidated `V1__init.sql` present; `pom.xml` uses `spring-boot-starter-flyway` + `flyway-database-postgresql`. |
| 6 business `POST` endpoints require `Idempotency-Key` UUID | `AbstractIdempotentCrudController.java` + 6 domain controllers | **Match** | `Conta`, `Categoria`, `DespesaFixa`, `DespesaVariavel`, `ReceitaFixa`, `ReceitaVariavel` extend base controller; `AuthController` logout does not. |
| `GlobalExceptionHandler` + `ApiErrorResponse` | `GlobalExceptionHandler.java`, `ApiErrorResponse.java` | **Match** | Exact symbols present. |
| Session cookie `AUREUS_SESSION` (`HttpOnly`, `Path=/`, `SameSite=Lax`, `Secure` via `request.isSecure()`), `JwtAuthenticationFilter`, `STATELESS`, CSRF `XSRF-TOKEN`/`X-XSRF-TOKEN` | `SessionCookieSupport.java`, `JwtAuthenticationFilter.java`, `SecurityConfig.java`, `CsrfCookieFilter.java` | **Match** | `CookieCsrfTokenRepository.withHttpOnlyFalse()` + `CsrfTokenRequestAttributeHandler` (`setCsrfRequestAttributeName(null)`). |
| Zustand `authStore` & `monthStore`; TanStack Query + `apiClient` (`credentials: 'same-origin'`, auto `X-XSRF-TOKEN`, `401` handler; direct calls only for `/me` & `/logout`) | `authStore.ts`, `monthStore.ts`, `apiClient.ts`, `App.tsx`, `Header.tsx`, `src/hooks/use*.ts` | **Match** | Verified all `apiClient` call sites in `src/`. |
| `vite.config.ts` lacks `/login/oauth2/code/*` proxy | `aureus-frontend-web/vite.config.ts` | **Match** | Only `/api` is proxied to `http://localhost:8080`. |
| `aureus-scripts/run-unit-tests.sh` & `.githooks/pre-push` unaffected by `aureus-e2e/` | `run-unit-tests.sh`, `.githooks/pre-push` | **Match** | Hardcodes `aureus-backend-api` and `aureus-frontend-web` only. |
| `aureus-frontend-web/src/index.css` Tailwind v4 + mobile `< 768px` | `src/index.css` | **Minor Drift** | `@import "tailwindcss";` matches, but `--breakpoint-md: 769px` makes mobile `< 769px` (`<= 768px`). |
| Planned Epic 9 files (`aureus-e2e/`, `docker-compose.e2e.yml`, `aureus-backend-api/Dockerfile`) | Repo root & backend dir | **Match** | Correctly marked `planejado — Épico 9`; none exist yet. |

### 2. Stack Versions & Live Web Currency Check (`2026-12-03`)

| Technology | Spine Version | Repo / Lockfile | Live Web Status (`2026-12-03`) | Assessment |
| --- | --- | --- | --- | --- |
| Java (JDK) | `21` | `pom.xml`: `21` (local JDK `21`) | LTS; Java 25 exists (intentionally avoided per `por-que-o-projeto-e-assim.md`) | **Current LTS** |
| Spring Boot | `4.1.1` | `pom.xml`: `4.1.1` | Released `2026-08-20`; `4.1.x` supported to `2027-07`. Newer: `4.1.3` (`2026-11-20`), `4.2.0` (`2026-11-19`) | **Supported / Patch behind** (`[M-2]`) |
| JJWT (`io.jsonwebtoken`) | `0.12.5` | `pom.xml`: `0.12.5` | Latest stable: `0.13.0` (`2025-08`) | **One minor behind** (`[M-2]`) |
| Flyway | Managed by Spring Boot `4.1.1` | `pom.xml` + `flyway-core`/`flyway-database-postgresql` (`12.4.0` in `~/.m2`) | Spring Boot `4.1.1` manages `12.4.0` via `spring-boot-starter-flyway` | **Current & accurate** |
| PostgreSQL (`postgres`) | `16-alpine` | `AbstractIntegrationTest.java`: `postgres:16-alpine` | Supported to `2028-11-09`. Newer: `17-alpine` (EOL `2029-11`), `18-alpine` (EOL `2030-11`) | **Supported; 2 majors behind** (`[M-2]`) |
| React / React DOM | `^19.2.8` | `package.json`: `^19.2.8` (`19.2.8`) | `19.3.x` line available on npm | **Matches repo** |
| TypeScript | `~6.0.2` | `package.json`: `~6.0.2` (`6.0.3` in lockfile) | `6.0.3` / `7.0.x` available | **Matches repo** |
| Vite | `^8.2.0` | `package.json`: `^8.2.0` (`8.2.1` in lockfile) | `8.2.x` current | **Matches repo** |
| Tailwind CSS | `^4.3.3` | `package.json`: `^4.3.3` (`4.3.3` in lockfile) | `4.3.x` current | **Matches repo** |
| TanStack Query | `^5.101.4` | `package.json`: `^5.101.4` (`5.101.4` in lockfile) | `5.101+` / `5.108+` current v5 | **Matches repo** |
| Zustand | `^5.0.15` | `package.json`: `^5.0.15` (`5.0.15` in lockfile) | `5.0.x` current | **Matches repo** |
| React Router DOM | `^7.18.2` | `package.json`: `^7.18.2` (`7.18.2` in lockfile) | v7.18.x active; v8 (`react-router`) released | **Matches repo** |
| `@playwright/test` | `1.65.2 (Node.js 24.x)` | Planned (`aureus-e2e/`) | `1.65.2` latest on npm; v1.65.0 (`2026-11-05`) added Node 24 & dropped Node 20 (local Node `v24.14.1`) | **Current & compatible** (`[L-2]`) |
| `ghcr.io/navikt/mock-oauth2-server` | `7.0.2` | Planned (`docker-compose.e2e.yml`) | `7.0.2` released `2026-11-25`; multi-arch (`amd64`/`arm64`), port `8080`, `GET /isalive` | **Current & accurate** (`[H-1]`, `[M-1]`) |
| `nginx` (Docker) | `stable-alpine (1.30-alpine)` | Planned (`docker-compose.e2e.yml`) | `1.30.8` (`2026-11-23`) is current stable (`1.28` is EOL); `stable-alpine` is floating alias for `1.30-alpine` | **Current; pin `1.30-alpine`** (`[M-2]`) |
| `FORWARD_HEADERS_STRATEGY=native` | Runtime env var | `application.yaml` (`${FORWARD_HEADERS_STRATEGY:none}`) | Tomcat `11.0.26` `RemoteIpValve` trusts `172.16.0.0/12`, defaults `hostHeader`/`portHeader` to `X-Forwarded-Host`/`X-Forwarded-Port`, but drops port if `X-Forwarded-Port` is omitted | **Accurate with pitfall** (`[H-2]`) |
| `SPRING_SECURITY_OAUTH2_CLIENT_PROVIDER_GOOGLE_*` | Runtime env vars | Not in `application.yaml`; `OAuth2ClientProperties` prefix `spring.security.oauth2.client` | Valid relaxed binding; requires `_ISSUER_URI` (else `CommonOAuth2Provider.GOOGLE` retains `accounts.google.com`) and Mock OIDC up at boot | **Accurate with pitfall** (`[H-1]`) |

---

## Verdict

**PASS WITH REVISIONS.** `ARCHITECTURE-SPINE.md` faithfully reflects the actual codebase (`pom.xml`, `application.yaml`, `SecurityConfig.java`, `ApiPaths.java`, `AbstractIntegrationTest.java`, `package.json`, `vite.config.ts`, `run-unit-tests.sh`) and selects up-to-date, mutually compatible Epic 9 versions (`@playwright/test` `1.65.2` on Node `24.x`, `mock-oauth2-server` `7.0.2`, `nginx:1.30-alpine`, `postgres:16-alpine`). Before closing Epic 9 spec/implementation (`Story 9.1`), address the two **High** runtime traps (`_ISSUER_URI` + pre-boot health gating in `AD-8`/`AD-9`, and `X-Forwarded-Port` forwarding for Tomcat `11.0.26` `RemoteIpValve` in `AD-9`), ensure `AD-11` fixtures populate `email` claims on `mock-oauth2-server` (`[M-1]`), and prefer the non-floating `nginx:1.30-alpine` pin (`[M-2]`).
