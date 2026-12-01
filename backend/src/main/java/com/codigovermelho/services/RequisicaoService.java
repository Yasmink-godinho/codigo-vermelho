package com.codigovermelho.services;

import com.codigovermelho.controllers.dto.AtualizarRequisicaoRequest;
import com.codigovermelho.controllers.dto.NovaRequisicaoRequest;
import com.codigovermelho.models.Requisicao;
import com.codigovermelho.models.enums.NivelUrgencia;
import com.codigovermelho.models.enums.StatusRequisicao;
import com.codigovermelho.atendimento.dados.RequisicaoMapper;
import com.codigovermelho.atendimento.negocio.aplicacao.EmitirRequisicao;
import com.codigovermelho.atendimento.negocio.dominio.ComponenteSanguineo;
import com.codigovermelho.atendimento.negocio.dominio.TipoSanguineo;
import com.codigovermelho.atendimento.negocio.dominio.Urgencia;
import com.codigovermelho.observabilidade.MetricasNegocio;
import com.codigovermelho.repositories.InstituicaoRepository;
import com.codigovermelho.repositories.RequisicaoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.NoSuchElementException;

@Service
public class RequisicaoService {
    private final RequisicaoRepository requisicaoRepository;
    private final EmitirRequisicao emitirRequisicao;

    public RequisicaoService(RequisicaoRepository requisicaoRepository,
                             EmitirRequisicao emitirRequisicao) {
        this.requisicaoRepository = requisicaoRepository;
        this.emitirRequisicao = emitirRequisicao;
    private final InstituicaoRepository instituicaoRepository;
    private final MetricasNegocio metricasNegocio;

    public RequisicaoService(RequisicaoRepository requisicaoRepository,
                             InstituicaoRepository instituicaoRepository,
                             MetricasNegocio metricasNegocio) {
        this.requisicaoRepository = requisicaoRepository;
        this.instituicaoRepository = instituicaoRepository;
        this.metricasNegocio = metricasNegocio;
    }

    /** Fachada legada; mantém a assinatura usada por integrações existentes. */
    @Transactional
    public Requisicao emitir(Long instituicaoId, com.codigovermelho.models.enums.TipoSanguineo tipoSanguineo,
                             com.codigovermelho.models.enums.TipoComponente componente,
                             Integer volume, NivelUrgencia nivelUrgencia, String observacoes) {
        if (tipoSanguineo == null || componente == null || volume == null || nivelUrgencia == null) {
            throw new IllegalArgumentException("Tipo sanguineo, componente, volume e urgencia sao obrigatorios.");
        }
        var criada = emitirRequisicao.executar(new EmitirRequisicao.Comando(instituicaoId,
                TipoSanguineo.valueOf(tipoSanguineo.name()), ComponenteSanguineo.valueOf(componente.name()),
                volume, Urgencia.valueOf(nivelUrgencia.name()), observacoes));
        return requisicaoRepository.findById(criada.id())
                .orElseThrow(() -> new NoSuchElementException("Requisicao nao encontrada: " + criada.id()));
        Instituicao instituicao = instituicaoRepository.findById(instituicaoId)
                .orElseThrow(() -> new NoSuchElementException("Instituicao nao encontrada: " + instituicaoId));

        Requisicao requisicao = new Requisicao(instituicao, tipoSanguineo, componente, volume, nivelUrgencia, observacoes);
        Requisicao salva = requisicaoRepository.save(requisicao);
        metricasNegocio.requisicaoEmitida(salva);
        return salva;
    }

    @Transactional
    public Requisicao emitir(NovaRequisicaoRequest request) {
        return emitir(request.instituicaoId(), request.tipoSanguineo(), request.componente(),
                request.volume(), request.nivelUrgencia(), request.observacoes());
    }

    @Transactional
    public Requisicao atualizarStatus(Long id, AtualizarRequisicaoRequest request) {
        return atualizarStatus(id, request.status());
    }

    @Transactional(readOnly = true)
    public List<Requisicao> listar(StatusRequisicao status, NivelUrgencia nivelUrgencia) {
        List<Requisicao> base;
        if (status != null) {
            base = requisicaoRepository.findByStatus(status);
        } else if (nivelUrgencia != null) {
            base = requisicaoRepository.findByNivelUrgencia(nivelUrgencia);
        } else {
            base = requisicaoRepository.findAll();
        }
        if (status != null && nivelUrgencia != null) {
            base = base.stream().filter(r -> r.getNivelUrgencia() == nivelUrgencia).toList();
        }
        return base;
    }

    @Transactional(readOnly = true)
    public Requisicao buscarPorId(Long id) {
        return requisicaoRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Requisicao nao encontrada: " + id));
    }

    /** Atualiza estados administrativos; ATENDIDA só é definida pelo fluxo de alocação. */
    @Transactional
    public Requisicao atualizarStatus(Long id, StatusRequisicao novoStatus) {
        Requisicao requisicao = buscarPorId(id);
        if (novoStatus == StatusRequisicao.ATENDIDA) {
            throw new IllegalArgumentException("Uma requisicao so pode ser marcada como ATENDIDA pela criacao transacional de uma transferencia compativel.");
        }
        if (requisicao.getStatus() == StatusRequisicao.ATENDIDA) {
            throw new IllegalArgumentException("Uma requisicao ATENDIDA nao pode ter seu status alterado.");
        }
        RequisicaoMapper.paraDominio(requisicao).alterarStatus(
                com.codigovermelho.atendimento.negocio.dominio.StatusRequisicao.valueOf(novoStatus.name()));
        requisicao.alterarStatus(novoStatus);
        return requisicaoRepository.save(requisicao);
    }

    @Transactional
    public void excluir(Long id) {
        Requisicao requisicao = buscarPorId(id);
        requisicaoRepository.delete(requisicao);
    }
}
