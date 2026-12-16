package com.haackdev.commercial_management.security;

import com.haackdev.commercial_management.entity.Usuario;
import com.haackdev.commercial_management.entity.enums.RoleUsuario;
import com.haackdev.commercial_management.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Testes de Integração da AUTORIZAÇÃO (o que cada role pode fazer).
 * Filtros de segurança ativos e banco H2 real, como no SecurityRulesTest.
 *
 * Regra aprovada:
 * - REPRESENTANTE: vê a própria carteira; cria e edita clientes, desenvolvimentos e pedidos.
 *   (O filtro da carteira é testado no IsolamentoPorRepresentanteTest.)
 * - ADMIN: tudo do representante + cria/edita fornecedores e produtos + apaga qualquer coisa.
 *
 * Truque usado nos testes de DELETE/PUT: o id 999999 não existe.
 * - Se a role NÃO pode, o Spring Security barra antes: 403.
 * - Se a role pode, a requisição passa e chega no service, que responde 404.
 * Assim o teste prova a autorização sem precisar criar e apagar dados de verdade.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
public class AutorizacaoPorRoleTest {

    private static final Long ID_INEXISTENTE = 999999L;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    private String tokenRepresentante;
    private String tokenAdmin;

    @BeforeEach
    void setUp() {
        tokenRepresentante = criarUsuarioETerToken("representante@teste.com", RoleUsuario.ROLE_REPRESENTANTE);
        tokenAdmin = criarUsuarioETerToken("admin@teste.com", RoleUsuario.ROLE_ADMIN);
    }

    private String criarUsuarioETerToken(String email, RoleUsuario role) {
        Usuario usuario = new Usuario();
        usuario.setNome("Usuario " + role.name());
        usuario.setEmail(email);
        usuario.setSenha(passwordEncoder.encode("senha123"));
        usuario.setRole(role);
        usuarioRepository.save(usuario);
        return jwtService.generateToken(email);
    }

    private ResultActions comToken(MockHttpServletRequestBuilder requisicao, String token) throws Exception {
        return mockMvc.perform(requisicao.header("Authorization", "Bearer " + token));
    }

