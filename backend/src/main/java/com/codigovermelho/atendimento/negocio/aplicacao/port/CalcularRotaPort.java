package com.codigovermelho.atendimento.negocio.aplicacao.port;

import java.time.LocalDateTime;
import java.util.List;

public interface CalcularRotaPort {
    Rota calcular(Long origemId, Long destinoId);

    record Rota(boolean encontrada, List<String> nomesInstituicoes, double distanciaKm,
                LocalDateTime previsaoChegada, String mensagem) {
        public Rota {
            nomesInstituicoes = List.copyOf(nomesInstituicoes);
        }
    }
}
