/**
 * @vitest-environment jsdom
 */
import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest';
import { apiClient, ApiError, getCsrfToken, setUnauthorizedHandler } from './apiClient';

describe('apiClient', () => {
  const originalFetch = globalThis.fetch;

  beforeEach(() => {
    vi.restoreAllMocks();
    document.cookie = '';
    setUnauthorizedHandler(null);
  });

  afterEach(() => {
    globalThis.fetch = originalFetch;
    document.cookie = '';
    setUnauthorizedHandler(null);
    vi.unstubAllGlobals();
  });

  it('deve realizar requisição GET com sucesso e retornar JSON parseado', async () => {
    const mockData = [{ id: 1, descricao: 'Conta Corrente' }];
    globalThis.fetch = vi.fn().mockResolvedValue({
      ok: true,
      status: 200,
      headers: new Headers({ 'content-type': 'application/json' }),
      text: async () => JSON.stringify(mockData),
    });

    const result = await apiClient.get('/api/v1/contas');

    expect(result).toEqual(mockData);
    expect(globalThis.fetch).toHaveBeenCalledWith(
      '/api/v1/contas',
      expect.objectContaining({
        method: 'GET',
        credentials: 'same-origin',
      })
    );
    const callHeaders = (globalThis.fetch as any).mock.calls[0][1].headers as Headers;
    expect(callHeaders.get('Accept')).toBe('application/json');
  });

  it('deve ler cookie CSRF mesmo sem espaço após ponto-e-vírgula', () => {
    Object.defineProperty(document, 'cookie', {
      writable: true,
      configurable: true,
      value: 'foo=bar;XSRF-TOKEN=no-space-token;baz=qux',
    });
    expect(getCsrfToken()).toBe('no-space-token');
  });

  it('deve injetar automaticamente o cabeçalho X-XSRF-TOKEN em mutações (POST, PUT, DELETE)', async () => {
    document.cookie = 'XSRF-TOKEN=test-csrf-token-123; path=/';
    expect(getCsrfToken()).toBe('test-csrf-token-123');

    globalThis.fetch = vi.fn().mockResolvedValue({
      ok: true,
      status: 200,
      headers: new Headers({ 'content-type': 'application/json' }),
      text: async () => JSON.stringify({ id: 1 }),
    });

    const body = { descricao: 'Nova Conta' };
    await apiClient.post('/api/v1/contas', body);

    expect(globalThis.fetch).toHaveBeenCalledWith(
      '/api/v1/contas',
      expect.objectContaining({
        method: 'POST',
        body: JSON.stringify(body),
        headers: expect.any(Headers),
        credentials: 'same-origin',
      })
    );

    const callHeaders = (globalThis.fetch as any).mock.calls[0][1].headers as Headers;
    expect(callHeaders.get('X-XSRF-TOKEN')).toBe('test-csrf-token-123');
    expect(callHeaders.get('Content-Type')).toBe('application/json');
    expect(callHeaders.get('Accept')).toBe('application/json');
  });

  it('deve realizar requisição PUT com corpo JSON, Content-Type e X-XSRF-TOKEN', async () => {
    document.cookie = 'XSRF-TOKEN=put-token-xyz; path=/';

    globalThis.fetch = vi.fn().mockResolvedValue({
      ok: true,
      status: 200,
      headers: new Headers({ 'content-type': 'application/json' }),
      text: async () => JSON.stringify({ id: 1, descricao: 'Conta Atualizada' }),
    });

    const body = { id: 1, descricao: 'Conta Atualizada' };
    const result = await apiClient.put('/api/v1/contas/1', body);

    expect(result).toEqual({ id: 1, descricao: 'Conta Atualizada' });
    expect(globalThis.fetch).toHaveBeenCalledWith(
      '/api/v1/contas/1',
      expect.objectContaining({
        method: 'PUT',
        body: JSON.stringify(body),
        credentials: 'same-origin',
      })
    );

    const callHeaders = (globalThis.fetch as any).mock.calls[0][1].headers as Headers;
    expect(callHeaders.get('X-XSRF-TOKEN')).toBe('put-token-xyz');
    expect(callHeaders.get('Content-Type')).toBe('application/json');
  });

  it('não deve injetar cabeçalho X-XSRF-TOKEN em requisições GET mesmo com cookie presente', async () => {
    document.cookie = 'XSRF-TOKEN=test-csrf-token-123; path=/';

    globalThis.fetch = vi.fn().mockResolvedValue({
      ok: true,
      status: 200,
      headers: new Headers({ 'content-type': 'application/json' }),
      text: async () => JSON.stringify([]),
    });

    await apiClient.get('/api/v1/contas');

    const callHeaders = (globalThis.fetch as any).mock.calls[0][1].headers as Headers;
    expect(callHeaders.get('X-XSRF-TOKEN')).toBeNull();
  });

  it('deve suportar chamadas DELETE com status 204 e cabeçalho CSRF', async () => {
    document.cookie = 'XSRF-TOKEN=delete-token; path=/';

    globalThis.fetch = vi.fn().mockResolvedValue({
      ok: true,
      status: 204,
      headers: new Headers(),
      text: async () => '',
    });

    const result = await apiClient.delete('/api/v1/contas/1');

    expect(result).toBeUndefined();
    const callHeaders = (globalThis.fetch as any).mock.calls[0][1].headers as Headers;
    expect(callHeaders.get('X-XSRF-TOKEN')).toBe('delete-token');
  });

  it('deve extrair errors[0].defaultMessage da resposta de erro da API', async () => {
    const errorPayload = {
      timestamp: '2026-09-27T12:00:00Z',
      status: 400,
      error: 'Bad Request',
      message: 'Erro de validação nos campos informados',
      errors: [
        { field: 'descricao', defaultMessage: 'Descrição é obrigatória' }
      ]
    };

    globalThis.fetch = vi.fn().mockResolvedValue({
      ok: false,
      status: 400,
      statusText: 'Bad Request',
      headers: new Headers({ 'content-type': 'application/json' }),
      text: async () => JSON.stringify(errorPayload),
    });

    await expect(apiClient.post('/api/v1/contas', {})).rejects.toThrow('Descrição é obrigatória');

    try {
      await apiClient.post('/api/v1/contas', {});
    } catch (err) {
      expect(err).toBeInstanceOf(ApiError);
      const apiErr = err as ApiError;
      expect(apiErr.status).toBe(400);
      expect(apiErr.data).toEqual(errorPayload);
    }
  });

  it('deve extrair erro a partir de fieldErrors quando errors estiver ausente', async () => {
    const errorPayload = {
      timestamp: '2026-09-27T12:00:00Z',
      status: 400,
      error: 'Bad Request',
      message: 'Erro de validação nos campos informados',
      fieldErrors: {
        descricao: 'A descrição da conta é um campo obrigatório'
      }
    };

    globalThis.fetch = vi.fn().mockResolvedValue({
      ok: false,
      status: 400,
      statusText: 'Bad Request',
      headers: new Headers({ 'content-type': 'application/json' }),
      text: async () => JSON.stringify(errorPayload),
    });

    await expect(apiClient.post('/api/v1/contas', {})).rejects.toThrow(
      'A descrição da conta é um campo obrigatório'
    );
  });

  it('deve extrair message da resposta de erro quando errors e fieldErrors estiverem ausentes', async () => {
    const errorPayload = {
      timestamp: '2026-09-27T12:00:00Z',
      status: 400,
      error: 'Bad Request',
      message: 'Não é possível realizar a operação devido a vínculos ativos ou restrições de integridade.',
    };

    globalThis.fetch = vi.fn().mockResolvedValue({
      ok: false,
      status: 400,
      statusText: 'Bad Request',
      headers: new Headers({ 'content-type': 'application/json' }),
      text: async () => JSON.stringify(errorPayload),
    });

    await expect(apiClient.delete('/api/v1/contas/1')).rejects.toThrow(
      'Não é possível realizar a operação devido a vínculos ativos ou restrições de integridade.'
    );
  });

  it('deve extrair error da resposta quando message e errors estiverem ausentes', async () => {
    const errorPayload = {
      timestamp: '2026-09-27T12:00:00Z',
      status: 404,
      error: 'Recurso não encontrado',
    };

    globalThis.fetch = vi.fn().mockResolvedValue({
      ok: false,
      status: 404,
      statusText: 'Not Found',
      headers: new Headers({ 'content-type': 'application/json' }),
      text: async () => JSON.stringify(errorPayload),
    });

    await expect(apiClient.get('/api/v1/contas/999')).rejects.toThrow('Recurso não encontrado');
  });

  it('deve utilizar fallback por status quando resposta não for JSON estruturado', async () => {
    globalThis.fetch = vi.fn().mockResolvedValue({
      ok: false,
      status: 500,
      statusText: 'Internal Server Error',
      headers: new Headers({ 'content-type': 'text/plain' }),
      text: async () => 'Falha geral do servidor',
    });

    await expect(apiClient.get('/api/v1/contas')).rejects.toThrow('Falha geral do servidor');
  });

  it('deve sanitizar resposta de erro com corpo HTML e utilizar mensagem de fallback', async () => {
    globalThis.fetch = vi.fn().mockResolvedValue({
      ok: false,
      status: 502,
      statusText: 'Bad Gateway',
      headers: new Headers({ 'content-type': 'text/html' }),
      text: async () => '<html><body><h1>502 Bad Gateway</h1><p>Nginx error</p></body></html>',
    });

    await expect(apiClient.get('/api/v1/contas')).rejects.toThrow('Erro na requisição (502: Bad Gateway)');
  });

  it('deve lançar ApiError com status 200 quando resposta 200 contiver JSON malformado', async () => {
    globalThis.fetch = vi.fn().mockResolvedValue({
      ok: true,
      status: 200,
      headers: new Headers({ 'content-type': 'application/json' }),
      text: async () => 'malformed JSON {',
    });

    const promise = apiClient.get('/api/v1/contas');
    await expect(promise).rejects.toThrow('Resposta JSON inválida do servidor');

    try {
      await promise;
    } catch (err) {
      expect(err).toBeInstanceOf(ApiError);
      expect((err as ApiError).status).toBe(200);
    }
  });

  it('deve anexar parâmetros de busca (query string) à URL', async () => {
    globalThis.fetch = vi.fn().mockResolvedValue({
      ok: true,
      status: 200,
      headers: new Headers({ 'content-type': 'application/json' }),
      text: async () => JSON.stringify([]),
    });

    await apiClient.get('/api/v1/consolidacao/por-conta', {
      params: { mesAno: '2026-09', ativo: true, nulo: null }
    });

    expect(globalThis.fetch).toHaveBeenCalledWith(
      '/api/v1/consolidacao/por-conta?mesAno=2026-09&ativo=true',
      expect.anything()
    );
  });

  it('deve lançar ApiError com status 408 quando timeout for excedido', async () => {
    vi.useFakeTimers();

    globalThis.fetch = vi.fn().mockImplementation((_url, options) => {
      return new Promise((_resolve, reject) => {
        if (options?.signal) {
          options.signal.addEventListener('abort', () => {
            const err = new Error('The operation was aborted');
            err.name = 'AbortError';
            reject(err);
          });
        }
      });
    });

    const promise = apiClient.get('/api/v1/contas', { timeout: 1000 });

    vi.advanceTimersByTime(1001);

    await expect(promise).rejects.toThrow('Tempo limite da requisição excedido (1000ms)');

    try {
      await promise;
    } catch (err) {
      expect(err).toBeInstanceOf(ApiError);
      expect((err as ApiError).status).toBe(408);
    }

    vi.useRealTimers();
  });

  it('deve respeitar sinal de cancelamento externo (AbortSignal)', async () => {
    const controller = new AbortController();

    globalThis.fetch = vi.fn().mockImplementation((_url, options) => {
      return new Promise((_resolve, reject) => {
        if (options?.signal) {
          options.signal.addEventListener('abort', () => {
            const err = new Error('AbortError');
            err.name = 'AbortError';
            reject(err);
          });
        }
      });
    });

    const promise = apiClient.get('/api/v1/contas', { signal: controller.signal, timeout: 10000 });
    controller.abort();

    await expect(promise).rejects.toMatchObject({ name: 'AbortError' });
    await expect(promise).rejects.not.toBeInstanceOf(ApiError);
  });

  it('deve preservar motivo customizado de cancelamento no AbortSignal', async () => {
    const controller = new AbortController();
    const customReason = new Error('Operação cancelada pelo usuário');

    globalThis.fetch = vi.fn().mockImplementation((_url, options) => {
      return new Promise((_resolve, reject) => {
        if (options?.signal) {
          options.signal.addEventListener('abort', () => {
            reject(options.signal.reason);
          });
        }
      });
    });

    const promise = apiClient.get('/api/v1/contas', { signal: controller.signal, timeout: 10000 });
    controller.abort(customReason);

    await expect(promise).rejects.toThrow('Operação cancelada pelo usuário');
    await expect(promise).rejects.not.toBeInstanceOf(ApiError);
  });

  it('deve suportar método PATCH com serialização de corpo e cabeçalhos', async () => {
    document.cookie = 'XSRF-TOKEN=patch-token-val; path=/';
    const mockResponse = { id: 1, descricao: 'Atualizado' };

    globalThis.fetch = vi.fn().mockResolvedValue({
      ok: true,
      status: 200,
      headers: new Headers({ 'content-type': 'application/json' }),
      text: vi.fn().mockResolvedValue(JSON.stringify(mockResponse)),
    } as unknown as Response);

    const result = await apiClient.patch('/api/v1/contas/1', { descricao: 'Atualizado' });

    expect(globalThis.fetch).toHaveBeenCalledWith(
      '/api/v1/contas/1',
      expect.objectContaining({
        method: 'PATCH',
        body: JSON.stringify({ descricao: 'Atualizado' }),
        headers: expect.any(Headers),
      })
    );
    expect(result).toEqual(mockResponse);
  });

  it('não deve enviar cabeçalho X-XSRF-TOKEN para URLs externas absolutas', async () => {
    document.cookie = 'XSRF-TOKEN=secret-csrf; path=/';

    globalThis.fetch = vi.fn().mockResolvedValue({
      ok: true,
      status: 200,
      headers: new Headers({ 'content-type': 'application/json' }),
      text: vi.fn().mockResolvedValue('{}'),
    } as unknown as Response);

    await apiClient.post('https://external-service.com/api/webhook', { data: 1 });

    const fetchHeaders = (globalThis.fetch as any).mock.calls[0][1].headers as Headers;
    expect(fetchHeaders.has('X-XSRF-TOKEN')).toBe(false);
  });

  it('deve preservar âncora/hash e limpar separadores residuais na URL', async () => {
    globalThis.fetch = vi.fn().mockResolvedValue({
      ok: true,
      status: 200,
      headers: new Headers({ 'content-type': 'application/json' }),
      text: vi.fn().mockResolvedValue('[]'),
    } as unknown as Response);

    await apiClient.get('/api/v1/relatorio?#secao1', { params: { mesAno: '2026-09' } });

    expect(globalThis.fetch).toHaveBeenCalledWith(
      '/api/v1/relatorio?mesAno=2026-09#secao1',
      expect.anything()
    );
  });

  it('deve extrair primeira mensagem de erro quando fieldErrors contiver array de strings', async () => {
    const errorBody = {
      fieldErrors: {
        descricao: ['Descrição é obrigatória', 'Descrição deve ter no mínimo 3 caracteres'],
      },
    };

    globalThis.fetch = vi.fn().mockResolvedValue({
      ok: false,
      status: 400,
      statusText: 'Bad Request',
      headers: new Headers({ 'content-type': 'application/json' }),
      text: vi.fn().mockResolvedValue(JSON.stringify(errorBody)),
    } as unknown as Response);

    await expect(apiClient.get('/api/v1/contas')).rejects.toThrow('Descrição é obrigatória');
  });

  it.each([
    '/api/v1/contas',
    'https://app.example.test/api/v1/contas',
    'https://APP.EXAMPLE.TEST/api/v1/contas',
    'https://app.example.test:443/api/v1/contas',
  ])('deve invalidar a sessão em 401 para a URL local %s', async (url) => {
    vi.stubGlobal('window', { location: new URL('https://app.example.test/contas') });
    const unauthorizedSpy = vi.fn();
    setUnauthorizedHandler(unauthorizedSpy);

    const errorPayload = { message: 'Sessão expirada' };
    globalThis.fetch = vi.fn().mockResolvedValue({
      ok: false,
      status: 401,
      statusText: 'Unauthorized',
      headers: new Headers({ 'content-type': 'application/json' }),
      text: vi.fn().mockResolvedValue(JSON.stringify(errorPayload)),
    } as unknown as Response);

    await expect(apiClient.get(url)).rejects.toMatchObject({
      name: 'ApiError',
      status: 401,
      message: 'Sessão expirada',
      data: errorPayload,
    });
    expect(unauthorizedSpy).toHaveBeenCalledTimes(1);
  });

  it('deve invalidar a sessão antes de terminar a leitura do corpo de um 401', async () => {
    const unauthorizedSpy = vi.fn();
    setUnauthorizedHandler(unauthorizedSpy);

    let resolveBody!: (body: string) => void;
    const pendingBody = new Promise<string>((resolve) => {
      resolveBody = resolve;
    });
    const readBody = vi.fn(() => pendingBody);
    globalThis.fetch = vi.fn().mockResolvedValue({
      ok: false,
      status: 401,
      statusText: 'Unauthorized',
      text: readBody,
    } as unknown as Response);

    const result = apiClient.get('/api/v1/contas').catch((error: unknown) => error);
    try {
      await vi.waitFor(() => expect(readBody).toHaveBeenCalledTimes(1));
      expect(unauthorizedSpy).toHaveBeenCalledTimes(1);
    } finally {
      resolveBody(JSON.stringify({ message: 'Sessão expirada' }));
    }

    expect(await result).toBeInstanceOf(ApiError);
    expect(await result).toMatchObject({ status: 401, message: 'Sessão expirada' });
    expect(unauthorizedSpy).toHaveBeenCalledTimes(1);
  });

  it('deve preservar o status 401 se o timeout interromper a leitura do corpo', async () => {
    vi.useFakeTimers();
    try {
      const unauthorizedSpy = vi.fn();
      setUnauthorizedHandler(unauthorizedSpy);
      globalThis.fetch = vi.fn().mockImplementation(async (_url: string, options: RequestInit) => ({
        ok: false,
        status: 401,
        statusText: 'Unauthorized',
        text: () => new Promise<string>((_resolve, reject) => {
          options.signal?.addEventListener('abort', () => {
            reject(new DOMException('Aborted', 'AbortError'));
          }, { once: true });
        }),
      }));

      const result = apiClient.get('/api/v1/contas', { timeout: 1000 })
        .catch((error: unknown) => error);
      await vi.advanceTimersByTimeAsync(1000);

      expect(await result).toBeInstanceOf(ApiError);
      expect(await result).toMatchObject({ status: 401 });
      expect(unauthorizedSpy).toHaveBeenCalledTimes(1);
    } finally {
      vi.useRealTimers();
    }
  });

  it('não deve disparar handler de 401 quando backend responder com HTTP 403 (Forbidden)', async () => {
    const unauthorizedSpy = vi.fn();
    setUnauthorizedHandler(unauthorizedSpy);

    const errorPayload = { message: 'Acesso negado ao recurso' };
    globalThis.fetch = vi.fn().mockResolvedValue({
      ok: false,
      status: 403,
      statusText: 'Forbidden',
      headers: new Headers({ 'content-type': 'application/json' }),
      text: vi.fn().mockResolvedValue(JSON.stringify(errorPayload)),
    } as unknown as Response);

    await expect(apiClient.get('/api/v1/contas/1')).rejects.toThrow('Acesso negado ao recurso');
    expect(unauthorizedSpy).not.toHaveBeenCalled();

    try {
      await apiClient.get('/api/v1/contas/1');
    } catch (err) {
      expect(err).toBeInstanceOf(ApiError);
      expect((err as ApiError).status).toBe(403);
    }
  });

  it('não deve disparar handler de 401 quando backend responder com HTTP 404 (Not Found)', async () => {
    const unauthorizedSpy = vi.fn();
    setUnauthorizedHandler(unauthorizedSpy);

    const errorPayload = { message: 'Recurso inexistente' };
    globalThis.fetch = vi.fn().mockResolvedValue({
      ok: false,
      status: 404,
      statusText: 'Not Found',
      headers: new Headers({ 'content-type': 'application/json' }),
      text: vi.fn().mockResolvedValue(JSON.stringify(errorPayload)),
    } as unknown as Response);

    await expect(apiClient.get('/api/v1/contas/999')).rejects.toThrow('Recurso inexistente');
    expect(unauthorizedSpy).not.toHaveBeenCalled();

    try {
      await apiClient.get('/api/v1/contas/999');
    } catch (err) {
      expect(err).toBeInstanceOf(ApiError);
      expect((err as ApiError).status).toBe(404);
    }
  });

  it('não deve disparar handler de 401 quando backend responder com HTTP 400 (Bad Request)', async () => {
    const unauthorizedSpy = vi.fn();
    setUnauthorizedHandler(unauthorizedSpy);

    const errorPayload = { message: 'Dados inválidos' };
    globalThis.fetch = vi.fn().mockResolvedValue({
      ok: false,
      status: 400,
      statusText: 'Bad Request',
      headers: new Headers({ 'content-type': 'application/json' }),
      text: vi.fn().mockResolvedValue(JSON.stringify(errorPayload)),
    } as unknown as Response);

    await expect(apiClient.post('/api/v1/contas', {})).rejects.toThrow('Dados inválidos');
    expect(unauthorizedSpy).not.toHaveBeenCalled();

    try {
      await apiClient.post('/api/v1/contas', {});
    } catch (err) {
      expect(err).toBeInstanceOf(ApiError);
      expect((err as ApiError).status).toBe(400);
    }
  });

  it('não deve disparar handler de 401 quando backend responder com HTTP 500 (Internal Server Error)', async () => {
    const unauthorizedSpy = vi.fn();
    setUnauthorizedHandler(unauthorizedSpy);

    globalThis.fetch = vi.fn().mockResolvedValue({
      ok: false,
      status: 500,
      statusText: 'Internal Server Error',
      headers: new Headers({ 'content-type': 'text/plain' }),
      text: vi.fn().mockResolvedValue('Erro interno do servidor'),
    } as unknown as Response);

    await expect(apiClient.get('/api/v1/contas')).rejects.toThrow('Erro interno do servidor');
    expect(unauthorizedSpy).not.toHaveBeenCalled();

    try {
      await apiClient.get('/api/v1/contas');
    } catch (err) {
      expect(err).toBeInstanceOf(ApiError);
      expect((err as ApiError).status).toBe(500);
    }
  });

  it('não deve falhar se o handler de 401 estiver nulo ou desregistrado', async () => {
    setUnauthorizedHandler(null);

    globalThis.fetch = vi.fn().mockResolvedValue({
      ok: false,
      status: 401,
      statusText: 'Unauthorized',
      headers: new Headers({ 'content-type': 'application/json' }),
      text: vi.fn().mockResolvedValue(JSON.stringify({ message: 'Não autorizado' })),
    } as unknown as Response);

    await expect(apiClient.get('/api/v1/contas')).rejects.toThrow('Não autorizado');
  });

  it('deve continuar lançando ApiError normalmente se o handler de 401 lançar exceção', async () => {
    const throwingHandler = vi.fn().mockImplementation(() => {
      throw new Error('Falha no callback');
    });
    setUnauthorizedHandler(throwingHandler);

    globalThis.fetch = vi.fn().mockResolvedValue({
      ok: false,
      status: 401,
      statusText: 'Unauthorized',
      headers: new Headers({ 'content-type': 'application/json' }),
      text: vi.fn().mockResolvedValue(JSON.stringify({ message: 'Token expirado' })),
    } as unknown as Response);

    await expect(apiClient.get('/api/v1/contas')).rejects.toThrow('Token expirado');
    expect(throwingHandler).toHaveBeenCalledTimes(1);
  });

  it('não deve disparar handler de 401 quando skipUnauthorizedHandler for true', async () => {
    const unauthorizedSpy = vi.fn();
    setUnauthorizedHandler(unauthorizedSpy);

    globalThis.fetch = vi.fn().mockResolvedValue({
      ok: false,
      status: 401,
      statusText: 'Unauthorized',
      headers: new Headers({ 'content-type': 'application/json' }),
      text: vi.fn().mockResolvedValue(JSON.stringify({ message: 'Não autorizado' })),
    } as unknown as Response);

    await expect(apiClient.get('/api/v1/auth/me', { skipUnauthorizedHandler: true })).rejects.toThrow('Não autorizado');
    expect(unauthorizedSpy).not.toHaveBeenCalled();
  });

  it.each([
    'https://external-service.com/api/data',
    '//external-service.com/api/data',
    'HTTPS://external-service.com/api/data',
    'https://app.example.test.evil.test/api/data',
    'https://app.example.test@external-service.com/api/data',
    'https://app.example.test:444/api/data',
  ])('não deve invalidar a sessão em 401 para a URL externa %s', async (url) => {
    vi.stubGlobal('window', { location: new URL('https://app.example.test/contas') });
    const unauthorizedSpy = vi.fn();
    setUnauthorizedHandler(unauthorizedSpy);

    globalThis.fetch = vi.fn().mockResolvedValue({
      ok: false,
      status: 401,
      statusText: 'Unauthorized',
      headers: new Headers({ 'content-type': 'application/json' }),
      text: vi.fn().mockResolvedValue(JSON.stringify({ message: 'External 401' })),
    } as unknown as Response);

    await expect(apiClient.get(url)).rejects.toThrow('External 401');
    expect(unauthorizedSpy).not.toHaveBeenCalled();
  });

  it('deve registrar e disparar handler quando configurado via apiClient.setUnauthorizedHandler', async () => {
    const unauthorizedSpy = vi.fn();
    apiClient.setUnauthorizedHandler(unauthorizedSpy);

    globalThis.fetch = vi.fn().mockResolvedValue({
      ok: false,
      status: 401,
      statusText: 'Unauthorized',
      headers: new Headers({ 'content-type': 'application/json' }),
      text: vi.fn().mockResolvedValue(JSON.stringify({ message: 'Sessão expirada' })),
    } as unknown as Response);

    await expect(apiClient.get('/api/v1/contas')).rejects.toThrow('Sessão expirada');
    expect(unauthorizedSpy).toHaveBeenCalledTimes(1);
  });

  it('deve enviar cabeçalho Idempotency-Key em POST sem realizar retentativa automática em erro de rede (status 0) ou 500', async () => {
    document.cookie = 'XSRF-TOKEN=xsrf-idem; path=/';
    const key = '550e8400-e29b-41d4-a716-446655440000';

    globalThis.fetch = vi.fn().mockRejectedValue(new TypeError('Failed to fetch'));

    let caughtNetwork: unknown;
    try {
      await apiClient.post('/api/v1/contas', { descricao: 'Teste' }, { headers: { 'Idempotency-Key': key } });
    } catch (err) {
      caughtNetwork = err;
    }
    expect(caughtNetwork).toBeInstanceOf(ApiError);
    expect(caughtNetwork).toMatchObject({
      name: 'ApiError',
      status: 0,
      message: 'Failed to fetch',
    });

    expect(globalThis.fetch).toHaveBeenCalledTimes(1);
    const networkHeaders = (globalThis.fetch as any).mock.calls[0][1].headers as Headers;
    expect(networkHeaders.get('Idempotency-Key')).toBe(key);
    expect(networkHeaders.get('X-XSRF-TOKEN')).toBe('xsrf-idem');

    const errorBody500 = { message: 'Erro interno', error: 'INTERNAL_SERVER_ERROR' };
    globalThis.fetch = vi.fn().mockResolvedValue({
      ok: false,
      status: 500,
      statusText: 'Internal Server Error',
      headers: new Headers({ 'content-type': 'application/json' }),
      text: async () => JSON.stringify(errorBody500),
    });

    let caught500: unknown;
    try {
      await apiClient.post('/api/v1/contas', { descricao: 'Teste' }, { headers: { 'Idempotency-Key': key } });
    } catch (err) {
      caught500 = err;
    }
    expect(caught500).toBeInstanceOf(ApiError);
    expect(caught500).toMatchObject({
      name: 'ApiError',
      status: 500,
      message: 'Erro interno',
      data: errorBody500,
    });
    expect(globalThis.fetch).toHaveBeenCalledTimes(1);
    const serverHeaders = (globalThis.fetch as any).mock.calls[0][1].headers as Headers;
    expect(serverHeaders.get('Idempotency-Key')).toBe(key);
    expect(serverHeaders.get('X-XSRF-TOKEN')).toBe('xsrf-idem');
  });

  it.each([
    [409, 'Conflict', 'Requisição em processamento'],
    [422, 'Unprocessable Content', 'Payload divergente para a chave informada'],
    [502, 'Bad Gateway', 'Bad Gateway'],
    [503, 'Service Unavailable', 'Serviço indisponível'],
    [504, 'Gateway Timeout', 'Gateway Timeout'],
  ])(
    'não deve fazer retentativa automática em POST para HTTP %i preservando cabeçalhos e ApiError',
    async (status, statusText, message) => {
      document.cookie = 'XSRF-TOKEN=xsrf-status; path=/';
      const key = '660e8400-e29b-41d4-a716-446655440000';
      const payload = { message, status };

      globalThis.fetch = vi.fn().mockResolvedValue({
        ok: false,
        status,
        statusText,
        headers: new Headers({ 'content-type': 'application/json' }),
        text: async () => JSON.stringify(payload),
      });

      let caught: unknown;
      try {
        await apiClient.post('/api/v1/contas', { descricao: 'Teste' }, { headers: { 'Idempotency-Key': key } });
      } catch (err) {
        caught = err;
      }

      expect(caught).toBeInstanceOf(ApiError);
      expect(caught).toMatchObject({
        name: 'ApiError',
        status,
        message,
        data: payload,
      });
      expect(globalThis.fetch).toHaveBeenCalledTimes(1);
      const callHeaders = (globalThis.fetch as any).mock.calls[0][1].headers as Headers;
      expect(callHeaders.get('Idempotency-Key')).toBe(key);
      expect(callHeaders.get('X-XSRF-TOKEN')).toBe('xsrf-status');
    }
  );

  it('não deve fazer retentativa automática em POST após timeout (408) ou AbortSignal externo mantendo Idempotency-Key', async () => {
    vi.useFakeTimers();
    try {
      document.cookie = 'XSRF-TOKEN=xsrf-timeout; path=/';
      const timeoutKey = '550e8400-e29b-41d4-a716-446655440000';

      globalThis.fetch = vi.fn().mockImplementation((_url, options) => {
        return new Promise((_resolve, reject) => {
          options?.signal?.addEventListener('abort', () => {
            const err = new Error('The operation was aborted');
            err.name = 'AbortError';
            reject(err);
          });
        });
      });

      const promise = apiClient.post(
        '/api/v1/contas',
        { descricao: 'Teste' },
        { timeout: 500, headers: { 'Idempotency-Key': timeoutKey } }
      );
      const assertion = expect(promise).rejects.toMatchObject({
        name: 'ApiError',
        status: 408,
      });
      await vi.advanceTimersByTimeAsync(501);
      await assertion;
      expect(globalThis.fetch).toHaveBeenCalledTimes(1);
      const timeoutHeaders = (globalThis.fetch as any).mock.calls[0][1].headers as Headers;
      expect(timeoutHeaders.get('Idempotency-Key')).toBe(timeoutKey);
      expect(timeoutHeaders.get('X-XSRF-TOKEN')).toBe('xsrf-timeout');

      const externalController = new AbortController();
      const abortKey = '770e8400-e29b-41d4-a716-446655440000';
      const abortPromise = apiClient.post(
        '/api/v1/contas',
        { descricao: 'Abort' },
        { signal: externalController.signal, headers: { 'Idempotency-Key': abortKey } }
      );
      externalController.abort();
      await expect(abortPromise).rejects.toMatchObject({ name: 'AbortError' });
      expect(globalThis.fetch).toHaveBeenCalledTimes(2);
      const abortHeaders = (globalThis.fetch as any).mock.calls[1][1].headers as Headers;
      expect(abortHeaders.get('Idempotency-Key')).toBe(abortKey);
      expect(abortHeaders.get('X-XSRF-TOKEN')).toBe('xsrf-timeout');
    } finally {
      vi.useRealTimers();
    }
  });

  it('deve preservar ApiError não-401 já recebido mesmo se o timer de timeout disparar antes de concluir', async () => {
    vi.useFakeTimers();
    try {
      let resolveBody!: (value: string) => void;
      globalThis.fetch = vi.fn().mockResolvedValue({
        ok: false,
        status: 422,
        statusText: 'Unprocessable Entity',
        headers: new Headers({ 'content-type': 'application/json' }),
        text: () =>
          new Promise<string>((resolve) => {
            resolveBody = resolve;
          }),
      } as unknown as Response);

      const promise = apiClient.post('/api/v1/contas', { descricao: 'Teste' }, { timeout: 500 });
      const assertion = expect(promise).rejects.toMatchObject({
        name: 'ApiError',
        status: 422,
        message: 'Conflito de idempotência',
      });

      await vi.advanceTimersByTimeAsync(501);
      resolveBody(JSON.stringify({ message: 'Conflito de idempotência' }));
      await assertion;
    } finally {
      vi.useRealTimers();
    }
  });

  it('deve rejeitar resposta 200 text/html ou HTML inline em vez de retorná-la como JSON válido', async () => {
    globalThis.fetch = vi.fn().mockResolvedValueOnce({
      ok: true,
      status: 200,
      statusText: 'OK',
      headers: new Headers({ 'content-type': 'text/html; charset=utf-8' }),
      text: vi.fn().mockResolvedValueOnce('<!doctype html><html><body>SPA</body></html>'),
    } as unknown as Response);

    await expect(apiClient.get('/api/v1/auth/me')).rejects.toMatchObject({
      name: 'ApiError',
      status: 200,
      message: 'Resposta HTML inesperada do servidor',
    });

    globalThis.fetch = vi.fn().mockResolvedValueOnce({
      ok: true,
      status: 200,
      statusText: 'OK',
      headers: new Headers(),
      text: vi.fn().mockResolvedValueOnce('<html><body>Fallback</body></html>'),
    } as unknown as Response);

    await expect(apiClient.get('/api/v1/auth/me')).rejects.toMatchObject({
      name: 'ApiError',
      status: 200,
      message: 'Resposta HTML inesperada do servidor',
    });
  });
});
