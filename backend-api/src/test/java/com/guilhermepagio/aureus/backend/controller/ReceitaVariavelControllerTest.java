package com.guilhermepagio.aureus.backend.controller;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.function.Supplier;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.guilhermepagio.aureus.backend.domain.dto.CategoriaResponseDTO;
import com.guilhermepagio.aureus.backend.domain.dto.ContaResponseDTO;
import com.guilhermepagio.aureus.backend.domain.dto.ReceitaVariavelRequestDTO;
import com.guilhermepagio.aureus.backend.domain.dto.ReceitaVariavelResponseDTO;
import com.guilhermepagio.aureus.backend.exception.GlobalExceptionHandler;
import com.guilhermepagio.aureus.backend.exception.ResourceNotFoundException;
import com.guilhermepagio.aureus.backend.idempotency.IdempotencyKeySupport;
import com.guilhermepagio.aureus.backend.idempotency.IdempotencyService;
import com.guilhermepagio.aureus.backend.service.ReceitaVariavelService;

@ExtendWith(MockitoExtension.class)
public class ReceitaVariavelControllerTest {

    private MockMvc mockMvc;

    @Mock
    private ReceitaVariavelService receitaVariavelService;

    @Mock
    private IdempotencyService idempotencyService;

    @InjectMocks
    private ReceitaVariavelController receitaVariavelController;

    @BeforeEach
    public void setup() {
        mockMvc = MockMvcBuilders.standaloneSetup(receitaVariavelController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
        lenient().when(idempotencyService.execute(
                anyString(), anyString(), anyString(), any(), anyString(), any(), any(), any()))
                .thenAnswer(invocation -> ((Supplier<?>) invocation.getArgument(5)).get());
    }

    @Test
    public void deveListarReceitasVariaveis() throws Exception {
        ContaResponseDTO conta = new ContaResponseDTO(1L, "Nubank", "Principal");
        CategoriaResponseDTO categoria = new CategoriaResponseDTO(2L, "Renda Extra", "Freelance");
        ReceitaVariavelResponseDTO response = new ReceitaVariavelResponseDTO(
            10L, "Freelance", new BigDecimal("1500.00"), 3,
            LocalDate.of(2024, 1, 1), LocalDate.of(2024, 3, 1),
            conta, categoria, "Obs"
        );

        when(receitaVariavelService.listar()).thenReturn(List.of(response));

        mockMvc.perform(get(ApiPaths.V1_RECEITAS_VARIAVEIS))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(10L))
                .andExpect(jsonPath("$[0].descricao").value("Freelance"))
                .andExpect(jsonPath("$[0].conta.id").value(1L))
                .andExpect(jsonPath("$[0].categoria.id").value(2L));
    }

    @Test
    public void deveCriarReceitaVariavelValida() throws Exception {
        String json = """
        {
            "descricao": "Freelance",
            "valorParcela": 1500.00,
            "quantidadeParcelas": 3,
            "dataInicio": "2024-01-15",
            "conta": { "id": 1 },
            "categoria": { "id": 2 },
            "observacoes": "Obs"
        }
        """;
        ContaResponseDTO conta = new ContaResponseDTO(1L, "Nubank", "Principal");
        CategoriaResponseDTO categoria = new CategoriaResponseDTO(2L, "Renda Extra", "Freelance");
        ReceitaVariavelResponseDTO response = new ReceitaVariavelResponseDTO(
            10L, "Freelance", new BigDecimal("1500.00"), 3,
            LocalDate.of(2024, 1, 1), LocalDate.of(2024, 3, 1),
            conta, categoria, "Obs"
        );

        when(receitaVariavelService.criar(any(ReceitaVariavelRequestDTO.class))).thenReturn(response);
        String key = UUID.randomUUID().toString();

        mockMvc.perform(post(ApiPaths.V1_RECEITAS_VARIAVEIS)
                .header(IdempotencyKeySupport.IDEMPOTENCY_KEY_HEADER, "  " + key.toUpperCase(Locale.ROOT) + "  ")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10L))
                .andExpect(jsonPath("$.dataInicio").value("2024-01-01"))
                .andExpect(jsonPath("$.dataFim").value("2024-03-01"));

