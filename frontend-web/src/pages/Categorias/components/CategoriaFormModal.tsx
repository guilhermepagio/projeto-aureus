import React, { useState, useEffect } from 'react';
import Modal from '../../../components/ui/Modal';
import { useCreateCategoria, useUpdateCategoria, type Categoria } from '../../../hooks/useCategorias';
import { useIdempotencyKey } from '../../../hooks/useIdempotencyKey';
import { useFormSubmissionSession } from '../../../hooks/useFormSubmissionSession';

interface CategoriaFormModalProps {
  isOpen: boolean;
  onClose: () => void;
  categoriaToEdit?: Categoria | null;
}

const CategoriaFormModal: React.FC<CategoriaFormModalProps> = ({ isOpen, onClose, categoriaToEdit }) => {
  const [descricao, setDescricao] = useState('');
  const [observacoes, setObservacoes] = useState('');
  const [error, setError] = useState('');

  const createMutation = useCreateCategoria();
  const updateMutation = useUpdateCategoria();
  const scope = categoriaToEdit?.id ?? null;
  const { getKey, onFieldChange, handleSuccess, handleError } = useIdempotencyKey(isOpen, scope);
  const { canClose, beginSubmission } = useFormSubmissionSession(isOpen, scope);

  useEffect(() => {
    if (isOpen) {
      if (categoriaToEdit) {
        setDescricao(categoriaToEdit.descricao || '');
        setObservacoes(categoriaToEdit.observacoes || '');
      } else {
        setDescricao('');
        setObservacoes('');
      }
      setError('');
    }
  }, [isOpen, categoriaToEdit]);

  const isPending = createMutation.isPending || updateMutation.isPending;

  const handleRequestClose = () => {
    if (!canClose(isPending)) {
      return;
    }
    onClose();
  };

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!canClose(isPending)) {
      return;
    }
    if (!descricao.trim()) {
      setError('A descrição é obrigatória.');
      return;
    }

    const submission = beginSubmission(isPending);
    if (!submission) {
      return;
    }
    try {
      if (categoriaToEdit) {
        updateMutation.mutate(
          { id: categoriaToEdit.id, descricao: descricao.trim(), observacoes: observacoes.trim() },
          {
            onSuccess: () => {
              if (!submission.isCurrentSession()) return;
              submission.finish();
              onClose();
            },
            onError: (err) => {
              if (!submission.isCurrentSession()) return;
              submission.finish();
              setError(err.message);
            },
            onSettled: () => {
              submission.finish();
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
              if (!submission.isCurrentSession()) return;
              submission.finish();
              handleSuccess(idempotencyKey);
              onClose();
            },
            onError: (err) => {
              if (!submission.isCurrentSession()) return;
              submission.finish();
              handleError(err, idempotencyKey);
              setError(err.message);
            },
            onSettled: () => {
              submission.finish();
            },
          }
        );
      }
    } catch (err) {
      submission.finish();
      throw err;
    }
  };

  return (
    <Modal
      isOpen={isOpen}
      onClose={handleRequestClose}
      title={categoriaToEdit ? 'Editar Categoria' : 'Nova Categoria'}
      disableClose={isPending}
      maxWidth="max-w-lg"
    >
      <form onSubmit={handleSubmit} className="space-y-4">
        <div>
          <label htmlFor="categoria-descricao" className="block text-sm font-medium text-gray-700">
            Descrição *
          </label>
          <input
            type="text"
            id="categoria-descricao"
            autoFocus
            value={descricao}
            onChange={(e) => {
              const nextValue = e.target.value;
              if (nextValue !== descricao) {
                setDescricao(nextValue);
                if (nextValue.trim() !== descricao.trim()) {
                  onFieldChange();
                }
              }
              if (error && nextValue.trim()) setError('');
            }}
            onBlur={(e) => {
              if (!e.target.value.trim()) setError('A descrição é obrigatória.');
            }}
            disabled={isPending}
            className="mt-1 block w-full rounded-md border-gray-300 shadow-sm focus:border-blue-600 focus:ring-blue-600 sm:text-sm p-2 border disabled:opacity-50 disabled:bg-gray-100"
            placeholder="Ex: Alimentação, Transporte, Salário"
            maxLength={20}
          />
          {error && <p role="alert" className="mt-1 text-sm text-red-600">{error}</p>}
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
                if (nextValue.trim() !== observacoes.trim()) {
                  onFieldChange();
                }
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

export default CategoriaFormModal;
