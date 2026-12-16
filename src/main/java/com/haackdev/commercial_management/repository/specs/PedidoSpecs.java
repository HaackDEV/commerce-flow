package com.haackdev.commercial_management.repository.specs;

import com.haackdev.commercial_management.dto.filtro.PedidoFiltro;
import com.haackdev.commercial_management.entity.Pedido;
import com.haackdev.commercial_management.entity.Usuario;
import org.springframework.data.jpa.domain.Specification;

/** Peças da consulta de pedidos. Cada filtro só entra quando foi preenchido. */
public final class PedidoSpecs {

    private PedidoSpecs() {
    }

    // O pedido segue o dono do cliente
    public static Specification<Pedido> daCarteira(Usuario representante) {
        return (root, query, cb) -> cb.equal(root.get("cliente").get("representante"), representante);
    }

    public static Specification<Pedido> comFiltro(PedidoFiltro filtro) {
        Specification<Pedido> spec = Specification.unrestricted();
        if (filtro.clienteId() != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("cliente").get("id"), filtro.clienteId()));
        }
        if (filtro.dataInicio() != null) {
            spec = spec.and((root, query, cb) -> cb.greaterThanOrEqualTo(root.get("dataPedido"), filtro.dataInicio()));
        }
        if (filtro.dataFim() != null) {
            spec = spec.and((root, query, cb) -> cb.lessThanOrEqualTo(root.get("dataPedido"), filtro.dataFim()));
        }
        return spec;
    }
}
