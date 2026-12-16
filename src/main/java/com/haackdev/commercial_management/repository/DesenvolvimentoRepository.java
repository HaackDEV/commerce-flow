package com.haackdev.commercial_management.repository;

import com.haackdev.commercial_management.entity.Desenvolvimento;
import com.haackdev.commercial_management.entity.Usuario;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface DesenvolvimentoRepository extends JpaRepository<Desenvolvimento, Long> {

    // O desenvolvimento segue o dono do cliente (cliente.representante)
    Page<Desenvolvimento> findByClienteRepresentante(Usuario representante, Pageable pageable);

    Optional<Desenvolvimento> findByIdAndClienteRepresentante(Long id, Usuario representante);
}
