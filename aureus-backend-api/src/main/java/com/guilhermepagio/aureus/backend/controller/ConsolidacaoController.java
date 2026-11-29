package com.guilhermepagio.aureus.backend.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.guilhermepagio.aureus.backend.domain.dto.ConsolidacaoPorContaDTO;
import com.guilhermepagio.aureus.backend.domain.dto.ConsolidacaoPorCategoriaDTO;
import com.guilhermepagio.aureus.backend.service.ConsolidacaoService;

import jakarta.validation.constraints.Pattern;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping(ApiPaths.V1_CONSOLIDACAO)
@Validated
@RequiredArgsConstructor
public class ConsolidacaoController {

    private static final String MES_ANO_REGEX = "^\\d{4}-(0[1-9]|1[0-2])$";

    private final ConsolidacaoService consolidacaoService;

    @GetMapping(ApiPaths.SUBPATH_POR_CONTA)
    public ResponseEntity<ConsolidacaoPorContaDTO> getPorConta(
            @RequestParam @Pattern(regexp = MES_ANO_REGEX, message = "Formato de data inválido. Use YYYY-MM") final String mesAno,
            @AuthenticationPrincipal final String usuarioId) {
        if (usuarioId == null) {
            return ResponseEntity.status(401).build();
        }
        final ConsolidacaoPorContaDTO dto = consolidacaoService.calcularConsolidacaoPorConta(usuarioId, mesAno);
        return ResponseEntity.ok(dto);
    }

    @GetMapping(ApiPaths.SUBPATH_POR_CATEGORIA)
    public ResponseEntity<ConsolidacaoPorCategoriaDTO> getPorCategoria(
            @RequestParam @Pattern(regexp = MES_ANO_REGEX, message = "Formato de data inválido. Use YYYY-MM") final String mesAno,
            @AuthenticationPrincipal final String usuarioId) {
        if (usuarioId == null) {
            return ResponseEntity.status(401).build();
        }
        final ConsolidacaoPorCategoriaDTO dto = consolidacaoService.calcularConsolidacaoPorCategoria(usuarioId, mesAno);
        return ResponseEntity.ok(dto);
    }
}
