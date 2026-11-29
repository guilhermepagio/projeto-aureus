package com.guilhermepagio.aureus.backend.security;

import org.springframework.http.ResponseCookie;

import jakarta.servlet.http.HttpServletRequest;

/**
 * Helper centralizado para emissão e expiração do cookie HttpOnly de sessão.
 */
public final class SessionCookieSupport {

    public static final String SESSION_COOKIE_NAME = "AUREUS_SESSION";

    private SessionCookieSupport() {
    }

    public static ResponseCookie createSessionCookie(
            final HttpServletRequest request,
            final String token,
            final long expirationMillis) {
        final long maxAgeSeconds = Math.max(0L, expirationMillis / 1000L);
        return buildBaseCookie(request, token, maxAgeSeconds);
    }

    public static ResponseCookie clearSessionCookie(final HttpServletRequest request) {
        return buildBaseCookie(request, "", 0L);
    }

    private static ResponseCookie buildBaseCookie(
            final HttpServletRequest request,
            final String value,
            final long maxAgeSeconds) {
        return ResponseCookie.from(SESSION_COOKIE_NAME, value)
                .httpOnly(true)
                .secure(request != null && request.isSecure())
                .sameSite("Lax")
                .path("/")
                .maxAge(maxAgeSeconds)
                .build();
    }
}
