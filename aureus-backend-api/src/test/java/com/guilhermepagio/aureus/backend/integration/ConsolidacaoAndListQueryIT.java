package com.guilhermepagio.aureus.backend.integration;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.test.context.TestConstructor;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;

import com.guilhermepagio.aureus.backend.AbstractIntegrationTest;
import com.guilhermepagio.aureus.backend.domain.dto.CategoriaRequestDTO;
import com.guilhermepagio.aureus.backend.domain.dto.ConsolidacaoPorCategoriaDTO;
import com.guilhermepagio.aureus.backend.domain.dto.ConsolidacaoPorContaDTO;
import com.guilhermepagio.aureus.backend.domain.dto.ContaRequestDTO;
import com.guilhermepagio.aureus.backend.domain.dto.DespesaFixaRequestDTO;
import com.guilhermepagio.aureus.backend.domain.dto.DespesaVariavelRequestDTO;
import com.guilhermepagio.aureus.backend.domain.dto.IdReferenceDTO;
import com.guilhermepagio.aureus.backend.domain.dto.ReceitaFixaRequestDTO;
import com.guilhermepagio.aureus.backend.domain.dto.ReceitaVariavelRequestDTO;
import com.guilhermepagio.aureus.backend.security.JwtUtil;
import com.guilhermepagio.aureus.backend.security.TenantContext;
import com.guilhermepagio.aureus.backend.service.CategoriaService;
import com.guilhermepagio.aureus.backend.service.ConsolidacaoService;
import com.guilhermepagio.aureus.backend.service.ContaService;
import com.guilhermepagio.aureus.backend.service.DespesaFixaService;
import com.guilhermepagio.aureus.backend.service.DespesaVariavelService;
import com.guilhermepagio.aureus.backend.service.ReceitaFixaService;
import com.guilhermepagio.aureus.backend.service.ReceitaVariavelService;

import jakarta.persistence.EntityManagerFactory;

@TestConstructor(autowireMode = TestConstructor.AutowireMode.ALL)
class ConsolidacaoAndListQueryIT extends AbstractIntegrationTest {

    private final ContaService contaService;
    private final CategoriaService categoriaService;
    private final DespesaFixaService despesaFixaService;
    private final ReceitaFixaService receitaFixaService;
    private final DespesaVariavelService despesaVariavelService;
    private final ReceitaVariavelService receitaVariavelService;
    private final ConsolidacaoService consolidacaoService;
    private final EntityManagerFactory entityManagerFactory;
    private final TransactionTemplate transactionTemplate;

    ConsolidacaoAndListQueryIT(
            final MockMvc mockMvc,
            final JwtUtil jwtUtil,
            @Value("${jwt.secret}") final String jwtSecret,
            final ContaService contaService,
            final CategoriaService categoriaService,
            final DespesaFixaService despesaFixaService,
            final ReceitaFixaService receitaFixaService,
            final DespesaVariavelService despesaVariavelService,
            final ReceitaVariavelService receitaVariavelService,
            final ConsolidacaoService consolidacaoService,
            final EntityManagerFactory entityManagerFactory,
            final TransactionTemplate transactionTemplate) {
        super(mockMvc, jwtUtil, jwtSecret);
        this.contaService = contaService;
        this.categoriaService = categoriaService;
        this.despesaFixaService = despesaFixaService;
        this.receitaFixaService = receitaFixaService;
        this.despesaVariavelService = despesaVariavelService;
        this.receitaVariavelService = receitaVariavelService;
        this.consolidacaoService = consolidacaoService;
        this.entityManagerFactory = entityManagerFactory;
        this.transactionTemplate = transactionTemplate;
    }

