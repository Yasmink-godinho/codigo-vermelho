package com.codigovermelho.atendimento.negocio.aplicacao;

import com.codigovermelho.atendimento.negocio.aplicacao.port.CalcularRotaPort;
import com.codigovermelho.atendimento.negocio.aplicacao.port.RegistrarTransferenciaPort;
import com.codigovermelho.atendimento.negocio.aplicacao.port.RequisicaoPort;
import com.codigovermelho.atendimento.negocio.aplicacao.port.ReservarEstoquePort;
import com.codigovermelho.atendimento.negocio.dominio.Alocacao;
import com.codigovermelho.atendimento.negocio.dominio.ComponenteSanguineo;
import com.codigovermelho.atendimento.negocio.dominio.Requisicao;
import com.codigovermelho.atendimento.negocio.dominio.StatusRequisicao;
import com.codigovermelho.atendimento.negocio.dominio.TipoSanguineo;
import com.codigovermelho.atendimento.negocio.dominio.Urgencia;
import com.codigovermelho.atendimento.negocio.dominio.Volume;
import com.codigovermelho.exceptions.RegraDeNegocioException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class AtenderRequisicaoTest {
    private RequisicaoPort requisicoes;
    private CalcularRotaPort roteirizacao;
    private ReservarEstoquePort estoque;
    private RegistrarTransferenciaPort transferencias;
    private AtenderRequisicao casoDeUso;
    private Requisicao requisicao;
    private AtenderRequisicao.Comando comando;

    @BeforeEach
    void setUp() {
        requisicoes = mock(RequisicaoPort.class);
        roteirizacao = mock(CalcularRotaPort.class);
        estoque = mock(ReservarEstoquePort.class);
        transferencias = mock(RegistrarTransferenciaPort.class);
        casoDeUso = new AtenderRequisicao(requisicoes, roteirizacao, estoque, transferencias);
        requisicao = new Requisicao(1L, "REQ-1", 20L, TipoSanguineo.A_POSITIVO,
                ComponenteSanguineo.CONCENTRADO_HEMACIAS, new Volume(450), Urgencia.EMERGENCIA,
                null, LocalDateTime.now(), StatusRequisicao.PENDENTE, null);
        comando = new AtenderRequisicao.Comando(1L, 10L, 20L, TipoSanguineo.O_NEGATIVO,
                ComponenteSanguineo.CONCENTRADO_HEMACIAS, 450);
        when(requisicoes.buscarParaAtualizacao(1L)).thenReturn(requisicao);
    }

    @Test
    void rotaAusenteNaoReservaEstoqueNemAlteraRequisicao() {
        when(roteirizacao.calcular(10L, 20L))
                .thenReturn(new CalcularRotaPort.Rota(false, List.of(), 0, LocalDateTime.now(), "Sem rota"));

        assertThrows(RegraDeNegocioException.class, () -> casoDeUso.executar(comando));

        assertEquals(StatusRequisicao.PENDENTE, requisicao.status());
        verifyNoInteractions(estoque, transferencias);
        verify(requisicoes, never()).salvar(requisicao);
    }

    @Test
    void reservaFefoEAtendimentoOcorremSomenteDepoisDaRota() {
        CalcularRotaPort.Rota rota = new CalcularRotaPort.Rota(true, List.of("Origem", "Destino"),
                12.5, LocalDateTime.now().plusMinutes(20), "ok");
        when(roteirizacao.calcular(10L, 20L)).thenReturn(rota);
        when(estoque.reservar(10L, TipoSanguineo.O_NEGATIVO, TipoSanguineo.A_POSITIVO,
                ComponenteSanguineo.CONCENTRADO_HEMACIAS, new Volume(450)))
                .thenReturn(List.of(new Alocacao.LoteReservado(3L, new Volume(450), LocalDate.now())));
        when(transferencias.registrar(10L, 20L, requisicao, TipoSanguineo.O_NEGATIVO,
                ComponenteSanguineo.CONCENTRADO_HEMACIAS, new Volume(450), rota)).thenReturn(77L);

        assertEquals(77L, casoDeUso.executar(comando));
        assertEquals(StatusRequisicao.ATENDIDA, requisicao.status());

        InOrder ordem = inOrder(roteirizacao, estoque, requisicoes, transferencias);
        ordem.verify(roteirizacao).calcular(10L, 20L);
        ordem.verify(estoque).reservar(10L, TipoSanguineo.O_NEGATIVO, TipoSanguineo.A_POSITIVO,
                ComponenteSanguineo.CONCENTRADO_HEMACIAS, new Volume(450));
        ordem.verify(requisicoes).salvar(requisicao);
        ordem.verify(transferencias).registrar(10L, 20L, requisicao, TipoSanguineo.O_NEGATIVO,
                ComponenteSanguineo.CONCENTRADO_HEMACIAS, new Volume(450), rota);
    }
}
