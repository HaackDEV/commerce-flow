package com.haackdev.commercial_management.resource;

import com.haackdev.commercial_management.entity.Cliente;
import com.haackdev.commercial_management.entity.Desenvolvimento;
import com.haackdev.commercial_management.entity.Fornecedor;
import com.haackdev.commercial_management.entity.Pedido;
import com.haackdev.commercial_management.entity.Produto;
import com.haackdev.commercial_management.entity.Usuario;
import com.haackdev.commercial_management.entity.enums.RoleUsuario;
import com.haackdev.commercial_management.entity.enums.StatusDesenvolvimento;
import com.haackdev.commercial_management.repository.ClienteRepository;
import com.haackdev.commercial_management.repository.DesenvolvimentoRepository;
import com.haackdev.commercial_management.repository.FornecedorRepository;
import com.haackdev.commercial_management.repository.PedidoRepository;
import com.haackdev.commercial_management.repository.ProdutoRepository;
import com.haackdev.commercial_management.repository.UsuarioRepository;
import com.haackdev.commercial_management.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Testes de Integração da BUSCA NAS LISTAGENS (filtros opcionais dos GET de listagem).
 * Filtros de segurança ativos e banco H2 real: nada é mockado.
 *
 * Regras aprovadas:
 * - Todo filtro é opcional, combina com a paginação e com os outros filtros.
 * - O texto ignora maiúsculas e acentos ("calcados" acha "Calçados").
 * - O CNPJ ignora a pontuação ("12.345.678/0001-90" acha "12345678000190").
 * - A carteira continua valendo: o filtro só procura dentro do que a pessoa já podia ver.
 *
 * Cenário: a Ana tem 2 clientes e o Bruno 1, cada um com pedidos e desenvolvimentos.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
