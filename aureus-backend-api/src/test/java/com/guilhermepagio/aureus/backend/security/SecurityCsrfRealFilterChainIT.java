package com.guilhermepagio.aureus.backend.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.test.web.support.WebTestUtils;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.TestConstructor;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.guilhermepagio.aureus.backend.AbstractIntegrationTest;
import com.guilhermepagio.aureus.backend.controller.ApiPaths;
import com.guilhermepagio.aureus.backend.domain.dto.ContaResponseDTO;
import com.guilhermepagio.aureus.backend.idempotency.IdempotencyKeySupport;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import jakarta.servlet.http.Cookie;

/**
 * Exercita a cadeia real de SecurityConfig com CookieCsrfTokenRepository sem interferência de .with(csrf()).
 */
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_CLASS)
@TestConstructor(autowireMode = TestConstructor.AutowireMode.ALL)
class SecurityCsrfRealFilterChainIT extends AbstractIntegrationTest {

    SecurityCsrfRealFilterChainIT(
            final MockMvc mockMvc,
            final JwtUtil jwtUtil,
            @Value("${jwt.secret}") final String jwtSecret) {
        super(mockMvc, jwtUtil, jwtSecret);
    }

    @Test
    @ExtendWith(OutputCaptureExtension.class)
    @DisplayName("Rejeição CSRF 403 anônima (ausente e inválida) na cadeia real deve logar WARN correlacionado com MDC tenant:anon")
    void rejeicaoCsrfAnonimaDeveLogarWarnComMdcELimparContextos(final CapturedOutput output) throws Exception {
        assertCookieCsrfRepositoryAtivoNaCadeiaReal();
        final Logger securityLogger = (Logger) LoggerFactory.getLogger("com.guilhermepagio.aureus.backend.security");
        final ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        securityLogger.addAppender(appender);
        try {
            // 1. CSRF ausente (sem cookie XSRF-TOKEN nem header)
            mockMvc.perform(post(ApiPaths.V1_CONTAS)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"descricao\":\"Anon Sem CSRF Secreto\"}"))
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
                    .contains("excecao=MissingCsrfTokenException")
                    .doesNotContain("Anon Sem CSRF Secreto");
            assertThat(output.getAll())
                    .contains("[req:" + reqIdMissing + " tenant:anon]")
                    .doesNotContain("Anon Sem CSRF Secreto");

            // 2. CSRF inválido real (cookie XSRF-TOKEN presente, header X-XSRF-TOKEN divergente)
            appender.list.clear();
            final String secretCookieXsrf = "xsrf-cookie-secret-" + UUID.randomUUID();
            final String secretHeaderXsrf = "xsrf-header-secret-" + UUID.randomUUID();
            mockMvc.perform(post(ApiPaths.V1_CONTAS)
                    .cookie(new Cookie("XSRF-TOKEN", secretCookieXsrf))
                    .header("X-XSRF-TOKEN", secretHeaderXsrf)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"descricao\":\"Anon CSRF Invalido Secreto\"}"))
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
                    .contains("excecao=InvalidCsrfTokenException")
                    .doesNotContain("Anon CSRF Invalido Secreto");
            assertThat(output.getAll())
                    .contains("[req:" + reqIdInvalid + " tenant:anon]")
                    .doesNotContain(secretCookieXsrf)
                    .doesNotContain(secretHeaderXsrf)
                    .doesNotContain("Anon CSRF Invalido Secreto");
        } finally {
            securityLogger.detachAppender(appender);
            appender.stop();
        }
    }

    @Test
    @ExtendWith(OutputCaptureExtension.class)
    @DisplayName("Rejeição CSRF 403 autenticada (ausente e inválida) na cadeia real em POST/PUT/DELETE deve logar WARN com tenantId real")
    void rejeicaoCsrfAutenticadaDeveLogarWarnComTenantRealNoMdc(final CapturedOutput output) throws Exception {
        assertCookieCsrfRepositoryAtivoNaCadeiaReal();
        final String tenant = "tenant-csrf-" + UUID.randomUUID();
        final Cookie sessionCookie = authCookie(tenant);
        final String sessionToken = sessionCookie.getValue();
        final String validXsrf = "xsrf-valid-" + UUID.randomUUID();

        Long contaId = null;
        final Logger securityLogger = (Logger) LoggerFactory.getLogger("com.guilhermepagio.aureus.backend.security");
        final ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        try {
            // Cria registro inicial via double-submit CSRF real para verificar ausência de mutação nas rejeições seguintes
            final MvcResult createdResult = mockMvc.perform(post(ApiPaths.V1_CONTAS)
                    .cookie(sessionCookie, new Cookie("XSRF-TOKEN", validXsrf))
                    .header("X-XSRF-TOKEN", validXsrf)
                    .header(IdempotencyKeySupport.IDEMPOTENCY_KEY_HEADER, UUID.randomUUID().toString())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"descricao\":\"Conta Original\",\"observacoes\":\"Obs Original\"}"))
                    .andExpect(status().isOk())
                    .andReturn();
            assertContextosEMdcLimpos();
            contaId = objectMapper.readValue(createdResult.getResponse().getContentAsString(), ContaResponseDTO.class).id();

            securityLogger.addAppender(appender);

            mockMvc.perform(post(ApiPaths.V1_CONTAS)
                    .cookie(sessionCookie)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"descricao\":\"Auth Sem CSRF Body\"}"))
                    .andExpect(status().isForbidden());
            assertContextosEMdcLimpos();

            mockMvc.perform(put(ApiPaths.V1_CONTAS + "/" + contaId)
                    .cookie(sessionCookie)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"descricao\":\"Auth Put Sem CSRF Body\"}"))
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
                    .content("{\"descricao\":\"Auth CSRF Invalido Body\"}"))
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
                        .doesNotContain(secretHeaderXsrf)
                        .doesNotContain("Auth Sem CSRF Body")
                        .doesNotContain("Auth Put Sem CSRF Body")
                        .doesNotContain("Auth CSRF Invalido Body");
                assertThat(output.getAll()).contains("[req:" + reqId + " tenant:" + tenant + "]");
            }
            assertThat(output.getAll())
                    .doesNotContain(sessionToken)
                    .doesNotContain(secretCookieXsrf)
                    .doesNotContain(secretHeaderXsrf)
                    .doesNotContain("Auth Sem CSRF Body")
                    .doesNotContain("Auth Put Sem CSRF Body")
                    .doesNotContain("Auth CSRF Invalido Body");

            // Garante ausência de mutação no banco após todas as rejeições CSRF 403
            mockMvc.perform(get(ApiPaths.V1_CONTAS)
                    .cookie(sessionCookie))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(1))
                    .andExpect(jsonPath("$[0].id").value(contaId))
                    .andExpect(jsonPath("$[0].descricao").value("Conta Original"))
                    .andExpect(jsonPath("$[0].observacoes").value("Obs Original"));
            assertContextosEMdcLimpos();
        } finally {
            securityLogger.detachAppender(appender);
            appender.stop();
            if (contaId != null) {
                mockMvc.perform(delete(ApiPaths.V1_CONTAS + "/" + contaId)
                        .cookie(sessionCookie, new Cookie("XSRF-TOKEN", validXsrf))
                        .header("X-XSRF-TOKEN", validXsrf))
                        .andExpect(status().isNoContent());
                assertContextosEMdcLimpos();
            }
        }
    }

    @Test
    @ExtendWith(OutputCaptureExtension.class)
    @DisplayName("Rejeição CSRF 403 com JWT expirado ou adulterado (POST/PUT/DELETE e token CSRF inválido) deve expirar cookie e correlacionar logs WARN")
    void rejeicaoCsrfComJwtInvalidoDeveCorrelacionarLogsComMesmoRequestId(final CapturedOutput output) throws Exception {
        assertCookieCsrfRepositoryAtivoNaCadeiaReal();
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

            // InvalidCsrfTokenException combinado com JWT expirado
            appender.list.clear();
            final String xsrfCookieSec = "xsrf-jwt-inv-cookie-" + UUID.randomUUID();
            final String xsrfHeaderSec = "xsrf-jwt-inv-header-" + UUID.randomUUID();
            mockMvc.perform(post(ApiPaths.V1_CONTAS)
                    .cookie(expiredCookie, new Cookie("XSRF-TOKEN", xsrfCookieSec))
                    .header("X-XSRF-TOKEN", xsrfHeaderSec)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"descricao\":\"Expirado CSRF Invalido\"}"))
                    .andExpect(status().isForbidden())
                    .andExpect(header().stringValues(HttpHeaders.SET_COOKIE, hasItem(cookieSessaoExpirado(false))));
            assertContextosEMdcLimpos();

            final List<ILoggingEvent> invalidCsrfWithExpiredJwt = appender.list.stream()
                    .filter(e -> e.getLevel() == Level.WARN)
                    .toList();
            assertThat(invalidCsrfWithExpiredJwt).hasSize(2);
            final String reqIdInvalidCsrfJwt = invalidCsrfWithExpiredJwt.get(0).getMDCPropertyMap().get("requestId");
            assertThat(invalidCsrfWithExpiredJwt.get(0).getFormattedMessage()).contains("motivo=token_expirado");
            assertThat(invalidCsrfWithExpiredJwt.get(1).getMDCPropertyMap())
                    .containsEntry("requestId", reqIdInvalidCsrfJwt)
                    .containsEntry("tenantId", "anon");
            assertThat(invalidCsrfWithExpiredJwt.get(1).getFormattedMessage())
                    .contains("motivo=csrf_token_invalido")
                    .contains("excecao=InvalidCsrfTokenException");

            // PUT e DELETE sem CSRF com JWT inválido
            for (final HttpMethod method : List.of(HttpMethod.PUT, HttpMethod.DELETE)) {
                appender.list.clear();
                mockMvc.perform(request(method, ApiPaths.V1_CONTAS + "/999")
                        .cookie(invalidCookie))
                        .andExpect(status().isForbidden())
                        .andExpect(header().stringValues(HttpHeaders.SET_COOKIE, hasItem(cookieSessaoExpirado(false))));
                assertContextosEMdcLimpos();

                final List<ILoggingEvent> methodWarnings = appender.list.stream()
                        .filter(e -> e.getLevel() == Level.WARN)
                        .toList();
                assertThat(methodWarnings).hasSize(2);
                final String reqIdMethod = methodWarnings.get(0).getMDCPropertyMap().get("requestId");
                assertThat(methodWarnings.get(0).getFormattedMessage()).contains("motivo=token_invalido");
                assertThat(methodWarnings.get(1).getMDCPropertyMap())
                        .containsEntry("requestId", reqIdMethod)
                        .containsEntry("tenantId", "anon");
                assertThat(methodWarnings.get(1).getFormattedMessage())
                        .contains("method=" + method.name())
                        .contains("motivo=csrf_token_ausente");
            }

            assertThat(output.getAll())
                    .contains("[req:" + reqIdExpired + " tenant:anon]")
                    .contains("[req:" + reqIdInvalid + " tenant:anon]")
                    .contains("[req:" + reqIdInvalidCsrfJwt + " tenant:anon]")
                    .doesNotContain(expiredCookie.getValue())
                    .doesNotContain(invalidCookie.getValue())
                    .doesNotContain(xsrfCookieSec)
                    .doesNotContain(xsrfHeaderSec);
        } finally {
            securityLogger.detachAppender(appender);
            appender.stop();
        }
    }

    private void assertCookieCsrfRepositoryAtivoNaCadeiaReal() {
        final MockHttpServletRequest probeRequest = new MockHttpServletRequest(
                mockMvc.getDispatcherServlet().getServletContext(), "POST", ApiPaths.V1_CONTAS);
        assertThat(WebTestUtils.getCsrfTokenRepository(probeRequest))
                .as("SecurityConfig deve configurar CookieCsrfTokenRepository na cadeia real")
                .isInstanceOf(CookieCsrfTokenRepository.class);
    }
}