    private MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder requisicao, String corpo) {
        return requisicao.contentType(MediaType.APPLICATION_JSON).content(corpo);
    }

    // -------------------------------------------------------------
    // REPRESENTANTE: o que ele NÃO pode (403)
    // -------------------------------------------------------------

    @Test
    public void representanteNaoPodeApagarNada() throws Exception {
        for (String rota : new String[]{"/clientes", "/fornecedores", "/produtos", "/pedidos", "/desenvolvimentos"}) {
            comToken(delete(rota + "/{id}", ID_INEXISTENTE), tokenRepresentante)
                    .andExpect(status().isForbidden());
        }
    }

    @Test
    public void representanteNaoPodeCriarNemEditarFornecedores() throws Exception {
        String corpo = """
                {"nomeFantasia": "Fornecedor Novo"}
                """;

        comToken(json(post("/fornecedores"), corpo), tokenRepresentante).andExpect(status().isForbidden());
        comToken(json(put("/fornecedores/{id}", ID_INEXISTENTE), corpo), tokenRepresentante).andExpect(status().isForbidden());
    }

    @Test
    public void representanteNaoPodeCriarNemEditarProdutos() throws Exception {
        String corpo = """
                {"fornecedorId": 1, "codigoProduto": "P-1", "descricao": "Produto"}
                """;

        comToken(json(post("/produtos"), corpo), tokenRepresentante).andExpect(status().isForbidden());
        comToken(json(put("/produtos/{id}", ID_INEXISTENTE), corpo), tokenRepresentante).andExpect(status().isForbidden());
    }

    @Test
    public void respostaDe403DeveVirEmJsonComMensagem() throws Exception {
        ResultActions resultado = comToken(delete("/pedidos/{id}", ID_INEXISTENTE), tokenRepresentante);

        resultado.andExpect(status().isForbidden());
        resultado.andExpect(jsonPath("$.status").value(403));
        resultado.andExpect(jsonPath("$.error").value("Acesso negado"));
        resultado.andExpect(jsonPath("$.message").value("Seu perfil não tem permissão para esta operação"));
        resultado.andExpect(jsonPath("$.path").value("/pedidos/" + ID_INEXISTENTE));
    }

    // -------------------------------------------------------------
    // REPRESENTANTE: o que ele PODE (o dia a dia)
    // -------------------------------------------------------------

    @Test
    public void representantePodeVerTudo() throws Exception {
        for (String rota : new String[]{"/clientes", "/fornecedores", "/produtos", "/pedidos", "/desenvolvimentos"}) {
            comToken(get(rota), tokenRepresentante).andExpect(status().isOk());
        }
    }

    @Test
    public void representantePodeCriarCliente() throws Exception {
        String corpo = """
                {"razaoSocial": "Razão Social", "nomeFantasia": "Cliente do Representante", "cnpj": "12345678000190"}
                """;

        comToken(json(post("/clientes"), corpo), tokenRepresentante)
                .andExpect(status().isCreated());
    }

    @Test
    public void representantePodeEditarClientesDesenvolvimentosEPedidos() throws Exception {
        // Passa pela autorização e chega no service: 404 (id inexistente) ou 422 (body vazio), nunca 403
        comToken(json(put("/clientes/{id}", ID_INEXISTENTE), "{}"), tokenRepresentante)
                .andExpect(status().isUnprocessableEntity());
        comToken(json(put("/desenvolvimentos/{id}", ID_INEXISTENTE), "{}"), tokenRepresentante)
                .andExpect(status().isUnprocessableEntity());
        comToken(json(put("/pedidos/{id}", ID_INEXISTENTE), "{}"), tokenRepresentante)
                .andExpect(status().isUnprocessableEntity());
    }

    // -------------------------------------------------------------
    // ADMIN: pode tudo
    // -------------------------------------------------------------

    @Test
    public void adminPodeApagar() throws Exception {
        // 404 = passou pela autorização e chegou no service (o id não existe)
        for (String rota : new String[]{"/clientes", "/fornecedores", "/produtos", "/pedidos", "/desenvolvimentos"}) {
            comToken(delete(rota + "/{id}", ID_INEXISTENTE), tokenAdmin)
                    .andExpect(status().isNotFound());
        }
    }

    @Test
    public void adminPodeCriarFornecedor() throws Exception {
        String corpo = """
                {"nomeFantasia": "Fornecedor do Admin"}
                """;

        comToken(json(post("/fornecedores"), corpo), tokenAdmin)
                .andExpect(status().isCreated());
    }

    @Test
    public void adminPodeEditarProduto() throws Exception {
        String corpo = """
                {"fornecedorId": 1, "codigoProduto": "P-1", "descricao": "Produto"}
                """;

        comToken(json(put("/produtos/{id}", ID_INEXISTENTE), corpo), tokenAdmin)
                .andExpect(status().isNotFound());
    }

    // -------------------------------------------------------------
    // SEM TOKEN: continua 401 (autenticação vem antes da autorização)
    // -------------------------------------------------------------

    @Test
    public void semTokenDeveSer401ENao403() throws Exception {
        mockMvc.perform(delete("/clientes/{id}", ID_INEXISTENTE))
                .andExpect(status().isUnauthorized());
    }

    // -------------------------------------------------------------
    // USUÁRIOS: listar é só do ADMIN; o /me é de todos
    // -------------------------------------------------------------

    @Test
    public void representanteNaoListaUsuariosMasVeOProprioPerfil() throws Exception {
        comToken(get("/usuarios"), tokenRepresentante).andExpect(status().isForbidden());
        comToken(get("/usuarios/me"), tokenRepresentante).andExpect(status().isOk());
    }

    @Test
    public void adminListaOsUsuariosComPerfilESemSenha() throws Exception {
        comToken(get("/usuarios").param("sort", "email"), tokenAdmin)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].email", hasItem("representante@teste.com")))
                .andExpect(jsonPath("$.content[*].perfil", hasItem("ADMIN")))
                .andExpect(jsonPath("$.content[0].senha").doesNotExist())
                .andExpect(jsonPath("$.page.size").value(20));
    }
}
