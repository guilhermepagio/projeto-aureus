package com.guilhermepagio.aureus.backend.idempotency;

import java.util.UUID;

import org.slf4j.MDC;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.guilhermepagio.aureus.backend.security.SecurityLogSupport;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Executa a limpeza automática de chaves de idempotência expiradas após a subida e periodicamente.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class IdempotencyCleanupScheduler {

    private static final String MDC_REQUEST_ID = "requestId";
    private static final String MDC_TENANT_ID = "tenantId";
    private static final String SYSTEM_TENANT = "system";

    private final IdempotencyService idempotencyService;

    @EventListener(ApplicationReadyEvent.class)
    public void limparAoIniciar() {
        runWithMdc(() -> {
            try {
                idempotencyService.limparExpirados();
            } catch (final RuntimeException ex) {
                log.warn("Falha na limpeza inicial de chaves expiradas: excecao={}",
                        SecurityLogSupport.resolveExceptionType(ex));
            }
        });
    }

    @Scheduled(
            fixedDelayString = "${app.idempotency.cleanup-interval}",
            initialDelayString = "${app.idempotency.cleanup-interval}")
    public void limparPeriodicamente() {
        runWithMdc(() -> {
            try {
                idempotencyService.limparExpirados();
            } catch (final RuntimeException ex) {
                log.warn("Falha na limpeza periódica de chaves de idempotência expiradas: excecao={}",
                        SecurityLogSupport.resolveExceptionType(ex));
            }
        });
    }

    private void runWithMdc(final Runnable action) {
        final String previousRequestId = MDC.get(MDC_REQUEST_ID);
        final String previousTenantId = MDC.get(MDC_TENANT_ID);
        MDC.put(MDC_REQUEST_ID, UUID.randomUUID().toString().substring(0, 8));
        MDC.put(MDC_TENANT_ID, SYSTEM_TENANT);
        try {
            action.run();
        } finally {
            restoreOrRemoveMdc(MDC_REQUEST_ID, previousRequestId);
            restoreOrRemoveMdc(MDC_TENANT_ID, previousTenantId);
        }
    }

    private void restoreOrRemoveMdc(final String key, final String previousValue) {
        if (previousValue == null) {
            MDC.remove(key);
        } else {
            MDC.put(key, previousValue);
        }
    }
}
