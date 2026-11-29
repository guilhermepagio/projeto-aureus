package com.guilhermepagio.aureus.backend.integration;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestConstructor;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.guilhermepagio.aureus.backend.AbstractIntegrationTest;
import com.guilhermepagio.aureus.backend.controller.ApiPaths;
import com.guilhermepagio.aureus.backend.idempotency.IdempotencyKeySupport;
import com.guilhermepagio.aureus.backend.security.JwtUtil;
import com.guilhermepagio.aureus.backend.domain.dto.CategoriaRequestDTO;
import com.guilhermepagio.aureus.backend.domain.dto.ContaRequestDTO;
import com.guilhermepagio.aureus.backend.domain.dto.ContaResponseDTO;
import com.guilhermepagio.aureus.backend.domain.dto.DespesaFixaRequestDTO;
import com.guilhermepagio.aureus.backend.domain.dto.DespesaFixaResponseDTO;
import com.guilhermepagio.aureus.backend.domain.dto.IdReferenceDTO;
import com.guilhermepagio.aureus.backend.domain.dto.ReceitaFixaRequestDTO;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@TestConstructor(autowireMode = TestConstructor.AutowireMode.ALL)
public class RestContractAndIntegrityIT extends AbstractIntegrationTest {

    public RestContractAndIntegrityIT(
            final MockMvc mockMvc,
            final JwtUtil jwtUtil,
            @Value("${jwt.secret}") final String jwtSecret) {
        super(mockMvc, jwtUtil, jwtSecret);
    }

    private String novoTenant(final String prefix) {
        return prefix + "-" + UUID.randomUUID();
    }

    private MockHttpServletRequestBuilder postIdempotente(final String path) {
        return post(path).header(IdempotencyKeySupport.IDEMPOTENCY_KEY_HEADER, UUID.randomUUID().toString());
    }

