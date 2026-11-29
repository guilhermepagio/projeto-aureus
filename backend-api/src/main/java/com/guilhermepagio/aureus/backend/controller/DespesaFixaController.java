package com.guilhermepagio.aureus.backend.controller;

import java.util.List;
import java.util.Optional;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.guilhermepagio.aureus.backend.domain.dto.DespesaFixaRequestDTO;
import com.guilhermepagio.aureus.backend.domain.dto.DespesaFixaResponseDTO;
import com.guilhermepagio.aureus.backend.idempotency.IdempotencyService;
import com.guilhermepagio.aureus.backend.service.DespesaFixaService;

@RestController
@RequestMapping(ApiPaths.V1_DESPESAS_FIXAS)
public class DespesaFixaController extends AbstractIdempotentCrudController<DespesaFixaRequestDTO, DespesaFixaResponseDTO> {

    private final DespesaFixaService despesaFixaService;

    public DespesaFixaController(final DespesaFixaService despesaFixaService, final IdempotencyService idempotencyService) {
        super(idempotencyService, ApiPaths.V1_DESPESAS_FIXAS, "DespesaFixa", "Despesa fixa não encontrada");
        this.despesaFixaService = despesaFixaService;
    }

    @Override
    protected List<DespesaFixaResponseDTO> doListar() {
        return despesaFixaService.listar();
    }

    @Override
    protected Optional<DespesaFixaResponseDTO> doBuscarPorId(final Long id) {
        return despesaFixaService.buscarPorId(id);
    }

    @Override
    protected DespesaFixaResponseDTO doCriar(final DespesaFixaRequestDTO dto) {
        return despesaFixaService.criar(dto);
    }

    @Override
    protected DespesaFixaResponseDTO doAtualizar(final Long id, final DespesaFixaRequestDTO dto) {
        return despesaFixaService.atualizar(id, dto);
    }

    @Override
    protected boolean doExcluir(final Long id) {
        return despesaFixaService.excluir(id);
    }

    @Override
    protected Long extractId(final DespesaFixaResponseDTO response) {
        return response.id();
    }
}