    @Test
    @DisplayName("Listagens CRUD não devem sofrer N+1 (1 query JOIN via EntityGraph) e consolidação SQL deve casar com oráculo sem hidratar movimentações")
    void deveEliminarNPlusUmNasListagensEAggregarConsolidacaoNoPostgreSQL() {
        final String tenant = "tenant-perf-" + UUID.randomUUID();
        final String otherTenant = "tenant-other-" + UUID.randomUUID();

        final Long[] contaIds = new Long[4];
        final Long[] categoriaIds = new Long[4];

        TenantContext.setTenantId(tenant);
        try {
            transactionTemplate.executeWithoutResult(status -> {
                for (int i = 0; i < 4; i++) {
                    contaIds[i] = contaService.criar(new ContaRequestDTO("Conta " + i, "Obs " + i)).id();
                    categoriaIds[i] = categoriaService.criar(new CategoriaRequestDTO("Cat " + i, "Obs " + i)).id();
                }

                // Receitas fixas: uma pré-grade (2025-11 => 2 meses antes de 2026-01), uma sem dataInicio, uma pós-janela (2028-02)
                receitaFixaService.criar(new ReceitaFixaRequestDTO(
                        "Salário", new BigDecimal("1000.00"), new IdReferenceDTO(contaIds[0]),
                        new IdReferenceDTO(categoriaIds[0]), "Obs", LocalDate.of(2025, 11, 15)));
                receitaFixaService.criar(new ReceitaFixaRequestDTO(
                        "Renda Recorrente", new BigDecimal("50.00"), new IdReferenceDTO(contaIds[1]),
                        new IdReferenceDTO(categoriaIds[1]), "Obs", null));
                receitaFixaService.criar(new ReceitaFixaRequestDTO(
                        "Bônus Futuro", new BigDecimal("999.00"), new IdReferenceDTO(contaIds[3]),
                        new IdReferenceDTO(categoriaIds[3]), "Obs", LocalDate.of(2028, 2, 1)));

                // Despesa fixa: iniciando em 2025-12 (1 mês pré-grade => 200.00) e outra em 2026-03 (mês índice 2)
                despesaFixaService.criar(new DespesaFixaRequestDTO(
                        "Aluguel", new BigDecimal("200.00"), new IdReferenceDTO(contaIds[0]),
                        new IdReferenceDTO(categoriaIds[0]), "Obs", LocalDate.of(2025, 12, 20)));
                despesaFixaService.criar(new DespesaFixaRequestDTO(
                        "Academia", new BigDecimal("80.00"), new IdReferenceDTO(contaIds[2]),
                        new IdReferenceDTO(categoriaIds[2]), "Obs", LocalDate.of(2026, 3, 1)));

                // Receita variável totalmente pré-grade: 2025-09 com 2 parcelas de 150.00 (= 300.00 pré-grade, fora da grade)
                receitaVariavelService.criar(new ReceitaVariavelRequestDTO(
                        "Freela Antigo", new BigDecimal("150.00"), 2, LocalDate.of(2025, 9, 10),
                        new IdReferenceDTO(contaIds[2]), new IdReferenceDTO(categoriaIds[2]), "Obs"));

                // Despesa variável cruzando startMonth (2026-01): 2025-11 com 5 parcelas de 40.00 (2 pré-grade = 80.00, 3 na grade índices 0,1,2)
                despesaVariavelService.criar(new DespesaVariavelRequestDTO(
                        "Parcelado Cruzando", "Loja", LocalDate.of(2025, 11, 5), new BigDecimal("40.00"), 5, LocalDate.of(2025, 11, 5),
                        new IdReferenceDTO(contaIds[1]), new IdReferenceDTO(categoriaIds[1]), "Obs"));

                // Movimentos adicionais em pares distintos para exercitar N+1 na listagem
                despesaVariavelService.criar(new DespesaVariavelRequestDTO(
                        "Compra Futura", "Loja", LocalDate.of(2028, 5, 1), new BigDecimal("300.00"), 2, LocalDate.of(2028, 5, 1),
                        new IdReferenceDTO(contaIds[3]), new IdReferenceDTO(categoriaIds[3]), "Obs"));
                receitaVariavelService.criar(new ReceitaVariavelRequestDTO(
                        "Projeto Jan", new BigDecimal("75.00"), 2, LocalDate.of(2026, 1, 1),
                        new IdReferenceDTO(contaIds[3]), new IdReferenceDTO(categoriaIds[3]), "Obs"));
                despesaFixaService.criar(new DespesaFixaRequestDTO(
                        "Extra Cat 3", new BigDecimal("25.00"), new IdReferenceDTO(contaIds[3]),
                        new IdReferenceDTO(categoriaIds[3]), "Obs", LocalDate.of(2026, 1, 1)));
                despesaVariavelService.criar(new DespesaVariavelRequestDTO(
                        "Extra Var Cat 2", "Loja", LocalDate.of(2026, 1, 1), new BigDecimal("15.00"), 1, LocalDate.of(2026, 1, 1),
                        new IdReferenceDTO(contaIds[2]), new IdReferenceDTO(categoriaIds[2]), "Obs"));
                receitaVariavelService.criar(new ReceitaVariavelRequestDTO(
                        "Extra RV 0", new BigDecimal("10.00"), 1, LocalDate.of(2026, 1, 1),
                        new IdReferenceDTO(contaIds[0]), new IdReferenceDTO(categoriaIds[0]), "Obs"));
            });
        } finally {
            TenantContext.clear();
        }

        // Outro tenant não deve contaminar nada
        TenantContext.setTenantId(otherTenant);
        try {
            transactionTemplate.executeWithoutResult(status -> {
                final Long cOther = contaService.criar(new ContaRequestDTO("Conta Other", null)).id();
                final Long catOther = categoriaService.criar(new CategoriaRequestDTO("Cat Other", null)).id();
                receitaFixaService.criar(new ReceitaFixaRequestDTO(
                        "Other", new BigDecimal("99999.00"), new IdReferenceDTO(cOther),
                        new IdReferenceDTO(catOther), null, LocalDate.of(2025, 1, 1)));
            });
        } finally {
            TenantContext.clear();
        }

        final Statistics stats = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        final boolean wasEnabled = stats.isStatisticsEnabled();
        stats.setStatisticsEnabled(true);
        try {
            TenantContext.setTenantId(tenant);

            // 1. Verificar zero N+1 em todas as 4 listagens mesmo com 4 pares conta/categoria distintos
            stats.clear();
            assertThat(despesaFixaService.listar()).hasSize(3);
            assertThat(stats.getPrepareStatementCount()).isEqualTo(1L);

            stats.clear();
            assertThat(receitaFixaService.listar()).hasSize(3);
            assertThat(stats.getPrepareStatementCount()).isEqualTo(1L);

            stats.clear();
            assertThat(despesaVariavelService.listar()).hasSize(3);
            assertThat(stats.getPrepareStatementCount()).isEqualTo(1L);

            stats.clear();
            assertThat(receitaVariavelService.listar()).hasSize(3);
            assertThat(stats.getPrepareStatementCount()).isEqualTo(1L);

            // 2. Verificar consolidação SQL exata e que entidades de movimentação NÃO são carregadas na JVM
            stats.clear();
            final ConsolidacaoPorContaDTO porConta = consolidacaoService.calcularConsolidacaoPorConta(tenant, "2026-01");
            // Saldo histórico esperado: (2 * 1000.00 + 2 * 150.00) - (1 * 200.00 + 2 * 40.00) = 2300.00 - 280.00 = 2020.00
            assertThat(porConta.getSaldoHistoricoPreGrade()).isEqualByComparingTo("2020.00");
            assertThat(stats.getEntityLoadCount()).isLessThanOrEqualTo(4L);

            final var recConta0 = porConta.getReceitas().stream()
                    .filter(r -> r.getContaId().equals(contaIds[0])).findFirst().orElseThrow();
            assertThat(recConta0.getValoresMensais().get(0)).isEqualByComparingTo("1010.00"); // 1000 RF + 10 RV
            assertThat(recConta0.getValoresMensais().get(1)).isEqualByComparingTo("1000.00");

            final var recConta1 = porConta.getReceitas().stream()
                    .filter(r -> r.getContaId().equals(contaIds[1])).findFirst().orElseThrow();
            assertThat(recConta1.getValoresMensais().get(0)).isEqualByComparingTo("50.00");
            assertThat(recConta1.getValoresMensais().get(23)).isEqualByComparingTo("50.00");

            final var recConta3 = porConta.getReceitas().stream()
                    .filter(r -> r.getContaId().equals(contaIds[3])).findFirst().orElseThrow();
            assertThat(recConta3.getValoresMensais().get(0)).isEqualByComparingTo("75.00");
            assertThat(recConta3.getValoresMensais().get(1)).isEqualByComparingTo("75.00");
            assertThat(recConta3.getValoresMensais().get(23)).isEqualByComparingTo("0.00");

            final var despConta1 = porConta.getDespesas().stream()
                    .filter(d -> d.getContaId().equals(contaIds[1])).findFirst().orElseThrow();
            assertThat(despConta1.getValoresMensais().get(0)).isEqualByComparingTo("40.00");
            assertThat(despConta1.getValoresMensais().get(2)).isEqualByComparingTo("40.00");
            assertThat(despConta1.getValoresMensais().get(3)).isEqualByComparingTo("0.00");

            stats.clear();
            final ConsolidacaoPorCategoriaDTO porCategoria = consolidacaoService.calcularConsolidacaoPorCategoria(tenant, "2026-01");
            assertThat(stats.getEntityLoadCount()).isLessThanOrEqualTo(4L);
            final var cat2 = porCategoria.getDespesas().stream()
                    .filter(d -> d.getCategoriaId().equals(categoriaIds[2])).findFirst().orElseThrow();
            assertThat(cat2.getValoresMensais().get(0)).isEqualByComparingTo("15.00");
            assertThat(cat2.getValoresMensais().get(2)).isEqualByComparingTo("80.00");
        } finally {
            TenantContext.clear();
            stats.setStatisticsEnabled(wasEnabled);
        }
    }
}
