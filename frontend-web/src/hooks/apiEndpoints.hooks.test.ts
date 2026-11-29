import React from 'react';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { cleanup, renderHook, waitFor } from '@testing-library/react';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { API_ENDPOINTS } from '../services/apiEndpoints';
import apiClient from '../services/apiClient';
import { useAuthStore } from '../store/authStore';
import {
  useContas,
  useCreateConta,
  useDeleteConta,
  useUpdateConta,
} from './useContas';
import {
  useCategorias,
  useCreateCategoria,
  useDeleteCategoria,
  useUpdateCategoria,
} from './useCategorias';
import {
  useCreateDespesaFixa,
  useDeleteDespesaFixa,
  useDespesasFixas,
  useUpdateDespesaFixa,
} from './useDespesasFixas';
import {
  useCreateDespesaVariavel,
  useDeleteDespesaVariavel,
  useDespesasVariaveis,
  useUpdateDespesaVariavel,
} from './useDespesasVariaveis';
import {
  useCreateReceitaFixa,
  useDeleteReceitaFixa,
  useReceitasFixas,
  useUpdateReceitaFixa,
} from './useReceitasFixas';
import {
  useCreateReceitaVariavel,
  useDeleteReceitaVariavel,
  useReceitasVariaveis,
  useUpdateReceitaVariavel,
} from './useReceitasVariaveis';
import { useConsolidacao } from './useConsolidacao';
import { useConsolidacaoCategoria } from './useConsolidacaoCategoria';

vi.mock('react-hot-toast', () => ({
  default: {
    success: vi.fn(),
    error: vi.fn(),
  },
}));

