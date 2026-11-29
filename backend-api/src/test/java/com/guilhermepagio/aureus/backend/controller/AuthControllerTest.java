package com.guilhermepagio.aureus.backend.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.guilhermepagio.aureus.backend.domain.Usuario;
import com.guilhermepagio.aureus.backend.exception.GlobalExceptionHandler;
import com.guilhermepagio.aureus.backend.repository.UsuarioRepository;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;

@ExtendWith(MockitoExtension.class)
public class AuthControllerTest {

    private MockMvc mockMvc;
    private Logger authLogger;
    private Level previousLevel;
    private ListAppender<ILoggingEvent> listAppender;

    @Mock
    private UsuarioRepository usuarioRepository;

    @InjectMocks
    private AuthController authController;

    @BeforeEach
    void setup() {
        mockMvc = MockMvcBuilders.standaloneSetup(authController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        authLogger = (Logger) LoggerFactory.getLogger(AuthController.class);
        previousLevel = authLogger.getLevel();
        authLogger.setLevel(Level.DEBUG);

        listAppender = new ListAppender<>();
        listAppender.start();
        authLogger.addAppender(listAppender);
    }

    @AfterEach
    void tearDown() {
        if (authLogger != null && listAppender != null) {
            authLogger.detachAppender(listAppender);
            listAppender.stop();
            authLogger.setLevel(previousLevel);
        }
    }

    @Test
    void deveRetornar401ELogEstruturadoV1QuandoMeForChamadoSemAutenticacao() throws Exception {
        mockMvc.perform(get(ApiPaths.V1_AUTH_ME))
                .andExpect(status().isUnauthorized());

        assertThat(listAppender.list)
                .anyMatch(event -> event.getLevel() == Level.DEBUG
                        && event.getFormattedMessage().contains("method=GET")
                        && event.getFormattedMessage().contains("uri=" + ApiPaths.V1_AUTH_ME)
                        && event.getFormattedMessage().contains("resultado=nao_autenticado")
                        && event.getFormattedMessage().contains("motivo=sessao_ausente_ou_invalida"));
    }

    @Test
    void deveRetornar401QuandoPrincipalForAnonymousUser() {
        final Authentication anonymous = new UsernamePasswordAuthenticationToken(
                "anonymousUser", null, List.of(new SimpleGrantedAuthority("ROLE_ANONYMOUS")));

        final ResponseEntity<?> response = authController.me(anonymous);

        assertThat(response.getStatusCode().value()).isEqualTo(401);
        assertThat(listAppender.list)
                .anyMatch(event -> event.getLevel() == Level.DEBUG
                        && event.getFormattedMessage().contains("uri=" + ApiPaths.V1_AUTH_ME));
    }

    @Test
    void deveRetornarPerfilDoUsuarioAutenticadoEmV1AuthMe() throws Exception {
        final Usuario usuario = Usuario.builder()
                .id(42L)
                .googleSubjectId("sub-42")
                .email("usuario@aureus.test")
                .nome("Usuário Teste")
                .fotoPerfil("https://cdn.example/avatar.png")
                .build();
        when(usuarioRepository.findById(42L)).thenReturn(Optional.of(usuario));

        final Authentication auth = new UsernamePasswordAuthenticationToken(
                "42", null, List.of(new SimpleGrantedAuthority("ROLE_USER")));

        mockMvc.perform(get(ApiPaths.V1_AUTH_ME).principal(auth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.subjectId").value("42"))
                .andExpect(jsonPath("$.fotoPerfil").value("https://cdn.example/avatar.png"));

        verify(usuarioRepository).findById(42L);
    }

    @Test
    void deveRetornar200ComFotoPerfilNulaQuandoUsuarioExistirSemFotoEmV1AuthMe() throws Exception {
        final Usuario usuario = Usuario.builder()
                .id(43L)
                .googleSubjectId("sub-43")
                .email("sem-foto@aureus.test")
                .nome("Usuário Sem Foto")
                .fotoPerfil(null)
                .build();
        when(usuarioRepository.findById(43L)).thenReturn(Optional.of(usuario));

        final Authentication auth = new UsernamePasswordAuthenticationToken(
                "43", null, List.of(new SimpleGrantedAuthority("ROLE_USER")));

        mockMvc.perform(get(ApiPaths.V1_AUTH_ME).principal(auth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.subjectId").value("43"))
                .andExpect(jsonPath("$.fotoPerfil").value(nullValue()));
    }

    @Test
    void deveRetornar401ELimparCookieQuandoPrincipalNaoForNumericoEmV1AuthMe() throws Exception {
        final Authentication auth = new UsernamePasswordAuthenticationToken(
                "subject-nao-numerico", null, List.of(new SimpleGrantedAuthority("ROLE_USER")));

        mockMvc.perform(get(ApiPaths.V1_AUTH_ME).secure(false).principal(auth))
                .andExpect(status().isUnauthorized())
                .andExpect(header().exists(HttpHeaders.SET_COOKIE))
                .andExpect(header().string(HttpHeaders.SET_COOKIE, allOf(
                        containsString("AUREUS_SESSION=;"),
                        containsString("Max-Age=0"),
                        containsString("Path=/"),
                        containsString("HttpOnly"),
                        containsString("SameSite=Lax"),
                        not(containsString("; Secure"))
                )));

        mockMvc.perform(get(ApiPaths.V1_AUTH_ME).secure(true).principal(auth))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("; Secure")));

        for (final String subjectAtipico : List.of("+42", "0042", "0", "-1")) {
            final Authentication authAtipica = new UsernamePasswordAuthenticationToken(
                    subjectAtipico, null, List.of(new SimpleGrantedAuthority("ROLE_USER")));
            mockMvc.perform(get(ApiPaths.V1_AUTH_ME).secure(false).principal(authAtipica))
                    .andExpect(status().isUnauthorized())
                    .andExpect(header().exists(HttpHeaders.SET_COOKIE))
                    .andExpect(header().string(HttpHeaders.SET_COOKIE, allOf(
                            containsString("AUREUS_SESSION=;"),
                            containsString("Max-Age=0"),
                            containsString("Path=/"),
                            containsString("HttpOnly"),
                            containsString("SameSite=Lax")
                    )));
        }

        verify(usuarioRepository, never()).findById(any());
        assertThat(listAppender.list)
                .anyMatch(event -> event.getLevel() == Level.WARN
                        && event.getFormattedMessage().contains("method=GET")
                        && event.getFormattedMessage().contains("uri=" + ApiPaths.V1_AUTH_ME)
                        && event.getFormattedMessage().contains("resultado=nao_autenticado")
                        && event.getFormattedMessage().contains("motivo=subject_invalido")
                        && !event.getFormattedMessage().contains("subject-nao-numerico")
                        && !event.getFormattedMessage().contains("+42")
                        && !event.getFormattedMessage().contains("0042"));
    }

    @Test
    void deveRetornar401ELimparCookieQuandoUsuarioNaoExistirEmV1AuthMe() throws Exception {
        when(usuarioRepository.findById(9999L)).thenReturn(Optional.empty());

        final Authentication auth = new UsernamePasswordAuthenticationToken(
                "9999", null, List.of(new SimpleGrantedAuthority("ROLE_USER")));

        mockMvc.perform(get(ApiPaths.V1_AUTH_ME).secure(false).principal(auth))
                .andExpect(status().isUnauthorized())
                .andExpect(header().exists(HttpHeaders.SET_COOKIE))
                .andExpect(header().string(HttpHeaders.SET_COOKIE, allOf(
                        containsString("AUREUS_SESSION=;"),
                        containsString("Max-Age=0"),
                        containsString("Path=/"),
                        containsString("HttpOnly"),
                        containsString("SameSite=Lax"),
                        not(containsString("; Secure"))
                )));

        mockMvc.perform(get(ApiPaths.V1_AUTH_ME).secure(true).principal(auth))
                .andExpect(status().isUnauthorized())
                .andExpect(header().exists(HttpHeaders.SET_COOKIE))
                .andExpect(header().string(HttpHeaders.SET_COOKIE, allOf(
                        containsString("AUREUS_SESSION=;"),
                        containsString("Max-Age=0"),
                        containsString("Path=/"),
                        containsString("HttpOnly"),
                        containsString("SameSite=Lax"),
                        containsString("; Secure")
                )));

        assertThat(listAppender.list)
                .anyMatch(event -> event.getLevel() == Level.WARN
                        && event.getFormattedMessage().contains("method=GET")
                        && event.getFormattedMessage().contains("uri=" + ApiPaths.V1_AUTH_ME)
                        && event.getFormattedMessage().contains("resultado=nao_autenticado")
                        && event.getFormattedMessage().contains("motivo=usuario_nao_encontrado")
                        && event.getFormattedMessage().contains("usuarioId=9999"));
    }

    @Test
    void deveExpirarCookieAureusSessionELogarUriV1NoLogoutHttp() throws Exception {
        mockMvc.perform(post(ApiPaths.V1_AUTH_LOGOUT).secure(false))
                .andExpect(status().isNoContent())
                .andExpect(header().exists(HttpHeaders.SET_COOKIE))
                .andExpect(header().string(HttpHeaders.SET_COOKIE, allOf(
                        containsString("AUREUS_SESSION=;"),
                        containsString("Max-Age=0"),
                        containsString("Path=/"),
                        containsString("HttpOnly"),
                        containsString("SameSite=Lax"),
                        not(containsString("; Secure"))
                )));

        assertThat(listAppender.list)
                .anyMatch(event -> event.getLevel() == Level.INFO
                        && event.getFormattedMessage().contains("method=POST")
                        && event.getFormattedMessage().contains("uri=" + ApiPaths.V1_AUTH_LOGOUT)
                        && event.getFormattedMessage().contains("resultado=sucesso"));
    }

    @Test
    void deveExpirarCookieAureusSessionComSecureNoLogoutHttps() throws Exception {
        mockMvc.perform(post(ApiPaths.V1_AUTH_LOGOUT).secure(true))
                .andExpect(status().isNoContent())
                .andExpect(header().string(HttpHeaders.SET_COOKIE, allOf(
                        containsString("AUREUS_SESSION=;"),
                        containsString("Max-Age=0"),
                        containsString("Path=/"),
                        containsString("HttpOnly"),
                        containsString("SameSite=Lax"),
                        containsString("; Secure")
                )));
    }

    @Test
    void deveUsarFallbackV1NoLogQuandoRequestForNulaNoLogout() {
        final ResponseEntity<Void> response = authController.logout(null);

        assertThat(response.getStatusCode().value()).isEqualTo(204);
        assertThat(response.getHeaders().getFirst(HttpHeaders.SET_COOKIE))
                .contains("AUREUS_SESSION=;")
                .contains("Max-Age=0")
                .contains("HttpOnly")
                .contains("SameSite=Lax");
        assertThat(listAppender.list)
                .anyMatch(event -> event.getLevel() == Level.INFO
                        && event.getFormattedMessage().contains("method=POST")
                        && event.getFormattedMessage().contains("uri=" + ApiPaths.V1_AUTH_LOGOUT)
                        && event.getFormattedMessage().contains("resultado=sucesso"));
    }

    @Test
    void deveRetornar404ParaRotasLegadasDeAuthForaDeV1() throws Exception {
        final MockMvc routingMockMvc = MockMvcBuilders.standaloneSetup(authController).build();

        routingMockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isNotFound());

        routingMockMvc.perform(post("/api/auth/logout"))
                .andExpect(status().isNotFound());
    }

    @Test
    void deveSanitizarMethodEUriNosLogsQuandoRequisicaoContiverCrlfOuQuery() {
        final MockHttpServletRequest dirtyMeReq = new MockHttpServletRequest(
                "GET\r\n= ",
                ApiPaths.V1_AUTH_ME + "\r\n=?token=segredo-jwt;jsessionid=abc#frag");
        authController.me(null, dirtyMeReq);

        final Authentication invalidSubjAuth = new UsernamePasswordAuthenticationToken(
                "sub-invalido", null, List.of(new SimpleGrantedAuthority("ROLE_USER")));
        authController.me(invalidSubjAuth, dirtyMeReq);

        when(usuarioRepository.findById(42L)).thenReturn(Optional.empty());
        final Authentication missingUserAuth = new UsernamePasswordAuthenticationToken(
                "42", null, List.of(new SimpleGrantedAuthority("ROLE_USER")));
        authController.me(missingUserAuth, dirtyMeReq);

        final MockHttpServletRequest dirtyLogoutReq = new MockHttpServletRequest(
                "POST\r\n= ",
                ApiPaths.V1_AUTH_LOGOUT + "\r\n=?csrf=segredo-csrf#frag");
        authController.logout(dirtyLogoutReq);

        assertThat(listAppender.list)
                .anyMatch(e -> e.getLevel() == Level.DEBUG
                        && e.getFormattedMessage().contains("method=GET ")
                        && e.getFormattedMessage().contains("uri=" + ApiPaths.V1_AUTH_ME + " ")
                        && e.getFormattedMessage().contains("resultado=nao_autenticado"))
                .anyMatch(e -> e.getLevel() == Level.WARN
                        && e.getFormattedMessage().contains("method=GET ")
                        && e.getFormattedMessage().contains("uri=" + ApiPaths.V1_AUTH_ME + " ")
                        && e.getFormattedMessage().contains("motivo=subject_invalido"))
                .anyMatch(e -> e.getLevel() == Level.WARN
                        && e.getFormattedMessage().contains("method=GET ")
                        && e.getFormattedMessage().contains("uri=" + ApiPaths.V1_AUTH_ME + " ")
                        && e.getFormattedMessage().contains("motivo=usuario_nao_encontrado"))
                .anyMatch(e -> e.getLevel() == Level.INFO
                        && e.getFormattedMessage().contains("method=POST ")
                        && e.getFormattedMessage().contains("uri=" + ApiPaths.V1_AUTH_LOGOUT + " ")
                        && e.getFormattedMessage().contains("resultado=sucesso"));

        for (final ILoggingEvent event : listAppender.list) {
            assertThat(event.getFormattedMessage())
                    .doesNotContain("\r")
                    .doesNotContain("\n")
                    .doesNotContain("segredo-jwt")
                    .doesNotContain("segredo-csrf")
                    .doesNotContain("jsessionid")
                    .doesNotContain("#frag");
        }
    }
}
