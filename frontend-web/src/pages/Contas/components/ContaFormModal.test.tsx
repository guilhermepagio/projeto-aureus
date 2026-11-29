/**
 * @vitest-environment jsdom
 */
import React from 'react';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { cleanup, fireEvent, render, screen, act } from '@testing-library/react';
import ContaFormModal from './ContaFormModal';
import { ApiError } from '../../../services/apiClient';

const UUID_REGEX = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;

const mockCreateMutate = vi.fn();
const mockUpdateMutate = vi.fn();
let mockCreateIsPending = false;
let mockUpdateIsPending = false;

vi.mock('../../../hooks/useContas', () => ({
  useCreateConta: () => ({ mutate: mockCreateMutate, isPending: mockCreateIsPending }),
  useUpdateConta: () => ({ mutate: mockUpdateMutate, isPending: mockUpdateIsPending }),
}));

const dispatchAndCaptureSyncError = (trigger: () => void): unknown => {
  let captured: unknown = null;
  const onWindowError = (event: ErrorEvent) => {
    captured = event.error;
    event.preventDefault();
  };
  window.addEventListener('error', onWindowError);
  try {
    trigger();
  } catch (err) {
    captured = err;
  } finally {
    window.removeEventListener('error', onWindowError);
  }
  return captured;
};

