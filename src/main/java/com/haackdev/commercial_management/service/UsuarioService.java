package com.haackdev.commercial_management.service;

import com.haackdev.commercial_management.dto.request.CadastroUsuarioRequest;
import com.haackdev.commercial_management.dto.response.CadastroUsuarioResponse;
import com.haackdev.commercial_management.dto.response.UsuarioResponse;
import com.haackdev.commercial_management.entity.Usuario;
import com.haackdev.commercial_management.entity.enums.RoleUsuario;
import com.haackdev.commercial_management.mapper.UsuarioMapper;
import com.haackdev.commercial_management.repository.UsuarioRepository;
import com.haackdev.commercial_management.security.UsuarioLogado;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final UsuarioMapper usuarioMapper;
    private final UsuarioLogado usuarioLogado;

    public UsuarioService(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder, UsuarioMapper usuarioMapper, UsuarioLogado usuarioLogado) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.usuarioMapper = usuarioMapper;
        this.usuarioLogado = usuarioLogado;
    }

    // Quem é o dono do token. O JwtAuthFilter busca o usuário no banco a cada requisição,
    // então uma mudança de perfil aparece aqui na hora, sem novo login.
    public UsuarioResponse me() {
        return usuarioMapper.usuarioToUsuarioResponse(usuarioLogado.get());
    }

    // Todos os usuários (o endpoint é só ADMIN). Serve, por exemplo, para escolher
    // o novo representante na transferência de cliente.
    public Page<UsuarioResponse> findAll(Pageable pageable) {
        return usuarioRepository.findAll(pageable).map(usuarioMapper::usuarioToUsuarioResponse);
    }

    public CadastroUsuarioResponse cadastrar(CadastroUsuarioRequest request) {
        Usuario usuario = usuarioMapper.requestToUsuario(request);
        usuario.setId(null);
        usuario.setSenha(passwordEncoder.encode(request.senha()));
        usuario.setRole(RoleUsuario.ROLE_REPRESENTANTE);
        usuario = usuarioRepository.save(usuario);
        return usuarioMapper.usuarioToCadastroUsuarioResponse(usuario);
    }

}