        verify(idempotencyService).execute(
                eq("POST"),
                eq(ApiPaths.V1_RECEITAS_VARIAVEIS),
                eq(key),
                any(ReceitaVariavelRequestDTO.class),
                eq("ReceitaVariavel"),
                any(),
                any(),
                any());
    }

    @Test
    public void deveRejeitarCriarReceitaVariavelSemOuComIdempotencyKeyInvalida() throws Exception {
        String json = """
        {
            "descricao": "Freelance",
            "valorParcela": 1500.00,
            "quantidadeParcelas": 3,
            "dataInicio": "2024-01-15",
            "conta": { "id": 1 },
            "categoria": { "id": 2 },
            "observacoes": "Obs"
        }
        """;

        mockMvc.perform(post(ApiPaths.V1_RECEITAS_VARIAVEIS)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        mockMvc.perform(post(ApiPaths.V1_RECEITAS_VARIAVEIS)
                .header(IdempotencyKeySupport.IDEMPOTENCY_KEY_HEADER, "   ")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        mockMvc.perform(post(ApiPaths.V1_RECEITAS_VARIAVEIS)
                .header(IdempotencyKeySupport.IDEMPOTENCY_KEY_HEADER, "nao-uuid")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message", not(containsString("nao-uuid"))));

        verifyNoInteractions(idempotencyService, receitaVariavelService);
    }

    @Test
    public void deveRejeitarCriarReceitaVariavelInvalida() throws Exception {
        String json = "{\"descricao\":\"\",\"quantidadeParcelas\":0}";

        mockMvc.perform(post(ApiPaths.V1_RECEITAS_VARIAVEIS)
                .header(IdempotencyKeySupport.IDEMPOTENCY_KEY_HEADER, UUID.randomUUID().toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(idempotencyService, receitaVariavelService);
    }

    @Test
    public void deveRetornar400QuandoViolacaoIntegridadeAoCriar() throws Exception {
        String json = """
        {
            "descricao": "Freelance",
            "valorParcela": 1500.00,
            "quantidadeParcelas": 3,
            "dataInicio": "2024-01-15",
            "conta": { "id": 999 },
            "categoria": { "id": 2 },
            "observacoes": "Obs"
        }
        """;

        when(receitaVariavelService.criar(any(ReceitaVariavelRequestDTO.class)))
                .thenThrow(new DataIntegrityViolationException("FK"));

        mockMvc.perform(post(ApiPaths.V1_RECEITAS_VARIAVEIS)
                .header(IdempotencyKeySupport.IDEMPOTENCY_KEY_HEADER, UUID.randomUUID().toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    public void deveAtualizarReceitaVariavelExistente() throws Exception {
        String json = """
        {
            "descricao": "Freelance Senior",
            "valorParcela": 2000.00,
            "quantidadeParcelas": 4,
            "dataInicio": "2024-01-15",
            "conta": { "id": 1 },
            "categoria": { "id": 2 },
            "observacoes": "Obs"
        }
        """;
        ContaResponseDTO conta = new ContaResponseDTO(1L, "Nubank", "Principal");
        CategoriaResponseDTO categoria = new CategoriaResponseDTO(2L, "Renda Extra", "Freelance");
        ReceitaVariavelResponseDTO response = new ReceitaVariavelResponseDTO(
            10L, "Freelance Senior", new BigDecimal("2000.00"), 4,
            LocalDate.of(2024, 1, 1), LocalDate.of(2024, 4, 1),
            conta, categoria, "Obs"
        );

        when(receitaVariavelService.atualizar(eq(10L), any(ReceitaVariavelRequestDTO.class))).thenReturn(response);

        mockMvc.perform(put(ApiPaths.V1_RECEITAS_VARIAVEIS + "/10")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valorParcela").value(2000.00));
    }

    @Test
    public void deveRetornar404AoAtualizarReceitaVariavelInexistente() throws Exception {
        String json = """
        {
            "descricao": "Freelance Senior",
            "valorParcela": 2000.00,
            "quantidadeParcelas": 4,
            "dataInicio": "2024-01-15",
            "conta": { "id": 1 },
            "categoria": { "id": 2 },
            "observacoes": "Obs"
        }
        """;

        when(receitaVariavelService.atualizar(eq(999L), any(ReceitaVariavelRequestDTO.class)))
                .thenThrow(new ResourceNotFoundException("Receita variável não encontrada: 999"));

        mockMvc.perform(put(ApiPaths.V1_RECEITAS_VARIAVEIS + "/999")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isNotFound());
    }

    @Test
    public void deveRejeitarAtualizarReceitaVariavelInvalida() throws Exception {
        String json = """
        {
            "descricao": "",
            "valorParcela": -10.00,
            "quantidadeParcelas": 0,
            "dataInicio": null,
            "conta": null,
            "categoria": null
        }
        """;

        mockMvc.perform(put(ApiPaths.V1_RECEITAS_VARIAVEIS + "/10")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isBadRequest());
    }

    @Test
    public void deveRetornar400QuandoViolacaoIntegridadeAoAtualizar() throws Exception {
        String json = """
        {
            "descricao": "Freelance",
            "valorParcela": 2000.00,
            "quantidadeParcelas": 4,
            "dataInicio": "2024-01-15",
            "conta": { "id": 999 },
            "categoria": { "id": 999 },
            "observacoes": "Obs"
        }
        """;

        when(receitaVariavelService.atualizar(eq(10L), any(ReceitaVariavelRequestDTO.class)))
                .thenThrow(new DataIntegrityViolationException("FK"));

        mockMvc.perform(put(ApiPaths.V1_RECEITAS_VARIAVEIS + "/10")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    public void deveExcluirReceitaVariavelComSucesso() throws Exception {
        when(receitaVariavelService.excluir(10L)).thenReturn(true);

        mockMvc.perform(delete(ApiPaths.V1_RECEITAS_VARIAVEIS + "/10"))
                .andExpect(status().isNoContent());

        verify(receitaVariavelService).excluir(10L);
    }

    @Test
    public void deveRetornar404AoExcluirReceitaVariavelInexistente() throws Exception {
        when(receitaVariavelService.excluir(999L)).thenReturn(false);

        mockMvc.perform(delete(ApiPaths.V1_RECEITAS_VARIAVEIS + "/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Receita variável não encontrada: 999"));
    }

    @Test
    public void deveRetornar400AoExcluirReceitaVariavelComErroIntegridade() throws Exception {
        when(receitaVariavelService.excluir(10L)).thenThrow(new DataIntegrityViolationException("Erro"));

        mockMvc.perform(delete(ApiPaths.V1_RECEITAS_VARIAVEIS + "/10"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }
}
