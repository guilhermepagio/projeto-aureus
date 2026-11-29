import React, { useState } from 'react';
import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest';
import { render, screen, fireEvent, cleanup, act } from '@testing-library/react';
import FormField from './FormField';
import ValorInput from './ValorInput';
import ContaCategoriaFields from './ContaCategoriaFields';
import ObservacoesField from './ObservacoesField';
import ParcelamentoFields from './ParcelamentoFields';
import {
  calculateValorTotal,
  calculateUltimaParcela,
} from './parcelamentoUtils';
import MovimentacaoFixaFormModal from './MovimentacaoFixaFormModal';
import MovimentacaoVariavelFormModal from './MovimentacaoVariavelFormModal';
import { ApiError } from '../../services/apiClient';

import DespesaFixaFormModal from '../../pages/DespesasFixas/components/DespesaFixaFormModal';
import ReceitaFixaFormModal from '../../pages/ReceitasFixas/components/ReceitaFixaFormModal';
import DespesaVariavelFormModal from '../../pages/DespesasVariaveis/components/DespesaVariavelFormModal';
import ReceitaVariavelFormModal from '../../pages/ReceitasVariaveis/components/ReceitaVariavelFormModal';

const UUID_REGEX = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;

vi.mock('../../hooks/useContas', () => ({
  useContas: () => ({
    data: [
      { id: 1, descricao: 'Nubank' },
      { id: 2, descricao: 'Itaú' },
    ],
    isLoading: false,
  }),
}));

vi.mock('../../hooks/useCategorias', () => ({
  useCategorias: () => ({
    data: [
      { id: 10, descricao: 'Alimentação' },
      { id: 20, descricao: 'Moradia' },
    ],
    isLoading: false,
  }),
}));

const mockPendingState = {
  despesaFixaCreate: false,
  despesaFixaUpdate: false,
  receitaFixaCreate: false,
  receitaFixaUpdate: false,
  despesaVariavelCreate: false,
  despesaVariavelUpdate: false,
  receitaVariavelCreate: false,
  receitaVariavelUpdate: false,
};

const mockMutateDespesaFixaCreate = vi.fn();
const mockMutateDespesaFixaUpdate = vi.fn();
vi.mock('../../hooks/useDespesasFixas', () => ({
  useCreateDespesaFixa: () => ({ mutate: mockMutateDespesaFixaCreate, isPending: mockPendingState.despesaFixaCreate }),
  useUpdateDespesaFixa: () => ({ mutate: mockMutateDespesaFixaUpdate, isPending: mockPendingState.despesaFixaUpdate }),
}));

const mockMutateReceitaFixaCreate = vi.fn();
const mockMutateReceitaFixaUpdate = vi.fn();
vi.mock('../../hooks/useReceitasFixas', () => ({
  useCreateReceitaFixa: () => ({ mutate: mockMutateReceitaFixaCreate, isPending: mockPendingState.receitaFixaCreate }),
  useUpdateReceitaFixa: () => ({ mutate: mockMutateReceitaFixaUpdate, isPending: mockPendingState.receitaFixaUpdate }),
}));

const mockMutateDespesaVariavelCreate = vi.fn();
const mockMutateDespesaVariavelUpdate = vi.fn();
vi.mock('../../hooks/useDespesasVariaveis', () => ({
  useCreateDespesaVariavel: () => ({ mutate: mockMutateDespesaVariavelCreate, isPending: mockPendingState.despesaVariavelCreate }),
  useUpdateDespesaVariavel: () => ({ mutate: mockMutateDespesaVariavelUpdate, isPending: mockPendingState.despesaVariavelUpdate }),
}));

const mockMutateReceitaVariavelCreate = vi.fn();
const mockMutateReceitaVariavelUpdate = vi.fn();
vi.mock('../../hooks/useReceitasVariaveis', () => ({
  useCreateReceitaVariavel: () => ({ mutate: mockMutateReceitaVariavelCreate, isPending: mockPendingState.receitaVariavelCreate }),
  useUpdateReceitaVariavel: () => ({ mutate: mockMutateReceitaVariavelUpdate, isPending: mockPendingState.receitaVariavelUpdate }),
}));

const resetWrapperMocks = () => {
  mockMutateDespesaFixaCreate.mockReset();
  mockMutateDespesaFixaUpdate.mockReset();
  mockMutateReceitaFixaCreate.mockReset();
  mockMutateReceitaFixaUpdate.mockReset();
  mockMutateDespesaVariavelCreate.mockReset();
  mockMutateDespesaVariavelUpdate.mockReset();
  mockMutateReceitaVariavelCreate.mockReset();
  mockMutateReceitaVariavelUpdate.mockReset();
  Object.keys(mockPendingState).forEach((key) => {
    mockPendingState[key as keyof typeof mockPendingState] = false;
  });
};

