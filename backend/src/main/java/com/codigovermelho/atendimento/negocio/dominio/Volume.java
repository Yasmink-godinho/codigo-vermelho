package com.codigovermelho.atendimento.negocio.dominio;

public record Volume(int quantidade) {
    public Volume {
        if (quantidade <= 0) {
            throw new IllegalArgumentException("Volume deve ser maior que zero");
        }
    }

    public boolean cobre(Volume solicitado) {
        return quantidade >= solicitado.quantidade;
    }
}
