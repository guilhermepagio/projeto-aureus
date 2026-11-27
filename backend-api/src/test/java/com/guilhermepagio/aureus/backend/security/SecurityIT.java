package com.guilhermepagio.aureus.backend.security;

import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.hamcrest.Matcher;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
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
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.test.web.support.WebTestUtils;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.test.context.TestConstructor;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import jakarta.servlet.http.Cookie;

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

    @Test
    @ExtendWith(OutputCaptureExtension.class)
    @DisplayName("Rejeição CSRF 403 anônima (ausente e inválida) deve logar WARN correlacionado com MDC tenant:anon, não vazar tokens e limpar contextos")
    void rejeicaoCsrfAnonimaDeveLogarWarnComMdcELimparContextos(final CapturedOutput output) throws Exception {
        executarComCookieCsrfTokenRepositoryReal(() -> {
            final Logger securityLogger = (Logger) LoggerFactory.getLogger("com.guilhermepagio.aureus.backend.security");
            final ListAppender<ILoggingEvent> appender = new ListAppender<>();
            appender.start();
            securityLogger.addAppender(appender);
            try {
                // 1. CSRF ausente (sem cookie XSRF-TOKEN nem header)
                mockMvc.perform(post(ApiPaths.V1_CONTAS)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"descricao\":\"Anon Sem CSRF\"}"))
                        .andExpect(status().isForbidden());

                assertContextosEMdcLimpos();

                final List<ILoggingEvent> missingWarnings = appender.list.stream()
                        .filter(e -> e.getLevel() == Level.WARN && e.getFormattedMessage().contains("status=403"))
                        .toList();
                assertThat(missingWarnings).hasSize(1);
                final ILoggingEvent missingEvent = missingWarnings.get(0);
                final String reqIdMissing = missingEvent.getMDCPropertyMap().get("requestId");
                assertThat(reqIdMissing).isNotBlank().hasSize(8);
                assertThat(missingEvent.getMDCPropertyMap()).containsEntry("tenantId", "anon");
                assertThat(missingEvent.getFormattedMessage())
                        .contains("status=403")
                        .contains("method=POST")
                        .contains("uri=" + ApiPaths.V1_CONTAS)
                        .contains("resultado=acesso_negado")
                        .contains("motivo=csrf_token_ausente")
                        .contains("excecao=MissingCsrfTokenException");
                assertThat(output.getAll()).contains("[req:" + reqIdMissing + " tenant:anon]");

                // 2. CSRF inválido real (cookie XSRF-TOKEN presente, header X-XSRF-TOKEN divergente, sem .with(csrf()))
                appender.list.clear();
                final String secretCookieXsrf = "xsrf-cookie-secret-" + UUID.randomUUID();
                final String secretHeaderXsrf = "xsrf-header-secret-" + UUID.randomUUID();
                mockMvc.perform(post(ApiPaths.V1_CONTAS)
                        .cookie(new Cookie("XSRF-TOKEN", secretCookieXsrf))
                        .header("X-XSRF-TOKEN", secretHeaderXsrf)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"descricao\":\"Anon CSRF Invalido\"}"))
                        .andExpect(status().isForbidden());

                assertContextosEMdcLimpos();

                final List<ILoggingEvent> invalidWarnings = appender.list.stream()
                        .filter(e -> e.getLevel() == Level.WARN && e.getFormattedMessage().contains("status=403"))
                        .toList();
                assertThat(invalidWarnings).hasSize(1);
                final ILoggingEvent invalidEvent = invalidWarnings.get(0);
                final String reqIdInvalid = invalidEvent.getMDCPropertyMap().get("requestId");
                assertThat(reqIdInvalid).isNotBlank().hasSize(8);
                assertThat(invalidEvent.getMDCPropertyMap()).containsEntry("tenantId", "anon");
                assertThat(invalidEvent.getFormattedMessage())
                        .contains("status=403")
                        .contains("method=POST")
                        .contains("uri=" + ApiPaths.V1_CONTAS)
                        .contains("resultado=acesso_negado")
                        .contains("motivo=csrf_token_invalido")
                        .contains("excecao=InvalidCsrfTokenException");
                assertThat(output.getAll())
                        .contains("[req:" + reqIdInvalid + " tenant:anon]")
                        .doesNotContain(secretCookieXsrf)
                        .doesNotContain(secretHeaderXsrf);
            } finally {
                securityLogger.detachAppender(appender);
                appender.stop();
            }
        });
    }

    @Test
    @ExtendWith(OutputCaptureExtension.class)
    @DisplayName("Rejeição CSRF 403 autenticada (ausente e inválida) em POST/PUT/DELETE deve logar WARN com tenantId real no MDC, sem mutação e sem vazar sessão")
    void rejeicaoCsrfAutenticadaDeveLogarWarnComTenantRealNoMdc(final CapturedOutput output) throws Exception {
        executarComCookieCsrfTokenRepositoryReal(() -> {
            final String tenant = "42";
            final Cookie sessionCookie = authCookie(tenant);
            final String sessionToken = sessionCookie.getValue();
            final String validXsrf = "xsrf-valid-" + UUID.randomUUID();

            // Cria registro inicial via double-submit CSRF real para verificar ausência de mutação nas rejeições seguintes
            final MvcResult createdResult = mockMvc.perform(post(ApiPaths.V1_CONTAS)
                    .cookie(sessionCookie, new Cookie("XSRF-TOKEN", validXsrf))
                    .header("X-XSRF-TOKEN", validXsrf)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"descricao\":\"Conta Original 42\",\"observacoes\":\"Obs 42\"}"))
                    .andExpect(status().isOk())
                    .andReturn();
            assertContextosEMdcLimpos();
            final Long contaId = objectMapper.readValue(createdResult.getResponse().getContentAsString(), ContaResponseDTO.class).id();

            final Logger securityLogger = (Logger) LoggerFactory.getLogger("com.guilhermepagio.aureus.backend.security");
            final ListAppender<ILoggingEvent> appender = new ListAppender<>();
            appender.start();
            securityLogger.addAppender(appender);
            try {
                mockMvc.perform(post(ApiPaths.V1_CONTAS)
                        .cookie(sessionCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"descricao\":\"Auth Sem CSRF\"}"))
                        .andExpect(status().isForbidden());
                assertContextosEMdcLimpos();

                mockMvc.perform(put(ApiPaths.V1_CONTAS + "/" + contaId)
                        .cookie(sessionCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"descricao\":\"Auth Put Sem CSRF\"}"))
                        .andExpect(status().isForbidden());
                assertContextosEMdcLimpos();

                mockMvc.perform(delete(ApiPaths.V1_CONTAS + "/" + contaId)
                        .cookie(sessionCookie))
                        .andExpect(status().isForbidden());
                assertContextosEMdcLimpos();

                final String secretCookieXsrf = "xsrf-auth-cookie-" + UUID.randomUUID();
                final String secretHeaderXsrf = "xsrf-auth-header-" + UUID.randomUUID();
                mockMvc.perform(post(ApiPaths.V1_CONTAS)
                        .cookie(sessionCookie, new Cookie("XSRF-TOKEN", secretCookieXsrf))
                        .header("X-XSRF-TOKEN", secretHeaderXsrf)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"descricao\":\"Auth CSRF Invalido\"}"))
                        .andExpect(status().isForbidden());
                assertContextosEMdcLimpos();

                final List<ILoggingEvent> warnings = appender.list.stream()
                        .filter(e -> e.getLevel() == Level.WARN && e.getFormattedMessage().contains("status=403"))
                        .toList();
                assertThat(warnings).hasSize(4);

                assertThat(warnings.get(0).getFormattedMessage())
                        .contains("method=POST").contains("uri=" + ApiPaths.V1_CONTAS).contains("motivo=csrf_token_ausente");
                assertThat(warnings.get(1).getFormattedMessage())
                        .contains("method=PUT").contains("uri=" + ApiPaths.V1_CONTAS + "/" + contaId).contains("motivo=csrf_token_ausente");
                assertThat(warnings.get(2).getFormattedMessage())
                        .contains("method=DELETE").contains("uri=" + ApiPaths.V1_CONTAS + "/" + contaId).contains("motivo=csrf_token_ausente");
                assertThat(warnings.get(3).getFormattedMessage())
                        .contains("method=POST").contains("uri=" + ApiPaths.V1_CONTAS)
                        .contains("motivo=csrf_token_invalido").contains("excecao=InvalidCsrfTokenException");

                for (final ILoggingEvent ev : warnings) {
                    final String reqId = ev.getMDCPropertyMap().get("requestId");
                    assertThat(reqId).isNotBlank().hasSize(8);
                    assertThat(ev.getMDCPropertyMap()).containsEntry("tenantId", tenant);
                    assertThat(ev.getFormattedMessage())
                            .doesNotContain(sessionToken)
                            .doesNotContain(secretCookieXsrf)
                            .doesNotContain(secretHeaderXsrf);
                    assertThat(output.getAll()).contains("[req:" + reqId + " tenant:" + tenant + "]");
                }
                assertThat(output.getAll())
                        .doesNotContain(sessionToken)
                        .doesNotContain(secretCookieXsrf)
                        .doesNotContain(secretHeaderXsrf);

                // Garante ausência de mutação no banco após todas as rejeições CSRF 403
                mockMvc.perform(get(ApiPaths.V1_CONTAS)
                        .cookie(sessionCookie))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.length()").value(1))
                        .andExpect(jsonPath("$[0].id").value(contaId))
                        .andExpect(jsonPath("$[0].descricao").value("Conta Original 42"))
                        .andExpect(jsonPath("$[0].observacoes").value("Obs 42"));
                assertContextosEMdcLimpos();

                // Limpeza do registro de teste com CSRF válido
                mockMvc.perform(delete(ApiPaths.V1_CONTAS + "/" + contaId)
                        .cookie(sessionCookie, new Cookie("XSRF-TOKEN", validXsrf))
                        .header("X-XSRF-TOKEN", validXsrf))
                        .andExpect(status().isNoContent());
                assertContextosEMdcLimpos();
            } finally {
                securityLogger.detachAppender(appender);
                appender.stop();
            }
        });
    }

    @FunctionalInterface
    private interface ThrowingAction {
        void run() throws Exception;
    }

    private void executarComCookieCsrfTokenRepositoryReal(final ThrowingAction action) throws Exception {
        final MockHttpServletRequest probeRequest = new MockHttpServletRequest(
                mockMvc.getDispatcherServlet().getServletContext(), "POST", ApiPaths.V1_CONTAS);
        final CsrfTokenRepository previous = WebTestUtils.getCsrfTokenRepository(probeRequest);
        WebTestUtils.setCsrfTokenRepository(probeRequest, CookieCsrfTokenRepository.withHttpOnlyFalse());
        try {
            action.run();
        } finally {
            WebTestUtils.setCsrfTokenRepository(probeRequest, previous);
        }
    }

    @Test
    @ExtendWith(OutputCaptureExtension.class)
    @DisplayName("Rejeição CSRF 403 com JWT expirado ou adulterado deve expirar cookie e correlacionar ambos os logs WARN com mesmo requestId e tenant:anon")
    void rejeicaoCsrfComJwtInvalidoDeveCorrelacionarLogsComMesmoRequestId(final CapturedOutput output) throws Exception {
        final Logger securityLogger = (Logger) LoggerFactory.getLogger("com.guilhermepagio.aureus.backend.security");
        final ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        securityLogger.addAppender(appender);
        try {
            final Cookie expiredCookie = expiredAuthCookie("user-expired-csrf");
            mockMvc.perform(post(ApiPaths.V1_CONTAS)
                    .cookie(expiredCookie)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"descricao\":\"Expirado Sem CSRF\"}"))
                    .andExpect(status().isForbidden())
                    .andExpect(header().stringValues(HttpHeaders.SET_COOKIE, hasItem(cookieSessaoExpirado(false))));
            assertContextosEMdcLimpos();

            final List<ILoggingEvent> expiredWarnings = appender.list.stream()
                    .filter(e -> e.getLevel() == Level.WARN)
                    .toList();
            assertThat(expiredWarnings).hasSize(2);
            final String reqIdExpired = expiredWarnings.get(0).getMDCPropertyMap().get("requestId");
            assertThat(reqIdExpired).isNotBlank().hasSize(8);
            assertThat(expiredWarnings.get(0).getMDCPropertyMap()).containsEntry("tenantId", "anon");
            assertThat(expiredWarnings.get(0).getFormattedMessage()).contains("motivo=token_expirado");
            assertThat(expiredWarnings.get(1).getMDCPropertyMap())
                    .containsEntry("requestId", reqIdExpired)
                    .containsEntry("tenantId", "anon");
            assertThat(expiredWarnings.get(1).getFormattedMessage()).contains("motivo=csrf_token_ausente");

            appender.list.clear();
            final Cookie invalidCookie = invalidAuthCookie();
            mockMvc.perform(post(ApiPaths.V1_CONTAS)
                    .cookie(invalidCookie)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"descricao\":\"Adulterado Sem CSRF\"}"))
                    .andExpect(status().isForbidden())
                    .andExpect(header().stringValues(HttpHeaders.SET_COOKIE, hasItem(cookieSessaoExpirado(false))));
            assertContextosEMdcLimpos();

            final List<ILoggingEvent> invalidWarnings = appender.list.stream()
                    .filter(e -> e.getLevel() == Level.WARN)
                    .toList();
            assertThat(invalidWarnings).hasSize(2);
            final String reqIdInvalid = invalidWarnings.get(0).getMDCPropertyMap().get("requestId");
            assertThat(reqIdInvalid).isNotBlank().hasSize(8);
            assertThat(invalidWarnings.get(0).getMDCPropertyMap()).containsEntry("tenantId", "anon");
            assertThat(invalidWarnings.get(0).getFormattedMessage()).contains("motivo=token_invalido");
            assertThat(invalidWarnings.get(1).getMDCPropertyMap())
                    .containsEntry("requestId", reqIdInvalid)
                    .containsEntry("tenantId", "anon");
            assertThat(invalidWarnings.get(1).getFormattedMessage()).contains("motivo=csrf_token_ausente");

            assertThat(output.getAll())
                    .contains("[req:" + reqIdExpired + " tenant:anon]")
                    .contains("[req:" + reqIdInvalid + " tenant:anon]")
                    .doesNotContain(expiredCookie.getValue())
                    .doesNotContain(invalidCookie.getValue());
        } finally {
            securityLogger.detachAppender(appender);
            appender.stop();
        }
    }

    @Test
    @ExtendWith(OutputCaptureExtension.class)
    @DisplayName("Falha OAuth2 no callback deve retornar 302 e logar WARN correlacionado com tenant:anon sem vazar code, state ou query string")
    void falhaOAuth2NoCallbackDeveLogarWarnCorrelacionadoSemVazarCodeOuState(final CapturedOutput output) throws Exception {
        final Logger securityLogger = (Logger) LoggerFactory.getLogger("com.guilhermepagio.aureus.backend.security");
        final ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        securityLogger.addAppender(appender);
        try {
            final String secretCode = "oauth-code-secreto-" + UUID.randomUUID();
            final String secretState = "oauth-state-secreto-" + UUID.randomUUID();

            // 1. Callback direto sem sessão OAuth2 prévia
            mockMvc.perform(get(ApiPaths.OAUTH2_GOOGLE_CALLBACK)
                    .param("error", "access_denied")
                    .param("code", secretCode)
                    .param("state", secretState))
                    .andExpect(status().isFound())
                    .andExpect(header().string(HttpHeaders.LOCATION, "http://localhost:5173/login?error=true"));
            assertContextosEMdcLimpos();

            final List<ILoggingEvent> directWarnings = appender.list.stream()
                    .filter(e -> e.getLevel() == Level.WARN)
                    .toList();
            assertThat(directWarnings).hasSize(1);
            final ILoggingEvent directEvent = directWarnings.get(0);
            final String reqIdDirect = directEvent.getMDCPropertyMap().get("requestId");
            assertThat(reqIdDirect).isNotBlank().hasSize(8);
            assertThat(directEvent.getMDCPropertyMap()).containsEntry("tenantId", "anon");
            assertThat(directEvent.getFormattedMessage())
                    .contains("status=302")
                    .contains("method=GET")
                    .contains("uri=" + ApiPaths.OAUTH2_GOOGLE_CALLBACK)
                    .contains("resultado=falha_autenticacao")
                    .contains("motivo=oauth2_authorization_request_not_found")
                    .contains("excecao=OAuth2AuthenticationException")
                    .doesNotContain(secretCode)
                    .doesNotContain(secretState);
            assertThat(output.getAll())
                    .contains("[req:" + reqIdDirect + " tenant:anon]")
                    .doesNotContain(secretCode)
                    .doesNotContain(secretState);

            // 2. Callback com sessão OAuth2 iniciada e error=access_denied (fluxo RFC 6749 sem code)
            appender.list.clear();
            final MvcResult authInit = mockMvc.perform(get(ApiPaths.OAUTH2_GOOGLE_AUTHORIZATION))
                    .andExpect(status().isFound())
                    .andReturn();
            assertContextosEMdcLimpos();
            final MockHttpSession session = (MockHttpSession) authInit.getRequest().getSession(false);
            final String location = authInit.getResponse().getHeader(HttpHeaders.LOCATION);
            final String sessionState = extrairQueryParam(location, "state");
            assertThat(session).isNotNull();
            assertThat(sessionState).isNotBlank();

            mockMvc.perform(get(ApiPaths.OAUTH2_GOOGLE_CALLBACK)
                    .session(session)
                    .param("error", "access_denied")
                    .param("state", sessionState))
                    .andExpect(status().isFound())
                    .andExpect(header().string(HttpHeaders.LOCATION, "http://localhost:5173/login?error=true"));
            assertContextosEMdcLimpos();

            final List<ILoggingEvent> accessDeniedWarnings = appender.list.stream()
                    .filter(e -> e.getLevel() == Level.WARN)
                    .toList();
            assertThat(accessDeniedWarnings).hasSize(1);
            final ILoggingEvent accessDeniedEvent = accessDeniedWarnings.get(0);
            final String reqIdAccessDenied = accessDeniedEvent.getMDCPropertyMap().get("requestId");
            assertThat(reqIdAccessDenied).isNotBlank().hasSize(8);
            assertThat(accessDeniedEvent.getMDCPropertyMap()).containsEntry("tenantId", "anon");
            assertThat(accessDeniedEvent.getFormattedMessage())
                    .contains("status=302")
                    .contains("method=GET")
                    .contains("uri=" + ApiPaths.OAUTH2_GOOGLE_CALLBACK)
                    .contains("resultado=falha_autenticacao")
                    .contains("motivo=oauth2_access_denied")
                    .contains("excecao=OAuth2AuthenticationException")
                    .doesNotContain(sessionState);
            assertThat(output.getAll())
                    .contains("[req:" + reqIdAccessDenied + " tenant:anon]")
                    .doesNotContain(sessionState);

            // 3. Callback com sessão OAuth2 iniciada e state divergente -> authorization_request_not_found sem vazar code/state
            appender.list.clear();
            final MvcResult authInit2 = mockMvc.perform(get(ApiPaths.OAUTH2_GOOGLE_AUTHORIZATION))
                    .andExpect(status().isFound())
                    .andReturn();
            assertContextosEMdcLimpos();
            final MockHttpSession session2 = (MockHttpSession) authInit2.getRequest().getSession(false);
            final String tamperedState = "state-adulterado-" + UUID.randomUUID();
            mockMvc.perform(get(ApiPaths.OAUTH2_GOOGLE_CALLBACK)
                    .session(session2)
                    .param("code", secretCode)
                    .param("state", tamperedState))
                    .andExpect(status().isFound())
                    .andExpect(header().string(HttpHeaders.LOCATION, "http://localhost:5173/login?error=true"));
            assertContextosEMdcLimpos();

            final List<ILoggingEvent> tamperedStateWarnings = appender.list.stream()
                    .filter(e -> e.getLevel() == Level.WARN)
                    .toList();
            assertThat(tamperedStateWarnings).hasSize(1);
            final ILoggingEvent tamperedStateEvent = tamperedStateWarnings.get(0);
            final String reqIdTamperedState = tamperedStateEvent.getMDCPropertyMap().get("requestId");
            assertThat(reqIdTamperedState).isNotBlank().hasSize(8);
            assertThat(tamperedStateEvent.getMDCPropertyMap()).containsEntry("tenantId", "anon");
            assertThat(tamperedStateEvent.getFormattedMessage())
                    .contains("motivo=oauth2_authorization_request_not_found")
                    .contains("excecao=OAuth2AuthenticationException")
                    .doesNotContain(secretCode)
                    .doesNotContain(tamperedState);
            assertThat(output.getAll())
                    .contains("[req:" + reqIdTamperedState + " tenant:anon]")
                    .doesNotContain(secretCode)
                    .doesNotContain(tamperedState);

            // 4. Callback sem parâmetros de autorização -> invalid_request
            appender.list.clear();
            mockMvc.perform(get(ApiPaths.OAUTH2_GOOGLE_CALLBACK))
                    .andExpect(status().isFound())
                    .andExpect(header().string(HttpHeaders.LOCATION, "http://localhost:5173/login?error=true"));
            assertContextosEMdcLimpos();

            final List<ILoggingEvent> invalidReqWarnings = appender.list.stream()
                    .filter(e -> e.getLevel() == Level.WARN)
                    .toList();
            assertThat(invalidReqWarnings).hasSize(1);
            final ILoggingEvent invalidReqEvent = invalidReqWarnings.get(0);
            final String reqIdInvalidReq = invalidReqEvent.getMDCPropertyMap().get("requestId");
            assertThat(reqIdInvalidReq).isNotBlank().hasSize(8);
            assertThat(invalidReqEvent.getMDCPropertyMap()).containsEntry("tenantId", "anon");
            assertThat(invalidReqEvent.getFormattedMessage())
                    .contains("motivo=oauth2_invalid_request")
                    .contains("excecao=OAuth2AuthenticationException");
            assertThat(output.getAll()).contains("[req:" + reqIdInvalidReq + " tenant:anon]");
        } finally {
            securityLogger.detachAppender(appender);
            appender.stop();
        }
    }

    @Test
    @ExtendWith(OutputCaptureExtension.class)
    @DisplayName("Acesso autenticado negado por AuthorizationFilter na camada de filtros deve retornar 403 e logar WARN correlacionado")
    void acessoNegadoPorAuthorizationFilterDeveLogarWarnCorrelacionado(final CapturedOutput output) throws Exception {
        final String tenant = "user-authz-403-" + UUID.randomUUID();
        final Logger securityLogger = (Logger) LoggerFactory.getLogger("com.guilhermepagio.aureus.backend.security");
        final ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        securityLogger.addAppender(appender);
        try {
            mockMvc.perform(get("/rota-inexistente").cookie(authCookie(tenant)))
                    .andExpect(status().isForbidden());
            assertContextosEMdcLimpos();

            final List<ILoggingEvent> warnings = appender.list.stream()
                    .filter(e -> e.getLevel() == Level.WARN)
                    .toList();
            assertThat(warnings).hasSize(1);
            final ILoggingEvent deniedEvent = warnings.get(0);
            final String reqId = deniedEvent.getMDCPropertyMap().get("requestId");
            assertThat(reqId).isNotBlank().hasSize(8);
            assertThat(deniedEvent.getMDCPropertyMap()).containsEntry("tenantId", tenant);
            assertThat(deniedEvent.getFormattedMessage())
                    .contains("status=403")
                    .contains("method=GET")
                    .contains("uri=/rota-inexistente")
                    .contains("resultado=acesso_negado")
                    .contains("motivo=acesso_negado_filtro");
            assertThat(output.getAll()).contains("[req:" + reqId + " tenant:" + tenant + "]");
        } finally {
            securityLogger.detachAppender(appender);
            appender.stop();
        }
    }

    private void assertContextosEMdcLimpos() {
        assertThat(TenantContext.getTenantId()).isNull();
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        assertThat(MDC.get("requestId")).isNull();
        assertThat(MDC.get("tenantId")).isNull();
    }

    private String extrairQueryParam(final String url, final String name) {
        if (url == null) {
            return "";
        }
        final String query = URI.create(url).getRawQuery();
        if (query == null) {
            return "";
        }
        for (final String pair : query.split("&")) {
            final int idx = pair.indexOf('=');
            if (idx > 0 && name.equals(pair.substring(0, idx))) {
                return java.net.URLDecoder.decode(pair.substring(idx + 1), java.nio.charset.StandardCharsets.UTF_8);
            }
        }
        return "";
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

