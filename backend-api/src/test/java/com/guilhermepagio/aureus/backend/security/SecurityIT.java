package com.guilhermepagio.aureus.backend.security;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.hamcrest.Matcher;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.actuate.endpoint.EndpointId;
import org.springframework.boot.actuate.endpoint.web.ExposableWebEndpoint;
import org.springframework.boot.actuate.endpoint.web.WebEndpointsSupplier;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.test.context.TestConstructor;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.guilhermepagio.aureus.backend.AbstractIntegrationTest;
import com.guilhermepagio.aureus.backend.controller.ApiPaths;
import com.guilhermepagio.aureus.backend.domain.Usuario;
import com.guilhermepagio.aureus.backend.domain.dto.ContaRequestDTO;
import com.guilhermepagio.aureus.backend.domain.dto.ContaResponseDTO;
import com.guilhermepagio.aureus.backend.repository.UsuarioRepository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@TestConstructor(autowireMode = TestConstructor.AutowireMode.ALL)
public class SecurityIT extends AbstractIntegrationTest {

    private final OAuth2LoginSuccessHandler oAuth2LoginSuccessHandler;
    private final WebEndpointsSupplier webEndpointsSupplier;
    private final UsuarioRepository usuarioRepository;

    public SecurityIT(
            final MockMvc mockMvc,
            final JwtUtil jwtUtil,
            @Value("${jwt.secret}") final String jwtSecret,
            final OAuth2LoginSuccessHandler oAuth2LoginSuccessHandler,
            final WebEndpointsSupplier webEndpointsSupplier,
            final UsuarioRepository usuarioRepository) {
        super(mockMvc, jwtUtil, jwtSecret);
        this.oAuth2LoginSuccessHandler = oAuth2LoginSuccessHandler;
        this.webEndpointsSupplier = webEndpointsSupplier;
        this.usuarioRepository = usuarioRepository;
    }

