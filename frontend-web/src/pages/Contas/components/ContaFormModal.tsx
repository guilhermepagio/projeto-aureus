import React, { useState, useEffect, useRef } from 'react';
import Modal from '../../../components/ui/Modal';
import { useCreateConta, useUpdateConta, type Conta } from '../../../hooks/useContas';
import { useIdempotencyKey } from '../../../hooks/useIdempotencyKey';

interface ContaFormModalProps {
  isOpen: boolean;
  onClose: () => void;
  contaToEdit?: Conta | null;
}

const ContaFormModal: React.FC<ContaFormModalProps> = ({ isOpen, onClose, contaToEdit }) => {
  const [descricao, setDescricao] = useState('');
  const [observacoes, setObservacoes] = useState('');
  const [error, setError] = useState('');
  const isSubmittingRef = useRef(false);

  const createMutation = useCreateConta();
  const updateMutation = useUpdateConta();
  const { getKey, onFieldChange, handleSuccess, handleError } = useIdempotencyKey(
    isOpen,
    contaToEdit?.id ?? null
  );

  useEffect(() => {
    isSubmittingRef.current = false;
    if (isOpen) {
      if (contaToEdit) {
        setDescricao(contaToEdit.descricao || '');
        setObservacoes(contaToEdit.observacoes || '');
      } else {
        setDescricao('');
        setObservacoes('');
      }
      setError('');
    }
  }, [isOpen, contaToEdit]);

  const isPending = createMutation.isPending || updateMutation.isPending;

  const handleRequestClose = () => {
    if (isPending || isSubmittingRef.current) {
      return;
    }
    onClose();
  };

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (isPending || isSubmittingRef.current) {
      return;
    }
    if (!descricao.trim()) {
      setError('A descrição é obrigatória.');
      return;
    }

    isSubmittingRef.current = true;
    try {
      if (contaToEdit) {
        updateMutation.mutate(
          { id: contaToEdit.id, descricao: descricao.trim(), observacoes: observacoes.trim() },
          {
            onSuccess: () => {
              isSubmittingRef.current = false;
              onClose();
            },
            onError: () => {
              isSubmittingRef.current = false;
            },
            onSettled: () => {
              isSubmittingRef.current = false;
            },
          }
        );
      } else {
        const idempotencyKey = getKey();
        createMutation.mutate(
          {
            data: { descricao: descricao.trim(), observacoes: observacoes.trim() },
            idempotencyKey,
          },
          {
            onSuccess: () => {
              isSubmittingRef.current = false;
              handleSuccess(idempotencyKey);
              onClose();
            },
            onError: (err) => {
              isSubmittingRef.current = false;
              handleError(err, idempotencyKey);
            },
            onSettled: () => {
              isSubmittingRef.current = false;
            },
          }
        );
      }
    } catch (err) {
      isSubmittingRef.current = false;
      throw err;
    }
  };

  return (
    <Modal
      isOpen={isOpen}
      onClose={handleRequestClose}
      title={contaToEdit ? 'Editar Conta' : 'Nova Conta'}
      disableClose={isPending}
      maxWidth="max-w-lg"
    >
      <form onSubmit={handleSubmit} className="space-y-4">
        <div>
          <label htmlFor="descricao" className="block text-sm font-medium text-gray-700">
            Descrição *
          </label>
          <input
            type="text"
            id="descricao"
            value={descricao}
            onChange={(e) => {
              const nextValue = e.target.value;
              if (nextValue !== descricao) {
                setDescricao(nextValue);
                onFieldChange();
              }
              if (error && nextValue.trim()) setError('');
            }}
            onBlur={(e) => {
              if (!e.target.value.trim()) setError('A descrição é obrigatória.');
            }}
            disabled={isPending}
            className="mt-1 block w-full rounded-md border-gray-300 shadow-sm focus:border-blue-600 focus:ring-blue-600 sm:text-sm p-2 border disabled:opacity-50 disabled:bg-gray-100"
            placeholder="Ex: Carteira, NuBank, Itaú"
            maxLength={20}
          />
          {error && <p className="mt-1 text-sm text-red-600">{error}</p>}
        </div>

        <div>
          <label htmlFor="observacoes" className="block text-sm font-medium text-gray-700">
            Observações
          </label>
          <textarea
            id="observacoes"
            value={observacoes}
            onChange={(e) => {
              const nextValue = e.target.value;
              if (nextValue !== observacoes) {
                setObservacoes(nextValue);
                onFieldChange();
              }
            }}
            disabled={isPending}
            rows={12}
            className="mt-1 block w-full rounded-md border-gray-300 shadow-sm focus:border-blue-600 focus:ring-blue-600 sm:text-sm p-2 border disabled:opacity-50 disabled:bg-gray-100 resize-none overflow-y-auto"
            maxLength={300}
          />
        </div>

        <div className="flex justify-end space-x-3 mt-6">
          <button
            type="button"
            onClick={handleRequestClose}
            className="cursor-pointer px-4 h-8 inline-flex items-center justify-center text-sm font-medium text-gray-700 bg-white border border-gray-300 rounded-md hover:bg-gray-50 focus:outline-none"
            disabled={isPending}
          >
            Cancelar
          </button>
          <button
            type="submit"
            className="cursor-pointer px-4 h-8 inline-flex items-center justify-center text-sm font-medium text-white bg-blue-600 border border-transparent rounded-md hover:bg-blue-700 focus:outline-none focus-visible:ring-2 focus-visible:ring-blue-600 focus-visible:ring-offset-2"
            disabled={isPending}
          >
            {isPending ? 'Salvando...' : 'Salvar'}
          </button>
        </div>
      </form>
    </Modal>
  );
};

export default ContaFormModal;
