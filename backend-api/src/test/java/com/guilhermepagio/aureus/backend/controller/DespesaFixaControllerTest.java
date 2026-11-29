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
import com.guilhermepagio.aureus.backend.domain.dto.DespesaFixaRequestDTO;
import com.guilhermepagio.aureus.backend.domain.dto.DespesaFixaResponseDTO;
import com.guilhermepagio.aureus.backend.exception.GlobalExceptionHandler;
import com.guilhermepagio.aureus.backend.exception.ResourceNotFoundException;
import com.guilhermepagio.aureus.backend.idempotency.IdempotencyKeySupport;
import com.guilhermepagio.aureus.backend.idempotency.IdempotencyService;
import com.guilhermepagio.aureus.backend.service.DespesaFixaService;

@ExtendWith(MockitoExtension.class)
public class DespesaFixaControllerTest {

    private MockMvc mockMvc;

    @Mock
    private DespesaFixaService despesaFixaService;

    @Mock
    private IdempotencyService idempotencyService;

    @InjectMocks
    private DespesaFixaController despesaFixaController;

    @BeforeEach
    public void setup() {
        mockMvc = MockMvcBuilders.standaloneSetup(despesaFixaController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
        lenient().when(idempotencyService.execute(
                anyString(), anyString(), anyString(), any(), anyString(), any(), any(), any()))
                .thenAnswer(invocation -> ((Supplier<?>) invocation.getArgument(5)).get());
    }

    @Test
    public void deveListarDespesasFixas() throws Exception {
        ContaResponseDTO conta = new ContaResponseDTO(1L, "Nubank", "Principal");
        CategoriaResponseDTO categoria = new CategoriaResponseDTO(2L, "Moradia", "Aluguel");
        DespesaFixaResponseDTO response = new DespesaFixaResponseDTO(10L, "Aluguel", new BigDecimal("1200.00"), conta, categoria, "Obs", LocalDate.of(2024, 1, 1));

        when(despesaFixaService.listar()).thenReturn(List.of(response));

        mockMvc.perform(get(ApiPaths.V1_DESPESAS_FIXAS))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(10L))
                .andExpect(jsonPath("$[0].descricao").value("Aluguel"))
                .andExpect(jsonPath("$[0].conta.id").value(1L))
                .andExpect(jsonPath("$[0].categoria.id").value(2L));
    }

    @Test
    public void deveCriarDespesaFixaValida() throws Exception {
        String json = """
        {
            "descricao": "Aluguel",
            "valor": 1200.00,
            "conta": { "id": 1 },
            "categoria": { "id": 2 },
            "observacoes": "Obs",
            "dataInicio": "2024-01-01"
        }
        """;
        ContaResponseDTO conta = new ContaResponseDTO(1L, "Nubank", "Principal");
        CategoriaResponseDTO categoria = new CategoriaResponseDTO(2L, "Moradia", "Aluguel");
        DespesaFixaResponseDTO response = new DespesaFixaResponseDTO(10L, "Aluguel", new BigDecimal("1200.00"), conta, categoria, "Obs", LocalDate.of(2024, 1, 1));

        when(despesaFixaService.criar(any(DespesaFixaRequestDTO.class))).thenReturn(response);
        String key = UUID.randomUUID().toString();

        mockMvc.perform(post(ApiPaths.V1_DESPESAS_FIXAS)
                .header(IdempotencyKeySupport.IDEMPOTENCY_KEY_HEADER, "  " + key.toUpperCase(Locale.ROOT) + "  ")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10L))
                .andExpect(jsonPath("$.descricao").value("Aluguel"));

