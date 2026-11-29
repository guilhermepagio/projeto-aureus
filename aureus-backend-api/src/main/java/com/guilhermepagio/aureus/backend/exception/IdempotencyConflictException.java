package com.guilhermepagio.aureus.backend.exception;

/**
 * Exceção lançada quando uma requisição concorrente reutiliza uma Idempotency-Key ainda em processamento.
 */
public class IdempotencyConflictException extends RuntimeException {

    public IdempotencyConflictException(final String message) {
        super(message);
    }
}
