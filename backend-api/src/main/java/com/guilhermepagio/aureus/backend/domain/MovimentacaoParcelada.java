package com.guilhermepagio.aureus.backend.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

/**
 * Contrato comum para lançamentos parcelados com cálculo de total e projeção do período.
 */
public interface MovimentacaoParcelada {

    BigDecimal getValorParcela();

    Integer getQuantidadeParcelas();

    LocalDate getDataInicio();

    void setDataInicio(LocalDate dataInicio);

    void setDataFim(LocalDate dataFim);

    default BigDecimal calcularValorTotal() {
        final BigDecimal valorParcela = getValorParcela();
        final Integer quantidadeParcelas = getQuantidadeParcelas();
        if (valorParcela == null || quantidadeParcelas == null || quantidadeParcelas <= 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return valorParcela.multiply(BigDecimal.valueOf(quantidadeParcelas)).setScale(2, RoundingMode.HALF_UP);
    }

    default LocalDate calcularUltimaParcela() {
        final LocalDate dataInicio = getDataInicio();
        final Integer quantidadeParcelas = getQuantidadeParcelas();
        if (dataInicio == null || quantidadeParcelas == null || quantidadeParcelas <= 0) {
            return null;
        }
        return dataInicio.withDayOfMonth(1).plusMonths(quantidadeParcelas - 1);
    }

    default void normalizarPeriodoParcelamento() {
        final LocalDate ultimaParcela = calcularUltimaParcela();
        if (ultimaParcela != null) {
            setDataInicio(getDataInicio().withDayOfMonth(1));
            setDataFim(ultimaParcela);
        } else {
            setDataFim(null);
        }
    }
}
