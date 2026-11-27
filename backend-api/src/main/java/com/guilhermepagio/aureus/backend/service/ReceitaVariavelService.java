package com.guilhermepagio.aureus.backend.service;

import java.util.List;
import java.util.Optional;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.guilhermepagio.aureus.backend.domain.Categoria;
import com.guilhermepagio.aureus.backend.domain.Conta;
import com.guilhermepagio.aureus.backend.domain.ReceitaVariavel;
import com.guilhermepagio.aureus.backend.domain.dto.ReceitaVariavelRequestDTO;
import com.guilhermepagio.aureus.backend.domain.dto.ReceitaVariavelResponseDTO;
import com.guilhermepagio.aureus.backend.exception.ResourceNotFoundException;
import com.guilhermepagio.aureus.backend.repository.CategoriaRepository;
import com.guilhermepagio.aureus.backend.repository.ContaRepository;
import com.guilhermepagio.aureus.backend.repository.ReceitaVariavelRepository;
import com.guilhermepagio.aureus.backend.security.TenantContext;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class ReceitaVariavelService {

    private final ReceitaVariavelRepository receitaVariavelRepository;
    private final ContaRepository contaRepository;
    private final CategoriaRepository categoriaRepository;

    @Transactional(readOnly = true)
    public List<ReceitaVariavelResponseDTO> listar() {
        return receitaVariavelRepository.findAllByOrderByDescricaoAsc().stream()
                .map(ReceitaVariavelResponseDTO::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public Optional<ReceitaVariavelResponseDTO> buscarPorId(final Long id) {
        return receitaVariavelRepository.findById(id).map(ReceitaVariavelResponseDTO::fromEntity);
    }

    private void preencherDataFim(final ReceitaVariavel receitaVariavel) {
        if (receitaVariavel.getDataInicio() != null && receitaVariavel.getQuantidadeParcelas() != null && receitaVariavel.getQuantidadeParcelas() > 0) {
            receitaVariavel.setDataInicio(receitaVariavel.getDataInicio().withDayOfMonth(1));
            receitaVariavel.setDataFim(receitaVariavel.getUltimaParcela());
        } else {
            receitaVariavel.setDataFim(null);
        }
    }

    private Conta validarEObterConta(final Long contaId) {
        if (contaId == null) {
            throw new ResourceNotFoundException("Conta não encontrada: null");
        }
        final String ownerUsuarioId = contaRepository.findOwnerUsuarioId(contaId)
                .orElseThrow(() -> new ResourceNotFoundException("Conta não encontrada: " + contaId));
        final String currentTenant = TenantContext.getTenantId();
        if (currentTenant == null || !ownerUsuarioId.equals(currentTenant)) {
            log.warn("Rejeição de titularidade: entidade=ReceitaVariavel operacao=VALIDAR_CONTA contaId={} motivo=tenant_incompativel",
                    contaId);
            throw new AccessDeniedException("Acesso negado: a conta informada não pertence ao usuário autenticado");
        }
        return contaRepository.findById(contaId)
                .orElseThrow(() -> new ResourceNotFoundException("Conta não encontrada: " + contaId));
    }

    private Categoria validarEObterCategoria(final Long categoriaId) {
        if (categoriaId == null) {
            throw new ResourceNotFoundException("Categoria não encontrada: null");
        }
        final String ownerUsuarioId = categoriaRepository.findOwnerUsuarioId(categoriaId)
                .orElseThrow(() -> new ResourceNotFoundException("Categoria não encontrada: " + categoriaId));
        final String currentTenant = TenantContext.getTenantId();
        if (currentTenant == null || !ownerUsuarioId.equals(currentTenant)) {
            log.warn("Rejeição de titularidade: entidade=ReceitaVariavel operacao=VALIDAR_CATEGORIA categoriaId={} motivo=tenant_incompativel",
                    categoriaId);
            throw new AccessDeniedException("Acesso negado: a categoria informada não pertence ao usuário autenticado");
        }
        return categoriaRepository.findById(categoriaId)
                .orElseThrow(() -> new ResourceNotFoundException("Categoria não encontrada: " + categoriaId));
    }

    @Transactional
    public ReceitaVariavelResponseDTO criar(final ReceitaVariavelRequestDTO dto) {
        final Conta conta = validarEObterConta(dto.conta() != null ? dto.conta().id() : null);
        final Categoria categoria = validarEObterCategoria(dto.categoria() != null ? dto.categoria().id() : null);

        final ReceitaVariavel receita = new ReceitaVariavel();
        receita.setDescricao(dto.descricao());
        receita.setValorParcela(dto.valorParcela());
        receita.setQuantidadeParcelas(dto.quantidadeParcelas());
        receita.setDataInicio(dto.dataInicio());
        preencherDataFim(receita);
        receita.setConta(conta);
        receita.setCategoria(categoria);
        receita.setObservacoes(dto.observacoes());

        final ReceitaVariavel salva = receitaVariavelRepository.saveAndFlush(receita);
        final Long idSalvo = salva.getId();
        final Long contaId = conta.getId();
        final Long categoriaId = categoria.getId();
        TransactionAfterCommitExecutor.executeAfterCommit(() ->
                log.info("Operação financeira concluída: entidade=ReceitaVariavel operacao=CRIAR id={} contaId={} categoriaId={}",
                        idSalvo, contaId, categoriaId));
        return ReceitaVariavelResponseDTO.fromEntity(salva);
    }

    @Transactional
    public ReceitaVariavelResponseDTO atualizar(final Long id, final ReceitaVariavelRequestDTO dto) {
        final ReceitaVariavel existente = receitaVariavelRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Receita variável não encontrada: " + id));

        final Conta conta = validarEObterConta(dto.conta() != null ? dto.conta().id() : null);
        final Categoria categoria = validarEObterCategoria(dto.categoria() != null ? dto.categoria().id() : null);

        existente.setDescricao(dto.descricao());
        existente.setValorParcela(dto.valorParcela());
        existente.setQuantidadeParcelas(dto.quantidadeParcelas());
        existente.setDataInicio(dto.dataInicio());
        preencherDataFim(existente);
        existente.setConta(conta);
        existente.setCategoria(categoria);
        existente.setObservacoes(dto.observacoes());

        final ReceitaVariavel salva = receitaVariavelRepository.saveAndFlush(existente);
        final Long idSalvo = salva.getId();
        final Long contaId = conta.getId();
        final Long categoriaId = categoria.getId();
        TransactionAfterCommitExecutor.executeAfterCommit(() ->
                log.info("Operação financeira concluída: entidade=ReceitaVariavel operacao=ATUALIZAR id={} contaId={} categoriaId={}",
                        idSalvo, contaId, categoriaId));
        return ReceitaVariavelResponseDTO.fromEntity(salva);
    }

    @Transactional
    public boolean excluir(final Long id) {
        if (!receitaVariavelRepository.existsById(id)) {
            return false;
        }
        receitaVariavelRepository.deleteById(id);
        receitaVariavelRepository.flush();
        TransactionAfterCommitExecutor.executeAfterCommit(() ->
                log.info("Operação financeira concluída: entidade=ReceitaVariavel operacao=EXCLUIR id={}", id));
        return true;
    }
}
