package com.haackdev.commercial_management.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;

import com.haackdev.commercial_management.entity.Cliente;
import com.haackdev.commercial_management.dto.request.ClienteRequest;
import com.haackdev.commercial_management.dto.response.ClienteResponse;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface ClienteMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "representante", ignore = true) // Definido pelo service: quem está logado
    Cliente requestToCliente (ClienteRequest request); // Converte um ClienteRequest para Cliente

    @Mapping(target = "representanteId", source = "representante.id")
    @Mapping(target = "representanteNome", source = "representante.nome")
    ClienteResponse clienteToClienteResponse (Cliente cliente); // Converte um Cliente para ClienteResponse
}