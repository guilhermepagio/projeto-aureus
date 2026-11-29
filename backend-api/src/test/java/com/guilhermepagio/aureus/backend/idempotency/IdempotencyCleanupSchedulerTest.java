package com.guilhermepagio.aureus.backend.idempotency;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.dao.DataAccessResourceFailureException;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;

class IdempotencyCleanupSchedulerTest {

    private IdempotencyService idempotencyService;
    private IdempotencyCleanupScheduler scheduler;
    private Logger logger;
    private ListAppender<ILoggingEvent> appender;

    @BeforeEach
    void setUp() {
        idempotencyService = mock(IdempotencyService.class);
        scheduler = new IdempotencyCleanupScheduler(idempotencyService);

        logger = (Logger) LoggerFactory.getLogger(IdempotencyCleanupScheduler.class);
        appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);
    }

    @AfterEach
    void tearDown() {
        if (logger != null && appender != null) {
            logger.detachAppender(appender);
            appender.stop();
        }
        MDC.clear();
    }

    @Test
    void deveExecutarLimpezaAoIniciarEPeriodicamenteComSucesso() {
        final List<String> capturedRequestIds = new ArrayList<>();
        final List<String> capturedTenants = new ArrayList<>();
        when(idempotencyService.limparExpirados()).thenAnswer(invocation -> {
            capturedRequestIds.add(MDC.get("requestId"));
            capturedTenants.add(MDC.get("tenantId"));
            return capturedRequestIds.size() == 1 ? 3 : 5;
        });

        scheduler.limparAoIniciar();
        scheduler.limparPeriodicamente();

        verify(idempotencyService, times(2)).limparExpirados();
        assertThat(capturedRequestIds).hasSize(2).allSatisfy(id -> assertThat(id).hasSize(8));
        assertThat(capturedTenants).containsExactly("system", "system");
        assertThat(MDC.get("requestId")).isNull();
        assertThat(MDC.get("tenantId")).isNull();
        assertThat(appender.list.stream().filter(e -> e.getLevel() == Level.WARN).toList()).isEmpty();
    }

    @Test
    void devePreservarERestaurarMdcAnteriorAposExecucaoEFalhaDoScheduler() {
        MDC.put("requestId", "prev-req");
        MDC.put("tenantId", "prev-tenant");
        when(idempotencyService.limparExpirados())
                .thenThrow(new DataAccessResourceFailureException("segredo-conexao-banco"));

        scheduler.limparAoIniciar();

        assertThat(MDC.get("requestId")).isEqualTo("prev-req");
        assertThat(MDC.get("tenantId")).isEqualTo("prev-tenant");
        final ILoggingEvent warn = appender.list.stream()
                .filter(e -> e.getLevel() == Level.WARN)
                .findFirst()
                .orElseThrow();
        assertThat(warn.getMDCPropertyMap().get("tenantId")).isEqualTo("system");
        assertThat(warn.getMDCPropertyMap().get("requestId")).hasSize(8).isNotEqualTo("prev-req");
    }

    @Test
    void deveCapturarExcecaoELogarWarnNaLimpezaInicialSemPropagarFalha() {
        when(idempotencyService.limparExpirados())
                .thenThrow(new DataAccessResourceFailureException("segredo-conexao-banco"));

        scheduler.limparAoIniciar();

        final List<ILoggingEvent> warns = appender.list.stream()
                .filter(e -> e.getLevel() == Level.WARN)
                .toList();
        assertThat(warns).hasSize(1);
        assertThat(warns.get(0).getThrowableProxy()).isNull();
        assertThat(warns.get(0).getFormattedMessage())
                .contains("Falha na limpeza inicial de chaves expiradas")
                .contains("excecao=DataAccessResourceFailureException")
                .doesNotContain("segredo-conexao-banco");
    }

    @Test
    void deveCapturarExcecaoELogarWarnNaLimpezaPeriodicaSemPropagarFalha() {
        when(idempotencyService.limparExpirados())
                .thenThrow(new IllegalStateException("erro-interno-sigiloso"));

        scheduler.limparPeriodicamente();

        final List<ILoggingEvent> warns = appender.list.stream()
                .filter(e -> e.getLevel() == Level.WARN)
                .toList();
        assertThat(warns).hasSize(1);
        assertThat(warns.get(0).getThrowableProxy()).isNull();
        assertThat(warns.get(0).getFormattedMessage())
                .contains("Falha na limpeza periódica de chaves de idempotência expiradas")
                .contains("excecao=IllegalStateException")
                .doesNotContain("erro-interno-sigiloso");
    }
}
