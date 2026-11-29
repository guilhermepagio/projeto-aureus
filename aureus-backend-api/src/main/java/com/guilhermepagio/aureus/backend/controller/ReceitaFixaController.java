package com.guilhermepagio.aureus.backend.controller;

import java.util.List;
import java.util.Optional;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.guilhermepagio.aureus.backend.domain.dto.ReceitaFixaRequestDTO;
import com.guilhermepagio.aureus.backend.domain.dto.ReceitaFixaResponseDTO;
import com.guilhermepagio.aureus.backend.idempotency.IdempotencyService;
import com.guilhermepagio.aureus.backend.service.ReceitaFixaService;

@RestController
@RequestMapping(ApiPaths.V1_RECEITAS_FIXAS)
public class ReceitaFixaController extends AbstractIdempotentCrudController<ReceitaFixaRequestDTO, ReceitaFixaResponseDTO> {

    private final ReceitaFixaService receitaFixaService;

    public ReceitaFixaController(final ReceitaFixaService receitaFixaService, final IdempotencyService idempotencyService) {
        super(idempotencyService, ApiPaths.V1_RECEITAS_FIXAS, "ReceitaFixa", "Receita fixa não encontrada");
        this.receitaFixaService = receitaFixaService;
    }

    @Override
    protected List<ReceitaFixaResponseDTO> doListar() {
        return receitaFixaService.listar();
    }

    @Override
    protected Optional<ReceitaFixaResponseDTO> doBuscarPorId(final Long id) {
        return receitaFixaService.buscarPorId(id);
    }

    @Override
    protected ReceitaFixaResponseDTO doCriar(final ReceitaFixaRequestDTO dto) {
        return receitaFixaService.criar(dto);
    }

    @Override
    protected ReceitaFixaResponseDTO doAtualizar(final Long id, final ReceitaFixaRequestDTO dto) {
        return receitaFixaService.atualizar(id, dto);
    }

    @Override
    protected boolean doExcluir(final Long id) {
        return receitaFixaService.excluir(id);
    }

    @Override
    protected Long extractId(final ReceitaFixaResponseDTO response) {
        return response.id();
    }
}
