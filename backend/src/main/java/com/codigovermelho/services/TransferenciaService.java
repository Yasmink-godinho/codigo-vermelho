package com.codigovermelho.services;

import com.codigovermelho.atendimento.negocio.aplicacao.AtenderRequisicao;
import com.codigovermelho.atendimento.negocio.dominio.ComponenteSanguineo;
import com.codigovermelho.controllers.dto.NovaTransferenciaRequest;
import com.codigovermelho.models.Transferencia;
import com.codigovermelho.atendimento.negocio.dominio.TipoSanguineo;
import com.codigovermelho.models.Requisicao;
import com.codigovermelho.observabilidade.MetricasNegocio;
import com.codigovermelho.repositories.InstituicaoRepository;
import com.codigovermelho.repositories.TransferenciaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.NoSuchElementException;

// Fachada legada de transferências; o caso de uso de Atendimento coordena rota, estoque e atendimento.
@Service
public class TransferenciaService {

    private final TransferenciaRepository transferenciaRepository;
    private final AlocacaoCompatibilidadeService alocacaoCompatibilidadeService;
    private final AtenderRequisicao atenderRequisicao;

    public TransferenciaService(TransferenciaRepository transferenciaRepository,
                                AlocacaoCompatibilidadeService alocacaoCompatibilidadeService,
                                AtenderRequisicao atenderRequisicao) {
    private final MetricasNegocio metricasNegocio;

    public TransferenciaService(TransferenciaRepository transferenciaRepository,
                                InstituicaoRepository instituicaoRepository,
                                RotaService rotaService,
                                AlocacaoCompatibilidadeService alocacaoCompatibilidadeService,
                                MetricasNegocio metricasNegocio) {
        this.transferenciaRepository = transferenciaRepository;
        this.alocacaoCompatibilidadeService = alocacaoCompatibilidadeService;
        this.atenderRequisicao = atenderRequisicao;
        this.metricasNegocio = metricasNegocio;
    }

    // Observabilidade: a criacao inteira vira o span "criacao-transferencia", com o span
    // "calculo-rota" dentro dele (HTTP -> criacao-transferencia -> calculo-rota).
    @Transactional
    public Transferencia criar(NovaTransferenciaRequest request) {
        // Preserva o contrato HTTP de incompatibilidade e seus lotes alternativos.
        alocacaoCompatibilidadeService.validarParaTransferencia(
        Transferencia criada = metricasNegocio.observarCriacaoTransferencia(() -> criarTransferencia(request));
        metricasNegocio.transferenciaCriada(criada);
        return criada;
    }

    private Transferencia criarTransferencia(NovaTransferenciaRequest request) {
        // 1) Valida requisicao, destino e compatibilidade (409 se incompativel) SEM alterar nada.
        Requisicao requisicao = alocacaoCompatibilidadeService.validarParaTransferencia(
                request.requisicaoId(), request.origemId(), request.destinoId(), request.tipoSanguineo(),
                request.componente(), request.quantidade());
        Long transferenciaId = atenderRequisicao.executar(new AtenderRequisicao.Comando(
                request.requisicaoId(), request.origemId(), request.destinoId(),
                TipoSanguineo.valueOf(request.tipoSanguineo().name()),
                ComponenteSanguineo.valueOf(request.componente().name()), request.quantidade()));
        return transferenciaRepository.findById(transferenciaId)
                .orElseThrow(() -> new NoSuchElementException("Transferencia nao encontrada: " + transferenciaId));
    }

    @Transactional(readOnly = true)
    public List<Transferencia> listar() {
        return transferenciaRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Transferencia buscarPorId(Long id) {
        return transferenciaRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Transferencia nao encontrada: " + id));
    }

    @Transactional
    public Transferencia marcarComoEntregue(Long id) {
        Transferencia transferencia = buscarPorId(id);
        transferencia.marcarComoEntregue();
        return transferenciaRepository.save(transferencia);
    }
}