describe('Hooks de API v1', () => {
  const originalFetch = globalThis.fetch;
  let queryClient: QueryClient;

  const createWrapper = () => {
    return function Wrapper({ children }: { children: React.ReactNode }) {
      return React.createElement(QueryClientProvider, { client: queryClient }, children);
    };
  };

  const extrairChamadasFetch = (): Array<[unknown, string]> => {
    const fetchMock = globalThis.fetch as ReturnType<typeof vi.fn>;
    return fetchMock.mock.calls.map(([url, init]) => [url, (init as RequestInit | undefined)?.method ?? 'GET']);
  };

  const assertChamadasCrud = (
    calls: Array<[unknown, string]>,
    endpoint: string,
    literalPath: string,
    id: number,
    expectedIdempotencyKey: string
  ) => {
    for (const target of [endpoint, literalPath]) {
      expect(calls).toContainEqual([target, 'GET']);
      expect(calls).toContainEqual([target, 'POST']);
      expect(calls).toContainEqual([`${target}/${id}`, 'PUT']);
      expect(calls).toContainEqual([`${target}/${id}`, 'DELETE']);
    }

    const fetchMock = globalThis.fetch as ReturnType<typeof vi.fn>;
    for (const [, init] of fetchMock.mock.calls) {
      const reqInit = init as RequestInit | undefined;
      const method = reqInit?.method ?? 'GET';
      const headers = reqInit?.headers as Headers | undefined;
      if (method === 'POST') {
        expect(headers?.get('Idempotency-Key')).toBe(expectedIdempotencyKey);
      } else {
        expect(headers?.get('Idempotency-Key')).toBeNull();
      }
    }
  };

  beforeEach(() => {
    queryClient = new QueryClient({
      defaultOptions: {
        queries: { retry: false },
        mutations: { retry: false },
      },
    });
    document.cookie = 'XSRF-TOKEN=test-csrf-token; path=/';
    useAuthStore.setState({
      isAuthenticated: true,
      isLoading: false,
      subjectId: '1',
      profileImage: null,
    });
    globalThis.fetch = vi.fn().mockImplementation((_url: string, init?: RequestInit) => {
      const method = init?.method ?? 'GET';
      const payload = method === 'GET' ? [] : { id: 1 };
      return Promise.resolve({
        ok: true,
        status: method === 'DELETE' ? 204 : 200,
        headers: new Headers(method === 'DELETE' ? {} : { 'content-type': 'application/json' }),
        text: async () => (method === 'DELETE' ? '' : JSON.stringify(payload)),
      } as Response);
    });
  });

  afterEach(() => {
    cleanup();
    globalThis.fetch = originalFetch;
    document.cookie = 'XSRF-TOKEN=; Max-Age=0; path=/';
    useAuthStore.setState({
      isAuthenticated: false,
      isLoading: true,
      subjectId: null,
      profileImage: null,
    });
    queryClient.clear();
    vi.restoreAllMocks();
  });

  it('deve usar /api/v1/contas em query e mutações de useContas', async () => {
    const key = '11111111-1111-4111-8111-111111111111';
    const wrapper = createWrapper();
    const { result: listResult } = renderHook(() => useContas(), { wrapper });
    await waitFor(() => expect(listResult.current.isSuccess).toBe(true));

    const { result: createResult } = renderHook(() => useCreateConta(), { wrapper });
    await createResult.current.mutateAsync({
      data: { descricao: 'Nubank', observacoes: 'Principal' },
      idempotencyKey: key,
    });

    const { result: updateResult } = renderHook(() => useUpdateConta(), { wrapper });
    await updateResult.current.mutateAsync({ id: 1, descricao: 'Nubank', observacoes: 'Atualizada' });

    const { result: deleteResult } = renderHook(() => useDeleteConta(), { wrapper });
    await deleteResult.current.mutateAsync(1);

    assertChamadasCrud(extrairChamadasFetch(), API_ENDPOINTS.CONTAS, '/api/v1/contas', 1, key);
  });

  it('deve usar /api/v1/categorias em query e mutações de useCategorias', async () => {
    const key = '22222222-2222-4222-8222-222222222222';
    const wrapper = createWrapper();
    const { result: listResult } = renderHook(() => useCategorias(), { wrapper });
    await waitFor(() => expect(listResult.current.isSuccess).toBe(true));

    const { result: createResult } = renderHook(() => useCreateCategoria(), { wrapper });
    await createResult.current.mutateAsync({
      data: { descricao: 'Alimentação', observacoes: 'Geral' },
      idempotencyKey: key,
    });

    const { result: updateResult } = renderHook(() => useUpdateCategoria(), { wrapper });
    await updateResult.current.mutateAsync({ id: 2, descricao: 'Alimentação', observacoes: 'Atualizada' });

    const { result: deleteResult } = renderHook(() => useDeleteCategoria(), { wrapper });
    await deleteResult.current.mutateAsync(2);

    assertChamadasCrud(extrairChamadasFetch(), API_ENDPOINTS.CATEGORIAS, '/api/v1/categorias', 2, key);
  });

  it('deve usar /api/v1/despesas-fixas em query e mutações de useDespesasFixas', async () => {
    const key = '33333333-3333-4333-8333-333333333333';
    const wrapper = createWrapper();
    const { result: listResult } = renderHook(() => useDespesasFixas(), { wrapper });
    await waitFor(() => expect(listResult.current.isSuccess).toBe(true));

    const { result: createResult } = renderHook(() => useCreateDespesaFixa(), { wrapper });
    await createResult.current.mutateAsync({
      data: {
        descricao: 'Aluguel',
        valor: 1500,
        conta: { id: 1 },
        categoria: { id: 2 },
        observacoes: '',
      },
      idempotencyKey: key,
    });

    const { result: updateResult } = renderHook(() => useUpdateDespesaFixa(), { wrapper });
    await updateResult.current.mutateAsync({
      id: 3,
      descricao: 'Aluguel',
      valor: 1600,
      conta: { id: 1 },
      categoria: { id: 2 },
      observacoes: '',
    });

    const { result: deleteResult } = renderHook(() => useDeleteDespesaFixa(), { wrapper });
    await deleteResult.current.mutateAsync(3);

    assertChamadasCrud(extrairChamadasFetch(), API_ENDPOINTS.DESPESAS_FIXAS, '/api/v1/despesas-fixas', 3, key);
  });

  it('deve usar /api/v1/despesas-variaveis em query e mutações de useDespesasVariaveis', async () => {
    const key = '44444444-4444-4444-8444-444444444444';
    const wrapper = createWrapper();
    const { result: listResult } = renderHook(() => useDespesasVariaveis(), { wrapper });
    await waitFor(() => expect(listResult.current.isSuccess).toBe(true));

    const { result: createResult } = renderHook(() => useCreateDespesaVariavel(), { wrapper });
    await createResult.current.mutateAsync({
      data: {
        descricao: 'Mercado',
        valorParcela: 200,
        quantidadeParcelas: 1,
        dataInicio: '2026-09-01',
        conta: { id: 1 },
        categoria: { id: 2 },
      },
      idempotencyKey: key,
    });

    const { result: updateResult } = renderHook(() => useUpdateDespesaVariavel(), { wrapper });
    await updateResult.current.mutateAsync({
      id: 4,
      descricao: 'Mercado',
      valorParcela: 250,
      quantidadeParcelas: 1,
      dataInicio: '2026-09-01',
      conta: { id: 1 },
      categoria: { id: 2 },
    });

    const { result: deleteResult } = renderHook(() => useDeleteDespesaVariavel(), { wrapper });
    await deleteResult.current.mutateAsync(4);

    assertChamadasCrud(extrairChamadasFetch(), API_ENDPOINTS.DESPESAS_VARIAVEIS, '/api/v1/despesas-variaveis', 4, key);
  });

  it('deve usar /api/v1/receitas-fixas em query e mutações de useReceitasFixas', async () => {
    const key = '55555555-5555-4555-8555-555555555555';
    const wrapper = createWrapper();
    const { result: listResult } = renderHook(() => useReceitasFixas(), { wrapper });
    await waitFor(() => expect(listResult.current.isSuccess).toBe(true));

    const { result: createResult } = renderHook(() => useCreateReceitaFixa(), { wrapper });
    await createResult.current.mutateAsync({
      data: {
        descricao: 'Salário',
        valor: 5000,
        conta: { id: 1 },
        categoria: { id: 2 },
        observacoes: '',
      },
      idempotencyKey: key,
    });

    const { result: updateResult } = renderHook(() => useUpdateReceitaFixa(), { wrapper });
    await updateResult.current.mutateAsync({
      id: 5,
      descricao: 'Salário',
      valor: 5500,
      conta: { id: 1 },
      categoria: { id: 2 },
      observacoes: '',
    });

    const { result: deleteResult } = renderHook(() => useDeleteReceitaFixa(), { wrapper });
    await deleteResult.current.mutateAsync(5);

    assertChamadasCrud(extrairChamadasFetch(), API_ENDPOINTS.RECEITAS_FIXAS, '/api/v1/receitas-fixas', 5, key);
  });

  it('deve usar /api/v1/receitas-variaveis em query e mutações de useReceitasVariaveis', async () => {
    const key = '66666666-6666-4666-8666-666666666666';
    const wrapper = createWrapper();
    const { result: listResult } = renderHook(() => useReceitasVariaveis(), { wrapper });
    await waitFor(() => expect(listResult.current.isSuccess).toBe(true));

    const { result: createResult } = renderHook(() => useCreateReceitaVariavel(), { wrapper });
    await createResult.current.mutateAsync({
      data: {
        descricao: 'Freelance',
        valorParcela: 1200,
        quantidadeParcelas: 1,
        dataInicio: '2026-09-01',
        conta: { id: 1 },
        categoria: { id: 2 },
      },
      idempotencyKey: key,
    });

    const { result: updateResult } = renderHook(() => useUpdateReceitaVariavel(), { wrapper });
    await updateResult.current.mutateAsync({
      id: 6,
      descricao: 'Freelance',
      valorParcela: 1400,
      quantidadeParcelas: 1,
      dataInicio: '2026-09-01',
      conta: { id: 1 },
      categoria: { id: 2 },
    });

    const { result: deleteResult } = renderHook(() => useDeleteReceitaVariavel(), { wrapper });
    await deleteResult.current.mutateAsync(6);

    assertChamadasCrud(extrairChamadasFetch(), API_ENDPOINTS.RECEITAS_VARIAVEIS, '/api/v1/receitas-variaveis', 6, key);
  });

  it('deve usar /api/v1/consolidacao/por-conta e /api/v1/consolidacao/por-categoria nos hooks de consolidação e não disparar fetch com mesAno null', async () => {
    globalThis.fetch = vi.fn().mockResolvedValue({
      ok: true,
      status: 200,
      headers: new Headers({ 'content-type': 'application/json' }),
      text: async () => JSON.stringify({ receitas: [], despesas: [] }),
    } as Response);

    const wrapper = createWrapper();
    renderHook(() => useConsolidacao(null), { wrapper });
    renderHook(() => useConsolidacaoCategoria(null), { wrapper });

    expect(globalThis.fetch).not.toHaveBeenCalled();

    const { result: porConta } = renderHook(() => useConsolidacao('2026-09'), { wrapper });
    const { result: porCategoria } = renderHook(() => useConsolidacaoCategoria('2026-09'), { wrapper });

    await waitFor(() => {
      expect(porConta.current.isSuccess).toBe(true);
      expect(porCategoria.current.isSuccess).toBe(true);
    });

    const calls = extrairChamadasFetch();
    expect(calls).toContainEqual([`${API_ENDPOINTS.CONSOLIDACAO_POR_CONTA}?mesAno=2026-09`, 'GET']);
    expect(calls).toContainEqual([`${API_ENDPOINTS.CONSOLIDACAO_POR_CATEGORIA}?mesAno=2026-09`, 'GET']);
    expect(calls).toContainEqual(['/api/v1/consolidacao/por-conta?mesAno=2026-09', 'GET']);
    expect(calls).toContainEqual(['/api/v1/consolidacao/por-categoria?mesAno=2026-09', 'GET']);
  });

  it('não envia Idempotency-Key em POST /api/v1/auth/logout', async () => {
    await apiClient.post(API_ENDPOINTS.AUTH.LOGOUT, undefined, { skipUnauthorizedHandler: true });

    const fetchMock = globalThis.fetch as ReturnType<typeof vi.fn>;
    expect(fetchMock).toHaveBeenCalledTimes(1);
    const [url, init] = fetchMock.mock.calls[0] as [string, RequestInit];
    expect(url).toBe('/api/v1/auth/logout');
    expect(init.method).toBe('POST');
    expect((init.headers as Headers).get('Idempotency-Key')).toBeNull();
  });
});