        verify(idempotencyService).execute(
                eq("POST"),
                eq(ApiPaths.V1_DESPESAS_FIXAS),
                eq(key),
                any(DespesaFixaRequestDTO.class),
                eq("DespesaFixa"),
                any(),
                any(),
                any());
    }

    @Test
    public void deveRejeitarCriarDespesaFixaSemOuComIdempotencyKeyInvalida() throws Exception {
        String json = """
        {
            "descricao": "Aluguel",
            "valor": 1200.00,
            "conta": { "id": 1 },
            "categoria": { "id": 2 },
            "observacoes": "Obs",
            "dataInicio": "2024-01-01"
        }
        """;

        mockMvc.perform(post(ApiPaths.V1_DESPESAS_FIXAS)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        mockMvc.perform(post(ApiPaths.V1_DESPESAS_FIXAS)
                .header(IdempotencyKeySupport.IDEMPOTENCY_KEY_HEADER, "   ")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        mockMvc.perform(post(ApiPaths.V1_DESPESAS_FIXAS)
                .header(IdempotencyKeySupport.IDEMPOTENCY_KEY_HEADER, "nao-uuid")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message", not(containsString("nao-uuid"))));

        verifyNoInteractions(idempotencyService, despesaFixaService);
    }

    @Test
    public void deveRejeitarCriarDespesaFixaInvalida() throws Exception {
        String json = "{\"descricao\":\"\",\"valor\":-10}";

        mockMvc.perform(post(ApiPaths.V1_DESPESAS_FIXAS)
                .header(IdempotencyKeySupport.IDEMPOTENCY_KEY_HEADER, UUID.randomUUID().toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(idempotencyService, despesaFixaService);
    }

    @Test
    public void deveRetornar400QuandoViolacaoIntegridadeAoCriar() throws Exception {
        String json = """
        {
            "descricao": "Aluguel",
            "valor": 1200.00,
            "conta": { "id": 999 },
            "categoria": { "id": 2 },
            "observacoes": "Obs",
            "dataInicio": "2024-01-01"
        }
        """;

        when(despesaFixaService.criar(any(DespesaFixaRequestDTO.class)))
                .thenThrow(new DataIntegrityViolationException("FK"));

        mockMvc.perform(post(ApiPaths.V1_DESPESAS_FIXAS)
                .header(IdempotencyKeySupport.IDEMPOTENCY_KEY_HEADER, UUID.randomUUID().toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    public void deveAtualizarDespesaFixaExistente() throws Exception {
        String json = """
        {
            "descricao": "Aluguel",
            "valor": 1300.00,
            "conta": { "id": 1 },
            "categoria": { "id": 2 },
            "observacoes": "Obs",
            "dataInicio": "2024-01-01"
        }
        """;
        ContaResponseDTO conta = new ContaResponseDTO(1L, "Nubank", "Principal");
        CategoriaResponseDTO categoria = new CategoriaResponseDTO(2L, "Moradia", "Aluguel");
        DespesaFixaResponseDTO response = new DespesaFixaResponseDTO(10L, "Aluguel", new BigDecimal("1300.00"), conta, categoria, "Obs", LocalDate.of(2024, 1, 1));

        when(despesaFixaService.atualizar(eq(10L), any(DespesaFixaRequestDTO.class))).thenReturn(response);

        mockMvc.perform(put(ApiPaths.V1_DESPESAS_FIXAS + "/10")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valor").value(1300.00));
    }

    @Test
    public void deveRetornar404AoAtualizarDespesaFixaInexistente() throws Exception {
        String json = """
        {
            "descricao": "Aluguel",
            "valor": 1300.00,
            "conta": { "id": 1 },
            "categoria": { "id": 2 },
            "observacoes": "Obs",
            "dataInicio": "2024-01-01"
        }
        """;

        when(despesaFixaService.atualizar(eq(999L), any(DespesaFixaRequestDTO.class)))
                .thenThrow(new ResourceNotFoundException("Despesa fixa não encontrada: 999"));

        mockMvc.perform(put(ApiPaths.V1_DESPESAS_FIXAS + "/999")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isNotFound());
    }

    @Test
    public void deveRejeitarAtualizarDespesaFixaInvalida() throws Exception {
        String json = """
        {
            "descricao": "",
            "valor": -10.00,
            "conta": null,
            "categoria": null,
            "dataInicio": null
        }
        """;

        mockMvc.perform(put(ApiPaths.V1_DESPESAS_FIXAS + "/10")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isBadRequest());
    }

    @Test
    public void deveRetornar400QuandoViolacaoIntegridadeAoAtualizar() throws Exception {
        String json = """
        {
            "descricao": "Aluguel",
            "valor": 1200.00,
            "conta": { "id": 999 },
            "categoria": { "id": 999 },
            "observacoes": "Obs",
            "dataInicio": "2024-01-01"
        }
        """;

        when(despesaFixaService.atualizar(eq(10L), any(DespesaFixaRequestDTO.class)))
                .thenThrow(new DataIntegrityViolationException("FK"));

        mockMvc.perform(put(ApiPaths.V1_DESPESAS_FIXAS + "/10")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    public void deveExcluirDespesaFixaComSucesso() throws Exception {
        when(despesaFixaService.excluir(10L)).thenReturn(true);

        mockMvc.perform(delete(ApiPaths.V1_DESPESAS_FIXAS + "/10"))
                .andExpect(status().isNoContent());

        verify(despesaFixaService).excluir(10L);
    }

    @Test
    public void deveRetornar404AoExcluirDespesaFixaInexistente() throws Exception {
        when(despesaFixaService.excluir(999L)).thenReturn(false);

        mockMvc.perform(delete(ApiPaths.V1_DESPESAS_FIXAS + "/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Despesa fixa não encontrada: 999"));
    }

    @Test
    public void deveRetornar400AoExcluirDespesaFixaEmUso() throws Exception {
        when(despesaFixaService.excluir(10L)).thenThrow(new DataIntegrityViolationException("Em uso"));

        mockMvc.perform(delete(ApiPaths.V1_DESPESAS_FIXAS + "/10"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }
}
