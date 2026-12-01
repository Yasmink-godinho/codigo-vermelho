package com.codigovermelho.atendimento.negocio.dominio;

public enum TipoSanguineo {
    A_POSITIVO("A", true),
    A_NEGATIVO("A", false),
    B_POSITIVO("B", true),
    B_NEGATIVO("B", false),
    AB_POSITIVO("AB", true),
    AB_NEGATIVO("AB", false),
    O_POSITIVO("O", true),
    O_NEGATIVO("O", false);

    private final String grupoAbo;
    private final boolean rhPositivo;

    TipoSanguineo(String grupoAbo, boolean rhPositivo) {
        this.grupoAbo = grupoAbo;
        this.rhPositivo = rhPositivo;
    }

    public String sigla() {
        return grupoAbo + (rhPositivo ? "+" : "-");
    }

    public boolean podeDoarPara(TipoSanguineo receptor) {
        if (receptor == null) {
            throw new IllegalArgumentException("Receptor e obrigatorio");
        }
        boolean aboCompativel = switch (grupoAbo) {
            case "O" -> true;
            case "A" -> receptor.grupoAbo.equals("A") || receptor.grupoAbo.equals("AB");
            case "B" -> receptor.grupoAbo.equals("B") || receptor.grupoAbo.equals("AB");
            case "AB" -> receptor.grupoAbo.equals("AB");
            default -> false;
        };
        return aboCompativel && !(rhPositivo && !receptor.rhPositivo);
    }
}
