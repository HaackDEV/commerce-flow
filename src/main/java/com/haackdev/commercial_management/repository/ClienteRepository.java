package com.haackdev.commercial_management.repository;

import com.haackdev.commercial_management.entity.Cliente;
import com.haackdev.commercial_management.entity.Usuario;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ClienteRepository extends JpaRepository<Cliente, Long> {

    // Carteira do representante: só os clientes dele
    Page<Cliente> findByRepresentante(Usuario representante, Pageable pageable);

    Optional<Cliente> findByIdAndRepresentante(Long id, Usuario representante);
}
