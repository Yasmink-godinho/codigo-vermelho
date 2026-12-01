package com.codigovermelho.atendimento.dados;

import com.codigovermelho.atendimento.negocio.aplicacao.port.CalcularRotaPort.Rota;
import com.codigovermelho.atendimento.negocio.aplicacao.port.RegistrarTransferenciaPort;
import com.codigovermelho.atendimento.negocio.dominio.ComponenteSanguineo;
import com.codigovermelho.atendimento.negocio.dominio.Requisicao;
import com.codigovermelho.atendimento.negocio.dominio.TipoSanguineo;
import com.codigovermelho.atendimento.negocio.dominio.Volume;
import com.codigovermelho.models.Instituicao;
import com.codigovermelho.models.Transferencia;
import com.codigovermelho.models.enums.TipoComponente;
import com.codigovermelho.repositories.InstituicaoRepository;
import com.codigovermelho.repositories.RequisicaoRepository;
import com.codigovermelho.repositories.TransferenciaRepository;
import org.springframework.stereotype.Component;

import java.util.NoSuchElementException;
import java.util.stream.Collectors;

@Component
public class RegistrarTransferenciaAdapter implements RegistrarTransferenciaPort {
    private final InstituicaoRepository instituicoes;
    private final RequisicaoRepository requisicoes;
    private final TransferenciaRepository transferencias;

    public RegistrarTransferenciaAdapter(InstituicaoRepository instituicoes, RequisicaoRepository requisicoes,
                                         TransferenciaRepository transferencias) {
        this.instituicoes = instituicoes;
        this.requisicoes = requisicoes;
        this.transferencias = transferencias;
    }

    @Override
    public Long registrar(Long origemId, Long destinoId, Requisicao requisicao, TipoSanguineo tipoDoador,
                          ComponenteSanguineo componente, Volume volume, Rota rota) {
        Instituicao origem = instituicoes.findById(origemId)
                .orElseThrow(() -> new NoSuchElementException("Instituicao nao encontrada: " + origemId));
        Instituicao destino = instituicoes.findById(destinoId)
                .orElseThrow(() -> new NoSuchElementException("Instituicao nao encontrada: " + destinoId));
        com.codigovermelho.models.Requisicao entidade = requisicoes.findById(requisicao.id())
                .orElseThrow(() -> new NoSuchElementException("Requisicao nao encontrada: " + requisicao.id()));
        String percurso = rota.nomesInstituicoes().stream().collect(Collectors.joining(" -> "));
        Transferencia transferencia = new Transferencia(origem, destino, entidade,
                com.codigovermelho.models.enums.TipoSanguineo.valueOf(tipoDoador.name()),
                TipoComponente.valueOf(componente.name()),
                volume.quantidade(), percurso, rota.distanciaKm(), rota.previsaoChegada());
        return transferencias.save(transferencia).getId();
    }
}
