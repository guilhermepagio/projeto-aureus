import React from 'react';
import { describe, it, expect, vi, afterEach } from 'vitest';
import { render, screen, fireEvent, cleanup } from '@testing-library/react';
import DeleteConfirmModal from './DeleteConfirmModal';

describe('DeleteConfirmModal', () => {
  afterEach(() => {
    cleanup();
    vi.restoreAllMocks();
  });

  it('não renderiza o modal quando isOpen é false', () => {
    render(
      <DeleteConfirmModal
        isOpen={false}
        onClose={vi.fn()}
        title="Excluir Despesa Variável"
        itemArticleAndLabel="a despesa variável"
        itemDescription="Notebook Gamer"
        onConfirm={vi.fn()}
      />
    );

    expect(screen.queryByRole('dialog')).toBeNull();
  });

  it('renderiza o diálogo com título e descrição do item e dispara onReset ao abrir', () => {
    const onReset = vi.fn();

    render(
      <DeleteConfirmModal
        isOpen={true}
        onClose={vi.fn()}
        title="Excluir Despesa Variável"
        itemArticleAndLabel="a despesa variável"
        itemDescription="Notebook Gamer"
        onConfirm={vi.fn()}
        onReset={onReset}
      />
    );

    expect(screen.getByRole('dialog')).toBeDefined();
    expect(screen.getByRole('heading', { name: 'Excluir Despesa Variável' })).toBeDefined();
    expect(screen.getByText('Notebook Gamer')).toBeDefined();
    expect(onReset).toHaveBeenCalledTimes(1);
  });

  it('fecha via onClose ao clicar em Cancelar sem confirmar exclusão', () => {
    const handleClose = vi.fn();
    const handleConfirm = vi.fn();

    render(
      <DeleteConfirmModal
        isOpen={true}
        onClose={handleClose}
        title="Excluir Conta"
        itemArticleAndLabel="a conta"
        itemDescription="Nubank"
        onConfirm={handleConfirm}
      />
    );

    fireEvent.click(screen.getByRole('button', { name: 'Cancelar' }));

    expect(handleClose).toHaveBeenCalledTimes(1);
    expect(handleConfirm).not.toHaveBeenCalled();
  });

  it('dispara onConfirm ao clicar no botão Excluir', () => {
    const handleConfirm = vi.fn();

    render(
      <DeleteConfirmModal
        isOpen={true}
        onClose={vi.fn()}
        title="Excluir Categoria"
        itemArticleAndLabel="a categoria"
        itemDescription="Alimentação"
        onConfirm={handleConfirm}
      />
    );

    fireEvent.click(screen.getByRole('button', { name: 'Excluir' }));

    expect(handleConfirm).toHaveBeenCalledTimes(1);
  });

  it('exibe estado de loading "Excluindo...", desabilita botões e bloqueia ESC quando isPending for true', () => {
    const handleClose = vi.fn();

    render(
      <DeleteConfirmModal
        isOpen={true}
        onClose={handleClose}
        title="Excluir Despesa Variável"
        itemArticleAndLabel="a despesa variável"
        itemDescription="Notebook Gamer"
        onConfirm={vi.fn()}
        isPending={true}
      />
    );

    const deletingBtn = screen.getByRole('button', { name: 'Excluindo...' });
    const cancelBtn = screen.getByRole('button', { name: 'Cancelar' });

    expect(deletingBtn.hasAttribute('disabled')).toBe(true);
    expect(cancelBtn.hasAttribute('disabled')).toBe(true);

    fireEvent.keyDown(document, { key: 'Escape' });
    expect(handleClose).not.toHaveBeenCalled();
  });

  it('exibe mensagem de erro inline com role="alert" quando errorMessage estiver presente', () => {
    render(
      <DeleteConfirmModal
        isOpen={true}
        onClose={vi.fn()}
        title="Excluir Receita Fixa"
        itemArticleAndLabel="a receita fixa"
        itemDescription="Salário"
        onConfirm={vi.fn()}
        errorMessage="Não foi possível excluir o registro. Tente novamente."
      />
    );

    const alert = screen.getByRole('alert');
    expect(alert.textContent).toBe('Não foi possível excluir o registro. Tente novamente.');
  });
});
