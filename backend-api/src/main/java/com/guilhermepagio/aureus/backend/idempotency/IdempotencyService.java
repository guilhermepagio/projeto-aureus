package com.guilhermepagio.aureus.backend.idempotency;

import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Function;
import java.util.function.LongFunction;
import java.util.function.Supplier;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionOperations;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.guilhermepagio.aureus.backend.exception.IdempotencyConflictException;
import com.guilhermepagio.aureus.backend.exception.IdempotencyPayloadMismatchException;
import com.guilhermepagio.aureus.backend.exception.ResourceNotFoundException;
import com.guilhermepagio.aureus.backend.security.SecurityLogSupport;
import com.guilhermepagio.aureus.backend.security.TenantContext;

import lombok.extern.slf4j.Slf4j;

/**
 * Coordena idempotência persistente por tenant/método/rota/chave com claim REQUIRES_NEW e conclusão atômica.
 */
@Service
@Slf4j
public class IdempotencyService {

    static final String STATUS_IN_PROGRESS = "EM_PROCESSAMENTO";
    static final String STATUS_COMPLETED = "CONCLUIDO";
    static final int DEFAULT_CLEANUP_BATCH_SIZE = 500;
    private static final int MAX_CLAIM_ATTEMPTS = 3;

    private static final RowMapper<StoredKeyRecord> STORED_KEY_ROW_MAPPER = (rs, rowNum) -> new StoredKeyRecord(
            rs.getString("request_hash"),
            rs.getString("status"),
            rs.getString("recurso_tipo"),
            rs.getObject("recurso_id", Long.class),
            rs.getObject("expira_em", OffsetDateTime.class)
    );

    private final NamedParameterJdbcTemplate jdbcTemplate;
    private final IdempotencyKeySupport keySupport;
    private final IdempotencyProperties properties;
    private final TransactionOperations requiredTransactionTemplate;
    private final TransactionOperations requiresNewTransactionTemplate;
    private final Clock clock;

    @Autowired
    public IdempotencyService(
            final NamedParameterJdbcTemplate jdbcTemplate,
            final IdempotencyKeySupport keySupport,
            final IdempotencyProperties properties,
            final PlatformTransactionManager transactionManager) {
        this(
                jdbcTemplate,
                keySupport,
                properties,
                createTemplate(transactionManager, TransactionDefinition.PROPAGATION_REQUIRED),
                createTemplate(transactionManager, TransactionDefinition.PROPAGATION_REQUIRES_NEW),
                Clock.systemUTC()
        );
    }

    IdempotencyService(
            final NamedParameterJdbcTemplate jdbcTemplate,
            final IdempotencyKeySupport keySupport,
            final IdempotencyProperties properties,
            final TransactionOperations requiredTransactionTemplate,
            final TransactionOperations requiresNewTransactionTemplate,
            final Clock clock) {
        this.jdbcTemplate = jdbcTemplate;
        this.keySupport = keySupport;
        this.properties = properties;
        this.requiredTransactionTemplate = requiredTransactionTemplate;
        this.requiresNewTransactionTemplate = requiresNewTransactionTemplate;
        this.clock = clock;
    }

    private static TransactionTemplate createTemplate(
            final PlatformTransactionManager transactionManager,
            final int propagationBehavior) {
        final TransactionTemplate template = new TransactionTemplate(transactionManager);
        template.setPropagationBehavior(propagationBehavior);
        return template;
    }

