/**
 * @vitest-environment jsdom
 */
import React from 'react';
import { describe, it, expect, vi, afterEach } from 'vitest';
import { act, renderHook } from '@testing-library/react';
import { ApiError } from '../services/apiClient';
import { useIdempotencyKey } from './useIdempotencyKey';

const UUID_REGEX = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;

function stubSequentialRandomUuid(fixedKeys: readonly string[]) {
  let idx = 0;
  return vi.spyOn(globalThis.crypto, 'randomUUID').mockImplementation(() => {
    if (idx >= fixedKeys.length) {
      throw new Error(`Chamada inesperada a crypto.randomUUID além das ${fixedKeys.length} chaves esperadas`);
    }
    return fixedKeys[idx++] as `${string}-${string}-${string}-${string}-${string}`;
  });
}

describe('useIdempotencyKey', () => {
  afterEach(() => {
    vi.restoreAllMocks();
  });

  it('gera um UUID válido ao abrir o modal e preserva o mesmo valor em getKey consecutivos e re-renders inalterados (inclusive StrictMode)', () => {
    const fixedKeys = ['11111111-1111-4111-8111-111111111111'];
    const randomUuidSpy = stubSequentialRandomUuid(fixedKeys);

    const { result, rerender } = renderHook(
      ({ isOpen, scope }: { isOpen: boolean; scope?: number | null }) =>
        useIdempotencyKey(isOpen, scope),
      { initialProps: { isOpen: true, scope: 10 as number | null } }
    );

    const k1 = result.current.getKey();
    const k2 = result.current.getKey();
    expect(k1).toMatch(UUID_REGEX);
    expect(k2).toBe(k1);
    expect(randomUuidSpy).toHaveBeenCalledTimes(1);

    rerender({ isOpen: true, scope: 10 });
    expect(result.current.getKey()).toBe(k1);
    expect(randomUuidSpy).toHaveBeenCalledTimes(1);

    vi.restoreAllMocks();
    const strictSpy = stubSequentialRandomUuid([
      '22222222-2222-4222-8222-222222222222',
      '33333333-3333-4333-8333-333333333333',
      '44444444-4444-4444-8444-444444444444',
    ]);
    const strictWrapper = ({ children }: { children: React.ReactNode }) =>
      React.createElement(React.StrictMode, null, children);
    const { result: strictResult } = renderHook(() => useIdempotencyKey(true, 10), {
      wrapper: strictWrapper,
    });
    const strictKey1 = strictResult.current.getKey();
    const callsAfterMount = strictSpy.mock.calls.length;
    const strictKey2 = strictResult.current.getKey();
    expect(strictKey1).toMatch(UUID_REGEX);
    expect(strictKey2).toBe(strictKey1);
    expect(strictSpy).toHaveBeenCalledTimes(callsAfterMount);

    // Em StrictMode após ciclos de efeito/cleanup, a sessão ativa continua apta a rotacionar pós-200
    act(() => {
      strictResult.current.handleSuccess(strictKey1);
    });
    const strictKeyAfterSuccess = strictResult.current.getKey();
    expect(strictKeyAfterSuccess).toMatch(UUID_REGEX);
    expect(strictKeyAfterSuccess).not.toBe(strictKey1);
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

  it('gera um novo UUID ao editar qualquer campo ou chamar rotateKey diretamente', () => {
    const { result } = renderHook(() => useIdempotencyKey(true));
    const initialKey = result.current.getKey();

    act(() => {
      result.current.onFieldChange();
    });

    const editedKey = result.current.getKey();
    expect(editedKey).toMatch(UUID_REGEX);
    expect(editedKey).not.toBe(initialKey);

    let rotatedDirectly = '';
    act(() => {
      rotatedDirectly = result.current.rotateKey();
    });
    expect(rotatedDirectly).toMatch(UUID_REGEX);
    expect(rotatedDirectly).not.toBe(editedKey);
    expect(result.current.getKey()).toBe(rotatedDirectly);
  });

  it('gera novo UUID após sucesso (200) com ou sem expectedKey e ignora chamada duplicada ou anterior a getKey', () => {
    const fixedKeys = [
      '11111111-1111-4111-8111-111111111111',
      '22222222-2222-4222-8222-222222222222',
      '33333333-3333-4333-8333-333333333333',
    ];
    const randomUuidSpy = stubSequentialRandomUuid(fixedKeys);
    const { result } = renderHook(() => useIdempotencyKey(true));

    // Callbacks disparados antes de qualquer getKey() na sessão devem ser ignorados
    act(() => {
      result.current.handleSuccess();
      result.current.handleError(new ApiError('Erro interno', 500));
    });
    expect(randomUuidSpy).toHaveBeenCalledTimes(1);

    const k1 = result.current.getKey();
    expect(k1).toBe(fixedKeys[0]);

    // handleSuccess com expectedKey=k1 rotaciona e uma segunda chamada idêntica com k1 é ignorada
    act(() => {
      result.current.handleSuccess(k1);
    });
    expect(randomUuidSpy).toHaveBeenCalledTimes(2);
    act(() => {
      result.current.handleSuccess(k1);
    });
    expect(randomUuidSpy).toHaveBeenCalledTimes(2);

    const k2 = result.current.getKey();
    expect(k2).toBe(fixedKeys[1]);

    // handleSuccess sem expectedKey continua rotacionando quando sessão foi emitida via getKey()
    act(() => {
      result.current.handleSuccess();
    });
    expect(result.current.getKey()).toBe(fixedKeys[2]);
  });

  it.each([
    ['400 Bad Request', new ApiError('Dados inválidos', 400)],
    ['401 Unauthorized', new ApiError('Não autorizado', 401)],
    ['403 Forbidden', new ApiError('Acesso negado', 403)],
    ['404 Not Found', new ApiError('Não encontrado', 404)],
    ['422 Unprocessable Content', new ApiError('Payload divergente', 422)],
    ['500 Internal Server Error', new ApiError('Erro interno', 500)],
    ['Generic Error', new Error('Erro HTTP genérico')],
  ])('gera um novo UUID após resposta de erro HTTP (%s) com e sem expectedKey', (_label, error) => {
    const { result } = renderHook(() => useIdempotencyKey(true));
    const keyBeforeError = result.current.getKey();

    act(() => {
      result.current.handleError(error, keyBeforeError);
    });

    const keyAfterExpectedError = result.current.getKey();
    expect(keyAfterExpectedError).toMatch(UUID_REGEX);
    expect(keyAfterExpectedError).not.toBe(keyBeforeError);

    act(() => {
      result.current.handleError(error);
    });
    const keyAfterDefaultError = result.current.getKey();
    expect(keyAfterDefaultError).toMatch(UUID_REGEX);
    expect(keyAfterDefaultError).not.toBe(keyAfterExpectedError);
  });

  it.each([
    ['ApiError status 0', new ApiError('Failed to fetch', 0)],
    ['ApiError status 408', new ApiError('Tempo limite da requisição excedido (15000ms)', 408)],
    ['ApiError status 409', new ApiError('Em processamento', 409)],
    ['ApiError status 502', new ApiError('Bad Gateway', 502)],
    ['ApiError status 503', new ApiError('Service Unavailable', 503)],
    ['ApiError status 504', new ApiError('Gateway Timeout', 504)],
    ['TypeError de rede', new TypeError('Failed to fetch')],
  ])('reaproveita o mesmo UUID após erro transportável ou conflito em voo (%s) com e sem expectedKey', (_label, error) => {
    const { result } = renderHook(() => useIdempotencyKey(true));
    const keyBeforeError = result.current.getKey();

    act(() => {
      result.current.handleError(error, keyBeforeError);
    });
    expect(result.current.getKey()).toBe(keyBeforeError);

    act(() => {
      result.current.handleError(error);
    });
    expect(result.current.getKey()).toBe(keyBeforeError);
  });

  it('gera novo UUID se usuário editar campo após erro de rede ou timeout e ignora callbacks tardios pós-onFieldChange na mesma sessão', () => {
    const { result } = renderHook(() => useIdempotencyKey(true));
    const k1 = result.current.getKey();

    act(() => {
      result.current.handleError(new ApiError('Failed to fetch', 0), k1);
    });
    expect(result.current.getKey()).toBe(k1);

    act(() => {
      result.current.onFieldChange();
    });
    // Callbacks tardios de k1 (com ou sem expectedKey) antes de um novo getKey não sobrescrevem a nova chave editada
    const spyCallsBeforeLate = vi.spyOn(globalThis.crypto, 'randomUUID');
    act(() => {
      result.current.handleSuccess();
      result.current.handleError(new ApiError('Erro interno', 500));
      result.current.handleSuccess(k1);
      result.current.handleError(new ApiError('Erro interno', 500), k1);
    });
    expect(spyCallsBeforeLate).not.toHaveBeenCalled();

    const k2 = result.current.getKey();
    expect(k2).toMatch(UUID_REGEX);
    expect(k2).not.toBe(k1);

    // Após novo getKey(), callback tardio com expectedKey=k1 segue ignorado
    act(() => {
      result.current.handleSuccess(k1);
      result.current.handleError(new ApiError('Erro interno', 500), k1);
    });
    expect(result.current.getKey()).toBe(k2);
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

  it('rotaciona UUID em transições de scope (null -> 15 -> 16 -> null), preserva chave fechada quando !isOpen e ignora callbacks do scope anterior', () => {
    const fixedKeys = [
      '11111111-1111-4111-8111-111111111111',
      '22222222-2222-4222-8222-222222222222',
      '33333333-3333-4333-8333-333333333333',
      '44444444-4444-4444-8444-444444444444',
      '55555555-5555-4555-8555-555555555555',
    ];
    const randomUuidSpy = stubSequentialRandomUuid(fixedKeys);

    const { result, rerender } = renderHook(
      ({ isOpen, scope }: { isOpen: boolean; scope: number | null }) =>
        useIdempotencyKey(isOpen, scope),
      { initialProps: { isOpen: true, scope: null as number | null } }
    );

    const keyNull = result.current.getKey();
    expect(keyNull).toBe(fixedKeys[0]);

    // null -> 15
    rerender({ isOpen: true, scope: 15 });
    const key15 = result.current.getKey();
    expect(key15).toBe(fixedKeys[1]);

    // 15 -> 16 (entre entidades diferentes em edição)
    rerender({ isOpen: true, scope: 16 });
    act(() => {
      result.current.handleSuccess();
      result.current.handleSuccess(key15);
      result.current.handleError(new ApiError('Erro', 500), key15);
    });
    const key16 = result.current.getKey();
    expect(key16).toBe(fixedKeys[2]);

    // 16 -> null (retorno de edição para criação com modal aberto)
    rerender({ isOpen: true, scope: null });
    const keyBackToNull = result.current.getKey();
    expect(keyBackToNull).toBe(fixedKeys[3]);

    // Mudança de scope enquanto fechado (!isOpen) não retém nem gera chave antes da reabertura
    rerender({ isOpen: false, scope: null });
    rerender({ isOpen: false, scope: 99 });
    expect(randomUuidSpy).toHaveBeenCalledTimes(4);

    rerender({ isOpen: true, scope: 99 });
    expect(result.current.getKey()).toBe(fixedKeys[4]);
    expect(randomUuidSpy).toHaveBeenCalledTimes(5);
  });

  it('limpa chave ao fechar (!isOpen) e ignora callbacks tardios após fechar e reabrir sem expectedKey ou com expectedKey antigo', () => {
    const fixedKeys = [
      '11111111-1111-4111-8111-111111111111',
      '22222222-2222-4222-8222-222222222222',
    ];
    const randomUuidSpy = stubSequentialRandomUuid(fixedKeys);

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

  it('invalida sessão ao desmontar com isOpen=true e ignora callbacks tardios', () => {
    const fixedKeys = ['11111111-1111-4111-8111-111111111111'];
    const randomUuidSpy = stubSequentialRandomUuid(fixedKeys);

    const { result, unmount } = renderHook(() => useIdempotencyKey(true));
    const k1 = result.current.getKey();
    expect(k1).toBe(fixedKeys[0]);
    expect(randomUuidSpy).toHaveBeenCalledTimes(1);

    unmount();

    act(() => {
      result.current.handleSuccess(k1);
      result.current.handleError(new ApiError('Erro interno', 500), k1);
    });

    expect(randomUuidSpy).toHaveBeenCalledTimes(1);
  });
});
