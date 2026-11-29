package com.guilhermepagio.aureus.backend.controller;

import java.util.List;
import java.util.Optional;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.guilhermepagio.aureus.backend.domain.dto.ContaRequestDTO;
import com.guilhermepagio.aureus.backend.domain.dto.ContaResponseDTO;
import com.guilhermepagio.aureus.backend.exception.ResourceNotFoundException;
import com.guilhermepagio.aureus.backend.idempotency.IdempotencyService;
import com.guilhermepagio.aureus.backend.service.ContaService;

@RestController
@RequestMapping(ApiPaths.V1_CONTAS)
public class ContaController extends AbstractIdempotentCrudController<ContaRequestDTO, ContaResponseDTO> {

    private final ContaService contaService;

    public ContaController(final ContaService contaService, final IdempotencyService idempotencyService) {
        super(idempotencyService, ApiPaths.V1_CONTAS, "Conta", "Conta não encontrada");
        this.contaService = contaService;
    }

    @GetMapping("/{id}")
    public ResponseEntity<ContaResponseDTO> buscarPorId(final @PathVariable Long id) {
        return contaService.buscarPorId(id)
                .map(ResponseEntity::ok)
                .orElseThrow(() -> new ResourceNotFoundException("Conta não encontrada: " + id));
    }

    @Override
    protected List<ContaResponseDTO> doListar() {
        return contaService.listar();
    }

    @Override
    protected Optional<ContaResponseDTO> doBuscarPorId(final Long id) {
        return contaService.buscarPorId(id);
    }

    @Override
    protected ContaResponseDTO doCriar(final ContaRequestDTO dto) {
        return contaService.criar(dto);
    }

    @Override
    protected ContaResponseDTO doAtualizar(final Long id, final ContaRequestDTO dto) {
        return contaService.atualizar(id, dto);
    }

    @Override
    protected boolean doExcluir(final Long id) {
        return contaService.excluir(id);
    }

    @Override
    protected Long extractId(final ContaResponseDTO response) {
        return response.id();
    }
}
