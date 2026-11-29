import React, { useState } from 'react';
import { describe, it, expect, vi, afterEach } from 'vitest';
import { render, screen, fireEvent, cleanup } from '@testing-library/react';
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

const mockMutateDespesaFixaCreate = vi.fn();
const mockMutateDespesaFixaUpdate = vi.fn();
vi.mock('../../hooks/useDespesasFixas', () => ({
  useCreateDespesaFixa: () => ({ mutate: mockMutateDespesaFixaCreate, isPending: false }),
  useUpdateDespesaFixa: () => ({ mutate: mockMutateDespesaFixaUpdate, isPending: false }),
}));

const mockMutateReceitaFixaCreate = vi.fn();
const mockMutateReceitaFixaUpdate = vi.fn();
vi.mock('../../hooks/useReceitasFixas', () => ({
  useCreateReceitaFixa: () => ({ mutate: mockMutateReceitaFixaCreate, isPending: false }),
  useUpdateReceitaFixa: () => ({ mutate: mockMutateReceitaFixaUpdate, isPending: false }),
}));

const mockMutateDespesaVariavelCreate = vi.fn();
const mockMutateDespesaVariavelUpdate = vi.fn();
vi.mock('../../hooks/useDespesasVariaveis', () => ({
  useCreateDespesaVariavel: () => ({ mutate: mockMutateDespesaVariavelCreate, isPending: false }),
  useUpdateDespesaVariavel: () => ({ mutate: mockMutateDespesaVariavelUpdate, isPending: false }),
}));

const mockMutateReceitaVariavelCreate = vi.fn();
const mockMutateReceitaVariavelUpdate = vi.fn();
vi.mock('../../hooks/useReceitasVariaveis', () => ({
  useCreateReceitaVariavel: () => ({ mutate: mockMutateReceitaVariavelCreate, isPending: false }),
  useUpdateReceitaVariavel: () => ({ mutate: mockMutateReceitaVariavelUpdate, isPending: false }),
}));

