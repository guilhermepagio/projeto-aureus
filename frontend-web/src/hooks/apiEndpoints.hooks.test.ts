import React from 'react';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { cleanup, fireEvent, render, renderHook, screen, waitFor } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import toast from 'react-hot-toast';
import { API_ENDPOINTS } from '../services/apiEndpoints';
import apiClient, { ApiError } from '../services/apiClient';
import { useAuthStore } from '../store/authStore';
import Header from '../components/Header/Header';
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
    expectedIdempotencyKey: string,
    expectedCreateBody: Record<string, unknown>
  ) => {
    for (const target of [endpoint, literalPath]) {
      expect(calls).toContainEqual([target, 'GET']);
      expect(calls).toContainEqual([target, 'POST']);
      expect(calls).toContainEqual([`${target}/${id}`, 'PUT']);
      expect(calls).toContainEqual([`${target}/${id}`, 'DELETE']);
    }

    const fetchMock = globalThis.fetch as ReturnType<typeof vi.fn>;
    // 1 GET inicial + 3 mutações (POST, PUT, DELETE) + 3 refetches de invalidação de useQuery
    expect(fetchMock).toHaveBeenCalledTimes(7);
    expect(calls.filter(([, method]) => method === 'GET')).toHaveLength(4);
    expect(calls.filter(([, method]) => method === 'POST')).toHaveLength(1);
    expect(calls.filter(([, method]) => method === 'PUT')).toHaveLength(1);
    expect(calls.filter(([, method]) => method === 'DELETE')).toHaveLength(1);
    for (const [, init] of fetchMock.mock.calls) {
      const reqInit = init as RequestInit | undefined;
      const method = reqInit?.method ?? 'GET';
      expect(reqInit?.headers).toBeInstanceOf(Headers);
      const headers = reqInit?.headers as Headers;
      if (method === 'POST') {
        expect(headers.get('Idempotency-Key')).toBe(expectedIdempotencyKey);
        const parsedBody = JSON.parse(String(reqInit?.body));
        expect(parsedBody).toEqual(expectedCreateBody);
        expect(parsedBody).not.toHaveProperty('idempotencyKey');
        expect(parsedBody).not.toHaveProperty('data');
      } else {
        expect(headers.get('Idempotency-Key')).toBeNull();
      }
    }
  };

  beforeEach(() => {
    vi.clearAllMocks();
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
    const invalidateSpy = vi.spyOn(queryClient, 'invalidateQueries');
    const wrapper = createWrapper();
    const { result: listResult } = renderHook(() => useContas(), { wrapper });
    await waitFor(() => expect(listResult.current.isSuccess).toBe(true));

    const createData = { descricao: 'Nubank', observacoes: 'Principal' };
    const { result: createResult } = renderHook(() => useCreateConta(), { wrapper });
    await createResult.current.mutateAsync({
      data: createData,
      idempotencyKey: key,
    });

    const { result: updateResult } = renderHook(() => useUpdateConta(), { wrapper });
    await updateResult.current.mutateAsync({ id: 1, descricao: 'Nubank', observacoes: 'Atualizada' });

    const { result: deleteResult } = renderHook(() => useDeleteConta(), { wrapper });
    await deleteResult.current.mutateAsync(1);

    assertChamadasCrud(extrairChamadasFetch(), API_ENDPOINTS.CONTAS, '/api/v1/contas', 1, key, createData);
    expect(invalidateSpy).toHaveBeenCalledWith({ queryKey: ['contas'] });
    expect(invalidateSpy).toHaveBeenCalledWith({ queryKey: ['consolidacao'] });
    expect(toast.success).toHaveBeenNthCalledWith(1, 'Conta criada com sucesso!');
    expect(toast.success).toHaveBeenNthCalledWith(2, 'Conta atualizada com sucesso!');
    expect(toast.success).toHaveBeenNthCalledWith(3, 'Conta excluída com sucesso!');
  });

  it('deve usar /api/v1/categorias em query e mutações de useCategorias', async () => {
    const key = '22222222-2222-4222-8222-222222222222';
    const invalidateSpy = vi.spyOn(queryClient, 'invalidateQueries');
    const wrapper = createWrapper();
    const { result: listResult } = renderHook(() => useCategorias(), { wrapper });
    await waitFor(() => expect(listResult.current.isSuccess).toBe(true));

    const createData = { descricao: 'Alimentação', observacoes: 'Geral' };
    const { result: createResult } = renderHook(() => useCreateCategoria(), { wrapper });
    await createResult.current.mutateAsync({
      data: createData,
      idempotencyKey: key,
    });

    const { result: updateResult } = renderHook(() => useUpdateCategoria(), { wrapper });
    await updateResult.current.mutateAsync({ id: 2, descricao: 'Alimentação', observacoes: 'Atualizada' });

    const { result: deleteResult } = renderHook(() => useDeleteCategoria(), { wrapper });
    await deleteResult.current.mutateAsync(2);

    assertChamadasCrud(extrairChamadasFetch(), API_ENDPOINTS.CATEGORIAS, '/api/v1/categorias', 2, key, createData);
    expect(invalidateSpy).toHaveBeenCalledWith({ queryKey: ['categorias'] });
    expect(invalidateSpy).toHaveBeenCalledWith({ queryKey: ['consolidacao'] });
    expect(toast.success).toHaveBeenNthCalledWith(1, 'Categoria criada com sucesso!');
    expect(toast.success).toHaveBeenNthCalledWith(2, 'Categoria atualizada com sucesso!');
    expect(toast.success).toHaveBeenNthCalledWith(3, 'Categoria excluída com sucesso!');
  });

  it('deve usar /api/v1/despesas-fixas em query e mutações de useDespesasFixas', async () => {
    const key = '33333333-3333-4333-8333-333333333333';
    const invalidateSpy = vi.spyOn(queryClient, 'invalidateQueries');
    const wrapper = createWrapper();
    const { result: listResult } = renderHook(() => useDespesasFixas(), { wrapper });
    await waitFor(() => expect(listResult.current.isSuccess).toBe(true));

    const createData = {
      descricao: 'Aluguel',
      valor: 1500,
      conta: { id: 1 },
      categoria: { id: 2 },
      observacoes: '',
    };
    const { result: createResult } = renderHook(() => useCreateDespesaFixa(), { wrapper });
    await createResult.current.mutateAsync({
      data: createData,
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

    assertChamadasCrud(extrairChamadasFetch(), API_ENDPOINTS.DESPESAS_FIXAS, '/api/v1/despesas-fixas', 3, key, createData);
    expect(invalidateSpy).toHaveBeenCalledWith({ queryKey: ['despesas-fixas'] });
    expect(invalidateSpy).toHaveBeenCalledWith({ queryKey: ['consolidacao'] });
    expect(toast.success).toHaveBeenNthCalledWith(1, 'Despesa fixa criada com sucesso!');
    expect(toast.success).toHaveBeenNthCalledWith(2, 'Despesa fixa atualizada com sucesso!');
    expect(toast.success).toHaveBeenNthCalledWith(3, 'Despesa fixa excluída com sucesso!');
  });

  it('deve usar /api/v1/despesas-variaveis em query e mutações de useDespesasVariaveis', async () => {
    const key = '44444444-4444-4444-8444-444444444444';
    const invalidateSpy = vi.spyOn(queryClient, 'invalidateQueries');
    const wrapper = createWrapper();
    const { result: listResult } = renderHook(() => useDespesasVariaveis(), { wrapper });
    await waitFor(() => expect(listResult.current.isSuccess).toBe(true));

    const createData = {
      descricao: 'Mercado',
      valorParcela: 200,
      quantidadeParcelas: 1,
      dataInicio: '2026-09-01',
      conta: { id: 1 },
      categoria: { id: 2 },
    };
    const { result: createResult } = renderHook(() => useCreateDespesaVariavel(), { wrapper });
    await createResult.current.mutateAsync({
      data: createData,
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

    assertChamadasCrud(extrairChamadasFetch(), API_ENDPOINTS.DESPESAS_VARIAVEIS, '/api/v1/despesas-variaveis', 4, key, createData);
    expect(invalidateSpy).toHaveBeenCalledWith({ queryKey: ['despesas-variaveis'] });
    expect(invalidateSpy).toHaveBeenCalledWith({ queryKey: ['consolidacao'] });
    expect(toast.success).toHaveBeenNthCalledWith(1, 'Despesa variável criada com sucesso!');
    expect(toast.success).toHaveBeenNthCalledWith(2, 'Despesa variável atualizada com sucesso!');
    expect(toast.success).toHaveBeenNthCalledWith(3, 'Despesa variável excluída com sucesso!');
  });

  it('deve usar /api/v1/receitas-fixas em query e mutações de useReceitasFixas', async () => {
    const key = '55555555-5555-4555-8555-555555555555';
    const invalidateSpy = vi.spyOn(queryClient, 'invalidateQueries');
    const wrapper = createWrapper();
    const { result: listResult } = renderHook(() => useReceitasFixas(), { wrapper });
    await waitFor(() => expect(listResult.current.isSuccess).toBe(true));

    const createData = {
      descricao: 'Salário',
      valor: 5000,
      conta: { id: 1 },
      categoria: { id: 2 },
      observacoes: '',
    };
    const { result: createResult } = renderHook(() => useCreateReceitaFixa(), { wrapper });
    await createResult.current.mutateAsync({
      data: createData,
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

    assertChamadasCrud(extrairChamadasFetch(), API_ENDPOINTS.RECEITAS_FIXAS, '/api/v1/receitas-fixas', 5, key, createData);
    expect(invalidateSpy).toHaveBeenCalledWith({ queryKey: ['receitas-fixas'] });
    expect(invalidateSpy).toHaveBeenCalledWith({ queryKey: ['consolidacao'] });
    expect(toast.success).toHaveBeenNthCalledWith(1, 'Receita fixa criada com sucesso!');
    expect(toast.success).toHaveBeenNthCalledWith(2, 'Receita fixa atualizada com sucesso!');
    expect(toast.success).toHaveBeenNthCalledWith(3, 'Receita fixa excluída com sucesso!');
  });

  it('deve usar /api/v1/receitas-variaveis em query e mutações de useReceitasVariaveis', async () => {
    const key = '66666666-6666-4666-8666-666666666666';
    const invalidateSpy = vi.spyOn(queryClient, 'invalidateQueries');
    const wrapper = createWrapper();
    const { result: listResult } = renderHook(() => useReceitasVariaveis(), { wrapper });
    await waitFor(() => expect(listResult.current.isSuccess).toBe(true));

    const createData = {
      descricao: 'Freelance',
      valorParcela: 1200,
      quantidadeParcelas: 1,
      dataInicio: '2026-09-01',
      conta: { id: 1 },
      categoria: { id: 2 },
    };
    const { result: createResult } = renderHook(() => useCreateReceitaVariavel(), { wrapper });
    await createResult.current.mutateAsync({
      data: createData,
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

    assertChamadasCrud(extrairChamadasFetch(), API_ENDPOINTS.RECEITAS_VARIAVEIS, '/api/v1/receitas-variaveis', 6, key, createData);
    expect(invalidateSpy).toHaveBeenCalledWith({ queryKey: ['receitas-variaveis'] });
    expect(invalidateSpy).toHaveBeenCalledWith({ queryKey: ['consolidacao'] });
    expect(toast.success).toHaveBeenNthCalledWith(1, 'Receita variável criada com sucesso!');
    expect(toast.success).toHaveBeenNthCalledWith(2, 'Receita variável atualizada com sucesso!');
    expect(toast.success).toHaveBeenNthCalledWith(3, 'Receita variável excluída com sucesso!');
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

  it('não envia Idempotency-Key em POST /api/v1/auth/logout via apiClient nem pelo fluxo do Header', async () => {
    await apiClient.post(API_ENDPOINTS.AUTH.LOGOUT, undefined, { skipUnauthorizedHandler: true });

    const fetchMock = globalThis.fetch as ReturnType<typeof vi.fn>;
    expect(fetchMock).toHaveBeenCalledTimes(1);
    const [url, init] = fetchMock.mock.calls[0] as [string, RequestInit];
    expect(url).toBe('/api/v1/auth/logout');
    expect(init.method).toBe('POST');
    expect(init.headers).toBeInstanceOf(Headers);
    expect((init.headers as Headers).get('Idempotency-Key')).toBeNull();

    fetchMock.mockClear();

    render(
      React.createElement(
        QueryClientProvider,
        { client: queryClient },
        React.createElement(MemoryRouter, null, React.createElement(Header, null))
      )
    );

    fireEvent.click(screen.getByRole('button', { name: /menu do usuário/i }));
    fireEvent.click(screen.getByRole('menuitem', { name: /sair/i }));

    await waitFor(() => {
      expect(fetchMock).toHaveBeenCalledTimes(1);
    });
    const [headerUrl, headerInit] = fetchMock.mock.calls[0] as [string, RequestInit];
    expect(headerUrl).toBe('/api/v1/auth/logout');
    expect(headerInit.method).toBe('POST');
    expect(headerInit.headers).toBeInstanceOf(Headers);
    expect((headerInit.headers as Headers).get('Idempotency-Key')).toBeNull();
  });

  it.each([
    ['useCreateConta', () => useCreateConta(), { descricao: 'Conta', observacoes: '' }],
    ['useCreateCategoria', () => useCreateCategoria(), { descricao: 'Cat', observacoes: '' }],
    [
      'useCreateDespesaFixa',
      () => useCreateDespesaFixa(),
      { descricao: 'DF', valor: 10, conta: { id: 1 }, categoria: { id: 2 }, observacoes: '' },
    ],
    [
      'useCreateDespesaVariavel',
      () => useCreateDespesaVariavel(),
      { descricao: 'DV', valorParcela: 10, quantidadeParcelas: 1, dataInicio: '2026-09-01', conta: { id: 1 }, categoria: { id: 2 } },
    ],
    [
      'useCreateReceitaFixa',
      () => useCreateReceitaFixa(),
      { descricao: 'RF', valor: 10, conta: { id: 1 }, categoria: { id: 2 }, observacoes: '' },
    ],
    [
      'useCreateReceitaVariavel',
      () => useCreateReceitaVariavel(),
      { descricao: 'RV', valorParcela: 10, quantidadeParcelas: 1, dataInicio: '2026-09-01', conta: { id: 1 }, categoria: { id: 2 } },
    ],
  ])(
    '%s propaga ApiError, dispara toast.error, não invalida queries e não retenta automaticamente em falhas 0/408/409/422/500',
    async (_name, useCreateHook, data) => {
      const scenarios: Array<{ status: number; setupFetch: () => void; message: string }> = [
        {
          status: 0,
          message: 'Failed to fetch',
          setupFetch: () => {
            globalThis.fetch = vi.fn().mockRejectedValueOnce(new TypeError('Failed to fetch'));
          },
        },
        {
          status: 408,
          message: 'Timeout na requisição',
          setupFetch: () => {
            globalThis.fetch = vi.fn().mockResolvedValueOnce({
              ok: false,
              status: 408,
              statusText: 'Request Timeout',
              headers: new Headers({ 'content-type': 'application/json' }),
              text: async () => JSON.stringify({ message: 'Timeout na requisição' }),
            } as Response);
          },
        },
        {
          status: 409,
          message: 'Requisição em processamento',
          setupFetch: () => {
            globalThis.fetch = vi.fn().mockResolvedValueOnce({
              ok: false,
              status: 409,
              statusText: 'Conflict',
              headers: new Headers({ 'content-type': 'application/json' }),
              text: async () => JSON.stringify({ message: 'Requisição em processamento' }),
            } as Response);
          },
        },
        {
          status: 422,
          message: 'Payload divergente',
          setupFetch: () => {
            globalThis.fetch = vi.fn().mockResolvedValueOnce({
              ok: false,
              status: 422,
              statusText: 'Unprocessable Content',
              headers: new Headers({ 'content-type': 'application/json' }),
              text: async () => JSON.stringify({ message: 'Payload divergente' }),
            } as Response);
          },
        },
        {
          status: 500,
          message: 'Erro interno',
          setupFetch: () => {
            globalThis.fetch = vi.fn().mockResolvedValueOnce({
              ok: false,
              status: 500,
              statusText: 'Internal Server Error',
              headers: new Headers({ 'content-type': 'application/json' }),
              text: async () => JSON.stringify({ message: 'Erro interno' }),
            } as Response);
          },
        },
      ];

      for (const scenario of scenarios) {
        vi.clearAllMocks();
        // QueryClient padrão (sem mutations.retry override) para comprovar ausência de retentativa automática
        const defaultClient = new QueryClient();
        const invalidateSpy = vi.spyOn(defaultClient, 'invalidateQueries');
        const defaultWrapper = ({ children }: { children: React.ReactNode }) =>
          React.createElement(QueryClientProvider, { client: defaultClient }, children);

        scenario.setupFetch();
        const { result } = renderHook(() => useCreateHook(), { wrapper: defaultWrapper });

        let caught: unknown;
        try {
          await result.current.mutateAsync({
            data: data as never,
            idempotencyKey: '77777777-7777-4777-8777-777777777777',
          });
        } catch (err) {
          caught = err;
        }

        expect(caught).toBeInstanceOf(ApiError);
        expect((caught as ApiError).status).toBe(scenario.status);
        expect((caught as ApiError).message).toBe(scenario.message);
        expect(globalThis.fetch).toHaveBeenCalledTimes(1);
        expect(toast.error).toHaveBeenCalledWith(scenario.message);
        expect(toast.success).not.toHaveBeenCalled();
        expect(invalidateSpy).not.toHaveBeenCalled();

        defaultClient.clear();
      }
    }
  );
});
