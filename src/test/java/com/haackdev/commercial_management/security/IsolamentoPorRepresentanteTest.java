package com.haackdev.commercial_management.security;

import com.haackdev.commercial_management.entity.Fornecedor;
import com.haackdev.commercial_management.entity.Produto;
import com.haackdev.commercial_management.entity.Usuario;
import com.haackdev.commercial_management.entity.enums.RoleUsuario;
import com.haackdev.commercial_management.repository.FornecedorRepository;
import com.haackdev.commercial_management.repository.ProdutoRepository;
import com.haackdev.commercial_management.repository.UsuarioRepository;
import com.jayway.jsonpath.JsonPath;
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

import java.math.BigDecimal;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Testes de Integração do ISOLAMENTO POR REPRESENTANTE (a carteira de cada um).
 * Filtros de segurança ativos e banco H2 real: nada é mockado.
 *
 * Regra aprovada:
 * - Cada cliente pertence a um representante (quem cadastrou).
 * - Pedidos e desenvolvimentos seguem o dono do cliente.
 * - O representante só vê e mexe na carteira dele. O que é de outro dá 404,
 *   como se não existisse (igual ao GitHub com repositório privado).
 * - O ADMIN vê tudo e pode transferir um cliente para outro representante.
 *
 * Cenário montado antes de cada teste: a Ana e o Bruno são representantes,
 * cada um com um cliente, um pedido e um desenvolvimento.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
public class IsolamentoPorRepresentanteTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private FornecedorRepository fornecedorRepository;

    @Autowired
    private ProdutoRepository produtoRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    private Usuario ana;
    private Usuario bruno;
    private String tokenAna;
    private String tokenBruno;
    private String tokenAdmin;
    private Long produtoId;

    private Long clienteDaAna;
    private Long pedidoDaAna;
    private Long desenvolvimentoDaAna;
    private Long clienteDoBruno;
    private Long pedidoDoBruno;

    @BeforeEach
    void setUp() throws Exception {
        ana = criarUsuario("ana@teste.com", RoleUsuario.ROLE_REPRESENTANTE);
        bruno = criarUsuario("bruno@teste.com", RoleUsuario.ROLE_REPRESENTANTE);
        criarUsuario("admin@teste.com", RoleUsuario.ROLE_ADMIN);
        tokenAna = jwtService.generateToken("ana@teste.com");
        tokenBruno = jwtService.generateToken("bruno@teste.com");
        tokenAdmin = jwtService.generateToken("admin@teste.com");

        // O catálogo é compartilhado: não tem dono
        Fornecedor fornecedor = fornecedorRepository.save(new Fornecedor(null, "Fornecedor Teste"));
        produtoId = produtoRepository.save(new Produto(null, fornecedor, "P-1", "Produto Teste", "Tênis", "Azul",
                "Couro", new BigDecimal("50.00"), new BigDecimal("100.00"))).getId();

        // Cada um cadastra o próprio cliente pela API, como no uso real
        clienteDaAna = criarCliente(tokenAna, "11111111000111");
        pedidoDaAna = criarPedido(tokenAna, clienteDaAna);
        desenvolvimentoDaAna = criarDesenvolvimento(tokenAna, clienteDaAna);

        clienteDoBruno = criarCliente(tokenBruno, "22222222000122");
        pedidoDoBruno = criarPedido(tokenBruno, clienteDoBruno);
    }

    // -------------------------------------------------------------
    // Ajudantes
    // -------------------------------------------------------------

    private Usuario criarUsuario(String email, RoleUsuario role) {
        Usuario usuario = new Usuario();
        usuario.setNome("Usuario " + email);
        usuario.setEmail(email);
        usuario.setSenha(passwordEncoder.encode("senha123"));
        usuario.setRole(role);
        return usuarioRepository.save(usuario);
    }

    private ResultActions comToken(MockHttpServletRequestBuilder requisicao, String token) throws Exception {
        return mockMvc.perform(requisicao.header("Authorization", "Bearer " + token));
    }

    private MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder requisicao, String corpo) {
        return requisicao.contentType(MediaType.APPLICATION_JSON).content(corpo);
    }

    private Long idDaResposta(ResultActions resultado) throws Exception {
        String corpo = resultado.andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(corpo, "$.id")).longValue();
    }

    private String corpoCliente(String cnpj) {
        return """
                {"razaoSocial": "Cliente %s", "nomeFantasia": "Cliente %s", "cnpj": "%s"}
                """.formatted(cnpj, cnpj, cnpj);
    }

    private String corpoPedido(Long clienteId) {
        return """
                {"clienteId": %d, "dataPedido": "2026-12-16", "condicaoPagamento": "Boleto", "parcelas": "1x",
                 "itens": [{"produtoId": %d, "quantidade": 1, "valorUnitario": 100.00}]}
                """.formatted(clienteId, produtoId);
    }

    private String corpoDesenvolvimento(Long clienteId) {
        return """
                {"clienteId": %d, "produtoId": %d, "tipo": "Amostra", "dataSolicitacao": "2026-12-16",
                 "status": "APROVADO", "virouPedido": false, "valorConvertido": 100.00}
                """.formatted(clienteId, produtoId);
    }

    private Long criarCliente(String token, String cnpj) throws Exception {
        return idDaResposta(comToken(json(post("/clientes"), corpoCliente(cnpj)), token).andExpect(status().isCreated()));
    }

    private Long criarPedido(String token, Long clienteId) throws Exception {
        return idDaResposta(comToken(json(post("/pedidos"), corpoPedido(clienteId)), token).andExpect(status().isCreated()));
    }

    private Long criarDesenvolvimento(String token, Long clienteId) throws Exception {
        return idDaResposta(comToken(json(post("/desenvolvimentos"), corpoDesenvolvimento(clienteId)), token).andExpect(status().isCreated()));
    }

    // -------------------------------------------------------------
    // DONO: quem cadastra vira o representante
    // -------------------------------------------------------------

    @Test
    public void clienteNovoNasceNaCarteiraDeQuemCadastrou() throws Exception {
        comToken(get("/clientes/{id}", clienteDaAna), tokenAna)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.representanteId").value(ana.getId()))
                .andExpect(jsonPath("$.representanteNome").value(ana.getNome()));
    }

    // -------------------------------------------------------------
    // REPRESENTANTE: só a carteira dele
    // -------------------------------------------------------------

    @Test
    public void listagensDoRepresentanteMostramSoACarteiraDele() throws Exception {
        comToken(get("/clientes"), tokenBruno)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].id", hasItem(clienteDoBruno.intValue())))
                .andExpect(jsonPath("$.content[*].id", not(hasItem(clienteDaAna.intValue()))))
                .andExpect(jsonPath("$.page.totalElements").value(1));

        comToken(get("/pedidos"), tokenBruno)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].id", hasItem(pedidoDoBruno.intValue())))
                .andExpect(jsonPath("$.content[*].id", not(hasItem(pedidoDaAna.intValue()))));

        comToken(get("/desenvolvimentos"), tokenBruno)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].id", not(hasItem(desenvolvimentoDaAna.intValue()))));
    }

    @Test
    public void listagemFiltradaContinuaRecusandoOrdenacaoInvalida() throws Exception {
        // A consulta da carteira é outra (findByRepresentante), mas o sort inválido segue dando 400, e não 500
        comToken(get("/clientes").param("sort", "campoQueNaoExiste"), tokenBruno).andExpect(status().isBadRequest());
        comToken(get("/pedidos").param("sort", "campoQueNaoExiste"), tokenBruno).andExpect(status().isBadRequest());
    }

    @Test
    public void dadoDeOutroRepresentanteResponde404ComoSeNaoExistisse() throws Exception {
        comToken(get("/clientes/{id}", clienteDaAna), tokenBruno).andExpect(status().isNotFound());
        comToken(get("/pedidos/{id}", pedidoDaAna), tokenBruno).andExpect(status().isNotFound());
        comToken(get("/desenvolvimentos/{id}", desenvolvimentoDaAna), tokenBruno).andExpect(status().isNotFound());
    }

    @Test
    public void representanteNaoEditaDadoDeOutro() throws Exception {
        comToken(json(put("/clientes/{id}", clienteDaAna), corpoCliente("33333333000133")), tokenBruno)
                .andExpect(status().isNotFound());
        comToken(json(put("/pedidos/{id}", pedidoDaAna), corpoPedido(clienteDaAna)), tokenBruno)
                .andExpect(status().isNotFound());
        comToken(json(put("/desenvolvimentos/{id}", desenvolvimentoDaAna), corpoDesenvolvimento(clienteDaAna)), tokenBruno)
                .andExpect(status().isNotFound());
        comToken(post("/desenvolvimentos/{id}/converter-em-pedido", desenvolvimentoDaAna), tokenBruno)
                .andExpect(status().isNotFound());

        // E o cliente da Ana continua como estava
        comToken(get("/clientes/{id}", clienteDaAna), tokenAna)
                .andExpect(jsonPath("$.cnpj").value("11111111000111"));
    }

    @Test
    public void representanteNaoCriaNadaEmClienteDeOutro() throws Exception {
        comToken(json(post("/pedidos"), corpoPedido(clienteDaAna)), tokenBruno).andExpect(status().isNotFound());
        comToken(json(post("/desenvolvimentos"), corpoDesenvolvimento(clienteDaAna)), tokenBruno).andExpect(status().isNotFound());
    }

    @Test
    public void representanteNaoMovePedidoDeleParaClienteDeOutro() throws Exception {
        comToken(json(put("/pedidos/{id}", pedidoDoBruno), corpoPedido(clienteDaAna)), tokenBruno)
                .andExpect(status().isNotFound());

        comToken(get("/pedidos/{id}", pedidoDoBruno), tokenBruno)
                .andExpect(jsonPath("$.clienteId").value(clienteDoBruno));
    }

    // -------------------------------------------------------------
    // ADMIN: vê tudo
    // -------------------------------------------------------------

    @Test
    public void adminVeOsDadosDeTodosOsRepresentantes() throws Exception {
        comToken(get("/clientes"), tokenAdmin)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].id", hasItem(clienteDaAna.intValue())))
                .andExpect(jsonPath("$.content[*].id", hasItem(clienteDoBruno.intValue())));

        comToken(get("/pedidos/{id}", pedidoDaAna), tokenAdmin).andExpect(status().isOk());
        comToken(get("/desenvolvimentos/{id}", desenvolvimentoDaAna), tokenAdmin).andExpect(status().isOk());
    }

    // -------------------------------------------------------------
    // TRANSFERÊNCIA (só ADMIN)
    // -------------------------------------------------------------

    @Test
    public void transferenciaLevaClienteEPedidosParaONovoRepresentante() throws Exception {
        comToken(json(put("/clientes/{id}/representante", clienteDaAna), "{\"representanteId\": %d}".formatted(bruno.getId())), tokenAdmin)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.representanteId").value(bruno.getId()));

        // Agora é do Bruno, com os pedidos e desenvolvimentos junto
        comToken(get("/clientes/{id}", clienteDaAna), tokenBruno).andExpect(status().isOk());
        comToken(get("/pedidos/{id}", pedidoDaAna), tokenBruno).andExpect(status().isOk());
        comToken(get("/desenvolvimentos/{id}", desenvolvimentoDaAna), tokenBruno).andExpect(status().isOk());

        // E a Ana deixa de ver
        comToken(get("/clientes/{id}", clienteDaAna), tokenAna).andExpect(status().isNotFound());
        comToken(get("/pedidos/{id}", pedidoDaAna), tokenAna).andExpect(status().isNotFound());
    }

    @Test
    public void transferenciaParaUsuarioInexistenteResponde404() throws Exception {
        comToken(json(put("/clientes/{id}/representante", clienteDaAna), "{\"representanteId\": 999999}"), tokenAdmin)
                .andExpect(status().isNotFound());

        comToken(get("/clientes/{id}", clienteDaAna), tokenAna).andExpect(status().isOk());
    }

    @Test
    public void representanteNaoTransfereNemOProprioCliente() throws Exception {
        comToken(json(put("/clientes/{id}/representante", clienteDaAna), "{\"representanteId\": %d}".formatted(bruno.getId())), tokenAna)
                .andExpect(status().isForbidden());

        comToken(get("/clientes/{id}", clienteDaAna), tokenAna).andExpect(status().isOk());
    }
}
