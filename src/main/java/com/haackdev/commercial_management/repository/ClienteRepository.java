package com.haackdev.commercial_management.repository;

import com.haackdev.commercial_management.entity.Cliente;
import com.haackdev.commercial_management.entity.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.Optional;

// A listagem com filtros e carteira é montada em ClienteSpecs
@Repository
public interface ClienteRepository extends JpaRepository<Cliente, Long>, JpaSpecificationExecutor<Cliente> {

    Optional<Cliente> findByIdAndRepresentante(Long id, Usuario representante);
}
