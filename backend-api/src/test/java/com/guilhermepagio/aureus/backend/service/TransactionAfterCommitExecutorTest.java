package com.guilhermepagio.aureus.backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;

class TransactionAfterCommitExecutorTest {

    private Logger serviceLogger;
    private ListAppender<ILoggingEvent> listAppender;

    @BeforeEach
    void setUp() {
        MDC.clear();
        clearTransactionSynchronization();
        serviceLogger = (Logger) LoggerFactory.getLogger(TransactionAfterCommitExecutor.class);
        listAppender = new ListAppender<>();
        listAppender.start();
        serviceLogger.addAppender(listAppender);
    }

    @AfterEach
    void tearDown() {
        if (serviceLogger != null && listAppender != null) {
            serviceLogger.detachAppender(listAppender);
            listAppender.stop();
        }
        clearTransactionSynchronization();
        MDC.clear();
    }

    @Test
    @DisplayName("Deve executar imediatamente quando sincronização transacional estiver inativa")
    void deveExecutarImediatamenteQuandoSincronizacaoInativa() {
        assertThat(TransactionSynchronizationManager.isSynchronizationActive()).isFalse();
        final AtomicBoolean executed = new AtomicBoolean(false);

        TransactionAfterCommitExecutor.executeAfterCommit(() -> executed.set(true));

        assertThat(executed).isTrue();
    }

    @Test
    @DisplayName("Não deve executar em beforeCommit ou beforeCompletion, mantendo ordem em afterCommit")
    void naoDeveExecutarEmBeforeCommitOuBeforeCompletionEManterOrdem() {
        TransactionSynchronizationManager.initSynchronization();
        final List<String> order = new ArrayList<>();

        TransactionAfterCommitExecutor.executeAfterCommit(() -> order.add("acao-1"));
        TransactionAfterCommitExecutor.executeAfterCommit(() -> order.add("acao-2"));
        TransactionAfterCommitExecutor.executeAfterCommit(() -> order.add("acao-3"));

        assertThat(TransactionSynchronizationManager.getSynchronizations()).hasSize(3);

        TransactionSynchronizationManager.getSynchronizations().forEach(sync -> sync.beforeCommit(false));
        TransactionSynchronizationManager.getSynchronizations().forEach(TransactionSynchronization::beforeCompletion);
        assertThat(order).isEmpty();

        TransactionSynchronizationManager.getSynchronizations().forEach(TransactionSynchronization::afterCommit);
        assertThat(order).containsExactly("acao-1", "acao-2", "acao-3");
    }

    @Test
    @DisplayName("Deve preservar snapshot do MDC capturado no registro e restaurar MDC anterior após afterCommit")
    void devePreservarSnapshotDoMdcERestaurarAnteriorAposAfterCommit() {
        TransactionSynchronizationManager.initSynchronization();
        MDC.put("requestId", "req-tx01");
        MDC.put("tenantId", "tenant-42");

        final AtomicReference<String> mdcReqId = new AtomicReference<>();
        final AtomicReference<String> mdcTenantId = new AtomicReference<>();
        final AtomicReference<String> mdcExtra = new AtomicReference<>();

        TransactionAfterCommitExecutor.executeAfterCommit(() -> {
            mdcReqId.set(MDC.get("requestId"));
            mdcTenantId.set(MDC.get("tenantId"));
            mdcExtra.set(MDC.get("extra"));
        });

        // Mutar MDC antes do commit não deve contaminar o callback pós-commit
        MDC.put("requestId", "req-mutado");
        MDC.put("tenantId", "outro-tenant");
        MDC.put("extra", "valor-extra");

        TransactionSynchronizationManager.getSynchronizations().forEach(TransactionSynchronization::afterCommit);

        assertThat(mdcReqId.get()).isEqualTo("req-tx01");
        assertThat(mdcTenantId.get()).isEqualTo("tenant-42");
        assertThat(mdcExtra.get()).isNull();

        assertThat(MDC.get("requestId")).isEqualTo("req-mutado");
        assertThat(MDC.get("tenantId")).isEqualTo("outro-tenant");
        assertThat(MDC.get("extra")).isEqualTo("valor-extra");

        // Também deve restaurar MDC vazio se anterior ao afterCommit era nulo
        MDC.clear();
        TransactionSynchronizationManager.getSynchronizations().forEach(TransactionSynchronization::afterCommit);
        assertThat(MDC.getCopyOfContextMap()).isNullOrEmpty();
    }

