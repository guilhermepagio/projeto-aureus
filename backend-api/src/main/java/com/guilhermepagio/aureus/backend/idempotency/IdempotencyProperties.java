package com.guilhermepagio.aureus.backend.idempotency;

import java.time.Duration;

import org.hibernate.validator.constraints.time.DurationMin;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.NotNull;

/**
 * Propriedades externalizadas da política de retenção e limpeza de Idempotency-Key.
 */
@ConfigurationProperties(prefix = "app.idempotency")
@Validated
public record IdempotencyProperties(
        @NotNull(message = "app.idempotency.ttl é obrigatório")
        @DurationMin(millis = 1, message = "app.idempotency.ttl deve ser maior que zero")
        Duration ttl,

        @NotNull(message = "app.idempotency.cleanup-interval é obrigatório")
        @DurationMin(millis = 1, message = "app.idempotency.cleanup-interval deve ser maior que zero")
        Duration cleanupInterval,

        @NotNull(message = "app.idempotency.in-progress-lease é obrigatório")
        @DurationMin(millis = 1, message = "app.idempotency.in-progress-lease deve ser maior que zero")
        Duration inProgressLease
) {
}
