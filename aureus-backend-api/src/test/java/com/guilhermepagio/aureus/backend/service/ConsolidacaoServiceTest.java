package com.guilhermepagio.aureus.backend.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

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

@ExtendWith(MockitoExtension.class)
public class ConsolidacaoServiceTest {

    @InjectMocks
    private ConsolidacaoService consolidacaoService;

    @Mock
    private ContaRepository contaRepository;

    @Mock
    private CategoriaRepository categoriaRepository;

    @Mock
    private ReceitaFixaRepository receitaFixaRepository;

    @Mock
    private ReceitaVariavelRepository receitaVariavelRepository;

    @Mock
    private DespesaFixaRepository despesaFixaRepository;

    @Mock
    private DespesaVariavelRepository despesaVariavelRepository;

    @BeforeEach
    void setUp() {
        lenient().when(receitaFixaRepository.sumHistoricoAntesDeMes(any(), any())).thenReturn(BigDecimal.ZERO);
        lenient().when(receitaVariavelRepository.sumHistoricoAntesDeMes(any(), any())).thenReturn(BigDecimal.ZERO);
        lenient().when(despesaFixaRepository.sumHistoricoAntesDeMes(any(), any())).thenReturn(BigDecimal.ZERO);
        lenient().when(despesaVariavelRepository.sumHistoricoAntesDeMes(any(), any())).thenReturn(BigDecimal.ZERO);
    }

    @Test
    void testProjecaoFinanceira24Meses() {
        final Conta conta = new Conta();
        conta.setId(1L);
        conta.setDescricao("Conta Corrente");

        when(contaRepository.findByUsuarioId("user1")).thenReturn(Collections.singletonList(conta));
        when(receitaFixaRepository.sumValorAgrupadoPorContaAte(eq("user1"), eq(LocalDate.of(2025, 12, 31))))
                .thenReturn(List.of(fixaBucket(1L, LocalDate.of(2024, 2, 1), new BigDecimal("1000.00"), 1L)));
        when(despesaVariavelRepository.sumValorAgrupadoPorContaNoPeriodo(
                eq("user1"), eq(LocalDate.of(2024, 1, 1)), eq(LocalDate.of(2025, 12, 31))))
                .thenReturn(List.of(variavelBucket(1L, LocalDate.of(2024, 1, 1), LocalDate.of(2024, 2, 1), new BigDecimal("100.00"), 1L)));
        when(despesaFixaRepository.sumValorAgrupadoPorContaAte(eq("user1"), any())).thenReturn(Collections.emptyList());
        when(receitaVariavelRepository.sumValorAgrupadoPorContaNoPeriodo(eq("user1"), any(), any()))
                .thenReturn(Collections.emptyList());

        final ConsolidacaoPorContaDTO dto = consolidacaoService.calcularConsolidacaoPorConta("user1", "2024-01");

        final LinhaConsolidacaoDTO receita = dto.getReceitas().get(0);
        assertEquals(0, BigDecimal.ZERO.compareTo(receita.getValoresMensais().get(0)));
        assertEquals(0, new BigDecimal("1000.00").compareTo(receita.getValoresMensais().get(1)));
        assertEquals(0, new BigDecimal("1000.00").compareTo(receita.getValoresMensais().get(23)));

        final LinhaConsolidacaoDTO despesa = dto.getDespesas().get(0);
        assertEquals(0, new BigDecimal("100.00").compareTo(despesa.getValoresMensais().get(0)));
        assertEquals(0, new BigDecimal("100.00").compareTo(despesa.getValoresMensais().get(1)));
        assertEquals(0, BigDecimal.ZERO.compareTo(despesa.getValoresMensais().get(2)));
    }

