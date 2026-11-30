package com.codigovermelho.atendimento.negocio.dominio;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class CompatibilidadeSanguineaTest {
    private static final TipoSanguineo[] TIPOS = {
            TipoSanguineo.O_NEGATIVO, TipoSanguineo.O_POSITIVO,
            TipoSanguineo.A_NEGATIVO, TipoSanguineo.A_POSITIVO,
            TipoSanguineo.B_NEGATIVO, TipoSanguineo.B_POSITIVO,
            TipoSanguineo.AB_NEGATIVO, TipoSanguineo.AB_POSITIVO
    };

    private static final String[] MATRIZ_DOADORES_POR_RECEPTOR = {
            "SSSSSSSS",
            "NSNSNSNS",
            "NNSSNNSS",
            "NNNSNNNS",
            "NNNNSSSS",
            "NNNNNSNS",
            "NNNNNNSS",
            "NNNNNNNS"
    };

    @Test
    void matrizAboRhConfereParaOsOitoTipos() {
        for (int doador = 0; doador < TIPOS.length; doador++) {
            for (int receptor = 0; receptor < TIPOS.length; receptor++) {
                boolean esperado = MATRIZ_DOADORES_POR_RECEPTOR[doador].charAt(receptor) == 'S';
                assertEquals(esperado, CompatibilidadeSanguinea.compativel(TIPOS[doador], TIPOS[receptor]),
                        TIPOS[doador] + " -> " + TIPOS[receptor]);
            }
        }
    }

    @Test
    void incompatibilidadeRhEProibidaEEnumRepresentaSigla() {
        assertFalse(CompatibilidadeSanguinea.compativel(TipoSanguineo.O_POSITIVO, TipoSanguineo.O_NEGATIVO));
        assertEquals("AB+", TipoSanguineo.AB_POSITIVO.sigla());
    }
}
