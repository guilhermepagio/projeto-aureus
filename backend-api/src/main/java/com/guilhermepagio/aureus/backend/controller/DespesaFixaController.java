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

import com.guilhermepagio.aureus.backend.domain.dto.DespesaFixaRequestDTO;
import com.guilhermepagio.aureus.backend.domain.dto.DespesaFixaResponseDTO;
import com.guilhermepagio.aureus.backend.idempotency.IdempotencyKeySupport;
import com.guilhermepagio.aureus.backend.idempotency.IdempotencyService;
import com.guilhermepagio.aureus.backend.service.DespesaFixaService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping(ApiPaths.V1_DESPESAS_FIXAS)
@RequiredArgsConstructor
public class DespesaFixaController {

    private final DespesaFixaService despesaFixaService;
    private final IdempotencyService idempotencyService;

    @GetMapping
    public List<DespesaFixaResponseDTO> listar() {
        return despesaFixaService.listar();
    }

    @PostMapping
    public ResponseEntity<DespesaFixaResponseDTO> criar(
            final @RequestHeader(IdempotencyKeySupport.IDEMPOTENCY_KEY_HEADER) String idempotencyKey,
            final @Valid @RequestBody DespesaFixaRequestDTO dto) {
        final String normalizedKey = IdempotencyKeySupport.validateAndNormalize(idempotencyKey);
        return ResponseEntity.ok(idempotencyService.execute(
                HttpMethod.POST.name(),
                ApiPaths.V1_DESPESAS_FIXAS,
                normalizedKey,
                dto,
                "DespesaFixa",
                () -> despesaFixaService.criar(dto),
                DespesaFixaResponseDTO::id,
                despesaFixaService::buscarPorId
        ));
    }

    @PutMapping("/{id}")
    public ResponseEntity<DespesaFixaResponseDTO> atualizar(final @PathVariable Long id, final @Valid @RequestBody DespesaFixaRequestDTO dto) {
        return ResponseEntity.ok(despesaFixaService.atualizar(id, dto));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(final @PathVariable Long id) {
        final boolean excluido = despesaFixaService.excluir(id);
        if (!excluido) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.noContent().build();
    }
}
