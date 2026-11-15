import { describe, expect, it } from 'vitest';
import { API_ENDPOINTS, API_V1_PREFIX } from './apiEndpoints';

describe('apiEndpoints', () => {
  it('deve expor literais exatos para /api/v1 e manter OAuth2 fora de /v1', () => {
    expect(API_V1_PREFIX).toBe('/api/v1');

    expect(API_ENDPOINTS.AUTH.ME).toBe('/api/v1/auth/me');
    expect(API_ENDPOINTS.AUTH.LOGOUT).toBe('/api/v1/auth/logout');

    expect(API_ENDPOINTS.CONTAS).toBe('/api/v1/contas');
    expect(API_ENDPOINTS.CATEGORIAS).toBe('/api/v1/categorias');
    expect(API_ENDPOINTS.DESPESAS_FIXAS).toBe('/api/v1/despesas-fixas');
    expect(API_ENDPOINTS.DESPESAS_VARIAVEIS).toBe('/api/v1/despesas-variaveis');
    expect(API_ENDPOINTS.RECEITAS_FIXAS).toBe('/api/v1/receitas-fixas');
    expect(API_ENDPOINTS.RECEITAS_VARIAVEIS).toBe('/api/v1/receitas-variaveis');
    expect(API_ENDPOINTS.CONSOLIDACAO_POR_CONTA).toBe('/api/v1/consolidacao/por-conta');
    expect(API_ENDPOINTS.CONSOLIDACAO_POR_CATEGORIA).toBe('/api/v1/consolidacao/por-categoria');

    expect(API_ENDPOINTS.OAUTH2.GOOGLE_LOGIN).toBe('/api/oauth2/authorization/google');
  });
});
