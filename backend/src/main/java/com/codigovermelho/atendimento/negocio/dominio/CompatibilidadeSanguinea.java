package com.codigovermelho.atendimento.negocio.dominio;

public final class CompatibilidadeSanguinea {
    private CompatibilidadeSanguinea() {}

    public static boolean compativel(TipoSanguineo doador, TipoSanguineo receptor) {
        if (doador == null || receptor == null) {
            throw new IllegalArgumentException("Doador e receptor sao obrigatorios");
        }
        return doador.podeDoarPara(receptor);
    }
}
