package com.haackdev.commercial_management.security;

import com.haackdev.commercial_management.entity.Usuario;
import com.haackdev.commercial_management.entity.enums.RoleUsuario;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * Quem está fazendo a requisição. O JwtAuthFilter coloca o Usuario no SecurityContext;
 * aqui os services leem de volta sem depender de detalhes do Spring Security.
 */
@Component
public class UsuarioLogado {

    public Usuario get() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof Usuario usuario)) {
            throw new IllegalStateException("Nenhum usuário autenticado nesta requisição.");
        }
        return usuario;
    }

    public boolean isAdmin() {
        return get().getRole() == RoleUsuario.ROLE_ADMIN;
    }
}
