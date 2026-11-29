import { cleanup, fireEvent, render, screen } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import toast from 'react-hot-toast';
import Login from './Login';
import { API_ENDPOINTS } from '../../services/apiEndpoints';
import { useAuthStore } from '../../store/authStore';

describe('Login', () => {
  const originalLocation = window.location;

  beforeEach(() => {
    useAuthStore.setState({
      isAuthenticated: false,
      isLoading: false,
      subjectId: null,
      profileImage: null,
    });

    Object.defineProperty(window, 'location', {
      configurable: true,
      value: { href: 'http://localhost:5173/login' },
    });
  });

  afterEach(() => {
    cleanup();
    useAuthStore.setState({
      isAuthenticated: false,
      isLoading: true,
      subjectId: null,
      profileImage: null,
    });
    Object.defineProperty(window, 'location', {
      configurable: true,
      value: originalLocation,
    });
    vi.restoreAllMocks();
  });

  it('deve redirecionar para /api/oauth2/authorization/google fora de /v1 ao clicar em Entrar com Google', () => {
    const { container } = render(
      <MemoryRouter initialEntries={['/login']}>
        <Login />
      </MemoryRouter>
    );

    expect(container.querySelector('[data-rht-toaster]')).toBeNull();
    fireEvent.click(screen.getByRole('button', { name: /entrar com google/i }));

    expect(window.location.href).toBe(API_ENDPOINTS.OAUTH2.GOOGLE_LOGIN);
    expect(window.location.href).toBe('/api/oauth2/authorization/google');
  });

  it('deve notificar erro via toast global quando houver ?error=true na query sem montar Toaster duplicado', () => {
    const toastErrorSpy = vi.spyOn(toast, 'error').mockImplementation(() => 'toast-id');

    const { container } = render(
      <MemoryRouter initialEntries={['/login?error=true']}>
        <Login />
      </MemoryRouter>
    );

    expect(container.querySelector('[data-rht-toaster]')).toBeNull();
    expect(toastErrorSpy).toHaveBeenCalledWith('Autorização falhou ou foi cancelada.');
  });
});
