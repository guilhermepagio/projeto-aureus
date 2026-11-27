package com.guilhermepagio.aureus.backend.service;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.guilhermepagio.aureus.backend.domain.Conta;
import com.guilhermepagio.aureus.backend.domain.dto.ContaRequestDTO;
import com.guilhermepagio.aureus.backend.domain.dto.ContaResponseDTO;
import com.guilhermepagio.aureus.backend.exception.ResourceNotFoundException;
import com.guilhermepagio.aureus.backend.repository.ContaRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class ContaService {

    private final ContaRepository contaRepository;

    @Transactional(readOnly = true)
    public List<ContaResponseDTO> listar() {
        return contaRepository.findAll().stream()
                .map(ContaResponseDTO::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public Optional<ContaResponseDTO> buscarPorId(final Long id) {
        return contaRepository.findById(id).map(ContaResponseDTO::fromEntity);
    }

    @Transactional
    public ContaResponseDTO criar(final ContaRequestDTO dto) {
        final Conta conta = new Conta();
        conta.setDescricao(dto.descricao());
        conta.setObservacoes(dto.observacoes());
        final Conta salva = contaRepository.save(conta);
        final Long idSalvo = salva.getId();
        TransactionAfterCommitExecutor.executeAfterCommit(() ->
                log.info("Operação de cadastro concluída: entidade=Conta operacao=CRIAR id={}", idSalvo));
        return ContaResponseDTO.fromEntity(salva);
    }

    @Transactional
    public ContaResponseDTO atualizar(final Long id, final ContaRequestDTO dto) {
        final Conta conta = contaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Conta não encontrada: " + id));
        conta.setDescricao(dto.descricao());
        conta.setObservacoes(dto.observacoes());
        final Conta salva = contaRepository.save(conta);
        final Long idSalvo = salva.getId();
        TransactionAfterCommitExecutor.executeAfterCommit(() ->
                log.info("Operação de cadastro concluída: entidade=Conta operacao=ATUALIZAR id={}", idSalvo));
        return ContaResponseDTO.fromEntity(salva);
    }

    @Transactional
    public boolean excluir(final Long id) {
        if (!contaRepository.existsById(id)) {
            return false;
        }
        contaRepository.deleteById(id);
        contaRepository.flush();
        TransactionAfterCommitExecutor.executeAfterCommit(() ->
                log.info("Operação de cadastro concluída: entidade=Conta operacao=EXCLUIR id={}", id));
        return true;
    }
}
