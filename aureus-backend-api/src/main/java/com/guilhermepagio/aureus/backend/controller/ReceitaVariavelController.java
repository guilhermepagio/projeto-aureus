package com.guilhermepagio.aureus.backend.controller;

import java.util.List;
import java.util.Optional;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.guilhermepagio.aureus.backend.domain.dto.ReceitaVariavelRequestDTO;
import com.guilhermepagio.aureus.backend.domain.dto.ReceitaVariavelResponseDTO;
import com.guilhermepagio.aureus.backend.idempotency.IdempotencyService;
import com.guilhermepagio.aureus.backend.service.ReceitaVariavelService;

@RestController
@RequestMapping(ApiPaths.V1_RECEITAS_VARIAVEIS)
public class ReceitaVariavelController extends AbstractIdempotentCrudController<ReceitaVariavelRequestDTO, ReceitaVariavelResponseDTO> {

    private final ReceitaVariavelService receitaVariavelService;

    public ReceitaVariavelController(final ReceitaVariavelService receitaVariavelService, final IdempotencyService idempotencyService) {
        super(idempotencyService, ApiPaths.V1_RECEITAS_VARIAVEIS, "ReceitaVariavel", "Receita variável não encontrada");
        this.receitaVariavelService = receitaVariavelService;
    }

    @Override
    protected List<ReceitaVariavelResponseDTO> doListar() {
        return receitaVariavelService.listar();
    }

    @Override
    protected Optional<ReceitaVariavelResponseDTO> doBuscarPorId(final Long id) {
        return receitaVariavelService.buscarPorId(id);
    }

    @Override
    protected ReceitaVariavelResponseDTO doCriar(final ReceitaVariavelRequestDTO dto) {
        return receitaVariavelService.criar(dto);
    }

    @Override
    protected ReceitaVariavelResponseDTO doAtualizar(final Long id, final ReceitaVariavelRequestDTO dto) {
        return receitaVariavelService.atualizar(id, dto);
    }

    @Override
    protected boolean doExcluir(final Long id) {
        return receitaVariavelService.excluir(id);
    }

    @Override
    protected Long extractId(final ReceitaVariavelResponseDTO response) {
        return response.id();
    }
}
