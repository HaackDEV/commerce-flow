package com.haackdev.commercial_management.service;

import com.haackdev.commercial_management.dto.request.CadastroUsuarioRequest;
import com.haackdev.commercial_management.dto.response.CadastroUsuarioResponse;
import com.haackdev.commercial_management.entity.Usuario;
import com.haackdev.commercial_management.entity.enums.RoleUsuario;
import com.haackdev.commercial_management.mapper.UsuarioMapper;
import com.haackdev.commercial_management.repository.UsuarioRepository;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.mockito.ArgumentMatchers.any;

/**
 * Testes Unitários da Camada de Serviço para a entidade Usuario (cadastro).
 */
@ExtendWith(MockitoExtension.class)
public class UsuarioServiceTest {

    @Mock
    private UsuarioRepository repository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private UsuarioMapper mapper;

    @InjectMocks
    private UsuarioService service;

    private CadastroUsuarioRequest request;

    @BeforeEach
    void setUp() {
        request = new CadastroUsuarioRequest("Usuario Teste", "usuario@teste.com", "senha123");

        // O mapper ignora a senha do request; quem cuida dela é o service
        Usuario usuarioMapeado = new Usuario();
        usuarioMapeado.setNome(request.nome());
        usuarioMapeado.setEmail(request.email());

        Mockito.when(mapper.requestToUsuario(request)).thenReturn(usuarioMapeado);
        Mockito.when(passwordEncoder.encode("senha123")).thenReturn("hash-bcrypt");
        Mockito.when(repository.save(any(Usuario.class))).thenAnswer(invocation -> {
            Usuario salvo = invocation.getArgument(0);
            salvo.setId(1L);
            return salvo;
        });
        Mockito.when(mapper.usuarioToCadastroUsuarioResponse(any(Usuario.class)))
                .thenReturn(new CadastroUsuarioResponse(1L, request.nome(), request.email()));
    }

    @Test
    public void cadastrarDeveSalvarUsuarioComSenhaCriptografadaERoleRepresentante() {
        // ACT
        CadastroUsuarioResponse response = service.cadastrar(request);

        // ASSERT
        Assertions.assertEquals(1L, response.id());
        Assertions.assertEquals(request.email(), response.email());

        // Captura o usuário que foi enviado para o banco e confere os campos sensíveis
        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        Mockito.verify(repository).save(captor.capture());
        Usuario salvo = captor.getValue();

        Assertions.assertEquals("hash-bcrypt", salvo.getSenha()); // nunca a senha em texto puro
        Assertions.assertNotEquals(request.senha(), salvo.getSenha());
        Assertions.assertEquals(RoleUsuario.ROLE_REPRESENTANTE, salvo.getRole()); // todo cadastro nasce como representante
    }
}
