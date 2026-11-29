/**
 * @vitest-environment jsdom
 */
import { afterEach, describe, expect, it, vi } from 'vitest';
import { ApiError } from '../services/apiClient';
import {
  IDEMPOTENCY_KEY_HEADER,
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

  it('expõe o nome canônico do cabeçalho Idempotency-Key', () => {
    expect(IDEMPOTENCY_KEY_HEADER).toBe('Idempotency-Key');
  });

  it('usa crypto.randomUUID quando disponível', () => {
    const fixed = '12345678-1234-4123-8123-1234567890ab';
    vi.stubGlobal('crypto', {
      randomUUID: vi.fn(() => fixed),
    });

    expect(generateIdempotencyKey()).toBe(fixed);
  });

  it('faz fallback para crypto.getRandomValues incluindo bytes extremos 0x00 e 0xff quando randomUUID não está disponível', () => {
    const mockGetRandomValuesForByte = (fillValue: number) =>
      vi.fn((arr: Uint8Array) => {
        arr.fill(fillValue);
        return arr;
      });

    const getRandomValuesZero = mockGetRandomValuesForByte(0x00);
    vi.stubGlobal('crypto', { getRandomValues: getRandomValuesZero });
    expect(generateIdempotencyKey()).toBe('00000000-0000-4000-8000-000000000000');
    expect(getRandomValuesZero).toHaveBeenCalledTimes(1);

    const getRandomValuesMax = mockGetRandomValuesForByte(0xff);
    vi.stubGlobal('crypto', { getRandomValues: getRandomValuesMax });
    const maxKey = generateIdempotencyKey();
    expect(maxKey).toBe('ffffffff-ffff-4fff-bfff-ffffffffffff');
    expect(maxKey).toMatch(UUID_V4_REGEX);
  });

  it('faz fallback para Math.random quando crypto está ausente ou vazio ({})', () => {
    vi.stubGlobal('crypto', undefined);
    const randomZeroSpy = vi.spyOn(Math, 'random').mockReturnValue(0);
    expect(generateIdempotencyKey()).toBe('00000000-0000-4000-8000-000000000000');
    expect(randomZeroSpy).toHaveBeenCalledTimes(16);

    vi.restoreAllMocks();
    vi.stubGlobal('crypto', {});
    const randomMaxSpy = vi.spyOn(Math, 'random').mockReturnValue(0.999999);
    const keyFromEmptyCrypto = generateIdempotencyKey();
    expect(randomMaxSpy).toHaveBeenCalledTimes(16);
    expect(keyFromEmptyCrypto).toBe('ffffffff-ffff-4fff-bfff-ffffffffffff');
    expect(keyFromEmptyCrypto).toMatch(UUID_V4_REGEX);
  });

  it('identifica corretamente erros transportáveis e transitórios elegíveis a reuso de chave', () => {
    expect(isRetryableTransportError(new ApiError('Network down', 0))).toBe(true);
    expect(isRetryableTransportError(new ApiError('Timeout', 408))).toBe(true);
    expect(isRetryableTransportError(new ApiError('Conflict', 409))).toBe(true);
    expect(isRetryableTransportError(new ApiError('Bad Gateway', 502))).toBe(true);
    expect(isRetryableTransportError(new ApiError('Service Unavailable', 503))).toBe(true);
    expect(isRetryableTransportError(new ApiError('Gateway Timeout', 504))).toBe(true);
    expect(isRetryableTransportError(new TypeError('Failed to fetch'))).toBe(true);
    expect(isRetryableTransportError(Object.assign(new Error('Timeout'), { status: 408 }))).toBe(true);
    expect(isRetryableTransportError({ status: 0 })).toBe(true);
    expect(isRetryableTransportError({ status: 408 })).toBe(true);
    expect(isRetryableTransportError({ status: 409 })).toBe(true);
    expect(isRetryableTransportError({ status: 502 })).toBe(true);
    expect(isRetryableTransportError({ status: 503 })).toBe(true);
    expect(isRetryableTransportError({ status: 504 })).toBe(true);

    expect(isRetryableTransportError(new ApiError('Bad Request', 400))).toBe(false);
    expect(isRetryableTransportError(new ApiError('Unauthorized', 401))).toBe(false);
    expect(isRetryableTransportError(new ApiError('Forbidden', 403))).toBe(false);
    expect(isRetryableTransportError(new ApiError('Not Found', 404))).toBe(false);
    expect(isRetryableTransportError(new ApiError('Unprocessable', 422))).toBe(false);
    expect(isRetryableTransportError(new ApiError('Too Many Requests', 429))).toBe(false);
    expect(isRetryableTransportError(new ApiError('Internal Error', 500))).toBe(false);
    expect(isRetryableTransportError(Object.assign(new Error('Server'), { status: 500 }))).toBe(false);
    expect(isRetryableTransportError({ status: 500 })).toBe(false);
    expect(isRetryableTransportError({ status: '408' })).toBe(false);
    expect(isRetryableTransportError({ status: Number.NaN })).toBe(false);
    expect(isRetryableTransportError({ status: undefined })).toBe(false);
    expect(isRetryableTransportError(408)).toBe(false);
    expect(isRetryableTransportError('408')).toBe(false);
    expect(
      isRetryableTransportError(new DOMException('The operation was aborted', 'AbortError'))
    ).toBe(false);
    expect(isRetryableTransportError(new Error('Erro genérico'))).toBe(false);
    expect(isRetryableTransportError(null)).toBe(false);
    expect(isRetryableTransportError(undefined)).toBe(false);
  });
});
