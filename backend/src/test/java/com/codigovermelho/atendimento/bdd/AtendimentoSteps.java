package com.codigovermelho.atendimento.bdd;

import com.codigovermelho.controllers.dto.NovaLigacaoRequest;
import com.codigovermelho.controllers.dto.NovaTransferenciaRequest;
import com.codigovermelho.exceptions.AlocacaoIncompativelException;
import com.codigovermelho.exceptions.RegraDeNegocioException;
import com.codigovermelho.models.Instituicao;
import com.codigovermelho.models.Ligacao;
import com.codigovermelho.models.LoteHemocomponente;
import com.codigovermelho.models.Requisicao;
import com.codigovermelho.models.Transferencia;
import com.codigovermelho.models.enums.NivelUrgencia;
import com.codigovermelho.models.enums.StatusRequisicao;
import com.codigovermelho.models.enums.TipoComponente;
import com.codigovermelho.models.enums.TipoInstituicao;
import com.codigovermelho.models.enums.TipoSanguineo;
import com.codigovermelho.repositories.InstituicaoRepository;
import com.codigovermelho.repositories.LigacaoRepository;
import com.codigovermelho.repositories.LoteHemocomponenteRepository;
import com.codigovermelho.repositories.RequisicaoRepository;
import com.codigovermelho.repositories.TransferenciaRepository;
import com.codigovermelho.services.LigacaoService;
import com.codigovermelho.services.TransferenciaService;
import io.cucumber.java.After;
import io.cucumber.java.Before;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

public class AtendimentoSteps {
    @Autowired private InstituicaoRepository instituicoes;
    @Autowired private LigacaoRepository ligacoesRepository;
    @Autowired private LoteHemocomponenteRepository lotes;
    @Autowired private RequisicaoRepository requisicoes;
    @Autowired private TransferenciaRepository transferencias;
    @Autowired private LigacaoService ligacaoService;
    @Autowired private TransferenciaService transferenciaService;

    private Instituicao origem;
    private Instituicao destino;
    private Requisicao requisicao;
    private LoteHemocomponente lote;
    private TipoSanguineo tipoDoador;
    private Transferencia transferencia;
    private RuntimeException falha;

    @Before
    public void iniciarCenario() {
        String sufixo = UUID.randomUUID().toString();
        origem = instituicoes.save(new Instituicao("BDD origem " + sufixo,
                TipoInstituicao.HEMOCENTRO, "Endereço de origem", -8.0539, -34.8999));
        destino = instituicoes.save(new Instituicao("BDD destino " + sufixo,
                TipoInstituicao.HOSPITAL_PUBLICO, "Endereço de destino", -8.0573, -34.8984));
        falha = null;
        transferencia = null;
    }

    @After
    public void limparCenario() {
        if (requisicao != null) {
            transferencias.findAll().stream()
                    .filter(t -> t.getRequisicao() != null
                            && t.getRequisicao().getId().equals(requisicao.getId()))
                    .toList()
                    .forEach(transferencias::delete);
        }
        if (lote != null) {
            lotes.findById(lote.getId()).ifPresent(lotes::delete);
        }
        if (requisicao != null) {
            requisicoes.deleteById(requisicao.getId());
        }
        ligacoesRepository.findAll().stream()
                .filter(l -> ligaCenario(l, origem, destino))
                .toList()
                .forEach(ligacoesRepository::delete);
        instituicoes.delete(origem);
        instituicoes.delete(destino);
    }

    @Given("uma requisição pendente para o receptor {string} com volume {int}")
    public void criarRequisicao(String receptor, int volume) {
        requisicao = requisicoes.save(new Requisicao(destino, TipoSanguineo.fromString(receptor),
                TipoComponente.CONCENTRADO_HEMACIAS, volume, NivelUrgencia.PRIORITARIA, null));
    }

    @Given("um lote doador {string} com quantidade {int} e validade {string}")
    public void criarLote(String doador, int quantidade, String validade) {
        tipoDoador = TipoSanguineo.fromString(doador);
        LocalDate dataValidade = "vencida".equalsIgnoreCase(validade)
                ? LocalDate.now().minusDays(1)
                : LocalDate.now().plusDays(7);
        lote = lotes.save(new LoteHemocomponente(tipoDoador, TipoComponente.CONCENTRADO_HEMACIAS,
                dataValidade.minusDays(10), dataValidade, quantidade, origem));
    }

    @Given("existe uma rota entre origem e destino")
    public void criarRota() {
        ligacaoService.criar(new NovaLigacaoRequest(origem.getId(), destino.getId()));
    }

    @When("solicitar atendimento com o lote")
    public void solicitarAtendimento() {
        try {
            transferencia = transferenciaService.criar(new NovaTransferenciaRequest(origem.getId(), destino.getId(),
                    tipoDoador, TipoComponente.CONCENTRADO_HEMACIAS, requisicao.getVolume(), requisicao.getId()));
        } catch (RuntimeException exception) {
            falha = exception;
        }
    }

    @Then("a alocação deve ser recusada por incompatibilidade ABO ou Rh")
    public void recusarIncompatibilidade() {
        assertInstanceOf(AlocacaoIncompativelException.class, falha);
    }

    @Then("a alocação deve ser recusada por estoque válido insuficiente")
    public void recusarLoteVencido() {
        assertInstanceOf(IllegalArgumentException.class, falha);
    }

    @Then("a alocação deve ser recusada por ausência de rota")
    public void recusarAusenciaRota() {
        assertInstanceOf(RegraDeNegocioException.class, falha);
    }

    @Then("a requisição permanece pendente e o lote mantém {int} unidades")
    public void manterEstadoEEstoque(int quantidadeEsperada) {
        assertEquals(StatusRequisicao.PENDENTE,
                requisicoes.findById(requisicao.getId()).orElseThrow().getStatus());
        assertEquals(quantidadeEsperada, lotes.findById(lote.getId()).orElseThrow().getQuantidade());
        assertNull(transferencia);
    }

    @Then("a transferência deve ser criada e a requisição atendida")
    public void confirmarAtendimento() {
        assertNotNull(transferencia);
        assertEquals(StatusRequisicao.ATENDIDA,
                requisicoes.findById(requisicao.getId()).orElseThrow().getStatus());
        assertEquals(requisicao.getId(), transferencia.getRequisicao().getId());
    }

    @Then("o lote deve manter {int} unidades")
    public void verificarSaldo(int quantidadeEsperada) {
        assertEquals(quantidadeEsperada, lotes.findById(lote.getId()).orElseThrow().getQuantidade());
    }

    private boolean ligaCenario(Ligacao ligacao, Instituicao a, Instituicao b) {
        return ligacao.getOrigem().getId().equals(a.getId()) && ligacao.getDestino().getId().equals(b.getId())
                || ligacao.getOrigem().getId().equals(b.getId()) && ligacao.getDestino().getId().equals(a.getId());
    }
}
