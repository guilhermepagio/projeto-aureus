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
import com.guilhermepagio.aureus.backend.domain.dto.CategoriaRequestDTO;
import com.guilhermepagio.aureus.backend.domain.dto.CategoriaResponseDTO;
import com.guilhermepagio.aureus.backend.exception.GlobalExceptionHandler;
import com.guilhermepagio.aureus.backend.exception.ResourceNotFoundException;
import com.guilhermepagio.aureus.backend.idempotency.IdempotencyKeySupport;
import com.guilhermepagio.aureus.backend.idempotency.IdempotencyService;
import com.guilhermepagio.aureus.backend.service.CategoriaService;

@ExtendWith(MockitoExtension.class)
public class CategoriaControllerTest {

    private MockMvc mockMvc;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Mock
    private CategoriaService categoriaService;

    @Mock
    private IdempotencyService idempotencyService;

    @InjectMocks
    private CategoriaController categoriaController;

    @BeforeEach
    public void setup() {
        mockMvc = MockMvcBuilders.standaloneSetup(categoriaController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
        lenient().when(idempotencyService.execute(
                anyString(), anyString(), anyString(), any(), anyString(), any(), any(), any()))
                .thenAnswer(invocation -> ((Supplier<?>) invocation.getArgument(5)).get());
    }

    @Test
    public void deveListarCategorias() throws Exception {
        when(categoriaService.listar()).thenReturn(List.of(new CategoriaResponseDTO(1L, "Alimentação", "Despesas do mês")));

        mockMvc.perform(get(ApiPaths.V1_CATEGORIAS))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1L))
                .andExpect(jsonPath("$[0].descricao").value("Alimentação"))
                .andExpect(jsonPath("$[0].observacoes").value("Despesas do mês"));
    }

    @Test
    public void deveCriarCategoriaValida() throws Exception {
        CategoriaRequestDTO request = new CategoriaRequestDTO("Alimentação", "Despesas do mês");
        CategoriaResponseDTO response = new CategoriaResponseDTO(1L, "Alimentação", "Despesas do mês");
        when(categoriaService.criar(any(CategoriaRequestDTO.class))).thenReturn(response);
        String key = UUID.randomUUID().toString();

        mockMvc.perform(post(ApiPaths.V1_CATEGORIAS)
                .header(IdempotencyKeySupport.IDEMPOTENCY_KEY_HEADER, "  " + key.toUpperCase(Locale.ROOT) + "  ")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.descricao").value("Alimentação"));

        verify(idempotencyService).execute(
                eq("POST"),
                eq(ApiPaths.V1_CATEGORIAS),
                eq(key),
                any(CategoriaRequestDTO.class),
                eq("Categoria"),
                any(),
                any(),
                any());
    }

    @Test
    public void deveRejeitarCriarCategoriaSemOuComIdempotencyKeyInvalida() throws Exception {
        String json = "{\"descricao\":\"Alimentação\",\"observacoes\":\"Despesas do mês\"}";

        mockMvc.perform(post(ApiPaths.V1_CATEGORIAS)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        mockMvc.perform(post(ApiPaths.V1_CATEGORIAS)
                .header(IdempotencyKeySupport.IDEMPOTENCY_KEY_HEADER, "   ")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        mockMvc.perform(post(ApiPaths.V1_CATEGORIAS)
                .header(IdempotencyKeySupport.IDEMPOTENCY_KEY_HEADER, "nao-uuid")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message", not(containsString("nao-uuid"))));

        verifyNoInteractions(idempotencyService, categoriaService);
    }

    @Test
    public void deveRejeitarCriarCategoriaInvalida() throws Exception {
        String json = "{\"descricao\":\"\",\"observacoes\":\"\"}";

        mockMvc.perform(post(ApiPaths.V1_CATEGORIAS)
                .header(IdempotencyKeySupport.IDEMPOTENCY_KEY_HEADER, UUID.randomUUID().toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(idempotencyService, categoriaService);
    }

    @Test
    public void deveAtualizarCategoriaExistente() throws Exception {
        CategoriaRequestDTO request = new CategoriaRequestDTO("Mercado", "Atualizada");
        CategoriaResponseDTO response = new CategoriaResponseDTO(1L, "Mercado", "Atualizada");
        when(categoriaService.atualizar(eq(1L), any(CategoriaRequestDTO.class))).thenReturn(response);

        mockMvc.perform(put(ApiPaths.V1_CATEGORIAS + "/1")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.descricao").value("Mercado"));
    }

    @Test
    public void deveRetornar404AoAtualizarCategoriaInexistente() throws Exception {
        CategoriaRequestDTO request = new CategoriaRequestDTO("Nova", "");
        when(categoriaService.atualizar(eq(999L), any(CategoriaRequestDTO.class)))
                .thenThrow(new ResourceNotFoundException("Categoria não encontrada: 999"));

        mockMvc.perform(put(ApiPaths.V1_CATEGORIAS + "/999")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound());
    }

    @Test
    public void deveRejeitarAtualizarCategoriaInvalida() throws Exception {
        String json = "{\"descricao\":\"\",\"observacoes\":\"\"}";

        mockMvc.perform(put(ApiPaths.V1_CATEGORIAS + "/1")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isBadRequest());
    }

    @Test
    public void deveExcluirCategoriaComSucesso() throws Exception {
        when(categoriaService.excluir(1L)).thenReturn(true);

        mockMvc.perform(delete(ApiPaths.V1_CATEGORIAS + "/1"))
                .andExpect(status().isNoContent());

        verify(categoriaService).excluir(1L);
    }

    @Test
    public void deveRetornar404AoExcluirCategoriaInexistente() throws Exception {
        when(categoriaService.excluir(999L)).thenReturn(false);

        mockMvc.perform(delete(ApiPaths.V1_CATEGORIAS + "/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Categoria não encontrada: 999"));
    }

    @Test
    public void deveRetornar400AoExcluirCategoriaComVinculos() throws Exception {
        when(categoriaService.excluir(1L)).thenThrow(new DataIntegrityViolationException("FK"));

        mockMvc.perform(delete(ApiPaths.V1_CATEGORIAS + "/1"))
                .andExpect(status().isBadRequest());
    }
}
