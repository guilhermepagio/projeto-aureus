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

import com.guilhermepagio.aureus.backend.domain.dto.ReceitaFixaRequestDTO;
import com.guilhermepagio.aureus.backend.domain.dto.ReceitaFixaResponseDTO;
import com.guilhermepagio.aureus.backend.idempotency.IdempotencyKeySupport;
import com.guilhermepagio.aureus.backend.idempotency.IdempotencyService;
import com.guilhermepagio.aureus.backend.service.ReceitaFixaService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping(ApiPaths.V1_RECEITAS_FIXAS)
@RequiredArgsConstructor
public class ReceitaFixaController {

    private final ReceitaFixaService receitaFixaService;
    private final IdempotencyService idempotencyService;

    @GetMapping
    public List<ReceitaFixaResponseDTO> listar() {
        return receitaFixaService.listar();
    }

    @PostMapping
    public ResponseEntity<ReceitaFixaResponseDTO> criar(
            final @RequestHeader(IdempotencyKeySupport.IDEMPOTENCY_KEY_HEADER) String idempotencyKey,
            final @Valid @RequestBody ReceitaFixaRequestDTO dto) {
        final String normalizedKey = IdempotencyKeySupport.validateAndNormalize(idempotencyKey);
        return ResponseEntity.ok(idempotencyService.execute(
                HttpMethod.POST.name(),
                ApiPaths.V1_RECEITAS_FIXAS,
                normalizedKey,
                dto,
                "ReceitaFixa",
                () -> receitaFixaService.criar(dto),
                ReceitaFixaResponseDTO::id,
                receitaFixaService::buscarPorId
        ));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ReceitaFixaResponseDTO> atualizar(final @PathVariable Long id, final @Valid @RequestBody ReceitaFixaRequestDTO dto) {
        return ResponseEntity.ok(receitaFixaService.atualizar(id, dto));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(final @PathVariable Long id) {
        final boolean excluido = receitaFixaService.excluir(id);
        if (!excluido) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.noContent().build();
    }
}
