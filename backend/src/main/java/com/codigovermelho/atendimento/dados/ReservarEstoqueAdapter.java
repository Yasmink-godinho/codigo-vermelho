package com.codigovermelho.atendimento.dados;

import com.codigovermelho.atendimento.negocio.aplicacao.port.ReservarEstoquePort;
import com.codigovermelho.atendimento.negocio.dominio.Alocacao;
import com.codigovermelho.atendimento.negocio.dominio.ComponenteSanguineo;
import com.codigovermelho.atendimento.negocio.dominio.TipoSanguineo;
import com.codigovermelho.atendimento.negocio.dominio.Volume;
import com.codigovermelho.models.LoteHemocomponente;
import com.codigovermelho.models.enums.TipoComponente;
import com.codigovermelho.repositories.LoteHemocomponenteRepository;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Component
public class ReservarEstoqueAdapter implements ReservarEstoquePort {
    private final LoteHemocomponenteRepository repository;

    public ReservarEstoqueAdapter(LoteHemocomponenteRepository repository) {
        this.repository = repository;
    }

    @Override
    public List<Alocacao.LoteReservado> reservar(Long instituicaoOrigemId, TipoSanguineo tipoDoador,
                                                  TipoSanguineo tipoReceptor, ComponenteSanguineo componente,
                                                  Volume volume) {
        var legado = com.codigovermelho.models.enums.TipoSanguineo.valueOf(tipoDoador.name());
        TipoComponente componenteLegado = TipoComponente.valueOf(componente.name());
        LocalDate hoje = LocalDate.now();
        List<LoteHemocomponente> elegiveis = repository.bloquearEstoqueFefo(instituicaoOrigemId, legado).stream()
                .filter(lote -> lote.getComponente() == componenteLegado)
                .filter(lote -> !lote.getDataValidade().isBefore(hoje))
                .filter(lote -> TipoSanguineo.valueOf(lote.getTipoSanguineo().name()).podeDoarPara(tipoReceptor))
                .toList();
        long disponivel = elegiveis.stream().mapToLong(LoteHemocomponente::getQuantidade).sum();
        if (disponivel < volume.quantidade()) {
            throw new IllegalArgumentException("Estoque compativel insuficiente; nenhuma transferencia foi efetivada.");
        }

        int restante = volume.quantidade();
        List<Alocacao.LoteReservado> reservas = new ArrayList<>();
        for (LoteHemocomponente lote : elegiveis) {
            if (restante == 0) {
                break;
            }
            int retirar = Math.min(restante, lote.getQuantidade());
            reservas.add(new Alocacao.LoteReservado(lote.getId(), new Volume(retirar), lote.getDataValidade()));
            if (retirar == lote.getQuantidade()) {
                repository.delete(lote);
            } else {
                lote.setQuantidade(lote.getQuantidade() - retirar);
                repository.save(lote);
            }
            restante -= retirar;
        }
        return List.copyOf(reservas);
    }
}
