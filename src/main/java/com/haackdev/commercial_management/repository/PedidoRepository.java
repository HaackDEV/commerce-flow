package com.haackdev.commercial_management.repository;

import com.haackdev.commercial_management.entity.Pedido;
import com.haackdev.commercial_management.entity.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.Optional;

// A listagem com filtros e carteira é montada em PedidoSpecs
@Repository
public interface PedidoRepository extends JpaRepository<Pedido, Long>, JpaSpecificationExecutor<Pedido> {

    // O pedido segue o dono do cliente (cliente.representante)
    Optional<Pedido> findByIdAndClienteRepresentante(Long id, Usuario representante);
}