describe('MovimentacaoForm - Componentes Compartilhados', () => {
  afterEach(() => {
    cleanup();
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

      expect(mockMutateReceitaFixaUpdate).toHaveBeenCalledWith(
        expect.objectContaining({
          id: 15,
          descricao: 'Consultoria',
          valor: 3500,
        }),
        expect.any(Object)
      );
    });

    it('renderiza DespesaVariavelFormModal e submete delegação de criação com campos de compra', () => {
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

      fireEvent.change(screen.getByLabelText(/Descrição/), { target: { value: 'Notebook Novo' } });
      fireEvent.change(screen.getByLabelText(/Local da Compra/), { target: { value: 'Amazon' } });
      fireEvent.change(screen.getByLabelText(/Valor Parcela/), { target: { value: '400,00' } });
      fireEvent.change(screen.getByLabelText(/Qtd\. Parcelas/), { target: { value: '5' } });
      fireEvent.change(screen.getByLabelText(/Conta/), { target: { value: '2' } });
      fireEvent.change(screen.getByLabelText(/Categoria/), { target: { value: '20' } });

      const monthPickerBtn = screen.getByRole('button', { name: 'Selecione o mês' });
      fireEvent.click(monthPickerBtn);
      fireEvent.click(screen.getByRole('button', { name: 'Mai' }));

      fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));

      expect(mockMutateDespesaVariavelCreate).toHaveBeenCalledWith(
        expect.objectContaining({
          data: expect.objectContaining({
            descricao: 'Notebook Novo',
            localCompra: 'Amazon',
            valorParcela: 400,
            quantidadeParcelas: 5,
            conta: { id: 2 },
            categoria: { id: 20 },
          }),
          idempotencyKey: expect.stringMatching(UUID_REGEX),
        }),
        expect.any(Object)
      );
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

      expect(mockMutateReceitaVariavelUpdate).toHaveBeenCalledWith(
        expect.objectContaining({
          id: 88,
          descricao: 'Projeto Freelance',
          valorParcela: 1500,
          quantidadeParcelas: 3,
          conta: { id: 1 },
          categoria: { id: 10 },
        }),
        expect.any(Object)
      );
    });
  });

  describe('Ciclo de Idempotency-Key nos modais de movimentação', () => {
    it('reaproveita UUID após erro de rede (0) e timeout (408) sem edição, e rotaciona após edição inclusive observacoes, HTTP 4xx/5xx, 200 e reabertura em DespesaFixaFormModal', () => {
      mockMutateDespesaFixaCreate.mockReset();
      const onClose = vi.fn();

      const { rerender } = render(
        <DespesaFixaFormModal isOpen={true} onClose={onClose} despesaToEdit={null} />
      );

      fireEvent.change(screen.getByRole('textbox', { name: /Descrição/ }), { target: { value: 'Internet' } });
      fireEvent.change(screen.getByRole('textbox', { name: /Valor/ }), { target: { value: '12000' } });
      fireEvent.change(screen.getByRole('combobox', { name: /Categoria/ }), { target: { value: '20' } });
      fireEvent.change(screen.getByRole('combobox', { name: /Conta/ }), { target: { value: '1' } });
      fireEvent.change(screen.getByRole('textbox', { name: /Observações/ }), { target: { value: 'Obs inicial' } });

      // 1. Falha de rede (ApiError status 0) preserva campos e reaproveita UUID
      mockMutateDespesaFixaCreate.mockImplementationOnce((_vars, callbacks) => {
        callbacks.onError(new ApiError('Failed to fetch', 0));
      });
      fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
      const key1 = mockMutateDespesaFixaCreate.mock.calls[0][0].idempotencyKey;
      expect(key1).toMatch(UUID_REGEX);
      expect(screen.getByRole('alert').textContent).toBe('Failed to fetch');
      expect((screen.getByRole('textbox', { name: /Descrição/ }) as HTMLInputElement).value).toBe('Internet');
      expect((screen.getByRole('textbox', { name: /Observações/ }) as HTMLTextAreaElement).value).toBe('Obs inicial');

      // 2. Reenvio sem edição -> timeout (408) também reaproveita exatamente a mesma chave
      mockMutateDespesaFixaCreate.mockImplementationOnce((_vars, callbacks) => {
        callbacks.onError(new ApiError('Timeout', 408));
      });
      fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
      const key2 = mockMutateDespesaFixaCreate.mock.calls[1][0].idempotencyKey;
      expect(key2).toBe(key1);
      expect(screen.getByRole('alert').textContent).toBe('Timeout');

      // 3. Edição em observações rotaciona UUID
      fireEvent.change(screen.getByRole('textbox', { name: /Observações/ }), { target: { value: 'Obs editada' } });
      mockMutateDespesaFixaCreate.mockImplementationOnce((_vars, callbacks) => {
        callbacks.onError(new ApiError('Payload divergente', 422));
      });
      fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
      const key3 = mockMutateDespesaFixaCreate.mock.calls[2][0].idempotencyKey;
      expect(key3).toMatch(UUID_REGEX);
      expect(key3).not.toBe(key2);

      // 4. Reenvio após HTTP 4xx/5xx sem edição já usa nova chave gerada no onError
      mockMutateDespesaFixaCreate.mockImplementationOnce((_vars, callbacks) => {
        callbacks.onError(new ApiError('Erro interno', 500));
      });
      fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
      const key4 = mockMutateDespesaFixaCreate.mock.calls[3][0].idempotencyKey;
      expect(key4).toMatch(UUID_REGEX);
      expect(key4).not.toBe(key3);

      // 5. Sucesso 200 rotaciona chave e fecha modal
      mockMutateDespesaFixaCreate.mockImplementationOnce((_vars, callbacks) => {
        callbacks.onSuccess();
      });
      fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
      const key5 = mockMutateDespesaFixaCreate.mock.calls[4][0].idempotencyKey;
      expect(key5).toMatch(UUID_REGEX);
      expect(key5).not.toBe(key4);
      expect(onClose).toHaveBeenCalledTimes(1);

      // 6. Reabertura do modal gera novo UUID
      rerender(<DespesaFixaFormModal isOpen={false} onClose={onClose} despesaToEdit={null} />);
      rerender(<DespesaFixaFormModal isOpen={true} onClose={onClose} despesaToEdit={null} />);
      fireEvent.change(screen.getByRole('textbox', { name: /Descrição/ }), { target: { value: 'Água' } });
      fireEvent.change(screen.getByRole('textbox', { name: /Valor/ }), { target: { value: '9000' } });
      fireEvent.change(screen.getByRole('combobox', { name: /Categoria/ }), { target: { value: '20' } });
      fireEvent.change(screen.getByRole('combobox', { name: /Conta/ }), { target: { value: '1' } });
      fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
      const key6 = mockMutateDespesaFixaCreate.mock.calls[5][0].idempotencyKey;
      expect(key6).toMatch(UUID_REGEX);
      expect(key6).not.toBe(key5);
    });

    it('propaga { data, idempotencyKey } em ReceitaFixaFormModal e ReceitaVariavelFormModal com ciclo completo de chave', () => {
      mockMutateReceitaFixaCreate.mockReset();
      mockMutateReceitaVariavelCreate.mockReset();
      const onCloseFixa = vi.fn();

      const { rerender: rerenderFixa } = render(
        <ReceitaFixaFormModal isOpen={true} onClose={onCloseFixa} receitaToEdit={null} />
      );
      fireEvent.change(screen.getByRole('textbox', { name: /Descrição/ }), { target: { value: 'Salário' } });
      fireEvent.change(screen.getByRole('textbox', { name: /Valor/ }), { target: { value: '500000' } });
      fireEvent.change(screen.getByRole('combobox', { name: /Categoria/ }), { target: { value: '10' } });
      fireEvent.change(screen.getByRole('combobox', { name: /Conta/ }), { target: { value: '1' } });

      // 1. Erro de rede (0) mantém mesmo UUID e encaminha payload
      mockMutateReceitaFixaCreate.mockImplementationOnce((_vars, callbacks) => {
        callbacks.onError(new ApiError('Failed to fetch', 0));
      });
      fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
      expect(mockMutateReceitaFixaCreate.mock.calls[0][0].data).toEqual({
        descricao: 'Salário',
        valor: 5000,
        conta: { id: 1 },
        categoria: { id: 10 },
        observacoes: '',
      });
      const rfKey1 = mockMutateReceitaFixaCreate.mock.calls[0][0].idempotencyKey;
      expect(rfKey1).toMatch(UUID_REGEX);

      // 2. Reenvio sem edição após 0 reaproveita rfKey1; resposta 500 rotaciona
      mockMutateReceitaFixaCreate.mockImplementationOnce((_vars, callbacks) => {
        callbacks.onError(new ApiError('Erro interno', 500));
      });
      fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
      const rfKey2 = mockMutateReceitaFixaCreate.mock.calls[1][0].idempotencyKey;
      expect(rfKey2).toBe(rfKey1);

      // 3. Próxima tentativa após 500 usa chave rotacionada; 200 fecha modal e rotaciona
      mockMutateReceitaFixaCreate.mockImplementationOnce((_vars, callbacks) => {
        callbacks.onSuccess();
      });
      fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
      const rfKey3 = mockMutateReceitaFixaCreate.mock.calls[2][0].idempotencyKey;
      expect(rfKey3).toMatch(UUID_REGEX);
      expect(rfKey3).not.toBe(rfKey2);
      expect(onCloseFixa).toHaveBeenCalledTimes(1);

      // 4. Reabertura gera novo UUID
      rerenderFixa(<ReceitaFixaFormModal isOpen={false} onClose={onCloseFixa} receitaToEdit={null} />);
      rerenderFixa(<ReceitaFixaFormModal isOpen={true} onClose={onCloseFixa} receitaToEdit={null} />);
      fireEvent.change(screen.getByRole('textbox', { name: /Descrição/ }), { target: { value: 'Bônus' } });
      fireEvent.change(screen.getByRole('textbox', { name: /Valor/ }), { target: { value: '100000' } });
      fireEvent.change(screen.getByRole('combobox', { name: /Categoria/ }), { target: { value: '10' } });
      fireEvent.change(screen.getByRole('combobox', { name: /Conta/ }), { target: { value: '1' } });
      fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
      const rfKey4 = mockMutateReceitaFixaCreate.mock.calls[3][0].idempotencyKey;
      expect(rfKey4).toMatch(UUID_REGEX);
      expect(rfKey4).not.toBe(rfKey3);

      cleanup();

      render(<ReceitaVariavelFormModal isOpen={true} onClose={vi.fn()} receitaToEdit={null} />);
      fireEvent.change(screen.getByLabelText(/Descrição/), { target: { value: 'Freela' } });
      fireEvent.change(screen.getByLabelText(/Valor Parcela/), { target: { value: '1200,00' } });
      fireEvent.change(screen.getByLabelText(/Qtd\. Parcelas/), { target: { value: '2' } });
      fireEvent.change(screen.getByLabelText(/Conta/), { target: { value: '1' } });
      fireEvent.change(screen.getByLabelText(/Categoria/), { target: { value: '10' } });
      fireEvent.click(screen.getByRole('button', { name: 'Selecione o mês' }));
      fireEvent.click(screen.getByRole('button', { name: 'Mai' }));

      mockMutateReceitaVariavelCreate.mockImplementationOnce((_vars, callbacks) => {
        callbacks.onError(new ApiError('Timeout', 408));
      });
      fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
      const keyVar1 = mockMutateReceitaVariavelCreate.mock.calls[0][0].idempotencyKey;
      expect(keyVar1).toMatch(UUID_REGEX);

      // Reenvio sem edição reaproveita keyVar1
      mockMutateReceitaVariavelCreate.mockImplementationOnce((_vars, callbacks) => {
        callbacks.onError(new ApiError('Failed to fetch', 0));
      });
      fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
      expect(mockMutateReceitaVariavelCreate.mock.calls[1][0].idempotencyKey).toBe(keyVar1);

      // Edição de observações rotaciona
      fireEvent.change(screen.getByRole('textbox', { name: /Observações/ }), { target: { value: 'Nota' } });
      fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
      const keyVar3 = mockMutateReceitaVariavelCreate.mock.calls[2][0].idempotencyKey;
      expect(keyVar3).toMatch(UUID_REGEX);
      expect(keyVar3).not.toBe(keyVar1);
    });

    it('reaproveita e rotaciona UUID em DespesaVariavelFormModal incluindo observações e erro 5xx', () => {
      mockMutateDespesaVariavelCreate.mockReset();

      render(<DespesaVariavelFormModal isOpen={true} onClose={vi.fn()} despesaToEdit={null} />);
      fireEvent.change(screen.getByLabelText(/Descrição/), { target: { value: 'Monitor' } });
      fireEvent.change(screen.getByLabelText(/Valor Parcela/), { target: { value: '300,00' } });
      fireEvent.change(screen.getByLabelText(/Qtd\. Parcelas/), { target: { value: '3' } });
      fireEvent.change(screen.getByLabelText(/Conta/), { target: { value: '1' } });
      fireEvent.change(screen.getByLabelText(/Categoria/), { target: { value: '20' } });
      fireEvent.click(screen.getByRole('button', { name: 'Selecione o mês' }));
      fireEvent.click(screen.getByRole('button', { name: 'Mai' }));

      mockMutateDespesaVariavelCreate.mockImplementationOnce((_vars, callbacks) => {
        callbacks.onError(new ApiError('Network down', 0));
      });
      fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
      const k1 = mockMutateDespesaVariavelCreate.mock.calls[0][0].idempotencyKey;

      mockMutateDespesaVariavelCreate.mockImplementationOnce((_vars, callbacks) => {
        callbacks.onError(new ApiError('Erro servidor', 500));
      });
      fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
      const k2 = mockMutateDespesaVariavelCreate.mock.calls[1][0].idempotencyKey;
      expect(k2).toBe(k1);

      mockMutateDespesaVariavelCreate.mockImplementationOnce((_vars, callbacks) => {
        callbacks.onError(new ApiError('Timeout', 408));
      });
      fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
      const k3 = mockMutateDespesaVariavelCreate.mock.calls[2][0].idempotencyKey;
      expect(k3).toMatch(UUID_REGEX);
      expect(k3).not.toBe(k2);

      fireEvent.change(screen.getByRole('textbox', { name: /Observações/ }), { target: { value: 'Obs DV' } });
      fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
      const k4 = mockMutateDespesaVariavelCreate.mock.calls[3][0].idempotencyKey;
      expect(k4).toMatch(UUID_REGEX);
      expect(k4).not.toBe(k3);
    });

    it('rotaciona UUID após erro 0/408 ao editar qualquer campo de MovimentacaoFixa e DespesaVariavelFormModal', () => {
      mockMutateDespesaFixaCreate.mockReset();
      mockMutateDespesaVariavelCreate.mockReset();

      // Movimentação fixa: descricao, valor, conta, categoria
      render(<DespesaFixaFormModal isOpen={true} onClose={vi.fn()} despesaToEdit={null} />);
      fireEvent.change(screen.getByRole('textbox', { name: /Descrição/ }), { target: { value: 'Luz' } });
      fireEvent.change(screen.getByRole('textbox', { name: /Valor/ }), { target: { value: '20000' } });
      fireEvent.change(screen.getByRole('combobox', { name: /Categoria/ }), { target: { value: '20' } });
      fireEvent.change(screen.getByRole('combobox', { name: /Conta/ }), { target: { value: '1' } });

      mockMutateDespesaFixaCreate.mockImplementation((_vars, callbacks) => {
        callbacks.onError(new ApiError('Timeout', 408));
      });
      fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
      let prevFixaKey = mockMutateDespesaFixaCreate.mock.calls[0][0].idempotencyKey;

      const fixaEdits = [
        () => fireEvent.change(screen.getByRole('textbox', { name: /Descrição/ }), { target: { value: 'Luz Residencial' } }),
        () => fireEvent.change(screen.getByRole('textbox', { name: /Valor/ }), { target: { value: '25000' } }),
        () => fireEvent.change(screen.getByRole('combobox', { name: /Conta/ }), { target: { value: '2' } }),
        () => fireEvent.change(screen.getByRole('combobox', { name: /Categoria/ }), { target: { value: '10' } }),
      ];
      fixaEdits.forEach((applyEdit, idx) => {
        applyEdit();
        fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
        const nextKey = mockMutateDespesaFixaCreate.mock.calls[idx + 1][0].idempotencyKey;
        expect(nextKey).toMatch(UUID_REGEX);
        expect(nextKey).not.toBe(prevFixaKey);
        prevFixaKey = nextKey;
      });

      cleanup();

      // Despesa variável: descricao, valorParcela, quantidadeParcelas, dataInicio, conta, categoria, localCompra, dataCompra
      render(<DespesaVariavelFormModal isOpen={true} onClose={vi.fn()} despesaToEdit={null} />);
      fireEvent.change(screen.getByLabelText(/Descrição/), { target: { value: 'Cadeira' } });
      fireEvent.change(screen.getByLabelText(/Valor Parcela/), { target: { value: '100,00' } });
      fireEvent.change(screen.getByLabelText(/Qtd\. Parcelas/), { target: { value: '2' } });
      fireEvent.change(screen.getByLabelText(/Conta/), { target: { value: '1' } });
      fireEvent.change(screen.getByLabelText(/Categoria/), { target: { value: '20' } });
      fireEvent.click(screen.getByRole('button', { name: 'Selecione o mês' }));
      fireEvent.click(screen.getByRole('button', { name: 'Mai' }));

      mockMutateDespesaVariavelCreate.mockImplementation((_vars, callbacks) => {
        callbacks.onError(new ApiError('Failed to fetch', 0));
      });
      fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
      let prevVarKey = mockMutateDespesaVariavelCreate.mock.calls[0][0].idempotencyKey;

      const varEdits = [
        () => fireEvent.change(screen.getByLabelText(/Descrição/), { target: { value: 'Cadeira Gamer' } }),
        () => fireEvent.change(screen.getByLabelText(/Valor Parcela/), { target: { value: '150,00' } }),
        () => fireEvent.change(screen.getByLabelText(/Qtd\. Parcelas/), { target: { value: '3' } }),
        () => {
          fireEvent.click(screen.getByRole('button', { name: /Mai/ }));
          fireEvent.click(screen.getByRole('button', { name: 'Jun' }));
        },
        () => fireEvent.change(screen.getByLabelText(/Conta/), { target: { value: '2' } }),
        () => fireEvent.change(screen.getByLabelText(/Categoria/), { target: { value: '10' } }),
        () => fireEvent.change(screen.getByLabelText(/Local da Compra/), { target: { value: 'Kabum' } }),
        () => {
          fireEvent.click(document.getElementById('despesa-dataCompra') as HTMLElement);
          fireEvent.click(screen.getByRole('button', { name: 'Hoje' }));
        },
      ];
      varEdits.forEach((applyEdit, idx) => {
        applyEdit();
        fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
        const nextKey = mockMutateDespesaVariavelCreate.mock.calls[idx + 1][0].idempotencyKey;
        expect(nextKey).toMatch(UUID_REGEX);
        expect(nextKey).not.toBe(prevVarKey);
        prevVarKey = nextKey;
      });
    });

    it('bloqueia duplo envio concorrente em MovimentacaoFixaFormModal e MovimentacaoVariavelFormModal', () => {
      const handleFixaSubmit = vi.fn();
      render(
        <MovimentacaoFixaFormModal
          isOpen={true}
          onClose={vi.fn()}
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

      handleFixaSubmit.mock.calls[0][1].onError(new ApiError('Timeout', 408));
      fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
      expect(handleFixaSubmit).toHaveBeenCalledTimes(2);
      expect(handleFixaSubmit.mock.calls[1][2]).toBe(handleFixaSubmit.mock.calls[0][2]);

      cleanup();

      const handleVarSubmit = vi.fn();
      render(
        <MovimentacaoVariavelFormModal
          isOpen={true}
          onClose={vi.fn()}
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

      handleVarSubmit.mock.calls[0][1].onError(new ApiError('Network down', 0));
      fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));
      expect(handleVarSubmit).toHaveBeenCalledTimes(2);
      expect(handleVarSubmit.mock.calls[1][2]).toBe(handleVarSubmit.mock.calls[0][2]);
    });
  });
});
