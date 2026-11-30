package com.codigovermelho.services;

import com.codigovermelho.atendimento.negocio.aplicacao.AtenderRequisicao;
import com.codigovermelho.atendimento.negocio.dominio.ComponenteSanguineo;
import com.codigovermelho.controllers.dto.NovaTransferenciaRequest;
import com.codigovermelho.models.Transferencia;
import com.codigovermelho.atendimento.negocio.dominio.TipoSanguineo;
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
        this.transferenciaRepository = transferenciaRepository;
        this.alocacaoCompatibilidadeService = alocacaoCompatibilidadeService;
        this.atenderRequisicao = atenderRequisicao;
    }

    @Transactional
    public Transferencia criar(NovaTransferenciaRequest request) {
        // Preserva o contrato HTTP de incompatibilidade e seus lotes alternativos.
        alocacaoCompatibilidadeService.validarParaTransferencia(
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
