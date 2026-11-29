package com.guilhermepagio.aureus.backend.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.Set;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

class FixaEntityValidationTest {

    private static ValidatorFactory validatorFactory;
    private static Validator validator;

    @BeforeAll
    static void setUpValidator() {
        validatorFactory = Validation.buildDefaultValidatorFactory();
        validator = validatorFactory.getValidator();
    }

    @AfterAll
    static void closeValidator() {
        if (validatorFactory != null) {
            validatorFactory.close();
        }
    }

    @Test
    @DisplayName("DespesaFixa deve aceitar centavos no teto 9999999.99 e rejeitar excedente ou mais de 2 decimais")
    void deveValidarTetoEDigitosEmDespesaFixa() {
        assertThat(validarDespesa(new BigDecimal("9999999.99"))).isEmpty();
        assertThat(validarDespesa(new BigDecimal("10000000.00"))).isNotEmpty();
        assertThat(validarDespesa(new BigDecimal("10.123"))).isNotEmpty();
    }

    @Test
    @DisplayName("ReceitaFixa deve aceitar centavos no teto 9999999.99 e rejeitar excedente ou mais de 2 decimais")
    void deveValidarTetoEDigitosEmReceitaFixa() {
        assertThat(validarReceita(new BigDecimal("9999999.99"))).isEmpty();
        assertThat(validarReceita(new BigDecimal("10000000.00"))).isNotEmpty();
        assertThat(validarReceita(new BigDecimal("10.123"))).isNotEmpty();
    }

    private Set<ConstraintViolation<DespesaFixa>> validarDespesa(final BigDecimal valor) {
        final DespesaFixa despesa = new DespesaFixa();
        despesa.setDescricao("Aluguel");
        despesa.setValor(valor);
        despesa.setConta(new Conta(1L, "Banco", null));
        despesa.setCategoria(new Categoria(1L, "Moradia", null));
        return validator.validate(despesa);
    }

    private Set<ConstraintViolation<ReceitaFixa>> validarReceita(final BigDecimal valor) {
        final ReceitaFixa receita = new ReceitaFixa();
        receita.setDescricao("Salário");
        receita.setValor(valor);
        receita.setConta(new Conta(1L, "Banco", null));
        receita.setCategoria(new Categoria(1L, "Renda", null));
        return validator.validate(receita);
    }
}
