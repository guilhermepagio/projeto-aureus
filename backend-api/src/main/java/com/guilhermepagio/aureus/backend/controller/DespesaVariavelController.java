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

import com.guilhermepagio.aureus.backend.domain.dto.DespesaVariavelRequestDTO;
import com.guilhermepagio.aureus.backend.domain.dto.DespesaVariavelResponseDTO;
import com.guilhermepagio.aureus.backend.idempotency.IdempotencyKeySupport;
import com.guilhermepagio.aureus.backend.idempotency.IdempotencyService;
import com.guilhermepagio.aureus.backend.service.DespesaVariavelService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping(ApiPaths.V1_DESPESAS_VARIAVEIS)
@RequiredArgsConstructor
public class DespesaVariavelController {

    private final DespesaVariavelService despesaVariavelService;
    private final IdempotencyService idempotencyService;

    @GetMapping
    public List<DespesaVariavelResponseDTO> listar() {
        return despesaVariavelService.listar();
    }

    @PostMapping
    public ResponseEntity<DespesaVariavelResponseDTO> criar(
            final @RequestHeader(IdempotencyKeySupport.IDEMPOTENCY_KEY_HEADER) String idempotencyKey,
            final @Valid @RequestBody DespesaVariavelRequestDTO dto) {
        final String normalizedKey = IdempotencyKeySupport.validateAndNormalize(idempotencyKey);
        return ResponseEntity.ok(idempotencyService.execute(
                HttpMethod.POST.name(),
                ApiPaths.V1_DESPESAS_VARIAVEIS,
                normalizedKey,
                dto,
                "DespesaVariavel",
                () -> despesaVariavelService.criar(dto),
                DespesaVariavelResponseDTO::id,
                despesaVariavelService::buscarPorId
        ));
    }

    @PutMapping("/{id}")
    public ResponseEntity<DespesaVariavelResponseDTO> atualizar(final @PathVariable Long id, final @Valid @RequestBody DespesaVariavelRequestDTO dto) {
        return ResponseEntity.ok(despesaVariavelService.atualizar(id, dto));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(final @PathVariable Long id) {
        final boolean excluido = despesaVariavelService.excluir(id);
        if (!excluido) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.noContent().build();
    }
}
