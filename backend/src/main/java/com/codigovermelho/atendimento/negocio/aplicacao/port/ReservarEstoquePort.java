package com.codigovermelho.atendimento.negocio.aplicacao.port;

import com.codigovermelho.atendimento.negocio.dominio.Alocacao;
import com.codigovermelho.atendimento.negocio.dominio.ComponenteSanguineo;
import com.codigovermelho.atendimento.negocio.dominio.TipoSanguineo;
import com.codigovermelho.atendimento.negocio.dominio.Volume;

import java.util.List;

public interface ReservarEstoquePort {
    List<Alocacao.LoteReservado> reservar(Long instituicaoOrigemId, TipoSanguineo tipoDoador,
                                          TipoSanguineo tipoReceptor, ComponenteSanguineo componente, Volume volume);
}
