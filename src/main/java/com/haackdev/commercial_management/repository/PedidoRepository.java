package com.haackdev.commercial_management.repository;

import com.haackdev.commercial_management.entity.Pedido;
import com.haackdev.commercial_management.entity.Usuario;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PedidoRepository extends JpaRepository<Pedido, Long> {

    // O pedido segue o dono do cliente (cliente.representante)
    Page<Pedido> findByClienteRepresentante(Usuario representante, Pageable pageable);

    Optional<Pedido> findByIdAndClienteRepresentante(Long id, Usuario representante);
}
