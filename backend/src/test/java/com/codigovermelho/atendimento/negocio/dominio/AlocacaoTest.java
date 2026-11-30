package com.codigovermelho.atendimento.negocio.dominio;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AlocacaoTest {
    @Test
    void copiaImutavelmenteOsLotesReservados() {
        List<Alocacao.LoteReservado> lotes = new ArrayList<>();
        lotes.add(new Alocacao.LoteReservado(10L, new Volume(3), LocalDate.now()));
        Alocacao alocacao = new Alocacao(TipoSanguineo.O_NEGATIVO,
                ComponenteSanguineo.CONCENTRADO_HEMACIAS, new Volume(3), lotes);

        lotes.clear();

        assertEquals(1, alocacao.lotes().size());
        assertThrows(UnsupportedOperationException.class, () -> alocacao.lotes().clear());
    }

    @Test
    void exigeOsDadosDeCadaLoteReservado() {
        assertThrows(NullPointerException.class,
                () -> new Alocacao.LoteReservado(null, new Volume(1), LocalDate.now()));
        assertThrows(NullPointerException.class,
                () -> new Alocacao.LoteReservado(10L, new Volume(1), null));
    }
}
