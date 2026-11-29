package com.guilhermepagio.aureus.backend.idempotency;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionOperations;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.guilhermepagio.aureus.backend.domain.dto.ContaRequestDTO;
import com.guilhermepagio.aureus.backend.domain.dto.ContaResponseDTO;
import com.guilhermepagio.aureus.backend.exception.IdempotencyConflictException;
import com.guilhermepagio.aureus.backend.exception.IdempotencyPayloadMismatchException;
import com.guilhermepagio.aureus.backend.exception.InvalidIdempotencyKeyException;
import com.guilhermepagio.aureus.backend.exception.ResourceNotFoundException;
import com.guilhermepagio.aureus.backend.security.TenantContext;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;

class IdempotencyServiceTest {

    private static final String VALID_UUID = "550e8400-e29b-41d4-a716-446655440000";
    private static final Instant NOW = Instant.parse("2026-11-28T12:00:00Z");

    private NamedParameterJdbcTemplate jdbcTemplate;
    private IdempotencyKeySupport keySupport;
    private IdempotencyProperties properties;
    private Clock fixedClock;
    private AtomicInteger requiredTxCalls;
    private AtomicInteger requiresNewTxCalls;
    private IdempotencyService service;
    private Logger logger;
    private ListAppender<ILoggingEvent> appender;

