package com.codigovermelho.atendimento.negocio.dominio;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VolumeTest {
    @Test
    void exigeQuantidadePositiva() {
        assertThrows(IllegalArgumentException.class, () -> new Volume(0));
        assertThrows(IllegalArgumentException.class, () -> new Volume(-1));
    }

    @Test
    void verificaCoberturaSemPermitirConfundirMenorVolumeComIntegral() {
        assertTrue(new Volume(5).cobre(new Volume(5)));
        assertTrue(new Volume(6).cobre(new Volume(5)));
        assertFalse(new Volume(4).cobre(new Volume(5)));
    }
}
