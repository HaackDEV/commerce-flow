package com.haackdev.commercial_management.repository;

import com.haackdev.commercial_management.entity.Desenvolvimento;
import com.haackdev.commercial_management.entity.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.Optional;

// A listagem com filtros e carteira é montada em DesenvolvimentoSpecs
@Repository
public interface DesenvolvimentoRepository extends JpaRepository<Desenvolvimento, Long>, JpaSpecificationExecutor<Desenvolvimento> {

    // O desenvolvimento segue o dono do cliente (cliente.representante)
    Optional<Desenvolvimento> findByIdAndClienteRepresentante(Long id, Usuario representante);
}
