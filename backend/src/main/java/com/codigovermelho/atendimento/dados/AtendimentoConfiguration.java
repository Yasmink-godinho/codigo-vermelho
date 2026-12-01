package com.codigovermelho.atendimento.dados;

import com.codigovermelho.atendimento.negocio.aplicacao.AtenderRequisicao;
import com.codigovermelho.atendimento.negocio.aplicacao.EmitirRequisicao;
import com.codigovermelho.atendimento.negocio.aplicacao.port.CalcularRotaPort;
import com.codigovermelho.atendimento.negocio.aplicacao.port.CriarRequisicaoPort;
import com.codigovermelho.atendimento.negocio.aplicacao.port.RegistrarTransferenciaPort;
import com.codigovermelho.atendimento.negocio.aplicacao.port.RequisicaoPort;
import com.codigovermelho.atendimento.negocio.aplicacao.port.ReservarEstoquePort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AtendimentoConfiguration {
    @Bean
    EmitirRequisicao emitirRequisicao(CriarRequisicaoPort requisicoes) {
        return new EmitirRequisicao(requisicoes);
    }

    @Bean
    AtenderRequisicao atenderRequisicao(RequisicaoPort requisicoes, CalcularRotaPort roteirizacao,
                                        ReservarEstoquePort estoque, RegistrarTransferenciaPort transferencias) {
        return new AtenderRequisicao(requisicoes, roteirizacao, estoque, transferencias);
    }
}