describe('MovimentacaoForm - Componentes Compartilhados', () => {
  beforeEach(() => {
    resetWrapperMocks();
  });

  afterEach(() => {
    cleanup();
    resetWrapperMocks();
    vi.restoreAllMocks();
  });

  describe('FormField', () => {
    it('renderiza label com asterisco quando required=true', () => {
      render(
        <FormField id="test-field" label="Descrição" required>
          <input id="test-field" />
        </FormField>
      );

      const label = screen.getByText(/Descrição/);
      expect(label).toBeDefined();
      expect(label.textContent).toContain('*');
    });

    it('exibe mensagem de erro vinculada e acessível com role="alert"', () => {
      render(
        <FormField id="test-field" label="Nome" error="Campo obrigatório">
          {({ id, errorId, hasError }) => (
            <input
              id={id}
              aria-invalid={hasError}
              aria-describedby={errorId}
              data-testid="input-element"
            />
          )}
        </FormField>
      );

      const input = screen.getByTestId('input-element');
      expect(input.getAttribute('aria-invalid')).toBe('true');
      expect(input.getAttribute('aria-describedby')).toBe('test-field-error');

      const errorMsg = screen.getByRole('alert');
      expect(errorMsg.textContent).toBe('Campo obrigatório');
      expect(errorMsg.id).toBe('test-field-error');
    });
  });

  describe('ValorInput', () => {
    it('aplica formatação de moeda brasileira ao alterar valor', () => {
      const TestWrapper = () => {
        const [val, setVal] = useState('');
        return (
          <ValorInput
            id="valor-teste"
            label="Valor"
            value={val}
            onChange={setVal}
          />
        );
      };

      render(<TestWrapper />);

      const input = screen.getByRole('textbox', { name: /Valor/ }) as HTMLInputElement;
      fireEvent.change(input, { target: { value: '15000' } });

      expect(input.value).toContain('150,00');
    });

    it('exibe erro com aria-invalid e aria-describedby quando fornecido', () => {
      render(
        <ValorInput
          id="valor-erro"
          label="Valor"
          value=""
          onChange={vi.fn()}
          error="O valor deve ser maior que zero"
        />
      );

      const input = screen.getByRole('textbox', { name: /Valor/ });
      expect(input.getAttribute('aria-invalid')).toBe('true');
      expect(input.getAttribute('aria-describedby')).toBe('valor-erro-error');
      expect(screen.getByText('O valor deve ser maior que zero')).toBeDefined();
    });
  });

  describe('ContaCategoriaFields', () => {
    it('renderiza os seletores de Categoria e Conta carregados via hooks', () => {
      const onChangeConta = vi.fn();
      const onChangeCategoria = vi.fn();

      render(
        <ContaCategoriaFields
          contaId=""
          categoriaId=""
          onChangeConta={onChangeConta}
          onChangeCategoria={onChangeCategoria}
          layout="grid"
        />
      );

      const selectCategoria = screen.getByRole('combobox', { name: /Categoria/ });
      const selectConta = screen.getByRole('combobox', { name: /Conta/ });

      expect(selectCategoria).toBeDefined();
      expect(selectConta).toBeDefined();

      expect(screen.getByText('Alimentação')).toBeDefined();
      expect(screen.getByText('Nubank')).toBeDefined();

      fireEvent.change(selectCategoria, { target: { value: '10' } });
      expect(onChangeCategoria).toHaveBeenCalledWith(10);

      fireEvent.change(selectConta, { target: { value: '2' } });
      expect(onChangeConta).toHaveBeenCalledWith(2);
    });

    it('exibe erros para Categoria e Conta quando presentes', () => {
      render(
        <ContaCategoriaFields
          contaId=""
          categoriaId=""
          onChangeConta={vi.fn()}
          onChangeCategoria={vi.fn()}
          errors={{
            categoriaId: 'Selecione uma categoria',
            contaId: 'Selecione uma conta',
          }}
        />
      );

      expect(screen.getByText('Selecione uma categoria')).toBeDefined();
      expect(screen.getByText('Selecione uma conta')).toBeDefined();
    });
  });

  describe('ObservacoesField', () => {
    it('permite digitar texto e respeita maxLength padrão de 300 caracteres', () => {
      const onChange = vi.fn();
      render(
        <ObservacoesField
          id="obs"
          value="Nota fiscal recebida"
          onChange={onChange}
        />
      );

      const textarea = screen.getByRole('textbox', { name: /Observações/ }) as HTMLTextAreaElement;
      expect(textarea.value).toBe('Nota fiscal recebida');
      expect(textarea.maxLength).toBe(300);

      fireEvent.change(textarea, { target: { value: 'Nova anotação' } });
      expect(onChange).toHaveBeenCalledWith('Nova anotação');
    });
  });

  describe('ParcelamentoFields e Funções de Cálculo', () => {
    it('calcula valor total preview corretamente', () => {
      expect(calculateValorTotal('100,00', 3)).toContain('300,00');
      expect(calculateValorTotal('49,99', 2)).toContain('99,98');
      expect(calculateValorTotal('', 3)).toBe('-');
      expect(calculateValorTotal('100,00', '')).toBe('-');
      expect(calculateValorTotal('0,00', 5)).toBe('-');
    });

    it('calcula última parcela através de fronteiras de ano', () => {
      // Maio 2026 + 3 parcelas -> Maio(1), Junho(2), Julho(3) 2026
      expect(calculateUltimaParcela('2026-05', 3)).toBe('Jul 2026 (07/2026)');

      // Novembro 2026 + 4 parcelas -> Nov(1), Dez(2) 2026, Jan(3), Fev(4) 2027
      expect(calculateUltimaParcela('2026-11', 4)).toBe('Fev 2027 (02/2027)');

      expect(calculateUltimaParcela('', 3)).toBe('-');
      expect(calculateUltimaParcela('2026-01', '')).toBe('-');
    });

    it('validação defensiva de dataInicio em calculateUltimaParcela', () => {
      expect(calculateUltimaParcela('2026', 3)).toBe('-');
      expect(calculateUltimaParcela('invalid-date', 3)).toBe('-');
      expect(calculateUltimaParcela('2026-13', 3)).toBe('-');
      expect(calculateUltimaParcela('2026-00', 3)).toBe('-');
      expect(calculateUltimaParcela('2026-05', 0)).toBe('-');
      expect(calculateUltimaParcela('2026-05', -1)).toBe('-');
      expect(calculateUltimaParcela('2026-05', Infinity)).toBe('-');
      expect(calculateValorTotal('100,00', Infinity)).toBe('-');
    });

    it('renderiza os campos de parcelamento com preview dinâmico', () => {
      render(
        <ParcelamentoFields
          valorParcela="150,00"
          onChangeValorParcela={vi.fn()}
          quantidadeParcelas={4}
          onChangeQuantidadeParcelas={vi.fn()}
          dataInicio="2026-05"
          onChangeDataInicio={vi.fn()}
          theme="red"
          idPrefix="despesa"
        />
      );

      expect(screen.getByText(/Valor Total:.*600,00/)).toBeDefined();
      expect(screen.getByText('Ago 2026 (08/2026)')).toBeDefined();
    });
  });

  describe('MovimentacaoFixaFormModal', () => {
    it('valida campos obrigatórios vazios ou zero ao submeter', () => {
      const handleSubmit = vi.fn();
      render(
        <MovimentacaoFixaFormModal
          isOpen={true}
          onClose={vi.fn()}
          tipo="despesa"
          onSubmit={handleSubmit}
          isPending={false}
        />
      );

      // Submete formulário vazio
      fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));

      expect(handleSubmit).not.toHaveBeenCalled();
      expect(screen.getByText('A descrição é obrigatória')).toBeDefined();
      expect(screen.getByText('O valor deve ser maior que zero')).toBeDefined();
      expect(screen.getByText('Selecione uma conta')).toBeDefined();
      expect(screen.getByText('Selecione uma categoria')).toBeDefined();
    });

    it('limpa erro do campo individualmente ao alterar o valor', () => {
      render(
        <MovimentacaoFixaFormModal
          isOpen={true}
          onClose={vi.fn()}
          tipo="despesa"
          onSubmit={vi.fn()}
          isPending={false}
        />
      );

      fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
      expect(screen.getByText('A descrição é obrigatória')).toBeDefined();

      const input = screen.getByRole('textbox', { name: /Descrição/ });
      fireEvent.change(input, { target: { value: 'Internet' } });

      expect(screen.queryByText('A descrição é obrigatória')).toBeNull();
    });

    it('limpa erro de submissão (submit) ao alterar qualquer campo', () => {
      const handleSubmit = vi.fn((_data, callbacks) => {
        callbacks.onError(new Error('Erro interno ao salvar despesa'));
      });

      render(
        <MovimentacaoFixaFormModal
          isOpen={true}
          onClose={vi.fn()}
          tipo="despesa"
          itemToEdit={{
            id: 1,
            descricao: 'Internet',
            valor: 100,
            conta: { id: 1 },
            categoria: { id: 10 },
          }}
          onSubmit={handleSubmit}
          isPending={false}
        />
      );

      fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
      expect(screen.getByText('Erro interno ao salvar despesa')).toBeDefined();

      const input = screen.getByRole('textbox', { name: /Descrição/ });
      fireEvent.change(input, { target: { value: 'Internet Fibra' } });

      expect(screen.queryByText('Erro interno ao salvar despesa')).toBeNull();
    });

    it('preenche campos existentes ao receber itemToEdit e submete com payload correto', () => {
      const handleSubmit = vi.fn();
      const handleClose = vi.fn();

      render(
        <MovimentacaoFixaFormModal
          isOpen={true}
          onClose={handleClose}
          tipo="receita"
          itemToEdit={{
            id: 42,
            descricao: 'Salário Mensal',
            valor: 5000,
            conta: { id: 1, descricao: 'Nubank' },
            categoria: { id: 10, descricao: 'Alimentação' },
            observacoes: 'Recebido todo dia 5',
          }}
          onSubmit={handleSubmit}
          isPending={false}
        />
      );

      expect(screen.getByRole('heading', { name: 'Editar Receita Fixa' })).toBeDefined();
      expect(screen.getByDisplayValue('Salário Mensal')).toBeDefined();
      expect(screen.getByDisplayValue(/5\.000,00/)).toBeDefined();
      expect(screen.getByDisplayValue('Recebido todo dia 5')).toBeDefined();

      // Submete formulário populado
      fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));

      expect(handleSubmit).toHaveBeenCalledTimes(1);
      expect(handleSubmit.mock.calls[0][0]).toEqual({
        descricao: 'Salário Mensal',
        valor: 5000,
        conta: { id: 1 },
        categoria: { id: 10 },
        observacoes: 'Recebido todo dia 5',
      });
    });
  });

  describe('MovimentacaoVariavelFormModal', () => {
    it('renderiza campos condicionais de Local e Data da Compra para despesas', () => {
      render(
        <MovimentacaoVariavelFormModal
          isOpen={true}
          onClose={vi.fn()}
          tipo="despesa"
          hasLocalEDataCompra={true}
          onSubmit={vi.fn()}
          isPending={false}
        />
      );

      expect(screen.getByLabelText('Local da Compra')).toBeDefined();
      expect(screen.getByLabelText('Data da Compra')).toBeDefined();
    });

    it('não renderiza campos de Local e Data da Compra para receitas', () => {
      render(
        <MovimentacaoVariavelFormModal
          isOpen={true}
          onClose={vi.fn()}
          tipo="receita"
          hasLocalEDataCompra={false}
          onSubmit={vi.fn()}
          isPending={false}
        />
      );

      expect(screen.queryByLabelText('Local da Compra')).toBeNull();
      expect(screen.queryByLabelText('Data da Compra')).toBeNull();
    });

    it('valida campos obrigatórios da movimentação variável ao submeter', () => {
      const handleSubmit = vi.fn();
      render(
        <MovimentacaoVariavelFormModal
          isOpen={true}
          onClose={vi.fn()}
          tipo="despesa"
          onSubmit={handleSubmit}
          isPending={false}
        />
      );

      fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));

      expect(handleSubmit).not.toHaveBeenCalled();
      expect(screen.getByText('A descrição é obrigatória')).toBeDefined();
      expect(screen.getByText('O valor da parcela deve ser maior que zero')).toBeDefined();
      expect(screen.getByText('Mínimo de 1 parcela')).toBeDefined();
      expect(screen.getByText('Data da 1ª parcela é obrigatória')).toBeDefined();
      expect(screen.getByText('Selecione uma conta')).toBeDefined();
      expect(screen.getByText('Selecione uma categoria')).toBeDefined();
    });

    it('limpa erro do campo individualmente ao alterar valor em movimentação variável', () => {
      render(
        <MovimentacaoVariavelFormModal
          isOpen={true}
          onClose={vi.fn()}
          tipo="despesa"
          onSubmit={vi.fn()}
          isPending={false}
        />
      );

      fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
      expect(screen.getByText('A descrição é obrigatória')).toBeDefined();

      const input = screen.getByRole('textbox', { name: /Descrição/ });
      fireEvent.change(input, { target: { value: 'Celular' } });

      expect(screen.queryByText('A descrição é obrigatória')).toBeNull();
    });

    it('rejeita quantidade de parcelas decimal/fracionária com mensagem de erro', () => {
      render(
        <MovimentacaoVariavelFormModal
          isOpen={true}
          onClose={vi.fn()}
          tipo="despesa"
          itemToEdit={{
            id: 1,
            descricao: 'Curso',
            valorParcela: 100,
            quantidadeParcelas: 2.5,
            dataInicio: '2026-05-01',
            conta: { id: 1 },
            categoria: { id: 10 },
          }}
          onSubmit={vi.fn()}
          isPending={false}
        />
      );

      fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
      expect(screen.getByText('A quantidade de parcelas deve ser um número inteiro')).toBeDefined();
    });

    it('submete dados de movimentação variável com parcelamento e datas formatadas', () => {
      const handleSubmit = vi.fn();

      render(
        <MovimentacaoVariavelFormModal
          isOpen={true}
          onClose={vi.fn()}
          tipo="despesa"
          itemToEdit={{
            id: 99,
            descricao: 'Notebook Novo',
            localCompra: 'Amazon',
            dataCompra: '2026-05-10',
            valorParcela: 400,
            quantidadeParcelas: 10,
            dataInicio: '2026-05-01',
            conta: { id: 2, descricao: 'Itaú' },
            categoria: { id: 20, descricao: 'Moradia' },
            observacoes: 'Parcelado sem juros',
          }}
          onSubmit={handleSubmit}
          isPending={false}
        />
      );

      fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));

      expect(handleSubmit).toHaveBeenCalledTimes(1);
      expect(handleSubmit.mock.calls[0][0]).toEqual({
        descricao: 'Notebook Novo',
        localCompra: 'Amazon',
        dataCompra: '2026-05-10',
        valorParcela: 400,
        quantidadeParcelas: 10,
        dataInicio: '2026-05-01',
        conta: { id: 2 },
        categoria: { id: 20 },
        observacoes: 'Parcelado sem juros',
      });
    });

    it('recalcula em tempo real Valor Total e Última Parcela durante digitação interativa', () => {
      render(
        <MovimentacaoVariavelFormModal
          isOpen={true}
          onClose={vi.fn()}
          tipo="despesa"
          onSubmit={vi.fn()}
          isPending={false}
        />
      );

      // Previews iniciais exibem '-'
      const valorTotalStatus = screen.getByText('Valor Total: -');
      const ultimaParcelaStatus = screen.getByLabelText(/Última Parcela/i);
      expect(valorTotalStatus).toBeDefined();
      expect(ultimaParcelaStatus.textContent).toBe('-');

      // Digita valor da parcela: R$ 150,00
      const valorInput = screen.getByRole('textbox', { name: /Valor Parcela/i });
      fireEvent.change(valorInput, { target: { value: '15000' } });

      // Digita quantidade de parcelas: 4
      const parcelasInput = screen.getByRole('spinbutton', { name: /Qtd\. Parcelas/i });
      fireEvent.change(parcelasInput, { target: { value: '4' } });

      // Seleciona mês de início: Mai (2026-05)
      const monthPickerBtn = screen.getByRole('button', { name: 'Selecione o mês' });
      fireEvent.click(monthPickerBtn);
      fireEvent.click(screen.getByRole('button', { name: 'Mai' }));

      // Valor Total exibe R$ 600,00 e Última Parcela exibe Ago 2026 (08/2026)
      expect(screen.getByText(/Valor Total:.*600,00/)).toBeDefined();
      expect(ultimaParcelaStatus.textContent).toBe('Ago 2026 (08/2026)');

      // Testa transição de ano: Novembro 2026 com 4 parcelas -> Fev 2027 (02/2027)
      fireEvent.click(screen.getByRole('button', { name: /Mai 2026/ }));
      fireEvent.click(screen.getByRole('button', { name: 'Nov' }));
      expect(ultimaParcelaStatus.textContent).toBe('Fev 2027 (02/2027)');

      // Inputs com 0 ou negativos redefinem preview para '-' defensivamente
      fireEvent.change(parcelasInput, { target: { value: '0' } });
      expect(screen.getByText('Valor Total: -')).toBeDefined();
      expect(ultimaParcelaStatus.textContent).toBe('-');

      fireEvent.change(parcelasInput, { target: { value: '-1' } });
      expect(screen.getByText('Valor Total: -')).toBeDefined();
      expect(ultimaParcelaStatus.textContent).toBe('-');

      // Inputs vazios redefinem para '-' sem lançar erro
      fireEvent.change(parcelasInput, { target: { value: '' } });
      expect(screen.getByText('Valor Total: -')).toBeDefined();
      expect(ultimaParcelaStatus.textContent).toBe('-');

      fireEvent.change(valorInput, { target: { value: '' } });
      expect(screen.getByText('Valor Total: -')).toBeDefined();
    });
  });

  describe('Page Modal Wrappers', () => {
    it('renderiza DespesaFixaFormModal e delega criação com sucesso', () => {
      render(
        <DespesaFixaFormModal
          isOpen={true}
          onClose={vi.fn()}
          despesaToEdit={null}
        />
      );

      expect(screen.getByRole('heading', { name: 'Nova Despesa Fixa' })).toBeDefined();

      fireEvent.change(screen.getByRole('textbox', { name: /Descrição/ }), { target: { value: 'Condomínio' } });
      fireEvent.change(screen.getByRole('textbox', { name: /Valor/ }), { target: { value: '80000' } });
      fireEvent.change(screen.getByRole('combobox', { name: /Categoria/ }), { target: { value: '20' } });
      fireEvent.change(screen.getByRole('combobox', { name: /Conta/ }), { target: { value: '1' } });

      fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));

      expect(mockMutateDespesaFixaCreate).toHaveBeenCalledWith(
        expect.objectContaining({
          data: expect.objectContaining({
            descricao: 'Condomínio',
            valor: 800,
            categoria: { id: 20 },
            conta: { id: 1 },
          }),
          idempotencyKey: expect.stringMatching(UUID_REGEX),
        }),
        expect.any(Object)
      );
    });

    it('renderiza DespesaFixaFormModal e delega edição (PUT) sem Idempotency-Key e libera após callbacks', () => {
      const onClose = vi.fn();
      render(
        <DespesaFixaFormModal
          isOpen={true}
          onClose={onClose}
          despesaToEdit={{
            id: 21,
            descricao: 'Aluguel',
            valor: 2200,
            conta: { id: 1, descricao: 'Nubank' },
            categoria: { id: 20, descricao: 'Moradia' },
            observacoes: 'Mensal',
          }}
        />
      );

      expect(screen.getByRole('heading', { name: 'Editar Despesa Fixa' })).toBeDefined();
      fireEvent.change(screen.getByRole('textbox', { name: /Descrição/ }), { target: { value: '  Aluguel Novo  ' } });
      fireEvent.change(screen.getByRole('textbox', { name: /Observações/ }), { target: { value: '  Atualizado  ' } });

      fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
      fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
      expect(mockMutateDespesaFixaUpdate).toHaveBeenCalledTimes(1);
      expect(mockMutateDespesaFixaCreate).not.toHaveBeenCalled();

      expect(mockMutateDespesaFixaUpdate.mock.calls[0][0]).toEqual({
        id: 21,
        descricao: 'Aluguel Novo',
        valor: 2200,
        conta: { id: 1 },
        categoria: { id: 20 },
        observacoes: 'Atualizado',
      });
      expect(mockMutateDespesaFixaUpdate.mock.calls[0][0]).not.toHaveProperty('idempotencyKey');

      act(() => {
        mockMutateDespesaFixaUpdate.mock.calls[0][1].onError(new ApiError('Erro ao atualizar', 500));
      });
      expect(screen.getByRole('alert').textContent).toBe('Erro ao atualizar');
      fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
      expect(mockMutateDespesaFixaUpdate).toHaveBeenCalledTimes(2);

      act(() => {
        mockMutateDespesaFixaUpdate.mock.calls[1][1].onSettled();
      });
      fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
      expect(mockMutateDespesaFixaUpdate).toHaveBeenCalledTimes(3);
    });

    it('renderiza ReceitaFixaFormModal e delega edição com sucesso', () => {
      render(
        <ReceitaFixaFormModal
          isOpen={true}
          onClose={vi.fn()}
          receitaToEdit={{
            id: 15,
            descricao: 'Consultoria',
            valor: 3500,
            conta: { id: 1, descricao: 'Nubank' },
            categoria: { id: 10, descricao: 'Alimentação' },
            observacoes: 'Projeto X',
          }}
        />
      );

      expect(screen.getByRole('heading', { name: 'Editar Receita Fixa' })).toBeDefined();

      fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));

      expect(mockMutateReceitaFixaCreate).not.toHaveBeenCalled();
      expect(mockMutateReceitaFixaUpdate).toHaveBeenCalledWith(
        {
          id: 15,
          descricao: 'Consultoria',
          valor: 3500,
          conta: { id: 1 },
          categoria: { id: 10 },
          observacoes: 'Projeto X',
        },
        expect.any(Object)
      );
      expect(mockMutateReceitaFixaUpdate.mock.calls[0][0]).not.toHaveProperty('idempotencyKey');

      act(() => {
        mockMutateReceitaFixaUpdate.mock.calls[0][1].onError(new ApiError('Falha PUT', 500));
      });
      expect(screen.getByRole('alert').textContent).toBe('Falha PUT');
      act(() => {
        mockMutateReceitaFixaUpdate.mock.calls[0][1].onSettled();
      });
    });

    it('renderiza DespesaVariavelFormModal e submete delegação de criação com campos de compra e normalização', () => {
      render(
        <DespesaVariavelFormModal
          isOpen={true}
          onClose={vi.fn()}
          despesaToEdit={null}
        />
      );

      expect(screen.getByRole('heading', { name: 'Nova Despesa Variável' })).toBeDefined();
      expect(screen.getByLabelText('Local da Compra')).toBeDefined();
      expect(screen.getByLabelText('Data da Compra')).toBeDefined();

      fireEvent.change(screen.getByLabelText(/Descrição/), { target: { value: '  Notebook Novo  ' } });
      fireEvent.change(screen.getByLabelText(/Local da Compra/), { target: { value: '  Amazon  ' } });
      fireEvent.change(screen.getByLabelText(/Valor Parcela/), { target: { value: '400,00' } });
      fireEvent.change(screen.getByLabelText(/Qtd\. Parcelas/), { target: { value: '5' } });
      fireEvent.change(screen.getByLabelText(/Conta/), { target: { value: '2' } });
      fireEvent.change(screen.getByLabelText(/Categoria/), { target: { value: '20' } });
      fireEvent.change(screen.getByRole('textbox', { name: /Observações/ }), { target: { value: '   ' } });

      const monthPickerBtn = screen.getByRole('button', { name: 'Selecione o mês' });
      fireEvent.click(monthPickerBtn);
      fireEvent.click(screen.getByRole('button', { name: 'Mai' }));

      fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));

      expect(mockMutateDespesaVariavelCreate).toHaveBeenCalledWith(
        {
          data: {
            descricao: 'Notebook Novo',
            localCompra: 'Amazon',
            dataCompra: undefined,
            valorParcela: 400,
            quantidadeParcelas: 5,
            dataInicio: expect.stringMatching(/^\d{4}-05-01$/),
            conta: { id: 2 },
            categoria: { id: 20 },
            observacoes: undefined,
          },
          idempotencyKey: expect.stringMatching(UUID_REGEX),
        },
        expect.any(Object)
      );

      // Também converte localCompra em branco para undefined
      cleanup();
      render(<DespesaVariavelFormModal isOpen={true} onClose={vi.fn()} despesaToEdit={null} />);
      fireEvent.change(screen.getByLabelText(/Descrição/), { target: { value: 'Cabo USB' } });
      fireEvent.change(screen.getByLabelText(/Local da Compra/), { target: { value: '   ' } });
      fireEvent.change(screen.getByLabelText(/Valor Parcela/), { target: { value: '50,00' } });
      fireEvent.change(screen.getByLabelText(/Qtd\. Parcelas/), { target: { value: '1' } });
      fireEvent.change(screen.getByLabelText(/Conta/), { target: { value: '1' } });
      fireEvent.change(screen.getByLabelText(/Categoria/), { target: { value: '20' } });
      fireEvent.click(screen.getByRole('button', { name: 'Selecione o mês' }));
      fireEvent.click(screen.getByRole('button', { name: 'Mai' }));
      fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));

      expect(mockMutateDespesaVariavelCreate.mock.calls[1][0].data.localCompra).toBeUndefined();
    });

    it('renderiza DespesaVariavelFormModal em modo edição (PUT) sem Idempotency-Key e libera após callbacks', () => {
      render(
        <DespesaVariavelFormModal
          isOpen={true}
          onClose={vi.fn()}
          despesaToEdit={{
            id: 77,
            descricao: 'Cadeira',
            valorParcela: 250,
            quantidadeParcelas: 4,
            dataInicio: '2026-04-01',
            conta: { id: 1, descricao: 'Nubank' },
            categoria: { id: 20, descricao: 'Moradia' },
            localCompra: 'Loja A',
            dataCompra: '2026-03-15',
            observacoes: 'Ergonômica',
          }}
        />
      );

      expect(screen.getByRole('heading', { name: 'Editar Despesa Variável' })).toBeDefined();
      fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
      fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
      expect(mockMutateDespesaVariavelUpdate).toHaveBeenCalledTimes(1);
      expect(mockMutateDespesaVariavelCreate).not.toHaveBeenCalled();

      expect(mockMutateDespesaVariavelUpdate.mock.calls[0][0]).toEqual({
        id: 77,
        descricao: 'Cadeira',
        valorParcela: 250,
        quantidadeParcelas: 4,
        dataInicio: '2026-04-01',
        conta: { id: 1 },
        categoria: { id: 20 },
        localCompra: 'Loja A',
        dataCompra: '2026-03-15',
        observacoes: 'Ergonômica',
      });
      expect(mockMutateDespesaVariavelUpdate.mock.calls[0][0]).not.toHaveProperty('idempotencyKey');

      act(() => {
        mockMutateDespesaVariavelUpdate.mock.calls[0][1].onSettled();
      });
      fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
      expect(mockMutateDespesaVariavelUpdate).toHaveBeenCalledTimes(2);
    });

    it('renderiza ReceitaVariavelFormModal sem campos de compra e submete delegação de edição', () => {
      render(
        <ReceitaVariavelFormModal
          isOpen={true}
          onClose={vi.fn()}
          receitaToEdit={{
            id: 88,
            descricao: 'Projeto Freelance',
            valorParcela: 1500,
            quantidadeParcelas: 3,
            dataInicio: '2026-06-01',
            conta: { id: 1, descricao: 'Nubank' },
            categoria: { id: 10, descricao: 'Alimentação' },
            observacoes: 'Etapa 1',
          }}
        />
      );

      expect(screen.getByRole('heading', { name: 'Editar Receita Variável' })).toBeDefined();
      expect(screen.queryByLabelText('Local da Compra')).toBeNull();
      expect(screen.queryByLabelText('Data da Compra')).toBeNull();

      fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));

      expect(mockMutateReceitaVariavelCreate).not.toHaveBeenCalled();
      expect(mockMutateReceitaVariavelUpdate).toHaveBeenCalledWith(
        {
          id: 88,
          descricao: 'Projeto Freelance',
          valorParcela: 1500,
          quantidadeParcelas: 3,
          dataInicio: '2026-06-01',
          conta: { id: 1 },
          categoria: { id: 10 },
          observacoes: 'Etapa 1',
        },
        expect.any(Object)
      );
      expect(mockMutateReceitaVariavelUpdate.mock.calls[0][0]).not.toHaveProperty('idempotencyKey');

      act(() => {
        mockMutateReceitaVariavelUpdate.mock.calls[0][1].onError(new ApiError('Falha PUT', 500));
      });
      expect(screen.getByRole('alert').textContent).toBe('Falha PUT');
      act(() => {
        mockMutateReceitaVariavelUpdate.mock.calls[0][1].onSettled();
      });
    });
  });

  describe('Ciclo de Idempotency-Key nos modais de movimentação', () => {
    const RETRYABLE_ERRORS: Array<{ label: string; error: unknown; alertText: string }> = [
      { label: 'rede 0', error: new ApiError('Failed to fetch', 0), alertText: 'Failed to fetch' },
      { label: '408 Timeout', error: new ApiError('Timeout', 408), alertText: 'Timeout' },
      { label: '409 Conflict', error: new ApiError('Em processamento', 409), alertText: 'Em processamento' },
      { label: '502 Bad Gateway', error: new ApiError('Bad Gateway', 502), alertText: 'Bad Gateway' },
      { label: '503 Unavailable', error: new ApiError('Unavailable', 503), alertText: 'Unavailable' },
      { label: '504 Gateway Timeout', error: new ApiError('Gateway Timeout', 504), alertText: 'Gateway Timeout' },
      { label: 'TypeError rede', error: new TypeError('Network failure'), alertText: 'Network failure' },
    ];

    it.each([
      {
        name: 'DespesaFixaFormModal',
        renderModal: (isOpen: boolean, onClose: () => void) => (
          <DespesaFixaFormModal isOpen={isOpen} onClose={onClose} despesaToEdit={null} />
        ),
        getMutateMock: () => mockMutateDespesaFixaCreate,
        categoriaInicial: '20',
        categoriaAlt: '10',
        descricaoInicial: 'Internet',
      },
      {
        name: 'ReceitaFixaFormModal',
        renderModal: (isOpen: boolean, onClose: () => void) => (
          <ReceitaFixaFormModal isOpen={isOpen} onClose={onClose} receitaToEdit={null} />
        ),
        getMutateMock: () => mockMutateReceitaFixaCreate,
        categoriaInicial: '10',
        categoriaAlt: '20',
        descricaoInicial: 'Salário',
      },
    ])(
      'executa ciclo completo de Idempotency-Key, erro inline, preservação de campos e rotação pós-200 isolada em $name',
      ({ renderModal, getMutateMock, categoriaInicial, categoriaAlt, descricaoInicial }) => {
        const mutateMock = getMutateMock();
        const onClose = vi.fn();

        const { rerender } = render(renderModal(true, onClose));

        const fillRequired = (desc: string, valor = '12000', obs = 'Obs inicial') => {
          fireEvent.change(screen.getByRole('textbox', { name: /Descrição/ }), { target: { value: desc } });
          fireEvent.change(screen.getByRole('textbox', { name: /Valor/ }), { target: { value: valor } });
          fireEvent.change(screen.getByRole('combobox', { name: /Categoria/ }), { target: { value: categoriaInicial } });
          fireEvent.change(screen.getByRole('combobox', { name: /Conta/ }), { target: { value: '1' } });
          fireEvent.change(screen.getByRole('textbox', { name: /Observações/ }), { target: { value: obs } });
        };

        fillRequired(`  ${descricaoInicial}  `, '12000', '  Obs inicial  ');

        // 1. Falhas transportáveis/transitórias (0, 408, 409, 502, 503, 504, TypeError) preservam UUID, erro e campos
        let firstKey = '';
        RETRYABLE_ERRORS.forEach((entry, idx) => {
          mutateMock.mockImplementationOnce((_vars, callbacks) => {
            callbacks.onError(entry.error);
          });
          fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
          const sentVars = mutateMock.mock.calls[idx][0];
          if (idx === 0) {
            firstKey = sentVars.idempotencyKey;
            expect(firstKey).toMatch(UUID_REGEX);
            expect(sentVars.data).toEqual({
              descricao: descricaoInicial,
              valor: 120,
              conta: { id: 1 },
              categoria: { id: Number(categoriaInicial) },
              observacoes: 'Obs inicial',
            });
          } else {
            expect(sentVars.idempotencyKey).toBe(firstKey);
          }
          expect(screen.getByRole('alert').textContent).toBe(entry.alertText);
          expect((screen.getByRole('textbox', { name: /Descrição/ }) as HTMLInputElement).value).toBe(`  ${descricaoInicial}  `);
          expect((screen.getByRole('combobox', { name: /Conta/ }) as HTMLSelectElement).value).toBe('1');
          expect((screen.getByRole('combobox', { name: /Categoria/ }) as HTMLSelectElement).value).toBe(categoriaInicial);
          expect((screen.getByRole('textbox', { name: /Observações/ }) as HTMLTextAreaElement).value).toBe('  Obs inicial  ');
        });

        // Edição no-op mantém mesma chave
        fireEvent.change(screen.getByRole('textbox', { name: /Descrição/ }), {
          target: { value: `  ${descricaoInicial}  ` },
        });
        mutateMock.mockImplementationOnce((_vars, callbacks) => {
          callbacks.onError(new ApiError('Timeout', 408));
        });
        fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
        expect(mutateMock.mock.calls[RETRYABLE_ERRORS.length][0].idempotencyKey).toBe(firstKey);

        // 2. Edição de TODOS os campos (descricao, valor, conta, categoria, observacoes) após falha transportável rotaciona UUID
        let prevKey = firstKey;
        const fieldEdits = [
          () => fireEvent.change(screen.getByRole('textbox', { name: /Descrição/ }), { target: { value: `${descricaoInicial} Editada` } }),
          () => fireEvent.change(screen.getByRole('textbox', { name: /Valor/ }), { target: { value: '25000' } }),
          () => fireEvent.change(screen.getByRole('combobox', { name: /Conta/ }), { target: { value: '2' } }),
          () => fireEvent.change(screen.getByRole('combobox', { name: /Categoria/ }), { target: { value: categoriaAlt } }),
          () => fireEvent.change(screen.getByRole('textbox', { name: /Observações/ }), { target: { value: 'Obs editada' } }),
        ];
        let callIndex = RETRYABLE_ERRORS.length + 1;
        fieldEdits.forEach((applyEdit) => {
          applyEdit();
          expect(screen.queryByRole('alert')).toBeNull();
          mutateMock.mockImplementationOnce((_vars, callbacks) => {
            callbacks.onError(new ApiError('Timeout', 408));
          });
          fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
          const nextKey = mutateMock.mock.calls[callIndex++][0].idempotencyKey;
          expect(nextKey).toMatch(UUID_REGEX);
          expect(nextKey).not.toBe(prevKey);
          prevKey = nextKey;
        });

        // 3. HTTP 422 e 500 definitivos rotacionam UUID para a tentativa seguinte
        mutateMock.mockImplementationOnce((_vars, callbacks) => {
          callbacks.onError(new ApiError('Payload divergente', 422));
        });
        fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
        expect(mutateMock.mock.calls[callIndex++][0].idempotencyKey).toBe(prevKey);

        mutateMock.mockImplementationOnce((_vars, callbacks) => {
          callbacks.onError(new ApiError('Erro interno', 500));
        });
        fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
        const keyAfter422 = mutateMock.mock.calls[callIndex++][0].idempotencyKey;
        expect(keyAfter422).toMatch(UUID_REGEX);
        expect(keyAfter422).not.toBe(prevKey);

        // 4. Sucesso 200 rotaciona UUID via handleSuccess sem fechar nem editar
        mutateMock.mockImplementationOnce((_vars, callbacks) => {
          callbacks.onSuccess();
        });
        fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
        const keyOn200 = mutateMock.mock.calls[callIndex++][0].idempotencyKey;
        expect(keyOn200).toMatch(UUID_REGEX);
        expect(keyOn200).not.toBe(keyAfter422);
        expect(onClose).toHaveBeenCalledTimes(1);

        // Reenvio imediato com isOpen=true e campos intactos comprova handleSuccess()
        mutateMock.mockImplementationOnce((_vars, callbacks) => {
          callbacks.onError(new ApiError('Timeout', 408));
        });
        fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
        const keyAfter200 = mutateMock.mock.calls[callIndex++][0].idempotencyKey;
        expect(keyAfter200).toMatch(UUID_REGEX);
        expect(keyAfter200).not.toBe(keyOn200);

        // 5. Fechar após 408 (sem onSuccess) e reabrir descarta a chave retida
        rerender(renderModal(false, onClose));
        rerender(renderModal(true, onClose));
        fillRequired('Nova Conta Fixa', '9000', '');
        fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
        const keyAfterReopen = mutateMock.mock.calls[callIndex++][0].idempotencyKey;
        expect(keyAfterReopen).toMatch(UUID_REGEX);
        expect(keyAfterReopen).not.toBe(keyAfter200);
      }
    );

    it.each([
      {
        name: 'DespesaVariavelFormModal',
        hasCompraFields: true,
        renderModal: (isOpen: boolean, onClose: () => void) => (
          <DespesaVariavelFormModal isOpen={isOpen} onClose={onClose} despesaToEdit={null} />
        ),
        getMutateMock: () => mockMutateDespesaVariavelCreate,
        categoriaInicial: '20',
        categoriaAlt: '10',
        descricaoInicial: 'Monitor',
      },
      {
        name: 'ReceitaVariavelFormModal',
        hasCompraFields: false,
        renderModal: (isOpen: boolean, onClose: () => void) => (
          <ReceitaVariavelFormModal isOpen={isOpen} onClose={onClose} receitaToEdit={null} />
        ),
        getMutateMock: () => mockMutateReceitaVariavelCreate,
        categoriaInicial: '10',
        categoriaAlt: '20',
        descricaoInicial: 'Freela',
      },
    ])(
      'executa ciclo completo de Idempotency-Key, erro inline, preservação, no-op e rotação pós-200 isolada em $name',
      ({ hasCompraFields, renderModal, getMutateMock, categoriaInicial, categoriaAlt, descricaoInicial }) => {
        const mutateMock = getMutateMock();
        const onClose = vi.fn();

        const { rerender } = render(renderModal(true, onClose));

        const fillVariavel = (desc: string, valor = '300,00', obs = 'Obs variável') => {
          fireEvent.change(screen.getByLabelText(/Descrição/), { target: { value: desc } });
          fireEvent.change(screen.getByLabelText(/Valor Parcela/), { target: { value: valor } });
          fireEvent.change(screen.getByLabelText(/Qtd\. Parcelas/), { target: { value: '3' } });
          fireEvent.change(screen.getByLabelText(/Conta/), { target: { value: '1' } });
          fireEvent.change(screen.getByLabelText(/Categoria/), { target: { value: categoriaInicial } });
          fireEvent.click(screen.getByRole('button', { name: 'Selecione o mês' }));
          fireEvent.click(screen.getByRole('button', { name: 'Mai' }));
          if (hasCompraFields) {
            fireEvent.change(screen.getByLabelText(/Local da Compra/), { target: { value: 'Kabum' } });
          }
          fireEvent.change(screen.getByRole('textbox', { name: /Observações/ }), { target: { value: obs } });
        };

        fillVariavel(`  ${descricaoInicial}  `, '300,00', '  Obs variável  ');

        // 1. Falhas transportáveis/transitórias (0, 408, 409, 502, 503, 504, TypeError) preservam UUID, alerta e todos os campos
        let firstKey = '';
        RETRYABLE_ERRORS.forEach((entry, idx) => {
          mutateMock.mockImplementationOnce((_vars, callbacks) => {
            callbacks.onError(entry.error);
          });
          fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
          const sentVars = mutateMock.mock.calls[idx][0];
          if (idx === 0) {
            firstKey = sentVars.idempotencyKey;
            expect(firstKey).toMatch(UUID_REGEX);
            expect(sentVars.data).toEqual({
              descricao: descricaoInicial,
              valorParcela: 300,
              quantidadeParcelas: 3,
              dataInicio: expect.stringMatching(/^\d{4}-05-01$/),
              conta: { id: 1 },
              categoria: { id: Number(categoriaInicial) },
              observacoes: 'Obs variável',
              ...(hasCompraFields ? { localCompra: 'Kabum', dataCompra: undefined } : {}),
            });
          } else {
            expect(sentVars.idempotencyKey).toBe(firstKey);
          }
          expect(screen.getByRole('alert').textContent).toBe(entry.alertText);
          expect((screen.getByLabelText(/Descrição/) as HTMLInputElement).value).toBe(`  ${descricaoInicial}  `);
          expect((screen.getByLabelText(/Qtd\. Parcelas/) as HTMLInputElement).value).toBe('3');
          expect((screen.getByLabelText(/Conta/) as HTMLSelectElement).value).toBe('1');
          expect((screen.getByLabelText(/Categoria/) as HTMLSelectElement).value).toBe(categoriaInicial);
          expect((screen.getByRole('textbox', { name: /Observações/ }) as HTMLTextAreaElement).value).toBe('  Obs variável  ');
          if (hasCompraFields) {
            expect((screen.getByLabelText(/Local da Compra/) as HTMLInputElement).value).toBe('Kabum');
          }
        });

        // Edições no-op (ValorInput inválido parcial e re-seleção do mesmo mês) não rotacionam firstKey
        let callIndex = RETRYABLE_ERRORS.length;
        fireEvent.change(screen.getByLabelText(/Valor Parcela/), { target: { value: '300,00abc' } });
        fireEvent.click(screen.getByRole('button', { name: /Mai/ }));
        fireEvent.click(screen.getByRole('button', { name: 'Mai' }));
        mutateMock.mockImplementationOnce((_vars, callbacks) => {
          callbacks.onError(new ApiError('Timeout', 408));
        });
        fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
        expect(mutateMock.mock.calls[callIndex++][0].idempotencyKey).toBe(firstKey);

        // 2. Edição de TODOS os campos rotaciona UUID e limpa errors.submit
        let prevKey = firstKey;
        const varEdits: Array<() => void> = [
          () => fireEvent.change(screen.getByLabelText(/Descrição/), { target: { value: `${descricaoInicial} Pro` } }),
          () => fireEvent.change(screen.getByLabelText(/Valor Parcela/), { target: { value: '450,00' } }),
          () => fireEvent.change(screen.getByLabelText(/Qtd\. Parcelas/), { target: { value: '4' } }),
          () => {
            fireEvent.click(screen.getByRole('button', { name: /Mai/ }));
            fireEvent.click(screen.getByRole('button', { name: 'Jun' }));
          },
          () => fireEvent.change(screen.getByLabelText(/Conta/), { target: { value: '2' } }),
          () => fireEvent.change(screen.getByLabelText(/Categoria/), { target: { value: categoriaAlt } }),
          () => fireEvent.change(screen.getByRole('textbox', { name: /Observações/ }), { target: { value: 'Obs atualizada' } }),
          ...(hasCompraFields
            ? [
                () => fireEvent.change(screen.getByLabelText(/Local da Compra/), { target: { value: 'Amazon' } }),
                () => {
                  fireEvent.click(screen.getByRole('button', { name: 'DD/MM/AAAA' }));
                  fireEvent.click(screen.getByRole('button', { name: 'Hoje' }));
                },
              ]
            : []),
        ];
        varEdits.forEach((applyEdit) => {
          applyEdit();
          expect(screen.queryByRole('alert')).toBeNull();
          mutateMock.mockImplementationOnce((_vars, callbacks) => {
            callbacks.onError(new ApiError('Failed to fetch', 0));
          });
          fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
          const nextKey = mutateMock.mock.calls[callIndex++][0].idempotencyKey;
          expect(nextKey).toMatch(UUID_REGEX);
          expect(nextKey).not.toBe(prevKey);
          prevKey = nextKey;
        });

        // Em DespesaVariavel: clicar Hoje duas vezes sem alterar valor mantém chave; limpar data rotaciona
        if (hasCompraFields) {
          fireEvent.click(screen.getByRole('button', { name: /^\d{2}\/\d{2}\/\d{4}$/ }));
          fireEvent.click(screen.getByRole('button', { name: 'Hoje' }));
          mutateMock.mockImplementationOnce((_vars, callbacks) => {
            callbacks.onError(new ApiError('Timeout', 408));
          });
          fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
          expect(mutateMock.mock.calls[callIndex++][0].idempotencyKey).toBe(prevKey);

          fireEvent.click(screen.getByRole('button', { name: 'Limpar data' }));
          mutateMock.mockImplementationOnce((_vars, callbacks) => {
            callbacks.onError(new ApiError('Timeout', 408));
          });
          fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
          const keyAfterClearDate = mutateMock.mock.calls[callIndex++][0].idempotencyKey;
          expect(keyAfterClearDate).toMatch(UUID_REGEX);
          expect(keyAfterClearDate).not.toBe(prevKey);
          prevKey = keyAfterClearDate;
        }

        // 3. HTTP 422 e 500 definitivos rotacionam UUID
        mutateMock.mockImplementationOnce((_vars, callbacks) => {
          callbacks.onError(new ApiError('Payload divergente', 422));
        });
        fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
        expect(mutateMock.mock.calls[callIndex++][0].idempotencyKey).toBe(prevKey);

        mutateMock.mockImplementationOnce((_vars, callbacks) => {
          callbacks.onError(new ApiError('Erro servidor', 500));
        });
        fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
        const keyAfter422 = mutateMock.mock.calls[callIndex++][0].idempotencyKey;
        expect(keyAfter422).toMatch(UUID_REGEX);
        expect(keyAfter422).not.toBe(prevKey);

        // 4. Sucesso 200 rotaciona UUID via handleSuccess sem fechar nem editar
        mutateMock.mockImplementationOnce((_vars, callbacks) => {
          callbacks.onSuccess();
        });
        fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
        const keyOn200 = mutateMock.mock.calls[callIndex++][0].idempotencyKey;
        expect(keyOn200).toMatch(UUID_REGEX);
        expect(keyOn200).not.toBe(keyAfter422);
        expect(onClose).toHaveBeenCalledTimes(1);

        // Reenvio imediato sem fechar nem editar comprova handleSuccess()
        mutateMock.mockImplementationOnce((_vars, callbacks) => {
          callbacks.onError(new ApiError('Timeout', 408));
        });
        fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
        const keyAfter200 = mutateMock.mock.calls[callIndex++][0].idempotencyKey;
        expect(keyAfter200).toMatch(UUID_REGEX);
        expect(keyAfter200).not.toBe(keyOn200);

        // 5. Fechar após 408 (sem onSuccess) e reabrir descarta a chave retida
        rerender(renderModal(false, onClose));
        rerender(renderModal(true, onClose));
        fillVariavel('Novo Lançamento', '180,00', '');
        fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
        const keyAfterReopen = mutateMock.mock.calls[callIndex++][0].idempotencyKey;
        expect(keyAfterReopen).toMatch(UUID_REGEX);
        expect(keyAfterReopen).not.toBe(keyAfter200);
      }
    );

    it('bloqueia duplo envio concorrente, Escape/Cancelar/X em voo e recupera após onError, onSettled e onSuccess em MovimentacaoFixa e Variavel', () => {
      const handleFixaSubmit = vi.fn();
      const onCloseFixa = vi.fn();
      render(
        <MovimentacaoFixaFormModal
          isOpen={true}
          onClose={onCloseFixa}
          tipo="despesa"
          onSubmit={handleFixaSubmit}
          isPending={false}
        />
      );

      // Validação inválida não deve bloquear submissão subsequente
      fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
      expect(handleFixaSubmit).not.toHaveBeenCalled();

      fireEvent.change(screen.getByRole('textbox', { name: /Descrição/ }), { target: { value: 'Água' } });
      fireEvent.change(screen.getByRole('textbox', { name: /Valor/ }), { target: { value: '9000' } });
      fireEvent.change(screen.getByRole('combobox', { name: /Conta/ }), { target: { value: '1' } });
      fireEvent.change(screen.getByRole('combobox', { name: /Categoria/ }), { target: { value: '20' } });

      fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
      fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
      expect(handleFixaSubmit).toHaveBeenCalledTimes(1);

      fireEvent.keyDown(document, { key: 'Escape' });
      fireEvent.click(screen.getByRole('button', { name: 'Cancelar' }));
      fireEvent.click(screen.getByRole('button', { name: 'Fechar modal' }));
      expect(onCloseFixa).not.toHaveBeenCalled();

      act(() => {
        handleFixaSubmit.mock.calls[0][1].onError(new ApiError('Timeout', 408));
      });
      expect(screen.getByRole('alert').textContent).toBe('Timeout');

      fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
      expect(handleFixaSubmit).toHaveBeenCalledTimes(2);
      expect(handleFixaSubmit.mock.calls[1][2]).toBe(handleFixaSubmit.mock.calls[0][2]);

      act(() => {
        handleFixaSubmit.mock.calls[1][1].onSettled();
      });
      fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
      expect(handleFixaSubmit).toHaveBeenCalledTimes(3);

      act(() => {
        handleFixaSubmit.mock.calls[2][1].onSuccess();
      });
      expect(onCloseFixa).toHaveBeenCalledTimes(1);
      fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
      expect(handleFixaSubmit).toHaveBeenCalledTimes(4);
      expect(handleFixaSubmit.mock.calls[3][2]).not.toBe(handleFixaSubmit.mock.calls[2][2]);

      cleanup();

      const handleVarSubmit = vi.fn();
      const onCloseVar = vi.fn();
      render(
        <MovimentacaoVariavelFormModal
          isOpen={true}
          onClose={onCloseVar}
          tipo="despesa"
          onSubmit={handleVarSubmit}
          isPending={false}
        />
      );

      fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
      expect(handleVarSubmit).not.toHaveBeenCalled();

      fireEvent.change(screen.getByLabelText(/Descrição/), { target: { value: 'Fone' } });
      fireEvent.change(screen.getByLabelText(/Valor Parcela/), { target: { value: '120,00' } });
      fireEvent.change(screen.getByLabelText(/Qtd\. Parcelas/), { target: { value: '2' } });
      fireEvent.change(screen.getByLabelText(/Conta/), { target: { value: '1' } });
      fireEvent.change(screen.getByLabelText(/Categoria/), { target: { value: '20' } });
      fireEvent.click(screen.getByRole('button', { name: 'Selecione o mês' }));
      fireEvent.click(screen.getByRole('button', { name: 'Mai' }));

      fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
      fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
      expect(handleVarSubmit).toHaveBeenCalledTimes(1);

      fireEvent.keyDown(document, { key: 'Escape' });
      fireEvent.click(screen.getByRole('button', { name: 'Cancelar' }));
      fireEvent.click(screen.getByRole('button', { name: 'Fechar modal' }));
      expect(onCloseVar).not.toHaveBeenCalled();

      act(() => {
        handleVarSubmit.mock.calls[0][1].onError(new ApiError('Network down', 0));
      });
      expect(screen.getByRole('alert').textContent).toBe('Network down');

      fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
      expect(handleVarSubmit).toHaveBeenCalledTimes(2);
      expect(handleVarSubmit.mock.calls[1][2]).toBe(handleVarSubmit.mock.calls[0][2]);

      act(() => {
        handleVarSubmit.mock.calls[1][1].onSettled();
      });
      fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
      expect(handleVarSubmit).toHaveBeenCalledTimes(3);

      act(() => {
        handleVarSubmit.mock.calls[2][1].onSuccess();
      });
      expect(onCloseVar).toHaveBeenCalledTimes(1);
      fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
      expect(handleVarSubmit).toHaveBeenCalledTimes(4);
      expect(handleVarSubmit.mock.calls[3][2]).not.toBe(handleVarSubmit.mock.calls[2][2]);
    });

    it('libera isSubmittingRef se onSubmit lançar erro síncrono reutilizando UUID, bloqueia segundo clique pós-falha, respeita isPending=true e ignora callbacks tardios pós-edição', () => {
      const dispatchAndCaptureSyncError = (trigger: () => void): unknown => {
        let captured: unknown = null;
        const onWindowError = (event: ErrorEvent) => {
          captured = event.error;
          event.preventDefault();
        };
        window.addEventListener('error', onWindowError);
        try {
          trigger();
        } catch (err) {
          captured = err;
        } finally {
          window.removeEventListener('error', onWindowError);
        }
        return captured;
      };

      const onCloseFixa = vi.fn();
      const syncThrowFixa = vi
        .fn()
        .mockImplementationOnce(() => {
          throw new Error('Falha síncrona fixa');
        })
        .mockImplementation(() => undefined);

      const { rerender: rerenderFixa } = render(
        <MovimentacaoFixaFormModal
          isOpen={true}
          onClose={onCloseFixa}
          tipo="despesa"
          onSubmit={syncThrowFixa}
          isPending={false}
        />
      );

      fireEvent.change(screen.getByRole('textbox', { name: /Descrição/ }), { target: { value: 'Aluguel' } });
      fireEvent.change(screen.getByRole('textbox', { name: /Valor/ }), { target: { value: '100000' } });
      fireEvent.change(screen.getByRole('combobox', { name: /Conta/ }), { target: { value: '1' } });
      fireEvent.change(screen.getByRole('combobox', { name: /Categoria/ }), { target: { value: '20' } });

      const errFixa = dispatchAndCaptureSyncError(() => {
        fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
      });
      expect(errFixa).toBeInstanceOf(Error);
      expect((errFixa as Error).message).toBe('Falha síncrona fixa');

      // Segunda tentativa após erro síncrono reutiliza mesmo UUID e volta a bloquear duplo clique + fechamento (Escape/Cancelar/X)
      fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
      fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
      expect(syncThrowFixa).toHaveBeenCalledTimes(2);
      expect(syncThrowFixa.mock.calls[1][2]).toBe(syncThrowFixa.mock.calls[0][2]);
      fireEvent.keyDown(document, { key: 'Escape' });
      fireEvent.click(screen.getByRole('button', { name: 'Cancelar' }));
      fireEvent.click(screen.getByRole('button', { name: 'Fechar modal' }));
      expect(onCloseFixa).not.toHaveBeenCalled();

      // Edição durante sessão ativa + callback tardio (HTTP 500) da tentativa anterior não rotaciona nova chave
      fireEvent.change(screen.getByRole('textbox', { name: /Observações/ }), { target: { value: 'Editado em voo' } });
      act(() => {
        syncThrowFixa.mock.calls[1][1].onError(new ApiError('Erro tardio 500', 500));
      });
      fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
      const editedKey = syncThrowFixa.mock.calls[2][2];
      expect(editedKey).not.toBe(syncThrowFixa.mock.calls[1][2]);
      act(() => {
        syncThrowFixa.mock.calls[1][1].onError(new ApiError('Erro tardio pós-edição', 500));
        syncThrowFixa.mock.calls[2][1].onSettled();
      });
      fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
      expect(syncThrowFixa.mock.calls[3][2]).toBe(editedKey);

      // Estado isPending=true exibe Salvando... e desabilita controles/fechamento
      rerenderFixa(
        <MovimentacaoFixaFormModal
          isOpen={true}
          onClose={onCloseFixa}
          tipo="despesa"
          onSubmit={syncThrowFixa}
          isPending={true}
        />
      );
      expect(screen.getByRole('button', { name: 'Salvando...' })).toHaveProperty('disabled', true);
      expect(screen.getByRole('button', { name: 'Cancelar' })).toHaveProperty('disabled', true);
      expect(screen.getByRole('button', { name: 'Fechar modal' })).toHaveProperty('disabled', true);
      expect(screen.getByRole('textbox', { name: /Descrição/ })).toHaveProperty('disabled', true);

      // Troca itemToEdit com isOpen=true (null -> item1 -> item2) atualiza formulário
      rerenderFixa(
        <MovimentacaoFixaFormModal
          isOpen={true}
          onClose={onCloseFixa}
          tipo="despesa"
          itemToEdit={{
            id: 50,
            descricao: 'Item 1',
            valor: 500,
            conta: { id: 1 },
            categoria: { id: 20 },
            observacoes: 'Obs 1',
          }}
          onSubmit={syncThrowFixa}
          isPending={false}
        />
      );
      expect((screen.getByRole('textbox', { name: /Descrição/ }) as HTMLInputElement).value).toBe('Item 1');
      rerenderFixa(
        <MovimentacaoFixaFormModal
          isOpen={true}
          onClose={onCloseFixa}
          tipo="despesa"
          itemToEdit={{
            id: 51,
            descricao: 'Item 2',
            valor: 750,
            conta: { id: 2 },
            categoria: { id: 10 },
            observacoes: 'Obs 2',
          }}
          onSubmit={syncThrowFixa}
          isPending={false}
        />
      );
      expect((screen.getByRole('textbox', { name: /Descrição/ }) as HTMLInputElement).value).toBe('Item 2');

      cleanup();

      const onCloseVar = vi.fn();
      const syncThrowVar = vi
        .fn()
        .mockImplementationOnce(() => {
          throw new Error('Falha síncrona variável');
        })
        .mockImplementation(() => undefined);

      const { rerender: rerenderVar } = render(
        <MovimentacaoVariavelFormModal
          isOpen={true}
          onClose={onCloseVar}
          tipo="despesa"
          onSubmit={syncThrowVar}
          isPending={false}
        />
      );

      fireEvent.change(screen.getByLabelText(/Descrição/), { target: { value: 'Teclado' } });
      fireEvent.change(screen.getByLabelText(/Valor Parcela/), { target: { value: '100,00' } });
      fireEvent.change(screen.getByLabelText(/Qtd\. Parcelas/), { target: { value: '2' } });
      fireEvent.change(screen.getByLabelText(/Conta/), { target: { value: '1' } });
      fireEvent.change(screen.getByLabelText(/Categoria/), { target: { value: '20' } });
      fireEvent.click(screen.getByRole('button', { name: 'Selecione o mês' }));
      fireEvent.click(screen.getByRole('button', { name: 'Mai' }));

      const errVar = dispatchAndCaptureSyncError(() => {
        fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
      });
      expect(errVar).toBeInstanceOf(Error);
      expect((errVar as Error).message).toBe('Falha síncrona variável');

      fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
      fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
      expect(syncThrowVar).toHaveBeenCalledTimes(2);
      expect(syncThrowVar.mock.calls[1][2]).toBe(syncThrowVar.mock.calls[0][2]);
      fireEvent.keyDown(document, { key: 'Escape' });
      fireEvent.click(screen.getByRole('button', { name: 'Cancelar' }));
      fireEvent.click(screen.getByRole('button', { name: 'Fechar modal' }));
      expect(onCloseVar).not.toHaveBeenCalled();

      rerenderVar(
        <MovimentacaoVariavelFormModal
          isOpen={true}
          onClose={onCloseVar}
          tipo="despesa"
          onSubmit={syncThrowVar}
          isPending={true}
        />
      );
      expect(screen.getByRole('button', { name: 'Salvando...' })).toHaveProperty('disabled', true);
      expect(screen.getByRole('button', { name: 'Cancelar' })).toHaveProperty('disabled', true);
      expect(screen.getByRole('button', { name: 'Fechar modal' })).toHaveProperty('disabled', true);
      expect(screen.getByLabelText(/Descrição/)).toHaveProperty('disabled', true);
    });

    it('não rotaciona Idempotency-Key por espaços aparados e ignora callbacks tardios após fechamento programático nos modais base', () => {
      const onCloseFixa = vi.fn();
      const submitFixa = vi.fn();
      const { rerender: rerenderFixa } = render(
        <MovimentacaoFixaFormModal
          isOpen={true}
          onClose={onCloseFixa}
          tipo="despesa"
          onSubmit={submitFixa}
          isPending={false}
        />
      );

      fireEvent.change(screen.getByLabelText(/Descrição/), { target: { value: 'Internet' } });
      fireEvent.change(screen.getByLabelText(/Valor/), { target: { value: '120,00' } });
      fireEvent.change(screen.getByLabelText(/Conta/), { target: { value: '1' } });
      fireEvent.change(screen.getByLabelText(/Categoria/), { target: { value: '20' } });
      fireEvent.change(screen.getByRole('textbox', { name: /Observações/ }), { target: { value: 'Fibra' } });

      submitFixa.mockImplementationOnce((_payload, callbacks) => {
        callbacks.onError(new ApiError('Timeout', 408));
      });
      fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
      const keyFixa = submitFixa.mock.calls[0][2];

      fireEvent.change(screen.getByLabelText(/Descrição/), { target: { value: '  Internet  ' } });
      fireEvent.change(screen.getByRole('textbox', { name: /Observações/ }), { target: { value: '  Fibra ' } });

      let staleFixaCallbacks!: { onSuccess: () => void; onError: (err: Error) => void };
      submitFixa.mockImplementationOnce((_payload, callbacks) => {
        staleFixaCallbacks = callbacks;
      });
      fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
      expect(submitFixa.mock.calls[1][2]).toBe(keyFixa);

      rerenderFixa(
        <MovimentacaoFixaFormModal
          isOpen={false}
          onClose={onCloseFixa}
          tipo="despesa"
          onSubmit={submitFixa}
          isPending={false}
        />
      );
      rerenderFixa(
        <MovimentacaoFixaFormModal
          isOpen={true}
          onClose={onCloseFixa}
          tipo="despesa"
          onSubmit={submitFixa}
          isPending={false}
        />
      );

      act(() => {
        staleFixaCallbacks.onError(new ApiError('Falha tardia fixa', 500));
        staleFixaCallbacks.onSuccess();
      });
      expect(screen.queryByText('Falha tardia fixa')).toBeNull();
      expect(onCloseFixa).not.toHaveBeenCalled();

      cleanup();

      const onCloseVar = vi.fn();
      const submitVar = vi.fn();
      const { rerender: rerenderVar } = render(
        <MovimentacaoVariavelFormModal
          isOpen={true}
          onClose={onCloseVar}
          tipo="despesa"
          onSubmit={submitVar}
          isPending={false}
        />
      );

      fireEvent.change(screen.getByLabelText(/Descrição/), { target: { value: 'Teclado' } });
      fireEvent.change(screen.getByLabelText(/Valor Parcela/), { target: { value: '100,00' } });
      fireEvent.change(screen.getByLabelText(/Qtd\. Parcelas/), { target: { value: '2' } });
      fireEvent.change(screen.getByLabelText(/Conta/), { target: { value: '1' } });
      fireEvent.change(screen.getByLabelText(/Categoria/), { target: { value: '20' } });
      fireEvent.click(screen.getByRole('button', { name: 'Selecione o mês' }));
      fireEvent.click(screen.getByRole('button', { name: 'Mai' }));
      fireEvent.change(screen.getByLabelText(/Local da Compra/), { target: { value: 'Kabum' } });

      submitVar.mockImplementationOnce((_payload, callbacks) => {
        callbacks.onError(new ApiError('Timeout', 408));
      });
      fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
      const keyVar = submitVar.mock.calls[0][2];

      fireEvent.change(screen.getByLabelText(/Descrição/), { target: { value: '  Teclado  ' } });
      fireEvent.change(screen.getByLabelText(/Local da Compra/), { target: { value: ' Kabum ' } });

      let staleVarCallbacks!: { onSuccess: () => void; onError: (err: Error) => void };
      submitVar.mockImplementationOnce((_payload, callbacks) => {
        staleVarCallbacks = callbacks;
      });
      fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
      expect(submitVar.mock.calls[1][2]).toBe(keyVar);

      rerenderVar(
        <MovimentacaoVariavelFormModal
          isOpen={false}
          onClose={onCloseVar}
          tipo="despesa"
          onSubmit={submitVar}
          isPending={false}
        />
      );
      rerenderVar(
        <MovimentacaoVariavelFormModal
          isOpen={true}
          onClose={onCloseVar}
          tipo="despesa"
          onSubmit={submitVar}
          isPending={false}
        />
      );

      act(() => {
        staleVarCallbacks.onError(new ApiError('Falha tardia variável', 500));
        staleVarCallbacks.onSuccess();
      });
      expect(screen.queryByText('Falha tardia variável')).toBeNull();
      expect(onCloseVar).not.toHaveBeenCalled();
    });
  });
});
