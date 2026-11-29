/**
 * @vitest-environment jsdom
 */
import React from 'react';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { cleanup, fireEvent, render, screen } from '@testing-library/react';
import ContaFormModal from './ContaFormModal';
import { ApiError } from '../../../services/apiClient';

const UUID_REGEX = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;

const mockCreateMutate = vi.fn();
const mockUpdateMutate = vi.fn();

vi.mock('../../../hooks/useContas', () => ({
  useCreateConta: () => ({ mutate: mockCreateMutate, isPending: false }),
  useUpdateConta: () => ({ mutate: mockUpdateMutate, isPending: false }),
}));

describe('ContaFormModal', () => {
  beforeEach(() => {
    vi.clearAllMocks();
  });

  afterEach(() => {
    cleanup();
    vi.restoreAllMocks();
  });

  it('envia { data, idempotencyKey } na criação e gerencia ciclo completo de chave (rede 0, 408, edição inclusive observacoes, 4xx/5xx, 200 e reabertura)', () => {
    const onClose = vi.fn();
    const { rerender } = render(
      <ContaFormModal isOpen={true} onClose={onClose} contaToEdit={null} />
    );

    const descInput = screen.getByLabelText(/Descrição/i) as HTMLInputElement;
    const obsInput = screen.getByLabelText(/Observações/i) as HTMLTextAreaElement;

    fireEvent.change(descInput, { target: { value: 'Nubank' } });
    fireEvent.change(obsInput, { target: { value: 'Conta digital' } });

    // 1. Erro de rede (0) mantém campos e reaproveita mesmo UUID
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
    expect(descInput.value).toBe('Nubank');
    expect(obsInput.value).toBe('Conta digital');

    // 2. Reenvio sem edição após 408 mantém mesma chave
    mockCreateMutate.mockImplementationOnce((_vars, callbacks) => {
      callbacks.onError(new ApiError('Timeout', 408));
    });
    fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
    const key2 = mockCreateMutate.mock.calls[1][0].idempotencyKey;
    expect(key2).toBe(key1);

    // 2b. Editar descrição após erro transportável gera novo UUID
    fireEvent.change(descInput, { target: { value: 'Nubank Black' } });
    mockCreateMutate.mockImplementationOnce((_vars, callbacks) => {
      callbacks.onError(new ApiError('Failed to fetch', 0));
    });
    fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
    const keyAfterDescEdit = mockCreateMutate.mock.calls[2][0].idempotencyKey;
    expect(keyAfterDescEdit).toMatch(UUID_REGEX);
    expect(keyAfterDescEdit).not.toBe(key2);

    // 3. Editar observações gera novo UUID
    fireEvent.change(obsInput, { target: { value: 'Conta digital principal' } });
    mockCreateMutate.mockImplementationOnce((_vars, callbacks) => {
      callbacks.onError(new ApiError('Erro interno', 500));
    });
    fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
    const key3 = mockCreateMutate.mock.calls[3][0].idempotencyKey;
    expect(key3).toMatch(UUID_REGEX);
    expect(key3).not.toBe(keyAfterDescEdit);

    // 4. HTTP 500 anterior já rotacionou a chave para próxima tentativa
    mockCreateMutate.mockImplementationOnce((_vars, callbacks) => {
      callbacks.onError(new ApiError('Payload divergente', 422));
    });
    fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
    const key4 = mockCreateMutate.mock.calls[4][0].idempotencyKey;
    expect(key4).toMatch(UUID_REGEX);
    expect(key4).not.toBe(key3);

    // 5. HTTP 200 fecha modal e rotaciona UUID
    mockCreateMutate.mockImplementationOnce((_vars, callbacks) => {
      callbacks.onSuccess();
    });
    fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
    const key5 = mockCreateMutate.mock.calls[5][0].idempotencyKey;
    expect(key5).toMatch(UUID_REGEX);
    expect(key5).not.toBe(key4);
    expect(onClose).toHaveBeenCalledTimes(1);

    // 6. Reabrir modal gera novo UUID
    rerender(<ContaFormModal isOpen={false} onClose={onClose} contaToEdit={null} />);
    rerender(<ContaFormModal isOpen={true} onClose={onClose} contaToEdit={null} />);
    fireEvent.change(screen.getByLabelText(/Descrição/i), { target: { value: 'Itaú' } });
    fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
    const key6 = mockCreateMutate.mock.calls[6][0].idempotencyKey;
    expect(key6).toMatch(UUID_REGEX);
    expect(key6).not.toBe(key5);
  });

  it('bloqueia duplo envio concorrente antes de isPending atualizar e libera após erro', () => {
    render(<ContaFormModal isOpen={true} onClose={vi.fn()} contaToEdit={null} />);

    // Validação inválida não deve travar o guard de submissão
    fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
    expect(mockCreateMutate).not.toHaveBeenCalled();

    fireEvent.change(screen.getByLabelText(/Descrição/i), { target: { value: 'Inter' } });
    fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
    fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));

    expect(mockCreateMutate).toHaveBeenCalledTimes(1);

    // Após concluir callback de erro, novo envio é permitido
    mockCreateMutate.mock.calls[0][1].onError(new ApiError('Timeout', 408));
    fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
    expect(mockCreateMutate).toHaveBeenCalledTimes(2);
    expect(mockCreateMutate.mock.calls[1][0].idempotencyKey).toBe(
      mockCreateMutate.mock.calls[0][0].idempotencyKey
    );
  });

  it('mantém atualização (PUT) sem Idempotency-Key ao editar conta existente', () => {
    const onClose = vi.fn();
    render(
      <ContaFormModal
        isOpen={true}
        onClose={onClose}
        contaToEdit={{ id: 7, descricao: 'Carteira', observacoes: 'Física' }}
      />
    );

    fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));

    expect(mockCreateMutate).not.toHaveBeenCalled();
    expect(mockUpdateMutate).toHaveBeenCalledWith(
      { id: 7, descricao: 'Carteira', observacoes: 'Física' },
      expect.any(Object)
    );
  });
});
