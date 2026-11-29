package com.guilhermepagio.aureus.backend.security;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseCookie;
import org.springframework.mock.web.MockHttpServletRequest;

class SessionCookieSupportTest {

    @Test
    @DisplayName("Deve emitir cookie de sessão HttpOnly, SameSite=Lax, path=/ e flag Secure conforme request")
    void deveEmitirCookieDeSessaoConsistente() {
        final MockHttpServletRequest secureRequest = new MockHttpServletRequest();
        secureRequest.setSecure(true);

        final ResponseCookie secureCookie = SessionCookieSupport.createSessionCookie(
                secureRequest, "jwt-token-123", 86_400_000L);
        assertThat(secureCookie.getName()).isEqualTo(SessionCookieSupport.SESSION_COOKIE_NAME);
        assertThat(secureCookie.getValue()).isEqualTo("jwt-token-123");
        assertThat(secureCookie.isHttpOnly()).isTrue();
        assertThat(secureCookie.isSecure()).isTrue();
        assertThat(secureCookie.getSameSite()).isEqualTo("Lax");
        assertThat(secureCookie.getPath()).isEqualTo("/");
        assertThat(secureCookie.getMaxAge().getSeconds()).isEqualTo(86_400L);

        final ResponseCookie insecureCookie = SessionCookieSupport.createSessionCookie(null, "jwt-2", -500L);
        assertThat(insecureCookie.isSecure()).isFalse();
        assertThat(insecureCookie.getMaxAge().getSeconds()).isZero();
    }

    @Test
    @DisplayName("Deve limpar cookie de sessão com valor vazio e maxAge zero")
    void deveLimparCookieDeSessao() {
        final MockHttpServletRequest insecureRequest = new MockHttpServletRequest();
        insecureRequest.setSecure(false);

        final ResponseCookie cleared = SessionCookieSupport.clearSessionCookie(insecureRequest);
        assertThat(cleared.getName()).isEqualTo(SessionCookieSupport.SESSION_COOKIE_NAME);
        assertThat(cleared.getValue()).isEmpty();
        assertThat(cleared.isHttpOnly()).isTrue();
        assertThat(cleared.isSecure()).isFalse();
        assertThat(cleared.getSameSite()).isEqualTo("Lax");
        assertThat(cleared.getPath()).isEqualTo("/");
        assertThat(cleared.getMaxAge().getSeconds()).isZero();
    }
}
