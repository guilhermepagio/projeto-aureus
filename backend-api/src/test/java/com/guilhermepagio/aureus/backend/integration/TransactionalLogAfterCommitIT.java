package com.guilhermepagio.aureus.backend.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.MediaType;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.TestConstructor;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;

import com.guilhermepagio.aureus.backend.AbstractIntegrationTest;
import com.guilhermepagio.aureus.backend.controller.ApiPaths;
import com.guilhermepagio.aureus.backend.domain.dto.CategoriaRequestDTO;
import com.guilhermepagio.aureus.backend.domain.dto.ContaRequestDTO;
import com.guilhermepagio.aureus.backend.domain.dto.DespesaFixaRequestDTO;
import com.guilhermepagio.aureus.backend.domain.dto.DespesaVariavelRequestDTO;
import com.guilhermepagio.aureus.backend.domain.dto.IdReferenceDTO;
import com.guilhermepagio.aureus.backend.domain.dto.ReceitaFixaRequestDTO;
import com.guilhermepagio.aureus.backend.domain.dto.ReceitaVariavelRequestDTO;
import com.guilhermepagio.aureus.backend.idempotency.IdempotencyKeySupport;
import com.guilhermepagio.aureus.backend.repository.CategoriaRepository;
import com.guilhermepagio.aureus.backend.repository.ContaRepository;
import com.guilhermepagio.aureus.backend.repository.DespesaFixaRepository;
import com.guilhermepagio.aureus.backend.repository.DespesaVariavelRepository;
import com.guilhermepagio.aureus.backend.repository.ReceitaFixaRepository;
import com.guilhermepagio.aureus.backend.repository.ReceitaVariavelRepository;
import com.guilhermepagio.aureus.backend.security.JwtUtil;
import com.guilhermepagio.aureus.backend.security.TenantContext;
import com.guilhermepagio.aureus.backend.service.CategoriaService;
import com.guilhermepagio.aureus.backend.service.ContaService;
import com.guilhermepagio.aureus.backend.service.DespesaFixaService;
import com.guilhermepagio.aureus.backend.service.DespesaVariavelService;
import com.guilhermepagio.aureus.backend.service.ReceitaFixaService;
import com.guilhermepagio.aureus.backend.service.ReceitaVariavelService;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;

@ExtendWith(OutputCaptureExtension.class)
@TestConstructor(autowireMode = TestConstructor.AutowireMode.ALL)
class TransactionalLogAfterCommitIT extends AbstractIntegrationTest {

    private final TransactionTemplate transactionTemplate;
    private final ContaService contaService;
    private final CategoriaService categoriaService;
    private final DespesaFixaService despesaFixaService;
    private final ReceitaFixaService receitaFixaService;
    private final DespesaVariavelService despesaVariavelService;
    private final ReceitaVariavelService receitaVariavelService;

    private final ContaRepository contaRepository;
    private final CategoriaRepository categoriaRepository;
    private final DespesaFixaRepository despesaFixaRepository;
    private final ReceitaFixaRepository receitaFixaRepository;
    private final DespesaVariavelRepository despesaVariavelRepository;
    private final ReceitaVariavelRepository receitaVariavelRepository;

    private Logger backendLogger;
    private ListAppender<ILoggingEvent> listAppender;

    TransactionalLogAfterCommitIT(
            final MockMvc mockMvc,
            final JwtUtil jwtUtil,
            @Value("${jwt.secret}") final String jwtSecret,
            final TransactionTemplate transactionTemplate,
            final ContaService contaService,
            final CategoriaService categoriaService,
            final DespesaFixaService despesaFixaService,
            final ReceitaFixaService receitaFixaService,
            final DespesaVariavelService despesaVariavelService,
            final ReceitaVariavelService receitaVariavelService,
            final ContaRepository contaRepository,
            final CategoriaRepository categoriaRepository,
            final DespesaFixaRepository despesaFixaRepository,
            final ReceitaFixaRepository receitaFixaRepository,
            final DespesaVariavelRepository despesaVariavelRepository,
            final ReceitaVariavelRepository receitaVariavelRepository) {
        super(mockMvc, jwtUtil, jwtSecret);
        this.transactionTemplate = transactionTemplate;
        this.contaService = contaService;
        this.categoriaService = categoriaService;
        this.despesaFixaService = despesaFixaService;
        this.receitaFixaService = receitaFixaService;
        this.despesaVariavelService = despesaVariavelService;
        this.receitaVariavelService = receitaVariavelService;
        this.contaRepository = contaRepository;
        this.categoriaRepository = categoriaRepository;
        this.despesaFixaRepository = despesaFixaRepository;
        this.receitaFixaRepository = receitaFixaRepository;
        this.despesaVariavelRepository = despesaVariavelRepository;
        this.receitaVariavelRepository = receitaVariavelRepository;
    }