    @Test
    void testProjecaoCategoria() {
        final Categoria categoria = new Categoria();
        categoria.setId(1L);
        categoria.setDescricao("Cat 1");

        final Categoria categoriaVazia = new Categoria();
        categoriaVazia.setId(2L);
        categoriaVazia.setDescricao("Vazia");

        when(categoriaRepository.findByUsuarioIdOrderByDescricaoAsc("user1")).thenReturn(List.of(categoria, categoriaVazia));
        when(despesaVariavelRepository.sumValorAgrupadoPorCategoriaNoPeriodo(
                eq("user1"), eq(LocalDate.of(2024, 1, 1)), eq(LocalDate.of(2025, 12, 31))))
                .thenReturn(List.of(variavelBucket(1L, LocalDate.of(2024, 1, 1), LocalDate.of(2024, 5, 1), BigDecimal.valueOf(100), 1L)));
        when(despesaFixaRepository.sumValorAgrupadoPorCategoriaAte(eq("user1"), eq(LocalDate.of(2025, 12, 31))))
                .thenReturn(List.of(
                        fixaBucket(null, LocalDate.of(2024, 2, 1), BigDecimal.valueOf(50), 1L),
                        fixaBucket(1L, null, BigDecimal.valueOf(20), 1L)));

        final ConsolidacaoPorCategoriaDTO dto = consolidacaoService.calcularConsolidacaoPorCategoria("user1", "2024-01");

        assertEquals(2, dto.getDespesas().size());

        final Optional<LinhaConsolidacaoCategoriaDTO> despesaOpt = dto.getDespesas().stream()
                .filter(r -> r.getCategoriaId().equals(1L)).findFirst();
        assertTrue(despesaOpt.isPresent());
        final LinhaConsolidacaoCategoriaDTO despesa = despesaOpt.get();
        assertEquals(0, BigDecimal.valueOf(120).compareTo(despesa.getValoresMensais().get(0)));
        assertEquals(0, BigDecimal.valueOf(120).compareTo(despesa.getValoresMensais().get(4)));
        assertEquals(0, BigDecimal.valueOf(20).compareTo(despesa.getValoresMensais().get(5)));

        final Optional<LinhaConsolidacaoCategoriaDTO> despesaSemCatOpt = dto.getDespesas().stream()
                .filter(d -> d.getCategoriaId().equals(ConsolidacaoService.SEM_CATEGORIA_ID)).findFirst();
        assertTrue(despesaSemCatOpt.isPresent());
        final LinhaConsolidacaoCategoriaDTO despesaSemCat = despesaSemCatOpt.get();
        assertEquals(0, BigDecimal.ZERO.compareTo(despesaSemCat.getValoresMensais().get(0)));
        assertEquals(0, BigDecimal.valueOf(50).compareTo(despesaSemCat.getValoresMensais().get(1)));
        assertEquals(0, BigDecimal.valueOf(50).compareTo(despesaSemCat.getValoresMensais().get(23)));
    }

    @Test
    void testCalcularConsolidacaoParametrosInvalidos() {
        assertThrows(IllegalArgumentException.class, () -> consolidacaoService.calcularConsolidacaoPorCategoria("user1", null));
        assertThrows(IllegalArgumentException.class, () -> consolidacaoService.calcularConsolidacaoPorConta("user1", null));
        assertThrows(IllegalArgumentException.class, () -> consolidacaoService.calcularConsolidacaoPorCategoria(null, "2024-01"));
        assertThrows(IllegalArgumentException.class, () -> consolidacaoService.calcularConsolidacaoPorConta(null, "2024-01"));
    }

    @Test
    void testSaldoHistoricoPreGradeCalculadoViaSomasHistoricasSql() {
        final Conta conta = new Conta();
        conta.setId(1L);
        when(contaRepository.findByUsuarioId("user1")).thenReturn(List.of(conta));

        when(receitaFixaRepository.sumHistoricoAntesDeMes("user1", LocalDate.of(2024, 2, 1)))
                .thenReturn(new BigDecimal("600.00"));
        when(receitaVariavelRepository.sumHistoricoAntesDeMes("user1", LocalDate.of(2024, 2, 1)))
                .thenReturn(new BigDecimal("300.00"));
        when(despesaFixaRepository.sumHistoricoAntesDeMes("user1", LocalDate.of(2024, 2, 1)))
                .thenReturn(new BigDecimal("250.00"));
        when(despesaVariavelRepository.sumHistoricoAntesDeMes("user1", LocalDate.of(2024, 2, 1)))
                .thenReturn(new BigDecimal("210.00"));

        final ConsolidacaoPorContaDTO dto = consolidacaoService.calcularConsolidacaoPorConta("user1", "2024-02");

        assertEquals(0, new BigDecimal("440.00").compareTo(dto.getSaldoHistoricoPreGrade()));
    }

