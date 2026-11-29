/**
 * @vitest-environment jsdom
 */
import React from 'react';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { cleanup, fireEvent, render, screen } from '@testing-library/react';
import CategoriaFormModal from './CategoriaFormModal';
import { ApiError } from '../../../services/apiClient';

const UUID_REGEX = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;

const mockCreateMutate = vi.fn();
const mockUpdateMutate = vi.fn();

vi.mock('../../../hooks/useCategorias', () => ({
  useCreateCategoria: () => ({ mutate: mockCreateMutate, isPending: false }),
  useUpdateCategoria: () => ({ mutate: mockUpdateMutate, isPending: false }),
}));

describe('CategoriaFormModal', () => {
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
      <CategoriaFormModal isOpen={true} onClose={onClose} categoriaToEdit={null} />
    );

    const descInput = screen.getByPlaceholderText(/Alimentação/i) as HTMLInputElement;
    const obsInput = document.getElementById('observacoes') as HTMLTextAreaElement;

    fireEvent.change(descInput, { target: { value: 'Moradia' } });
    fireEvent.change(obsInput, { target: { value: 'Contas fixas' } });

    // 1. Erro de rede (0) preserva campos e mensagem de erro e reaproveita UUID
    mockCreateMutate.mockImplementationOnce((_vars, callbacks) => {
      callbacks.onError(new ApiError('Failed to fetch', 0));
    });
    fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));

    const key1 = mockCreateMutate.mock.calls[0][0].idempotencyKey;
    expect(key1).toMatch(UUID_REGEX);
    expect(screen.getByText('Failed to fetch')).toBeDefined();
    expect(descInput.value).toBe('Moradia');
    expect(obsInput.value).toBe('Contas fixas');

    // 2. Timeout (408) sem edição reaproveita UUID
    mockCreateMutate.mockImplementationOnce((_vars, callbacks) => {
      callbacks.onError(new ApiError('Timeout', 408));
    });
    fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
    const key2 = mockCreateMutate.mock.calls[1][0].idempotencyKey;
    expect(key2).toBe(key1);
    expect(screen.getByText('Timeout')).toBeDefined();

    // 2b. Editar descrição após erro transportável gera novo UUID
    fireEvent.change(descInput, { target: { value: 'Moradia Fixa' } });
    mockCreateMutate.mockImplementationOnce((_vars, callbacks) => {
      callbacks.onError(new ApiError('Failed to fetch', 0));
    });
    fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
    const keyAfterDescEdit = mockCreateMutate.mock.calls[2][0].idempotencyKey;
    expect(keyAfterDescEdit).toMatch(UUID_REGEX);
    expect(keyAfterDescEdit).not.toBe(key2);

    // 3. Editar observações gera novo UUID
    fireEvent.change(obsInput, { target: { value: 'Aluguel e condomínio' } });
    mockCreateMutate.mockImplementationOnce((_vars, callbacks) => {
      callbacks.onError(new ApiError('Erro validação', 400));
    });
    fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
    const key3 = mockCreateMutate.mock.calls[3][0].idempotencyKey;
    expect(key3).toMatch(UUID_REGEX);
    expect(key3).not.toBe(keyAfterDescEdit);

    // 4. HTTP 400 anterior rotacionou UUID para próxima tentativa
    mockCreateMutate.mockImplementationOnce((_vars, callbacks) => {
      callbacks.onError(new ApiError('Erro servidor', 500));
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

    // 6. Reabertura gera novo UUID
    rerender(<CategoriaFormModal isOpen={false} onClose={onClose} categoriaToEdit={null} />);
    rerender(<CategoriaFormModal isOpen={true} onClose={onClose} categoriaToEdit={null} />);
    fireEvent.change(screen.getByPlaceholderText(/Alimentação/i), { target: { value: 'Lazer' } });
    fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
    const key6 = mockCreateMutate.mock.calls[6][0].idempotencyKey;
    expect(key6).toMatch(UUID_REGEX);
    expect(key6).not.toBe(key5);
  });

  it('bloqueia duplo envio concorrente antes de isPending atualizar e libera após erro', () => {
    render(<CategoriaFormModal isOpen={true} onClose={vi.fn()} categoriaToEdit={null} />);

    // Validação inválida não deve travar o guard de submissão
    fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
    expect(mockCreateMutate).not.toHaveBeenCalled();

    fireEvent.change(screen.getByPlaceholderText(/Alimentação/i), { target: { value: 'Educação' } });
    fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
    fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));

    expect(mockCreateMutate).toHaveBeenCalledTimes(1);

    mockCreateMutate.mock.calls[0][1].onError(new ApiError('Timeout', 408));
    fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
    expect(mockCreateMutate).toHaveBeenCalledTimes(2);
    expect(mockCreateMutate.mock.calls[1][0].idempotencyKey).toBe(
      mockCreateMutate.mock.calls[0][0].idempotencyKey
    );
  });

  it('mantém atualização (PUT) sem Idempotency-Key ao editar categoria existente', () => {
    render(
      <CategoriaFormModal
        isOpen={true}
        onClose={vi.fn()}
        categoriaToEdit={{ id: 12, descricao: 'Saúde', observacoes: 'Plano' }}
      />
    );

    fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));

    expect(mockCreateMutate).not.toHaveBeenCalled();
    expect(mockUpdateMutate).toHaveBeenCalledWith(
      { id: 12, descricao: 'Saúde', observacoes: 'Plano' },
      expect.any(Object)
    );
  });
});