    @BeforeEach
    void setUp() {
        TenantContext.clear();
        SecurityContextHolder.clearContext();
        MDC.clear();

        backendLogger = (Logger) LoggerFactory.getLogger("com.guilhermepagio.aureus.backend");
        listAppender = new ListAppender<>();
        listAppender.start();
        backendLogger.addAppender(listAppender);
    }

    @AfterEach
    void tearDown() {
        if (backendLogger != null && listAppender != null) {
            backendLogger.detachAppender(listAppender);
            listAppender.stop();
        }
        TenantContext.clear();
        SecurityContextHolder.clearContext();
        MDC.clear();
    }

    @Test
    @DisplayName("Deve emitir log INFO nos 6 serviços somente após commit no PostgreSQL preservando MDC e não logar em excluir inexistente")
    void deveEmitirInfoNos6ServicosSomenteAposCommitPreservandoMdc(final CapturedOutput output) {
        final String tenant = "tenant-commit-" + UUID.randomUUID();
        final String reqIdCreate = "reqc" + UUID.randomUUID().toString().substring(0, 4);
        final String reqIdUpdate = "requ" + UUID.randomUUID().toString().substring(0, 4);
        final String reqIdDelete = "reqd" + UUID.randomUUID().toString().substring(0, 4);
        TenantContext.setTenantId(tenant);

        final AtomicLong contaIdRef = new AtomicLong();
        final AtomicLong catIdRef = new AtomicLong();
        final AtomicLong dfIdRef = new AtomicLong();
        final AtomicLong rfIdRef = new AtomicLong();
        final AtomicLong dvIdRef = new AtomicLong();
        final AtomicLong rvIdRef = new AtomicLong();

        // 1. CRIAR nos 6 serviços dentro de TransactionTemplate: log não pode sair antes do commit
        MDC.put("requestId", reqIdCreate);
        MDC.put("tenantId", tenant);
        listAppender.list.clear();
        transactionTemplate.executeWithoutResult(status -> {
            final Long cId = contaService.criar(new ContaRequestDTO("Conta Commit", "Obs")).id();
            final Long kId = categoriaService.criar(new CategoriaRequestDTO("Cat Commit", "Obs")).id();
            contaIdRef.set(cId);
            catIdRef.set(kId);

            dfIdRef.set(despesaFixaService.criar(new DespesaFixaRequestDTO(
                    "DF Commit", new BigDecimal("100.00"), new IdReferenceDTO(cId), new IdReferenceDTO(kId),
                    "Obs", LocalDate.of(2026, 1, 1))).id());
            rfIdRef.set(receitaFixaService.criar(new ReceitaFixaRequestDTO(
                    "RF Commit", new BigDecimal("200.00"), new IdReferenceDTO(cId), new IdReferenceDTO(kId),
                    "Obs", LocalDate.of(2026, 1, 1))).id());
            dvIdRef.set(despesaVariavelService.criar(new DespesaVariavelRequestDTO(
                    "DV Commit", "Loja", LocalDate.of(2026, 1, 10), new BigDecimal("50.00"), 2,
                    LocalDate.of(2026, 1, 1), new IdReferenceDTO(cId), new IdReferenceDTO(kId), "Obs")).id());
            rvIdRef.set(receitaVariavelService.criar(new ReceitaVariavelRequestDTO(
                    "RV Commit", new BigDecimal("75.00"), 2, LocalDate.of(2026, 1, 1),
                    new IdReferenceDTO(cId), new IdReferenceDTO(kId), "Obs")).id());

            assertThat(infoEvents()).isEmpty();
        });

        assertInfoEventoComMdc("Conta", "CRIAR", contaIdRef.get(), reqIdCreate, tenant, output);
        assertInfoEventoComMdc("Categoria", "CRIAR", catIdRef.get(), reqIdCreate, tenant, output);
        assertInfoEventoComMdc("DespesaFixa", "CRIAR", dfIdRef.get(), contaIdRef.get(), catIdRef.get(), reqIdCreate, tenant, output);
        assertInfoEventoComMdc("ReceitaFixa", "CRIAR", rfIdRef.get(), contaIdRef.get(), catIdRef.get(), reqIdCreate, tenant, output);
        assertInfoEventoComMdc("DespesaVariavel", "CRIAR", dvIdRef.get(), contaIdRef.get(), catIdRef.get(), reqIdCreate, tenant, output);
        assertInfoEventoComMdc("ReceitaVariavel", "CRIAR", rvIdRef.get(), contaIdRef.get(), catIdRef.get(), reqIdCreate, tenant, output);

        // 2. ATUALIZAR nos 6 serviços
        MDC.put("requestId", reqIdUpdate);
        listAppender.list.clear();
        transactionTemplate.executeWithoutResult(status -> {
            final Long cId = contaIdRef.get();
            final Long kId = catIdRef.get();
            contaService.atualizar(cId, new ContaRequestDTO("Conta Att", "Obs"));
            categoriaService.atualizar(kId, new CategoriaRequestDTO("Cat Att", "Obs"));
            despesaFixaService.atualizar(dfIdRef.get(), new DespesaFixaRequestDTO(
                    "DF Att", new BigDecimal("110.00"), new IdReferenceDTO(cId), new IdReferenceDTO(kId),
                    "Obs", LocalDate.of(2026, 2, 1)));
            receitaFixaService.atualizar(rfIdRef.get(), new ReceitaFixaRequestDTO(
                    "RF Att", new BigDecimal("210.00"), new IdReferenceDTO(cId), new IdReferenceDTO(kId),
                    "Obs", LocalDate.of(2026, 2, 1)));
            despesaVariavelService.atualizar(dvIdRef.get(), new DespesaVariavelRequestDTO(
                    "DV Att", "Loja 2", LocalDate.of(2026, 2, 10), new BigDecimal("60.00"), 3,
                    LocalDate.of(2026, 2, 1), new IdReferenceDTO(cId), new IdReferenceDTO(kId), "Obs"));
            receitaVariavelService.atualizar(rvIdRef.get(), new ReceitaVariavelRequestDTO(
                    "RV Att", new BigDecimal("85.00"), 3, LocalDate.of(2026, 2, 1),
                    new IdReferenceDTO(cId), new IdReferenceDTO(kId), "Obs"));

            assertThat(infoEvents()).isEmpty();
        });

        assertInfoEventoComMdc("Conta", "ATUALIZAR", contaIdRef.get(), reqIdUpdate, tenant, output);
        assertInfoEventoComMdc("Categoria", "ATUALIZAR", catIdRef.get(), reqIdUpdate, tenant, output);
        assertInfoEventoComMdc("DespesaFixa", "ATUALIZAR", dfIdRef.get(), contaIdRef.get(), catIdRef.get(), reqIdUpdate, tenant, output);
        assertInfoEventoComMdc("ReceitaFixa", "ATUALIZAR", rfIdRef.get(), contaIdRef.get(), catIdRef.get(), reqIdUpdate, tenant, output);
        assertInfoEventoComMdc("DespesaVariavel", "ATUALIZAR", dvIdRef.get(), contaIdRef.get(), catIdRef.get(), reqIdUpdate, tenant, output);
        assertInfoEventoComMdc("ReceitaVariavel", "ATUALIZAR", rvIdRef.get(), contaIdRef.get(), catIdRef.get(), reqIdUpdate, tenant, output);

        // 3. Excluir inexistente nos 6 serviços não deve emitir INFO; excluir existente só loga após commit
        MDC.put("requestId", reqIdDelete);
        listAppender.list.clear();
        final Long idInexistente = 999_999_999L;
        assertThat(contaService.excluir(idInexistente)).isFalse();
        assertThat(categoriaService.excluir(idInexistente)).isFalse();
        assertThat(despesaFixaService.excluir(idInexistente)).isFalse();
        assertThat(receitaFixaService.excluir(idInexistente)).isFalse();
        assertThat(despesaVariavelService.excluir(idInexistente)).isFalse();
        assertThat(receitaVariavelService.excluir(idInexistente)).isFalse();
        assertThat(infoEvents()).isEmpty();

        transactionTemplate.executeWithoutResult(status -> {
            assertThat(despesaFixaService.excluir(dfIdRef.get())).isTrue();
            assertThat(receitaFixaService.excluir(rfIdRef.get())).isTrue();
            assertThat(despesaVariavelService.excluir(dvIdRef.get())).isTrue();
            assertThat(receitaVariavelService.excluir(rvIdRef.get())).isTrue();
            assertThat(contaService.excluir(contaIdRef.get())).isTrue();
            assertThat(categoriaService.excluir(catIdRef.get())).isTrue();

            assertThat(infoEvents()).isEmpty();
        });

        assertInfoEventoComMdc("DespesaFixa", "EXCLUIR", dfIdRef.get(), reqIdDelete, tenant, output);
        assertInfoEventoComMdc("ReceitaFixa", "EXCLUIR", rfIdRef.get(), reqIdDelete, tenant, output);
        assertInfoEventoComMdc("DespesaVariavel", "EXCLUIR", dvIdRef.get(), reqIdDelete, tenant, output);
        assertInfoEventoComMdc("ReceitaVariavel", "EXCLUIR", rvIdRef.get(), reqIdDelete, tenant, output);
        assertInfoEventoComMdc("Conta", "EXCLUIR", contaIdRef.get(), reqIdDelete, tenant, output);
        assertInfoEventoComMdc("Categoria", "EXCLUIR", catIdRef.get(), reqIdDelete, tenant, output);
    }

