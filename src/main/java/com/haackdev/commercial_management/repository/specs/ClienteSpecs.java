package com.haackdev.commercial_management.repository.specs;

import com.haackdev.commercial_management.dto.filtro.ClienteFiltro;
import com.haackdev.commercial_management.entity.Cliente;
import com.haackdev.commercial_management.entity.Usuario;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

import static com.haackdev.commercial_management.repository.specs.Busca.*;

/** Peças da consulta de clientes. Cada filtro só entra quando foi preenchido. */
public final class ClienteSpecs {

    private ClienteSpecs() {
    }

    public static Specification<Cliente> daCarteira(Usuario representante) {
        return (root, query, cb) -> cb.equal(root.get("representante"), representante);
    }

    public static Specification<Cliente> comFiltro(ClienteFiltro filtro) {
        Specification<Cliente> spec = Specification.unrestricted();
        if (!vazio(filtro.busca())) {
            spec = spec.and(contemTexto(filtro.busca()));
        }
        if (!vazio(filtro.cidade())) {
            spec = spec.and(daCidade(filtro.cidade()));
        }
        return spec;
    }

    private static Specification<Cliente> contemTexto(String busca) {
        String padrao = contendo(normalizar(busca));
        // Só procura no CNPJ quando o texto parece um CNPJ (dígitos e pontuação, sem letras):
        // assim "Loja 2" não traz todo cliente com um 2 no CNPJ
        boolean pareceCnpj = busca.matches("[\\d.\\-/\\s]+");
        String digitos = busca.replaceAll("\\D", "");

        return (root, query, cb) -> {
            List<Predicate> alguma = new ArrayList<>();
            alguma.add(cb.like(normalizar(cb, root.get("razaoSocial")), padrao, '\\'));
            alguma.add(cb.like(normalizar(cb, root.get("nomeFantasia")), padrao, '\\'));
            if (pareceCnpj && !digitos.isEmpty()) {
                alguma.add(cb.like(root.get("cnpj"), "%" + digitos + "%"));
            }
            return cb.or(alguma.toArray(Predicate[]::new));
        };
    }

    private static Specification<Cliente> daCidade(String cidade) {
        String cidadeNormalizada = normalizar(cidade);
        return (root, query, cb) -> cb.equal(normalizar(cb, root.get("cidade")), cidadeNormalizada);
    }
}
