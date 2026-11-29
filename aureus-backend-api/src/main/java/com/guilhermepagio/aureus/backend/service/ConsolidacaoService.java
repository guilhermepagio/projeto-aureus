package com.guilhermepagio.aureus.backend.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.guilhermepagio.aureus.backend.domain.Categoria;
import com.guilhermepagio.aureus.backend.domain.Conta;
import com.guilhermepagio.aureus.backend.domain.dto.ConsolidacaoPorCategoriaDTO;
import com.guilhermepagio.aureus.backend.domain.dto.ConsolidacaoPorCategoriaDTO.LinhaConsolidacaoCategoriaDTO;
import com.guilhermepagio.aureus.backend.domain.dto.ConsolidacaoPorContaDTO;
import com.guilhermepagio.aureus.backend.domain.dto.ConsolidacaoPorContaDTO.LinhaConsolidacaoDTO;
import com.guilhermepagio.aureus.backend.repository.CategoriaRepository;
import com.guilhermepagio.aureus.backend.repository.ContaRepository;
import com.guilhermepagio.aureus.backend.repository.DespesaFixaRepository;
import com.guilhermepagio.aureus.backend.repository.DespesaVariavelRepository;
import com.guilhermepagio.aureus.backend.repository.FixaBucketProjection;
import com.guilhermepagio.aureus.backend.repository.ReceitaFixaRepository;
import com.guilhermepagio.aureus.backend.repository.ReceitaVariavelRepository;
import com.guilhermepagio.aureus.backend.repository.VariavelBucketProjection;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class ConsolidacaoService {

    public static final Long SEM_CATEGORIA_ID = -1L;
    public static final Long SEM_CONTA_ID = -1L;
    private static final int WINDOW_MONTHS = 24;

    private final ContaRepository contaRepository;
    private final CategoriaRepository categoriaRepository;
    private final ReceitaFixaRepository receitaFixaRepository;
    private final ReceitaVariavelRepository receitaVariavelRepository;
    private final DespesaFixaRepository despesaFixaRepository;
    private final DespesaVariavelRepository despesaVariavelRepository;

    @Transactional(readOnly = true)
    public ConsolidacaoPorContaDTO calcularConsolidacaoPorConta(final String usuarioId, final String mesAno) {
        if (usuarioId == null) {
            throw new IllegalArgumentException("usuarioId não pode ser nulo");
        }
        if (mesAno == null) {
            throw new IllegalArgumentException("mesAno não pode ser nulo");
        }
        final long inicioNs = System.nanoTime();
        final YearMonth startMonth = YearMonth.parse(mesAno);
        final YearMonth endMonth = startMonth.plusMonths(WINDOW_MONTHS - 1L);
        final LocalDate startDate = startMonth.atDay(1);
        final LocalDate endDate = endMonth.atEndOfMonth();

        final List<Conta> contas = contaRepository.findByUsuarioId(usuarioId);
        final Map<Long, LinhaConsolidacaoDTO> receitasMap = new LinkedHashMap<>();
        final Map<Long, LinhaConsolidacaoDTO> despesasMap = new LinkedHashMap<>();

        for (final Conta c : contas) {
            receitasMap.put(c.getId(), criarLinha(c.getId(), c.getDescricao()));
            despesasMap.put(c.getId(), criarLinha(c.getId(), c.getDescricao()));
        }
        receitasMap.put(SEM_CONTA_ID, criarLinha(SEM_CONTA_ID, "Sem Conta"));
        despesasMap.put(SEM_CONTA_ID, criarLinha(SEM_CONTA_ID, "Sem Conta"));

        final Function<Long, List<BigDecimal>> receitasResolver =
                groupId -> resolveMensais(receitasMap, groupId, SEM_CONTA_ID, LinhaConsolidacaoDTO::getValoresMensais);
        final Function<Long, List<BigDecimal>> despesasResolver =
                groupId -> resolveMensais(despesasMap, groupId, SEM_CONTA_ID, LinhaConsolidacaoDTO::getValoresMensais);

        final long itensProcessados =
                acumularBucketsFixas(
                        receitaFixaRepository.sumValorAgrupadoPorContaAte(usuarioId, endDate),
                        startMonth,
                        receitasResolver)
                + acumularBucketsVariaveis(
                        receitaVariavelRepository.sumValorAgrupadoPorContaNoPeriodo(usuarioId, startDate, endDate),
                        startMonth,
                        endMonth,
                        receitasResolver)
                + acumularBucketsFixas(
                        despesaFixaRepository.sumValorAgrupadoPorContaAte(usuarioId, endDate),
                        startMonth,
                        despesasResolver)
                + acumularBucketsVariaveis(
                        despesaVariavelRepository.sumValorAgrupadoPorContaNoPeriodo(usuarioId, startDate, endDate),
                        startMonth,
                        endMonth,
                        despesasResolver);

        final BigDecimal totalReceitasHistoricas = zeroIfNull(receitaFixaRepository.sumHistoricoAntesDeMes(usuarioId, startDate))
                .add(zeroIfNull(receitaVariavelRepository.sumHistoricoAntesDeMes(usuarioId, startDate)));
        final BigDecimal totalDespesasHistoricas = zeroIfNull(despesaFixaRepository.sumHistoricoAntesDeMes(usuarioId, startDate))
                .add(zeroIfNull(despesaVariavelRepository.sumHistoricoAntesDeMes(usuarioId, startDate)));
        final BigDecimal saldoHistoricoPreGrade = totalReceitasHistoricas
                .subtract(totalDespesasHistoricas)
                .setScale(2, RoundingMode.HALF_UP);

        final List<LinhaConsolidacaoDTO> receitasFiltradas = filtrarLinhasNaoZeradas(
                receitasMap, LinhaConsolidacaoDTO::getValoresMensais);
        final List<LinhaConsolidacaoDTO> despesasFiltradas = filtrarLinhasNaoZeradas(
                despesasMap, LinhaConsolidacaoDTO::getValoresMensais);

        final long duracaoMs = (System.nanoTime() - inicioNs) / 1_000_000;
        log.debug(
                "Consolidação por conta calculada: entidade=ConsolidacaoPorConta operacao=CALCULAR mesAno={} contas={} itensProcessados={} linhasReceita={} linhasDespesa={} duracaoMs={}",
                mesAno, contas.size(), itensProcessados, receitasFiltradas.size(), despesasFiltradas.size(), duracaoMs);

        return new ConsolidacaoPorContaDTO(receitasFiltradas, despesasFiltradas, saldoHistoricoPreGrade);
    }

    @Transactional(readOnly = true)
    public ConsolidacaoPorCategoriaDTO calcularConsolidacaoPorCategoria(final String usuarioId, final String mesAno) {
        if (usuarioId == null) {
            throw new IllegalArgumentException("usuarioId não pode ser nulo");
        }
        if (mesAno == null) {
            throw new IllegalArgumentException("mesAno não pode ser nulo");
        }
        final long inicioNs = System.nanoTime();
        final YearMonth startMonth = YearMonth.parse(mesAno);
        final YearMonth endMonth = startMonth.plusMonths(WINDOW_MONTHS - 1L);
        final LocalDate startDate = startMonth.atDay(1);
        final LocalDate endDate = endMonth.atEndOfMonth();

        final List<Categoria> categorias = categoriaRepository.findByUsuarioIdOrderByDescricaoAsc(usuarioId);
        final Map<Long, LinhaConsolidacaoCategoriaDTO> despesasMap = new LinkedHashMap<>();

        for (final Categoria c : categorias) {
            despesasMap.put(c.getId(), criarLinhaCategoria(c.getId(), c.getDescricao()));
        }
        despesasMap.put(SEM_CATEGORIA_ID, criarLinhaCategoria(SEM_CATEGORIA_ID, "Sem Categoria"));

        final Function<Long, List<BigDecimal>> categoriaResolver =
                groupId -> resolveMensais(despesasMap, groupId, SEM_CATEGORIA_ID, LinhaConsolidacaoCategoriaDTO::getValoresMensais);

        final long itensProcessados =
                acumularBucketsFixas(
                        despesaFixaRepository.sumValorAgrupadoPorCategoriaAte(usuarioId, endDate),
                        startMonth,
                        categoriaResolver)
                + acumularBucketsVariaveis(
                        despesaVariavelRepository.sumValorAgrupadoPorCategoriaNoPeriodo(usuarioId, startDate, endDate),
                        startMonth,
                        endMonth,
                        categoriaResolver);

        final List<LinhaConsolidacaoCategoriaDTO> despesasFiltradas = filtrarLinhasNaoZeradas(
                despesasMap, LinhaConsolidacaoCategoriaDTO::getValoresMensais);

        final long duracaoMs = (System.nanoTime() - inicioNs) / 1_000_000;
        log.debug(
                "Consolidação por categoria calculada: entidade=ConsolidacaoPorCategoria operacao=CALCULAR mesAno={} categorias={} itensProcessados={} linhasRetornadas={} duracaoMs={}",
                mesAno, categorias.size(), itensProcessados, despesasFiltradas.size(), duracaoMs);

        return new ConsolidacaoPorCategoriaDTO(despesasFiltradas);
    }

    private long acumularBucketsFixas(
            final List<FixaBucketProjection> buckets,
            final YearMonth startMonth,
            final Function<Long, List<BigDecimal>> valoresPorGrupo) {
        if (buckets == null) {
            return 0L;
        }
        long itensProcessados = 0L;
        for (final FixaBucketProjection bucket : buckets) {
            itensProcessados += bucket.getItemCount() != null ? bucket.getItemCount() : 0L;
            final BigDecimal valor = bucket.getTotalValor();
            if (valor == null || valor.compareTo(BigDecimal.ZERO) == 0) {
                continue;
            }
            final List<BigDecimal> valores = valoresPorGrupo.apply(bucket.getGroupId());
            if (valores == null) {
                continue;
            }
            final int startIdx = bucket.getMesInicio() != null
                    ? Math.max(0, (int) ChronoUnit.MONTHS.between(startMonth, YearMonth.from(bucket.getMesInicio())))
                    : 0;
            for (int i = startIdx; i < WINDOW_MONTHS; i++) {
                valores.set(i, valores.get(i).add(valor));
            }
        }
        return itensProcessados;
    }

    private long acumularBucketsVariaveis(
            final List<VariavelBucketProjection> buckets,
            final YearMonth startMonth,
            final YearMonth endMonth,
            final Function<Long, List<BigDecimal>> valoresPorGrupo) {
        if (buckets == null) {
            return 0L;
        }
        long itensProcessados = 0L;
        for (final VariavelBucketProjection bucket : buckets) {
            itensProcessados += bucket.getItemCount() != null ? bucket.getItemCount() : 0L;
            final BigDecimal valorParcela = bucket.getTotalValor();
            if (valorParcela == null || valorParcela.compareTo(BigDecimal.ZERO) == 0
                    || bucket.getMesInicio() == null || bucket.getMesFim() == null) {
                continue;
            }
            final YearMonth inicio = YearMonth.from(bucket.getMesInicio());
            final YearMonth fim = YearMonth.from(bucket.getMesFim());
            if (fim.isBefore(startMonth) || inicio.isAfter(endMonth)) {
                continue;
            }
            final List<BigDecimal> valores = valoresPorGrupo.apply(bucket.getGroupId());
            if (valores == null) {
                continue;
            }
            final int startIdx = Math.max(0, (int) ChronoUnit.MONTHS.between(startMonth, inicio));
            final int endIdx = Math.min(WINDOW_MONTHS - 1, (int) ChronoUnit.MONTHS.between(startMonth, fim));
            for (int i = startIdx; i <= endIdx; i++) {
                valores.set(i, valores.get(i).add(valorParcela));
            }
        }
        return itensProcessados;
    }

    private <T> List<BigDecimal> resolveMensais(
            final Map<Long, T> map,
            final Long groupId,
            final Long fallbackId,
            final Function<T, List<BigDecimal>> getter) {
        final T linha = groupId != null ? map.getOrDefault(groupId, map.get(fallbackId)) : map.get(fallbackId);
        return linha != null ? getter.apply(linha) : null;
    }

    private <T> List<T> filtrarLinhasNaoZeradas(
            final Map<Long, T> map,
            final Function<T, List<BigDecimal>> getter) {
        return map.values().stream()
                .filter(linha -> getter.apply(linha).stream()
                        .anyMatch(valor -> valor != null && valor.compareTo(BigDecimal.ZERO) != 0))
                .toList();
    }

    private BigDecimal zeroIfNull(final BigDecimal value) {
        return Objects.requireNonNullElse(value, BigDecimal.ZERO);
    }

    private LinhaConsolidacaoDTO criarLinha(final Long id, final String descricao) {
        final List<BigDecimal> valores = new ArrayList<>(WINDOW_MONTHS);
        for (int i = 0; i < WINDOW_MONTHS; i++) {
            valores.add(BigDecimal.ZERO);
        }
        return new LinhaConsolidacaoDTO(id, descricao, valores);
    }

    private LinhaConsolidacaoCategoriaDTO criarLinhaCategoria(final Long id, final String descricao) {
        final List<BigDecimal> valores = new ArrayList<>(WINDOW_MONTHS);
        for (int i = 0; i < WINDOW_MONTHS; i++) {
            valores.add(BigDecimal.ZERO);
        }
        return new LinhaConsolidacaoCategoriaDTO(id, descricao, valores);
    }

    /**
     * Calcula o percentual de uma categoria em relação ao total de despesas.
     * Previne divisão por zero retornando 0.00 quando o total ou valor for nulo ou menor/igual a zero.
     *
     * @param valorCategoria Valor gasto na categoria
     * @param totalDespesas Total consolidado de despesas
     * @return Percentual calculado com escala 2 e arredondamento HALF_UP
     */
    public static BigDecimal calcularPercentual(final BigDecimal valorCategoria, final BigDecimal totalDespesas) {
        if (totalDespesas == null || totalDespesas.compareTo(BigDecimal.ZERO) <= 0
                || valorCategoria == null || valorCategoria.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return valorCategoria.multiply(BigDecimal.valueOf(100))
                .divide(totalDespesas, 2, RoundingMode.HALF_UP);
    }
}
