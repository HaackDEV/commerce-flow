package com.haackdev.commercial_management.repository.specs;

import com.haackdev.commercial_management.dto.filtro.DesenvolvimentoFiltro;
import com.haackdev.commercial_management.entity.Desenvolvimento;
import com.haackdev.commercial_management.entity.Usuario;
import org.springframework.data.jpa.domain.Specification;

/** Peças da consulta de desenvolvimentos. Cada filtro só entra quando foi preenchido. */
public final class DesenvolvimentoSpecs {

    private DesenvolvimentoSpecs() {
    }

    // O desenvolvimento segue o dono do cliente
    public static Specification<Desenvolvimento> daCarteira(Usuario representante) {
        return (root, query, cb) -> cb.equal(root.get("cliente").get("representante"), representante);
    }

    public static Specification<Desenvolvimento> comFiltro(DesenvolvimentoFiltro filtro) {
        Specification<Desenvolvimento> spec = Specification.unrestricted();
        if (filtro.clienteId() != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("cliente").get("id"), filtro.clienteId()));
        }
        if (filtro.status() != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("status"), filtro.status()));
        }
        if (filtro.dataInicio() != null) {
            spec = spec.and((root, query, cb) -> cb.greaterThanOrEqualTo(root.get("dataSolicitacao"), filtro.dataInicio()));
        }
        if (filtro.dataFim() != null) {
            spec = spec.and((root, query, cb) -> cb.lessThanOrEqualTo(root.get("dataSolicitacao"), filtro.dataFim()));
        }
        return spec;
    }
}
