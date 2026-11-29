package com.guilhermepagio.aureus.backend.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.oauth2.core.user.OAuth2User;

import com.guilhermepagio.aureus.backend.controller.ApiPaths;
import com.guilhermepagio.aureus.backend.domain.Usuario;
import com.guilhermepagio.aureus.backend.repository.UsuarioRepository;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import jakarta.servlet.ServletException;

class OAuth2LoginSuccessHandlerTest {

    private static final String JWT_SECRET = "chave-oauth2-success-handler-test-com-32-bytes";

    private UsuarioRepository usuarioRepository;
    private JwtUtil jwtUtil;
    private Logger securityLogger;
    private ListAppender<ILoggingEvent> listAppender;

    @BeforeEach
    void setUp() {
        MDC.clear();
        usuarioRepository = mock(UsuarioRepository.class);
        jwtUtil = new JwtUtil(JWT_SECRET, 86_400_000L);
        securityLogger = (Logger) LoggerFactory.getLogger(OAuth2LoginSuccessHandler.class);
        listAppender = new ListAppender<>();
        listAppender.start();
        securityLogger.addAppender(listAppender);
    }

    @AfterEach
    void tearDown() {
        if (securityLogger != null && listAppender != null) {
            securityLogger.detachAppender(listAppender);
            listAppender.stop();
        }
        MDC.clear();
    }

    @Test
    @DisplayName("Deve normalizar trailing slashes da frontendUrl, emitir cookie e sanitizar log OAuth2 de sucesso")
    void deveNormalizarFrontendUrlESanitizarLogDeSucesso() throws IOException, ServletException {
        when(usuarioRepository.findByGoogleSubjectId("google-sub-1")).thenReturn(Optional.empty());
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(invocation -> {
            final Usuario saved = invocation.getArgument(0);
            saved.setId(77L);
            return saved;
        });

        final OAuth2LoginSuccessHandler handler = new OAuth2LoginSuccessHandler(
                usuarioRepository, jwtUtil, "  https://app.aureus.com///  ");
        final MockHttpServletRequest dirtyRequest = new MockHttpServletRequest(
                "GET\r\n= ",
                ApiPaths.OAUTH2_GOOGLE_CALLBACK + "\r\n=?code=secret-auth-code;jsessionid=xyz#frag");
        dirtyRequest.setSecure(true);
        final MockHttpServletResponse response = new MockHttpServletResponse();

        final OAuth2User principal = new DefaultOAuth2User(
                List.of(new SimpleGrantedAuthority("ROLE_USER")),
                Map.of(
                        "sub", "google-sub-1",
                        "email", "gui@aureus.dev",
                        "name", "Guilherme",
                        "picture", "https://example.com/foto.png"
                ),
                "sub");
        final Authentication authentication = new OAuth2AuthenticationToken(
                principal, principal.getAuthorities(), "google");

        MDC.put("tenantId", "anon");
        handler.onAuthenticationSuccess(dirtyRequest, response, authentication);
        assertThat(MDC.get("tenantId")).isEqualTo("anon");

        assertThat(response.getRedirectedUrl()).isEqualTo("https://app.aureus.com");
        final String setCookie = response.getHeader(HttpHeaders.SET_COOKIE);
        assertThat(setCookie)
                .contains("AUREUS_SESSION=")
                .contains("HttpOnly")
                .contains("SameSite=Lax")
                .contains("; Secure");

        final List<ILoggingEvent> infos = listAppender.list.stream()
                .filter(e -> e.getLevel() == Level.INFO)
                .toList();
        assertThat(infos).hasSize(1);
        assertThat(infos.get(0).getMDCPropertyMap()).containsEntry("tenantId", "77");
        assertThat(infos.get(0).getFormattedMessage())
                .contains("method=GET ")
                .contains("uri=" + ApiPaths.OAUTH2_GOOGLE_CALLBACK + " ")
                .contains("resultado=sucesso")
                .contains("usuarioId=77")
                .doesNotContain("\r")
                .doesNotContain("\n")
                .doesNotContain("secret-auth-code")
                .doesNotContain("jsessionid")
                .doesNotContain("#frag");
    }

