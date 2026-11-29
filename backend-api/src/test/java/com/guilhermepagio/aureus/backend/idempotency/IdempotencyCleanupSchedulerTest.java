package com.guilhermepagio.aureus.backend.idempotency;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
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
    }

    @Test
    void deveExecutarLimpezaAoIniciarEPeriodicamenteComSucesso() {
        when(idempotencyService.limparExpirados()).thenReturn(3, 5);

        scheduler.limparAoIniciar();
        scheduler.limparPeriodicamente();

        verify(idempotencyService, times(2)).limparExpirados();
        assertThat(appender.list.stream().filter(e -> e.getLevel() == Level.WARN).toList()).isEmpty();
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