    @Test
    void testSaldoHistoricoPreGradeNegativoComRetornoNuloTratadoComoZero() {
        when(contaRepository.findByUsuarioId("user1")).thenReturn(Collections.emptyList());
        when(receitaFixaRepository.sumHistoricoAntesDeMes("user1", LocalDate.of(2024, 1, 1)))
                .thenReturn(null);
        when(receitaVariavelRepository.sumHistoricoAntesDeMes("user1", LocalDate.of(2024, 1, 1)))
                .thenReturn(new BigDecimal("200.00"));
        when(despesaFixaRepository.sumHistoricoAntesDeMes("user1", LocalDate.of(2024, 1, 1)))
                .thenReturn(new BigDecimal("600.00"));
        when(despesaVariavelRepository.sumHistoricoAntesDeMes("user1", LocalDate.of(2024, 1, 1)))
                .thenReturn(null);

        final ConsolidacaoPorContaDTO dto = consolidacaoService.calcularConsolidacaoPorConta("user1", "2024-01");

        assertEquals(0, new BigDecimal("-400.00").compareTo(dto.getSaldoHistoricoPreGrade()));
    }

    @Test
    void testContasSemValoresLancadosNaGradeSaoOcultadas() {
        final Conta contaAtiva = new Conta();
        contaAtiva.setId(1L);
        contaAtiva.setDescricao("Conta Ativa");

        final Conta contaInativa = new Conta();
        contaInativa.setId(2L);
        contaInativa.setDescricao("Conta Inativa");

        final Conta contaSoReceitas = new Conta();
        contaSoReceitas.setId(3L);
        contaSoReceitas.setDescricao("Conta Só Receitas");

        when(contaRepository.findByUsuarioId("user1")).thenReturn(List.of(contaAtiva, contaInativa, contaSoReceitas));
        when(receitaFixaRepository.sumValorAgrupadoPorContaAte(eq("user1"), any()))
                .thenReturn(List.of(
                        fixaBucket(1L, LocalDate.of(2024, 1, 1), new BigDecimal("100.00"), 1L),
                        fixaBucket(3L, LocalDate.of(2024, 1, 1), new BigDecimal("50.00"), 1L)));
        when(despesaFixaRepository.sumValorAgrupadoPorContaAte(eq("user1"), any()))
                .thenReturn(List.of(fixaBucket(1L, LocalDate.of(2024, 1, 1), new BigDecimal("30.00"), 1L)));

        final ConsolidacaoPorContaDTO dto = consolidacaoService.calcularConsolidacaoPorConta("user1", "2024-01");

        assertEquals(2, dto.getReceitas().size());
        assertTrue(dto.getReceitas().stream().anyMatch(r -> r.getContaId().equals(1L)));
        assertTrue(dto.getReceitas().stream().anyMatch(r -> r.getContaId().equals(3L)));
        assertTrue(dto.getReceitas().stream().noneMatch(r -> r.getContaId().equals(2L)));

        assertEquals(1, dto.getDespesas().size());
        assertTrue(dto.getDespesas().stream().anyMatch(d -> d.getContaId().equals(1L)));
        assertTrue(dto.getDespesas().stream().noneMatch(d -> d.getContaId().equals(2L)));
        assertTrue(dto.getDespesas().stream().noneMatch(d -> d.getContaId().equals(3L)));
    }

    @Test
    void testMovimentacoesSemContaAgrupadasSobLinhaSinteticaSemConta() {
        when(contaRepository.findByUsuarioId("user1")).thenReturn(Collections.emptyList());
        when(receitaFixaRepository.sumValorAgrupadoPorContaAte(eq("user1"), any()))
                .thenReturn(List.of(fixaBucket(null, LocalDate.of(2024, 1, 1), new BigDecimal("250.00"), 1L)));
        when(despesaFixaRepository.sumValorAgrupadoPorContaAte(eq("user1"), any()))
                .thenReturn(List.of(fixaBucket(999L, LocalDate.of(2024, 1, 1), new BigDecimal("100.00"), 1L)));

        final ConsolidacaoPorContaDTO dto = consolidacaoService.calcularConsolidacaoPorConta("user1", "2024-01");

        assertEquals(1, dto.getReceitas().size());
        final LinhaConsolidacaoDTO linhaRecSemConta = dto.getReceitas().get(0);
        assertEquals(ConsolidacaoService.SEM_CONTA_ID, linhaRecSemConta.getContaId());
        assertEquals("Sem Conta", linhaRecSemConta.getContaDescricao());
        assertEquals(0, new BigDecimal("250.00").compareTo(linhaRecSemConta.getValoresMensais().get(0)));

        assertEquals(1, dto.getDespesas().size());
        final LinhaConsolidacaoDTO linhaDespSemConta = dto.getDespesas().get(0);
        assertEquals(ConsolidacaoService.SEM_CONTA_ID, linhaDespSemConta.getContaId());
        assertEquals("Sem Conta", linhaDespSemConta.getContaDescricao());
        assertEquals(0, new BigDecimal("100.00").compareTo(linhaDespSemConta.getValoresMensais().get(0)));
    }

