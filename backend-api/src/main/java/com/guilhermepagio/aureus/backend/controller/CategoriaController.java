package com.guilhermepagio.aureus.backend.controller;

import java.util.List;

import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.guilhermepagio.aureus.backend.domain.dto.CategoriaRequestDTO;
import com.guilhermepagio.aureus.backend.domain.dto.CategoriaResponseDTO;
import com.guilhermepagio.aureus.backend.idempotency.IdempotencyKeySupport;
import com.guilhermepagio.aureus.backend.idempotency.IdempotencyService;
import com.guilhermepagio.aureus.backend.service.CategoriaService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping(ApiPaths.V1_CATEGORIAS)
@RequiredArgsConstructor
public class CategoriaController {

    private final CategoriaService categoriaService;
    private final IdempotencyService idempotencyService;

    @GetMapping
    public List<CategoriaResponseDTO> listar() {
        return categoriaService.listar();
    }

    @PostMapping
    public CategoriaResponseDTO criar(
            final @RequestHeader(IdempotencyKeySupport.IDEMPOTENCY_KEY_HEADER) String idempotencyKey,
            final @Valid @RequestBody CategoriaRequestDTO dto) {
        final String normalizedKey = IdempotencyKeySupport.validateAndNormalize(idempotencyKey);
        return idempotencyService.execute(
                HttpMethod.POST.name(),
                ApiPaths.V1_CATEGORIAS,
                normalizedKey,
                dto,
                "Categoria",
                () -> categoriaService.criar(dto),
                CategoriaResponseDTO::id,
                categoriaService::buscarPorId
        );
    }

    @PutMapping("/{id}")
    public ResponseEntity<CategoriaResponseDTO> atualizar(final @PathVariable Long id, final @Valid @RequestBody CategoriaRequestDTO dto) {
        return ResponseEntity.ok(categoriaService.atualizar(id, dto));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(final @PathVariable Long id) {
        final boolean excluido = categoriaService.excluir(id);
        if (!excluido) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.noContent().build();
    }
}
