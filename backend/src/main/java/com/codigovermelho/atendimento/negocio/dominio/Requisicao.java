package com.codigovermelho.atendimento.negocio.dominio;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Objects;

public final class Requisicao {
    private final Long id;
    private final String codigo;
    private final Long instituicaoSolicitanteId;
    private final TipoSanguineo tipoSanguineo;
    private final ComponenteSanguineo componente;
    private final Volume volume;
    private final Urgencia urgencia;
    private final String observacoes;
    private final LocalDateTime criadaEm;
    private StatusRequisicao status;
    private Alocacao alocacao;

    public Requisicao(Long id, String codigo, Long instituicaoSolicitanteId,
                      TipoSanguineo tipoSanguineo, ComponenteSanguineo componente, Volume volume,
                      Urgencia urgencia, String observacoes, LocalDateTime criadaEm,
                      StatusRequisicao status, Alocacao alocacao) {
        this.id = id;
        this.codigo = codigo;
        this.instituicaoSolicitanteId = Objects.requireNonNull(instituicaoSolicitanteId,
                "Instituicao solicitante e obrigatoria");
        this.tipoSanguineo = Objects.requireNonNull(tipoSanguineo, "Tipo sanguineo e obrigatorio");
        this.componente = Objects.requireNonNull(componente, "Componente e obrigatorio");
        this.volume = Objects.requireNonNull(volume, "Volume e obrigatorio");
        this.urgencia = Objects.requireNonNull(urgencia, "Urgencia e obrigatoria");
        this.observacoes = observacoes;
        this.criadaEm = criadaEm;
        this.status = Objects.requireNonNull(status, "Status e obrigatorio");
        this.alocacao = alocacao;
    }

    public void validarAlocacao(TipoSanguineo doador, ComponenteSanguineo tipoComponente, Volume quantidade) {
        exigirAberta();
        Objects.requireNonNull(doador, "Tipo sanguineo doador e obrigatorio");
        Objects.requireNonNull(tipoComponente, "Componente e obrigatorio");
        Objects.requireNonNull(quantidade, "Quantidade e obrigatoria");
        if (componente != tipoComponente || !CompatibilidadeSanguinea.compativel(doador, tipoSanguineo)) {
            throw new IllegalArgumentException("Alocacao incompativel com a requisicao");
        }
        if (!quantidade.equals(volume)) {
            throw new IllegalArgumentException("A quantidade transferida deve corresponder ao volume integral da requisicao.");
        }
    }

    public void atender(Alocacao alocacao, LocalDate hoje) {
        Objects.requireNonNull(alocacao, "Alocacao e obrigatoria");
        Objects.requireNonNull(hoje, "Data de validacao e obrigatoria");
        validarAlocacao(alocacao.tipoDoador(), alocacao.componente(), alocacao.volume());
        int reservado = 0;
        for (Alocacao.LoteReservado lote : alocacao.lotes()) {
            if (lote.validade().isBefore(hoje)) {
                throw new IllegalArgumentException("Lote vencido nao pode atender a requisicao");
            }
            reservado = Math.addExact(reservado, lote.volume().quantidade());
        }
        if (reservado != volume.quantidade()) {
            throw new IllegalArgumentException("A alocacao deve cobrir exatamente o volume da requisicao");
        }
        this.alocacao = alocacao;
        this.status = StatusRequisicao.ATENDIDA;
    }

    public void alterarStatus(StatusRequisicao novoStatus) {
        Objects.requireNonNull(novoStatus, "Status e obrigatorio");
        if (!status.podeTransicionarPara(novoStatus)) {
            throw new IllegalArgumentException("Transicao de status invalida: " + status + " -> " + novoStatus);
        }
        this.status = novoStatus;
    }

    private void exigirAberta() {
        if (!status.podeSerAtendida()) {
            throw new IllegalArgumentException("Requisicao nao pode ser atendida no status " + status + ".");
        }
    }

    public Long id() { return id; }
    public String codigo() { return codigo; }
    public Long instituicaoSolicitanteId() { return instituicaoSolicitanteId; }
    public TipoSanguineo tipoSanguineo() { return tipoSanguineo; }
    public ComponenteSanguineo componente() { return componente; }
    public Volume volume() { return volume; }
    public Urgencia urgencia() { return urgencia; }
    public String observacoes() { return observacoes; }
    public LocalDateTime criadaEm() { return criadaEm; }
    public StatusRequisicao status() { return status; }
    public Alocacao alocacao() { return alocacao; }
}