    @Test
    void testMovimentacoesVariaveisSemContaAgrupadasNaGrade24Meses() {
        when(contaRepository.findByUsuarioId("user1")).thenReturn(Collections.emptyList());
        when(receitaVariavelRepository.sumValorAgrupadoPorContaNoPeriodo(eq("user1"), any(), any()))
                .thenReturn(List.of(variavelBucket(null, LocalDate.of(2024, 1, 1), LocalDate.of(2024, 3, 1), new BigDecimal("200.00"), 1L)));
        when(despesaVariavelRepository.sumValorAgrupadoPorContaNoPeriodo(eq("user1"), any(), any()))
                .thenReturn(List.of(variavelBucket(null, LocalDate.of(2024, 2, 1), LocalDate.of(2024, 3, 1), new BigDecimal("75.00"), 1L)));

        final ConsolidacaoPorContaDTO dto = consolidacaoService.calcularConsolidacaoPorConta("user1", "2024-01");

        assertEquals(1, dto.getReceitas().size());
        final LinhaConsolidacaoDTO recSemConta = dto.getReceitas().get(0);
        assertEquals(ConsolidacaoService.SEM_CONTA_ID, recSemConta.getContaId());
        assertEquals(0, new BigDecimal("200.00").compareTo(recSemConta.getValoresMensais().get(0)));
        assertEquals(0, new BigDecimal("200.00").compareTo(recSemConta.getValoresMensais().get(1)));
        assertEquals(0, new BigDecimal("200.00").compareTo(recSemConta.getValoresMensais().get(2)));
        assertEquals(0, BigDecimal.ZERO.compareTo(recSemConta.getValoresMensais().get(3)));

        assertEquals(1, dto.getDespesas().size());
        final LinhaConsolidacaoDTO despSemConta = dto.getDespesas().get(0);
        assertEquals(ConsolidacaoService.SEM_CONTA_ID, despSemConta.getContaId());
        assertEquals(0, BigDecimal.ZERO.compareTo(despSemConta.getValoresMensais().get(0)));
        assertEquals(0, new BigDecimal("75.00").compareTo(despSemConta.getValoresMensais().get(1)));
        assertEquals(0, new BigDecimal("75.00").compareTo(despSemConta.getValoresMensais().get(2)));
        assertEquals(0, BigDecimal.ZERO.compareTo(despSemConta.getValoresMensais().get(3)));
    }

    @Test
    void testBucketsForaDaJanelaSaoIgnoradosComSeguranca() {
        final Conta conta = new Conta();
        conta.setId(1L);
        conta.setDescricao("Principal");
        when(contaRepository.findByUsuarioId("user1")).thenReturn(List.of(conta));

        when(receitaFixaRepository.sumValorAgrupadoPorContaAte(eq("user1"), any()))
                .thenReturn(List.of(fixaBucket(1L, LocalDate.of(2026, 5, 1), new BigDecimal("999.00"), 1L)));
        when(despesaVariavelRepository.sumValorAgrupadoPorContaNoPeriodo(eq("user1"), any(), any()))
                .thenReturn(List.of(
                        variavelBucket(1L, LocalDate.of(2023, 1, 1), LocalDate.of(2023, 12, 1), new BigDecimal("88.00"), 1L),
                        variavelBucket(1L, LocalDate.of(2026, 2, 1), LocalDate.of(2026, 4, 1), new BigDecimal("77.00"), 1L)));

        final ConsolidacaoPorContaDTO dto = consolidacaoService.calcularConsolidacaoPorConta("user1", "2024-01");

        assertTrue(dto.getReceitas().isEmpty());
        assertTrue(dto.getDespesas().isEmpty());
    }

