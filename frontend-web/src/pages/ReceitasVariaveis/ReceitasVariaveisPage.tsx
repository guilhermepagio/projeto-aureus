import ActionMenu from '../../components/ui/ActionMenu';
import React, { useState } from 'react';
import { useReceitasVariaveis, useDeleteReceitaVariavel, type ReceitaVariavel } from '../../hooks/useReceitasVariaveis';
import ReceitaVariavelFormModal from './components/ReceitaVariavelFormModal';
import DeleteConfirmModal from '../../components/ui/DeleteConfirmModal';
import { useMonthStore } from '../../store/monthStore';
import EmptyState from '../../components/ui/EmptyState';

const ReceitasVariaveisPage: React.FC = () => {
  const { data: receitas, isLoading, isError } = useReceitasVariaveis();
  const deleteMutation = useDeleteReceitaVariavel();
  const { selectedMonth, isGlobalFilterActive, toggleGlobalFilter } = useMonthStore();
  const [isFormModalOpen, setIsFormModalOpen] = useState(false);
  const [isDeleteModalOpen, setIsDeleteModalOpen] = useState(false);
  const [selectedReceita, setSelectedReceita] = useState<ReceitaVariavel | null>(null);

  const handleCreate = () => {
    setSelectedReceita(null);
    setIsFormModalOpen(true);
  };

  const handleEdit = (receita: ReceitaVariavel) => {
    setSelectedReceita(receita);
    setIsFormModalOpen(true);
  };

  const handleDelete = (receita: ReceitaVariavel) => {
    setSelectedReceita(receita);
    setIsDeleteModalOpen(true);
  };

  const filteredReceitas = React.useMemo(() => {
    if (!receitas) return [];
    if (isGlobalFilterActive) return receitas;
    return receitas.filter(r => {
      // Verifica se o mês selecionado está dentro do período de vigência da receita
      const start = r.dataInicio ? r.dataInicio.substring(0, 7) : '0000-01'; // YYYY-MM
      const end = r.dataFim ? r.dataFim.substring(0, 7) : '9999-12';
      return selectedMonth >= start && selectedMonth <= end;
    });
  }, [receitas, selectedMonth, isGlobalFilterActive]);

  if (isLoading) return <div className="p-6">Carregando receitas variáveis...</div>;
  if (isError) return <div className="p-6 text-red-600">Erro ao carregar receitas variáveis.</div>;

  const isEmpty = filteredReceitas.length === 0;

  return (
    <div className="px-4 pb-4 w-full h-full flex flex-col">
      <div className="mb-4 mt-2 flex justify-between items-center shrink-0">
        <div className="pl-2 border-l-4 border-primary">
          <h1 className="text-2xl font-bold text-gray-800">Receitas Variáveis</h1>
        </div>
        <div className="flex items-center space-x-4">
          <label className="flex items-center space-x-2 cursor-pointer group">
            <span className="text-sm text-gray-600 font-medium">Ver Todos</span>
            <div 
              className="relative focus-within:ring-2 focus-within:ring-primary focus-within:ring-offset-2 rounded-full" 
              role="switch" 
              aria-checked={isGlobalFilterActive}
              tabIndex={0}
              onKeyDown={(e) => {
                if (e.key === 'Enter' || e.key === ' ') {
                  e.preventDefault();
                  toggleGlobalFilter();
                }
              }}
            >
              <input
                type="checkbox"
                className="sr-only"
                checked={isGlobalFilterActive}
                onChange={toggleGlobalFilter}
                tabIndex={-1}
                aria-label="Ativar Filtro Global"
              />
              <div className={`block w-10 h-6 rounded-full transition-colors ${isGlobalFilterActive ? 'bg-primary' : 'bg-gray-300'}`}></div>
              <div className={`dot absolute left-1 top-1 bg-white w-4 h-4 rounded-full transition-transform ${isGlobalFilterActive ? 'transform translate-x-4' : ''}`}></div>
            </div>
          </label>
          <button
            onClick={handleCreate}
            className="cursor-pointer h-8 px-4 flex items-center justify-center bg-primary hover:bg-primary-light text-white rounded-md text-xs font-semibold whitespace-nowrap shadow-sm"
          >
            + Nova Receita
          </button>
        </div>
      </div>
      {isEmpty ? (
        <EmptyState
          title="Nenhuma receita variável"
          description={isGlobalFilterActive ? "Comece criando sua primeira receita variável." : "Nenhuma receita para o mês selecionado."}
          icon={
            <svg fill="none" viewBox="0 0 24 24" stroke="currentColor" aria-hidden="true" className="w-12 h-12">
              <path vectorEffect="non-scaling-stroke" strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M12 8c-1.657 0-3 .895-3 2s1.343 2 3 2 3 .895 3 2-1.343 2-3 2m0-8c1.11 0 2.08.402 2.599 1M12 8V7m0 1v8m0 0v1m0-1c-1.11 0-2.08-.402-2.599-1M21 12a9 9 0 11-18 0 9 9 0 0118 0z" />
            </svg>
          }
          action={{ label: 'Nova Receita Variável', onClick: handleCreate }}
        />
      ) : (
        <div className="bg-white shadow sm:rounded-2xl overflow-auto mt-2 w-full flex-1 min-h-0">
          <table className="min-w-max w-full border-separate border-spacing-0 table-fixed relative">
            <thead className="bg-gray-50 sticky top-0 z-10 shadow-sm">
              <tr className="h-[44px] [&>th]:border-b [&>th]:border-gray-200 [&>th:not(:first-child)]:border-l">
                <th scope="col" className="px-3 py-1 text-center text-xs font-semibold text-gray-700 uppercase tracking-wider w-[400px]">
                  Descrição
                </th>
                <th scope="col" className="px-3 py-1 text-center tabular-nums text-xs font-semibold text-gray-700 uppercase tracking-wider w-[120px]">
                  Valor Parcela
                </th>
                <th scope="col" className="px-1 py-1 text-center text-xs font-semibold text-gray-700 uppercase tracking-wider w-[80px]">
                  Qtd.<br/>Parcelas
                </th>
                <th scope="col" className="px-1 py-1 text-center tabular-nums text-xs font-semibold text-gray-700 uppercase tracking-wider w-[120px]">
                  Valor Total
                </th>
                <th scope="col" className="px-1 py-1 text-center text-xs font-semibold text-gray-700 uppercase tracking-wider w-[80px]">
                  Primeira<br/>Parcela
                </th>
                <th scope="col" className="px-1 py-1 text-center text-xs font-semibold text-gray-700 uppercase tracking-wider w-[80px]">
                  Última<br/>Parcela
                </th>
                <th scope="col" className="px-3 py-1 text-center text-xs font-semibold text-gray-700 uppercase tracking-wider w-[150px]">
                  Categoria
                </th>
                <th scope="col" className="px-3 py-1 text-center text-xs font-semibold text-gray-700 uppercase tracking-wider w-[150px]">
                  Conta
                </th>
                <th scope="col" className="px-3 py-1 text-center text-xs font-semibold text-gray-700 uppercase tracking-wider w-[400px]">
                  Observações
                </th>
                <th scope="col" className="sticky right-0 px-1 py-1 bg-gray-50 z-20 shadow-[-4px_0_8px_rgba(0,0,0,0.05)] w-[44px] min-w-[44px] max-w-[44px]">
                  <span className="sr-only">Ações</span>
                </th>
              </tr>
            </thead>
            <tbody className="bg-white">
              {filteredReceitas.map((receita) => (
                <tr key={receita.id} className="group bg-white hover:bg-gray-50 transition-colors text-sm [&>td]:border-b [&>td]:border-gray-200 [&>td:not(:first-child)]:border-l">
                  <td className="px-3 py-1 font-medium text-gray-900 align-middle">
                    <div className="line-clamp-3 whitespace-normal break-words" title={receita.descricao}>
                      {receita.descricao}
                    </div>
                  </td>
                  <td className="px-3 py-1 text-center text-gray-900 tabular-nums whitespace-nowrap align-middle">
                    {new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(receita.valorParcela)}
                  </td>
                  <td className="px-1 py-1 text-center tabular-nums text-gray-900 align-middle">
                    {receita.quantidadeParcelas}
                  </td>
                  <td className="px-1 py-1 text-center text-gray-900 tabular-nums whitespace-nowrap align-middle">
                    {new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(receita.valorParcela * receita.quantidadeParcelas)}
                  </td>
                  <td className="px-1 py-1 text-center text-gray-900 tabular-nums align-middle">
                    {receita.dataInicio ? new Date(receita.dataInicio + 'T00:00:00').toLocaleDateString('pt-BR', { month: '2-digit', year: 'numeric' }) : '-'}
                  </td>
                  <td className="px-1 py-1 text-center text-gray-900 tabular-nums align-middle">
                    {receita.dataFim ? new Date(receita.dataFim + 'T00:00:00').toLocaleDateString('pt-BR', { month: '2-digit', year: 'numeric' }) : '-'}
                  </td>
                  <td className="px-3 py-1 text-center text-gray-900 align-middle">
                    <div className="line-clamp-3 whitespace-normal break-words" title={receita.categoria?.descricao}>
                      {receita.categoria?.descricao}
                    </div>
                  </td>
                  <td className="px-3 py-1 text-center text-gray-900 align-middle">
                    <div className="line-clamp-3 whitespace-normal break-words" title={receita.conta?.descricao}>
                      {receita.conta?.descricao}
                    </div>
                  </td>
                  <td className="px-3 py-1 text-gray-900 align-middle">
                    <div className="line-clamp-3 whitespace-normal break-words" title={receita.observacoes}>
                      {receita.observacoes || '-'}
                    </div>
                  </td>
                  <td className="sticky right-0 px-1 py-1 bg-white group-hover:bg-gray-50 transition-colors shadow-[-4px_0_8px_rgba(0,0,0,0.05)] align-middle">
                    <div className="flex justify-center w-full"><ActionMenu onEdit={() => handleEdit(receita)} onDelete={() => handleDelete(receita)} /></div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      <ReceitaVariavelFormModal
        isOpen={isFormModalOpen}
        onClose={() => setIsFormModalOpen(false)}
        receitaToEdit={selectedReceita}
      />

      <DeleteConfirmModal
        isOpen={isDeleteModalOpen}
        onClose={() => setIsDeleteModalOpen(false)}
        title="Excluir Receita Variável"
        itemArticleAndLabel="a receita variável"
        itemDescription={selectedReceita?.descricao}
        onConfirm={() => {
          if (selectedReceita) {
            deleteMutation.mutate(selectedReceita.id, {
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

export default ReceitasVariaveisPage;
