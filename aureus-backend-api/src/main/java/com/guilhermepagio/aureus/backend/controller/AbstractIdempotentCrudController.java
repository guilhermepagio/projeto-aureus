package com.guilhermepagio.aureus.backend.controller;

import java.util.List;
import java.util.Optional;

import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

import com.guilhermepagio.aureus.backend.exception.ResourceNotFoundException;
import com.guilhermepagio.aureus.backend.idempotency.IdempotencyKeySupport;
import com.guilhermepagio.aureus.backend.idempotency.IdempotencyService;

import jakarta.validation.Valid;

/**
 * Base compartilhada para controllers REST CRUD com criação idempotente e resposta 404 estruturada.
 */
public abstract class AbstractIdempotentCrudController<REQ, RES> {

    private final IdempotencyService idempotencyService;
    private final String basePath;
    private final String resourceName;
    private final String notFoundMessagePrefix;

    protected AbstractIdempotentCrudController(
            final IdempotencyService idempotencyService,
            final String basePath,
            final String resourceName,
            final String notFoundMessagePrefix) {
        this.idempotencyService = idempotencyService;
        this.basePath = basePath;
        this.resourceName = resourceName;
        this.notFoundMessagePrefix = notFoundMessagePrefix;
    }

    @GetMapping
    public List<RES> listar() {
        return doListar();
    }

    @PostMapping
    public ResponseEntity<RES> criar(
            final @RequestHeader(IdempotencyKeySupport.IDEMPOTENCY_KEY_HEADER) String idempotencyKey,
            final @Valid @RequestBody REQ dto) {
        final String normalizedKey = IdempotencyKeySupport.validateAndNormalize(idempotencyKey);
        return ResponseEntity.ok(idempotencyService.execute(
                HttpMethod.POST.name(),
                basePath,
                normalizedKey,
                dto,
                resourceName,
                () -> doCriar(dto),
                this::extractId,
                this::doBuscarPorId
        ));
    }

    @PutMapping("/{id}")
    public ResponseEntity<RES> atualizar(final @PathVariable Long id, final @Valid @RequestBody REQ dto) {
        return ResponseEntity.ok(doAtualizar(id, dto));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(final @PathVariable Long id) {
        if (!doExcluir(id)) {
            throw new ResourceNotFoundException(notFoundMessagePrefix + ": " + id);
        }
        return ResponseEntity.noContent().build();
    }

    protected abstract List<RES> doListar();

    protected abstract Optional<RES> doBuscarPorId(Long id);

    protected abstract RES doCriar(REQ dto);

    protected abstract RES doAtualizar(Long id, REQ dto);

    protected abstract boolean doExcluir(Long id);

    protected abstract Long extractId(RES response);
}
