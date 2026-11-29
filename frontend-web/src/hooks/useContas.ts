import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import toast from 'react-hot-toast';
import { apiClient } from '../services/apiClient';
import { API_ENDPOINTS } from '../services/apiEndpoints';
import {
  IDEMPOTENCY_KEY_HEADER,
  type IdempotentMutationVariables,
} from '../utils/idempotencyKey';

export interface Conta {
  id: number;
  descricao: string;
  observacoes: string;
}

export type CreateContaVariables = IdempotentMutationVariables<Omit<Conta, 'id'>>;

const API_URL = API_ENDPOINTS.CONTAS;

// Fetchers
const fetchContas = async (): Promise<Conta[]> => {
  return apiClient.get<Conta[]>(API_URL);
};

const createConta = async ({ data, idempotencyKey }: CreateContaVariables): Promise<Conta> => {
  return apiClient.post<Conta>(API_URL, data, {
    headers: { [IDEMPOTENCY_KEY_HEADER]: idempotencyKey },
  });
};

const updateConta = async (conta: Conta): Promise<Conta> => {
  return apiClient.put<Conta>(`${API_URL}/${conta.id}`, conta);
};

const deleteConta = async (id: number): Promise<void> => {
  await apiClient.delete(`${API_URL}/${id}`);
};

// Hooks
export const useContas = () => {
  return useQuery({
    queryKey: ['contas'],
    queryFn: fetchContas,
  });
};

export const useCreateConta = () => {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: createConta,
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['contas'] });
      queryClient.invalidateQueries({ queryKey: ['consolidacao'] });
      toast.success('Conta criada com sucesso!');
    },
    onError: (error) => {
      toast.error(error.message);
    }
  });
};

export const useUpdateConta = () => {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: updateConta,
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['contas'] });
      queryClient.invalidateQueries({ queryKey: ['consolidacao'] });
      toast.success('Conta atualizada com sucesso!');
    },
    onError: (error) => {
      toast.error(error.message);
    }
  });
};

export const useDeleteConta = () => {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: deleteConta,
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['contas'] });
      queryClient.invalidateQueries({ queryKey: ['consolidacao'] });
      toast.success('Conta excluída com sucesso!');
    },
    onError: (error) => {
      toast.error(error.message);
    }
  });
};
