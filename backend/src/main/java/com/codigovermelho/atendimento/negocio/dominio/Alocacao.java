package com.codigovermelho.atendimento.negocio.dominio;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

public record Alocacao(
        TipoSanguineo tipoDoador,
        ComponenteSanguineo componente,
        Volume volume,
        List<LoteReservado> lotes
) {
    public Alocacao {
        Objects.requireNonNull(tipoDoador, "Tipo sanguineo doador e obrigatorio");
        Objects.requireNonNull(componente, "Componente e obrigatorio");
        Objects.requireNonNull(volume, "Volume e obrigatorio");
        lotes = List.copyOf(Objects.requireNonNull(lotes, "Lotes reservados sao obrigatorios"));
    }

    public record LoteReservado(Long loteId, Volume volume, LocalDate validade) {
        public LoteReservado {
            Objects.requireNonNull(loteId, "Identificador do lote e obrigatorio");
            Objects.requireNonNull(volume, "Volume reservado e obrigatorio");
            Objects.requireNonNull(validade, "Validade do lote e obrigatoria");
        }
    }
}
