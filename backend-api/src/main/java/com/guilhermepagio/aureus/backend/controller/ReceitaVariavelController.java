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

import com.guilhermepagio.aureus.backend.domain.dto.ReceitaVariavelRequestDTO;
import com.guilhermepagio.aureus.backend.domain.dto.ReceitaVariavelResponseDTO;
import com.guilhermepagio.aureus.backend.idempotency.IdempotencyKeySupport;
import com.guilhermepagio.aureus.backend.idempotency.IdempotencyService;
import com.guilhermepagio.aureus.backend.service.ReceitaVariavelService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping(ApiPaths.V1_RECEITAS_VARIAVEIS)
@RequiredArgsConstructor
public class ReceitaVariavelController {

    private final ReceitaVariavelService receitaVariavelService;
    private final IdempotencyService idempotencyService;

    @GetMapping
    public List<ReceitaVariavelResponseDTO> listar() {
        return receitaVariavelService.listar();
    }

    @PostMapping
    public ResponseEntity<ReceitaVariavelResponseDTO> criar(
            final @RequestHeader(IdempotencyKeySupport.IDEMPOTENCY_KEY_HEADER) String idempotencyKey,
            final @Valid @RequestBody ReceitaVariavelRequestDTO dto) {
        final String normalizedKey = IdempotencyKeySupport.validateAndNormalize(idempotencyKey);
        return ResponseEntity.ok(idempotencyService.execute(
                HttpMethod.POST.name(),
                ApiPaths.V1_RECEITAS_VARIAVEIS,
                normalizedKey,
                dto,
                "ReceitaVariavel",
                () -> receitaVariavelService.criar(dto),
                ReceitaVariavelResponseDTO::id,
                receitaVariavelService::buscarPorId
        ));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ReceitaVariavelResponseDTO> atualizar(final @PathVariable Long id, final @Valid @RequestBody ReceitaVariavelRequestDTO dto) {
        return ResponseEntity.ok(receitaVariavelService.atualizar(id, dto));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(final @PathVariable Long id) {
        final boolean excluido = receitaVariavelService.excluir(id);
        if (!excluido) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.noContent().build();
    }
}