    private Long criarConta(final String tenant, final String descricao) throws Exception {
        final ContaRequestDTO request = new ContaRequestDTO(descricao, "Obs " + descricao);
        final MvcResult result = mockMvc.perform(postIdempotente(ApiPaths.V1_CONTAS)
                .cookie(authCookie(tenant))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andReturn();
        final ContaResponseDTO response = objectMapper.readValue(result.getResponse().getContentAsString(), ContaResponseDTO.class);
        return response.id();
    }

    private Long criarCategoria(final String tenant, final String descricao) throws Exception {
        final CategoriaRequestDTO request = new CategoriaRequestDTO(descricao, "Obs " + descricao);
        final MvcResult result = mockMvc.perform(postIdempotente(ApiPaths.V1_CATEGORIAS)
                .cookie(authCookie(tenant))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }

    private Long criarDespesaFixa(final String tenant, final String descricao, final Long contaId, final Long categoriaId) throws Exception {
        final DespesaFixaRequestDTO request = new DespesaFixaRequestDTO(
                descricao, new BigDecimal("250.00"),
                new IdReferenceDTO(contaId), new IdReferenceDTO(categoriaId),
                "Obs", LocalDate.of(2026, 1, 1)
        );
        final MvcResult result = mockMvc.perform(postIdempotente(ApiPaths.V1_DESPESAS_FIXAS)
                .cookie(authCookie(tenant))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andReturn();
        final DespesaFixaResponseDTO response = objectMapper.readValue(result.getResponse().getContentAsString(), DespesaFixaResponseDTO.class);
        return response.id();
    }

    @Test
    @DisplayName("Tentativa de exclusão de Conta ou Categoria com vínculos ativos deve falhar com 400 Bad Request via FK")
    void deveRetornar400AoExcluirContaOuCategoriaComVinculoAtivo() throws Exception {
        String tenant = novoTenant("tenant-fk");

        Long contaId = criarConta(tenant, "Conta FK");
        Long catId = criarCategoria(tenant, "Cat FK");
        Long despesaId = criarDespesaFixa(tenant, "Desp FK", contaId, catId);

        // Tentativa de exclusão da conta vinculada à despesa fixa
        mockMvc.perform(delete(ApiPaths.V1_CONTAS + "/" + contaId)
                .cookie(authCookie(tenant))
                .with(csrf()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message", containsString("Não é possível realizar a operação devido a vínculos ativos ou restrições de integridade.")));

        // Tentativa de exclusão da categoria vinculada à despesa fixa
        mockMvc.perform(delete(ApiPaths.V1_CATEGORIAS + "/" + catId)
                .cookie(authCookie(tenant))
                .with(csrf()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message", containsString("Não é possível realizar a operação devido a vínculos ativos ou restrições de integridade.")));

        // Exclui a despesa vinculada -> 204 No Content
        mockMvc.perform(delete(ApiPaths.V1_DESPESAS_FIXAS + "/" + despesaId)
                .cookie(authCookie(tenant))
                .with(csrf()))
                .andExpect(status().isNoContent());

        // Agora a exclusão da conta e da categoria deve ocorrer com sucesso -> 204 No Content
        mockMvc.perform(delete(ApiPaths.V1_CONTAS + "/" + contaId)
                .cookie(authCookie(tenant))
                .with(csrf()))
                .andExpect(status().isNoContent());

        mockMvc.perform(delete(ApiPaths.V1_CATEGORIAS + "/" + catId)
                .cookie(authCookie(tenant))
                .with(csrf()))
                .andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("Validação de DTOs Records deve rejeitar campos inválidos com 400 Bad Request estruturado")
    void deveValidarCamposDeDtoCom400() throws Exception {
        String tenant = novoTenant("tenant-val");

        // Descrição em branco
        String jsonDescricaoBranco = "{\"descricao\":\"   \",\"observacoes\":\"teste\"}";
        mockMvc.perform(postIdempotente(ApiPaths.V1_CONTAS)
                .cookie(authCookie(tenant))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(jsonDescricaoBranco))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors.descricao").exists());

        // Descrição acima do limite de caracteres (> 20)
        String jsonDescricaoLonga = "{\"descricao\":\"Esta descrição tem mais de vinte caracteres\",\"observacoes\":\"teste\"}";
        mockMvc.perform(postIdempotente(ApiPaths.V1_CONTAS)
                .cookie(authCookie(tenant))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(jsonDescricaoLonga))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors.descricao").exists());

        // Categoria com descrição em branco
        mockMvc.perform(postIdempotente(ApiPaths.V1_CATEGORIAS)
                .cookie(authCookie(tenant))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(jsonDescricaoBranco))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors.descricao").exists());

        // Despesa fixa sem conta e categoria
        String jsonDespesaSemRefs = "{\"descricao\":\"Internet\",\"valor\":100.00}";
        mockMvc.perform(postIdempotente(ApiPaths.V1_DESPESAS_FIXAS)
                .cookie(authCookie(tenant))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(jsonDespesaSemRefs))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors.conta").exists())
                .andExpect(jsonPath("$.fieldErrors.categoria").exists());

        // Despesa variável com parcelas inválidas (zero)
        String jsonDespesaVarParcelasInvalidas = """
                {
                    "descricao": "Mouse",
                    "valorParcela": 50.00,
                    "quantidadeParcelas": 0,
                    "dataInicio": "2026-01-01",
                    "conta": {"id": 1},
                    "categoria": {"id": 1}
                }
                """;
        mockMvc.perform(postIdempotente(ApiPaths.V1_DESPESAS_VARIAVEIS)
                .cookie(authCookie(tenant))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(jsonDespesaVarParcelasInvalidas))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors.quantidadeParcelas").exists());

        // Despesa fixa com valor negativo ou zero
        String jsonDespesaValorNegativo = "{\"descricao\":\"Luz\",\"valor\":-10.00,\"conta\":{\"id\":1},\"categoria\":{\"id\":1}}";
        mockMvc.perform(postIdempotente(ApiPaths.V1_DESPESAS_FIXAS)
                .cookie(authCookie(tenant))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(jsonDespesaValorNegativo))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors.valor").exists());
    }

    @Test
    @DisplayName("Corpo de requisição JSON mal formatado deve retornar 400 Bad Request")
    void deveRetornar400ParaCorpoJsonMalFormatado() throws Exception {
        String tenant = novoTenant("tenant-malformado");

        mockMvc.perform(postIdempotente(ApiPaths.V1_CONTAS)
                .cookie(authCookie(tenant))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{ \"descricao\": "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message", containsString("Corpo da requisição inválido ou mal formatado.")));
    }

    @Test
    @DisplayName("Método HTTP não suportado para endpoint deve retornar 405 Method Not Allowed")
    void deveRetornar405ParaMetodoNaoSuportado() throws Exception {
        String tenant = novoTenant("tenant-method");

        mockMvc.perform(patch(ApiPaths.V1_CONTAS)
                .cookie(authCookie(tenant))
                .with(csrf()))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(header().exists("Allow"))
                .andExpect(jsonPath("$.status").value(405))
                .andExpect(jsonPath("$.message", containsString("Método HTTP não suportado")));
    }

    @Test
    @DisplayName("DespesaFixa e ReceitaFixa devem aceitar teto decimal 9999999.99 e rejeitar excedente ou mais de 2 casas decimais")
    void deveValidarTetoDecimalEDigitosEmDespesaEReceitaFixa() throws Exception {
        final String tenant = novoTenant("tenant-decimal");
        final Long contaId = criarConta(tenant, "Conta Decimal");
        final Long categoriaId = criarCategoria(tenant, "Categoria Decimal");

        final DespesaFixaRequestDTO despesaMaxima = new DespesaFixaRequestDTO(
                "Despesa Teto", new BigDecimal("9999999.99"),
                new IdReferenceDTO(contaId), new IdReferenceDTO(categoriaId),
                "Obs teto", LocalDate.of(2026, 1, 1)
        );
        mockMvc.perform(postIdempotente(ApiPaths.V1_DESPESAS_FIXAS)
                .cookie(authCookie(tenant))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(despesaMaxima)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valor").value(9999999.99));

        final ReceitaFixaRequestDTO receitaMaxima = new ReceitaFixaRequestDTO(
                "Receita Teto", new BigDecimal("9999999.99"),
                new IdReferenceDTO(contaId), new IdReferenceDTO(categoriaId),
                "Obs teto", LocalDate.of(2026, 1, 1)
        );
        mockMvc.perform(postIdempotente(ApiPaths.V1_RECEITAS_FIXAS)
                .cookie(authCookie(tenant))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(receitaMaxima)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valor").value(9999999.99));

        final DespesaFixaRequestDTO despesaAcimaTeto = new DespesaFixaRequestDTO(
                "Despesa Acima", new BigDecimal("10000000.00"),
                new IdReferenceDTO(contaId), new IdReferenceDTO(categoriaId),
                "Obs acima", LocalDate.of(2026, 1, 1)
        );
        mockMvc.perform(postIdempotente(ApiPaths.V1_DESPESAS_FIXAS)
                .cookie(authCookie(tenant))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(despesaAcimaTeto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.valor").exists());

        final ReceitaFixaRequestDTO receitaTresCasas = new ReceitaFixaRequestDTO(
                "Receita 3 casas", new BigDecimal("100.123"),
                new IdReferenceDTO(contaId), new IdReferenceDTO(categoriaId),
                "Obs escala", LocalDate.of(2026, 1, 1)
        );
        mockMvc.perform(postIdempotente(ApiPaths.V1_RECEITAS_FIXAS)
                .cookie(authCookie(tenant))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(receitaTresCasas)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.valor").exists());
    }
}
