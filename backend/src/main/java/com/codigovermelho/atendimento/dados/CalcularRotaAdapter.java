package com.codigovermelho.atendimento.dados;

import com.codigovermelho.atendimento.negocio.aplicacao.port.CalcularRotaPort;
import com.codigovermelho.atendimento.negocio.aplicacao.port.CalcularRotaPort.Rota;
import com.codigovermelho.services.RotaService;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
public class CalcularRotaAdapter implements CalcularRotaPort {
    private final RotaService rotaService;

    public CalcularRotaAdapter(RotaService rotaService) {
        this.rotaService = rotaService;
    }

    @Override
    public Rota calcular(Long origemId, Long destinoId) {
        var resultado = rotaService.calcularRota(origemId, destinoId);
        LocalDateTime chegada = LocalDateTime.now().plusMinutes(Math.round(resultado.tempoEstimadoMinutos()));
        return new Rota(resultado.rotaEncontrada(), resultado.nomesInstituicoes(),
                resultado.distanciaTotalKm(), chegada, resultado.mensagem());
    }
}
