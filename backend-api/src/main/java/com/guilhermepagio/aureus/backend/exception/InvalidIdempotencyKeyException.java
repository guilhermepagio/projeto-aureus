package com.guilhermepagio.aureus.backend.exception;

/**
 * Exceção lançada quando o cabeçalho Idempotency-Key é ausente, vazio ou não segue o padrão UUID 8-4-4-4-12.
 */
public class InvalidIdempotencyKeyException extends RuntimeException {

    public InvalidIdempotencyKeyException(final String message) {
        super(message);
    }
}
