export const API_V1_PREFIX = '/api/v1' as const;

export const API_ENDPOINTS = {
  AUTH: {
    ME: `${API_V1_PREFIX}/auth/me`,
    LOGOUT: `${API_V1_PREFIX}/auth/logout`,
  },
  CONTAS: `${API_V1_PREFIX}/contas`,
  CATEGORIAS: `${API_V1_PREFIX}/categorias`,
  DESPESAS_FIXAS: `${API_V1_PREFIX}/despesas-fixas`,
  DESPESAS_VARIAVEIS: `${API_V1_PREFIX}/despesas-variaveis`,
  RECEITAS_FIXAS: `${API_V1_PREFIX}/receitas-fixas`,
  RECEITAS_VARIAVEIS: `${API_V1_PREFIX}/receitas-variaveis`,
  CONSOLIDACAO_POR_CONTA: `${API_V1_PREFIX}/consolidacao/por-conta`,
  CONSOLIDACAO_POR_CATEGORIA: `${API_V1_PREFIX}/consolidacao/por-categoria`,
  OAUTH2: {
    GOOGLE_LOGIN: '/api/oauth2/authorization/google',
  },
} as const;
