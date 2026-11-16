package com.guilhermepagio.aureus.backend.controller;

import java.util.Optional;

import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.guilhermepagio.aureus.backend.domain.Usuario;
import com.guilhermepagio.aureus.backend.domain.dto.UserProfileResponseDTO;
import com.guilhermepagio.aureus.backend.repository.UsuarioRepository;

import jakarta.servlet.http.HttpServletRequest;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@RestController
@RequestMapping(ApiPaths.V1_AUTH)
@RequiredArgsConstructor
@Slf4j
public class AuthController {

    private static final String SESSION_COOKIE_NAME = "AUREUS_SESSION";

    private final UsuarioRepository usuarioRepository;

    /**
     * Consulta o perfil mínimo do usuário autenticado a partir do contexto HTTP.
     */
    @GetMapping(ApiPaths.SUBPATH_ME)
    public ResponseEntity<UserProfileResponseDTO> me(final Authentication authentication, final HttpServletRequest request) {
        if (authentication == null || !authentication.isAuthenticated() || "anonymousUser".equals(authentication.getPrincipal())) {
            log.debug("Consulta de sessão não autenticada: method={} uri={} resultado=nao_autenticado motivo=sessao_ausente_ou_invalida",
                    resolveMethod(request, "GET"), resolveUri(request, ApiPaths.V1_AUTH_ME));
            return ResponseEntity.status(401).build();
        }

        final String subjectId = String.valueOf(authentication.getPrincipal());
        final String method = resolveMethod(request, "GET");
        final String uri = resolveUri(request, ApiPaths.V1_AUTH_ME);

        final Long userId = parseCanonicalPositiveUserId(subjectId);
        if (userId == null) {
            // Não registra subjectId bruto para evitar log injection ou vazamento de payload arbitrário do token.
            log.warn("Consulta de sessão com principal inválido: method={} uri={} resultado=nao_autenticado motivo=subject_invalido",
                    method, uri);
            return unauthorizedWithExpiredCookie(request);
        }

        final Optional<Usuario> usuarioOpt = usuarioRepository.findById(userId);
        if (usuarioOpt.isEmpty()) {
            log.warn("Consulta de sessão para usuário inexistente: method={} uri={} resultado=nao_autenticado motivo=usuario_nao_encontrado usuarioId={}",
                    method, uri, userId);
            return unauthorizedWithExpiredCookie(request);
        }

        final String fotoPerfil = usuarioOpt.get().getFotoPerfil();
        return ResponseEntity.ok(new UserProfileResponseDTO(Long.toString(userId), fotoPerfil));
    }

    /**
     * Sobrecarga sem HttpServletRequest para chamadores diretos em testes unitários.
     */
    public ResponseEntity<UserProfileResponseDTO> me(final Authentication authentication) {
        return me(authentication, null);
    }

    @PostMapping(ApiPaths.SUBPATH_LOGOUT)
    public ResponseEntity<Void> logout(final HttpServletRequest request) {
        final ResponseCookie cookie = buildExpiredSessionCookie(request);
        final String method = resolveMethod(request, "POST");
        final String uri = resolveUri(request, ApiPaths.V1_AUTH_LOGOUT);
        log.info("Sessão encerrada via logout: method={} uri={} resultado=sucesso", method, uri);

        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .build();
    }

    private Long parseCanonicalPositiveUserId(final String subjectId) {
        if (subjectId == null) {
            return null;
        }
        try {
            final long parsed = Long.parseLong(subjectId);
            if (parsed <= 0 || !subjectId.equals(Long.toString(parsed))) {
                return null;
            }
            return parsed;
        } catch (final NumberFormatException ex) {
            return null;
        }
    }

    private ResponseEntity<UserProfileResponseDTO> unauthorizedWithExpiredCookie(final HttpServletRequest request) {
        return ResponseEntity.status(401)
                .header(HttpHeaders.SET_COOKIE, buildExpiredSessionCookie(request).toString())
                .build();
    }

    private ResponseCookie buildExpiredSessionCookie(final HttpServletRequest request) {
        return ResponseCookie.from(SESSION_COOKIE_NAME, "")
                .httpOnly(true)
                .secure(request != null && request.isSecure())
                .path("/")
                .maxAge(0)
                .sameSite("Lax")
                .build();
    }

    private String resolveMethod(final HttpServletRequest request, final String fallback) {
        return request != null && request.getMethod() != null && !request.getMethod().isBlank()
                ? request.getMethod()
                : fallback;
    }

    private String resolveUri(final HttpServletRequest request, final String fallback) {
        return request != null && request.getRequestURI() != null && !request.getRequestURI().isBlank()
                ? request.getRequestURI()
                : fallback;
    }
}