    @Test
    @DisplayName("Deve omitir logs INFO operacionais quando houver rollback por setRollbackOnly em criar/atualizar/excluir ou exceção pós-operação")
    void deveOmitirLogsInfoQuandoHouverRollback() {
        final String tenant = "tenant-rb-" + UUID.randomUUID();
        TenantContext.setTenantId(tenant);
        MDC.put("requestId", "req-rb01");
        MDC.put("tenantId", tenant);

        final Long contaBaseId = contaService.criar(new ContaRequestDTO("Conta Base", "Obs")).id();
        final Long catBaseId = categoriaService.criar(new CategoriaRequestDTO("Cat Base", "Obs")).id();
        final Long dfBaseId = despesaFixaService.criar(new DespesaFixaRequestDTO(
                "DF Base", new BigDecimal("100.00"), new IdReferenceDTO(contaBaseId), new IdReferenceDTO(catBaseId),
                "Obs", LocalDate.of(2026, 1, 1))).id();
        final Long rfBaseId = receitaFixaService.criar(new ReceitaFixaRequestDTO(
                "RF Base", new BigDecimal("100.00"), new IdReferenceDTO(contaBaseId), new IdReferenceDTO(catBaseId),
                "Obs", LocalDate.of(2026, 1, 1))).id();
        final Long dvBaseId = despesaVariavelService.criar(new DespesaVariavelRequestDTO(
                "DV Base", "Loja", LocalDate.of(2026, 1, 1), new BigDecimal("100.00"), 1,
                LocalDate.of(2026, 1, 1), new IdReferenceDTO(contaBaseId), new IdReferenceDTO(catBaseId), "Obs")).id();
        final Long rvBaseId = receitaVariavelService.criar(new ReceitaVariavelRequestDTO(
                "RV Base", new BigDecimal("100.00"), 1, LocalDate.of(2026, 1, 1),
                new IdReferenceDTO(contaBaseId), new IdReferenceDTO(catBaseId), "Obs")).id();

        listAppender.list.clear();

        // Rollback via setRollbackOnly cobrindo criar, atualizar e excluir nos 6 serviços
        transactionTemplate.executeWithoutResult(status -> {
            status.setRollbackOnly();
            contaService.criar(new ContaRequestDTO("Conta RB", "Obs"));
            categoriaService.criar(new CategoriaRequestDTO("Cat RB", "Obs"));
            despesaFixaService.criar(new DespesaFixaRequestDTO(
                    "DF RB", new BigDecimal("10.00"), new IdReferenceDTO(contaBaseId), new IdReferenceDTO(catBaseId),
                    "Obs", LocalDate.of(2026, 1, 1)));
            receitaFixaService.criar(new ReceitaFixaRequestDTO(
                    "RF RB", new BigDecimal("10.00"), new IdReferenceDTO(contaBaseId), new IdReferenceDTO(catBaseId),
                    "Obs", LocalDate.of(2026, 1, 1)));
            despesaVariavelService.criar(new DespesaVariavelRequestDTO(
                    "DV RB", "Loja", LocalDate.of(2026, 1, 1), new BigDecimal("10.00"), 1,
                    LocalDate.of(2026, 1, 1), new IdReferenceDTO(contaBaseId), new IdReferenceDTO(catBaseId), "Obs"));
            receitaVariavelService.criar(new ReceitaVariavelRequestDTO(
                    "RV RB", new BigDecimal("10.00"), 1, LocalDate.of(2026, 1, 1),
                    new IdReferenceDTO(contaBaseId), new IdReferenceDTO(catBaseId), "Obs"));

            contaService.atualizar(contaBaseId, new ContaRequestDTO("Conta Alterada RB", "Obs"));
            categoriaService.atualizar(catBaseId, new CategoriaRequestDTO("Cat Alterada RB", "Obs"));
            despesaFixaService.atualizar(dfBaseId, new DespesaFixaRequestDTO(
                    "DF Alterada RB", new BigDecimal("99.00"), new IdReferenceDTO(contaBaseId), new IdReferenceDTO(catBaseId),
                    "Obs RB", LocalDate.of(2026, 3, 1)));
            receitaFixaService.atualizar(rfBaseId, new ReceitaFixaRequestDTO(
                    "RF Alterada RB", new BigDecimal("99.00"), new IdReferenceDTO(contaBaseId), new IdReferenceDTO(catBaseId),
                    "Obs RB", LocalDate.of(2026, 3, 1)));
            despesaVariavelService.atualizar(dvBaseId, new DespesaVariavelRequestDTO(
                    "DV Alterada RB", "Loja RB", LocalDate.of(2026, 3, 1), new BigDecimal("99.00"), 2,
                    LocalDate.of(2026, 3, 1), new IdReferenceDTO(contaBaseId), new IdReferenceDTO(catBaseId), "Obs RB"));
            receitaVariavelService.atualizar(rvBaseId, new ReceitaVariavelRequestDTO(
                    "RV Alterada RB", new BigDecimal("99.00"), 2, LocalDate.of(2026, 3, 1),
                    new IdReferenceDTO(contaBaseId), new IdReferenceDTO(catBaseId), "Obs RB"));

            despesaFixaService.excluir(dfBaseId);
            receitaFixaService.excluir(rfBaseId);
            despesaVariavelService.excluir(dvBaseId);
            receitaVariavelService.excluir(rvBaseId);
        });

        assertThat(infoEvents()).isEmpty();

        // Rollback via setRollbackOnly para excluir em ContaService e CategoriaService
        final Long contaAvulsaId = contaService.criar(new ContaRequestDTO("Conta Avulsa", "Obs")).id();
        final Long catAvulsaId = categoriaService.criar(new CategoriaRequestDTO("Cat Avulsa", "Obs")).id();
        listAppender.list.clear();

        transactionTemplate.executeWithoutResult(status -> {
            status.setRollbackOnly();
            contaService.excluir(contaAvulsaId);
            categoriaService.excluir(catAvulsaId);
        });

        assertThat(infoEvents()).isEmpty();

        // Rollback via exceção após chamada bem-sucedida de serviço
        assertThatThrownBy(() -> transactionTemplate.executeWithoutResult(status -> {
            contaService.criar(new ContaRequestDTO("Conta Excecao", "Obs"));
            throw new IllegalStateException("Falha após serviço antes do commit");
        })).isInstanceOf(IllegalStateException.class);

        assertThat(infoEvents()).isEmpty();

        // Rollback no flush de commit após registro de afterCommit (ContaService.atualizar usa save() sem flush imediato)
        assertThatThrownBy(() -> transactionTemplate.executeWithoutResult(status ->
                contaService.atualizar(contaBaseId, new ContaRequestDTO("Descricao excedendo vinte chars", "Obs Flush"))
        )).isInstanceOf(Exception.class);

        assertThat(infoEvents()).isEmpty();

        // Garante que nenhuma mutação do rollback foi persistida
        transactionTemplate.executeWithoutResult(status -> {
            assertThat(contaRepository.findByUsuarioId(tenant)).extracting("descricao")
                    .containsExactlyInAnyOrder("Conta Base", "Conta Avulsa");
            assertThat(categoriaRepository.findByUsuarioIdOrderByDescricaoAsc(tenant)).extracting("descricao")
                    .containsExactlyInAnyOrder("Cat Base", "Cat Avulsa");
            assertThat(despesaFixaRepository.findByUsuarioId(tenant)).hasSize(1)
                    .extracting("descricao").containsExactly("DF Base");
            assertThat(receitaFixaRepository.findByUsuarioId(tenant)).hasSize(1)
                    .extracting("descricao").containsExactly("RF Base");
            assertThat(despesaVariavelRepository.findByUsuarioId(tenant)).hasSize(1)
                    .extracting("descricao").containsExactly("DV Base");
            assertThat(receitaVariavelRepository.findByUsuarioId(tenant)).hasSize(1)
                    .extracting("descricao").containsExactly("RV Base");
        });
    }