public class BuscaNasListagensTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private ClienteRepository clienteRepository;
    @Autowired private PedidoRepository pedidoRepository;
    @Autowired private DesenvolvimentoRepository desenvolvimentoRepository;
    @Autowired private FornecedorRepository fornecedorRepository;
    @Autowired private ProdutoRepository produtoRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private JwtService jwtService;

    private String tokenAna;
    private String tokenAdmin;

    private Cliente peFirme;   // da Ana, Blumenau
    private Cliente saoJoao;   // da Ana, Jaraguá do Sul
    private Cliente doBruno;   // do Bruno, Blumenau
    private Fornecedor beta;

    @BeforeEach
    void setUp() {
        Usuario ana = criarUsuario("ana@teste.com", RoleUsuario.ROLE_REPRESENTANTE);
        Usuario bruno = criarUsuario("bruno@teste.com", RoleUsuario.ROLE_REPRESENTANTE);
        criarUsuario("admin@teste.com", RoleUsuario.ROLE_ADMIN);
        tokenAna = jwtService.generateToken("ana@teste.com");
        tokenAdmin = jwtService.generateToken("admin@teste.com");

        peFirme = criarCliente(ana, "Calçados Pé Firme Ltda", "Pé Firme", "12345678000190", "Blumenau");
        saoJoao = criarCliente(ana, "Indústria São João S.A.", "São João", "98765432000110", "Jaraguá do Sul");
        doBruno = criarCliente(bruno, "Calçados do Bruno Ltda", "Bruno Calçados", "11122233000144", "Blumenau");

        criarPedido(peFirme, "2026-10-05");
        criarPedido(peFirme, "2026-11-20");
        criarPedido(saoJoao, "2026-12-01");
        criarPedido(doBruno, "2026-11-20");

        Fornecedor alfa = fornecedorRepository.save(new Fornecedor(null, "Alfa"));
        beta = fornecedorRepository.save(new Fornecedor(null, "Beta"));
        Produto tenis = criarProduto(alfa, "ALF-001", "Tênis Corrida");
        criarProduto(alfa, "ALF-002", "Sandália Couro");
        criarProduto(beta, "BET-001", "Bota Couro");

        criarDesenvolvimento(peFirme, tenis, StatusDesenvolvimento.APROVADO, "2026-10-10");
        criarDesenvolvimento(saoJoao, tenis, StatusDesenvolvimento.EM_ANALISE, "2026-11-15");
        criarDesenvolvimento(doBruno, tenis, StatusDesenvolvimento.APROVADO, "2026-11-15");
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

    private Cliente criarCliente(Usuario dono, String razaoSocial, String nomeFantasia, String cnpj, String cidade) {
        Cliente cliente = new Cliente();
        cliente.setRazaoSocial(razaoSocial);
        cliente.setNomeFantasia(nomeFantasia);
        cliente.setCnpj(cnpj);
        cliente.setCidade(cidade);
        cliente.setRepresentante(dono);
        return clienteRepository.save(cliente);
    }

    private void criarPedido(Cliente cliente, String data) {
        Pedido pedido = new Pedido();
        pedido.setCliente(cliente);
        pedido.setDataPedido(LocalDate.parse(data));
        pedidoRepository.save(pedido);
    }

    private Produto criarProduto(Fornecedor fornecedor, String codigo, String descricao) {
        return produtoRepository.save(new Produto(null, fornecedor, codigo, descricao, "Calçado", "Preto",
                "Couro", new BigDecimal("50.00"), new BigDecimal("100.00")));
    }

    private void criarDesenvolvimento(Cliente cliente, Produto produto, StatusDesenvolvimento status, String data) {
        Desenvolvimento desenvolvimento = new Desenvolvimento();
        desenvolvimento.setCliente(cliente);
        desenvolvimento.setProduto(produto);
        desenvolvimento.setTipo("Amostra");
        desenvolvimento.setStatus(status);
        desenvolvimento.setDataSolicitacao(LocalDate.parse(data));
        desenvolvimentoRepository.save(desenvolvimento);
    }

    private ResultActions listar(String url, String token) throws Exception {
        return mockMvc.perform(get(url).header("Authorization", "Bearer " + token));
    }

    // Passa o valor como parâmetro (sem montar a URL na mão), para caracteres como % e espaço chegarem como são
    private ResultActions listarClientesComBusca(String busca, String token) throws Exception {
        return mockMvc.perform(get("/clientes").param("busca", busca).header("Authorization", "Bearer " + token));
    }

    // -------------------------------------------------------------
    // CLIENTES: busca (nome ou CNPJ) e cidade
    // -------------------------------------------------------------

    @Test
    public void buscaDeClienteIgnoraMaiusculasEAcentos() throws Exception {
        listar("/clientes?busca=SAO JOAO", tokenAna)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value(saoJoao.getId()));
    }

    @Test
    public void buscaDeClienteProcuraTambemNoNomeFantasia() throws Exception {
        listar("/clientes?busca=pe firme", tokenAna)
                .andExpect(jsonPath("$.page.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value(peFirme.getId()));
    }

    @Test
    public void buscaDoRepresentanteSoProcuraNaCarteiraDele() throws Exception {
        // "calcados" existe na Ana e no Bruno, mas a Ana só acha o dela
        listar("/clientes?busca=calcados", tokenAna)
                .andExpect(jsonPath("$.page.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value(peFirme.getId()));
    }

    @Test
    public void buscaDoAdminProcuraEmTodos() throws Exception {
        listar("/clientes?busca=calcados", tokenAdmin)
                .andExpect(jsonPath("$.page.totalElements").value(2))
                .andExpect(jsonPath("$.content[*].id").value(containsInAnyOrder(
                        peFirme.getId().intValue(), doBruno.getId().intValue())));
    }

    @Test
    public void buscaPorCnpjIgnoraPontuacao() throws Exception {
        listar("/clientes?busca=12.345.678/0001-90", tokenAna)
                .andExpect(jsonPath("$.page.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value(peFirme.getId()));
    }

    @Test
    public void buscaPorParteDoCnpjFunciona() throws Exception {
        listar("/clientes?busca=98765432", tokenAna)
                .andExpect(jsonPath("$.page.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value(saoJoao.getId()));
    }

    @Test
    public void buscaComLetrasNaoProcuraNoCnpj() throws Exception {
        // "pe 1" não está em nenhum nome; o 1 não pode puxar clientes pelo CNPJ
        listar("/clientes?busca=pe 1", tokenAna)
                .andExpect(jsonPath("$.page.totalElements").value(0));
    }

    @Test
    public void caracteresCuringaDoLikeSaoProcuradosLiteralmente() throws Exception {
        // Sem o escape, "%" e "_" casariam com qualquer nome
        listarClientesComBusca("%", tokenAdmin).andExpect(jsonPath("$.page.totalElements").value(0));
        listarClientesComBusca("_", tokenAdmin).andExpect(jsonPath("$.page.totalElements").value(0));
    }

    @Test
    public void filtroDeCidadeIgnoraMaiusculasEAcentos() throws Exception {
        listar("/clientes?cidade=jaragua do sul", tokenAna)
                .andExpect(jsonPath("$.page.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value(saoJoao.getId()));
    }

    @Test
    public void filtroDeCidadeRespeitaACarteira() throws Exception {
        listar("/clientes?cidade=Blumenau", tokenAna).andExpect(jsonPath("$.page.totalElements").value(1));
        listar("/clientes?cidade=Blumenau", tokenAdmin).andExpect(jsonPath("$.page.totalElements").value(2));
    }

    @Test
    public void filtrosCombinamComAPaginacao() throws Exception {
        listar("/clientes?busca=calcados&size=1&sort=razaoSocial", tokenAdmin)
                .andExpect(jsonPath("$.page.totalElements").value(2))
                .andExpect(jsonPath("$.page.totalPages").value(2))
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].id").value(peFirme.getId()));
    }

    @Test
    public void buscaEmBrancoEhIgnorada() throws Exception {
        listarClientesComBusca("   ", tokenAna).andExpect(jsonPath("$.page.totalElements").value(2));
    }

    @Test
    public void ordenacaoInvalidaContinuaDando400() throws Exception {
        listar("/clientes?busca=calcados&sort=campoQueNaoExiste", tokenAna).andExpect(status().isBadRequest());
    }

    // -------------------------------------------------------------
    // PEDIDOS: cliente e período
    // -------------------------------------------------------------

    @Test
    public void pedidosFiltradosPorCliente() throws Exception {
        listar("/pedidos?clienteId=" + peFirme.getId(), tokenAna)
                .andExpect(jsonPath("$.page.totalElements").value(2))
                .andExpect(jsonPath("$.content[*].clienteId").value(containsInAnyOrder(
                        peFirme.getId().intValue(), peFirme.getId().intValue())));
    }

    @Test
    public void filtrarPorClienteDeOutroRepresentanteVoltaVazio() throws Exception {
        // O filtro não fura a carteira: volta lista vazia, não os pedidos do Bruno
        listar("/pedidos?clienteId=" + doBruno.getId(), tokenAna)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.totalElements").value(0));
    }

    @Test
    public void pedidosAPartirDeUmaData() throws Exception {
        // Ana: 20/11 e 01/12 (o de 20/11 do Bruno não entra)
        listar("/pedidos?dataInicio=2026-11-01", tokenAna).andExpect(jsonPath("$.page.totalElements").value(2));
        listar("/pedidos?dataInicio=2026-11-01", tokenAdmin).andExpect(jsonPath("$.page.totalElements").value(3));
    }

    @Test
    public void periodoIncluiOsDoisDias() throws Exception {
        listar("/pedidos?dataInicio=2026-11-20&dataFim=2026-11-20", tokenAna)
                .andExpect(jsonPath("$.page.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].dataPedido").value("2026-11-20"));
    }

    @Test
    public void dataEmFormatoInvalidoDa422ComMensagemLegivel() throws Exception {
        // A data vai no formato ISO (AAAA-MM-DD); a mensagem não pode expor nomes de classes Java
        listar("/pedidos?dataInicio=20/11/2026", tokenAna)
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.errors[0].fieldName").value("dataInicio"))
                .andExpect(jsonPath("$.errors[0].message").value("Valor inválido: '20/11/2026'"));
    }

    // -------------------------------------------------------------
    // DESENVOLVIMENTOS: cliente, status e período de solicitação
    // -------------------------------------------------------------

    @Test
    public void desenvolvimentosFiltradosPorStatus() throws Exception {
        listar("/desenvolvimentos?status=APROVADO", tokenAna)
                .andExpect(jsonPath("$.page.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].clienteId").value(peFirme.getId()));
        listar("/desenvolvimentos?status=APROVADO", tokenAdmin).andExpect(jsonPath("$.page.totalElements").value(2));
    }

    @Test
    public void desenvolvimentosFiltradosPorClienteEPeriodo() throws Exception {
        listar("/desenvolvimentos?clienteId=" + saoJoao.getId() + "&dataInicio=2026-11-01&dataFim=2026-11-30", tokenAna)
                .andExpect(jsonPath("$.page.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].status").value("EM_ANALISE"));
        listar("/desenvolvimentos?dataFim=2026-10-31", tokenAna)
                .andExpect(jsonPath("$.page.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].clienteId").value(peFirme.getId()));
    }

    @Test
    public void statusInvalidoDa422ComMensagemLegivel() throws Exception {
        listar("/desenvolvimentos?status=QUALQUER", tokenAna)
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.errors[0].fieldName").value("status"))
                .andExpect(jsonPath("$.errors[0].message").value("Valor inválido: 'QUALQUER'"));
    }

    // -------------------------------------------------------------
    // PRODUTOS: busca (código ou descrição) e fornecedor
    // -------------------------------------------------------------

    @Test
    public void buscaDeProdutoPelaDescricaoSemAcento() throws Exception {
        listar("/produtos?busca=tenis", tokenAna)
                .andExpect(jsonPath("$.page.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].codigoProduto").value("ALF-001"));
    }

    @Test
    public void buscaDeProdutoPeloCodigo() throws Exception {
        listar("/produtos?busca=alf", tokenAna).andExpect(jsonPath("$.page.totalElements").value(2));
    }

    @Test
    public void buscaDeProdutoCombinadaComFornecedor() throws Exception {
        listar("/produtos?busca=couro", tokenAna).andExpect(jsonPath("$.page.totalElements").value(2));
        listar("/produtos?busca=couro&fornecedorId=" + beta.getId(), tokenAna)
                .andExpect(jsonPath("$.page.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].codigoProduto").value("BET-001"));
    }
}