    @Test
    @DisplayName("Requisição para /api/** sem cookie AUREUS_SESSION deve retornar 401 Unauthorized")
    void requisicaoSemCookieDeveRetornar401() throws Exception {
        mockMvc.perform(get(ApiPaths.V1_CONTAS))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get(ApiPaths.V1_DESPESAS_FIXAS))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get(ApiPaths.V1_DESPESAS_VARIAVEIS))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get(ApiPaths.V1_RECEITAS_FIXAS))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get(ApiPaths.V1_RECEITAS_VARIAVEIS))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get(ApiPaths.V1_CATEGORIAS))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get(ApiPaths.V1_CONSOLIDACAO_POR_CONTA))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get(ApiPaths.V1_CONSOLIDACAO_POR_CATEGORIA))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post(ApiPaths.V1_CONTAS).with(csrf()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Requisição para /api/** com token expirado deve retornar 401 e limpar cookie com todos os atributos")
    void requisicaoComTokenExpiradoDeveRetornar401ELimparCookie() throws Exception {
        mockMvc.perform(get(ApiPaths.V1_CONTAS)
                .secure(false)
                .cookie(expiredAuthCookie("user-expirado")))
                .andExpect(status().isUnauthorized())
                .andExpect(header().exists(HttpHeaders.SET_COOKIE))
                .andExpect(header().stringValues(HttpHeaders.SET_COOKIE, hasItem(allOf(
                        containsString("AUREUS_SESSION=;"),
                        containsString("Max-Age=0"),
                        containsString("Path=/"),
                        containsString("HttpOnly"),
                        containsString("SameSite=Lax"),
                        not(containsString("; Secure"))
                ))));

        mockMvc.perform(get(ApiPaths.V1_CONTAS)
                .secure(true)
                .cookie(expiredAuthCookie("user-expirado")))
                .andExpect(status().isUnauthorized())
                .andExpect(header().exists(HttpHeaders.SET_COOKIE))
                .andExpect(header().stringValues(HttpHeaders.SET_COOKIE, hasItem(allOf(
                        containsString("AUREUS_SESSION=;"),
                        containsString("Max-Age=0"),
                        containsString("Path=/"),
                        containsString("HttpOnly"),
                        containsString("SameSite=Lax"),
                        containsString("; Secure")
                ))));
    }

    @Test
    @DisplayName("Requisição para /api/** com token inválido/malformado deve retornar 401 e limpar cookie com todos os atributos")
    void requisicaoComTokenInvalidoDeveRetornar401ELimparCookie() throws Exception {
        mockMvc.perform(get(ApiPaths.V1_CONTAS)
                .secure(false)
                .cookie(invalidAuthCookie()))
                .andExpect(status().isUnauthorized())
                .andExpect(header().exists(HttpHeaders.SET_COOKIE))
                .andExpect(header().stringValues(HttpHeaders.SET_COOKIE, hasItem(allOf(
                        containsString("AUREUS_SESSION=;"),
                        containsString("Max-Age=0"),
                        containsString("Path=/"),
                        containsString("HttpOnly"),
                        containsString("SameSite=Lax"),
                        not(containsString("; Secure"))
                ))));

        mockMvc.perform(get(ApiPaths.V1_CONTAS)
                .secure(true)
                .cookie(invalidAuthCookie()))
                .andExpect(status().isUnauthorized())
                .andExpect(header().exists(HttpHeaders.SET_COOKIE))
                .andExpect(header().stringValues(HttpHeaders.SET_COOKIE, hasItem(allOf(
                        containsString("AUREUS_SESSION=;"),
                        containsString("Max-Age=0"),
                        containsString("Path=/"),
                        containsString("HttpOnly"),
                        containsString("SameSite=Lax"),
                        containsString("; Secure")
                ))));
    }

    @Test
    @DisplayName("Requisição para /api/** com token válido deve retornar 200 OK")
    void requisicaoComTokenValidoDeveRetornar200() throws Exception {
        mockMvc.perform(get(ApiPaths.V1_CONTAS)
                .cookie(authCookie("user-valido")))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Requisição POST autenticada sem token CSRF deve retornar 403 Forbidden e não persistir dados")
    void requisicaoMutanteSemCsrfDeveRetornar403() throws Exception {
        final String tenant = "user-csrf-post-" + UUID.randomUUID();

        mockMvc.perform(post(ApiPaths.V1_CONTAS)
                .cookie(authCookie(tenant))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"descricao\":\"Teste CSRF\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get(ApiPaths.V1_CONTAS)
                .cookie(authCookie(tenant)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    @DisplayName("Requisições PUT e DELETE autenticadas sem token CSRF devem retornar 403 Forbidden e manter registro intacto")
    void requisicoesPutEDeleteSemCsrfDevemRetornar403EManterRegistroIntacto() throws Exception {
        final String tenant = "user-csrf-put-del-" + UUID.randomUUID();
        final String descricaoOriginal = "Conta Original";
        final String observacoesOriginais = "Obs Original";

        final ContaRequestDTO criacao = new ContaRequestDTO(descricaoOriginal, observacoesOriginais);
        final MvcResult result = mockMvc.perform(post(ApiPaths.V1_CONTAS)
                .cookie(authCookie(tenant))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(criacao)))
                .andExpect(status().isOk())
                .andReturn();
        final ContaResponseDTO contaCriada = objectMapper.readValue(
                result.getResponse().getContentAsString(), ContaResponseDTO.class);

        final ContaRequestDTO alteracaoSemCsrf = new ContaRequestDTO("Conta Alterada", "Obs Alterada");
        mockMvc.perform(put(ApiPaths.V1_CONTAS + "/" + contaCriada.id())
                .cookie(authCookie(tenant))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(alteracaoSemCsrf)))
                .andExpect(status().isForbidden());

        mockMvc.perform(get(ApiPaths.V1_CONTAS + "/" + contaCriada.id())
                .cookie(authCookie(tenant)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.descricao").value(descricaoOriginal))
                .andExpect(jsonPath("$.observacoes").value(observacoesOriginais));

        mockMvc.perform(delete(ApiPaths.V1_CONTAS + "/" + contaCriada.id())
                .cookie(authCookie(tenant)))
                .andExpect(status().isForbidden());

        mockMvc.perform(get(ApiPaths.V1_CONTAS + "/" + contaCriada.id())
                .cookie(authCookie(tenant)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.descricao").value(descricaoOriginal))
                .andExpect(jsonPath("$.observacoes").value(observacoesOriginais));
    }

    @Test
    @DisplayName("Endpoint /api/v1/auth/me deve retornar 401 para anônimo, principal não numérico e usuário ausente, e 200 para usuário existente; /api/v1/auth/logout deve exigir CSRF e expirar cookie com todos os atributos em HTTP e HTTPS")
    void endpointsDeAuthDevemFuncionarCorretamente() throws Exception {
        final Usuario usuarioExistente = criarUsuarioTeste();
        final String usuarioExistenteId = String.valueOf(usuarioExistente.getId());

        mockMvc.perform(get(ApiPaths.V1_AUTH_ME))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get(ApiPaths.V1_AUTH_ME).cookie(authCookie(usuarioExistenteId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.subjectId").value(usuarioExistenteId))
                .andExpect(jsonPath("$.fotoPerfil").value(usuarioExistente.getFotoPerfil()));

        mockMvc.perform(get(ApiPaths.V1_AUTH_ME).secure(false).cookie(authCookie("subject-invalido")))
                .andExpect(status().isUnauthorized())
                .andExpect(header().exists(HttpHeaders.SET_COOKIE))
                .andExpect(header().stringValues(HttpHeaders.SET_COOKIE, hasItem(cookieSessaoExpirado(false))));

        mockMvc.perform(get(ApiPaths.V1_AUTH_ME).secure(true).cookie(authCookie("subject-invalido")))
                .andExpect(status().isUnauthorized())
                .andExpect(header().exists(HttpHeaders.SET_COOKIE))
                .andExpect(header().stringValues(HttpHeaders.SET_COOKIE, hasItem(cookieSessaoExpirado(true))));

        mockMvc.perform(get(ApiPaths.V1_AUTH_ME).secure(false).cookie(authCookie("999999999")))
                .andExpect(status().isUnauthorized())
                .andExpect(header().exists(HttpHeaders.SET_COOKIE))
                .andExpect(header().stringValues(HttpHeaders.SET_COOKIE, hasItem(cookieSessaoExpirado(false))));

        mockMvc.perform(get(ApiPaths.V1_AUTH_ME).secure(true).cookie(authCookie("999999999")))
                .andExpect(status().isUnauthorized())
                .andExpect(header().exists(HttpHeaders.SET_COOKIE))
                .andExpect(header().stringValues(HttpHeaders.SET_COOKIE, hasItem(cookieSessaoExpirado(true))));

        mockMvc.perform(get(ApiPaths.V1_AUTH_LOGOUT))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post(ApiPaths.V1_AUTH_ME).with(csrf()))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get(ApiPaths.V1_AUTH_LOGOUT).cookie(authCookie(usuarioExistenteId)))
                .andExpect(status().isMethodNotAllowed());

        mockMvc.perform(post(ApiPaths.V1_AUTH_ME).cookie(authCookie(usuarioExistenteId)).with(csrf()))
                .andExpect(status().isMethodNotAllowed());

        mockMvc.perform(post(ApiPaths.V1_AUTH_LOGOUT))
                .andExpect(status().isForbidden());

        mockMvc.perform(post(ApiPaths.V1_AUTH_LOGOUT).cookie(authCookie("1")))
                .andExpect(status().isForbidden());

        mockMvc.perform(post(ApiPaths.V1_AUTH_LOGOUT)
                .secure(false)
                .with(csrf()))
                .andExpect(status().isNoContent())
                .andExpect(header().exists(HttpHeaders.SET_COOKIE))
                .andExpect(header().stringValues(HttpHeaders.SET_COOKIE, hasItem(cookieSessaoExpirado(false))));

        mockMvc.perform(post(ApiPaths.V1_AUTH_LOGOUT)
                .secure(false)
                .cookie(authCookie("1"))
                .with(csrf()))
                .andExpect(status().isNoContent())
                .andExpect(header().exists(HttpHeaders.SET_COOKIE))
                .andExpect(header().stringValues(HttpHeaders.SET_COOKIE, hasItem(cookieSessaoExpirado(false))));

        mockMvc.perform(post(ApiPaths.V1_AUTH_LOGOUT)
                .secure(true)
                .cookie(authCookie("1"))
                .with(csrf()))
                .andExpect(status().isNoContent())
                .andExpect(header().exists(HttpHeaders.SET_COOKIE))
                .andExpect(header().stringValues(HttpHeaders.SET_COOKIE, hasItem(cookieSessaoExpirado(true))));
    }

    @Test
    @DisplayName("Allowlist pública deve preservar fluxo OAuth2 e /actuator/health sem detalhes, negando /actuator/env e rotas fora da allowlist")
    void allowlistPublicaEPoliticaActuatorDevemNegarRotasNaoAutorizadas() throws Exception {
        assertThat(webEndpointsSupplier.getEndpoints())
                .extracting(ExposableWebEndpoint::getEndpointId)
                .containsExactly(EndpointId.of("health"));

        mockMvc.perform(get("/api/oauth2/authorization/google"))
                .andExpect(status().isFound())
                .andExpect(header().string(HttpHeaders.LOCATION, containsString("accounts.google.com")));

        mockMvc.perform(get("/login/oauth2/code/google"))
                .andExpect(status().isFound())
                .andExpect(header().string(HttpHeaders.LOCATION, containsString("/login?error=true")));

        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.components").doesNotExist());

        mockMvc.perform(get("/actuator/health").cookie(authCookie("1")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.components").doesNotExist());

        final int statusErrorAnonimo = mockMvc.perform(get("/error"))
                .andReturn().getResponse().getStatus();
        assertThat(statusErrorAnonimo).isNotIn(401, 403);

        final int statusErrorAutenticado = mockMvc.perform(get("/error").cookie(authCookie("1")))
                .andReturn().getResponse().getStatus();
        assertThat(statusErrorAutenticado).isNotIn(401, 403);

        mockMvc.perform(get("/actuator"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/actuator").cookie(authCookie("1")))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/actuator/env"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/actuator/env").cookie(authCookie("1")))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/actuator/beans"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/actuator/beans").cookie(authCookie("1")))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/login"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/login").cookie(authCookie("1")))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/oauth2/invalido"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/oauth2/invalido").cookie(authCookie("1")))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/rota-inexistente"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/rota-inexistente").cookie(authCookie("1")))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/").cookie(authCookie("1")))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("OAuth2LoginSuccessHandler deve emitir cookie AUREUS_SESSION com HttpOnly, Path=/, SameSite=Lax, Max-Age coerente com jwt.expiration e Secure condicionado ao transporte")
    void oauth2LoginSuccessHandlerDeveEmitirCookieComAtributosDeSegurancaEmHttpEHttps() throws Exception {
        final String googleSub = "google-sub-" + UUID.randomUUID();
        final OAuth2User oAuth2User = new DefaultOAuth2User(
                List.of(new SimpleGrantedAuthority("ROLE_USER")),
                Map.of(
                        "sub", googleSub,
                        "email", "usuario@aureus.test",
                        "name", "Usuario Teste"
                ),
                "sub"
        );
        final OAuth2AuthenticationToken authToken = new OAuth2AuthenticationToken(
                oAuth2User, oAuth2User.getAuthorities(), "google");
        final long expectedMaxAgeSeconds = jwtUtil.getExpiration() / 1000;
        assertThat(expectedMaxAgeSeconds).isEqualTo(86400L);

        final MockHttpServletRequest httpRequest = new MockHttpServletRequest("GET", "/login/oauth2/code/google");
        httpRequest.setSecure(false);
        final MockHttpServletResponse httpResponse = new MockHttpServletResponse();

        oAuth2LoginSuccessHandler.onAuthenticationSuccess(httpRequest, httpResponse, authToken);

        assertThat(httpResponse.getStatus()).isEqualTo(302);
        assertThat(httpResponse.getRedirectedUrl()).isEqualTo("http://localhost:5173");

        final String setCookieHttp = httpResponse.getHeader(HttpHeaders.SET_COOKIE);
        assertThat(setCookieHttp)
                .isNotNull()
                .contains("AUREUS_SESSION=")
                .contains("HttpOnly")
                .contains("Path=/")
                .contains("SameSite=Lax")
                .contains("Max-Age=" + expectedMaxAgeSeconds)
                .doesNotContain("; Secure");

        final String jwtHttp = extrairValorCookieSessao(setCookieHttp);
        assertThat(jwtHttp).isNotBlank();
        jwtUtil.validateToken(jwtHttp);
        assertThat(jwtUtil.getSubject(jwtHttp)).isNotBlank();

        final MockHttpServletRequest httpsRequest = new MockHttpServletRequest("GET", "/login/oauth2/code/google");
        httpsRequest.setSecure(true);
        final MockHttpServletResponse httpsResponse = new MockHttpServletResponse();

        oAuth2LoginSuccessHandler.onAuthenticationSuccess(httpsRequest, httpsResponse, authToken);

        assertThat(httpsResponse.getStatus()).isEqualTo(302);
        assertThat(httpsResponse.getRedirectedUrl()).isEqualTo("http://localhost:5173");

        final String setCookieHttps = httpsResponse.getHeader(HttpHeaders.SET_COOKIE);
        assertThat(setCookieHttps)
                .isNotNull()
                .contains("AUREUS_SESSION=")
                .contains("HttpOnly")
                .contains("Path=/")
                .contains("SameSite=Lax")
                .contains("Max-Age=" + expectedMaxAgeSeconds)
                .contains("; Secure");

        final String jwtHttps = extrairValorCookieSessao(setCookieHttps);
        assertThat(jwtHttps).isNotBlank();
        jwtUtil.validateToken(jwtHttps);
        assertThat(jwtUtil.getSubject(jwtHttps)).isEqualTo(jwtUtil.getSubject(jwtHttp));
    }

    @Test
    @ExtendWith(OutputCaptureExtension.class)
    @DisplayName("Requisições HTTP no Spring Boot devem formatar logs de console com correlação [req: e tenant:] para autenticado e anônimo")
    void requisicoesDevemEmitirLogFormatadoComReqETenantNoConsole(final CapturedOutput output) throws Exception {
        final String usuarioId = "user-log-console-" + UUID.randomUUID();
        final ContaRequestDTO contaDto = new ContaRequestDTO("Conta Teste", "Obs");

        mockMvc.perform(post(ApiPaths.V1_CONTAS)
                .cookie(authCookie(usuarioId))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(contaDto)))
                .andExpect(status().isOk());

        mockMvc.perform(post(ApiPaths.V1_AUTH_LOGOUT)
                .with(csrf()))
                .andExpect(status().isNoContent());

        final String allLogs = output.getAll();
        assertThat(allLogs)
                .contains("[req:")
                .contains("tenant:" + usuarioId + "]")
                .contains("Operação de cadastro concluída: entidade=Conta operacao=CRIAR")
                .contains("tenant:anon]")
                .contains("Sessão encerrada via logout: method=POST uri=" + ApiPaths.V1_AUTH_LOGOUT + " resultado=sucesso");
    }

    @Test
    @ExtendWith(OutputCaptureExtension.class)
    @DisplayName("Rotas ativas /api/v1/... devem responder nos literais exatos via SecurityConfig e registrar URI v1 no logout")
    void rotasAtivasV1DevemResponderNosLiteraisExatos(final CapturedOutput output) throws Exception {
        final Usuario usuario = criarUsuarioTeste();
        final String usuarioId = String.valueOf(usuario.getId());

        mockMvc.perform(get("/api/v1/auth/me"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/auth/me").cookie(authCookie(usuarioId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.subjectId").value(usuarioId))
                .andExpect(jsonPath("$.fotoPerfil").value(usuario.getFotoPerfil()));

        final List<String> recursosCrudV1 = List.of(
                "/api/v1/contas",
                "/api/v1/categorias",
                "/api/v1/despesas-fixas",
                "/api/v1/despesas-variaveis",
                "/api/v1/receitas-fixas",
                "/api/v1/receitas-variaveis"
        );
        for (final String rota : recursosCrudV1) {
            mockMvc.perform(get(rota))
                    .andExpect(status().isUnauthorized());
            mockMvc.perform(get(rota).cookie(authCookie(usuarioId)))
                    .andExpect(status().isOk());
        }

        mockMvc.perform(get("/api/v1/consolidacao/por-conta").param("mesAno", "2026-01"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/consolidacao/por-conta")
                .param("mesAno", "2026-01")
                .cookie(authCookie(usuarioId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.receitas").isArray())
                .andExpect(jsonPath("$.despesas").isArray())
                .andExpect(jsonPath("$.saldoHistoricoPreGrade").isNumber());

        mockMvc.perform(get("/api/v1/consolidacao/por-categoria").param("mesAno", "2026-01"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/consolidacao/por-categoria")
                .param("mesAno", "2026-01")
                .cookie(authCookie(usuarioId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.despesas").isArray());

        mockMvc.perform(post("/api/v1/auth/logout")
                .cookie(authCookie(usuarioId))
                .with(csrf()))
                .andExpect(status().isNoContent())
                .andExpect(header().stringValues(HttpHeaders.SET_COOKIE, hasItem(allOf(
                        containsString("AUREUS_SESSION=;"),
                        containsString("Max-Age=0"),
                        containsString("Path=/"),
                        containsString("HttpOnly"),
                        containsString("SameSite=Lax")
                ))));

        assertThat(output.getAll())
                .contains("Sessão encerrada via logout: method=POST uri=/api/v1/auth/logout resultado=sucesso");
    }

    @Test
    @DisplayName("Rotas legadas sem prefixo /v1 devem ser rejeitadas após cutover direto")
    void rotasLegadasForaDeV1DevemSerRejeitadas() throws Exception {
        final String usuarioId = "user-legado-" + UUID.randomUUID();
        final List<String> recursosCrudLegados = List.of(
                "/api/contas",
                "/api/categorias",
                "/api/despesas-fixas",
                "/api/despesas-variaveis",
                "/api/receitas-fixas",
                "/api/receitas-variaveis"
        );
        final List<String> rotasLegadasGet = List.of(
                "/api/contas",
                "/api/categorias",
                "/api/despesas-fixas",
                "/api/despesas-variaveis",
                "/api/receitas-fixas",
                "/api/receitas-variaveis",
                "/api/consolidacao/por-conta",
                "/api/consolidacao/por-categoria",
                "/api/auth/me"
        );

        for (final String rota : rotasLegadasGet) {
            mockMvc.perform(get(rota))
                    .andExpect(status().isUnauthorized());

            mockMvc.perform(get(rota).cookie(authCookie(usuarioId)))
                    .andExpect(status().isNotFound());
        }

        for (final String rota : recursosCrudLegados) {
            assertMutacaoLegadaRejeitada(HttpMethod.POST, rota, usuarioId);
            assertMutacaoLegadaRejeitada(HttpMethod.PUT, rota + "/1", usuarioId);
            assertMutacaoLegadaRejeitada(HttpMethod.DELETE, rota + "/1", usuarioId);
        }

        assertMutacaoLegadaRejeitada(HttpMethod.POST, "/api/auth/me", usuarioId);
        assertMutacaoLegadaRejeitada(HttpMethod.POST, "/api/auth/logout", usuarioId);
    }

    private void assertMutacaoLegadaRejeitada(final HttpMethod method, final String path, final String usuarioId) throws Exception {
        mockMvc.perform(request(method, path))
                .andExpect(status().isForbidden());
        mockMvc.perform(request(method, path).cookie(authCookie(usuarioId)))
                .andExpect(status().isForbidden());
        mockMvc.perform(request(method, path).with(csrf()))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(request(method, path).cookie(authCookie(usuarioId)).with(csrf()))
                .andExpect(status().isNotFound());
    }

    private Matcher<String> cookieSessaoExpirado(final boolean expectSecure) {
        return allOf(
                containsString("AUREUS_SESSION=;"),
                containsString("Max-Age=0"),
                containsString("Path=/"),
                containsString("HttpOnly"),
                containsString("SameSite=Lax"),
                expectSecure ? containsString("; Secure") : not(containsString("; Secure"))
        );
    }

    private Usuario criarUsuarioTeste() {
        final String sufixo = UUID.randomUUID().toString();
        return usuarioRepository.save(Usuario.builder()
                .googleSubjectId("sub-" + sufixo)
                .email("usuario-" + sufixo + "@aureus.test")
                .nome("Usuário Teste")
                .fotoPerfil("https://cdn.example/avatar-" + sufixo + ".png")
                .build());
    }

    private String extrairValorCookieSessao(final String setCookieHeader) {
        final String prefix = "AUREUS_SESSION=";
        final int idx = setCookieHeader == null ? -1 : setCookieHeader.indexOf(prefix);
        if (idx < 0) {
            return "";
        }
        final int start = idx + prefix.length();
        final int end = setCookieHeader.indexOf(';', start);
        return end >= 0 ? setCookieHeader.substring(start, end) : setCookieHeader.substring(start);
    }
}

