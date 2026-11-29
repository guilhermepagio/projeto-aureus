import React from 'react';
import { describe, it, expect, vi, afterEach } from 'vitest';
import { render, screen, fireEvent, cleanup } from '@testing-library/react';
import ActionMenu from './ActionMenu';

describe('ActionMenu component', () => {
  afterEach(() => {
    cleanup();
    vi.restoreAllMocks();
  });

  it('renderiza o botão gatilho acessível e menu fechado por padrão', () => {
    render(<ActionMenu onEdit={vi.fn()} onDelete={vi.fn()} />);

    const button = screen.getByRole('button', { name: 'Ações' });
    expect(button).toBeDefined();
    expect(button.getAttribute('aria-haspopup')).toBe('menu');
    expect(button.getAttribute('aria-expanded')).toBe('false');
    expect(button.getAttribute('aria-controls')).toBeNull();
    expect(screen.queryByRole('menu')).toBeNull();
    expect(screen.queryByRole('menuitem', { name: 'Editar' })).toBeNull();
    expect(screen.queryByRole('menuitem', { name: 'Excluir' })).toBeNull();
  });

  it('abre o menu no portal com semântica WAI-ARIA exibindo Editar e Excluir', () => {
    render(<ActionMenu onEdit={vi.fn()} onDelete={vi.fn()} />);

    const triggerBtn = screen.getByRole('button', { name: 'Ações' });
    fireEvent.click(triggerBtn);

    const menu = screen.getByRole('menu', { name: 'Menu de ações' });
    const editBtn = screen.getByRole('menuitem', { name: 'Editar' });
    const deleteBtn = screen.getByRole('menuitem', { name: 'Excluir' });

    expect(triggerBtn.getAttribute('aria-expanded')).toBe('true');
    expect(triggerBtn.getAttribute('aria-controls')).toBe(menu.getAttribute('id'));
    expect(menu).toBeDefined();
    expect(editBtn).toBeDefined();
    expect(deleteBtn).toBeDefined();
    expect(document.activeElement).toBe(editBtn);
  });

  it('aciona onEdit e fecha o menu ao clicar em Editar', () => {
    const handleEdit = vi.fn();
    const handleDelete = vi.fn();

    render(<ActionMenu onEdit={handleEdit} onDelete={handleDelete} />);

    fireEvent.click(screen.getByRole('button', { name: 'Ações' }));
    const editBtn = screen.getByRole('menuitem', { name: 'Editar' });

    fireEvent.click(editBtn);

    expect(handleEdit).toHaveBeenCalledTimes(1);
    expect(handleDelete).not.toHaveBeenCalled();
    expect(screen.queryByRole('menu')).toBeNull();
  });

  it('aciona onDelete e fecha o menu ao clicar em Excluir', () => {
    const handleEdit = vi.fn();
    const handleDelete = vi.fn();

    render(<ActionMenu onEdit={handleEdit} onDelete={handleDelete} />);

    fireEvent.click(screen.getByRole('button', { name: 'Ações' }));
    const deleteBtn = screen.getByRole('menuitem', { name: 'Excluir' });

    fireEvent.click(deleteBtn);

    expect(handleDelete).toHaveBeenCalledTimes(1);
    expect(handleEdit).not.toHaveBeenCalled();
    expect(screen.queryByRole('menu')).toBeNull();
  });

  it('fecha o menu ao clicar no botão gatilho novamente (toggle)', () => {
    render(<ActionMenu onEdit={vi.fn()} onDelete={vi.fn()} />);

    const triggerBtn = screen.getByRole('button', { name: 'Ações' });
    fireEvent.click(triggerBtn);
    expect(screen.getByRole('menuitem', { name: 'Editar' })).toBeDefined();

    fireEvent.click(triggerBtn);
    expect(screen.queryByRole('menu')).toBeNull();
  });

  it('fecha o menu ao clicar fora (mousedown em elemento externo)', () => {
    render(
      <div>
        <div data-testid="outside-element">Fora</div>
        <ActionMenu onEdit={vi.fn()} onDelete={vi.fn()} />
      </div>
    );

    fireEvent.click(screen.getByRole('button', { name: 'Ações' }));
    expect(screen.getByRole('menuitem', { name: 'Editar' })).toBeDefined();

    const outside = screen.getByTestId('outside-element');
    fireEvent.mouseDown(outside);

    expect(screen.queryByRole('menu')).toBeNull();
  });

  it('fecha o menu com tecla Escape devolvendo o foco para o botão gatilho', () => {
    render(<ActionMenu onEdit={vi.fn()} onDelete={vi.fn()} />);

    const triggerBtn = screen.getByRole('button', { name: 'Ações' });
    fireEvent.click(triggerBtn);
    expect(screen.getByRole('menu')).toBeDefined();

    fireEvent.keyDown(document, { key: 'Escape' });

    expect(screen.queryByRole('menu')).toBeNull();
    expect(triggerBtn.getAttribute('aria-expanded')).toBe('false');
    expect(document.activeElement).toBe(triggerBtn);
  });

  it('navega entre itens do menu usando ArrowDown, ArrowUp, Home e End', () => {
    render(<ActionMenu onEdit={vi.fn()} onDelete={vi.fn()} />);

    fireEvent.click(screen.getByRole('button', { name: 'Ações' }));
    const menu = screen.getByRole('menu');
    const editItem = screen.getByRole('menuitem', { name: 'Editar' });
    const deleteItem = screen.getByRole('menuitem', { name: 'Excluir' });

    expect(document.activeElement).toBe(editItem);

    fireEvent.keyDown(menu, { key: 'ArrowDown' });
    expect(document.activeElement).toBe(deleteItem);

    fireEvent.keyDown(menu, { key: 'ArrowUp' });
    expect(document.activeElement).toBe(editItem);

    fireEvent.keyDown(menu, { key: 'End' });
    expect(document.activeElement).toBe(deleteItem);

    fireEvent.keyDown(menu, { key: 'Home' });
    expect(document.activeElement).toBe(editItem);
  });
});
