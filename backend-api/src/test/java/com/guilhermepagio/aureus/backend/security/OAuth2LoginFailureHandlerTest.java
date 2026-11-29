package com.guilhermepagio.aureus.backend.security;

import java.io.IOException;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.InternalAuthenticationServiceException;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2ErrorCodes;
import org.springframework.security.web.RedirectStrategy;

import com.guilhermepagio.aureus.backend.controller.ApiPaths;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import jakarta.servlet.ServletException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;

class OAuth2LoginFailureHandlerTest {

    private Logger securityLogger;
    private ListAppender<ILoggingEvent> listAppender;

    @BeforeEach
    void setUp() {
        MDC.clear();
        securityLogger = (Logger) LoggerFactory.getLogger("com.guilhermepagio.aureus.backend.security");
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
    @DisplayName("Deve redirecionar para a URL do frontend configurada com parâmetro error=true")
    void deveRedirecionarParaFrontendConfigurado() throws IOException, ServletException {
        final OAuth2LoginFailureHandler handler = new OAuth2LoginFailureHandler("https://app.aureus.com");
        final MockHttpServletRequest request = new MockHttpServletRequest();
        final MockHttpServletResponse response = new MockHttpServletResponse();

        handler.onAuthenticationFailure(request, response, new BadCredentialsException("Falha na autenticação"));

        assertThat(response.getRedirectedUrl()).isEqualTo("https://app.aureus.com/login?error=true");
    }

    @Test
    @DisplayName("Deve remover barra no final da URL configurada antes de adicionar /login?error=true")
    void deveNormalizarBarraFinal() throws IOException, ServletException {
        final OAuth2LoginFailureHandler handler = new OAuth2LoginFailureHandler("http://localhost:5173/");
        final MockHttpServletRequest request = new MockHttpServletRequest();
        final MockHttpServletResponse response = new MockHttpServletResponse();

        handler.onAuthenticationFailure(request, response, new BadCredentialsException("Falha"));

        assertThat(response.getRedirectedUrl()).isEqualTo("http://localhost:5173/login?error=true");
    }

    @Test
    @DisplayName("Deve usar fallback seguro quando frontendUrl for nulo ou em branco")
    void deveUsarFallbackQuandoNuloOuEmBranco() throws IOException, ServletException {
        final OAuth2LoginFailureHandler handlerNulo = new OAuth2LoginFailureHandler(null);
        final MockHttpServletRequest request = new MockHttpServletRequest();
        final MockHttpServletResponse response = new MockHttpServletResponse();

        handlerNulo.onAuthenticationFailure(request, response, new BadCredentialsException("Falha"));

        assertThat(response.getRedirectedUrl()).isEqualTo("http://localhost:5173/login?error=true");

        final OAuth2LoginFailureHandler handlerBranco = new OAuth2LoginFailureHandler("   ");
        final MockHttpServletResponse responseBranco = new MockHttpServletResponse();

        handlerBranco.onAuthenticationFailure(request, responseBranco, new BadCredentialsException("Falha"));

        assertThat(responseBranco.getRedirectedUrl()).isEqualTo("http://localhost:5173/login?error=true");
    }

    @Test
    @DisplayName("Deve registrar log WARN estruturado para códigos OAuth2 da allowlist (inclusive invalid_token_response e causa encapsulada) sem vazar segredos")
    void deveLogarWarnEstruturadoParaCodigoOAuth2PermitidoSemVazarSegredos() throws IOException, ServletException {
        MDC.put("requestId", "req-oauth1");
        MDC.put("tenantId", "anon");

        final OAuth2LoginFailureHandler handler = new OAuth2LoginFailureHandler("https://app.aureus.com");
        final MockHttpServletRequest request = new MockHttpServletRequest("GET", "/login/oauth2/code/google");
        request.setQueryString("error=access_denied&code=secret-auth-code&state=secret-state-token");
        final MockHttpServletResponse response = new MockHttpServletResponse();

        final OAuth2AuthenticationException exception = new OAuth2AuthenticationException(
                new OAuth2Error(OAuth2ErrorCodes.ACCESS_DENIED, "raw-description-secret-auth-code", null),
                "raw-message-secret-state-token");

        handler.onAuthenticationFailure(request, response, exception);

        assertThat(response.getRedirectedUrl()).isEqualTo("https://app.aureus.com/login?error=true");

        final MockHttpServletResponse responseTokenError = new MockHttpServletResponse();
        handler.onAuthenticationFailure(
                new MockHttpServletRequest("GET", "   "),
                responseTokenError,
                new OAuth2AuthenticationException(new OAuth2Error("invalid_token_response", "secret-token-resp", null)));

        final MockHttpServletResponse responseWrapped = new MockHttpServletResponse();
        handler.onAuthenticationFailure(
                new MockHttpServletRequest("GET", ApiPaths.OAUTH2_GOOGLE_CALLBACK),
                responseWrapped,
                new InternalAuthenticationServiceException(
                        "wrapper-secret",
                        new OAuth2AuthenticationException(new OAuth2Error(OAuth2ErrorCodes.ACCESS_DENIED))));

        final List<ILoggingEvent> warnings = listAppender.list.stream()
                .filter(e -> e.getLevel() == Level.WARN)
                .toList();
        assertThat(warnings).hasSize(3);

        final ILoggingEvent event = warnings.get(0);
        assertThat(event.getMDCPropertyMap()).containsEntry("requestId", "req-oauth1").containsEntry("tenantId", "anon");
        assertThat(event.getFormattedMessage())
                .contains("status=302")
                .contains("method=GET")
                .contains("uri=/login/oauth2/code/google")
                .contains("resultado=falha_autenticacao")
                .contains("motivo=oauth2_access_denied")
                .contains("excecao=OAuth2AuthenticationException")
                .doesNotContain("secret-auth-code")
                .doesNotContain("secret-state-token")
                .doesNotContain("raw-description")
                .doesNotContain("raw-message");

        assertThat(warnings.get(1).getFormattedMessage())
                .contains("status=302")
                .contains("uri=" + ApiPaths.OAUTH2_GOOGLE_CALLBACK)
                .contains("motivo=oauth2_invalid_token_response")
                .doesNotContain("secret-token-resp");

        assertThat(warnings.get(2).getFormattedMessage())
                .contains("status=302")
                .contains("motivo=oauth2_access_denied")
                .contains("excecao=InternalAuthenticationServiceException")
                .doesNotContain("wrapper-secret");
    }

    @Test
    @DisplayName("Deve sanitizar URI, usar fallback falha_autenticacao_oauth2 e guardar request nulo ou response committed sem redirecionar")
    void deveSanitizarUriEUsarFallbackParaCodigoDesconhecidoOuExcecaoNaoOAuth2() throws IOException, ServletException {
        final OAuth2LoginFailureHandler handler = new OAuth2LoginFailureHandler("https://app.aureus.com");

        final MockHttpServletRequest reqMaliciosa = new MockHttpServletRequest(
                "GET", "/login/oauth2/code/google\r\n?error=evil&code=secreto&state=st");
        reqMaliciosa.setQueryString("error=evil_payload&code=secreto&state=st");
        final MockHttpServletResponse res1 = new MockHttpServletResponse();

        final OAuth2AuthenticationException erroArbitrario = new OAuth2AuthenticationException(
                new OAuth2Error("evil_arbitrary\r\ninjection", "desc", null),
                "mensagem bruta secreta");
        handler.onAuthenticationFailure(reqMaliciosa, res1, erroArbitrario);

        final MockHttpServletRequest reqGenerica = new MockHttpServletRequest("GET", "/login/oauth2/code/google");
        final MockHttpServletResponse res2 = new MockHttpServletResponse();
        handler.onAuthenticationFailure(reqGenerica, res2, new BadCredentialsException("segredo bruto"));

        handler.onAuthenticationFailure(null, new MockHttpServletResponse(), new BadCredentialsException("null-req"));

        final MockHttpServletResponse committedResponse = new MockHttpServletResponse();
        committedResponse.setCommitted(true);
        handler.onAuthenticationFailure(reqGenerica, committedResponse, new BadCredentialsException("committed"));
        assertThat(committedResponse.getRedirectedUrl()).isNull();

        final List<ILoggingEvent> warnings = listAppender.list.stream()
                .filter(e -> e.getLevel() == Level.WARN)
                .toList();
        assertThat(warnings).hasSize(4);

        assertThat(warnings.get(0).getFormattedMessage())
                .contains("status=302")
                .contains("uri=/login/oauth2/code/google")
                .contains("resultado=falha_autenticacao")
                .contains("motivo=falha_autenticacao_oauth2")
                .contains("excecao=OAuth2AuthenticationException")
                .doesNotContain("\r")
                .doesNotContain("\n")
                .doesNotContain("evil")
                .doesNotContain("secreto")
                .doesNotContain("mensagem bruta secreta");

        assertThat(warnings.get(1).getFormattedMessage())
                .contains("status=302")
                .contains("resultado=falha_autenticacao")
                .contains("motivo=falha_autenticacao_oauth2")
                .contains("excecao=BadCredentialsException")
                .doesNotContain("segredo bruto");

        assertThat(warnings.get(2).getFormattedMessage())
                .contains("status=skipped_invalid_context")
                .contains("uri=" + ApiPaths.OAUTH2_GOOGLE_CALLBACK)
                .doesNotContain("status=302");

        assertThat(warnings.get(3).getFormattedMessage())
                .contains("status=skipped_committed")
                .contains("uri=" + ApiPaths.OAUTH2_GOOGLE_CALLBACK)
                .doesNotContain("status=302");
    }

    @Test
    @DisplayName("Deve normalizar espaços com barras, usar fallback para valor só com barras, guardar response nulo e respeitar limite de profundidade de causa")
    void deveTratarNormalizacaoDeUrlResponseNuloProfundidadeECatchRedirect() throws IOException, ServletException {
        final MockHttpServletRequest request = new MockHttpServletRequest("GET", ApiPaths.OAUTH2_GOOGLE_CALLBACK);

        final OAuth2LoginFailureHandler handlerComEspacos = new OAuth2LoginFailureHandler("  https://app.aureus.com///  ");
        final MockHttpServletResponse responseEspacos = new MockHttpServletResponse();
        handlerComEspacos.onAuthenticationFailure(request, responseEspacos, new BadCredentialsException("Falha"));
        assertThat(responseEspacos.getRedirectedUrl()).isEqualTo("https://app.aureus.com/login?error=true");

        final OAuth2LoginFailureHandler handlerSoBarras = new OAuth2LoginFailureHandler(" /// ");
        final MockHttpServletResponse responseSoBarras = new MockHttpServletResponse();
        handlerSoBarras.onAuthenticationFailure(request, responseSoBarras, new BadCredentialsException("Falha"));
        assertThat(responseSoBarras.getRedirectedUrl()).isEqualTo("http://localhost:5173/login?error=true");

        // response == null e cadeia de causa acima de MAX_CAUSE_DEPTH (8)
        Throwable profunda = new OAuth2AuthenticationException(new OAuth2Error(OAuth2ErrorCodes.ACCESS_DENIED));
        for (int i = 0; i < 8; i++) {
            profunda = new RuntimeException("nivel-" + i, profunda);
        }
        handlerComEspacos.onAuthenticationFailure(
                request,
                null,
                new InternalAuthenticationServiceException("topo", profunda));

        // Falha de IO ao enviar redirect ainda deve emitir WARN estruturado antes de propagar
        final RedirectStrategy failingRedirect = mock(RedirectStrategy.class);
        doThrow(new IOException("broken-pipe-secreto")).when(failingRedirect).sendRedirect(any(), any(), anyString());
        handlerComEspacos.setRedirectStrategy(failingRedirect);

        assertThatThrownBy(() -> handlerComEspacos.onAuthenticationFailure(
                request,
                new MockHttpServletResponse(),
                new OAuth2AuthenticationException(new OAuth2Error(OAuth2ErrorCodes.INVALID_REQUEST))))
                .isInstanceOf(IOException.class)
                .hasMessageContaining("broken-pipe-secreto");

        final List<ILoggingEvent> warnings = listAppender.list.stream()
                .filter(e -> e.getLevel() == Level.WARN)
                .toList();
        assertThat(warnings).hasSize(4);

        assertThat(warnings.get(2).getFormattedMessage())
                .contains("status=skipped_invalid_context")
                .contains("motivo=falha_autenticacao_oauth2")
                .contains("excecao=InternalAuthenticationServiceException");

        assertThat(warnings.get(3).getFormattedMessage())
                .contains("status=erro_envio")
                .contains("motivo=oauth2_invalid_request")
                .contains("excecao=OAuth2AuthenticationException")
                .contains("excecaoResposta=IOException")
                .doesNotContain("broken-pipe-secreto");
    }
}
