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
        assertThat(IdempotencyKeySupport.validateAndNormalize(upper)).isEqualTo(lower);
        assertThat(IdempotencyKeySupport.validateAndNormalize(withSpaces)).isEqualTo(lower);
    }

    @Test
    void deveRejeitarIdempotencyKeyAusenteBrancaOuForaDoFormatoUuid844412() {
        final String[] missingOrBlankKeys = { null, "", "   " };
        for (final String missing : missingOrBlankKeys) {
            assertThatThrownBy(() -> IdempotencyKeySupport.validateAndNormalize(missing))
                    .isInstanceOf(InvalidIdempotencyKeyException.class)
                    .hasMessage("O cabeçalho 'Idempotency-Key' é obrigatório e não pode estar em branco.");
            assertThatThrownBy(() -> support.normalizeKey(missing))
                    .isInstanceOf(InvalidIdempotencyKeyException.class);
        }

        final String[] invalidKeys = {
                "\u00A0",
                "nao-e-uuid",
                "1-2-3-4-5",
                "550e840-e29b1-41d4-a716-446655440000",
                "550e8400-e29b-41d4-a716-44665544000g",
                "550e8400-e29b-41d4-a716-446655440000-extra",
                "550e8400e29b41d4a716446655440000",
                "550e8400-e29b-41d4-a716-446655440000\n",
                "550e8400-e29b-41d4-a716-446655440000\r",
                "\t550e8400-e29b-41d4-a716-446655440000",
                "550e8400-e29b-41d4-a716-446655440000\0",
                "550e8400-e29b-41d4-a716-446655440000\u007F",
                "550e8400-e29b-41d4-a716-446655440000\u00A0",
                "550e8400-e29b-41d4-a716-446655440000\u200B"
        };

        for (final String invalid : invalidKeys) {
            assertThatThrownBy(() -> IdempotencyKeySupport.validateAndNormalize(invalid))
                    .isInstanceOf(InvalidIdempotencyKeyException.class)
                    .hasMessage("O cabeçalho 'Idempotency-Key' deve estar no formato UUID válido.")
                    .satisfies(ex -> assertThat(ex.getMessage()).doesNotContain(invalid.trim()));
        }
    }

    @Test
    void deveRejeitarPayloadNuloAoCalcularHash() {
        assertThatThrownBy(() -> support.hashRequest(null))
                .isInstanceOf(NullPointerException.class);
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

        assertThat(support.hashRequest(Map.of("v", new BigDecimal("-100.50"))))
                .isEqualTo(support.hashRequest(Map.of("v", new BigDecimal("-100.5"))));
        assertThat(support.hashRequest(Map.of("v", new BigDecimal("1E-7"))))
                .isEqualTo(support.hashRequest(Map.of("v", new BigDecimal("0.00000010"))));
    }

    @Test
    void deveGerarHashCanonicoIndependenteDeOrdemDeChavesEmMapaENormalizandoZero() {
        final Map<String, Object> aninhadoA = new LinkedHashMap<>();
        aninhadoA.put("y", new BigDecimal("-0.00"));
        aninhadoA.put("x", 1);

        final Map<String, Object> aninhadoB = new LinkedHashMap<>();
        aninhadoB.put("x", 1);
        aninhadoB.put("y", new BigDecimal("0.000"));

        final Map<String, Object> mapaA = new LinkedHashMap<>();
        mapaA.put("b", new BigDecimal("-0.00"));
        mapaA.put("nested", aninhadoA);
        mapaA.put("a", "texto");

        final Map<String, Object> mapaB = new LinkedHashMap<>();
        mapaB.put("a", "texto");
        mapaB.put("nested", aninhadoB);
        mapaB.put("b", BigDecimal.ZERO);

        assertThat(support.hashRequest(mapaA)).isEqualTo(support.hashRequest(mapaB));
    }

    @Test
    void deveDistinguirPayloadsDiferentesEmDtos() {
        final ContaRequestDTO contaA = new ContaRequestDTO("Nubank", "Obs 1");
        final ContaRequestDTO contaB = new ContaRequestDTO("Nubank", "Obs 2");
        final ContaRequestDTO contaVazia = new ContaRequestDTO("Nubank", "");
        final ContaRequestDTO contaNull = new ContaRequestDTO("Nubank", null);

        assertThat(support.hashRequest(contaA)).isNotEqualTo(support.hashRequest(contaB));
        assertThat(support.hashRequest(contaA)).isNotEqualTo(support.hashRequest(contaNull));
        assertThat(support.hashRequest(contaVazia)).isNotEqualTo(support.hashRequest(contaNull));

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
        final DespesaVariavelRequestDTO dvOutroLocal = new DespesaVariavelRequestDTO(
                "Notebook", "Outra Loja", LocalDate.of(2026, 5, 10),
                new BigDecimal("250.50"), 4, LocalDate.of(2026, 5, 1),
                new IdReferenceDTO(1L), new IdReferenceDTO(2L), "Obs"
        );
        final DespesaVariavelRequestDTO dvOutraData = new DespesaVariavelRequestDTO(
                "Notebook", "Loja", LocalDate.of(2026, 5, 11),
                new BigDecimal("250.50"), 4, LocalDate.of(2026, 5, 1),
                new IdReferenceDTO(1L), new IdReferenceDTO(2L), "Obs"
        );
        final DespesaVariavelRequestDTO dvOutraParcela = new DespesaVariavelRequestDTO(
                "Notebook", "Loja", LocalDate.of(2026, 5, 10),
                new BigDecimal("250.50"), 5, LocalDate.of(2026, 5, 1),
                new IdReferenceDTO(1L), new IdReferenceDTO(2L), "Obs"
        );
        final DespesaVariavelRequestDTO dvOutraConta = new DespesaVariavelRequestDTO(
                "Notebook", "Loja", LocalDate.of(2026, 5, 10),
                new BigDecimal("250.50"), 4, LocalDate.of(2026, 5, 1),
                new IdReferenceDTO(9L), new IdReferenceDTO(2L), "Obs"
        );
        final String baseHash = support.hashRequest(dv1);
        assertThat(baseHash)
                .isEqualTo(support.hashRequest(dv2))
                .isNotEqualTo(support.hashRequest(dvOutroLocal))
                .isNotEqualTo(support.hashRequest(dvOutraData))
                .isNotEqualTo(support.hashRequest(dvOutraParcela))
                .isNotEqualTo(support.hashRequest(dvOutraConta));
    }
}
