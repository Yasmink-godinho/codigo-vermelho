package com.codigovermelho.atendimento.negocio.aplicacao.port;

import com.codigovermelho.atendimento.negocio.aplicacao.port.CalcularRotaPort.Rota;
import com.codigovermelho.atendimento.negocio.dominio.ComponenteSanguineo;
import com.codigovermelho.atendimento.negocio.dominio.Requisicao;
import com.codigovermelho.atendimento.negocio.dominio.TipoSanguineo;
import com.codigovermelho.atendimento.negocio.dominio.Volume;

public interface RegistrarTransferenciaPort {
    Long registrar(Long origemId, Long destinoId, Requisicao requisicao, TipoSanguineo tipoDoador,
                   ComponenteSanguineo componente, Volume volume, Rota rota);
}
