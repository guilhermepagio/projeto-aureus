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

import com.guilhermepagio.aureus.backend.domain.dto.ContaRequestDTO;
import com.guilhermepagio.aureus.backend.domain.dto.ContaResponseDTO;
import com.guilhermepagio.aureus.backend.exception.ResourceNotFoundException;
import com.guilhermepagio.aureus.backend.idempotency.IdempotencyKeySupport;
import com.guilhermepagio.aureus.backend.idempotency.IdempotencyService;
import com.guilhermepagio.aureus.backend.service.ContaService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping(ApiPaths.V1_CONTAS)
@RequiredArgsConstructor
public class ContaController {

    private final ContaService contaService;
    private final IdempotencyService idempotencyService;

    @GetMapping
    public List<ContaResponseDTO> listar() {
        return contaService.listar();
    }

    @GetMapping("/{id}")
    public ResponseEntity<ContaResponseDTO> buscarPorId(final @PathVariable Long id) {
        return contaService.buscarPorId(id)
                .map(ResponseEntity::ok)
                .orElseThrow(() -> new ResourceNotFoundException("Conta não encontrada: " + id));
    }

    @PostMapping
    public ContaResponseDTO criar(
            final @RequestHeader(IdempotencyKeySupport.IDEMPOTENCY_KEY_HEADER) String idempotencyKey,
            final @Valid @RequestBody ContaRequestDTO dto) {
        final String normalizedKey = IdempotencyKeySupport.validateAndNormalize(idempotencyKey);
        return idempotencyService.execute(
                HttpMethod.POST.name(),
                ApiPaths.V1_CONTAS,
                normalizedKey,
                dto,
                "Conta",
                () -> contaService.criar(dto),
                ContaResponseDTO::id,
                contaService::buscarPorId
        );
    }

    @PutMapping("/{id}")
    public ResponseEntity<ContaResponseDTO> atualizar(final @PathVariable Long id, final @Valid @RequestBody ContaRequestDTO dto) {
        return ResponseEntity.ok(contaService.atualizar(id, dto));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(final @PathVariable Long id) {
        final boolean excluido = contaService.excluir(id);
        if (!excluido) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.noContent().build();
    }
}
