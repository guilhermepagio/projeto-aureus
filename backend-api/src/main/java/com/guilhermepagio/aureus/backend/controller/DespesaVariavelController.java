package com.guilhermepagio.aureus.backend.controller;

import java.util.List;
import java.util.Optional;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.guilhermepagio.aureus.backend.domain.dto.DespesaVariavelRequestDTO;
import com.guilhermepagio.aureus.backend.domain.dto.DespesaVariavelResponseDTO;
import com.guilhermepagio.aureus.backend.idempotency.IdempotencyService;
import com.guilhermepagio.aureus.backend.service.DespesaVariavelService;

@RestController
@RequestMapping(ApiPaths.V1_DESPESAS_VARIAVEIS)
public class DespesaVariavelController extends AbstractIdempotentCrudController<DespesaVariavelRequestDTO, DespesaVariavelResponseDTO> {

    private final DespesaVariavelService despesaVariavelService;

    public DespesaVariavelController(final DespesaVariavelService despesaVariavelService, final IdempotencyService idempotencyService) {
        super(idempotencyService, ApiPaths.V1_DESPESAS_VARIAVEIS, "DespesaVariavel", "Despesa variável não encontrada");
        this.despesaVariavelService = despesaVariavelService;
    }

    @Override
    protected List<DespesaVariavelResponseDTO> doListar() {
        return despesaVariavelService.listar();
    }

    @Override
    protected Optional<DespesaVariavelResponseDTO> doBuscarPorId(final Long id) {
        return despesaVariavelService.buscarPorId(id);
    }

    @Override
    protected DespesaVariavelResponseDTO doCriar(final DespesaVariavelRequestDTO dto) {
        return despesaVariavelService.criar(dto);
    }

    @Override
    protected DespesaVariavelResponseDTO doAtualizar(final Long id, final DespesaVariavelRequestDTO dto) {
        return despesaVariavelService.atualizar(id, dto);
    }

    @Override
    protected boolean doExcluir(final Long id) {
        return despesaVariavelService.excluir(id);
    }

    @Override
    protected Long extractId(final DespesaVariavelResponseDTO response) {
        return response.id();
    }
}
