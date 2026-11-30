package com.codigovermelho.atendimento.dados;

import com.codigovermelho.atendimento.negocio.aplicacao.port.RequisicaoPort;
import com.codigovermelho.atendimento.negocio.aplicacao.port.CriarRequisicaoPort;
import com.codigovermelho.atendimento.negocio.dominio.Requisicao;
import com.codigovermelho.atendimento.negocio.dominio.StatusRequisicao;
import com.codigovermelho.repositories.InstituicaoRepository;
import com.codigovermelho.repositories.RequisicaoRepository;
import org.springframework.stereotype.Component;

import java.util.NoSuchElementException;

@Component
public class RequisicaoPortAdapter implements RequisicaoPort, CriarRequisicaoPort {
    private final RequisicaoRepository repository;
    private final InstituicaoRepository instituicoes;

    public RequisicaoPortAdapter(RequisicaoRepository repository, InstituicaoRepository instituicoes) {
        this.repository = repository;
        this.instituicoes = instituicoes;
    }

    @Override
    public Requisicao criar(Requisicao requisicao) {
        var instituicao = instituicoes.findById(requisicao.instituicaoSolicitanteId())
                .orElseThrow(() -> new NoSuchElementException(
                        "Instituicao nao encontrada: " + requisicao.instituicaoSolicitanteId()));
        return RequisicaoMapper.paraDominio(repository.save(RequisicaoMapper.paraEntidade(requisicao, instituicao)));
    }

    @Override
    public Requisicao buscarParaAtualizacao(Long id) {
        return repository.buscarPorIdComBloqueio(id)
                .map(RequisicaoMapper::paraDominio)
                .orElseThrow(() -> new NoSuchElementException("Requisicao nao encontrada: " + id));
    }

    @Override
    public void salvar(Requisicao requisicao) {
        com.codigovermelho.models.Requisicao entidade = repository.findById(requisicao.id())
                .orElseThrow(() -> new NoSuchElementException("Requisicao nao encontrada: " + requisicao.id()));
        StatusRequisicao atual = StatusRequisicao.valueOf(entidade.getStatus().name());
        if (atual != requisicao.status()) {
            if (requisicao.status() == StatusRequisicao.ATENDIDA) {
                entidade.marcarAtendida();
            } else {
                entidade.alterarStatus(com.codigovermelho.models.enums.StatusRequisicao.valueOf(requisicao.status().name()));
            }
        }
        repository.save(entidade);
    }
}