    @Test
    @DisplayName("Deve aplicar fallback localhost quando frontendUrl for nula, vazia ou apenas barras")
    void deveUsarFallbackLocalhostQuandoFrontendUrlForInvalida() throws IOException, ServletException {
        when(usuarioRepository.findByGoogleSubjectId("google-sub-2")).thenReturn(Optional.empty());
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(invocation -> {
            final Usuario saved = invocation.getArgument(0);
            saved.setId(88L);
            return saved;
        });

        final Authentication auth = oauthAuth("google-sub-2");
        final MockHttpServletRequest request = new MockHttpServletRequest("GET", ApiPaths.OAUTH2_GOOGLE_CALLBACK);

        final OAuth2LoginSuccessHandler handlerSoBarras = new OAuth2LoginSuccessHandler(usuarioRepository, jwtUtil, " /// ");
        final MockHttpServletResponse responseBarras = new MockHttpServletResponse();
        handlerSoBarras.onAuthenticationSuccess(request, responseBarras, auth);
        assertThat(responseBarras.getRedirectedUrl()).isEqualTo("http://localhost:5173");

        final OAuth2LoginSuccessHandler handlerNulo = new OAuth2LoginSuccessHandler(usuarioRepository, jwtUtil, null);
        final MockHttpServletResponse responseNulo = new MockHttpServletResponse();
        handlerNulo.onAuthenticationSuccess(request, responseNulo, auth);
        assertThat(responseNulo.getRedirectedUrl()).isEqualTo("http://localhost:5173");
    }

    @Test
    @DisplayName("Deve ignorar callback quando request/response forem nulos ou response já committed sem persistir usuário")
    void deveGuardarRequestResponseNulosEResponseCommitted() throws IOException, ServletException {
        final OAuth2LoginSuccessHandler handler = new OAuth2LoginSuccessHandler(
                usuarioRepository, jwtUtil, "https://app.aureus.com");
        final Authentication auth = oauthAuth("google-sub-3");

        handler.onAuthenticationSuccess(null, new MockHttpServletResponse(), auth);
        handler.onAuthenticationSuccess(new MockHttpServletRequest("GET", ApiPaths.OAUTH2_GOOGLE_CALLBACK), null, auth);

        final MockHttpServletResponse committedResponse = new MockHttpServletResponse();
        committedResponse.setCommitted(true);
        handler.onAuthenticationSuccess(
                new MockHttpServletRequest("GET", ApiPaths.OAUTH2_GOOGLE_CALLBACK), committedResponse, auth);

        verify(usuarioRepository, never()).save(any());
        assertThat(committedResponse.getHeader(HttpHeaders.SET_COOKIE)).isNull();
        assertThat(committedResponse.getRedirectedUrl()).isNull();

        final List<ILoggingEvent> warnings = listAppender.list.stream()
                .filter(e -> e.getLevel() == Level.WARN)
                .toList();
        assertThat(warnings).hasSize(3);
        assertThat(warnings.get(0).getFormattedMessage()).contains("status=skipped_invalid_context");
        assertThat(warnings.get(1).getFormattedMessage()).contains("status=skipped_invalid_context");
        assertThat(warnings.get(2).getFormattedMessage()).contains("status=skipped_committed");
    }

    private Authentication oauthAuth(final String sub) {
        final OAuth2User principal = new DefaultOAuth2User(
                List.of(new SimpleGrantedAuthority("ROLE_USER")),
                Map.of("sub", sub, "email", "u@aureus.dev", "name", "Teste", "picture", "https://example.com/p.png"),
                "sub");
        return new OAuth2AuthenticationToken(principal, principal.getAuthorities(), "google");
    }
}