    public <T> T execute(
            final String method,
            final String route,
            final String rawIdempotencyKey,
            final Object requestPayload,
            final String recursoTipo,
            final Supplier<T> creator,
            final Function<T, Long> idExtractor,
            final LongFunction<Optional<T>> finderById) {
        final String normalizedRoute = requireNonBlank(route, "route");
        final String normalizedRecursoTipo = requireNonBlank(recursoTipo, "recursoTipo");
        Objects.requireNonNull(creator, "creator não pode ser nulo");
        Objects.requireNonNull(idExtractor, "idExtractor não pode ser nulo");
        Objects.requireNonNull(finderById, "finderById não pode ser nulo");

        final String idempotencyKey = keySupport.normalizeKey(rawIdempotencyKey);
        final String tenantId = TenantContext.getTenantId();
        if (tenantId == null || tenantId.isBlank()) {
            throw new IllegalStateException("Contexto de tenant ausente para operação idempotente");
        }

        final String normalizedMethod = (method != null && !method.isBlank())
                ? method.trim().toUpperCase(Locale.ROOT)
                : "POST";
        final String requestHash = keySupport.hashRequest(requestPayload);

        final ClaimOutcome outcome = claimOrInspect(
                tenantId, normalizedMethod, normalizedRoute, idempotencyKey, requestHash);
        if (outcome.state() == ClaimState.PAYLOAD_MISMATCH) {
            throw new IdempotencyPayloadMismatchException(
                    "Idempotency-Key já utilizada para outro conteúdo de requisição.");
        }
        if (outcome.state() == ClaimState.IN_PROGRESS) {
            throw new IdempotencyConflictException(
                    "Já existe uma requisição em processamento para esta Idempotency-Key.");
        }
        if (outcome.state() == ClaimState.COMPLETED) {
            if (!normalizedRecursoTipo.equals(outcome.recursoTipo())) {
                throw new IllegalStateException("Tipo de recurso divergente para registro de idempotência concluído");
            }
            return resolveReplay(
                    normalizedMethod, normalizedRoute, normalizedRecursoTipo, outcome.recursoId(), finderById);
        }

        final Long claimId = outcome.claimId();
        if (claimId == null) {
            throw new IllegalStateException("Registro de idempotência reivindicado sem ID associado");
        }

        final AtomicBoolean released = new AtomicBoolean(false);
        try {
            return requiredTransactionTemplate.execute(status -> {
                if (TransactionSynchronizationManager.isActualTransactionActive()
                        && TransactionSynchronizationManager.isSynchronizationActive()) {
                    TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                        @Override
                        public void afterCompletion(final int completionStatus) {
                            if (completionStatus != TransactionSynchronization.STATUS_COMMITTED
                                    && !released.get()
                                    && releaseInProgressSafely(claimId, normalizedMethod, normalizedRoute)) {
                                released.set(true);
                            }
                        }
                    });
                }
                final T created = creator.get();
                if (created == null) {
                    throw new IllegalStateException("Operação de criação retornou resultado nulo");
                }
                final Long recursoId = idExtractor.apply(created);
                if (recursoId == null) {
                    throw new IllegalStateException("ID do recurso criado não pode ser nulo");
                }
                final Instant completedExpiraEm = Instant.now(clock).plus(properties.ttl());
                final int updated = markCompleted(claimId, normalizedRecursoTipo, recursoId, completedExpiraEm);
                if (updated != 1) {
                    throw new IdempotencyConflictException(
                            "Conflito ao concluir processamento para esta Idempotency-Key.");
                }
                return created;
            });
        } catch (final Throwable ex) {
            if (!released.get() && releaseInProgressSafely(claimId, normalizedMethod, normalizedRoute)) {
                released.set(true);
            }
            throw ex;
        }
    }

    private static String requireNonBlank(final String value, final String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " não pode ser nulo ou vazio");
        }
        return value;
    }

    public int limparExpirados() {
        return limparExpirados(DEFAULT_CLEANUP_BATCH_SIZE);
    }

    /**
     * Remove chaves expiradas em lotes limitados para evitar bloqueios longos na tabela.
     */
    public int limparExpirados(final int batchSize) {
        if (batchSize <= 0) {
            throw new IllegalArgumentException("batchSize deve ser maior que zero");
        }
        final OffsetDateTime agora = OffsetDateTime.ofInstant(Instant.now(clock), ZoneOffset.UTC);
        int totalRemovidos = 0;
        int removidosNoLote;
        do {
            removidosNoLote = jdbcTemplate.update("""
                    DELETE FROM idempotency_keys
                    WHERE id IN (
                        SELECT id
                        FROM idempotency_keys
                        WHERE expira_em <= :agora
                        ORDER BY expira_em
                        LIMIT :batchSize
                    )
                    """,
                    Map.of("agora", agora, "batchSize", batchSize));
            totalRemovidos += removidosNoLote;
        } while (removidosNoLote == batchSize);
        log.info("Limpeza de chaves de idempotência expiradas concluída: removidos={}", totalRemovidos);
        return totalRemovidos;
    }

    private <T> T resolveReplay(
            final String method,
            final String route,
            final String recursoTipo,
            final Long recursoId,
            final LongFunction<Optional<T>> finderById) {
        if (recursoId == null) {
            throw new IllegalStateException("Registro de idempotência concluído sem recurso_id associado");
        }
        final Optional<T> existing = finderById.apply(recursoId);
        if (existing.isPresent()) {
            log.info(
                    "Requisição idempotente atendida por replay: method={} uri={} entidade={} recursoId={} resultado=replay",
                    method, route, recursoTipo, recursoId);
            return existing.get();
        }
        log.info(
                "Requisição idempotente atendida por replay após exclusão: method={} uri={} entidade={} recursoId={} resultado=recurso_nao_encontrado",
                method, route, recursoTipo, recursoId);
        throw new ResourceNotFoundException(recursoTipo + " não encontrado(a): " + recursoId);
    }

    private ClaimOutcome claimOrInspect(
            final String usuarioId,
            final String metodo,
            final String rota,
            final String idempotencyKey,
            final String requestHash) {
        final ClaimOutcome outcome = requiresNewTransactionTemplate.execute(status -> {
            for (int attempt = 0; attempt < MAX_CLAIM_ATTEMPTS; attempt++) {
                final Instant now = Instant.now(clock);
                final Instant expiraEm = now.plus(properties.inProgressLease());

                final MapSqlParameterSource params = baseParams(usuarioId, metodo, rota, idempotencyKey)
                        .addValue("requestHash", requestHash)
                        .addValue("status", STATUS_IN_PROGRESS)
                        .addValue("criadoEm", OffsetDateTime.ofInstant(now, ZoneOffset.UTC))
                        .addValue("expiraEm", OffsetDateTime.ofInstant(expiraEm, ZoneOffset.UTC));

                jdbcTemplate.update("""
                        DELETE FROM idempotency_keys
                        WHERE usuario_id = :usuarioId
                          AND metodo = :metodo
                          AND rota = :rota
                          AND idempotency_key = :idempotencyKey
                          AND expira_em <= :criadoEm
                        """, params);

                final List<Long> claimedIds = jdbcTemplate.queryForList("""
                        INSERT INTO idempotency_keys (
                            usuario_id, metodo, rota, idempotency_key,
                            request_hash, status, criado_em, expira_em
                        ) VALUES (
                            :usuarioId, :metodo, :rota, :idempotencyKey,
                            :requestHash, :status, :criadoEm, :expiraEm
                        )
                        ON CONFLICT (usuario_id, metodo, rota, idempotency_key) DO NOTHING
                        RETURNING id
                        """, params, Long.class);

                if (claimedIds != null && !claimedIds.isEmpty()) {
                    final Long claimId = claimedIds.get(0);
                    if (claimId == null) {
                        throw new IllegalStateException("ID do claim de idempotência não pode ser nulo");
                    }
                    return ClaimOutcome.claimed(claimId);
                }

                final List<StoredKeyRecord> existingRows = jdbcTemplate.query("""
                        SELECT request_hash, status, recurso_tipo, recurso_id, expira_em
                        FROM idempotency_keys
                        WHERE usuario_id = :usuarioId
                          AND metodo = :metodo
                          AND rota = :rota
                          AND idempotency_key = :idempotencyKey
                        """, params, STORED_KEY_ROW_MAPPER);

                if (existingRows.isEmpty()) {
                    continue;
                }

                final StoredKeyRecord existing = existingRows.get(0);
                if (existing.expiraEm() != null && !existing.expiraEm().toInstant().isAfter(now)) {
                    continue;
                }
                if (!requestHash.equals(existing.requestHash())) {
                    return ClaimOutcome.payloadMismatch();
                }
                if (STATUS_IN_PROGRESS.equals(existing.status())) {
                    return ClaimOutcome.inProgress();
                }
                if (STATUS_COMPLETED.equals(existing.status())) {
                    return ClaimOutcome.completed(existing.recursoId(), existing.recursoTipo());
                }
                throw new IllegalStateException("Estado de idempotência inválido: " + existing.status());
            }
            return ClaimOutcome.inProgress();
        });
        if (outcome == null) {
            throw new IllegalStateException("Falha ao resolver claim de idempotência");
        }
        return outcome;
    }

    private int markCompleted(
            final Long claimId,
            final String recursoTipo,
            final Long recursoId,
            final Instant expiraEm) {
        final MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("claimId", claimId)
                .addValue("statusConcluido", STATUS_COMPLETED)
                .addValue("statusEmProcessamento", STATUS_IN_PROGRESS)
                .addValue("recursoTipo", recursoTipo)
                .addValue("recursoId", recursoId)
                .addValue("expiraEm", OffsetDateTime.ofInstant(expiraEm, ZoneOffset.UTC));
        return jdbcTemplate.update("""
                UPDATE idempotency_keys
                SET status = :statusConcluido,
                    recurso_tipo = :recursoTipo,
                    recurso_id = :recursoId,
                    expira_em = :expiraEm
                WHERE id = :claimId
                  AND status = :statusEmProcessamento
                """, params);
    }

    private boolean releaseInProgressSafely(
            final Long claimId,
            final String metodo,
            final String rota) {
        try {
            requiresNewTransactionTemplate.executeWithoutResult(status -> {
                final MapSqlParameterSource params = new MapSqlParameterSource()
                        .addValue("claimId", claimId)
                        .addValue("statusEmProcessamento", STATUS_IN_PROGRESS);
                jdbcTemplate.update("""
                        DELETE FROM idempotency_keys
                        WHERE id = :claimId
                          AND status = :statusEmProcessamento
                        """, params);
            });
            return true;
        } catch (final RuntimeException cleanupEx) {
            log.warn("Falha ao liberar registro de idempotência em processamento: method={} uri={} excecao={}",
                    metodo, rota, SecurityLogSupport.resolveExceptionType(cleanupEx));
            return false;
        }
    }

    private MapSqlParameterSource baseParams(
            final String usuarioId,
            final String metodo,
            final String rota,
            final String idempotencyKey) {
        return new MapSqlParameterSource()
                .addValue("usuarioId", usuarioId)
                .addValue("metodo", metodo)
                .addValue("rota", rota)
                .addValue("idempotencyKey", idempotencyKey);
    }

    record StoredKeyRecord(
            String requestHash,
            String status,
            String recursoTipo,
            Long recursoId,
            OffsetDateTime expiraEm) {
    }

    private enum ClaimState {
        CLAIMED,
        COMPLETED,
        IN_PROGRESS,
        PAYLOAD_MISMATCH
    }

    private record ClaimOutcome(ClaimState state, Long claimId, Long recursoId, String recursoTipo) {
        static ClaimOutcome claimed(final Long claimId) {
            return new ClaimOutcome(ClaimState.CLAIMED, claimId, null, null);
        }

        static ClaimOutcome completed(final Long recursoId, final String recursoTipo) {
            return new ClaimOutcome(ClaimState.COMPLETED, null, recursoId, recursoTipo);
        }

        static ClaimOutcome inProgress() {
            return new ClaimOutcome(ClaimState.IN_PROGRESS, null, null, null);
        }

        static ClaimOutcome payloadMismatch() {
            return new ClaimOutcome(ClaimState.PAYLOAD_MISMATCH, null, null, null);
        }
    }
}
