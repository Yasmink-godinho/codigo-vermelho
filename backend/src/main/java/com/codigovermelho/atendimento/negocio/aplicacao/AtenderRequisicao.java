package com.codigovermelho.atendimento.negocio.aplicacao;

import com.codigovermelho.atendimento.negocio.aplicacao.port.CalcularRotaPort;
import com.codigovermelho.atendimento.negocio.aplicacao.port.CalcularRotaPort.Rota;
import com.codigovermelho.atendimento.negocio.aplicacao.port.RegistrarTransferenciaPort;
import com.codigovermelho.atendimento.negocio.aplicacao.port.RequisicaoPort;
import com.codigovermelho.atendimento.negocio.aplicacao.port.ReservarEstoquePort;
import com.codigovermelho.atendimento.negocio.dominio.Alocacao;
import com.codigovermelho.atendimento.negocio.dominio.ComponenteSanguineo;
import com.codigovermelho.atendimento.negocio.dominio.Requisicao;
import com.codigovermelho.atendimento.negocio.dominio.TipoSanguineo;
import com.codigovermelho.atendimento.negocio.dominio.Volume;
import com.codigovermelho.exceptions.RegraDeNegocioException;

import java.time.LocalDate;
import java.util.Objects;

public final class AtenderRequisicao {
    private final RequisicaoPort requisicoes;
    private final CalcularRotaPort roteirizacao;
    private final ReservarEstoquePort estoque;
    private final RegistrarTransferenciaPort transferencias;

    public AtenderRequisicao(RequisicaoPort requisicoes, CalcularRotaPort roteirizacao,
                             ReservarEstoquePort estoque, RegistrarTransferenciaPort transferencias) {
        this.requisicoes = Objects.requireNonNull(requisicoes);
        this.roteirizacao = Objects.requireNonNull(roteirizacao);
        this.estoque = Objects.requireNonNull(estoque);
        this.transferencias = Objects.requireNonNull(transferencias);
    }

    public Long executar(Comando comando) {
        Objects.requireNonNull(comando, "Comando e obrigatorio");
        Requisicao requisicao = requisicoes.buscarParaAtualizacao(comando.requisicaoId());
        if (!requisicao.instituicaoSolicitanteId().equals(comando.destinoId())) {
            throw new IllegalArgumentException("A instituicao de destino deve ser a instituicao solicitante da requisicao.");
        }
        Volume volume = new Volume(comando.quantidade());
        requisicao.validarAlocacao(comando.tipoDoador(), comando.componente(), volume);

        Rota rota = roteirizacao.calcular(comando.origemId(), comando.destinoId());
        if (!rota.encontrada()) {
            throw new RegraDeNegocioException(rota.mensagem());
        }

        var lotes = estoque.reservar(comando.origemId(), comando.tipoDoador(),
                requisicao.tipoSanguineo(), comando.componente(), volume);
        Alocacao alocacao = new Alocacao(comando.tipoDoador(), comando.componente(), volume, lotes);
        requisicao.atender(alocacao, LocalDate.now());
        requisicoes.salvar(requisicao);
        return transferencias.registrar(comando.origemId(), comando.destinoId(), requisicao,
                comando.tipoDoador(), comando.componente(), volume, rota);
    }

    public record Comando(Long requisicaoId, Long origemId, Long destinoId, TipoSanguineo tipoDoador,
                          ComponenteSanguineo componente, int quantidade) {
        public Comando {
            Objects.requireNonNull(requisicaoId, "Requisicao e obrigatoria");
            Objects.requireNonNull(origemId, "Origem e obrigatoria");
            Objects.requireNonNull(destinoId, "Destino e obrigatorio");
            Objects.requireNonNull(tipoDoador, "Tipo sanguineo doador e obrigatorio");
            Objects.requireNonNull(componente, "Componente e obrigatorio");
            if (quantidade <= 0) {
                throw new IllegalArgumentException("Quantidade deve ser maior que zero");
            }
        }
    }
}
