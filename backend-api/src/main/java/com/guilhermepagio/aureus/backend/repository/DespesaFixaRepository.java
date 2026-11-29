package com.guilhermepagio.aureus.backend.repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.guilhermepagio.aureus.backend.domain.DespesaFixa;

public interface DespesaFixaRepository extends JpaRepository<DespesaFixa, Long> {
    @EntityGraph(attributePaths = {"conta", "categoria"})
    List<DespesaFixa> findAllByOrderByDescricaoAsc();

    List<DespesaFixa> findByUsuarioId(String usuarioId);

    @Query(value = """
            SELECT conta_id AS groupId,
                   CASE WHEN data_inicio IS NULL THEN NULL ELSE CAST(date_trunc('month', data_inicio) AS DATE) END AS mesInicio,
                   COALESCE(SUM(valor), 0) AS totalValor,
                   COUNT(*) AS itemCount
            FROM despesas_fixas
            WHERE usuario_id = :usuarioId
              AND (data_inicio IS NULL OR data_inicio <= :endDate)
            GROUP BY conta_id, CASE WHEN data_inicio IS NULL THEN NULL ELSE CAST(date_trunc('month', data_inicio) AS DATE) END
            """, nativeQuery = true)
    List<FixaBucketProjection> sumValorAgrupadoPorContaAte(
            @Param("usuarioId") String usuarioId,
            @Param("endDate") LocalDate endDate);

    @Query(value = """
            SELECT categoria_id AS groupId,
                   CASE WHEN data_inicio IS NULL THEN NULL ELSE CAST(date_trunc('month', data_inicio) AS DATE) END AS mesInicio,
                   COALESCE(SUM(valor), 0) AS totalValor,
                   COUNT(*) AS itemCount
            FROM despesas_fixas
            WHERE usuario_id = :usuarioId
              AND (data_inicio IS NULL OR data_inicio <= :endDate)
            GROUP BY categoria_id, CASE WHEN data_inicio IS NULL THEN NULL ELSE CAST(date_trunc('month', data_inicio) AS DATE) END
            """, nativeQuery = true)
    List<FixaBucketProjection> sumValorAgrupadoPorCategoriaAte(
            @Param("usuarioId") String usuarioId,
            @Param("endDate") LocalDate endDate);

    @Query(value = """
            SELECT COALESCE(SUM(
                valor * ((EXTRACT(YEAR FROM CAST(:startDate AS DATE)) * 12 + EXTRACT(MONTH FROM CAST(:startDate AS DATE)))
                       - (EXTRACT(YEAR FROM CAST(data_inicio AS DATE)) * 12 + EXTRACT(MONTH FROM CAST(data_inicio AS DATE))))
            ), 0)
            FROM despesas_fixas
            WHERE usuario_id = :usuarioId
              AND data_inicio IS NOT NULL
              AND data_inicio < :startDate
            """, nativeQuery = true)
    BigDecimal sumHistoricoAntesDeMes(
            @Param("usuarioId") String usuarioId,
            @Param("startDate") LocalDate startDate);
}
