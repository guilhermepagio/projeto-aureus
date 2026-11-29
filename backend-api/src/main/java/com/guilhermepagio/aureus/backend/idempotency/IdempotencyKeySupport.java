package com.guilhermepagio.aureus.backend.idempotency;

import java.math.BigDecimal;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

import org.springframework.stereotype.Component;

import com.guilhermepagio.aureus.backend.exception.InvalidIdempotencyKeyException;

import tools.jackson.core.JsonGenerator;
import tools.jackson.core.StreamWriteFeature;
import tools.jackson.databind.MapperFeature;
import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.SerializationFeature;
import tools.jackson.databind.cfg.DateTimeFeature;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.module.SimpleModule;
import tools.jackson.databind.ser.std.StdSerializer;

/**
 * Validação de cabeçalho Idempotency-Key (UUID 8-4-4-4-12) e geração de hash SHA-256 canônico com Jackson 3.
 */
@Component
public class IdempotencyKeySupport {

    public static final String IDEMPOTENCY_KEY_HEADER = "Idempotency-Key";

    private static final Pattern UUID_8_4_4_4_12_PATTERN = Pattern.compile(
            "^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$");

    private static final JsonMapper CANONICAL_MAPPER = buildCanonicalMapper();

    private static JsonMapper buildCanonicalMapper() {
        final SimpleModule bigDecimalModule = new SimpleModule("CanonicalBigDecimalModule");
        bigDecimalModule.addSerializer(BigDecimal.class, new StdSerializer<>(BigDecimal.class) {
            @Override
            public void serialize(
                    final BigDecimal value,
                    final JsonGenerator gen,
                    final SerializationContext ctxt) {
                final BigDecimal normalized = value.compareTo(BigDecimal.ZERO) == 0
                        ? BigDecimal.ZERO
                        : value.stripTrailingZeros();
                gen.writeNumber(normalized);
            }
        });

        return JsonMapper.builder()
                .enable(MapperFeature.SORT_PROPERTIES_ALPHABETICALLY)
                .enable(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS)
                .enable(StreamWriteFeature.WRITE_BIGDECIMAL_AS_PLAIN)
                .disable(DateTimeFeature.WRITE_DATES_AS_TIMESTAMPS)
                .addModule(bigDecimalModule)
                .build();
    }

    /**
     * Valida o formato estrito UUID 8-4-4-4-12 e normaliza para minúsculas sem expor o valor bruto em erros.
     */
    public static String validateAndNormalize(final String rawKey) {
        if (rawKey == null || rawKey.isBlank()) {
            throw new InvalidIdempotencyKeyException(
                    "O cabeçalho 'Idempotency-Key' é obrigatório e não pode estar em branco.");
        }
        if (containsControlCharacter(rawKey)) {
            throw new InvalidIdempotencyKeyException(
                    "O cabeçalho 'Idempotency-Key' deve estar no formato UUID válido.");
        }
        final String trimmed = rawKey.trim();
        if (!UUID_8_4_4_4_12_PATTERN.matcher(trimmed).matches()) {
            throw new InvalidIdempotencyKeyException(
                    "O cabeçalho 'Idempotency-Key' deve estar no formato UUID válido.");
        }
        return trimmed.toLowerCase(Locale.ROOT);
    }

    private static boolean containsControlCharacter(final String value) {
        for (int i = 0; i < value.length(); i++) {
            if (Character.isISOControl(value.charAt(i))) {
                return true;
            }
        }
        return false;
    }

    public String normalizeKey(final String rawKey) {
        return validateAndNormalize(rawKey);
    }

    public String hashRequest(final Object payload) {
        Objects.requireNonNull(payload, "payload não pode ser nulo");
        final byte[] canonicalJson = CANONICAL_MAPPER.writeValueAsBytes(payload);
        try {
            final MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(canonicalJson));
        } catch (final NoSuchAlgorithmException ex) {
            throw new IllegalStateException("Algoritmo SHA-256 indisponível na JVM", ex);
        }
    }
}
