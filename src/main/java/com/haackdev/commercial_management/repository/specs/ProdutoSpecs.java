package com.haackdev.commercial_management.repository.specs;

import com.haackdev.commercial_management.dto.filtro.ProdutoFiltro;
import com.haackdev.commercial_management.entity.Produto;
import org.springframework.data.jpa.domain.Specification;

import static com.haackdev.commercial_management.repository.specs.Busca.*;

/** Peças da consulta de produtos (catálogo compartilhado: não tem carteira). */
public final class ProdutoSpecs {

    private ProdutoSpecs() {
    }

    public static Specification<Produto> comFiltro(ProdutoFiltro filtro) {
        Specification<Produto> spec = Specification.unrestricted();
        if (!vazio(filtro.busca())) {
            String padrao = contendo(normalizar(filtro.busca()));
            spec = spec.and((root, query, cb) -> cb.or(
                    cb.like(normalizar(cb, root.get("codigoProduto")), padrao, '\\'),
                    cb.like(normalizar(cb, root.get("descricao")), padrao, '\\')));
        }
        if (filtro.fornecedorId() != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("fornecedor").get("id"), filtro.fornecedorId()));
        }
        return spec;
    }
}
