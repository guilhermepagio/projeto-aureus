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
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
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
    private IdempotencyService service;
    private Logger logger;
    private ListAppender<ILoggingEvent> appender;

    @BeforeEach
    void setUp() {
        jdbcTemplate = mock(NamedParameterJdbcTemplate.class);
        keySupport = new IdempotencyKeySupport();
        properties = new IdempotencyProperties(Duration.ofHours(24), Duration.ofHours(24));
        fixedClock = Clock.fixed(NOW, ZoneOffset.UTC);

        final TransactionOperations immediateTx = new TransactionOperations() {
            @Override
            public <T> T execute(final TransactionCallback<T> action) {
                return action.doInTransaction(mock(TransactionStatus.class));
            }
        };

        service = new IdempotencyService(
                jdbcTemplate,
                keySupport,
                properties,
                immediateTx,
                immediateTx,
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
        final ArgumentCaptor<String> sqlCaptor = ArgumentCaptor.forClass(String.class);
        final ArgumentCaptor<MapSqlParameterSource> paramsCaptor = ArgumentCaptor.forClass(MapSqlParameterSource.class);
        verify(jdbcTemplate, times(2)).update(sqlCaptor.capture(), paramsCaptor.capture());
        assertThat(sqlCaptor.getAllValues().get(1)).contains("WHERE id = :claimId");
        assertThat(paramsCaptor.getAllValues().get(1).getValue("claimId")).isEqualTo(100L);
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

        final ArgumentCaptor<String> sqlCaptor = ArgumentCaptor.forClass(String.class);
        final ArgumentCaptor<MapSqlParameterSource> paramsCaptor = ArgumentCaptor.forClass(MapSqlParameterSource.class);
        verify(jdbcTemplate, times(2)).update(sqlCaptor.capture(), paramsCaptor.capture());
        assertThat(sqlCaptor.getAllValues().get(1)).contains("DELETE FROM idempotency_keys").contains("WHERE id = :claimId");
        assertThat(paramsCaptor.getAllValues().get(1).getValue("claimId")).isEqualTo(100L);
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

        final List<ILoggingEvent> infos = appender.list.stream()
                .filter(e -> e.getLevel() == Level.INFO)
                .toList();
        assertThat(infos).hasSize(1);
        assertThat(infos.get(0).getFormattedMessage())
                .contains("replay")
                .contains("Conta")
                .contains("42")
                .doesNotContain("CRIAR")
                .doesNotContain(VALID_UUID);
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
        assertThat(infos.get(0).getFormattedMessage())
                .contains("replay")
                .doesNotContain("CRIAR")
                .doesNotContain(VALID_UUID);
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
        )).isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Falha ao concluir registro de idempotência");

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

        TransactionSynchronizationManager.initSynchronization();
        TransactionSynchronizationManager.setActualTransactionActive(true);
        try {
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

        // Commit confirmado nao dispara release
        org.mockito.Mockito.reset(jdbcTemplate);
        when(jdbcTemplate.queryForList(anyString(), any(MapSqlParameterSource.class), eq(Long.class)))
                .thenReturn(List.of(556L));
        when(jdbcTemplate.update(anyString(), any(MapSqlParameterSource.class)))
                .thenReturn(0, 1);

        TransactionSynchronizationManager.initSynchronization();
        TransactionSynchronizationManager.setActualTransactionActive(true);
        try {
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

        final Locale previousLocale = Locale.getDefault();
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
            Locale.setDefault(previousLocale);
        }

        org.mockito.Mockito.reset(jdbcTemplate);
        assertThatThrownBy(() -> service.execute(
                "POST", " ", VALID_UUID, dto, "Conta", () -> expected, ContaResponseDTO::id, id -> Optional.empty()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.execute(
                "POST", "/api/v1/contas", VALID_UUID, dto, null, () -> expected, ContaResponseDTO::id, id -> Optional.empty()))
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
        verifyNoInteractions(jdbcTemplate);
    }

    @Test
    void deveLimparChavesExpiradasELogarApenasQuantidade() {
        when(jdbcTemplate.update(anyString(), any(Map.class))).thenReturn(7);

        final int removed = service.limparExpirados();

        assertThat(removed).isEqualTo(7);
        final List<ILoggingEvent> infos = appender.list.stream()
                .filter(e -> e.getLevel() == Level.INFO)
                .toList();
        assertThat(infos).hasSize(1);
        assertThat(infos.get(0).getFormattedMessage())
                .contains("removidos=7")
                .doesNotContain("tenant-")
                .doesNotContain(VALID_UUID);
    }
}
