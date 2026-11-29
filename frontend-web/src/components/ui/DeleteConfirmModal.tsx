import React, { useEffect, useRef } from 'react';
import Modal from './Modal';

export interface DeleteConfirmModalProps {
  isOpen: boolean;
  onClose: () => void;
  title: string;
  itemArticleAndLabel: string;
  itemDescription?: string | null;
  onConfirm: () => void;
  onReset?: () => void;
  isPending?: boolean;
  errorMessage?: string | null;
}

const DeleteConfirmModal: React.FC<DeleteConfirmModalProps> = ({
  isOpen,
  onClose,
  title,
  itemArticleAndLabel,
  itemDescription,
  onConfirm,
  onReset,
  isPending = false,
  errorMessage,
}) => {
  const onResetRef = useRef(onReset);
  onResetRef.current = onReset;

  useEffect(() => {
    if (isOpen) {
      onResetRef.current?.();
    }
  }, [isOpen]);

  return (
    <Modal
      isOpen={isOpen}
      onClose={onClose}
      title={title}
      disableClose={isPending}
      maxWidth="max-w-md"
    >
      <div className="space-y-4">
        <p className="text-sm text-gray-600">
          Tem certeza de que deseja excluir {itemArticleAndLabel}{' '}
          <strong>{itemDescription ?? ''}</strong>? Esta ação não poderá ser desfeita.
        </p>

        {errorMessage && (
          <p role="alert" className="text-sm text-red-600">
            {errorMessage}
          </p>
        )}

        <div className="flex justify-end space-x-3 mt-6">
          <button
            type="button"
            onClick={onClose}
            className="cursor-pointer px-4 h-8 inline-flex items-center justify-center text-sm font-medium text-gray-700 bg-white border border-gray-300 rounded-md hover:bg-gray-50 focus:outline-none disabled:opacity-50"
            disabled={isPending}
          >
            Cancelar
          </button>
          <button
            type="button"
            onClick={onConfirm}
            className="cursor-pointer px-4 h-8 inline-flex items-center justify-center text-sm font-medium text-white bg-red-600 border border-transparent rounded-md hover:bg-red-700 focus:outline-none disabled:opacity-50"
            disabled={isPending}
          >
            {isPending ? 'Excluindo...' : 'Excluir'}
          </button>
        </div>
      </div>
    </Modal>
  );
};

export default DeleteConfirmModal;
