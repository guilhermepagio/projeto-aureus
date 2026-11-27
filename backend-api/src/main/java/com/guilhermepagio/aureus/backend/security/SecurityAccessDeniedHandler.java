package com.guilhermepagio.aureus.backend.security;

import java.io.IOException;
import java.util.Objects;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.access.AccessDeniedHandlerImpl;
import org.springframework.security.web.csrf.CsrfException;
import org.springframework.security.web.csrf.InvalidCsrfTokenException;
import org.springframework.security.web.csrf.MissingCsrfTokenException;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;

/**
 * Registra eventos WARN estruturados para rejeições CSRF e negações de acesso na camada de filtros antes de delegar o 403.
 */
@Slf4j
public class SecurityAccessDeniedHandler implements AccessDeniedHandler {

    private final AccessDeniedHandler delegate;

    public SecurityAccessDeniedHandler() {
        this(new AccessDeniedHandlerImpl());
    }

    SecurityAccessDeniedHandler(final AccessDeniedHandler delegate) {
        this.delegate = Objects.requireNonNull(delegate, "delegate não pode ser nulo");
    }

    @Override
    public void handle(
            final HttpServletRequest request,
            final HttpServletResponse response,
            final AccessDeniedException accessDeniedException) throws IOException, ServletException {
        final String method = SecurityLogSupport.resolveMethod(request);
        final String uri = SecurityLogSupport.resolveUri(request);
        final String excecao = SecurityLogSupport.resolveExceptionType(accessDeniedException);
        final String motivo = resolveMotivo(accessDeniedException);
        final String logPrefix = (accessDeniedException instanceof CsrfException)
                ? "Rejeição CSRF na camada de filtros"
                : "Acesso negado na camada de filtros";

        if (request == null || response == null) {
            log.warn(
                    "{} ignorada: status=skipped_invalid_context method={} uri={} resultado=acesso_negado motivo={} excecao={}",
                    logPrefix, method, uri, motivo, excecao);
            return;
        }
        if (response.isCommitted()) {
            log.warn(
                    "{} ignorada: status=skipped_committed method={} uri={} resultado=acesso_negado motivo={} excecao={}",
                    logPrefix, method, uri, motivo, excecao);
            return;
        }

        try {
            delegate.handle(request, response, accessDeniedException);
        } catch (final IOException | ServletException | RuntimeException ex) {
            log.warn(
                    "{} com falha ao enviar resposta: status=erro_envio method={} uri={} resultado=acesso_negado motivo={} excecao={} excecaoResposta={}",
                    logPrefix, method, uri, motivo, excecao, SecurityLogSupport.resolveExceptionType(ex));
            throw ex;
        }
        log.warn(
                "{}: status=403 method={} uri={} resultado=acesso_negado motivo={} excecao={}",
                logPrefix, method, uri, motivo, excecao);
    }

    private String resolveMotivo(final AccessDeniedException accessDeniedException) {
        if (accessDeniedException instanceof MissingCsrfTokenException) {
            return "csrf_token_ausente";
        }
        if (accessDeniedException instanceof InvalidCsrfTokenException) {
            return "csrf_token_invalido";
        }
        if (accessDeniedException instanceof CsrfException) {
            return "csrf_rejeitado";
        }
        return "acesso_negado_filtro";
    }
}
