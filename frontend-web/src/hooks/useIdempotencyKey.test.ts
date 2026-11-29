/**
 * @vitest-environment jsdom
 */
import { describe, it, expect, vi, afterEach } from 'vitest';
import { act, renderHook } from '@testing-library/react';
import { ApiError } from '../services/apiClient';
import { useIdempotencyKey } from './useIdempotencyKey';

const UUID_REGEX = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;

describe('useIdempotencyKey', () => {
  afterEach(() => {
    vi.restoreAllMocks();
  });

  it('gera um UUID válido ao abrir o modal', () => {
    const { result } = renderHook(() => useIdempotencyKey(true));
    const key = result.current.getKey();

    expect(key).toMatch(UUID_REGEX);
  });

  it('gera um novo UUID quando o modal fecha e abre novamente', () => {
    const { result, rerender } = renderHook(
      ({ isOpen, scope }: { isOpen: boolean; scope?: number | null }) =>
        useIdempotencyKey(isOpen, scope),
      { initialProps: { isOpen: true, scope: null } }
    );

    const firstKey = result.current.getKey();
    expect(firstKey).toMatch(UUID_REGEX);

    rerender({ isOpen: false, scope: null });
    rerender({ isOpen: true, scope: null });

    const secondKey = result.current.getKey();
    expect(secondKey).toMatch(UUID_REGEX);
    expect(secondKey).not.toBe(firstKey);
  });

  it('gera um novo UUID ao editar qualquer campo', () => {
    const { result } = renderHook(() => useIdempotencyKey(true));
    const initialKey = result.current.getKey();

    act(() => {
      result.current.onFieldChange();
    });

    const editedKey = result.current.getKey();
    expect(editedKey).toMatch(UUID_REGEX);
    expect(editedKey).not.toBe(initialKey);
  });

  it('gera um novo UUID após sucesso (200)', () => {
    const { result } = renderHook(() => useIdempotencyKey(true));
    const keyBeforeSuccess = result.current.getKey();

    act(() => {
      result.current.handleSuccess();
    });

    const keyAfterSuccess = result.current.getKey();
    expect(keyAfterSuccess).toMatch(UUID_REGEX);
    expect(keyAfterSuccess).not.toBe(keyBeforeSuccess);
  });

  it.each([
    ['400 Bad Request', new ApiError('Dados inválidos', 400)],
    ['401 Unauthorized', new ApiError('Não autorizado', 401)],
    ['403 Forbidden', new ApiError('Acesso negado', 403)],
    ['404 Not Found', new ApiError('Não encontrado', 404)],
    ['409 Conflict', new ApiError('Em processamento', 409)],
    ['422 Unprocessable Content', new ApiError('Payload divergente', 422)],
    ['500 Internal Server Error', new ApiError('Erro interno', 500)],
    ['Generic Error', new Error('Erro HTTP genérico')],
  ])('gera um novo UUID após resposta de erro HTTP (%s)', (_label, error) => {
    const { result } = renderHook(() => useIdempotencyKey(true));
    const keyBeforeError = result.current.getKey();

    act(() => {
      result.current.handleError(error);
    });

    const keyAfterError = result.current.getKey();
    expect(keyAfterError).toMatch(UUID_REGEX);
    expect(keyAfterError).not.toBe(keyBeforeError);
  });

  it.each([
    ['ApiError status 0', new ApiError('Failed to fetch', 0)],
    ['ApiError status 408', new ApiError('Tempo limite da requisição excedido (15000ms)', 408)],
    ['TypeError de rede', new TypeError('Failed to fetch')],
  ])('reaproveita o mesmo UUID após erro de transporte ou timeout (%s) sem edição', (_label, error) => {
    const { result } = renderHook(() => useIdempotencyKey(true));
    const keyBeforeError = result.current.getKey();

    act(() => {
      result.current.handleError(error);
    });

    const keyAfterError = result.current.getKey();
    expect(keyAfterError).toBe(keyBeforeError);
  });

  it('gera novo UUID se usuário editar campo após erro de rede ou timeout', () => {
    const { result } = renderHook(() => useIdempotencyKey(true));
    const keyBeforeError = result.current.getKey();

    act(() => {
      result.current.handleError(new ApiError('Failed to fetch', 0));
    });
    expect(result.current.getKey()).toBe(keyBeforeError);

    act(() => {
      result.current.onFieldChange();
    });
    const keyAfterEdit = result.current.getKey();
    expect(keyAfterEdit).toMatch(UUID_REGEX);
    expect(keyAfterEdit).not.toBe(keyBeforeError);
  });

  it('gera UUID na transição inicial false -> true', () => {
    const { result, rerender } = renderHook(
      ({ isOpen }: { isOpen: boolean }) => useIdempotencyKey(isOpen),
      { initialProps: { isOpen: false } }
    );

    rerender({ isOpen: true });

    const openedKey = result.current.getKey();
    expect(openedKey).toMatch(UUID_REGEX);
  });

  it('rotaciona UUID quando scope muda com o modal aberto', () => {
    const { result, rerender } = renderHook(
      ({ isOpen, scope }: { isOpen: boolean; scope: number | null }) =>
        useIdempotencyKey(isOpen, scope),
      { initialProps: { isOpen: true, scope: null as number | null } }
    );

    const firstKey = result.current.getKey();
    rerender({ isOpen: true, scope: 15 });

    const scopedKey = result.current.getKey();
    expect(scopedKey).toMatch(UUID_REGEX);
    expect(scopedKey).not.toBe(firstKey);
  });

  it('limpa chave ao fechar (!isOpen) e ignora callbacks tardios após fechar e reabrir sem expectedKey ou com expectedKey antigo', () => {
    const fixedKeys = [
      '11111111-1111-4111-8111-111111111111',
      '22222222-2222-4222-8222-222222222222',
      '33333333-3333-4333-8333-333333333333',
      '44444444-4444-4444-8444-444444444444',
    ];
    let idx = 0;
    const randomUuidSpy = vi
      .spyOn(globalThis.crypto, 'randomUUID')
      .mockImplementation(() => fixedKeys[idx++] as `${string}-${string}-${string}-${string}-${string}`);

    const { result, rerender } = renderHook(
      ({ isOpen, scope }: { isOpen: boolean; scope?: number | null }) =>
        useIdempotencyKey(isOpen, scope),
      { initialProps: { isOpen: true, scope: null as number | null } }
    );

    // Sessão 1 recebe fixedKeys[0]
    const k1 = result.current.getKey();
    expect(k1).toBe(fixedKeys[0]);
    expect(randomUuidSpy).toHaveBeenCalledTimes(1);

    // Fecha modal (!isOpen) -> reseta keyRef; callback tardio enquanto fechado não gera nem retém chave
    rerender({ isOpen: false, scope: null });
    act(() => {
      result.current.handleSuccess();
      result.current.handleError(new ApiError('Erro interno', 500));
    });
    expect(randomUuidSpy).toHaveBeenCalledTimes(1);

    // Reabre modal -> Sessão 2 recebe fixedKeys[1]
    rerender({ isOpen: true, scope: null });
    expect(randomUuidSpy).toHaveBeenCalledTimes(2);

    // Callbacks tardios da Sessão 1 (sem expectedKey e com expectedKey=k1) não rotacionam a Sessão 2
    act(() => {
      result.current.handleSuccess();
      result.current.handleError(new ApiError('Erro interno', 500));
      result.current.handleSuccess(k1);
      result.current.handleError(new ApiError('Erro interno', 500), k1);
    });
    expect(randomUuidSpy).toHaveBeenCalledTimes(2);

    // Submissão na Sessão 2 ainda recebe fixedKeys[1], e callback tardio com expectedKey=k1 também é ignorado
    const k2 = result.current.getKey();
    expect(k2).toBe(fixedKeys[1]);
    act(() => {
      result.current.handleSuccess(k1);
      result.current.handleError(new ApiError('Erro interno', 500), k1);
    });
    expect(result.current.getKey()).toBe(k2);
    expect(randomUuidSpy).toHaveBeenCalledTimes(2);
  });
});
