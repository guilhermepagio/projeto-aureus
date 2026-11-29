package com.guilhermepagio.aureus.backend.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.TestConstructor;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import com.guilhermepagio.aureus.backend.AbstractIntegrationTest;
import com.guilhermepagio.aureus.backend.BackendApplication;
import com.guilhermepagio.aureus.backend.controller.ApiPaths;
import com.guilhermepagio.aureus.backend.domain.dto.CategoriaRequestDTO;
import com.guilhermepagio.aureus.backend.domain.dto.ContaRequestDTO;
import com.guilhermepagio.aureus.backend.domain.dto.ContaResponseDTO;
import com.guilhermepagio.aureus.backend.domain.dto.DespesaFixaRequestDTO;
import com.guilhermepagio.aureus.backend.domain.dto.DespesaVariavelRequestDTO;
import com.guilhermepagio.aureus.backend.domain.dto.IdReferenceDTO;
import com.guilhermepagio.aureus.backend.domain.dto.ReceitaFixaRequestDTO;
import com.guilhermepagio.aureus.backend.domain.dto.ReceitaVariavelRequestDTO;
import com.guilhermepagio.aureus.backend.exception.IdempotencyConflictException;
import com.guilhermepagio.aureus.backend.idempotency.IdempotencyKeySupport;
import com.guilhermepagio.aureus.backend.idempotency.IdempotencyProperties;
import com.guilhermepagio.aureus.backend.idempotency.IdempotencyService;
import com.guilhermepagio.aureus.backend.security.JwtUtil;
import com.guilhermepagio.aureus.backend.security.TenantContext;
import com.guilhermepagio.aureus.backend.service.ContaService;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;

@ExtendWith(OutputCaptureExtension.class)
@TestConstructor(autowireMode = TestConstructor.AutowireMode.ALL)
class IdempotencyIT extends AbstractIntegrationTest {

    private final NamedParameterJdbcTemplate jdbcTemplate;
    private final IdempotencyService idempotencyService;
    private final IdempotencyProperties idempotencyProperties;
    private final ContaService contaService;
    private final PlatformTransactionManager transactionManager;

    private Logger backendLogger;
    private ListAppender<ILoggingEvent> listAppender;

    IdempotencyIT(
            final MockMvc mockMvc,
            final JwtUtil jwtUtil,
            @Value("${jwt.secret}") final String jwtSecret,
            final NamedParameterJdbcTemplate jdbcTemplate,
            final IdempotencyService idempotencyService,
            final IdempotencyProperties idempotencyProperties,
            final ContaService contaService,
            final PlatformTransactionManager transactionManager) {
        super(mockMvc, jwtUtil, jwtSecret);
        this.jdbcTemplate = jdbcTemplate;
        this.idempotencyService = idempotencyService;
        this.idempotencyProperties = idempotencyProperties;
        this.contaService = contaService;
        this.transactionManager = transactionManager;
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
    @DisplayName("Deve parametrizar TTL, cleanup-interval e in-progress-lease via application.yaml")
    void deveCarregarParametros24hDeApplicationYaml() {
        assertThat(idempotencyProperties.ttl()).isEqualTo(Duration.ofHours(24));
        assertThat(idempotencyProperties.cleanupInterval()).isEqualTo(Duration.ofHours(24));
        assertThat(idempotencyProperties.inProgressLease()).isEqualTo(Duration.ofMinutes(5));
    }

    @Test
    @DisplayName("Deve rejeitar POST nos 6 recursos sem Idempotency-Key ou com chave inválida retornando 400 sem persistir nem vazar chave em log")
    void deveRejeitarHeaderAusenteOuInvalidoNos6Posts(final CapturedOutput output) throws Exception {
        final String tenant = "idem-400-" + UUID.randomUUID();
        final Long contaId = criarConta(tenant, "Conta Base");
        final Long catId = criarCategoria(tenant, "Cat Base");

        final Map<String, String> endpointsEJson = Map.of(
                ApiPaths.V1_CONTAS, "{\"descricao\":\"Conta Inv\",\"observacoes\":\"Obs\"}",
                ApiPaths.V1_CATEGORIAS, "{\"descricao\":\"Cat Inv\",\"observacoes\":\"Obs\"}",
                ApiPaths.V1_DESPESAS_FIXAS, objectMapper.writeValueAsString(new DespesaFixaRequestDTO(
                        "DF Inv", new BigDecimal("100.00"), new IdReferenceDTO(contaId), new IdReferenceDTO(catId),
                        "Obs", LocalDate.of(2026, 1, 1))),
                ApiPaths.V1_RECEITAS_FIXAS, objectMapper.writeValueAsString(new ReceitaFixaRequestDTO(
                        "RF Inv", new BigDecimal("100.00"), new IdReferenceDTO(contaId), new IdReferenceDTO(catId),
                        "Obs", LocalDate.of(2026, 1, 1))),
                ApiPaths.V1_DESPESAS_VARIAVEIS, objectMapper.writeValueAsString(new DespesaVariavelRequestDTO(
                        "DV Inv", "Loja", LocalDate.of(2026, 1, 1), new BigDecimal("50.00"), 1,
                        LocalDate.of(2026, 1, 1), new IdReferenceDTO(contaId), new IdReferenceDTO(catId), "Obs")),
                ApiPaths.V1_RECEITAS_VARIAVEIS, objectMapper.writeValueAsString(new ReceitaVariavelRequestDTO(
                        "RV Inv", new BigDecimal("50.00"), 1, LocalDate.of(2026, 1, 1),
                        new IdReferenceDTO(contaId), new IdReferenceDTO(catId), "Obs"))
        );

        final long keysIniciais = countByTenant("idempotency_keys", tenant);
        final String chaveInvalidaSecreta = "chave-invalida-nao-logar-" + UUID.randomUUID();
        for (final Map.Entry<String, String> entry : endpointsEJson.entrySet()) {
            // 1. Ausente
            mockMvc.perform(post(entry.getKey())
                    .cookie(authCookie(tenant))
                    .with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(entry.getValue()))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value(400))
                    .andExpect(jsonPath("$.message").isNotEmpty());
            assertContextosEMdcLimpos();

            // 2. Branco
            mockMvc.perform(post(entry.getKey())
                    .cookie(authCookie(tenant))
                    .with(csrf())
                    .header(IdempotencyKeySupport.IDEMPOTENCY_KEY_HEADER, "   ")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(entry.getValue()))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value(400))
                    .andExpect(jsonPath("$.message").isNotEmpty());
            assertContextosEMdcLimpos();

            // 3. Não-UUID
            mockMvc.perform(post(entry.getKey())
                    .cookie(authCookie(tenant))
                    .with(csrf())
                    .header(IdempotencyKeySupport.IDEMPOTENCY_KEY_HEADER, chaveInvalidaSecreta)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(entry.getValue()))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value(400))
                    .andExpect(jsonPath("$.message").isNotEmpty())
                    .andExpect(jsonPath("$.message", not(containsString(chaveInvalidaSecreta))));
            assertContextosEMdcLimpos();

