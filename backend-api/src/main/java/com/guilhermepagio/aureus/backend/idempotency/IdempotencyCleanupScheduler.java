package com.guilhermepagio.aureus.backend.idempotency;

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

    private final IdempotencyService idempotencyService;

    @EventListener(ApplicationReadyEvent.class)
    public void limparAoIniciar() {
        try {
            idempotencyService.limparExpirados();
        } catch (final RuntimeException ex) {
            log.warn("Falha na limpeza inicial de chaves expiradas: excecao={}",
                    SecurityLogSupport.resolveExceptionType(ex));
        }
    }

    @Scheduled(
            fixedDelayString = "${app.idempotency.cleanup-interval}",
            initialDelayString = "${app.idempotency.cleanup-interval}")
    public void limparPeriodicamente() {
        try {
            idempotencyService.limparExpirados();
        } catch (final RuntimeException ex) {
            log.warn("Falha na limpeza periódica de chaves de idempotência expiradas: excecao={}",
                    SecurityLogSupport.resolveExceptionType(ex));
        }
    }
}
