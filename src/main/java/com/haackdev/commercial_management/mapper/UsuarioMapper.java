package com.haackdev.commercial_management.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import com.haackdev.commercial_management.entity.Usuario;
import com.haackdev.commercial_management.dto.request.CadastroUsuarioRequest;
import com.haackdev.commercial_management.dto.response.CadastroUsuarioResponse;
import com.haackdev.commercial_management.dto.response.UsuarioResponse;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface UsuarioMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "senha", ignore = true) // ignora a senha do request (feito no service)
    Usuario requestToUsuario(CadastroUsuarioRequest request);

    CadastroUsuarioResponse usuarioToCadastroUsuarioResponse(Usuario usuario);

    // O perfil vai sem o prefixo do Spring Security: ROLE_ADMIN -> ADMIN
    @Mapping(target = "perfil", expression = "java(usuario.getRole().name().replace(\"ROLE_\", \"\"))")
    UsuarioResponse usuarioToUsuarioResponse(Usuario usuario);
}