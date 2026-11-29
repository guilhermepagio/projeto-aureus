package com.guilhermepagio.aureus.backend.repository;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Projeção agregada de lançamentos parcelados agrupados por conta ou categoria e intervalo mensal.
 */
public interface VariavelBucketProjection {
    Long getGroupId();

    LocalDate getMesInicio();

    LocalDate getMesFim();

    BigDecimal getTotalValor();

    Long getItemCount();
}
