package com.codigovermelho.atendimento.dados;

import com.codigovermelho.atendimento.negocio.dominio.Requisicao;
import com.codigovermelho.atendimento.negocio.dominio.ComponenteSanguineo;
import com.codigovermelho.atendimento.negocio.dominio.StatusRequisicao;
import com.codigovermelho.atendimento.negocio.dominio.TipoSanguineo;
import com.codigovermelho.atendimento.negocio.dominio.Urgencia;
import com.codigovermelho.atendimento.negocio.dominio.Volume;
import com.codigovermelho.models.Instituicao;

public final class RequisicaoMapper {
    private RequisicaoMapper() {}

    public static Requisicao paraDominio(com.codigovermelho.models.Requisicao entidade) {
        return new Requisicao(entidade.getId(), entidade.getCodigoRequisicao(),
                entidade.getInstituicaoSolicitante().getId(),
                TipoSanguineo.valueOf(entidade.getTipoSanguineo().name()),
                ComponenteSanguineo.valueOf(entidade.getComponente().name()), new Volume(entidade.getVolume()),
                Urgencia.valueOf(entidade.getNivelUrgencia().name()), entidade.getObservacoes(),
                entidade.getDataCriacao(), StatusRequisicao.valueOf(entidade.getStatus().name()), null);
    }

    public static com.codigovermelho.models.Requisicao paraEntidade(Requisicao dominio,
                                                                     Instituicao instituicao) {
        return new com.codigovermelho.models.Requisicao(instituicao,
                com.codigovermelho.models.enums.TipoSanguineo.valueOf(dominio.tipoSanguineo().name()),
                com.codigovermelho.models.enums.TipoComponente.valueOf(dominio.componente().name()),
                dominio.volume().quantidade(),
                com.codigovermelho.models.enums.NivelUrgencia.valueOf(dominio.urgencia().name()),
                dominio.observacoes());
    }
}
