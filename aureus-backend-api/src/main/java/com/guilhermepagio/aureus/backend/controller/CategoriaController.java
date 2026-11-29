package com.guilhermepagio.aureus.backend.controller;

import java.util.List;
import java.util.Optional;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.guilhermepagio.aureus.backend.domain.dto.CategoriaRequestDTO;
import com.guilhermepagio.aureus.backend.domain.dto.CategoriaResponseDTO;
import com.guilhermepagio.aureus.backend.idempotency.IdempotencyService;
import com.guilhermepagio.aureus.backend.service.CategoriaService;

@RestController
@RequestMapping(ApiPaths.V1_CATEGORIAS)
public class CategoriaController extends AbstractIdempotentCrudController<CategoriaRequestDTO, CategoriaResponseDTO> {

    private final CategoriaService categoriaService;

    public CategoriaController(final CategoriaService categoriaService, final IdempotencyService idempotencyService) {
        super(idempotencyService, ApiPaths.V1_CATEGORIAS, "Categoria", "Categoria não encontrada");
        this.categoriaService = categoriaService;
    }

    @Override
    protected List<CategoriaResponseDTO> doListar() {
        return categoriaService.listar();
    }

    @Override
    protected Optional<CategoriaResponseDTO> doBuscarPorId(final Long id) {
        return categoriaService.buscarPorId(id);
    }

    @Override
    protected CategoriaResponseDTO doCriar(final CategoriaRequestDTO dto) {
        return categoriaService.criar(dto);
    }

    @Override
    protected CategoriaResponseDTO doAtualizar(final Long id, final CategoriaRequestDTO dto) {
        return categoriaService.atualizar(id, dto);
    }

    @Override
    protected boolean doExcluir(final Long id) {
        return categoriaService.excluir(id);
    }

    @Override
    protected Long extractId(final CategoriaResponseDTO response) {
        return response.id();
    }
}
