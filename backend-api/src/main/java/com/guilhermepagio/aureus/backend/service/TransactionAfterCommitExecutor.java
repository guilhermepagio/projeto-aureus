package com.guilhermepagio.aureus.backend.service;

import java.util.Map;
import java.util.Objects;

import org.slf4j.MDC;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import lombok.extern.slf4j.Slf4j;

/**
 * Executa ações operacionais somente após o commit da transação Spring ativa, com fallback imediato fora de sincronização.
 */
@Slf4j
public final class TransactionAfterCommitExecutor {

    private TransactionAfterCommitExecutor() {
    }

    public static void executeAfterCommit(final Runnable action) {
        Objects.requireNonNull(action, "action não pode ser nulo");
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            final Map<String, String> mdcSnapshot = MDC.getCopyOfContextMap();
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    final Map<String, String> previousMdc = MDC.getCopyOfContextMap();
                    applyMdcContext(mdcSnapshot);
                    try {
                        action.run();
                    } catch (final RuntimeException ex) {
                        log.error("Falha ao executar ação pós-commit: excecao={}", ex.getClass().getSimpleName(), ex);
                    } finally {
                        applyMdcContext(previousMdc);
                    }
                }
            });
        } else {
            action.run();
        }
    }

    private static void applyMdcContext(final Map<String, String> contextMap) {
        if (contextMap == null || contextMap.isEmpty()) {
            MDC.clear();
        } else {
            MDC.setContextMap(contextMap);
        }
    }
}
