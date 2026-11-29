/**
 * @vitest-environment jsdom
 */
import { afterEach, describe, expect, it, vi } from 'vitest';
import { ApiError } from '../services/apiClient';
import {
  generateIdempotencyKey,
  isRetryableTransportError,
} from './idempotencyKey';

const UUID_V4_REGEX =
  /^[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/i;

describe('idempotencyKey utils', () => {
  afterEach(() => {
    vi.unstubAllGlobals();
    vi.restoreAllMocks();
  });

  it('usa crypto.randomUUID quando disponível', () => {
    const fixed = '12345678-1234-4123-8123-1234567890ab';
    vi.stubGlobal('crypto', {
      randomUUID: vi.fn(() => fixed),
    });

    expect(generateIdempotencyKey()).toBe(fixed);
  });

  it('faz fallback para crypto.getRandomValues quando randomUUID não está disponível', () => {
    const getRandomValues = vi.fn((arr: Uint8Array) => {
      for (let i = 0; i < arr.length; i++) {
        arr[i] = i + 1;
      }
      return arr;
    });

    vi.stubGlobal('crypto', { getRandomValues });

    const key = generateIdempotencyKey();
    expect(getRandomValues).toHaveBeenCalledTimes(1);
    expect(key).toMatch(UUID_V4_REGEX);
  });

  it('faz fallback para Math.random quando crypto está ausente', () => {
    vi.stubGlobal('crypto', undefined);
    const randomSpy = vi.spyOn(Math, 'random').mockReturnValue(0.5);

    const key = generateIdempotencyKey();
    expect(randomSpy).toHaveBeenCalledTimes(16);
    expect(key).toMatch(UUID_V4_REGEX);
  });

  it('identifica corretamente erros transportáveis elegíveis a reuso de chave', () => {
    expect(isRetryableTransportError(new ApiError('Network down', 0))).toBe(true);
    expect(isRetryableTransportError(new ApiError('Timeout', 408))).toBe(true);
    expect(isRetryableTransportError(new TypeError('Failed to fetch'))).toBe(true);
    expect(isRetryableTransportError({ status: 0 })).toBe(true);
    expect(isRetryableTransportError({ status: 408 })).toBe(true);

    expect(isRetryableTransportError(new ApiError('Bad Request', 400))).toBe(false);
    expect(isRetryableTransportError(new ApiError('Unauthorized', 401))).toBe(false);
    expect(isRetryableTransportError(new ApiError('Forbidden', 403))).toBe(false);
    expect(isRetryableTransportError(new ApiError('Not Found', 404))).toBe(false);
    expect(isRetryableTransportError(new ApiError('Conflict', 409))).toBe(false);
    expect(isRetryableTransportError(new ApiError('Unprocessable', 422))).toBe(false);
    expect(isRetryableTransportError(new ApiError('Internal Error', 500))).toBe(false);
    expect(isRetryableTransportError({ status: 500 })).toBe(false);
    expect(isRetryableTransportError({ status: '408' })).toBe(false);
    expect(
      isRetryableTransportError(new DOMException('The operation was aborted', 'AbortError'))
    ).toBe(false);
    expect(isRetryableTransportError(new Error('Erro genérico'))).toBe(false);
    expect(isRetryableTransportError(null)).toBe(false);
    expect(isRetryableTransportError(undefined)).toBe(false);
  });
});
