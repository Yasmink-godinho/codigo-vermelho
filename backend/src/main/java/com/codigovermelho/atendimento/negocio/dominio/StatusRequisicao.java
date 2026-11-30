package com.codigovermelho.atendimento.negocio.dominio;

public enum StatusRequisicao {
    PENDENTE,
    EM_ANALISE,
    APROVADA,
    RECUSADA,
    ATENDIDA;

    public boolean podeSerAtendida() {
        return this == PENDENTE || this == EM_ANALISE || this == APROVADA;
    }

    public boolean podeTransicionarPara(StatusRequisicao proximo) {
        return switch (this) {
            case PENDENTE -> proximo == EM_ANALISE || proximo == APROVADA || proximo == RECUSADA;
            case EM_ANALISE -> proximo == PENDENTE || proximo == APROVADA || proximo == RECUSADA;
            case APROVADA -> proximo == EM_ANALISE || proximo == RECUSADA;
            case RECUSADA, ATENDIDA -> false;
        };
    }
}