describe('ContaFormModal', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    mockCreateMutate.mockReset();
    mockUpdateMutate.mockReset();
    mockCreateIsPending = false;
    mockUpdateIsPending = false;
  });

  afterEach(() => {
    cleanup();
    vi.restoreAllMocks();
  });

  it('envia { data, idempotencyKey } com trim na criação e gerencia ciclo completo de chave (0, 408, 409, 502-504, TypeError, edição inclusive no-op e observacoes, 4xx/5xx, 200 isolado e reabertura pós-falha)', () => {
    const onClose = vi.fn();
    const { rerender } = render(
      <ContaFormModal isOpen={true} onClose={onClose} contaToEdit={null} />
    );

    const descInput = screen.getByLabelText(/Descrição/i) as HTMLInputElement;
    const obsInput = screen.getByLabelText(/Observações/i) as HTMLTextAreaElement;

    fireEvent.change(descInput, { target: { value: '  Nubank  ' } });
    fireEvent.change(obsInput, { target: { value: '  Conta digital  ' } });

    // 1. Erro de rede (0) mantém campos/valores e reaproveita UUID
    mockCreateMutate.mockImplementationOnce((_vars, callbacks) => {
      callbacks.onError(new ApiError('Failed to fetch', 0));
    });
    fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));

    expect(mockCreateMutate).toHaveBeenCalledTimes(1);
    expect(mockCreateMutate.mock.calls[0][0].data).toEqual({
      descricao: 'Nubank',
      observacoes: 'Conta digital',
    });
    const key1 = mockCreateMutate.mock.calls[0][0].idempotencyKey;
    expect(key1).toMatch(UUID_REGEX);
    expect(onClose).not.toHaveBeenCalled();
    expect(descInput.value).toBe('  Nubank  ');
    expect(obsInput.value).toBe('  Conta digital  ');

    // 2. Reenvio sem edição após 408/409/502/503/504/TypeError e change no-op mantém mesma chave
    const retryableErrors: unknown[] = [
      new ApiError('Timeout', 408),
      new ApiError('Conflict', 409),
      new ApiError('Bad Gateway', 502),
      new ApiError('Unavailable', 503),
      new ApiError('Gateway Timeout', 504),
      new TypeError('Failed to fetch'),
    ];
    retryableErrors.forEach((retryErr, idx) => {
      if (idx === 1) {
        // Evento onChange com valor idêntico (no-op) não rotaciona chave
        fireEvent.change(descInput, { target: { value: '  Nubank  ' } });
        fireEvent.change(obsInput, { target: { value: '  Conta digital  ' } });
      }
      mockCreateMutate.mockImplementationOnce((_vars, callbacks) => {
        callbacks.onError(retryErr);
      });
      fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
      expect(mockCreateMutate.mock.calls[idx + 1][0].idempotencyKey).toBe(key1);
    });

    // 2b. Editar descrição após erro transportável gera novo UUID
    fireEvent.change(descInput, { target: { value: 'Nubank Black' } });
    mockCreateMutate.mockImplementationOnce((_vars, callbacks) => {
      callbacks.onError(new ApiError('Failed to fetch', 0));
    });
    fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
    const keyAfterDescEdit = mockCreateMutate.mock.calls[7][0].idempotencyKey;
    expect(keyAfterDescEdit).toMatch(UUID_REGEX);
    expect(keyAfterDescEdit).not.toBe(key1);

    // 3. Editar observações gera novo UUID
    fireEvent.change(obsInput, { target: { value: 'Conta digital principal' } });
    mockCreateMutate.mockImplementationOnce((_vars, callbacks) => {
      callbacks.onError(new ApiError('Erro interno', 500));
    });
    fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
    const key3 = mockCreateMutate.mock.calls[8][0].idempotencyKey;
    expect(key3).toMatch(UUID_REGEX);
    expect(key3).not.toBe(keyAfterDescEdit);

    // 4. HTTP 500 anterior já rotacionou a chave para próxima tentativa
    mockCreateMutate.mockImplementationOnce((_vars, callbacks) => {
      callbacks.onError(new ApiError('Payload divergente', 422));
    });
    fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
    const key4 = mockCreateMutate.mock.calls[9][0].idempotencyKey;
    expect(key4).toMatch(UUID_REGEX);
    expect(key4).not.toBe(key3);

    // 5. HTTP 200 rotaciona chave diretamente via handleSuccess (comprovado sem fechar nem editar)
    mockCreateMutate.mockImplementationOnce((_vars, callbacks) => {
      callbacks.onSuccess();
    });
    fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
    const key5 = mockCreateMutate.mock.calls[10][0].idempotencyKey;
    expect(key5).toMatch(UUID_REGEX);
    expect(key5).not.toBe(key4);
    expect(onClose).toHaveBeenCalledTimes(1);

    // Reenvio imediato sem fechar (onClose mocked) e sem editar usa novo UUID rotacionado por handleSuccess
    mockCreateMutate.mockImplementationOnce((_vars, callbacks) => {
      callbacks.onError(new ApiError('Timeout', 408));
    });
    fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
    const keyAfterSuccess = mockCreateMutate.mock.calls[11][0].idempotencyKey;
    expect(keyAfterSuccess).toMatch(UUID_REGEX);
    expect(keyAfterSuccess).not.toBe(key5);

    // 6. Fechar após falha transportável (408, sem onSuccess) e reabrir descarta a chave retida
    rerender(<ContaFormModal isOpen={false} onClose={onClose} contaToEdit={null} />);
    rerender(<ContaFormModal isOpen={true} onClose={onClose} contaToEdit={null} />);
    fireEvent.change(screen.getByLabelText(/Descrição/i), { target: { value: 'Itaú' } });
    fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
    const key6 = mockCreateMutate.mock.calls[12][0].idempotencyKey;
    expect(key6).toMatch(UUID_REGEX);
    expect(key6).not.toBe(keyAfterSuccess);
  });

  it('valida descrição obrigatória no blur e submit, bloqueia duplo envio e fechamento (Escape/Cancelar/X) em POST e recupera em onError, onSettled e erro síncrono', () => {
    const onClose = vi.fn();
    render(<ContaFormModal isOpen={true} onClose={onClose} contaToEdit={null} />);

    const descInput = screen.getByLabelText(/Descrição/i) as HTMLInputElement;

    // onBlur em campo vazio e envio inválido exibem erro e não travam submissão
    fireEvent.blur(descInput);
    expect(screen.getByText('A descrição é obrigatória.')).toBeDefined();

    fireEvent.change(descInput, { target: { value: '   ' } });
    fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
    expect(screen.getByText('A descrição é obrigatória.')).toBeDefined();
    expect(mockCreateMutate).not.toHaveBeenCalled();

    fireEvent.change(descInput, { target: { value: 'Inter' } });
    fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
    fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
    expect(mockCreateMutate).toHaveBeenCalledTimes(1);

    // Enquanto em voo pré-renderização, Escape, Cancelar e botão X do cabeçalho ficam bloqueados
    fireEvent.keyDown(document, { key: 'Escape' });
    fireEvent.click(screen.getByRole('button', { name: 'Cancelar' }));
    fireEvent.click(screen.getByRole('button', { name: 'Fechar modal' }));
    expect(onClose).not.toHaveBeenCalled();

    // onError libera nova tentativa mantendo chave 408
    act(() => {
      mockCreateMutate.mock.calls[0][1].onError(new ApiError('Timeout', 408));
    });
    fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
    expect(mockCreateMutate).toHaveBeenCalledTimes(2);
    const key1 = mockCreateMutate.mock.calls[0][0].idempotencyKey;
    expect(mockCreateMutate.mock.calls[1][0].idempotencyKey).toBe(key1);

    // onSettled também libera nova tentativa
    act(() => {
      mockCreateMutate.mock.calls[1][1].onSettled();
    });

    // Erro síncrono no mutate libera isSubmittingRef e preserva chave na tentativa seguinte
    mockCreateMutate.mockImplementationOnce(() => {
      throw new Error('Falha síncrona POST');
    });
    const syncPostErr = dispatchAndCaptureSyncError(() => {
      fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
    });
    expect(syncPostErr).toBeInstanceOf(Error);
    expect((syncPostErr as Error).message).toBe('Falha síncrona POST');
    expect(mockCreateMutate).toHaveBeenCalledTimes(3);

    fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
    expect(mockCreateMutate).toHaveBeenCalledTimes(4);
    expect(mockCreateMutate.mock.calls[3][0].idempotencyKey).toBe(key1);
  });

  it('desabilita campos, exibe Salvando... e bloqueia envio e fechamento enquanto isPending for true', () => {
    mockCreateIsPending = true;
    const onClose = vi.fn();
    render(<ContaFormModal isOpen={true} onClose={onClose} contaToEdit={null} />);

    expect(screen.getByRole('button', { name: 'Salvando...' })).toHaveProperty('disabled', true);
    expect(screen.getByRole('button', { name: 'Cancelar' })).toHaveProperty('disabled', true);
    expect(screen.getByRole('button', { name: 'Fechar modal' })).toHaveProperty('disabled', true);
    expect(screen.getByLabelText(/Descrição/i)).toHaveProperty('disabled', true);
    expect(screen.getByLabelText(/Observações/i)).toHaveProperty('disabled', true);

    fireEvent.keyDown(document, { key: 'Escape' });
    fireEvent.click(screen.getByRole('button', { name: 'Salvando...' }));
    expect(onClose).not.toHaveBeenCalled();
    expect(mockCreateMutate).not.toHaveBeenCalled();
  });

  it('mantém atualização (PUT) sem Idempotency-Key com trim após editar campos e troca entidade ao mudar contaToEdit', () => {
    const onClose = vi.fn();
    const { rerender } = render(
      <ContaFormModal
        isOpen={true}
        onClose={onClose}
        contaToEdit={{ id: 7, descricao: 'Carteira', observacoes: 'Física' }}
      />
    );

    const descInput = screen.getByLabelText(/Descrição/i) as HTMLInputElement;
    const obsInput = screen.getByLabelText(/Observações/i) as HTMLTextAreaElement;

    fireEvent.change(descInput, { target: { value: '  Carteira Nova  ' } });
    fireEvent.change(obsInput, { target: { value: '  Uso diário  ' } });
    fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));

    expect(mockCreateMutate).not.toHaveBeenCalled();
    expect(mockUpdateMutate).toHaveBeenCalledWith(
      { id: 7, descricao: 'Carteira Nova', observacoes: 'Uso diário' },
      expect.any(Object)
    );
    expect(mockUpdateMutate.mock.calls[0][0]).not.toHaveProperty('idempotencyKey');

    // Trocar conta em edição com modal aberto atualiza formulário
    rerender(
      <ContaFormModal
        isOpen={true}
        onClose={onClose}
        contaToEdit={{ id: 8, descricao: 'Reserva', observacoes: 'CDI' }}
      />
    );
    expect(descInput.value).toBe('Reserva');
    expect(obsInput.value).toBe('CDI');

    fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
    expect(mockUpdateMutate).toHaveBeenLastCalledWith(
      { id: 8, descricao: 'Reserva', observacoes: 'CDI' },
      expect.any(Object)
    );
  });

  it('bloqueia duplo envio e fechamento (Escape/Cancelar/X) em modo edição (PUT) e libera após onError, onSettled e erro síncrono', () => {
    const onClose = vi.fn();
    render(
      <ContaFormModal
        isOpen={true}
        onClose={onClose}
        contaToEdit={{ id: 7, descricao: 'Carteira', observacoes: 'Física' }}
      />
    );

    fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
    fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
    expect(mockUpdateMutate).toHaveBeenCalledTimes(1);

    // Enquanto em voo (antes de isPending atualizar), Escape, Cancelar e X não fecham o modal
    fireEvent.keyDown(document, { key: 'Escape' });
    fireEvent.click(screen.getByRole('button', { name: 'Cancelar' }));
    fireEvent.click(screen.getByRole('button', { name: 'Fechar modal' }));
    expect(onClose).not.toHaveBeenCalled();

    // onError libera retry
    act(() => {
      mockUpdateMutate.mock.calls[0][1].onError(new ApiError('Erro interno', 500));
    });
    fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
    expect(mockUpdateMutate).toHaveBeenCalledTimes(2);

    // onSettled também libera retry
    act(() => {
      mockUpdateMutate.mock.calls[1][1].onSettled();
    });

    mockUpdateMutate.mockImplementationOnce(() => {
      throw new Error('Falha síncrona PUT');
    });
    const syncPutErr = dispatchAndCaptureSyncError(() => {
      fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
    });
    expect(syncPutErr).toBeInstanceOf(Error);
    expect((syncPutErr as Error).message).toBe('Falha síncrona PUT');
    expect(mockUpdateMutate).toHaveBeenCalledTimes(3);

    fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
    expect(mockUpdateMutate).toHaveBeenCalledTimes(4);
  });

  it('não rotaciona Idempotency-Key por espaços aparados e ignora callbacks tardios após fechamento programático', () => {
    const onClose = vi.fn();
    const { rerender } = render(
      <ContaFormModal isOpen={true} onClose={onClose} contaToEdit={null} />
    );

    const descInput = screen.getByLabelText(/Descrição/i) as HTMLInputElement;
    const obsInput = screen.getByLabelText(/Observações/i) as HTMLTextAreaElement;

    fireEvent.change(descInput, { target: { value: 'Nubank' } });
    fireEvent.change(obsInput, { target: { value: 'Principal' } });
    mockCreateMutate.mockImplementationOnce((_vars, callbacks) => {
      callbacks.onError(new ApiError('Timeout', 408));
    });
    fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
    const initialKey = mockCreateMutate.mock.calls[0][0].idempotencyKey;

    fireEvent.change(descInput, { target: { value: '  Nubank  ' } });
    fireEvent.change(obsInput, { target: { value: '  Principal ' } });

    let staleCallbacks!: { onSuccess: () => void; onSettled: () => void };
    mockCreateMutate.mockImplementationOnce((_vars, callbacks) => {
      staleCallbacks = callbacks;
    });
    fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
    expect(mockCreateMutate.mock.calls[1][0].idempotencyKey).toBe(initialKey);

    rerender(<ContaFormModal isOpen={false} onClose={onClose} contaToEdit={null} />);
    rerender(<ContaFormModal isOpen={true} onClose={onClose} contaToEdit={null} />);

    fireEvent.change(screen.getByLabelText(/Descrição/i), { target: { value: 'Nova Sessão' } });
    mockCreateMutate.mockImplementationOnce(() => {});
    fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
    expect(mockCreateMutate).toHaveBeenCalledTimes(3);

    act(() => {
      staleCallbacks.onSettled();
      staleCallbacks.onSuccess();
    });
    expect(onClose).not.toHaveBeenCalled();

    fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
    expect(mockCreateMutate).toHaveBeenCalledTimes(3);
  });
});
