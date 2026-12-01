package com.codigovermelho.atendimento.negocio.aplicacao;

import com.codigovermelho.atendimento.negocio.aplicacao.port.CriarRequisicaoPort;
import com.codigovermelho.atendimento.negocio.dominio.ComponenteSanguineo;
import com.codigovermelho.atendimento.negocio.dominio.Requisicao;
import com.codigovermelho.atendimento.negocio.dominio.StatusRequisicao;
import com.codigovermelho.atendimento.negocio.dominio.TipoSanguineo;
import com.codigovermelho.atendimento.negocio.dominio.Urgencia;
import com.codigovermelho.atendimento.negocio.dominio.Volume;

import java.util.Objects;

public final class EmitirRequisicao {
    private final CriarRequisicaoPort requisicoes;

    public EmitirRequisicao(CriarRequisicaoPort requisicoes) {
        this.requisicoes = Objects.requireNonNull(requisicoes);
    }

    public Requisicao executar(Comando comando) {
        Objects.requireNonNull(comando, "Comando e obrigatorio");
        Requisicao requisicao = new Requisicao(null, null, comando.instituicaoSolicitanteId(),
                comando.tipoSanguineo(), comando.componente(), new Volume(comando.volume()),
                comando.urgencia(), comando.observacoes(), null, StatusRequisicao.PENDENTE, null);
        return requisicoes.criar(requisicao);
    }

    public record Comando(Long instituicaoSolicitanteId, TipoSanguineo tipoSanguineo,
                          ComponenteSanguineo componente, int volume, Urgencia urgencia,
                          String observacoes) {
        public Comando {
            Objects.requireNonNull(instituicaoSolicitanteId, "Instituicao solicitante e obrigatoria");
            Objects.requireNonNull(tipoSanguineo, "Tipo sanguineo e obrigatorio");
            Objects.requireNonNull(componente, "Componente e obrigatorio");
            Objects.requireNonNull(urgencia, "Urgencia e obrigatoria");
            if (volume <= 0) {
                throw new IllegalArgumentException("Volume deve ser maior que zero");
            }
        }
    }
}
