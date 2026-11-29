import { useQuery } from '@tanstack/react-query';
import { useAuthStore } from '../store/authStore';
import { apiClient } from '../services/apiClient';
import { API_ENDPOINTS } from '../services/apiEndpoints';

export interface LinhaConsolidacaoCategoriaDTO {
  categoriaId: number;
  categoriaDescricao: string;
  valoresMensais: number[];
}

export interface ConsolidacaoPorCategoriaDTO {
  despesas: LinhaConsolidacaoCategoriaDTO[];
}

const fetchConsolidacaoPorCategoria = async (mesAno: string): Promise<ConsolidacaoPorCategoriaDTO> => {
  return apiClient.get<ConsolidacaoPorCategoriaDTO>(API_ENDPOINTS.CONSOLIDACAO_POR_CATEGORIA, {
    params: { mesAno },
  });
};

export function useConsolidacaoCategoria(mesAno: string | null) {
  const { isAuthenticated } = useAuthStore();
  
  return useQuery({
    queryKey: ['consolidacao', 'categoria', mesAno],
    queryFn: () => fetchConsolidacaoPorCategoria(mesAno!),
    enabled: !!mesAno && isAuthenticated,
  });
}
