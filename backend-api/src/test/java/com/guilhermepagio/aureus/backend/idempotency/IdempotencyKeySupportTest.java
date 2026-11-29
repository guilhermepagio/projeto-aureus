package com.guilhermepagio.aureus.backend.idempotency;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.guilhermepagio.aureus.backend.domain.dto.ContaRequestDTO;
import com.guilhermepagio.aureus.backend.domain.dto.DespesaFixaRequestDTO;
import com.guilhermepagio.aureus.backend.domain.dto.DespesaVariavelRequestDTO;
import com.guilhermepagio.aureus.backend.domain.dto.IdReferenceDTO;
import com.guilhermepagio.aureus.backend.exception.InvalidIdempotencyKeyException;

class IdempotencyKeySupportTest {

    private final IdempotencyKeySupport support = new IdempotencyKeySupport();

    @Test
    void deveValidarENormalizarUuidValidoParaMinusculas() {
        final String lower = "550e8400-e29b-41d4-a716-446655440000";
        final String upper = "550E8400-E29B-41D4-A716-446655440000";
        final String withSpaces = "  550E8400-e29b-41d4-a716-446655440000  ";

        assertThat(support.normalizeKey(lower)).isEqualTo(lower);
        assertThat(support.normalizeKey(upper)).isEqualTo(lower);
        assertThat(support.normalizeKey(withSpaces)).isEqualTo(lower);
    }

    @Test
    void deveRejeitarIdempotencyKeyAusenteBrancaOuForaDoFormatoUuid844412() {
        final String[] invalidKeys = {
                null,
                "",
                "   ",
                "nao-e-uuid",
                "1-2-3-4-5",
                "550e8400-e29b-41d4-a716-44665544000g",
                "550e8400-e29b-41d4-a716-446655440000-extra",
                "550e8400e29b41d4a716446655440000"
        };

        for (final String invalid : invalidKeys) {
            assertThatThrownBy(() -> support.normalizeKey(invalid))
                    .isInstanceOf(InvalidIdempotencyKeyException.class)
                    .satisfies(ex -> {
                        if (invalid != null && !invalid.isBlank()) {
                            assertThat(ex.getMessage()).doesNotContain(invalid);
                        }
                    });
        }
    }

    @Test
    void deveGerarHashSha256HexCanonicoParaValoresBigDecimalComEscalasDiferentes() {
        final DespesaFixaRequestDTO comUmaCasa = new DespesaFixaRequestDTO(
                "Aluguel",
                new BigDecimal("100.0"),
                new IdReferenceDTO(1L),
                new IdReferenceDTO(2L),
                "Obs",
                LocalDate.of(2026, 1, 1)
        );
        final DespesaFixaRequestDTO comDuasCasas = new DespesaFixaRequestDTO(
                "Aluguel",
                new BigDecimal("100.00"),
                new IdReferenceDTO(1L),
                new IdReferenceDTO(2L),
                "Obs",
                LocalDate.of(2026, 1, 1)
        );
        final DespesaFixaRequestDTO inteiro = new DespesaFixaRequestDTO(
                "Aluguel",
                new BigDecimal("100"),
                new IdReferenceDTO(1L),
                new IdReferenceDTO(2L),
                "Obs",
                LocalDate.of(2026, 1, 1)
        );
        final DespesaFixaRequestDTO notacaoCientifica = new DespesaFixaRequestDTO(
                "Aluguel",
                new BigDecimal("1E+2"),
                new IdReferenceDTO(1L),
                new IdReferenceDTO(2L),
                "Obs",
                LocalDate.of(2026, 1, 1)
        );

        final String hash1 = support.hashRequest(comUmaCasa);
        final String hash2 = support.hashRequest(comDuasCasas);
        final String hash3 = support.hashRequest(inteiro);
        final String hash4 = support.hashRequest(notacaoCientifica);

        assertThat(hash1)
                .hasSize(64)
                .matches("^[0-9a-f]{64}$")
                .isEqualTo(hash2)
                .isEqualTo(hash3)
                .isEqualTo(hash4);

        final DespesaFixaRequestDTO valorDistinto = new DespesaFixaRequestDTO(
                "Aluguel",
                new BigDecimal("100.01"),
                new IdReferenceDTO(1L),
                new IdReferenceDTO(2L),
                "Obs",
                LocalDate.of(2026, 1, 1)
        );
        assertThat(support.hashRequest(valorDistinto)).isNotEqualTo(hash1);
    }

    @Test
    void deveGerarHashCanonicoIndependenteDeOrdemDeChavesEmMapaENormalizandoZero() {
        final Map<String, Object> mapaA = new LinkedHashMap<>();
        mapaA.put("b", new BigDecimal("0.00"));
        mapaA.put("a", "texto");

        final Map<String, Object> mapaB = new LinkedHashMap<>();
        mapaB.put("a", "texto");
        mapaB.put("b", BigDecimal.ZERO);

        assertThat(support.hashRequest(mapaA)).isEqualTo(support.hashRequest(mapaB));
    }

    @Test
    void deveDistinguirPayloadsDiferentesEmDtos() {
        final ContaRequestDTO contaA = new ContaRequestDTO("Nubank", "Obs 1");
        final ContaRequestDTO contaB = new ContaRequestDTO("Nubank", "Obs 2");
        final ContaRequestDTO contaNull = new ContaRequestDTO("Nubank", null);

        assertThat(support.hashRequest(contaA)).isNotEqualTo(support.hashRequest(contaB));
        assertThat(support.hashRequest(contaA)).isNotEqualTo(support.hashRequest(contaNull));

        final DespesaVariavelRequestDTO dv1 = new DespesaVariavelRequestDTO(
                "Notebook", "Loja", LocalDate.of(2026, 5, 10),
                new BigDecimal("250.50"), 4, LocalDate.of(2026, 5, 1),
                new IdReferenceDTO(1L), new IdReferenceDTO(2L), "Obs"
        );
        final DespesaVariavelRequestDTO dv2 = new DespesaVariavelRequestDTO(
                "Notebook", "Loja", LocalDate.of(2026, 5, 10),
                new BigDecimal("250.5"), 4, LocalDate.of(2026, 5, 1),
                new IdReferenceDTO(1L), new IdReferenceDTO(2L), "Obs"
        );
        assertThat(support.hashRequest(dv1)).isEqualTo(support.hashRequest(dv2));
    }
}
