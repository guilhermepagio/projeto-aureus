import ActionMenu from '../../components/ui/ActionMenu';
import React, { useState } from 'react';
import { useDespesasFixas, useDeleteDespesaFixa, type DespesaFixa } from '../../hooks/useDespesasFixas';
import DespesaFixaFormModal from './components/DespesaFixaFormModal';
import DeleteConfirmModal from '../../components/ui/DeleteConfirmModal';
import EmptyState from '../../components/ui/EmptyState';

const DespesasFixasPage: React.FC = () => {
  const { data: despesas, isLoading, isError } = useDespesasFixas();
  const deleteMutation = useDeleteDespesaFixa();
  const [isFormModalOpen, setIsFormModalOpen] = useState(false);
  const [isDeleteModalOpen, setIsDeleteModalOpen] = useState(false);
  const [selectedDespesa, setSelectedDespesa] = useState<DespesaFixa | null>(null);

  const handleCreate = () => {
    setSelectedDespesa(null);
    setIsFormModalOpen(true);
  };

  const handleEdit = (despesa: DespesaFixa) => {
    setSelectedDespesa(despesa);
    setIsFormModalOpen(true);
  };

  const handleDelete = (despesa: DespesaFixa) => {
    setSelectedDespesa(despesa);
    setIsDeleteModalOpen(true);
  };

  const filteredDespesas = React.useMemo(() => {
    if (!despesas) return [];
    return despesas; // Despesas Fixas não possuem dataInicio na entidade atual para filtrar.
  }, [despesas]);

  if (isLoading) return <div className="p-6">Carregando despesas fixas...</div>;
  if (isError) return <div className="p-6 text-red-600">Erro ao carregar despesas fixas.</div>;

  const isEmpty = filteredDespesas.length === 0;

  return (
    <div className="px-4 pb-4 w-full h-full flex flex-col">
      <div className="mb-4 mt-2 flex justify-between items-center shrink-0">
        <div className="pl-2 border-l-4 border-red-600">
          <h1 className="text-2xl font-bold text-gray-800">Despesas Fixas</h1>
        </div>
        <button
          onClick={handleCreate}
          className="cursor-pointer h-8 px-4 flex items-center justify-center bg-red-600 hover:bg-red-700 text-white rounded-md text-xs font-semibold whitespace-nowrap shadow-sm"
        >
          + Nova Despesa
        </button>
      </div>
      {isEmpty ? (
        <EmptyState
          title="Nenhuma despesa fixa"
          description="Comece criando sua primeira despesa fixa."
          icon={
            <svg fill="none" viewBox="0 0 24 24" stroke="currentColor" aria-hidden="true" className="w-12 h-12">
              <path vectorEffect="non-scaling-stroke" strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M12 8c-1.657 0-3 .895-3 2s1.343 2 3 2 3 .895 3 2-1.343 2-3 2m0-8c1.11 0 2.08.402 2.599 1M12 8V7m0 1v8m0 0v1m0-1c-1.11 0-2.08-.402-2.599-1M21 12a9 9 0 11-18 0 9 9 0 0118 0z" />
            </svg>
          }
          action={{ label: 'Nova Despesa Fixa', onClick: handleCreate, color: 'danger' }}
        />
      ) : (
        <div className="bg-white shadow sm:rounded-2xl overflow-auto mt-2 w-full flex-1 min-h-0">
          <table className="min-w-max w-full border-separate border-spacing-0 table-fixed relative">
            <thead className="bg-gray-50 sticky top-0 z-10 shadow-sm">
              <tr className="h-[44px] [&>th]:border-b [&>th]:border-gray-200 [&>th:not(:first-child)]:border-l">
                <th scope="col" className="px-3 py-1 text-center text-xs font-semibold text-gray-700 uppercase tracking-wider w-[355px]">
                  Descrição
                </th>
                <th scope="col" className="px-3 py-1 text-center text-xs font-semibold text-gray-700 uppercase tracking-wider w-[140px]">
                  Valor
                </th>
                
                <th scope="col" className="px-3 py-1 text-center text-xs font-semibold text-gray-700 uppercase tracking-wider w-[150px]">
                  Categoria
                </th>
                <th scope="col" className="px-3 py-1 text-center text-xs font-semibold text-gray-700 uppercase tracking-wider w-[150px]">
                  Conta
                </th>
                <th scope="col" className="px-3 py-1 text-center text-xs font-semibold text-gray-700 uppercase tracking-wider w-[355px]">
                  Observações
                </th>
                <th scope="col" className="sticky right-0 px-1 py-1 bg-gray-50 z-20 shadow-[-4px_0_8px_rgba(0,0,0,0.05)] w-[44px] min-w-[44px] max-w-[44px]">
                  <span className="sr-only">Ações</span>
                </th>
              </tr>
            </thead>
            <tbody className="bg-white">
              {filteredDespesas.map((despesa) => (
                <tr key={despesa.id} className="group bg-white hover:bg-gray-50 transition-colors text-sm [&>td]:border-b [&>td]:border-gray-200 [&>td:not(:first-child)]:border-l">
                  <td className="px-3 py-1 font-medium text-gray-900 align-middle">
                    <div className="line-clamp-3 whitespace-normal break-words" title={despesa.descricao}>
                      {despesa.descricao}
                    </div>
                  </td>
                  <td className="px-3 py-1 text-center text-gray-900 tabular-nums whitespace-nowrap align-middle">
                    {new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(despesa.valor)}
                  </td>
                  
                  <td className="px-3 py-1 text-center text-gray-900 align-middle">
                    <div className="line-clamp-3 whitespace-normal break-words" title={despesa.categoria?.descricao}>
                      {despesa.categoria?.descricao}
                    </div>
                  </td>
                  <td className="px-3 py-1 text-center text-gray-900 align-middle">
                    <div className="line-clamp-3 whitespace-normal break-words" title={despesa.conta?.descricao}>
                      {despesa.conta?.descricao}
                    </div>
                  </td>
                  <td className="px-3 py-1 text-gray-900 align-middle">
                    <div className="line-clamp-3 whitespace-normal break-words" title={despesa.observacoes}>
                      {despesa.observacoes || '-'}
                    </div>
                  </td>
                  <td className="sticky right-0 px-1 py-1 bg-white group-hover:bg-gray-50 transition-colors shadow-[-4px_0_8px_rgba(0,0,0,0.05)] align-middle">
                    <div className="flex justify-center w-full"><ActionMenu onEdit={() => handleEdit(despesa)} onDelete={() => handleDelete(despesa)} /></div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      <DespesaFixaFormModal
        isOpen={isFormModalOpen}
        onClose={() => setIsFormModalOpen(false)}
        despesaToEdit={selectedDespesa}
      />

      <DeleteConfirmModal
        isOpen={isDeleteModalOpen}
        onClose={() => setIsDeleteModalOpen(false)}
        title="Excluir Despesa Fixa"
        itemArticleAndLabel="a despesa fixa"
        itemDescription={selectedDespesa?.descricao}
        onConfirm={() => {
          if (selectedDespesa) {
            deleteMutation.mutate(selectedDespesa.id, {
              onSuccess: () => setIsDeleteModalOpen(false),
            });
          }
        }}
        onReset={deleteMutation.reset}
        isPending={deleteMutation.isPending}
        errorMessage={deleteMutation.isError ? deleteMutation.error?.message : null}
      />
    </div>
  );
};

export default DespesasFixasPage;
