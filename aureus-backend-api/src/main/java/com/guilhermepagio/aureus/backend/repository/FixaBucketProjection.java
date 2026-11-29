package com.guilhermepagio.aureus.backend.repository;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Projeção agregada de lançamentos fixos agrupados por conta ou categoria e mês inicial.
 */
public interface FixaBucketProjection {
    Long getGroupId();

    LocalDate getMesInicio();

    BigDecimal getTotalValor();

    Long getItemCount();
}
