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

import java.util.List;
import java.util.Locale;
import java.util.Optional;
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

import com.fasterxml.jackson.databind.ObjectMapper;
import com.guilhermepagio.aureus.backend.domain.dto.ContaRequestDTO;
import com.guilhermepagio.aureus.backend.domain.dto.ContaResponseDTO;
import com.guilhermepagio.aureus.backend.exception.GlobalExceptionHandler;
import com.guilhermepagio.aureus.backend.exception.ResourceNotFoundException;
import com.guilhermepagio.aureus.backend.idempotency.IdempotencyKeySupport;
import com.guilhermepagio.aureus.backend.idempotency.IdempotencyService;
import com.guilhermepagio.aureus.backend.service.ContaService;

@ExtendWith(MockitoExtension.class)
public class ContaControllerTest {

    private MockMvc mockMvc;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Mock
    private ContaService contaService;

    @Mock
    private IdempotencyService idempotencyService;

    @InjectMocks
    private ContaController contaController;

    @BeforeEach
    public void setup() {
        mockMvc = MockMvcBuilders.standaloneSetup(contaController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
        lenient().when(idempotencyService.execute(
                anyString(), anyString(), anyString(), any(), anyString(), any(), any(), any()))
                .thenAnswer(invocation -> ((Supplier<?>) invocation.getArgument(5)).get());
    }

    @Test
    public void deveListarContas() throws Exception {
        when(contaService.listar()).thenReturn(List.of(new ContaResponseDTO(1L, "Nubank", "Principal")));

        mockMvc.perform(get(ApiPaths.V1_CONTAS))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1L))
                .andExpect(jsonPath("$[0].descricao").value("Nubank"))
                .andExpect(jsonPath("$[0].observacoes").value("Principal"));
    }

    @Test
    public void deveBuscarContaPorIdExistente() throws Exception {
        when(contaService.buscarPorId(1L)).thenReturn(Optional.of(new ContaResponseDTO(1L, "Nubank", "Principal")));

        mockMvc.perform(get(ApiPaths.V1_CONTAS + "/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.descricao").value("Nubank"))
                .andExpect(jsonPath("$.observacoes").value("Principal"));
    }

    @Test
    public void deveRetornar404AoBuscarContaPorIdInexistente() throws Exception {
        when(contaService.buscarPorId(999L)).thenReturn(Optional.empty());

        mockMvc.perform(get(ApiPaths.V1_CONTAS + "/999"))
                .andExpect(status().isNotFound());
    }

    @Test
    public void deveCriarContaValida() throws Exception {
        ContaRequestDTO request = new ContaRequestDTO("Nubank", "Principal");
        ContaResponseDTO response = new ContaResponseDTO(1L, "Nubank", "Principal");
        when(contaService.criar(any(ContaRequestDTO.class))).thenReturn(response);
        String key = UUID.randomUUID().toString();

        mockMvc.perform(post(ApiPaths.V1_CONTAS)
                .header(IdempotencyKeySupport.IDEMPOTENCY_KEY_HEADER, "  " + key.toUpperCase(Locale.ROOT) + "  ")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.descricao").value("Nubank"));

        verify(idempotencyService).execute(
                eq("POST"),
                eq(ApiPaths.V1_CONTAS),
                eq(key),
                any(ContaRequestDTO.class),
                eq("Conta"),
                any(),
                any(),
                any());
    }

    @Test
    public void deveRejeitarCriarContaSemOuComIdempotencyKeyInvalida() throws Exception {
        String json = "{\"descricao\":\"Nubank\",\"observacoes\":\"Principal\"}";

        mockMvc.perform(post(ApiPaths.V1_CONTAS)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        mockMvc.perform(post(ApiPaths.V1_CONTAS)
                .header(IdempotencyKeySupport.IDEMPOTENCY_KEY_HEADER, "   ")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        mockMvc.perform(post(ApiPaths.V1_CONTAS)
                .header(IdempotencyKeySupport.IDEMPOTENCY_KEY_HEADER, "nao-uuid")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message", not(containsString("nao-uuid"))));

        verifyNoInteractions(idempotencyService, contaService);
    }

    @Test
    public void deveRejeitarCriarContaInvalida() throws Exception {
        String json = "{\"descricao\":\"\",\"observacoes\":\"\"}";

        mockMvc.perform(post(ApiPaths.V1_CONTAS)
                .header(IdempotencyKeySupport.IDEMPOTENCY_KEY_HEADER, UUID.randomUUID().toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(idempotencyService, contaService);
    }

    @Test
    public void deveAtualizarContaExistente() throws Exception {
        ContaRequestDTO request = new ContaRequestDTO("Nubank PJ", "Atualizada");
        ContaResponseDTO response = new ContaResponseDTO(1L, "Nubank PJ", "Atualizada");
        when(contaService.atualizar(eq(1L), any(ContaRequestDTO.class))).thenReturn(response);

        mockMvc.perform(put(ApiPaths.V1_CONTAS + "/1")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.descricao").value("Nubank PJ"));
    }

    @Test
    public void deveRetornar404AoAtualizarContaInexistente() throws Exception {
        ContaRequestDTO request = new ContaRequestDTO("Nova", "");
        when(contaService.atualizar(eq(999L), any(ContaRequestDTO.class)))
                .thenThrow(new ResourceNotFoundException("Conta não encontrada: 999"));

        mockMvc.perform(put(ApiPaths.V1_CONTAS + "/999")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound());
    }

    @Test
    public void deveRejeitarAtualizarContaInvalida() throws Exception {
        String json = "{\"descricao\":\"\",\"observacoes\":\"\"}";

        mockMvc.perform(put(ApiPaths.V1_CONTAS + "/1")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isBadRequest());
    }

    @Test
    public void deveExcluirContaComSucesso() throws Exception {
        when(contaService.excluir(1L)).thenReturn(true);

        mockMvc.perform(delete(ApiPaths.V1_CONTAS + "/1"))
                .andExpect(status().isNoContent());

        verify(contaService).excluir(1L);
    }

    @Test
    public void deveRetornar404AoExcluirContaInexistente() throws Exception {
        when(contaService.excluir(999L)).thenReturn(false);

        mockMvc.perform(delete(ApiPaths.V1_CONTAS + "/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Conta não encontrada: 999"));
    }

    @Test
    public void deveRetornar400AoExcluirContaComVinculos() throws Exception {
        when(contaService.excluir(1L)).thenThrow(new DataIntegrityViolationException("FK"));

        mockMvc.perform(delete(ApiPaths.V1_CONTAS + "/1"))
                .andExpect(status().isBadRequest());
    }
}
