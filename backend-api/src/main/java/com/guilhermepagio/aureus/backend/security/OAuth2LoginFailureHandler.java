package com.guilhermepagio.aureus.backend.security;

import java.io.IOException;
import java.util.Set;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2ErrorCodes;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationFailureHandler;
import org.springframework.stereotype.Component;

import com.guilhermepagio.aureus.backend.controller.ApiPaths;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;

@Component
@Slf4j
public class OAuth2LoginFailureHandler extends SimpleUrlAuthenticationFailureHandler {

    private static final String FALLBACK_MOTIVO = "falha_autenticacao_oauth2";
    private static final int MAX_CAUSE_DEPTH = 8;
    private static final Set<String> ALLOWED_OAUTH2_ERROR_CODES = Set.of(
            OAuth2ErrorCodes.INVALID_REQUEST,
            OAuth2ErrorCodes.UNAUTHORIZED_CLIENT,
            OAuth2ErrorCodes.ACCESS_DENIED,
            OAuth2ErrorCodes.UNSUPPORTED_RESPONSE_TYPE,
            OAuth2ErrorCodes.INVALID_SCOPE,
            OAuth2ErrorCodes.INSUFFICIENT_SCOPE,
            OAuth2ErrorCodes.INVALID_TOKEN,
            OAuth2ErrorCodes.SERVER_ERROR,
            OAuth2ErrorCodes.TEMPORARILY_UNAVAILABLE,
            OAuth2ErrorCodes.INVALID_CLIENT,
            OAuth2ErrorCodes.INVALID_GRANT,
            OAuth2ErrorCodes.UNSUPPORTED_GRANT_TYPE,
            OAuth2ErrorCodes.UNSUPPORTED_TOKEN_TYPE,
            OAuth2ErrorCodes.INVALID_REDIRECT_URI,
            OAuth2ErrorCodes.INVALID_DPOP_PROOF,
            "authorization_request_not_found",
            "client_registration_not_found",
            "invalid_state_parameter",
            "invalid_nonce_parameter",
            "invalid_id_token",
            "invalid_token_response",
            "invalid_user_info_response",
            "missing_user_info_uri",
            "missing_user_name_attribute",
            "missing_signature_verifier",
            "interaction_required",
            "login_required",
            "account_selection_required",
            "consent_required",
            "invalid_request_uri",
            "invalid_request_object",
            "request_not_supported",
            "request_uri_not_supported",
            "registration_not_supported"
    );

    private final String baseFrontendUrl;

    public OAuth2LoginFailureHandler(@Value("${app.frontend.url}") final String frontendUrl) {
        final String normalized = frontendUrl != null ? frontendUrl.trim().replaceAll("/+$", "") : "";
        this.baseFrontendUrl = normalized.isEmpty() ? "http://localhost:5173" : normalized;
    }

    @Override
    public void onAuthenticationFailure(
            final HttpServletRequest request,
            final HttpServletResponse response,
            final AuthenticationException exception) throws IOException, ServletException {
        final String method = SecurityLogSupport.resolveMethod(request, "GET");
        final String uri = SecurityLogSupport.resolveUri(request, ApiPaths.OAUTH2_GOOGLE_CALLBACK);
        final String motivo = resolveMotivo(exception);
        final String excecao = SecurityLogSupport.resolveExceptionType(exception);

        if (request == null || response == null) {
            log.warn(
                    "Falha na autenticação OAuth2 ignorada: status=skipped_invalid_context method={} uri={} resultado=falha_autenticacao motivo={} excecao={}",
                    method, uri, motivo, excecao);
            return;
        }
        if (response.isCommitted()) {
            log.warn(
                    "Falha na autenticação OAuth2 ignorada: status=skipped_committed method={} uri={} resultado=falha_autenticacao motivo={} excecao={}",
                    method, uri, motivo, excecao);
            return;
        }

        try {
            getRedirectStrategy().sendRedirect(request, response, baseFrontendUrl + "/login?error=true");
        } catch (final IOException | RuntimeException ex) {
            log.warn(
                    "Falha na autenticação OAuth2 com erro ao redirecionar: status=erro_envio method={} uri={} resultado=falha_autenticacao motivo={} excecao={} excecaoResposta={}",
                    method, uri, motivo, excecao, SecurityLogSupport.resolveExceptionType(ex));
            throw ex;
        }
        log.warn(
                "Falha na autenticação OAuth2: status=302 method={} uri={} resultado=falha_autenticacao motivo={} excecao={}",
                method, uri, motivo, excecao);
    }

    private String resolveMotivo(final AuthenticationException exception) {
        Throwable current = exception;
        for (int depth = 0; current != null && depth < MAX_CAUSE_DEPTH; depth++) {
            if (current instanceof OAuth2AuthenticationException oauthEx && oauthEx.getError() != null) {
                final String errorCode = oauthEx.getError().getErrorCode();
                if (errorCode != null && ALLOWED_OAUTH2_ERROR_CODES.contains(errorCode)) {
                    return "oauth2_" + errorCode;
                }
            }
            current = current.getCause();
        }
        return FALLBACK_MOTIVO;
    }
}
