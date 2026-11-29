package com.guilhermepagio.aureus.backend.service;

import java.util.Map;
import java.util.Objects;

import org.slf4j.Logger;
import org.slf4j.MDC;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.guilhermepagio.aureus.backend.security.SecurityLogSupport;

import lombok.extern.slf4j.Slf4j;

/**
 * Executa ações operacionais somente após o commit da transação Spring ativa, com fallback imediato fora de sincronização.
 */
@Slf4j
public final class TransactionAfterCommitExecutor {

    private static final ThreadLocal<Boolean> IN_AFTER_COMMIT = ThreadLocal.withInitial(() -> Boolean.FALSE);

    private TransactionAfterCommitExecutor() {
    }

    public static void executeAfterCommit(final Runnable action) {
        Objects.requireNonNull(action, "action não pode ser nulo");
        if (TransactionSynchronizationManager.isSynchronizationActive()
                && !Boolean.TRUE.equals(IN_AFTER_COMMIT.get())) {
            final Map<String, String> mdcSnapshot = MDC.getCopyOfContextMap();
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    final Map<String, String> previousMdc = MDC.getCopyOfContextMap();
                    final boolean wasInAfterCommit = Boolean.TRUE.equals(IN_AFTER_COMMIT.get());
                    IN_AFTER_COMMIT.set(Boolean.TRUE);
                    applyMdcContext(mdcSnapshot);
                    try {
                        executeSafely(action);
                    } finally {
                        if (wasInAfterCommit) {
                            IN_AFTER_COMMIT.set(Boolean.TRUE);
                        } else {
                            IN_AFTER_COMMIT.remove();
                        }
                        applyMdcContext(previousMdc);
                    }
                }
            });
        } else {
            executeSafely(action);
        }
    }

    public static void logCadastroAfterCommit(
            final Logger serviceLogger,
            final String entidade,
            final String operacao,
            final Long id) {
        Objects.requireNonNull(serviceLogger, "serviceLogger não pode ser nulo");
        executeAfterCommit(() -> serviceLogger.info(
                "Operação de cadastro concluída: entidade={} operacao={} id={}",
                entidade, operacao, id));
    }

    public static void logFinanceiraAfterCommit(
            final Logger serviceLogger,
            final String entidade,
            final String operacao,
            final Long id,
            final Long contaId,
            final Long categoriaId) {
        Objects.requireNonNull(serviceLogger, "serviceLogger não pode ser nulo");
        executeAfterCommit(() -> serviceLogger.info(
                "Operação financeira concluída: entidade={} operacao={} id={} contaId={} categoriaId={}",
                entidade, operacao, id, contaId, categoriaId));
    }

    public static void logFinanceiraExclusaoAfterCommit(
            final Logger serviceLogger,
            final String entidade,
            final Long id) {
        Objects.requireNonNull(serviceLogger, "serviceLogger não pode ser nulo");
        executeAfterCommit(() -> serviceLogger.info(
                "Operação financeira concluída: entidade={} operacao=EXCLUIR id={}",
                entidade, id));
    }

    private static void executeSafely(final Runnable action) {
        try {
            action.run();
        } catch (final RuntimeException ex) {
            log.error("Falha ao executar ação pós-commit: excecao={}",
                    SecurityLogSupport.resolveExceptionType(ex), ex);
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