    @Test
    void testConsistenciaTotalDespesasEntreContaECategoriaComLancamentoSemVinculo() {
        when(contaRepository.findByUsuarioId("user1")).thenReturn(Collections.emptyList());
        when(categoriaRepository.findByUsuarioIdOrderByDescricaoAsc("user1")).thenReturn(Collections.emptyList());
        when(despesaFixaRepository.sumValorAgrupadoPorContaAte(eq("user1"), any()))
                .thenReturn(List.of(fixaBucket(null, LocalDate.of(2024, 1, 1), new BigDecimal("150.00"), 1L)));
        when(despesaFixaRepository.sumValorAgrupadoPorCategoriaAte(eq("user1"), any()))
                .thenReturn(List.of(fixaBucket(null, LocalDate.of(2024, 1, 1), new BigDecimal("150.00"), 1L)));

        final ConsolidacaoPorContaDTO porConta = consolidacaoService.calcularConsolidacaoPorConta("user1", "2024-01");
        final ConsolidacaoPorCategoriaDTO porCategoria = consolidacaoService.calcularConsolidacaoPorCategoria("user1", "2024-01");

        assertEquals(1, porConta.getDespesas().size());
        assertEquals(1, porCategoria.getDespesas().size());
        for (int i = 0; i < 24; i++) {
            assertEquals(0, porConta.getDespesas().get(0).getValoresMensais().get(i)
                    .compareTo(porCategoria.getDespesas().get(0).getValoresMensais().get(i)));
        }
    }

    @Test
    void testCalcularPercentual() {
        assertEquals(0, new BigDecimal("25.00").compareTo(
                ConsolidacaoService.calcularPercentual(new BigDecimal("250.00"), new BigDecimal("1000.00"))));
        assertEquals(0, new BigDecimal("0.00").compareTo(
                ConsolidacaoService.calcularPercentual(BigDecimal.ZERO, BigDecimal.ZERO)));
        assertEquals(0, new BigDecimal("0.00").compareTo(
                ConsolidacaoService.calcularPercentual(new BigDecimal("100.00"), BigDecimal.ZERO)));
        assertEquals(0, new BigDecimal("0.00").compareTo(
                ConsolidacaoService.calcularPercentual(new BigDecimal("50.00"), null)));
        assertEquals(0, new BigDecimal("0.00").compareTo(
                ConsolidacaoService.calcularPercentual(new BigDecimal("50.00"), new BigDecimal("-100.00"))));
        assertEquals(0, new BigDecimal("0.00").compareTo(
                ConsolidacaoService.calcularPercentual(null, new BigDecimal("1000.00"))));
        assertEquals(0, new BigDecimal("0.00").compareTo(
                ConsolidacaoService.calcularPercentual(new BigDecimal("-50.00"), new BigDecimal("1000.00"))));
        assertEquals(0, new BigDecimal("33.33").compareTo(
                ConsolidacaoService.calcularPercentual(new BigDecimal("100.00"), new BigDecimal("300.00"))));
        assertEquals(0, new BigDecimal("150.00").compareTo(
                ConsolidacaoService.calcularPercentual(new BigDecimal("150.00"), new BigDecimal("100.00"))));
    }

    @Test
    void testGrade24MesesSemMovimentacoesRetornaListasVaziasESaldoZero() {
        when(contaRepository.findByUsuarioId("user1")).thenReturn(Collections.emptyList());
        when(categoriaRepository.findByUsuarioIdOrderByDescricaoAsc("user1")).thenReturn(Collections.emptyList());

        final ConsolidacaoPorContaDTO porConta = consolidacaoService.calcularConsolidacaoPorConta("user1", "2024-01");
        final ConsolidacaoPorCategoriaDTO porCategoria = consolidacaoService.calcularConsolidacaoPorCategoria("user1", "2024-01");

        assertTrue(porConta.getReceitas().isEmpty());
        assertTrue(porConta.getDespesas().isEmpty());
        assertEquals(0, new BigDecimal("0.00").compareTo(porConta.getSaldoHistoricoPreGrade()));
        assertTrue(porCategoria.getDespesas().isEmpty());
    }

    private FixaBucketProjection fixaBucket(
            final Long groupId,
            final LocalDate mesInicio,
            final BigDecimal totalValor,
            final long itemCount) {
        return new FixaBucketProjection() {
            @Override public Long getGroupId() { return groupId; }
            @Override public LocalDate getMesInicio() { return mesInicio; }
            @Override public BigDecimal getTotalValor() { return totalValor; }
            @Override public Long getItemCount() { return itemCount; }
        };
    }

    private VariavelBucketProjection variavelBucket(
            final Long groupId,
            final LocalDate mesInicio,
            final LocalDate mesFim,
            final BigDecimal totalValor,
            final long itemCount) {
        return new VariavelBucketProjection() {
            @Override public Long getGroupId() { return groupId; }
            @Override public LocalDate getMesInicio() { return mesInicio; }
            @Override public LocalDate getMesFim() { return mesFim; }
            @Override public BigDecimal getTotalValor() { return totalValor; }
            @Override public Long getItemCount() { return itemCount; }
        };
    }
}
