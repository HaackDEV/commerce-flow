package com.haackdev.commercial_management.config;

import com.haackdev.commercial_management.entity.Usuario;
import com.haackdev.commercial_management.entity.enums.RoleUsuario;
import com.haackdev.commercial_management.repository.UsuarioRepository;
import com.haackdev.commercial_management.security.JwtService;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

/**
 * Garante que o Swagger NÃO mente sobre os erros de segurança.
 *
 * Lê o /v3/api-docs gerado e, para cada endpoint, faz a requisição de verdade:
 * - sem token: responde 401 se, e somente se, o Swagger documenta 401;
 * - como REPRESENTANTE: responde 403 se, e somente se, o Swagger documenta 403.
 *
 * Se alguém mudar uma regra no WebSecurityConfig e esquecer o OpenApiErrorResponsesConfig
 * (ou o contrário), este teste falha.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
public class OpenApiErrorResponsesTest {

    private static final String ID_INEXISTENTE = "999999";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JsonMapper jsonMapper;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    private JsonNode apiDocs;
    private String tokenRepresentante;

    @BeforeEach
    void setUp() throws Exception {
        String json = mockMvc.perform(get("/v3/api-docs")).andReturn().getResponse().getContentAsString();
        apiDocs = jsonMapper.readTree(json);

        Usuario representante = new Usuario();
        representante.setNome("Representante");
        representante.setEmail("representante-swagger@teste.com");
        representante.setSenha(passwordEncoder.encode("senha123"));
        representante.setRole(RoleUsuario.ROLE_REPRESENTANTE);
        usuarioRepository.save(representante);
        tokenRepresentante = jwtService.generateToken(representante.getEmail());
    }

    /** Um endpoint do Swagger: método, rota e os códigos de resposta documentados. */
    private record Endpoint(String metodo, String rota, JsonNode respostas) {
        boolean documenta(String codigo) {
            return respostas.has(codigo);
        }

        @Override
        public String toString() {
            return metodo + " " + rota;
        }
    }

    private List<Endpoint> endpointsDocumentados() {
        List<Endpoint> endpoints = new ArrayList<>();
        for (Map.Entry<String, JsonNode> path : apiDocs.get("paths").properties()) {
            for (Map.Entry<String, JsonNode> operacao : path.getValue().properties()) {
                endpoints.add(new Endpoint(operacao.getKey().toUpperCase(), path.getKey(), operacao.getValue().get("responses")));
            }
        }
        return endpoints;
    }

    private MockHttpServletRequestBuilder requisicao(Endpoint endpoint) {
        String url = endpoint.rota().replace("{id}", ID_INEXISTENTE);
        MockHttpServletRequestBuilder builder = request(HttpMethod.valueOf(endpoint.metodo()), url);
        if (endpoint.metodo().equals("POST") || endpoint.metodo().equals("PUT")) {
            builder.contentType(MediaType.APPLICATION_JSON).content("{}");
        }
        return builder;
    }

    private Endpoint endpoint(String metodo, String rota) {
        return endpointsDocumentados().stream()
                .filter(e -> e.metodo().equals(metodo) && e.rota().equals(rota))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Endpoint não está no Swagger: " + metodo + " " + rota));
    }

    // -------------------------------------------------------------
    // O Swagger bate com o comportamento real
    // -------------------------------------------------------------

    @Test
    public void todoEndpointDevolve401SomenteQuandoOSwaggerDocumenta401() throws Exception {
        List<Endpoint> endpoints = endpointsDocumentados();
        Assertions.assertTrue(endpoints.size() > 20, "Esperava encontrar os endpoints no /v3/api-docs");

        for (Endpoint endpoint : endpoints) {
            int status = mockMvc.perform(requisicao(endpoint)).andReturn().getResponse().getStatus();
            Assertions.assertEquals(endpoint.documenta("401"), status == 401,
                    endpoint + " respondeu " + status + " sem token, mas o Swagger "
                            + (endpoint.documenta("401") ? "documenta" : "não documenta") + " 401");
        }
    }

    @Test
    public void todoEndpointDevolve403SomenteQuandoOSwaggerDocumenta403() throws Exception {
        for (Endpoint endpoint : endpointsDocumentados()) {
            MockHttpServletRequestBuilder builder = requisicao(endpoint)
                    .header("Authorization", "Bearer " + tokenRepresentante);
            int status = mockMvc.perform(builder).andReturn().getResponse().getStatus();
            Assertions.assertEquals(endpoint.documenta("403"), status == 403,
                    endpoint + " respondeu " + status + " para REPRESENTANTE, mas o Swagger "
                            + (endpoint.documenta("403") ? "documenta" : "não documenta") + " 403");
        }
    }

    // -------------------------------------------------------------
    // Exemplos legíveis das regras
    // -------------------------------------------------------------

    @Test
    public void deleteDocumenta401_403E404() {
        Endpoint delete = endpoint("DELETE", "/pedidos/{id}");

        Assertions.assertTrue(delete.documenta("401"));
        Assertions.assertTrue(delete.documenta("403"));
        Assertions.assertTrue(delete.documenta("404"));
    }

    @Test
    public void insertComBodyValidadoDocumenta422() {
        Assertions.assertTrue(endpoint("POST", "/clientes").documenta("422"));
        Assertions.assertFalse(endpoint("POST", "/clientes").documenta("403")); // representante pode criar cliente
        Assertions.assertTrue(endpoint("POST", "/produtos").documenta("403"));  // catálogo: só ADMIN
    }

    @Test
    public void listagemDocumenta400DeOrdenacaoInvalida() {
        Endpoint listagem = endpoint("GET", "/clientes");

        Assertions.assertTrue(listagem.documenta("400"));
        Assertions.assertFalse(listagem.documenta("404"));
    }

    @Test
    public void loginECadastroSaoPublicosSemCadeado() {
        for (Endpoint publico : List.of(endpoint("POST", "/auth/login"), endpoint("POST", "/usuarios"))) {
            Assertions.assertFalse(publico.documenta("401"), publico + " não deveria documentar 401");
        }
        JsonNode security = apiDocs.get("paths").get("/auth/login").get("post").get("security");
        Assertions.assertTrue(security != null && security.isEmpty(), "O login não deveria pedir token no Swagger");
    }

    @Test
    public void formatosDeErroEstaoNosSchemas() {
        JsonNode schemas = apiDocs.get("components").get("schemas");

        Assertions.assertTrue(schemas.has("StandardError"));
        Assertions.assertTrue(schemas.has("ValidationError"));
    }
}
