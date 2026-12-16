package com.haackdev.commercial_management.security;

import com.haackdev.commercial_management.entity.Usuario;
import com.haackdev.commercial_management.entity.enums.RoleUsuario;
import com.haackdev.commercial_management.repository.UsuarioRepository;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Testes de Integração das regras de segurança (SecurityFilterChain + JwtAuthFilter).
 * Diferente dos outros ResourceTests, aqui os filtros do Spring Security ESTÃO ativos
 * e o banco é o H2 real do perfil de teste: nada é mockado.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class SecurityRulesTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private UsuarioRepository usuarioRepository;

    private ResultActions cadastrar(String email, String senha) throws Exception {
        String corpoJson = """
                {"nome": "Usuario Teste", "email": "%s", "senha": "%s"}
                """.formatted(email, senha);

        return mockMvc.perform(post("/usuarios")
                .content(corpoJson)
                .contentType(MediaType.APPLICATION_JSON));
    }

    private ResultActions login(String email, String senha) throws Exception {
        String corpoJson = """
                {"email": "%s", "senha": "%s"}
                """.formatted(email, senha);

        return mockMvc.perform(post("/auth/login")
                .content(corpoJson)
                .contentType(MediaType.APPLICATION_JSON));
    }

    // -------------------------------------------------------------
    // ROTAS PÚBLICAS
    // -------------------------------------------------------------

    @Test
    public void cadastroDeUsuarioDeveSerPublicoESemSenhaNaResposta() throws Exception {
        ResultActions resultado = cadastrar("publico@teste.com", "senha123");

        resultado.andExpect(status().isCreated()); // HTTP 201 sem enviar token
        resultado.andExpect(jsonPath("$.email").value("publico@teste.com"));
        resultado.andExpect(jsonPath("$.senha").doesNotExist()); // a senha nunca volta na resposta
    }

    @Test
    public void raizDoSiteDeveRedirecionarParaOSwagger() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl("/swagger-ui/index.html"));
    }

    // -------------------------------------------------------------
    // ROTAS PROTEGIDAS
    // -------------------------------------------------------------

    @Test
    public void rotaProtegidaDeveNegarAcessoSemToken() throws Exception {
        ResultActions resultado = mockMvc.perform(get("/clientes"));

        resultado.andExpect(status().isUnauthorized()); // HTTP 401: falta autenticação
        resultado.andExpect(jsonPath("$.message").value("Token ausente, inválido ou expirado"));
        resultado.andExpect(jsonPath("$.path").value("/clientes"));
    }

    @Test
    public void rotaProtegidaDeveNegarAcessoComTokenInvalido() throws Exception {
        ResultActions resultado = mockMvc.perform(get("/clientes")
                .header("Authorization", "Bearer token-invalido"));

        resultado.andExpect(status().isUnauthorized());
    }

    @Test
    public void rotaProtegidaDeveNegarAcessoComTokenDeUsuarioInexistente() throws Exception {
        // Token assinado corretamente, mas para um email que não está no banco
        String token = jwtService.generateToken("fantasma@teste.com");

        ResultActions resultado = mockMvc.perform(get("/clientes")
                .header("Authorization", "Bearer " + token));

        resultado.andExpect(status().isUnauthorized());
    }

    // -------------------------------------------------------------
    // FLUXO COMPLETO: CADASTRO -> LOGIN -> ROTA PROTEGIDA
    // -------------------------------------------------------------

    @Test
    public void fluxoCompletoDeveCadastrarLogarEAcessarRotaProtegida() throws Exception {
        // ARRANGE: cadastra e faz login
        cadastrar("fluxo@teste.com", "senha123").andExpect(status().isCreated());

        String respostaLogin = login("fluxo@teste.com", "senha123")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn().getResponse().getContentAsString();

        String token = JsonPath.read(respostaLogin, "$.token");

        // ACT: usa o token na rota protegida
        ResultActions resultado = mockMvc.perform(get("/clientes")
                .header("Authorization", "Bearer " + token));

        // ASSERT
        resultado.andExpect(status().isOk());
    }

    // -------------------------------------------------------------
    // USUÁRIO LOGADO (GET /usuarios/me)
    // -------------------------------------------------------------

    @Test
    public void meDeveExigirToken() throws Exception {
        mockMvc.perform(get("/usuarios/me")).andExpect(status().isUnauthorized());
    }

    @Test
    public void meDeveDevolverODonoDoTokenSemSenha() throws Exception {
        cadastrar("me@teste.com", "senha123").andExpect(status().isCreated());
        String token = jwtService.generateToken("me@teste.com");

        mockMvc.perform(get("/usuarios/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("me@teste.com"))
                .andExpect(jsonPath("$.nome").value("Usuario Teste"))
                .andExpect(jsonPath("$.perfil").value("REPRESENTANTE"))
                .andExpect(jsonPath("$.senha").doesNotExist());
    }

    @Test
    public void meDeveMostrarPromocaoNaHoraSemNovoLogin() throws Exception {
        cadastrar("promovido@teste.com", "senha123").andExpect(status().isCreated());
        String token = jwtService.generateToken("promovido@teste.com"); // token emitido ANTES da promoção

        Usuario usuario = usuarioRepository.findByEmail("promovido@teste.com").orElseThrow();
        usuario.setRole(RoleUsuario.ROLE_ADMIN);
        usuarioRepository.save(usuario);

        mockMvc.perform(get("/usuarios/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.perfil").value("ADMIN"));
    }

    @Test
    public void loginDeveFalharQuandoSenhaEstiverErrada() throws Exception {
        cadastrar("senha-errada@teste.com", "senha123").andExpect(status().isCreated());

        ResultActions resultado = login("senha-errada@teste.com", "outra-senha");

        resultado.andExpect(status().isUnauthorized()); // HTTP 401, e não 500
        resultado.andExpect(jsonPath("$.message").value("Email ou senha inválidos"));
    }

    @Test
    public void loginDeveFalharComMesmaMensagemQuandoEmailNaoExistir() throws Exception {
        ResultActions resultado = login("nao-cadastrado@teste.com", "senha123");

        // Mesma resposta da senha errada: quem tenta logar não descobre quais emails existem
        resultado.andExpect(status().isUnauthorized());
        resultado.andExpect(jsonPath("$.message").value("Email ou senha inválidos"));
    }
}