    @BeforeEach
    void setUp() {
        jdbcTemplate = mock(NamedParameterJdbcTemplate.class);
        keySupport = new IdempotencyKeySupport();
        properties = new IdempotencyProperties(Duration.ofHours(24), Duration.ofHours(24), Duration.ofMinutes(5));
        fixedClock = Clock.fixed(NOW, ZoneOffset.UTC);
        requiredTxCalls = new AtomicInteger();
        requiresNewTxCalls = new AtomicInteger();

        final TransactionOperations requiredTx = new TransactionOperations() {
            @Override
            public <T> T execute(final TransactionCallback<T> action) {
                requiredTxCalls.incrementAndGet();
                return action.doInTransaction(mock(TransactionStatus.class));
            }
        };
        final TransactionOperations requiresNewTx = new TransactionOperations() {
            @Override
            public <T> T execute(final TransactionCallback<T> action) {
                requiresNewTxCalls.incrementAndGet();
                return action.doInTransaction(mock(TransactionStatus.class));
            }
        };

        service = new IdempotencyService(
                jdbcTemplate,
                keySupport,
                properties,
                requiredTx,
                requiresNewTx,
                fixedClock
        );

        TenantContext.setTenantId("tenant-1");

        logger = (Logger) LoggerFactory.getLogger(IdempotencyService.class);
        appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);
    }

    @AfterEach
    void tearDown() {
        if (logger != null && appender != null) {
            logger.detachAppender(appender);
            appender.stop();
        }
        TenantContext.clear();
    }

    @Test
    void deveRejeitarChaveInvalidaSemTocarNoBancoOuExecutarCriacao() {
        final ContaRequestDTO dto = new ContaRequestDTO("Nubank", "Obs");
        final AtomicInteger calls = new AtomicInteger();

        assertThatThrownBy(() -> service.execute(
                "POST",
                "/api/v1/contas",
                "chave-invalida",
                dto,
                "Conta",
                () -> {
                    calls.incrementAndGet();
                    return new ContaResponseDTO(1L, "Nubank", "Obs");
                },
                ContaResponseDTO::id,
                id -> Optional.empty()
        )).isInstanceOf(InvalidIdempotencyKeyException.class);

        assertThat(calls).hasValue(0);
        verifyNoInteractions(jdbcTemplate);
    }

    @Test
    void deveRejeitarQuandoTenantContextEstiverAusente() {
        TenantContext.clear();
        final ContaRequestDTO dto = new ContaRequestDTO("Nubank", "Obs");

        assertThatThrownBy(() -> service.execute(
                "POST",
                "/api/v1/contas",
                VALID_UUID,
                dto,
                "Conta",
                () -> new ContaResponseDTO(1L, "Nubank", "Obs"),
                ContaResponseDTO::id,
                id -> Optional.empty()
        )).isInstanceOf(IllegalStateException.class);

        verifyNoInteractions(jdbcTemplate);
    }

    @Test
    void deveReivindicarCriarEConcluirAtomicamenteQuandoChaveForInedita() {
        final ContaRequestDTO dto = new ContaRequestDTO("Nubank", "Obs");
        final ContaResponseDTO expected = new ContaResponseDTO(10L, "Nubank", "Obs");

        when(jdbcTemplate.update(anyString(), any(MapSqlParameterSource.class)))
                .thenReturn(0, 1);
        when(jdbcTemplate.queryForList(anyString(), any(MapSqlParameterSource.class), eq(Long.class)))
                .thenReturn(List.of(100L));

        final ContaResponseDTO actual = service.execute(
                "POST",
                "/api/v1/contas",
                VALID_UUID.toUpperCase(Locale.ROOT),
                dto,
                "Conta",
                () -> expected,
                ContaResponseDTO::id,
                id -> Optional.empty()
        );

        assertThat(actual).isEqualTo(expected);
        assertThat(requiresNewTxCalls).hasValue(1);
        assertThat(requiredTxCalls).hasValue(1);

        final ArgumentCaptor<String> sqlCaptor = ArgumentCaptor.forClass(String.class);
        final ArgumentCaptor<MapSqlParameterSource> paramsCaptor = ArgumentCaptor.forClass(MapSqlParameterSource.class);
        verify(jdbcTemplate, times(2)).update(sqlCaptor.capture(), paramsCaptor.capture());

        assertThat(sqlCaptor.getAllValues().get(0))
                .contains("DELETE FROM idempotency_keys")
                .contains("usuario_id = :usuarioId")
                .contains("AND metodo = :metodo")
                .contains("AND rota = :rota")
                .contains("AND idempotency_key = :idempotencyKey")
                .contains("AND expira_em <= :criadoEm");
        final MapSqlParameterSource deleteParams = paramsCaptor.getAllValues().get(0);
        assertThat(deleteParams.getValue("usuarioId")).isEqualTo("tenant-1");
        assertThat(deleteParams.getValue("metodo")).isEqualTo("POST");
        assertThat(deleteParams.getValue("rota")).isEqualTo("/api/v1/contas");
        assertThat(deleteParams.getValue("idempotencyKey")).isEqualTo(VALID_UUID);
        assertThat(deleteParams.getValue("criadoEm")).isEqualTo(OffsetDateTime.ofInstant(NOW, ZoneOffset.UTC));

        assertThat(sqlCaptor.getAllValues().get(1)).contains("WHERE id = :claimId");
        assertThat(paramsCaptor.getAllValues().get(1).getValue("claimId")).isEqualTo(100L);
        assertThat(paramsCaptor.getAllValues().get(1).getValue("expiraEm"))
                .isEqualTo(OffsetDateTime.ofInstant(NOW.plus(Duration.ofHours(24)), ZoneOffset.UTC));

        final ArgumentCaptor<MapSqlParameterSource> insertParamsCaptor = ArgumentCaptor.forClass(MapSqlParameterSource.class);
        verify(jdbcTemplate).queryForList(anyString(), insertParamsCaptor.capture(), eq(Long.class));
        assertThat(insertParamsCaptor.getValue().getValue("expiraEm"))
                .isEqualTo(OffsetDateTime.ofInstant(NOW.plus(Duration.ofMinutes(5)), ZoneOffset.UTC));
    }

    @Test
    void deveLiberarChaveEmProcessamentoQuandoCriacaoFalhar() {
        final ContaRequestDTO dto = new ContaRequestDTO("Nubank", "Obs");

        when(jdbcTemplate.update(anyString(), any(MapSqlParameterSource.class)))
                .thenReturn(0, 1);
        when(jdbcTemplate.queryForList(anyString(), any(MapSqlParameterSource.class), eq(Long.class)))
                .thenReturn(List.of(100L));

        assertThatThrownBy(() -> service.execute(
                "POST",
                "/api/v1/contas",
                VALID_UUID,
                dto,
                "Conta",
                () -> {
                    throw new IllegalStateException("Falha simulada");
                },
                ContaResponseDTO::id,
                id -> Optional.empty()
        )).isInstanceOf(IllegalStateException.class).hasMessage("Falha simulada");

        assertThat(requiresNewTxCalls).hasValue(2);
        assertThat(requiredTxCalls).hasValue(1);

        final ArgumentCaptor<String> sqlCaptor = ArgumentCaptor.forClass(String.class);
        final ArgumentCaptor<MapSqlParameterSource> paramsCaptor = ArgumentCaptor.forClass(MapSqlParameterSource.class);
        verify(jdbcTemplate, times(2)).update(sqlCaptor.capture(), paramsCaptor.capture());
        assertThat(sqlCaptor.getAllValues().get(1)).contains("DELETE FROM idempotency_keys").contains("WHERE id = :claimId");
        assertThat(paramsCaptor.getAllValues().get(1).getValue("claimId")).isEqualTo(100L);
        assertNoSecretInAllLogs("Falha simulada");
    }

    @Test
    @SuppressWarnings("unchecked")
    void deveAtenderReplayValidoComEstadoAtualELogarInfoSemChaveBruta() {
        final ContaRequestDTO dto = new ContaRequestDTO("Nubank", "Obs");
        final String hash = keySupport.hashRequest(dto);
        final ContaResponseDTO atual = new ContaResponseDTO(42L, "Nubank Editada", "Obs Nova");

        when(jdbcTemplate.update(anyString(), any(MapSqlParameterSource.class)))
                .thenReturn(0);
        when(jdbcTemplate.queryForList(anyString(), any(MapSqlParameterSource.class), eq(Long.class)))
                .thenReturn(List.of());
        when(jdbcTemplate.query(anyString(), any(MapSqlParameterSource.class), any(RowMapper.class)))
                .thenReturn(List.of(new IdempotencyService.StoredKeyRecord(
                        hash,
                        "CONCLUIDO",
                        "Conta",
                        42L,
                        OffsetDateTime.ofInstant(NOW.plusSeconds(3600), ZoneOffset.UTC)
                )));

        final AtomicInteger creatorCalls = new AtomicInteger();
        final ContaResponseDTO result = service.execute(
                "POST",
                "/api/v1/contas",
                VALID_UUID,
                dto,
                "Conta",
                () -> {
                    creatorCalls.incrementAndGet();
                    return new ContaResponseDTO(99L, "Nao deveria rodar", "");
                },
                ContaResponseDTO::id,
                id -> id == 42L ? Optional.of(atual) : Optional.empty()
        );

        assertThat(result).isEqualTo(atual);
        assertThat(creatorCalls).hasValue(0);
        assertThat(requiresNewTxCalls).hasValue(1);
        assertThat(requiredTxCalls).hasValue(0);

        final List<ILoggingEvent> infos = appender.list.stream()
                .filter(e -> e.getLevel() == Level.INFO)
                .toList();
        assertThat(infos).hasSize(1);
        assertThat(infos.get(0).getThrowableProxy()).isNull();
        assertThat(infos.get(0).getFormattedMessage())
                .contains("method=POST")
                .contains("uri=/api/v1/contas")
                .contains("entidade=Conta")
                .contains("recursoId=42")
                .contains("resultado=replay")
                .doesNotContain("CRIAR");
        assertNoSecretInAllLogs(VALID_UUID, VALID_UUID.toUpperCase(Locale.ROOT));
    }

    @Test
    @SuppressWarnings("unchecked")
    void deveRetornar404ELogarReplayQuandoRecursoTiverSidoExcluido() {
        final ContaRequestDTO dto = new ContaRequestDTO("Nubank", "Obs");
        final String hash = keySupport.hashRequest(dto);

        when(jdbcTemplate.update(anyString(), any(MapSqlParameterSource.class)))
                .thenReturn(0);
        when(jdbcTemplate.queryForList(anyString(), any(MapSqlParameterSource.class), eq(Long.class)))
                .thenReturn(List.of());
        when(jdbcTemplate.query(anyString(), any(MapSqlParameterSource.class), any(RowMapper.class)))
                .thenReturn(List.of(new IdempotencyService.StoredKeyRecord(
                        hash,
                        "CONCLUIDO",
                        "Conta",
                        42L,
                        OffsetDateTime.ofInstant(NOW.plusSeconds(3600), ZoneOffset.UTC)
                )));

        final AtomicInteger creatorCalls = new AtomicInteger();
        assertThatThrownBy(() -> service.execute(
                "POST",
                "/api/v1/contas",
                VALID_UUID,
                dto,
                "Conta",
                () -> {
                    creatorCalls.incrementAndGet();
                    return new ContaResponseDTO(99L, "Nao deveria rodar", "");
                },
                ContaResponseDTO::id,
                id -> Optional.empty()
        )).isInstanceOf(ResourceNotFoundException.class);

        assertThat(creatorCalls).hasValue(0);

        final List<ILoggingEvent> infos = appender.list.stream()
                .filter(e -> e.getLevel() == Level.INFO)
                .toList();
        assertThat(infos).hasSize(1);
        assertThat(infos.get(0).getThrowableProxy()).isNull();
        assertThat(infos.get(0).getFormattedMessage())
                .contains("method=POST")
                .contains("uri=/api/v1/contas")
                .contains("entidade=Conta")
                .contains("recursoId=42")
                .contains("resultado=recurso_nao_encontrado")
                .doesNotContain("CRIAR");
        assertNoSecretInAllLogs(VALID_UUID, VALID_UUID.toUpperCase(Locale.ROOT));
    }

    @Test
    @SuppressWarnings("unchecked")
    void deveLancar422QuandoPayloadDivergirNaMesmaChave() {
        final ContaRequestDTO dtoOriginal = new ContaRequestDTO("Nubank", "Obs");
        final ContaRequestDTO dtoDivergente = new ContaRequestDTO("Itau", "Obs");
        final String originalHash = keySupport.hashRequest(dtoOriginal);

        when(jdbcTemplate.update(anyString(), any(MapSqlParameterSource.class)))
                .thenReturn(0);
        when(jdbcTemplate.queryForList(anyString(), any(MapSqlParameterSource.class), eq(Long.class)))
                .thenReturn(List.of());
        when(jdbcTemplate.query(anyString(), any(MapSqlParameterSource.class), any(RowMapper.class)))
                .thenReturn(List.of(new IdempotencyService.StoredKeyRecord(
                        originalHash,
                        "CONCLUIDO",
                        "Conta",
                        42L,
                        OffsetDateTime.ofInstant(NOW.plusSeconds(3600), ZoneOffset.UTC)
                )));

        assertThatThrownBy(() -> service.execute(
                "POST",
                "/api/v1/contas",
                VALID_UUID,
                dtoDivergente,
                "Conta",
                () -> new ContaResponseDTO(99L, "Itau", "Obs"),
                ContaResponseDTO::id,
                id -> Optional.empty()
        )).isInstanceOf(IdempotencyPayloadMismatchException.class);

        verify(jdbcTemplate, never()).update(org.mockito.ArgumentMatchers.contains("CONCLUIDO"), any(MapSqlParameterSource.class));
        assertNoSecretInAllLogs(VALID_UUID, VALID_UUID.toUpperCase(Locale.ROOT), "Itau");
    }

    @Test
    @SuppressWarnings("unchecked")
    void deveLancar409QuandoChaveAindaEstiverEmProcessamento() {
        final ContaRequestDTO dto = new ContaRequestDTO("Nubank", "Obs");
        final String hash = keySupport.hashRequest(dto);

        when(jdbcTemplate.update(anyString(), any(MapSqlParameterSource.class)))
                .thenReturn(0);
        when(jdbcTemplate.queryForList(anyString(), any(MapSqlParameterSource.class), eq(Long.class)))
                .thenReturn(List.of());
        when(jdbcTemplate.query(anyString(), any(MapSqlParameterSource.class), any(RowMapper.class)))
                .thenReturn(List.of(new IdempotencyService.StoredKeyRecord(
                        hash,
                        "EM_PROCESSAMENTO",
                        null,
                        null,
                        OffsetDateTime.ofInstant(NOW.plusSeconds(3600), ZoneOffset.UTC)
                )));

        assertThatThrownBy(() -> service.execute(
                "POST",
                "/api/v1/contas",
                VALID_UUID,
                dto,
                "Conta",
                () -> new ContaResponseDTO(99L, "Nubank", "Obs"),
                ContaResponseDTO::id,
                id -> Optional.empty()
        )).isInstanceOf(IdempotencyConflictException.class);
        assertNoSecretInAllLogs(VALID_UUID, VALID_UUID.toUpperCase(Locale.ROOT));
    }

    @Test
    void deveEscoparConclusaoELiberacaoPorClaimIdSemSobrescreverNovaReivindicacao() {
        final ContaRequestDTO dto = new ContaRequestDTO("Nubank", "Obs");
        when(jdbcTemplate.queryForList(anyString(), any(MapSqlParameterSource.class), eq(Long.class)))
                .thenReturn(List.of(10L));
        when(jdbcTemplate.update(anyString(), any(MapSqlParameterSource.class)))
                .thenReturn(0, 0, 0);

        assertThatThrownBy(() -> service.execute(
                "POST",
                "/api/v1/contas",
                VALID_UUID,
                dto,
                "Conta",
                () -> new ContaResponseDTO(99L, "Nubank", "Obs"),
                ContaResponseDTO::id,
                id -> Optional.empty()
        )).isInstanceOf(IdempotencyConflictException.class)
                .hasMessageContaining("Conflito ao concluir processamento");

        final ArgumentCaptor<String> sqlCaptor = ArgumentCaptor.forClass(String.class);
        final ArgumentCaptor<MapSqlParameterSource> paramsCaptor = ArgumentCaptor.forClass(MapSqlParameterSource.class);
        verify(jdbcTemplate, times(3)).update(sqlCaptor.capture(), paramsCaptor.capture());

        assertThat(sqlCaptor.getAllValues().get(1))
                .contains("UPDATE idempotency_keys")
                .contains("WHERE id = :claimId")
                .contains("AND status = :statusEmProcessamento");
        assertThat(paramsCaptor.getAllValues().get(1).getValue("claimId")).isEqualTo(10L);

        assertThat(sqlCaptor.getAllValues().get(2))
                .contains("DELETE FROM idempotency_keys")
                .contains("WHERE id = :claimId")
                .contains("AND status = :statusEmProcessamento");
        assertThat(paramsCaptor.getAllValues().get(2).getValue("claimId")).isEqualTo(10L);
    }

    @Test
    void deveLiberarClaimViaSynchronizationQuandoTransacaoExternaSofrerRollbackEReterSeCommitada() {
        final ContaRequestDTO dto = new ContaRequestDTO("Nubank", "Obs");
        final ContaResponseDTO created = new ContaResponseDTO(11L, "Nubank", "Obs");

        when(jdbcTemplate.queryForList(anyString(), any(MapSqlParameterSource.class), eq(Long.class)))
                .thenReturn(List.of(555L));
        when(jdbcTemplate.update(anyString(), any(MapSqlParameterSource.class)))
                .thenReturn(0, 1, 1);

        try {
            TransactionSynchronizationManager.clear();
            TransactionSynchronizationManager.initSynchronization();
            TransactionSynchronizationManager.setActualTransactionActive(true);
            service.execute(
                    "POST",
                    "/api/v1/contas",
                    VALID_UUID,
                    dto,
                    "Conta",
                    () -> created,
                    ContaResponseDTO::id,
                    id -> Optional.empty()
            );

            final List<TransactionSynchronization> syncs = TransactionSynchronizationManager.getSynchronizations();
            assertThat(syncs).hasSize(1);
            verify(jdbcTemplate, times(2)).update(anyString(), any(MapSqlParameterSource.class));

            syncs.get(0).afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK);

            final ArgumentCaptor<String> sqlCaptor = ArgumentCaptor.forClass(String.class);
            final ArgumentCaptor<MapSqlParameterSource> paramsCaptor = ArgumentCaptor.forClass(MapSqlParameterSource.class);
            verify(jdbcTemplate, times(3)).update(sqlCaptor.capture(), paramsCaptor.capture());
            assertThat(sqlCaptor.getAllValues().get(2))
                    .contains("DELETE FROM idempotency_keys")
                    .contains("WHERE id = :claimId");
            assertThat(paramsCaptor.getAllValues().get(2).getValue("claimId")).isEqualTo(555L);
        } finally {
            TransactionSynchronizationManager.clear();
        }

        // Guarda released evita DELETE duplicado quando catch já liberou o claim antes do afterCompletion
        org.mockito.Mockito.reset(jdbcTemplate);
        when(jdbcTemplate.queryForList(anyString(), any(MapSqlParameterSource.class), eq(Long.class)))
                .thenReturn(List.of(557L));
        when(jdbcTemplate.update(anyString(), any(MapSqlParameterSource.class)))
                .thenReturn(0, 1);

        try {
            TransactionSynchronizationManager.clear();
            TransactionSynchronizationManager.initSynchronization();
            TransactionSynchronizationManager.setActualTransactionActive(true);
            assertThatThrownBy(() -> service.execute(
                    "POST",
                    "/api/v1/contas",
                    VALID_UUID,
                    dto,
                    "Conta",
                    () -> {
                        throw new IllegalStateException("Falha no criador");
                    },
                    ContaResponseDTO::id,
                    id -> Optional.empty()
            )).isInstanceOf(IllegalStateException.class);

            verify(jdbcTemplate, times(2)).update(anyString(), any(MapSqlParameterSource.class));
            TransactionSynchronizationManager.getSynchronizations().get(0)
                    .afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK);
            verify(jdbcTemplate, times(2)).update(anyString(), any(MapSqlParameterSource.class));
        } finally {
            TransactionSynchronizationManager.clear();
        }

        // Quando release no catch falha (released permanece false), afterCompletion ainda tenta liberar uma vez
        org.mockito.Mockito.reset(jdbcTemplate);
        when(jdbcTemplate.queryForList(anyString(), any(MapSqlParameterSource.class), eq(Long.class)))
                .thenReturn(List.of(558L));
        when(jdbcTemplate.update(anyString(), any(MapSqlParameterSource.class)))
                .thenReturn(0)
                .thenThrow(new DataAccessResourceFailureException("falha-transitoria-catch"))
                .thenReturn(1);

        try {
            TransactionSynchronizationManager.clear();
            TransactionSynchronizationManager.initSynchronization();
            TransactionSynchronizationManager.setActualTransactionActive(true);
            assertThatThrownBy(() -> service.execute(
                    "POST",
                    "/api/v1/contas",
                    VALID_UUID,
                    dto,
                    "Conta",
                    () -> {
                        throw new IllegalStateException("Falha antes do catch");
                    },
                    ContaResponseDTO::id,
                    id -> Optional.empty()
            )).isInstanceOf(IllegalStateException.class);

            TransactionSynchronizationManager.getSynchronizations().get(0)
                    .afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK);
            verify(jdbcTemplate, times(3)).update(anyString(), any(MapSqlParameterSource.class));
        } finally {
            TransactionSynchronizationManager.clear();
        }

        // Commit confirmado nao dispara release
        org.mockito.Mockito.reset(jdbcTemplate);
        when(jdbcTemplate.queryForList(anyString(), any(MapSqlParameterSource.class), eq(Long.class)))
                .thenReturn(List.of(556L));
        when(jdbcTemplate.update(anyString(), any(MapSqlParameterSource.class)))
                .thenReturn(0, 1);

        try {
            TransactionSynchronizationManager.clear();
            TransactionSynchronizationManager.initSynchronization();
            TransactionSynchronizationManager.setActualTransactionActive(true);
            service.execute(
                    "POST",
                    "/api/v1/contas",
                    VALID_UUID,
                    dto,
                    "Conta",
                    () -> created,
                    ContaResponseDTO::id,
                    id -> Optional.empty()
            );
            TransactionSynchronizationManager.getSynchronizations().get(0)
                    .afterCompletion(TransactionSynchronization.STATUS_COMMITTED);
            verify(jdbcTemplate, times(2)).update(anyString(), any(MapSqlParameterSource.class));
        } finally {
            TransactionSynchronizationManager.clear();
        }
    }

    @Test
    void deveNormalizarMetodoComLocaleRootEValidarArgumentosObrigatorios() {
        final ContaRequestDTO dto = new ContaRequestDTO("Nubank", "Obs");
        final ContaResponseDTO expected = new ContaResponseDTO(10L, "Nubank", "Obs");
        when(jdbcTemplate.update(anyString(), any(MapSqlParameterSource.class)))
                .thenReturn(0, 1);
        when(jdbcTemplate.queryForList(anyString(), any(MapSqlParameterSource.class), eq(Long.class)))
                .thenReturn(List.of(100L));

        final Locale previousDisplayLocale = Locale.getDefault(Locale.Category.DISPLAY);
        final Locale previousFormatLocale = Locale.getDefault(Locale.Category.FORMAT);
        Locale.setDefault(Locale.forLanguageTag("tr-TR"));
        try {
            service.execute(
                    "link",
                    "/api/v1/contas",
                    VALID_UUID,
                    dto,
                    "Conta",
                    () -> expected,
                    ContaResponseDTO::id,
                    id -> Optional.empty()
            );
            final ArgumentCaptor<MapSqlParameterSource> paramsCaptor = ArgumentCaptor.forClass(MapSqlParameterSource.class);
            verify(jdbcTemplate).queryForList(anyString(), paramsCaptor.capture(), eq(Long.class));
            assertThat(paramsCaptor.getValue().getValue("metodo")).isEqualTo("LINK");
        } finally {
            Locale.setDefault(Locale.Category.DISPLAY, previousDisplayLocale);
            Locale.setDefault(Locale.Category.FORMAT, previousFormatLocale);
        }

        // Método null ou em branco assume POST por padrão
        for (final String metodoFallback : new String[] { null, "   " }) {
            org.mockito.Mockito.reset(jdbcTemplate);
            when(jdbcTemplate.update(anyString(), any(MapSqlParameterSource.class)))
                    .thenReturn(0, 1);
            when(jdbcTemplate.queryForList(anyString(), any(MapSqlParameterSource.class), eq(Long.class)))
                    .thenReturn(List.of(101L));

            service.execute(
                    metodoFallback, "/api/v1/contas", VALID_UUID, dto, "Conta",
                    () -> expected, ContaResponseDTO::id, id -> Optional.empty());
            final ArgumentCaptor<MapSqlParameterSource> fallbackCaptor = ArgumentCaptor.forClass(MapSqlParameterSource.class);
            verify(jdbcTemplate).queryForList(anyString(), fallbackCaptor.capture(), eq(Long.class));
            assertThat(fallbackCaptor.getValue().getValue("metodo")).isEqualTo("POST");
        }

        org.mockito.Mockito.reset(jdbcTemplate);
        assertThatThrownBy(() -> service.execute(
                "POST", " ", VALID_UUID, dto, "Conta", () -> expected, ContaResponseDTO::id, id -> Optional.empty()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.execute(
                "POST", null, VALID_UUID, dto, "Conta", () -> expected, ContaResponseDTO::id, id -> Optional.empty()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.execute(
                "POST", "/api/v1/contas", VALID_UUID, dto, null, () -> expected, ContaResponseDTO::id, id -> Optional.empty()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.execute(
                "POST", "/api/v1/contas", VALID_UUID, dto, "   ", () -> expected, ContaResponseDTO::id, id -> Optional.empty()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.execute(
                "POST", "/api/v1/contas", VALID_UUID, dto, "Conta", null, ContaResponseDTO::id, id -> Optional.empty()))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> service.execute(
                "POST", "/api/v1/contas", VALID_UUID, dto, "Conta", () -> expected, null, id -> Optional.empty()))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> service.execute(
                "POST", "/api/v1/contas", VALID_UUID, dto, "Conta", () -> expected, ContaResponseDTO::id, null))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> service.execute(
                "POST", "/api/v1/contas", VALID_UUID, null, "Conta", () -> expected, ContaResponseDTO::id, id -> Optional.empty()))
                .isInstanceOf(NullPointerException.class);
        TenantContext.setTenantId("   ");
        assertThatThrownBy(() -> service.execute(
                "POST", "/api/v1/contas", VALID_UUID, dto, "Conta", () -> expected, ContaResponseDTO::id, id -> Optional.empty()))
                .isInstanceOf(IllegalStateException.class);
        verifyNoInteractions(jdbcTemplate);
    }

    @Test
    @SuppressWarnings("unchecked")
    void deveLimparChavesExpiradasELogarApenasQuantidade() {
        when(jdbcTemplate.update(anyString(), any(Map.class))).thenReturn(7);

        final int removed = service.limparExpirados();

        assertThat(removed).isEqualTo(7);
        final ArgumentCaptor<String> sqlCaptor = ArgumentCaptor.forClass(String.class);
        final ArgumentCaptor<Map<String, Object>> paramsCaptor = ArgumentCaptor.forClass(Map.class);
        verify(jdbcTemplate).update(sqlCaptor.capture(), paramsCaptor.capture());
        assertThat(sqlCaptor.getValue())
                .contains("DELETE FROM idempotency_keys")
                .contains("LIMIT :batchSize");
        assertThat(paramsCaptor.getValue())
                .containsEntry("agora", OffsetDateTime.ofInstant(NOW, ZoneOffset.UTC))
                .containsEntry("batchSize", IdempotencyService.DEFAULT_CLEANUP_BATCH_SIZE);

        final List<ILoggingEvent> infos = appender.list.stream()
                .filter(e -> e.getLevel() == Level.INFO)
                .toList();
        assertThat(infos).hasSize(1);
        assertThat(infos.get(0).getThrowableProxy()).isNull();
        assertThat(infos.get(0).getFormattedMessage())
                .contains("removidos=7")
                .doesNotContain("tenant-")
                .doesNotContain(VALID_UUID);
    }

    @Test
    @SuppressWarnings("unchecked")
    void deveLimparChavesExpiradasEmMultiplosLotesAteRestarParcial() {
        when(jdbcTemplate.update(anyString(), any(Map.class))).thenReturn(2, 2, 1);

        final int removed = service.limparExpirados(2);

        assertThat(removed).isEqualTo(5);
        verify(jdbcTemplate, times(3)).update(anyString(), any(Map.class));
        assertThatThrownBy(() -> service.limparExpirados(0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("batchSize");
    }

    @Test
    void devePropagarExcecaoOriginalELogarWarnSanitizadoSeCleanupFalhar() {
        final ContaRequestDTO dto = new ContaRequestDTO("Nubank", "Obs");
        when(jdbcTemplate.queryForList(anyString(), any(MapSqlParameterSource.class), eq(Long.class)))
                .thenReturn(List.of(300L));
        when(jdbcTemplate.update(anyString(), any(MapSqlParameterSource.class)))
                .thenReturn(0)
                .thenThrow(new DataAccessResourceFailureException("secret-db-detail"));

        assertThatThrownBy(() -> service.execute(
                "POST",
                "/api/v1/contas",
                VALID_UUID,
                dto,
                "Conta",
                () -> {
                    throw new AccessDeniedException("Conta pertence a outro usuario");
                },
                ContaResponseDTO::id,
                id -> Optional.empty()
        )).isInstanceOf(AccessDeniedException.class)
                .hasMessage("Conta pertence a outro usuario");

        final List<ILoggingEvent> warns = appender.list.stream()
                .filter(e -> e.getLevel() == Level.WARN)
                .toList();
        assertThat(warns).hasSize(1);
        assertThat(warns.get(0).getThrowableProxy()).isNull();
        assertThat(warns.get(0).getFormattedMessage())
                .contains("DataAccessResourceFailureException")
                .contains("/api/v1/contas");
        assertNoSecretInAllLogs("secret-db-detail", VALID_UUID, VALID_UUID.toUpperCase(Locale.ROOT));
    }

    @Test
    @SuppressWarnings("unchecked")
    void deveRetentarQuandoColisaoEncontrarLinhaLiberadaOuExpiradaEmClaimOrInspect() {
        final ContaRequestDTO dto = new ContaRequestDTO("Nubank", "Obs");
        final ContaResponseDTO expected = new ContaResponseDTO(15L, "Nubank", "Obs");
        final String hash = keySupport.hashRequest(dto);

        // Caso 1: existingRows.isEmpty() na tentativa 0, sucesso na tentativa 1
        when(jdbcTemplate.update(anyString(), any(MapSqlParameterSource.class)))
                .thenReturn(0, 0, 1);
        when(jdbcTemplate.queryForList(anyString(), any(MapSqlParameterSource.class), eq(Long.class)))
                .thenReturn(List.of(), List.of(200L));
        when(jdbcTemplate.query(anyString(), any(MapSqlParameterSource.class), any(RowMapper.class)))
                .thenReturn(List.of());

        final ContaResponseDTO actual1 = service.execute(
                "POST", "/api/v1/contas", VALID_UUID, dto, "Conta",
                () -> expected, ContaResponseDTO::id, id -> Optional.empty());
        assertThat(actual1).isEqualTo(expected);

        // Caso 2: linha retornada após colisão já está expirada na tentativa 0, sucesso na tentativa 1
        org.mockito.Mockito.reset(jdbcTemplate);
        when(jdbcTemplate.update(anyString(), any(MapSqlParameterSource.class)))
                .thenReturn(0, 0, 1);
        when(jdbcTemplate.queryForList(anyString(), any(MapSqlParameterSource.class), eq(Long.class)))
                .thenReturn(List.of(), List.of(201L));
        when(jdbcTemplate.query(anyString(), any(MapSqlParameterSource.class), any(RowMapper.class)))
                .thenReturn(List.of(new IdempotencyService.StoredKeyRecord(
                        hash,
                        IdempotencyService.STATUS_IN_PROGRESS,
                        null,
                        null,
                        OffsetDateTime.ofInstant(NOW, ZoneOffset.UTC)
                )));

        final ContaResponseDTO actual2 = service.execute(
                "POST", "/api/v1/contas", VALID_UUID, dto, "Conta",
                () -> expected, ContaResponseDTO::id, id -> Optional.empty());
        assertThat(actual2).isEqualTo(expected);
    }

    @Test
    @SuppressWarnings("unchecked")
    void deveFalharSeRecursoTipoArmazenadoDivergirNoReplay() {
        final ContaRequestDTO dto = new ContaRequestDTO("Nubank", "Obs");
        final String hash = keySupport.hashRequest(dto);

        when(jdbcTemplate.update(anyString(), any(MapSqlParameterSource.class)))
                .thenReturn(0);
        when(jdbcTemplate.queryForList(anyString(), any(MapSqlParameterSource.class), eq(Long.class)))
                .thenReturn(List.of());
        when(jdbcTemplate.query(anyString(), any(MapSqlParameterSource.class), any(RowMapper.class)))
                .thenReturn(List.of(new IdempotencyService.StoredKeyRecord(
                        hash,
                        "CONCLUIDO",
                        "Categoria",
                        42L,
                        OffsetDateTime.ofInstant(NOW.plusSeconds(3600), ZoneOffset.UTC)
                )));

        assertThatThrownBy(() -> service.execute(
                "POST",
                "/api/v1/contas",
                VALID_UUID,
                dto,
                "Conta",
                () -> new ContaResponseDTO(99L, "Nubank", "Obs"),
                ContaResponseDTO::id,
                id -> Optional.empty()
        )).isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Tipo de recurso divergente");
    }

    @Test
    void deveLiberarClaimQuandoCriadorOuExtratorDeIdRetornarNulo() {
        final ContaRequestDTO dto = new ContaRequestDTO("Nubank", "Obs");

        when(jdbcTemplate.queryForList(anyString(), any(MapSqlParameterSource.class), eq(Long.class)))
                .thenReturn(List.of(301L));
        when(jdbcTemplate.update(anyString(), any(MapSqlParameterSource.class)))
                .thenReturn(0, 1);

        assertThatThrownBy(() -> service.execute(
                "POST", "/api/v1/contas", VALID_UUID, dto, "Conta",
                () -> null, ContaResponseDTO::id, id -> Optional.empty()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("resultado nulo");
        verify(jdbcTemplate, times(2)).update(anyString(), any(MapSqlParameterSource.class));

        org.mockito.Mockito.reset(jdbcTemplate);
        when(jdbcTemplate.queryForList(anyString(), any(MapSqlParameterSource.class), eq(Long.class)))
                .thenReturn(List.of(302L));
        when(jdbcTemplate.update(anyString(), any(MapSqlParameterSource.class)))
                .thenReturn(0, 1);

        assertThatThrownBy(() -> service.execute(
                "POST", "/api/v1/contas", VALID_UUID, dto, "Conta",
                () -> new ContaResponseDTO(1L, "Nubank", "Obs"),
                created -> null,
                id -> Optional.empty()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("ID do recurso criado não pode ser nulo");
        verify(jdbcTemplate, times(2)).update(anyString(), any(MapSqlParameterSource.class));
    }

    @Test
    @SuppressWarnings("unchecked")
    void deveRejeitarClaimNuloERetornar409AoEsgotarTentativasDeClaim() {
        final ContaRequestDTO dto = new ContaRequestDTO("Nubank", "Obs");

        // RETURNING id retornando elemento nulo
        when(jdbcTemplate.update(anyString(), any(MapSqlParameterSource.class))).thenReturn(0);
        when(jdbcTemplate.queryForList(anyString(), any(MapSqlParameterSource.class), eq(Long.class)))
                .thenReturn(Collections.singletonList(null));

        assertThatThrownBy(() -> service.execute(
                "POST", "/api/v1/contas", VALID_UUID, dto, "Conta",
                () -> new ContaResponseDTO(1L, "Nubank", "Obs"),
                ContaResponseDTO::id, id -> Optional.empty()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("ID do claim de idempotência não pode ser nulo");

        // 3 tentativas sem claim nem linha persistida -> 409 Conflict
        org.mockito.Mockito.reset(jdbcTemplate);
        when(jdbcTemplate.update(anyString(), any(MapSqlParameterSource.class))).thenReturn(0);
        when(jdbcTemplate.queryForList(anyString(), any(MapSqlParameterSource.class), eq(Long.class)))
                .thenReturn(List.of());
        when(jdbcTemplate.query(anyString(), any(MapSqlParameterSource.class), any(RowMapper.class)))
                .thenReturn(List.of());

        assertThatThrownBy(() -> service.execute(
                "POST", "/api/v1/contas", VALID_UUID, dto, "Conta",
                () -> new ContaResponseDTO(1L, "Nubank", "Obs"),
                ContaResponseDTO::id, id -> Optional.empty()))
                .isInstanceOf(IdempotencyConflictException.class);
        verify(jdbcTemplate, times(3)).queryForList(anyString(), any(MapSqlParameterSource.class), eq(Long.class));

        // requiresNewTransactionTemplate retornando null
        final TransactionOperations nullReturningTx = new TransactionOperations() {
            @Override
            public <T> T execute(final TransactionCallback<T> action) {
                return null;
            }
        };
        final IdempotencyService serviceComTxNula = new IdempotencyService(
                jdbcTemplate, keySupport, properties, nullReturningTx, nullReturningTx, fixedClock);
        assertThatThrownBy(() -> serviceComTxNula.execute(
                "POST", "/api/v1/contas", VALID_UUID, dto, "Conta",
                () -> new ContaResponseDTO(1L, "Nubank", "Obs"),
                ContaResponseDTO::id, id -> Optional.empty()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Falha ao resolver claim de idempotência");
    }

    @Test
    @SuppressWarnings("unchecked")
    void deveFalharQuandoStatusOuRecursoIdArmazenadoForemInvalidosNoReplay() {
        final ContaRequestDTO dto = new ContaRequestDTO("Nubank", "Obs");
        final String hash = keySupport.hashRequest(dto);

        when(jdbcTemplate.update(anyString(), any(MapSqlParameterSource.class))).thenReturn(0);
        when(jdbcTemplate.queryForList(anyString(), any(MapSqlParameterSource.class), eq(Long.class)))
                .thenReturn(List.of());
        when(jdbcTemplate.query(anyString(), any(MapSqlParameterSource.class), any(RowMapper.class)))
                .thenReturn(List.of(new IdempotencyService.StoredKeyRecord(
                        hash,
                        "DESCONHECIDO",
                        null,
                        null,
                        OffsetDateTime.ofInstant(NOW.plusSeconds(3600), ZoneOffset.UTC)
                )));

        assertThatThrownBy(() -> service.execute(
                "POST", "/api/v1/contas", VALID_UUID, dto, "Conta",
                () -> new ContaResponseDTO(1L, "Nubank", "Obs"),
                ContaResponseDTO::id, id -> Optional.empty()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Estado de idempotência inválido");

        when(jdbcTemplate.query(anyString(), any(MapSqlParameterSource.class), any(RowMapper.class)))
                .thenReturn(List.of(new IdempotencyService.StoredKeyRecord(
                        hash,
                        "CONCLUIDO",
                        "Conta",
                        null,
                        OffsetDateTime.ofInstant(NOW.plusSeconds(3600), ZoneOffset.UTC)
                )));

        assertThatThrownBy(() -> service.execute(
                "POST", "/api/v1/contas", VALID_UUID, dto, "Conta",
                () -> new ContaResponseDTO(1L, "Nubank", "Obs"),
                ContaResponseDTO::id, id -> Optional.empty()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("sem recurso_id associado");
    }

    private void assertNoSecretInAllLogs(final String... secrets) {
        for (final ILoggingEvent event : appender.list) {
            assertThat(event.getThrowableProxy()).isNull();
            for (final String secret : secrets) {
                assertThat(event.getFormattedMessage()).doesNotContain(secret);
            }
        }
    }
}