    @Test
    @DisplayName("Deve omitir log INFO e registrar apenas WARN em violação de integridade (FK), cobrir POST/PUT/DELETE HTTP nos 6 recursos com MDC e sem dados de negócio")
    void deveOmitirInfoEmViolacaoDeIntegridadeEPreservarMdcNoCicloHttp(final CapturedOutput output) throws Exception {
        final String tenant = "tenant-http-tx-" + UUID.randomUUID();

        // 1. POSTs HTTP nos 6 serviços
        final String contaBody = mockMvc.perform(post(ApiPaths.V1_CONTAS)
                .cookie(authCookie(tenant))
                .with(csrf())
                .header(IdempotencyKeySupport.IDEMPOTENCY_KEY_HEADER, UUID.randomUUID().toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"descricao\":\"Conta HTTP\",\"observacoes\":\"Obs HTTP\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertContextosEMdcLimpos();
        final Long contaId = objectMapper.readTree(contaBody).get("id").asLong();

        final String catBody = mockMvc.perform(post(ApiPaths.V1_CATEGORIAS)
                .cookie(authCookie(tenant))
                .with(csrf())
                .header(IdempotencyKeySupport.IDEMPOTENCY_KEY_HEADER, UUID.randomUUID().toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"descricao\":\"Cat HTTP\",\"observacoes\":\"Obs HTTP\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertContextosEMdcLimpos();
        final Long catId = objectMapper.readTree(catBody).get("id").asLong();

        final String dfBody = mockMvc.perform(post(ApiPaths.V1_DESPESAS_FIXAS)
                .cookie(authCookie(tenant))
                .with(csrf())
                .header(IdempotencyKeySupport.IDEMPOTENCY_KEY_HEADER, UUID.randomUUID().toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new DespesaFixaRequestDTO(
                        "Desp Fixa HTTP", new BigDecimal("300.00"), new IdReferenceDTO(contaId), new IdReferenceDTO(catId),
                        "Obs DF HTTP", LocalDate.of(2026, 1, 1)))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertContextosEMdcLimpos();
        final Long dfId = objectMapper.readTree(dfBody).get("id").asLong();

        final String rfBody = mockMvc.perform(post(ApiPaths.V1_RECEITAS_FIXAS)
                .cookie(authCookie(tenant))
                .with(csrf())
                .header(IdempotencyKeySupport.IDEMPOTENCY_KEY_HEADER, UUID.randomUUID().toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new ReceitaFixaRequestDTO(
                        "Rec Fixa HTTP", new BigDecimal("400.00"), new IdReferenceDTO(contaId), new IdReferenceDTO(catId),
                        "Obs RF HTTP", LocalDate.of(2026, 1, 1)))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertContextosEMdcLimpos();
        final Long rfId = objectMapper.readTree(rfBody).get("id").asLong();

        final String dvBody = mockMvc.perform(post(ApiPaths.V1_DESPESAS_VARIAVEIS)
                .cookie(authCookie(tenant))
                .with(csrf())
                .header(IdempotencyKeySupport.IDEMPOTENCY_KEY_HEADER, UUID.randomUUID().toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new DespesaVariavelRequestDTO(
                        "Desp Var HTTP", "Loja Secreta HTTP", LocalDate.of(2026, 1, 10), new BigDecimal("500.00"), 2,
                        LocalDate.of(2026, 1, 1), new IdReferenceDTO(contaId), new IdReferenceDTO(catId), "Obs DV HTTP"))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertContextosEMdcLimpos();
        final Long dvId = objectMapper.readTree(dvBody).get("id").asLong();

        final String rvBody = mockMvc.perform(post(ApiPaths.V1_RECEITAS_VARIAVEIS)
                .cookie(authCookie(tenant))
                .with(csrf())
                .header(IdempotencyKeySupport.IDEMPOTENCY_KEY_HEADER, UUID.randomUUID().toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new ReceitaVariavelRequestDTO(
                        "Rec Var HTTP", new BigDecimal("600.00"), 2, LocalDate.of(2026, 1, 1),
                        new IdReferenceDTO(contaId), new IdReferenceDTO(catId), "Obs RV HTTP"))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertContextosEMdcLimpos();
        final Long rvId = objectMapper.readTree(rvBody).get("id").asLong();

        assertThat(infoEvents()).hasSize(6);
        assertCorrelacaoPorLinha(infoEvents(), tenant, output);

        // 2. PUTs HTTP bem-sucedidos nos 6 recursos (pós-commit + MDC)
        listAppender.list.clear();
        mockMvc.perform(put(ApiPaths.V1_CONTAS + "/" + contaId)
                .cookie(authCookie(tenant))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"descricao\":\"Conta HTTP Att\",\"observacoes\":\"Obs HTTP Att\"}"))
                .andExpect(status().isOk());
        assertContextosEMdcLimpos();

        mockMvc.perform(put(ApiPaths.V1_CATEGORIAS + "/" + catId)
                .cookie(authCookie(tenant))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"descricao\":\"Cat HTTP Att\",\"observacoes\":\"Obs Cat Att\"}"))
                .andExpect(status().isOk());
        assertContextosEMdcLimpos();

        mockMvc.perform(put(ApiPaths.V1_DESPESAS_FIXAS + "/" + dfId)
                .cookie(authCookie(tenant))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new DespesaFixaRequestDTO(
                        "Desp Fixa Att", new BigDecimal("350.00"), new IdReferenceDTO(contaId), new IdReferenceDTO(catId),
                        "Obs DF Att", LocalDate.of(2026, 2, 1)))))
                .andExpect(status().isOk());
        assertContextosEMdcLimpos();

        mockMvc.perform(put(ApiPaths.V1_RECEITAS_FIXAS + "/" + rfId)
                .cookie(authCookie(tenant))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new ReceitaFixaRequestDTO(
                        "Rec Fixa Att", new BigDecimal("450.00"), new IdReferenceDTO(contaId), new IdReferenceDTO(catId),
                        "Obs RF Att", LocalDate.of(2026, 2, 1)))))
                .andExpect(status().isOk());
        assertContextosEMdcLimpos();

        mockMvc.perform(put(ApiPaths.V1_DESPESAS_VARIAVEIS + "/" + dvId)
                .cookie(authCookie(tenant))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new DespesaVariavelRequestDTO(
                        "Desp Var Att", "Loja Secreta Att", LocalDate.of(2026, 2, 10), new BigDecimal("550.00"), 3,
                        LocalDate.of(2026, 2, 1), new IdReferenceDTO(contaId), new IdReferenceDTO(catId), "Obs DV Att"))))
                .andExpect(status().isOk());
        assertContextosEMdcLimpos();

        mockMvc.perform(put(ApiPaths.V1_RECEITAS_VARIAVEIS + "/" + rvId)
                .cookie(authCookie(tenant))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new ReceitaVariavelRequestDTO(
                        "Rec Var Att", new BigDecimal("650.00"), 3, LocalDate.of(2026, 2, 1),
                        new IdReferenceDTO(contaId), new IdReferenceDTO(catId), "Obs RV Att"))))
                .andExpect(status().isOk());
        assertContextosEMdcLimpos();

        assertThat(infoEvents()).hasSize(6);
        assertThat(infoEvents().get(0).getFormattedMessage()).contains("entidade=Conta operacao=ATUALIZAR id=" + contaId);
        assertThat(infoEvents().get(1).getFormattedMessage()).contains("entidade=Categoria operacao=ATUALIZAR id=" + catId);
        assertThat(infoEvents().get(2).getFormattedMessage())
                .contains("entidade=DespesaFixa operacao=ATUALIZAR id=" + dfId).contains("contaId=" + contaId).contains("categoriaId=" + catId);
        assertThat(infoEvents().get(3).getFormattedMessage())
                .contains("entidade=ReceitaFixa operacao=ATUALIZAR id=" + rfId).contains("contaId=" + contaId).contains("categoriaId=" + catId);
        assertThat(infoEvents().get(4).getFormattedMessage())
                .contains("entidade=DespesaVariavel operacao=ATUALIZAR id=" + dvId).contains("contaId=" + contaId).contains("categoriaId=" + catId);
        assertThat(infoEvents().get(5).getFormattedMessage())
                .contains("entidade=ReceitaVariavel operacao=ATUALIZAR id=" + rvId).contains("contaId=" + contaId).contains("categoriaId=" + catId);
        assertCorrelacaoPorLinha(infoEvents(), tenant, output);

        // 3. Tentativa de excluir conta e categoria vinculadas dispara DataIntegrityViolationException -> 400 + WARN sem INFO
        listAppender.list.clear();
        mockMvc.perform(delete(ApiPaths.V1_CONTAS + "/" + contaId)
                .cookie(authCookie(tenant))
                .with(csrf()))
                .andExpect(status().isBadRequest());
        assertContextosEMdcLimpos();

        mockMvc.perform(delete(ApiPaths.V1_CATEGORIAS + "/" + catId)
                .cookie(authCookie(tenant))
                .with(csrf()))
                .andExpect(status().isBadRequest());
        assertContextosEMdcLimpos();

        assertThat(infoEvents()).isEmpty();
        assertThat(listAppender.list.stream()
                .filter(e -> e.getLevel() == Level.WARN
                        && e.getFormattedMessage().contains("regra=integridade_relacional")
                        && tenant.equals(e.getMDCPropertyMap().get("tenantId"))
                        && e.getMDCPropertyMap().get("requestId") != null)
                .count()).isEqualTo(2);

        // 4. DELETEs HTTP bem-sucedidos nos 6 recursos (pós-commit + MDC)
        listAppender.list.clear();
        mockMvc.perform(delete(ApiPaths.V1_DESPESAS_FIXAS + "/" + dfId)
                .cookie(authCookie(tenant))
                .with(csrf()))
                .andExpect(status().isNoContent());
        assertContextosEMdcLimpos();

        mockMvc.perform(delete(ApiPaths.V1_RECEITAS_FIXAS + "/" + rfId)
                .cookie(authCookie(tenant))
                .with(csrf()))
                .andExpect(status().isNoContent());
        assertContextosEMdcLimpos();

        mockMvc.perform(delete(ApiPaths.V1_DESPESAS_VARIAVEIS + "/" + dvId)
                .cookie(authCookie(tenant))
                .with(csrf()))
                .andExpect(status().isNoContent());
        assertContextosEMdcLimpos();

        mockMvc.perform(delete(ApiPaths.V1_RECEITAS_VARIAVEIS + "/" + rvId)
                .cookie(authCookie(tenant))
                .with(csrf()))
                .andExpect(status().isNoContent());
        assertContextosEMdcLimpos();

        mockMvc.perform(delete(ApiPaths.V1_CONTAS + "/" + contaId)
                .cookie(authCookie(tenant))
                .with(csrf()))
                .andExpect(status().isNoContent());
        assertContextosEMdcLimpos();

        mockMvc.perform(delete(ApiPaths.V1_CATEGORIAS + "/" + catId)
                .cookie(authCookie(tenant))
                .with(csrf()))
                .andExpect(status().isNoContent());
        assertContextosEMdcLimpos();

        assertThat(infoEvents()).hasSize(6);
        assertThat(infoEvents().get(0).getFormattedMessage()).contains("entidade=DespesaFixa operacao=EXCLUIR id=" + dfId);
        assertThat(infoEvents().get(1).getFormattedMessage()).contains("entidade=ReceitaFixa operacao=EXCLUIR id=" + rfId);
        assertThat(infoEvents().get(2).getFormattedMessage()).contains("entidade=DespesaVariavel operacao=EXCLUIR id=" + dvId);
        assertThat(infoEvents().get(3).getFormattedMessage()).contains("entidade=ReceitaVariavel operacao=EXCLUIR id=" + rvId);
        assertThat(infoEvents().get(4).getFormattedMessage()).contains("entidade=Conta operacao=EXCLUIR id=" + contaId);
        assertThat(infoEvents().get(5).getFormattedMessage()).contains("entidade=Categoria operacao=EXCLUIR id=" + catId);
        assertCorrelacaoPorLinha(infoEvents(), tenant, output);

        // 5. Garante ausência de dados financeiros/negócio nos eventos INFO e no console
        final List<String> forbiddenBusinessValues = List.of(
                "300.00", "350.00", "400.00", "450.00", "500.00", "550.00", "600.00", "650.00",
                "Desp Fixa", "Rec Fixa", "Desp Var", "Rec Var",
                "Loja Secreta HTTP", "Loja Secreta Att",
                "Conta HTTP", "Cat HTTP",
                "Obs HTTP", "Obs Cat Att", "Obs DF", "Obs RF", "Obs DV", "Obs RV"
        );
        for (final ILoggingEvent ev : infoEvents()) {
            for (final String forbidden : forbiddenBusinessValues) {
                assertThat(ev.getFormattedMessage()).doesNotContain(forbidden);
            }
        }
        for (final String forbidden : forbiddenBusinessValues) {
            assertThat(output.getAll()).doesNotContain(forbidden);
        }
    }

    private List<ILoggingEvent> infoEvents() {
        return listAppender.list.stream()
                .filter(e -> e.getLevel() == Level.INFO)
                .toList();
    }

    private void assertCorrelacaoPorLinha(
            final List<ILoggingEvent> events,
            final String tenant,
            final CapturedOutput output) {
        final List<String> consoleLines = output.getAll().lines().toList();
        for (final ILoggingEvent ev : events) {
            final String evRequestId = ev.getMDCPropertyMap().get("requestId");
            assertThat(evRequestId).isNotBlank().hasSize(8);
            assertThat(ev.getMDCPropertyMap()).containsEntry("tenantId", tenant);
            final String prefix = "[req:" + evRequestId + " tenant:" + tenant + "]";
            assertThat(consoleLines).anyMatch(line ->
                    line.contains(prefix) && line.contains(ev.getFormattedMessage()));
        }
    }

    private void assertInfoEventoComMdc(
            final String entidade,
            final String operacao,
            final Long id,
            final String reqId,
            final String tenant,
            final CapturedOutput output) {
        final ILoggingEvent matched = infoEvents().stream()
                .filter(e -> e.getFormattedMessage().contains("entidade=" + entidade)
                        && e.getFormattedMessage().contains("operacao=" + operacao)
                        && e.getFormattedMessage().contains("id=" + id)
                        && reqId.equals(e.getMDCPropertyMap().get("requestId"))
                        && tenant.equals(e.getMDCPropertyMap().get("tenantId")))
                .findFirst()
                .orElseThrow();
        final String prefix = "[req:" + reqId + " tenant:" + tenant + "]";
        assertThat(output.getAll().lines()).anyMatch(line ->
                line.contains(prefix) && line.contains(matched.getFormattedMessage()));
    }

    private void assertInfoEventoComMdc(
            final String entidade,
            final String operacao,
            final Long id,
            final Long contaId,
            final Long categoriaId,
            final String reqId,
            final String tenant,
            final CapturedOutput output) {
        final ILoggingEvent matched = infoEvents().stream()
                .filter(e -> e.getFormattedMessage().contains("entidade=" + entidade)
                        && e.getFormattedMessage().contains("operacao=" + operacao)
                        && e.getFormattedMessage().contains("id=" + id)
                        && e.getFormattedMessage().contains("contaId=" + contaId)
                        && e.getFormattedMessage().contains("categoriaId=" + categoriaId)
                        && reqId.equals(e.getMDCPropertyMap().get("requestId"))
                        && tenant.equals(e.getMDCPropertyMap().get("tenantId")))
                .findFirst()
                .orElseThrow();
        final String prefix = "[req:" + reqId + " tenant:" + tenant + "]";
        assertThat(output.getAll().lines()).anyMatch(line ->
                line.contains(prefix) && line.contains(matched.getFormattedMessage()));
    }
}
