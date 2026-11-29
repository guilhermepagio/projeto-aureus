package com.guilhermepagio.aureus.backend.repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.guilhermepagio.aureus.backend.domain.DespesaVariavel;

public interface DespesaVariavelRepository extends JpaRepository<DespesaVariavel, Long> {
    @EntityGraph(attributePaths = {"conta", "categoria"})
    List<DespesaVariavel> findAllByOrderByDescricaoAsc();

    List<DespesaVariavel> findByUsuarioId(String usuarioId);

    @Query(value = """
            SELECT conta_id AS groupId,
                   CAST(date_trunc('month', data_inicio) AS DATE) AS mesInicio,
                   CAST(date_trunc('month', data_fim) AS DATE) AS mesFim,
                   COALESCE(SUM(valor_parcela), 0) AS totalValor,
                   COUNT(*) AS itemCount
            FROM despesas_variaveis
            WHERE usuario_id = :usuarioId
              AND data_inicio IS NOT NULL
              AND data_fim IS NOT NULL
              AND quantidade_parcelas > 0
              AND data_fim >= :startDate
              AND data_inicio <= :endDate
            GROUP BY conta_id, CAST(date_trunc('month', data_inicio) AS DATE), CAST(date_trunc('month', data_fim) AS DATE)
            """, nativeQuery = true)
    List<VariavelBucketProjection> sumValorAgrupadoPorContaNoPeriodo(
            @Param("usuarioId") String usuarioId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate);

    @Query(value = """
            SELECT categoria_id AS groupId,
                   CAST(date_trunc('month', data_inicio) AS DATE) AS mesInicio,
                   CAST(date_trunc('month', data_fim) AS DATE) AS mesFim,
                   COALESCE(SUM(valor_parcela), 0) AS totalValor,
                   COUNT(*) AS itemCount
            FROM despesas_variaveis
            WHERE usuario_id = :usuarioId
              AND data_inicio IS NOT NULL
              AND data_fim IS NOT NULL
              AND quantidade_parcelas > 0
              AND data_fim >= :startDate
              AND data_inicio <= :endDate
            GROUP BY categoria_id, CAST(date_trunc('month', data_inicio) AS DATE), CAST(date_trunc('month', data_fim) AS DATE)
            """, nativeQuery = true)
    List<VariavelBucketProjection> sumValorAgrupadoPorCategoriaNoPeriodo(
            @Param("usuarioId") String usuarioId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate);

    @Query(value = """
            SELECT COALESCE(SUM(
                valor_parcela * LEAST(
                    CAST(quantidade_parcelas AS NUMERIC),
                    CAST(((EXTRACT(YEAR FROM CAST(:startDate AS DATE)) * 12 + EXTRACT(MONTH FROM CAST(:startDate AS DATE)))
                        - (EXTRACT(YEAR FROM CAST(data_inicio AS DATE)) * 12 + EXTRACT(MONTH FROM CAST(data_inicio AS DATE)))) AS NUMERIC)
                )
            ), 0)
            FROM despesas_variaveis
            WHERE usuario_id = :usuarioId
              AND data_inicio IS NOT NULL
              AND quantidade_parcelas > 0
              AND data_inicio < :startDate
            """, nativeQuery = true)
    BigDecimal sumHistoricoAntesDeMes(
            @Param("usuarioId") String usuarioId,
            @Param("startDate") LocalDate startDate);
}