    @Test
    @DisplayName("Deve isolar RuntimeException em callback pós-commit permitindo execução de callbacks irmãos")
    void deveIsolarRuntimeExceptionMantendoCallbacksIrmaos() {
        TransactionSynchronizationManager.initSynchronization();
        MDC.put("requestId", "req-iso");
        MDC.put("tenantId", "tenant-iso");

        final AtomicBoolean secondExecuted = new AtomicBoolean(false);
        TransactionAfterCommitExecutor.executeAfterCommit(() -> {
            throw new IllegalStateException("falha simulada no callback");
        });
        TransactionAfterCommitExecutor.executeAfterCommit(() -> secondExecuted.set(true));

        MDC.clear();
        TransactionSynchronizationManager.getSynchronizations().forEach(TransactionSynchronization::afterCommit);

        assertThat(secondExecuted).isTrue();
        assertThat(MDC.getCopyOfContextMap()).isNullOrEmpty();
        assertThat(listAppender.list)
                .anyMatch(e -> e.getLevel() == Level.ERROR
                        && e.getFormattedMessage().contains("excecao=IllegalStateException")
                        && "req-iso".equals(e.getMDCPropertyMap().get("requestId"))
                        && "tenant-iso".equals(e.getMDCPropertyMap().get("tenantId")));
    }

    @Test
    @DisplayName("Não deve executar ação em rollback quando sincronização for concluída sem afterCommit")
    void naoDeveExecutarAcaoEmRollback() {
        TransactionSynchronizationManager.initSynchronization();
        final AtomicBoolean executed = new AtomicBoolean(false);

        TransactionAfterCommitExecutor.executeAfterCommit(() -> executed.set(true));

        assertThat(executed).isFalse();
        TransactionSynchronizationManager.getSynchronizations()
                .forEach(sync -> sync.afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK));
        TransactionSynchronizationManager.clearSynchronization();

        assertThat(executed).isFalse();
    }

    @Test
    @DisplayName("Deve isolar RuntimeException sem sincronização ativa, executar callback aninhado em afterCommit e resolver exceção anônima")
    void deveIsolarRuntimeExceptionSemSincronizacaoEExecutarAninhado() {
        MDC.put("requestId", "req-fallback");
        MDC.put("tenantId", "tenant-fallback");

        // 1. Sem sincronização ativa: RuntimeException anônima não deve vazar e deve logar tipo resolvido
        final RuntimeException anonymousEx = new IllegalStateException("falha-fallback") {};
        TransactionAfterCommitExecutor.executeAfterCommit(() -> {
            throw anonymousEx;
        });

        assertThat(listAppender.list)
                .anyMatch(e -> e.getLevel() == Level.ERROR
                        && e.getFormattedMessage().contains("excecao=IllegalStateException")
                        && "req-fallback".equals(e.getMDCPropertyMap().get("requestId"))
                        && "tenant-fallback".equals(e.getMDCPropertyMap().get("tenantId")));

        // 2. Chamada aninhada a executeAfterCommit dentro de afterCommit ativo deve executar imediatamente sem ser descartada
        listAppender.list.clear();
        TransactionSynchronizationManager.initSynchronization();
        final AtomicInteger nestedCounter = new AtomicInteger(0);
        TransactionAfterCommitExecutor.executeAfterCommit(() -> {
            nestedCounter.incrementAndGet();
            TransactionAfterCommitExecutor.executeAfterCommit(nestedCounter::incrementAndGet);
        });

        TransactionSynchronizationManager.getSynchronizations().forEach(TransactionSynchronization::afterCommit);
        assertThat(nestedCounter.get()).isEqualTo(2);
    }

    @Test
    @DisplayName("Deve rejeitar ação nula com NullPointerException")
    void deveRejeitarAcaoNula() {
        assertThatThrownBy(() -> TransactionAfterCommitExecutor.executeAfterCommit(null))
                .isInstanceOf(NullPointerException.class);
    }

    private void clearTransactionSynchronization() {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }
}
