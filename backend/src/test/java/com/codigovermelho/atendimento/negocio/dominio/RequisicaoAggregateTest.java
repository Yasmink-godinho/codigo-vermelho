package com.codigovermelho.atendimento.negocio.dominio;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RequisicaoAggregateTest {
    private Requisicao requisicao(StatusRequisicao status) {
        return new Requisicao(1L, "REQ-1", 10L, TipoSanguineo.A_POSITIVO,
                ComponenteSanguineo.CONCENTRADO_HEMACIAS, new Volume(450), Urgencia.EMERGENCIA,
                null, LocalDateTime.now(), status, null);
    }

    @Test
    void sangueRhPositivoNaoAtendeReceptorRhNegativo() {
        Requisicao receptorNegativo = new Requisicao(2L, "REQ-2", 10L, TipoSanguineo.O_NEGATIVO,
                ComponenteSanguineo.CONCENTRADO_HEMACIAS, new Volume(450), Urgencia.EMERGENCIA,
                null, LocalDateTime.now(), StatusRequisicao.PENDENTE, null);
        assertThrows(IllegalArgumentException.class, () -> receptorNegativo.validarAlocacao(TipoSanguineo.O_POSITIVO,
                        ComponenteSanguineo.CONCENTRADO_HEMACIAS, new Volume(450)));
    }

    @Test
    void atendimentoExigeVolumeIntegralEEstoqueValido() {
        Requisicao req = requisicao(StatusRequisicao.PENDENTE);
        assertThrows(IllegalArgumentException.class, () -> req.validarAlocacao(TipoSanguineo.O_NEGATIVO,
                ComponenteSanguineo.CONCENTRADO_HEMACIAS, new Volume(449)));

        assertThrows(IllegalArgumentException.class, () -> req.atender(
                new Alocacao(TipoSanguineo.O_NEGATIVO, ComponenteSanguineo.CONCENTRADO_HEMACIAS,
                        new Volume(450), List.of(new Alocacao.LoteReservado(3L, new Volume(450),
                                LocalDate.now().minusDays(1)))),
                LocalDate.now()));

        req.atender(new Alocacao(TipoSanguineo.O_NEGATIVO, ComponenteSanguineo.CONCENTRADO_HEMACIAS,
                new Volume(450), List.of(new Alocacao.LoteReservado(4L, new Volume(450), LocalDate.now()))),
                LocalDate.now());
        assertEquals(StatusRequisicao.ATENDIDA, req.status());
        assertEquals(4L, req.alocacao().lotes().get(0).loteId());
    }

    @Test
    void statusAtendidaNaoPodeSerAlteradoManualmenteOuAtendidaDeNovo() {
        Requisicao req = requisicao(StatusRequisicao.ATENDIDA);
        assertThrows(IllegalArgumentException.class, () -> req.alterarStatus(StatusRequisicao.APROVADA));
        assertThrows(IllegalArgumentException.class, () -> req.validarAlocacao(TipoSanguineo.O_NEGATIVO,
                ComponenteSanguineo.CONCENTRADO_HEMACIAS, new Volume(450)));
    }

    @Test
    void recusadaNaoPodeSerReabertaETransicaoAdministrativaValida() {
        Requisicao recusada = requisicao(StatusRequisicao.RECUSADA);
        assertThrows(IllegalArgumentException.class, () -> recusada.alterarStatus(StatusRequisicao.PENDENTE));

        Requisicao pendente = requisicao(StatusRequisicao.PENDENTE);
        pendente.alterarStatus(StatusRequisicao.EM_ANALISE);
        assertEquals(StatusRequisicao.EM_ANALISE, pendente.status());
    }

    @Test
    void volumeDeveSerPositivo() {
        assertThrows(IllegalArgumentException.class, () -> new Volume(0));
        assertDoesNotThrow(() -> new Volume(1));
    }
}
