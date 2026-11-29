import { ApiError } from '../services/apiClient';

export const IDEMPOTENCY_KEY_HEADER = 'Idempotency-Key' as const;

export interface IdempotentMutationVariables<T> {
  data: T;
  idempotencyKey: string;
}

export function generateIdempotencyKey(): string {
  if (typeof globalThis.crypto?.randomUUID === 'function') {
    return globalThis.crypto.randomUUID();
  }
  const bytes = new Uint8Array(16);
  if (typeof globalThis.crypto?.getRandomValues === 'function') {
    globalThis.crypto.getRandomValues(bytes);
  } else {
    for (let i = 0; i < bytes.length; i++) {
      bytes[i] = Math.floor(Math.random() * 256);
    }
  }
  bytes[6] = (bytes[6] & 0x0f) | 0x40;
  bytes[8] = (bytes[8] & 0x3f) | 0x80;
  const hex = Array.from(bytes, (b) => b.toString(16).padStart(2, '0'));
  return `${hex.slice(0, 4).join('')}-${hex.slice(4, 6).join('')}-${hex.slice(6, 8).join('')}-${hex.slice(8, 10).join('')}-${hex.slice(10, 16).join('')}`;
}

const RETRYABLE_HTTP_STATUSES = new Set([0, 408, 409, 502, 503, 504]);

export function isRetryableTransportError(error: unknown): boolean {
  if (error instanceof ApiError) {
    return RETRYABLE_HTTP_STATUSES.has(error.status);
  }
  if (error instanceof TypeError) {
    return true;
  }
  if (typeof error === 'object' && error !== null && 'status' in error) {
    const status = (error as { status?: unknown }).status;
    return typeof status === 'number' && RETRYABLE_HTTP_STATUSES.has(status);
  }
  return false;
}
