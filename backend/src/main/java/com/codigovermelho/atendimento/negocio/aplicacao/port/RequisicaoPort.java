package com.codigovermelho.atendimento.negocio.aplicacao.port;

import com.codigovermelho.atendimento.negocio.dominio.Requisicao;

public interface RequisicaoPort {
    Requisicao buscarParaAtualizacao(Long id);
    void salvar(Requisicao requisicao);
}