            // 4. UUID curto fora de 8-4-4-4-12
            mockMvc.perform(post(entry.getKey())
                    .cookie(authCookie(tenant))
                    .with(csrf())
                    .header(IdempotencyKeySupport.IDEMPOTENCY_KEY_HEADER, "1-2-3-4-5")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(entry.getValue()))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value(400))
                    .andExpect(jsonPath("$.message").isNotEmpty())
                    .andExpect(jsonPath("$.message", not(containsString("1-2-3-4-5"))));
            assertContextosEMdcLimpos();
        }

        assertThat(countByTenant("idempotency_keys", tenant)).isEqualTo(keysIniciais);
        assertThat(countByTenant("contas", tenant)).isEqualTo(1);
        assertThat(countByTenant("categorias", tenant)).isEqualTo(1);
        assertThat(countByTenant("despesas_fixas", tenant)).isZero();
        assertThat(countByTenant("receitas_fixas", tenant)).isZero();
        assertThat(countByTenant("despesas_variaveis", tenant)).isZero();
        assertThat(countByTenant("receitas_variaveis", tenant)).isZero();

        assertThat(output.getAll()).doesNotContain(chaveInvalidaSecreta);
    }

    @Test
    @DisplayName("GET, PUT, DELETE e POST /api/v1/auth/logout devem permanecer isentos de Idempotency-Key")
    void deveManterIsencaoParaGetPutDeleteELogout() throws Exception {
        final String tenant = "idem-isento-" + UUID.randomUUID();
        final Long contaId = criarConta(tenant, "Conta Isenta");
        final long keysAntes = countByTenant("idempotency_keys", tenant);

        for (final String getEndpoint : List.of(
                ApiPaths.V1_CONTAS,
                ApiPaths.V1_CATEGORIAS,
                ApiPaths.V1_DESPESAS_FIXAS,
                ApiPaths.V1_DESPESAS_VARIAVEIS,
                ApiPaths.V1_RECEITAS_FIXAS,
                ApiPaths.V1_RECEITAS_VARIAVEIS)) {
            mockMvc.perform(get(getEndpoint).cookie(authCookie(tenant)))
                    .andExpect(status().isOk());
        }

        mockMvc.perform(put(ApiPaths.V1_CONTAS + "/" + contaId)
                .cookie(authCookie(tenant))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"descricao\":\"Conta Att\",\"observacoes\":\"Obs\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(delete(ApiPaths.V1_CONTAS + "/" + contaId)
                .cookie(authCookie(tenant))
                .with(csrf()))
                .andExpect(status().isNoContent());

        mockMvc.perform(delete(ApiPaths.V1_CONTAS + "/" + contaId)
                .cookie(authCookie(tenant))
                .with(csrf()))
                .andExpect(status().isNotFound());

        mockMvc.perform(post(ApiPaths.V1_AUTH_LOGOUT)
                .cookie(authCookie(tenant))
                .with(csrf()))
                .andExpect(status().isNoContent());

        assertThat(countByTenant("idempotency_keys", tenant)).isEqualTo(keysAntes);
    }

    @Test
    @DisplayName("Deve suportar replay 200 atual com canonicalização BigDecimal, sem reexecutar CRIAR e sem expor chave bruta ou payload na tabela/logs nos 6 POSTs")
    void deveExecutarReplayNos6PostsComEstadoAtualSemVazarChaveOuDadosFinanceiros(final CapturedOutput output) throws Exception {
        final String tenant = "idem-replay-" + UUID.randomUUID();

        // 1. Conta
        final String keyConta = UUID.randomUUID().toString();
        final ContaRequestDTO contaReq = new ContaRequestDTO("Conta Idem", "Obs Secreta Conta");
        listAppender.list.clear();
        final MvcResult contaRes1 = mockMvc.perform(post(ApiPaths.V1_CONTAS)
                .cookie(authCookie(tenant))
                .with(csrf())
                .header(IdempotencyKeySupport.IDEMPOTENCY_KEY_HEADER, keyConta)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(contaReq)))
                .andExpect(status().isOk())
                .andReturn();
        final Long contaId = objectMapper.readTree(contaRes1.getResponse().getContentAsString()).get("id").asLong();
        assertThat(listAppender.list.stream()
                .filter(e -> e.getLevel() == Level.INFO && e.getFormattedMessage().contains("CRIAR") && e.getFormattedMessage().contains("Conta"))
                .toList()).hasSize(1);
        assertThat(listAppender.list)
                .allSatisfy(ev -> assertThat(ev.getFormattedMessage()).doesNotContain(keyConta));

        // Atualiza conta via PUT para comprovar retorno do estado atual no replay
        mockMvc.perform(put(ApiPaths.V1_CONTAS + "/" + contaId)
                .cookie(authCookie(tenant))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"descricao\":\"Conta Atualizada\",\"observacoes\":\"Obs Nova\"}"))
                .andExpect(status().isOk());

        listAppender.list.clear();
        mockMvc.perform(post(ApiPaths.V1_CONTAS)
                .cookie(authCookie(tenant))
                .with(csrf())
                .header(IdempotencyKeySupport.IDEMPOTENCY_KEY_HEADER, keyConta.toUpperCase())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(contaReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(contaId))
                .andExpect(jsonPath("$.descricao").value("Conta Atualizada"));

        assertThat(countByTenant("contas", tenant)).isEqualTo(1);
        assertLogReplaySemCriarESemChave(keyConta, "Conta", contaId, ApiPaths.V1_CONTAS, "replay");

        // 2. Categoria
        final String keyCat = UUID.randomUUID().toString();
        final CategoriaRequestDTO catReq = new CategoriaRequestDTO("Cat Idem", "Obs Secreta Cat");
        final MvcResult catRes1 = mockMvc.perform(post(ApiPaths.V1_CATEGORIAS)
                .cookie(authCookie(tenant))
                .with(csrf())
                .header(IdempotencyKeySupport.IDEMPOTENCY_KEY_HEADER, keyCat)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(catReq)))
                .andExpect(status().isOk())
                .andReturn();
        final Long catId = objectMapper.readTree(catRes1.getResponse().getContentAsString()).get("id").asLong();

        listAppender.list.clear();
        mockMvc.perform(post(ApiPaths.V1_CATEGORIAS)
                .cookie(authCookie(tenant))
                .with(csrf())
                .header(IdempotencyKeySupport.IDEMPOTENCY_KEY_HEADER, keyCat)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(catReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(catId));

        assertThat(countByTenant("categorias", tenant)).isEqualTo(1);
        assertLogReplaySemCriarESemChave(keyCat, "Categoria", catId, ApiPaths.V1_CATEGORIAS, "replay");

        // 3. Despesa Fixa (com BigDecimal 100.0 vs 100.00 no replay!)
        final String keyDf = UUID.randomUUID().toString();
        final String dfJson1 = """
                {
                    "descricao": "Aluguel Secreto",
                    "valor": 100.0,
                    "conta": { "id": %d },
                    "categoria": { "id": %d },
                    "observacoes": "Obs Secreta DF",
                    "dataInicio": "2026-01-01"
                }
                """.formatted(contaId, catId);
        final String dfJson2 = """
                {
                    "dataInicio": "2026-01-01",
                    "observacoes": "Obs Secreta DF",
                    "categoria": { "id": %d },
                    "conta": { "id": %d },
                    "valor": 100.00,
                    "descricao": "Aluguel Secreto"
                }
                """.formatted(catId, contaId);

        final MvcResult dfRes = mockMvc.perform(post(ApiPaths.V1_DESPESAS_FIXAS)
                .cookie(authCookie(tenant))
                .with(csrf())
                .header(IdempotencyKeySupport.IDEMPOTENCY_KEY_HEADER, keyDf)
                .contentType(MediaType.APPLICATION_JSON)
                .content(dfJson1))
                .andExpect(status().isOk())
                .andReturn();
        final Long dfId = objectMapper.readTree(dfRes.getResponse().getContentAsString()).get("id").asLong();

        listAppender.list.clear();
        mockMvc.perform(post(ApiPaths.V1_DESPESAS_FIXAS)
                .cookie(authCookie(tenant))
                .with(csrf())
                .header(IdempotencyKeySupport.IDEMPOTENCY_KEY_HEADER, keyDf)
                .contentType(MediaType.APPLICATION_JSON)
                .content(dfJson2))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(dfId));

        assertThat(countByTenant("despesas_fixas", tenant)).isEqualTo(1);
        assertLogReplaySemCriarESemChave(keyDf, "DespesaFixa", dfId, ApiPaths.V1_DESPESAS_FIXAS, "replay");

        // 4. Receita Fixa
        final String keyRf = UUID.randomUUID().toString();
        final ReceitaFixaRequestDTO rfReq = new ReceitaFixaRequestDTO(
                "Salario Secreto", new BigDecimal("2500.50"), new IdReferenceDTO(contaId), new IdReferenceDTO(catId),
                "Obs Secreta RF", LocalDate.of(2026, 1, 1));
        final MvcResult rfRes = mockMvc.perform(post(ApiPaths.V1_RECEITAS_FIXAS)
                .cookie(authCookie(tenant))
                .with(csrf())
                .header(IdempotencyKeySupport.IDEMPOTENCY_KEY_HEADER, keyRf)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(rfReq)))
                .andExpect(status().isOk())
                .andReturn();
        final Long rfId = objectMapper.readTree(rfRes.getResponse().getContentAsString()).get("id").asLong();

        listAppender.list.clear();
        mockMvc.perform(post(ApiPaths.V1_RECEITAS_FIXAS)
                .cookie(authCookie(tenant))
                .with(csrf())
                .header(IdempotencyKeySupport.IDEMPOTENCY_KEY_HEADER, keyRf)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(rfReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(rfId));

        assertThat(countByTenant("receitas_fixas", tenant)).isEqualTo(1);
        assertLogReplaySemCriarESemChave(keyRf, "ReceitaFixa", rfId, ApiPaths.V1_RECEITAS_FIXAS, "replay");

        // 5. Despesa Variável
        final String keyDv = UUID.randomUUID().toString();
        final DespesaVariavelRequestDTO dvReq = new DespesaVariavelRequestDTO(
                "Notebook Secreto", "Loja Secreta", LocalDate.of(2026, 1, 5),
                new BigDecimal("350.00"), 3, LocalDate.of(2026, 1, 1),
                new IdReferenceDTO(contaId), new IdReferenceDTO(catId), "Obs Secreta DV");
        final MvcResult dvRes = mockMvc.perform(post(ApiPaths.V1_DESPESAS_VARIAVEIS)
                .cookie(authCookie(tenant))
                .with(csrf())
                .header(IdempotencyKeySupport.IDEMPOTENCY_KEY_HEADER, keyDv)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(dvReq)))
                .andExpect(status().isOk())
                .andReturn();
        final Long dvId = objectMapper.readTree(dvRes.getResponse().getContentAsString()).get("id").asLong();

        listAppender.list.clear();
        mockMvc.perform(post(ApiPaths.V1_DESPESAS_VARIAVEIS)
                .cookie(authCookie(tenant))
                .with(csrf())
                .header(IdempotencyKeySupport.IDEMPOTENCY_KEY_HEADER, keyDv)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(dvReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(dvId));

        assertThat(countByTenant("despesas_variaveis", tenant)).isEqualTo(1);
        assertLogReplaySemCriarESemChave(keyDv, "DespesaVariavel", dvId, ApiPaths.V1_DESPESAS_VARIAVEIS, "replay");

        // 6. Receita Variável
        final String keyRv = UUID.randomUUID().toString();
        final ReceitaVariavelRequestDTO rvReq = new ReceitaVariavelRequestDTO(
                "Freela Secreto", new BigDecimal("800.00"), 2, LocalDate.of(2026, 1, 1),
                new IdReferenceDTO(contaId), new IdReferenceDTO(catId), "Obs Secreta RV");
        final MvcResult rvRes = mockMvc.perform(post(ApiPaths.V1_RECEITAS_VARIAVEIS)
                .cookie(authCookie(tenant))
                .with(csrf())
                .header(IdempotencyKeySupport.IDEMPOTENCY_KEY_HEADER, keyRv)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(rvReq)))
                .andExpect(status().isOk())
                .andReturn();
        final Long rvId = objectMapper.readTree(rvRes.getResponse().getContentAsString()).get("id").asLong();

        listAppender.list.clear();
        mockMvc.perform(post(ApiPaths.V1_RECEITAS_VARIAVEIS)
                .cookie(authCookie(tenant))
                .with(csrf())
                .header(IdempotencyKeySupport.IDEMPOTENCY_KEY_HEADER, keyRv)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(rvReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(rvId));

        assertThat(countByTenant("receitas_variaveis", tenant)).isEqualTo(1);
        assertLogReplaySemCriarESemChave(keyRv, "ReceitaVariavel", rvId, ApiPaths.V1_RECEITAS_VARIAVEIS, "replay");

        // Verifica que tabela possui apenas metadados técnicos e TTL de 24h em UTC, sem colunas de payload/valores nem FK
        final List<String> colunasTabela = jdbcTemplate.queryForList(
                "SELECT column_name FROM information_schema.columns "
                        + "WHERE table_schema = current_schema() AND table_name = 'idempotency_keys'",
                Map.of(), String.class);
        assertThat(colunasTabela).containsExactlyInAnyOrder(
                "id", "usuario_id", "metodo", "rota", "idempotency_key",
                "request_hash", "status", "recurso_tipo", "recurso_id", "criado_em", "expira_em");

        final List<String> constraintsTabela = jdbcTemplate.queryForList(
                "SELECT c.conname FROM pg_constraint c "
                        + "JOIN pg_class t ON c.conrelid = t.oid "
                        + "JOIN pg_namespace n ON t.relnamespace = n.oid "
                        + "WHERE n.nspname = current_schema() AND t.relname = 'idempotency_keys'",
                Map.of(), String.class);
        assertThat(constraintsTabela).contains(
                "uq_idempotency_keys_tenant_route_key",
                "chk_idempotency_keys_status",
                "chk_idempotency_keys_status_recurso");

        final String uqDefinition = jdbcTemplate.queryForObject(
                "SELECT pg_get_constraintdef(c.oid) FROM pg_constraint c "
                        + "JOIN pg_class t ON c.conrelid = t.oid "
                        + "JOIN pg_namespace n ON t.relnamespace = n.oid "
                        + "WHERE n.nspname = current_schema() AND t.relname = 'idempotency_keys' "
                        + "AND c.conname = 'uq_idempotency_keys_tenant_route_key'",
                Map.of(), String.class);
        assertThat(uqDefinition).contains("(usuario_id, metodo, rota, idempotency_key)");

        final List<String> foreignKeys = jdbcTemplate.queryForList(
                "SELECT c.conname FROM pg_constraint c "
                        + "JOIN pg_class t ON c.conrelid = t.oid "
                        + "JOIN pg_namespace n ON t.relnamespace = n.oid "
                        + "WHERE n.nspname = current_schema() AND t.relname = 'idempotency_keys' AND c.contype = 'f'",
                Map.of(), String.class);
        assertThat(foreignKeys).isEmpty();

        final List<String> indexesTabela = jdbcTemplate.queryForList(
                "SELECT indexname FROM pg_indexes WHERE schemaname = current_schema() AND tablename = 'idempotency_keys'",
                Map.of(), String.class);
        assertThat(indexesTabela).contains("idx_idempotency_keys_expira_em");

        final Map<String, Object> registro = jdbcTemplate.queryForMap(
                "SELECT request_hash, status, recurso_tipo, recurso_id, criado_em, expira_em "
                        + "FROM idempotency_keys WHERE usuario_id = :u AND rota = :r AND idempotency_key = :k",
                Map.of("u", tenant, "r", ApiPaths.V1_DESPESAS_FIXAS, "k", keyDf));
        assertThat((String) registro.get("request_hash")).matches("^[0-9a-f]{64}$");
        assertThat(registro.get("status")).isEqualTo("CONCLUIDO");
        assertThat(registro.get("recurso_tipo")).isEqualTo("DespesaFixa");
        assertThat(registro.get("recurso_id")).isEqualTo(dfId);
        final Instant criadoEm = ((java.sql.Timestamp) registro.get("criado_em")).toInstant();
        final Instant expiraEm = ((java.sql.Timestamp) registro.get("expira_em")).toInstant();
        assertThat(Duration.between(criadoEm, expiraEm))
                .isBetween(Duration.ofHours(24), Duration.ofHours(24).plusMinutes(1));

        // Nenhuma chave bruta ou dado financeiro/descrição nos logs
        final String allLogs = output.getAll();
        for (final String secret : List.of(
                keyConta, keyConta.toUpperCase(), keyCat, keyDf, keyRf, keyDv, keyRv,
                "Obs Secreta", "Aluguel Secreto", "Salario Secreto", "Notebook Secreto", "Loja Secreta", "Freela Secreto",
                "2500.50", "350.00", "800.00")) {
            assertThat(allLogs).doesNotContain(secret);
        }
    }

    @Test
    @DisplayName("Replay após exclusão deve retornar 404 Not Found, logar replay sem recriar recurso")
    void deveRetornar404NoReplayAposExclusao(final CapturedOutput output) throws Exception {
        final String tenant = "idem-deleted-" + UUID.randomUUID();
        final String key = UUID.randomUUID().toString();
        final ContaRequestDTO req = new ContaRequestDTO("Conta Excluir", "Obs");

        final MvcResult created = mockMvc.perform(post(ApiPaths.V1_CONTAS)
                .cookie(authCookie(tenant))
                .with(csrf())
                .header(IdempotencyKeySupport.IDEMPOTENCY_KEY_HEADER, key)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andReturn();
        final Long id = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(delete(ApiPaths.V1_CONTAS + "/" + id)
                .cookie(authCookie(tenant))
                .with(csrf()))
                .andExpect(status().isNoContent());

        listAppender.list.clear();
        mockMvc.perform(post(ApiPaths.V1_CONTAS)
                .cookie(authCookie(tenant))
                .with(csrf())
                .header(IdempotencyKeySupport.IDEMPOTENCY_KEY_HEADER, key)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));

        assertThat(countByTenant("contas", tenant)).isZero();
        assertLogReplaySemCriarESemChave(key, "Conta", id, ApiPaths.V1_CONTAS, "recurso_nao_encontrado");
        assertThat(output.getAll())
                .doesNotContain(key)
                .doesNotContain(key.toUpperCase(Locale.ROOT))
                .doesNotContain("Conta Excluir");
    }

    @Test
    @DisplayName("Mesma chave com payload divergente deve retornar 422 Unprocessable Content sem criar nem alterar registros")
    void deveRetornar422ParaPayloadDivergente(final CapturedOutput output) throws Exception {
        final String tenant = "idem-422-" + UUID.randomUUID();
        final String key = UUID.randomUUID().toString();
        final String originalJson = "{\"descricao\":\"Conta Original\",\"observacoes\":\"Obs 1\"}";

        final MvcResult originalRes = mockMvc.perform(post(ApiPaths.V1_CONTAS)
                .cookie(authCookie(tenant))
                .with(csrf())
                .header(IdempotencyKeySupport.IDEMPOTENCY_KEY_HEADER, key)
                .contentType(MediaType.APPLICATION_JSON)
                .content(originalJson))
                .andExpect(status().isOk())
                .andReturn();
        final Long originalId = objectMapper.readTree(originalRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(post(ApiPaths.V1_CONTAS)
                .cookie(authCookie(tenant))
                .with(csrf())
                .header(IdempotencyKeySupport.IDEMPOTENCY_KEY_HEADER, key)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"descricao\":\"Conta Diferente\",\"observacoes\":\"Obs 2\"}"))
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.status").value(422));

        mockMvc.perform(post(ApiPaths.V1_CONTAS)
                .cookie(authCookie(tenant))
                .with(csrf())
                .header(IdempotencyKeySupport.IDEMPOTENCY_KEY_HEADER, key)
                .contentType(MediaType.APPLICATION_JSON)
                .content(originalJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(originalId));

        assertThat(jdbcTemplate.queryForList(
                "SELECT descricao FROM contas WHERE usuario_id = :u",
                Map.of("u", tenant),
                String.class))
                .containsExactly("Conta Original");
        assertThat(output.getAll())
                .doesNotContain(key)
                .doesNotContain(key.toUpperCase(Locale.ROOT));
    }

    @Test
    @DisplayName("Concorrência em voo com mesma chave deve retornar 409 Conflict rápido sem bloquear e permitir replay após conclusão")
    void deveRetornar409EmConcorrenciaEmVooEPermitirReplayAposConclusao(final CapturedOutput output) throws Exception {
        final String tenant = "idem-409-" + UUID.randomUUID();
        final String key = UUID.randomUUID().toString();
        final ContaRequestDTO req = new ContaRequestDTO("Conta Concorrente", "Obs");

        final CountDownLatch enteredCreator = new CountDownLatch(1);
        final CountDownLatch allowCreatorFinish = new CountDownLatch(1);

        final ExecutorService executor = Executors.newSingleThreadExecutor();
        try {
            final Future<ContaResponseDTO> inFlight = executor.submit(() -> {
                TenantContext.setTenantId(tenant);
                try {
                    return idempotencyService.execute(
                            "POST",
                            ApiPaths.V1_CONTAS,
                            key,
                            req,
                            "Conta",
                            () -> {
                                enteredCreator.countDown();
                                try {
                                    assertThat(allowCreatorFinish.await(10, TimeUnit.SECONDS)).isTrue();
                                } catch (final InterruptedException e) {
                                    Thread.currentThread().interrupt();
                                    throw new IllegalStateException(e);
                                }
                                return contaService.criar(req);
                            },
                            ContaResponseDTO::id,
                            contaService::buscarPorId
                    );
                } finally {
                    TenantContext.clear();
                }
            });

            assertThat(enteredCreator.await(5, TimeUnit.SECONDS)).isTrue();

            final Map<String, Object> inFlightDates = jdbcTemplate.queryForMap(
                    "SELECT criado_em, expira_em FROM idempotency_keys WHERE usuario_id = :u AND idempotency_key = :k",
                    Map.of("u", tenant, "k", key));
            final Duration leaseDuration = Duration.between(
                    ((java.sql.Timestamp) inFlightDates.get("criado_em")).toInstant(),
                    ((java.sql.Timestamp) inFlightDates.get("expira_em")).toInstant());
            assertThat(leaseDuration).isEqualTo(Duration.ofMinutes(5));

            // Enquanto em processamento, payload divergente retorna 422 sem invalidar o claim original
            mockMvc.perform(post(ApiPaths.V1_CONTAS)
                    .cookie(authCookie(tenant))
                    .with(csrf())
                    .header(IdempotencyKeySupport.IDEMPOTENCY_KEY_HEADER, key)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"descricao\":\"Conta Divergente\",\"observacoes\":\"Obs\"}"))
                    .andExpect(status().is(422))
                    .andExpect(jsonPath("$.status").value(422));

            // Segunda requisição concorrente idêntica falha rápido com 409 enquanto a primeira ainda está em voo
            mockMvc.perform(post(ApiPaths.V1_CONTAS)
                    .cookie(authCookie(tenant))
                    .with(csrf())
                    .header(IdempotencyKeySupport.IDEMPOTENCY_KEY_HEADER, key)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(req)))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.status").value(409));

            allowCreatorFinish.countDown();
            final ContaResponseDTO persisted = inFlight.get(5, TimeUnit.SECONDS);
            assertThat(persisted.id()).isPositive();

            final Map<String, Object> completedDates = jdbcTemplate.queryForMap(
                    "SELECT criado_em, expira_em FROM idempotency_keys WHERE usuario_id = :u AND idempotency_key = :k",
                    Map.of("u", tenant, "k", key));
            final Duration completedTtl = Duration.between(
                    ((java.sql.Timestamp) completedDates.get("criado_em")).toInstant(),
                    ((java.sql.Timestamp) completedDates.get("expira_em")).toInstant());
            assertThat(completedTtl)
                    .isBetween(Duration.ofHours(24), Duration.ofHours(24).plusMinutes(1));

            // Replay HTTP após conclusão deve retornar 200 OK com a Conta persistida, sem reexecutar CRIAR
            listAppender.list.clear();
            mockMvc.perform(post(ApiPaths.V1_CONTAS)
                    .cookie(authCookie(tenant))
                    .with(csrf())
                    .header(IdempotencyKeySupport.IDEMPOTENCY_KEY_HEADER, key)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(req)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(persisted.id()))
                    .andExpect(jsonPath("$.descricao").value("Conta Concorrente"));

            assertThat(countByTenant("contas", tenant)).isEqualTo(1);
            assertLogReplaySemCriarESemChave(key, "Conta", persisted.id(), ApiPaths.V1_CONTAS, "replay");
            assertThat(output.getAll())
                    .doesNotContain(key)
                    .doesNotContain(key.toUpperCase(Locale.ROOT));
        } finally {
            allowCreatorFinish.countDown();
            executor.shutdownNow();
            assertThat(executor.awaitTermination(5, TimeUnit.SECONDS)).isTrue();
        }
    }

    @Test
    @DisplayName("Corrida simultânea real no PostgreSQL com barreira sobre chave inédita deve criar apenas um registro")
    void deveGarantirUnicidadeEmCorridaSimultaneaComBarreiraNoPostgreSql() throws Exception {
        final String tenant = "idem-race-" + UUID.randomUUID();
        final String key = UUID.randomUUID().toString();
        final String body = objectMapper.writeValueAsString(new ContaRequestDTO("Conta Corrida", "Obs"));

        final CountDownLatch ready = new CountDownLatch(2);
        final CountDownLatch start = new CountDownLatch(1);
        final ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            final List<Future<Integer>> futures = new ArrayList<>();
            for (int i = 0; i < 2; i++) {
                futures.add(pool.submit(() -> {
                    ready.countDown();
                    assertThat(start.await(5, TimeUnit.SECONDS)).isTrue();
                    return mockMvc.perform(post(ApiPaths.V1_CONTAS)
                            .cookie(authCookie(tenant))
                            .with(csrf())
                            .header(IdempotencyKeySupport.IDEMPOTENCY_KEY_HEADER, key)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                            .andReturn()
                            .getResponse()
                            .getStatus();
                }));
            }

            assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
            start.countDown();

            final List<Integer> statuses = new ArrayList<>();
            for (final Future<Integer> f : futures) {
                statuses.add(f.get(10, TimeUnit.SECONDS));
            }
            assertThat(statuses).allSatisfy(st -> assertThat(st).isIn(200, 409));
            assertThat(statuses).contains(200);
            assertThat(countByTenant("contas", tenant)).isEqualTo(1);
            assertThat(countKey(tenant, key)).isEqualTo(1);
        } finally {
            pool.shutdownNow();
            assertThat(pool.awaitTermination(5, TimeUnit.SECONDS)).isTrue();
        }
    }

    @Test
    @DisplayName("Falha em markCompleted ou rollback de transação externa deve reverter criação da entidade e não deixar chave órfã")
    void deveManterAtomicidadeTransacionalEntreCriacaoDeRecursoEConclusaoDeIdempotencia() throws Exception {
        final String tenant = "idem-atomic-" + UUID.randomUUID();
        final String keyMarkFail = UUID.randomUUID().toString();
        final String keyOuterRollback = UUID.randomUUID().toString();
        final ContaRequestDTO req = new ContaRequestDTO("Conta Atomica", "Obs");

        final TransactionTemplate requiresNewTx = new TransactionTemplate(transactionManager);
        requiresNewTx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        final TransactionTemplate requiredTx = new TransactionTemplate(transactionManager);
        requiredTx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRED);

        // 1. Remove claim em REQUIRES_NEW após contaService.criar para simular perda do registro antes de markCompleted
        TenantContext.setTenantId(tenant);
        try {
            listAppender.list.clear();
            assertThatThrownBy(() -> idempotencyService.execute(
                    "POST",
                    ApiPaths.V1_CONTAS,
                    keyMarkFail,
                    req,
                    "Conta",
                    () -> {
                        final ContaResponseDTO created = contaService.criar(req);
                        requiresNewTx.executeWithoutResult(status -> jdbcTemplate.update(
                                "DELETE FROM idempotency_keys WHERE usuario_id = :u AND idempotency_key = :k",
                                Map.of("u", tenant, "k", keyMarkFail)));
                        return created;
                    },
                    ContaResponseDTO::id,
                    contaService::buscarPorId
            )).isInstanceOf(IdempotencyConflictException.class)
                    .hasMessageContaining("Conflito ao concluir processamento");
        } finally {
            TenantContext.clear();
        }

        assertThat(countByTenant("contas", tenant)).isZero();
        assertThat(countKey(tenant, keyMarkFail)).isZero();
        assertThat(listAppender.list.stream()
                .filter(e -> e.getLevel() == Level.INFO && e.getFormattedMessage().contains("CRIAR"))
                .toList()).isEmpty();

        // 2. Rollback de transação externa após conclusão de idempotencyService.execute deve liberar chave via synchronization
        TenantContext.setTenantId(tenant);
        try {
            listAppender.list.clear();
            assertThatThrownBy(() -> requiredTx.executeWithoutResult(status -> {
                idempotencyService.execute(
                        "POST",
                        ApiPaths.V1_CONTAS,
                        keyOuterRollback,
                        req,
                        "Conta",
                        () -> contaService.criar(req),
                        ContaResponseDTO::id,
                        contaService::buscarPorId
                );
                throw new IllegalStateException("Falha externa após execute");
            })).isInstanceOf(IllegalStateException.class);
        } finally {
            TenantContext.clear();
        }

        assertThat(countByTenant("contas", tenant)).isZero();
        assertThat(countKey(tenant, keyOuterRollback)).isZero();
        assertThat(listAppender.list.stream()
                .filter(e -> e.getLevel() == Level.INFO && e.getFormattedMessage().contains("CRIAR"))
                .toList()).isEmpty();

        // Chave liberada deve permitir nova tentativa HTTP bem-sucedida
        mockMvc.perform(post(ApiPaths.V1_CONTAS)
                .cookie(authCookie(tenant))
                .with(csrf())
                .header(IdempotencyKeySupport.IDEMPOTENCY_KEY_HEADER, keyOuterRollback)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk());
        assertThat(countByTenant("contas", tenant)).isEqualTo(1);
    }

    @Test
    @DisplayName("Falhas (400, 403, 404, 500) devem liberar a chave para nova tentativa bem-sucedida")
    void deveLiberarChaveEmFalhas400403404500(final CapturedOutput output) throws Exception {
        final String tenantA = "idem-fail-a-" + UUID.randomUUID();
        final String tenantB = "idem-fail-b-" + UUID.randomUUID();
        final Long contaA = criarConta(tenantA, "Conta A");
        final Long contaB = criarConta(tenantB, "Conta B");
        final Long catB = criarCategoria(tenantB, "Cat B");

        // 1. 400 (validação DTO) libera chave
        final String key400 = UUID.randomUUID().toString();
        listAppender.list.clear();
        mockMvc.perform(post(ApiPaths.V1_CONTAS)
                .cookie(authCookie(tenantB))
                .with(csrf())
                .header(IdempotencyKeySupport.IDEMPOTENCY_KEY_HEADER, key400)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"descricao\":\"\",\"observacoes\":\"Obs\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").isNotEmpty());
        assertContextosEMdcLimpos();
        assertThat(countKey(tenantB, key400)).isZero();
        assertThat(listAppender.list.stream()
                .filter(e -> e.getLevel() == Level.INFO && e.getFormattedMessage().contains("CRIAR"))
                .toList()).isEmpty();

        mockMvc.perform(post(ApiPaths.V1_CONTAS)
                .cookie(authCookie(tenantB))
                .with(csrf())
                .header(IdempotencyKeySupport.IDEMPOTENCY_KEY_HEADER, key400)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"descricao\":\"Conta Valida\",\"observacoes\":\"Obs\"}"))
                .andExpect(status().isOk());

        // 2. 403 (conta de outro tenant) libera chave
        final String key403 = UUID.randomUUID().toString();
        listAppender.list.clear();
        mockMvc.perform(post(ApiPaths.V1_DESPESAS_FIXAS)
                .cookie(authCookie(tenantB))
                .with(csrf())
                .header(IdempotencyKeySupport.IDEMPOTENCY_KEY_HEADER, key403)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new DespesaFixaRequestDTO(
                        "Desp Cross", new BigDecimal("100.00"), new IdReferenceDTO(contaA), new IdReferenceDTO(catB),
                        "Obs", LocalDate.of(2026, 1, 1)))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.message").isNotEmpty());
        assertContextosEMdcLimpos();
        assertThat(countKey(tenantB, key403)).isZero();
        assertThat(listAppender.list.stream()
                .filter(e -> e.getLevel() == Level.INFO && e.getFormattedMessage().contains("CRIAR"))
                .toList()).isEmpty();

        // 3. 404 (conta inexistente) libera chave
        final String key404 = UUID.randomUUID().toString();
        listAppender.list.clear();
        mockMvc.perform(post(ApiPaths.V1_DESPESAS_FIXAS)
                .cookie(authCookie(tenantB))
                .with(csrf())
                .header(IdempotencyKeySupport.IDEMPOTENCY_KEY_HEADER, key404)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new DespesaFixaRequestDTO(
                        "Desp Inex", new BigDecimal("100.00"), new IdReferenceDTO(999_999_999L), new IdReferenceDTO(catB),
                        "Obs", LocalDate.of(2026, 1, 1)))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").isNotEmpty());
        assertContextosEMdcLimpos();
        assertThat(countKey(tenantB, key404)).isZero();
        assertThat(listAppender.list.stream()
                .filter(e -> e.getLevel() == Level.INFO && e.getFormattedMessage().contains("CRIAR"))
                .toList()).isEmpty();

        // 4. 500 simulado no serviço libera chave e não emite CRIAR
        final String key500 = UUID.randomUUID().toString();
        final ContaRequestDTO conta500 = new ContaRequestDTO("Conta 500", "Obs");
        TenantContext.setTenantId(tenantB);
        try {
            listAppender.list.clear();
            assertThatThrownBy(() -> idempotencyService.execute(
                    "POST",
                    ApiPaths.V1_CONTAS,
                    key500,
                    conta500,
                    "Conta",
                    () -> {
                        throw new RuntimeException("Falha interna 500");
                    },
                    ContaResponseDTO::id,
                    id -> Optional.empty()
            )).isInstanceOf(RuntimeException.class);
        } finally {
            TenantContext.clear();
        }
        assertThat(countKey(tenantB, key500)).isZero();
        assertThat(listAppender.list.stream()
                .filter(e -> e.getLevel() == Level.INFO && e.getFormattedMessage().contains("CRIAR"))
                .toList()).isEmpty();

        // Todas as chaves de falha (403, 404, 500) devem funcionar em nova tentativa válida
        mockMvc.perform(post(ApiPaths.V1_DESPESAS_FIXAS)
                .cookie(authCookie(tenantB))
                .with(csrf())
                .header(IdempotencyKeySupport.IDEMPOTENCY_KEY_HEADER, key403)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new DespesaFixaRequestDTO(
                        "Desp Ok 403", new BigDecimal("100.00"), new IdReferenceDTO(contaB), new IdReferenceDTO(catB),
                        "Obs", LocalDate.of(2026, 1, 1)))))
                .andExpect(status().isOk());

        mockMvc.perform(post(ApiPaths.V1_DESPESAS_FIXAS)
                .cookie(authCookie(tenantB))
                .with(csrf())
                .header(IdempotencyKeySupport.IDEMPOTENCY_KEY_HEADER, key404)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new DespesaFixaRequestDTO(
                        "Desp Ok 404", new BigDecimal("100.00"), new IdReferenceDTO(contaB), new IdReferenceDTO(catB),
                        "Obs", LocalDate.of(2026, 1, 1)))))
                .andExpect(status().isOk());

        final MvcResult recovered500 = mockMvc.perform(post(ApiPaths.V1_CONTAS)
                .cookie(authCookie(tenantB))
                .with(csrf())
                .header(IdempotencyKeySupport.IDEMPOTENCY_KEY_HEADER, key500)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(conta500)))
                .andExpect(status().isOk())
                .andReturn();
        final Long recovered500Id = objectMapper.readTree(recovered500.getResponse().getContentAsString()).get("id").asLong();

        assertThat(countByTenant("contas", tenantB)).isEqualTo(3);
        assertThat(countByTenant("despesas_fixas", tenantB)).isEqualTo(2);

        // Replay com chave recuperada responde 200 sem duplicar
        mockMvc.perform(post(ApiPaths.V1_CONTAS)
                .cookie(authCookie(tenantB))
                .with(csrf())
                .header(IdempotencyKeySupport.IDEMPOTENCY_KEY_HEADER, key500)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(conta500)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(recovered500Id));
        assertThat(countByTenant("contas", tenantB)).isEqualTo(3);

        for (final String secret : List.of(
                key400, key403, key404, key500, "Desp Cross", "Desp Inex", "Conta 500")) {
            assertThat(output.getAll()).doesNotContain(secret);
        }
    }

    @Test
    @DisplayName("Deve isolar chaves e replays/expirações por usuario_id e por rota sem colisão nem vazamento")
    void deveIsolarPorTenantERota() throws Exception {
        final String tenantA = "idem-iso-a-" + UUID.randomUUID();
        final String tenantB = "idem-iso-b-" + UUID.randomUUID();
        final String sharedKey = UUID.randomUUID().toString();
        final String sharedContaJson = "{\"descricao\":\"Conta Compart\",\"observacoes\":\"Mesma\"}";
        final String sharedCatJson = "{\"descricao\":\"Cat Compart\",\"observacoes\":\"Mesma\"}";

        final MvcResult resContaA = mockMvc.perform(post(ApiPaths.V1_CONTAS)
                .cookie(authCookie(tenantA))
                .with(csrf())
                .header(IdempotencyKeySupport.IDEMPOTENCY_KEY_HEADER, sharedKey)
                .contentType(MediaType.APPLICATION_JSON)
                .content(sharedContaJson))
                .andExpect(status().isOk())
                .andReturn();

        final MvcResult resContaB = mockMvc.perform(post(ApiPaths.V1_CONTAS)
                .cookie(authCookie(tenantB))
                .with(csrf())
                .header(IdempotencyKeySupport.IDEMPOTENCY_KEY_HEADER, sharedKey)
                .contentType(MediaType.APPLICATION_JSON)
                .content(sharedContaJson))
                .andExpect(status().isOk())
                .andReturn();

        final MvcResult resCatA = mockMvc.perform(post(ApiPaths.V1_CATEGORIAS)
                .cookie(authCookie(tenantA))
                .with(csrf())
                .header(IdempotencyKeySupport.IDEMPOTENCY_KEY_HEADER, sharedKey)
                .contentType(MediaType.APPLICATION_JSON)
                .content(sharedCatJson))
                .andExpect(status().isOk())
                .andReturn();

        final Long contaAId = objectMapper.readTree(resContaA.getResponse().getContentAsString()).get("id").asLong();
        final Long contaBId = objectMapper.readTree(resContaB.getResponse().getContentAsString()).get("id").asLong();
        final Long catAId = objectMapper.readTree(resCatA.getResponse().getContentAsString()).get("id").asLong();

        assertThat(contaAId).isNotEqualTo(contaBId);
        assertThat(catAId).isPositive();
        assertThat(countByTenant("contas", tenantA)).isEqualTo(1);
        assertThat(countByTenant("contas", tenantB)).isEqualTo(1);
        assertThat(countByTenant("categorias", tenantA)).isEqualTo(1);
        assertThat(countByTenant("categorias", tenantB)).isZero();

        // Replays com payload idêntico devem consultar/retornar exclusivamente o próprio tenant e rota
        mockMvc.perform(post(ApiPaths.V1_CONTAS)
                .cookie(authCookie(tenantB))
                .with(csrf())
                .header(IdempotencyKeySupport.IDEMPOTENCY_KEY_HEADER, sharedKey)
                .contentType(MediaType.APPLICATION_JSON)
                .content(sharedContaJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(contaBId));
        mockMvc.perform(post(ApiPaths.V1_CATEGORIAS)
                .cookie(authCookie(tenantA))
                .with(csrf())
                .header(IdempotencyKeySupport.IDEMPOTENCY_KEY_HEADER, sharedKey)
                .contentType(MediaType.APPLICATION_JSON)
                .content(sharedCatJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(catAId));
        mockMvc.perform(post(ApiPaths.V1_CONTAS)
                .cookie(authCookie(tenantA))
                .with(csrf())
                .header(IdempotencyKeySupport.IDEMPOTENCY_KEY_HEADER, sharedKey)
                .contentType(MediaType.APPLICATION_JSON)
                .content(sharedContaJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(contaAId));

        // Expirar e reivindicar sharedKey apenas para tenantA em V1_CONTAS preserva tenantB e V1_CATEGORIAS de tenantA
        jdbcTemplate.update(
                "UPDATE idempotency_keys SET expira_em = :expira "
                        + "WHERE usuario_id = :u AND rota = :r AND idempotency_key = :k",
                Map.of(
                        "expira", OffsetDateTime.ofInstant(Instant.now().minusSeconds(60), ZoneOffset.UTC),
                        "u", tenantA,
                        "r", ApiPaths.V1_CONTAS,
                        "k", sharedKey
                ));

        final MvcResult reclaimedContaA = mockMvc.perform(post(ApiPaths.V1_CONTAS)
                .cookie(authCookie(tenantA))
                .with(csrf())
                .header(IdempotencyKeySupport.IDEMPOTENCY_KEY_HEADER, sharedKey)
                .contentType(MediaType.APPLICATION_JSON)
                .content(sharedContaJson))
                .andExpect(status().isOk())
                .andReturn();
        final Long newContaAId = objectMapper.readTree(reclaimedContaA.getResponse().getContentAsString()).get("id").asLong();
        assertThat(newContaAId).isNotEqualTo(contaAId);

        mockMvc.perform(post(ApiPaths.V1_CONTAS)
                .cookie(authCookie(tenantB))
                .with(csrf())
                .header(IdempotencyKeySupport.IDEMPOTENCY_KEY_HEADER, sharedKey)
                .contentType(MediaType.APPLICATION_JSON)
                .content(sharedContaJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(contaBId));
        mockMvc.perform(post(ApiPaths.V1_CATEGORIAS)
                .cookie(authCookie(tenantA))
                .with(csrf())
                .header(IdempotencyKeySupport.IDEMPOTENCY_KEY_HEADER, sharedKey)
                .contentType(MediaType.APPLICATION_JSON)
                .content(sharedCatJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(catAId));

        assertThat(countByTenant("contas", tenantA)).isEqualTo(2);
        assertThat(countByTenant("contas", tenantB)).isEqualTo(1);
        assertThat(countByTenant("categorias", tenantA)).isEqualTo(1);
    }

    @Test
    @DisplayName("Chave expirada (CONCLUIDO ou EM_PROCESSAMENTO) deve permitir nova criação; boot e @Scheduled devem limpar apenas expirados")
    void deveReivindicarChaveExpiradaELimparNoStartupENoAgendamento(final CapturedOutput output) throws Exception {
        final String tenant = "idem-ttl-" + UUID.randomUUID();
        final String expiredReuseKey = UUID.randomUUID().toString();
        final String expiredInProgressReuseKey = UUID.randomUUID().toString();

        // 1. Cria CONCLUIDO e força expiração no banco -> mesmo UUID cria novo recurso
        final MvcResult first = mockMvc.perform(post(ApiPaths.V1_CONTAS)
                .cookie(authCookie(tenant))
                .with(csrf())
                .header(IdempotencyKeySupport.IDEMPOTENCY_KEY_HEADER, expiredReuseKey)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"descricao\":\"Antes TTL\",\"observacoes\":\"Obs\"}"))
                .andExpect(status().isOk())
                .andReturn();
        final Long firstId = objectMapper.readTree(first.getResponse().getContentAsString()).get("id").asLong();

        jdbcTemplate.update(
                "UPDATE idempotency_keys SET expira_em = :expira WHERE usuario_id = :u AND idempotency_key = :k",
                Map.of(
                        "expira", OffsetDateTime.ofInstant(Instant.now().minusSeconds(60), ZoneOffset.UTC),
                        "u", tenant,
                        "k", expiredReuseKey
                ));

        final MvcResult second = mockMvc.perform(post(ApiPaths.V1_CONTAS)
                .cookie(authCookie(tenant))
                .with(csrf())
                .header(IdempotencyKeySupport.IDEMPOTENCY_KEY_HEADER, expiredReuseKey)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"descricao\":\"Depois TTL\",\"observacoes\":\"Obs\"}"))
                .andExpect(status().isOk())
                .andReturn();
        final Long secondId = objectMapper.readTree(second.getResponse().getContentAsString()).get("id").asLong();
        assertThat(secondId).isNotEqualTo(firstId);

        // 2. Lease EM_PROCESSAMENTO expirado (recurso_tipo/id nulos) deve ser removido e reivindicado em PostgreSQL
        jdbcTemplate.update(
                "INSERT INTO idempotency_keys(usuario_id, metodo, rota, idempotency_key, request_hash, status, recurso_tipo, recurso_id, criado_em, expira_em) "
                        + "VALUES (:u, 'POST', '/api/v1/contas', :k, :h, 'EM_PROCESSAMENTO', NULL, NULL, :c, :e)",
                Map.of(
                        "u", tenant,
                        "k", expiredInProgressReuseKey,
                        "h", "d".repeat(64),
                        "c", OffsetDateTime.ofInstant(Instant.now().minusSeconds(400), ZoneOffset.UTC),
                        "e", OffsetDateTime.ofInstant(Instant.now().minusSeconds(60), ZoneOffset.UTC)
                ));

        final MvcResult reclaimedInProgress = mockMvc.perform(post(ApiPaths.V1_CONTAS)
                .cookie(authCookie(tenant))
                .with(csrf())
                .header(IdempotencyKeySupport.IDEMPOTENCY_KEY_HEADER, expiredInProgressReuseKey)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"descricao\":\"Recuperada Lease\",\"observacoes\":\"Obs\"}"))
                .andExpect(status().isOk())
                .andReturn();
        final Long reclaimedInProgressId = objectMapper
                .readTree(reclaimedInProgress.getResponse().getContentAsString()).get("id").asLong();

        final Map<String, Object> reclaimedRow = jdbcTemplate.queryForMap(
                "SELECT status, recurso_id, criado_em, expira_em FROM idempotency_keys "
                        + "WHERE usuario_id = :u AND idempotency_key = :k",
                Map.of("u", tenant, "k", expiredInProgressReuseKey));
        assertThat(reclaimedRow.get("status")).isEqualTo("CONCLUIDO");
        assertThat(reclaimedRow.get("recurso_id")).isEqualTo(reclaimedInProgressId);
        assertThat(Duration.between(
                ((java.sql.Timestamp) reclaimedRow.get("criado_em")).toInstant(),
                ((java.sql.Timestamp) reclaimedRow.get("expira_em")).toInstant()))
                .isBetween(Duration.ofHours(24), Duration.ofHours(24).plusMinutes(1));

        // 3. Limpeza de expirados (CONCLUIDO e EM_PROCESSAMENTO) isolada no boot (cleanup-interval=24h evita corrida com @Scheduled)
        jdbcTemplate.update(
                "DELETE FROM idempotency_keys WHERE expira_em <= :agora",
                Map.of("agora", OffsetDateTime.ofInstant(Instant.now(), ZoneOffset.UTC)));

        final String expiredBootKey = UUID.randomUUID().toString();
        final String expiredInProgressBootKey = UUID.randomUUID().toString();
        final String validBootKey = UUID.randomUUID().toString();
        final String validInProgressKey = UUID.randomUUID().toString();
        final String expiredSchedKey = UUID.randomUUID().toString();
        final String expiredInProgressSchedKey = UUID.randomUUID().toString();

        insertIdempotencyRow(tenant, expiredBootKey, "a".repeat(64), "CONCLUIDO", 1L, -10);
        insertIdempotencyRow(tenant, expiredInProgressBootKey, "e".repeat(64), "EM_PROCESSAMENTO", null, -10);
        insertIdempotencyRow(tenant, validBootKey, "b".repeat(64), "CONCLUIDO", 2L, 3600);
        insertIdempotencyRow(tenant, validInProgressKey, "f".repeat(64), "EM_PROCESSAMENTO", null, 3600);

        final int bootLogStart = output.getAll().length();
        try (var bootContext = startSecondaryContext("24h")) {
            assertThat(bootContext.isActive()).isTrue();
            assertThat(countKey(tenant, expiredBootKey)).isZero();
            assertThat(countKey(tenant, expiredInProgressBootKey)).isZero();
            assertThat(countKey(tenant, validBootKey)).isEqualTo(1);
            assertThat(countKey(tenant, validInProgressKey)).isEqualTo(1);
            assertThat(output.getAll().substring(bootLogStart))
                    .contains("Limpeza de chaves de idempotência expiradas concluída: removidos=2");
        }

        // 4. Limpeza periódica via @Scheduled com polling monotônico (System.nanoTime)
        try (var schedContext = startSecondaryContext("150ms")) {
            assertThat(schedContext.isActive()).isTrue();
            final int schedLogStart = output.getAll().length();
            jdbcTemplate.update("""
                    INSERT INTO idempotency_keys(usuario_id, metodo, rota, idempotency_key, request_hash, status, recurso_tipo, recurso_id, criado_em, expira_em)
                    VALUES
                      (:u, 'POST', '/api/v1/contas', :k1, :h1, 'CONCLUIDO', 'Conta', 3, :c, :e),
                      (:u, 'POST', '/api/v1/contas', :k2, :h2, 'EM_PROCESSAMENTO', NULL, NULL, :c, :e)
                    """, Map.of(
                    "u", tenant,
                    "k1", expiredSchedKey,
                    "h1", "c".repeat(64),
                    "k2", expiredInProgressSchedKey,
                    "h2", "g".repeat(64),
                    "c", OffsetDateTime.ofInstant(Instant.now().minusSeconds(3600), ZoneOffset.UTC),
                    "e", OffsetDateTime.ofInstant(Instant.now().minusSeconds(5), ZoneOffset.UTC)));

            final long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
            while (System.nanoTime() < deadline
                    && (countKey(tenant, expiredSchedKey) > 0 || countKey(tenant, expiredInProgressSchedKey) > 0)) {
                Thread.sleep(50L);
            }
            assertThat(countKey(tenant, expiredSchedKey)).isZero();
            assertThat(countKey(tenant, expiredInProgressSchedKey)).isZero();
            assertThat(countKey(tenant, validBootKey)).isEqualTo(1);
            assertThat(countKey(tenant, validInProgressKey)).isEqualTo(1);
            assertThat(output.getAll().substring(schedLogStart))
                    .contains("Limpeza de chaves de idempotência expiradas concluída: removidos=2");
        }

        final String allLogs = output.getAll();
        for (final String key : List.of(
                expiredBootKey, expiredInProgressBootKey, validBootKey,
                validInProgressKey, expiredSchedKey, expiredInProgressSchedKey)) {
            assertThat(allLogs).doesNotContain(key);
        }
    }

    @Test
    @DisplayName("limparExpirados em lotes limitados deve remover todas as chaves expiradas preservando chaves ativas")
    void deveLimparChavesExpiradasEmLotesLimitadosNoPostgreSQL() {
        final String tenant = "idem-batch-" + UUID.randomUUID();
        final List<String> expiredKeys = List.of(
                UUID.randomUUID().toString(),
                UUID.randomUUID().toString(),
                UUID.randomUUID().toString(),
                UUID.randomUUID().toString(),
                UUID.randomUUID().toString()
        );
        final String activeKey = UUID.randomUUID().toString();

        for (int i = 0; i < expiredKeys.size(); i++) {
            insertIdempotencyRow(tenant, expiredKeys.get(i), ("e" + i).repeat(32).substring(0, 64), "CONCLUIDO", (long) (i + 1), -60L - i);
        }
        insertIdempotencyRow(tenant, activeKey, "f".repeat(64), "CONCLUIDO", 99L, 3600L);

        final int removed = idempotencyService.limparExpirados(2);

        assertThat(removed).isGreaterThanOrEqualTo(5);
        for (final String expiredKey : expiredKeys) {
            assertThat(countKey(tenant, expiredKey)).isZero();
        }
        assertThat(countKey(tenant, activeKey)).isEqualTo(1);
    }

    private void insertIdempotencyRow(
            final String tenant,
            final String key,
            final String hash,
            final String status,
            final Long recursoId,
            final long expiraOffsetSeconds) {
        final String recursoTipo = "CONCLUIDO".equals(status) ? "Conta" : null;
        final MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("u", tenant)
                .addValue("k", key)
                .addValue("h", hash)
                .addValue("s", status)
                .addValue("rt", recursoTipo)
                .addValue("ri", recursoId)
                .addValue("c", OffsetDateTime.ofInstant(Instant.now().minusSeconds(3600), ZoneOffset.UTC))
                .addValue("e", OffsetDateTime.ofInstant(Instant.now().plusSeconds(expiraOffsetSeconds), ZoneOffset.UTC));
        jdbcTemplate.update(
                "INSERT INTO idempotency_keys(usuario_id, metodo, rota, idempotency_key, request_hash, status, recurso_tipo, recurso_id, criado_em, expira_em) "
                        + "VALUES (:u, 'POST', '/api/v1/contas', :k, :h, :s, :rt, :ri, :c, :e)",
                params);
    }

    private ConfigurableApplicationContext startSecondaryContext(final String cleanupInterval) {
        return new SpringApplicationBuilder(BackendApplication.class)
                .web(WebApplicationType.NONE)
                .run(
                        "--spring.datasource.url=" + postgres.getJdbcUrl(),
                        "--spring.datasource.username=" + postgres.getUsername(),
                        "--spring.datasource.password=" + postgres.getPassword(),
                        "--jwt.secret=8f8a8473822a4d70b33b006a6b82b9937b8b4abcf35e408dbb0a1d4a04791e84",
                        "--app.frontend.url=http://localhost:5173",
                        "--spring.security.oauth2.client.registration.google.client-id=fake-client-id",
                        "--spring.security.oauth2.client.registration.google.client-secret=fake-client-secret",
                        "--app.idempotency.ttl=24h",
                        "--app.idempotency.cleanup-interval=" + cleanupInterval);
    }

    private long countKey(final String tenant, final String key) {
        final Long count = jdbcTemplate.queryForObject(
                "SELECT count(*) FROM idempotency_keys WHERE usuario_id = :u AND idempotency_key = :k",
                Map.of("u", tenant, "k", key),
                Long.class);
        return count != null ? count : 0L;
    }

    private long countByTenant(final String table, final String tenant) {
        final Long count = jdbcTemplate.queryForObject(
                "SELECT count(*) FROM " + table + " WHERE usuario_id = :u",
                Map.of("u", tenant),
                Long.class);
        return count != null ? count : 0L;
    }

    private void assertLogReplaySemCriarESemChave(
            final String rawKey,
            final String entidade,
            final Long recursoId,
            final String route,
            final String resultado) {
        final List<ILoggingEvent> infos = listAppender.list.stream()
                .filter(e -> e.getLevel() == Level.INFO)
                .toList();
        assertThat(infos)
                .hasSize(1)
                .allSatisfy(ev -> {
                    assertThat(ev.getThrowableProxy()).isNull();
                    assertThat(ev.getFormattedMessage())
                            .contains("method=POST")
                            .contains("uri=" + route)
                            .contains("entidade=" + entidade)
                            .contains("recursoId=" + recursoId)
                            .contains("resultado=" + resultado)
                            .doesNotContain("CRIAR");
                    assertThat(ev.getMDCPropertyMap().get("requestId")).isNotBlank();
                    assertThat(ev.getMDCPropertyMap().get("tenantId")).isNotBlank();
                });
        assertThat(listAppender.list)
                .allSatisfy(ev -> assertThat(ev.getFormattedMessage())
                        .doesNotContain(rawKey)
                        .doesNotContain(rawKey.toUpperCase(Locale.ROOT)));
    }

    private Long criarConta(final String tenant, final String descricao) throws Exception {
        final ContaRequestDTO request = new ContaRequestDTO(descricao, "Obs");
        final MvcResult result = mockMvc.perform(post(ApiPaths.V1_CONTAS)
                .cookie(authCookie(tenant))
                .with(csrf())
                .header(IdempotencyKeySupport.IDEMPOTENCY_KEY_HEADER, UUID.randomUUID().toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readValue(result.getResponse().getContentAsString(), ContaResponseDTO.class).id();
    }

    private Long criarCategoria(final String tenant, final String descricao) throws Exception {
        final CategoriaRequestDTO request = new CategoriaRequestDTO(descricao, "Obs");
        final MvcResult result = mockMvc.perform(post(ApiPaths.V1_CATEGORIAS)
                .cookie(authCookie(tenant))
                .with(csrf())
                .header(IdempotencyKeySupport.IDEMPOTENCY_KEY_HEADER, UUID.randomUUID().toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }
}
