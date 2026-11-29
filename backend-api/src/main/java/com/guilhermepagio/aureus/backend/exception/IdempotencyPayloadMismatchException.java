package com.guilhermepagio.aureus.backend.exception;

/**
 * Exceção lançada quando uma Idempotency-Key válida já existente é reutilizada com payload divergente.
 */
public class IdempotencyPayloadMismatchException extends RuntimeException {

    public IdempotencyPayloadMismatchException(final String message) {
        super(message);
    }
}
