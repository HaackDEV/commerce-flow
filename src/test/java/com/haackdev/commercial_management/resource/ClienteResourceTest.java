package com.haackdev.commercial_management.resource;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.haackdev.commercial_management.dto.request.ClienteRequest;
import com.haackdev.commercial_management.dto.request.TransferenciaClienteRequest;
import com.haackdev.commercial_management.dto.response.ClienteResponse;
import com.haackdev.commercial_management.security.JwtService;
import com.haackdev.commercial_management.security.UserDetailsServiceImpl;
import com.haackdev.commercial_management.service.ClienteService;
import com.haackdev.commercial_management.service.exceptions.DatabaseException;
import com.haackdev.commercial_management.service.exceptions.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.mockito.ArgumentCaptor;
import org.junit.jupiter.api.Assertions;

import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Testes de Integração da Camada Web (Controller) para a entidade Cliente.
 * Usa Mocks (MockitoBean) para isolar a camada de serviço.
 */
@WebMvcTest(ClienteResource.class)
@AutoConfigureMockMvc(addFilters = false)
public class ClienteResourceTest {

    @Autowired
    private MockMvc mockMvc; // Ferramenta do Spring para simular requisições HTTP

    @MockitoBean
    private ClienteService service; // Mock da camada de serviço. Em Spring Boot 3.4+ usa-se @MockitoBean ao invés de @MockBean
    @MockitoBean
    private JwtService jwtService;
    @MockitoBean
    private UserDetailsServiceImpl userDetailsService;

    private final ObjectMapper objectMapper = new ObjectMapper(); // Ferramenta para traduzir objetos Java em JSON (Serialização/Desserialização)

    private Long idExistente;
    private Long idInexistente;
    private Long idDependente; // ID usado para simular um cliente atrelado a algo que não pode ser apagado
    private ClienteRequest requestDTO;

    /**
     * Preparação inicial, ocorre ANTES de cada método de teste ser executado.
     * Serve para definir o comportamento das nossas simulações (Mocks).
     */
    @BeforeEach
    void setUp() {
        idExistente = 1L;
        idInexistente = 99L;
        idDependente = 2L;

        ClienteResponse responseDTO = new ClienteResponse(
                1L,
                "Razão Social",
                "Wonder SA",
                "12345678000190",
                "Endereço",
                "Cidade",
                "SC",
                "11999999999",
                "email@teste.com",
                "Contato Desenvolvimento",
                "Contato Compras",
                "30/60/90",
                10L,
                "Representante Teste"
        );

        requestDTO = new ClienteRequest(
                "Razão Social",
                "Wonder SA",
                "12345678000190",
                "Endereço",
                "Cidade",
                "SC",
                "4799999999",
                "email@teste.com",
                "Contato Dev",
                "Contato Compras",
                "30 dias"

        );

        // Regra do mock: Quando o findAll() for chamado, retorne uma lista com nosso cliente.
        when(service.findAll(any(), any(Pageable.class))).thenReturn(new PageImpl<>(List.of(responseDTO)));

        // Regra do mock: Quando buscar por ID 1, retorne o cliente.
        when(service.findById(idExistente)).thenReturn(responseDTO);
        
        // Regra do mock: Quando buscar por ID 99, lance exceção (Não encontrado).
        when(service.findById(idInexistente)).thenThrow(ResourceNotFoundException.class);

        // Regra do mock: Quando salvar qualquer cliente, retorne esse mesmo cliente salvo.
        when(service.insert(any(ClienteRequest.class))).thenReturn(responseDTO);

        // Regra do mock: Quando atualizar o ID existente, retorna ele mesmo. Modos inválidos laçam exceção.
        when(service.update(eq(idExistente), any(ClienteRequest.class))).thenReturn(responseDTO);
        when(service.update(eq(idInexistente), any(ClienteRequest.class))).thenThrow(ResourceNotFoundException.class);

        // Regra do mock: Transferência. Cliente inexistente lança exceção.
        when(service.transferir(eq(idExistente), any(TransferenciaClienteRequest.class))).thenReturn(responseDTO);
        when(service.transferir(eq(idInexistente), any(TransferenciaClienteRequest.class))).thenThrow(ResourceNotFoundException.class);

        // Regras do mock: Deleção. doNothing é usado para métodos void.
        doNothing().when(service).delete(idExistente);
        doThrow(ResourceNotFoundException.class).when(service).delete(idInexistente);
        doThrow(DatabaseException.class).when(service).delete(idDependente); // Simula Constraint Violation (Tentou excluir algo atrelado)
    }

    // -------------------------------------------------------------
    // CENÁRIOS DE GET
    // -------------------------------------------------------------

    @Test
    public void findAllDeveRetornarListaDeClientesEStatusOk() throws Exception {
        // ACT (Ação a ser testada - Bater no Endpoint com GET)
        ResultActions resultado = mockMvc.perform(get("/clientes")
                .accept(MediaType.APPLICATION_JSON));

        // ASSERT (Verificações)
        resultado.andExpect(status().isOk()); // Esperamos HTTP 200 OK
        resultado.andExpect(jsonPath("$.content[0].id").value(idExistente)); // Esperamos que o id do primeiro item seja 1
        resultado.andExpect(jsonPath("$.content[0].nomeFantasia").value("Wonder SA"));
    }

    @Test
    public void findByIdDeveRetornarClienteEStatusOkQuandoIdExistir() throws Exception {
        ResultActions resultado = mockMvc.perform(get("/clientes/{id}", idExistente)
                .accept(MediaType.APPLICATION_JSON));

        resultado.andExpect(status().isOk());
        resultado.andExpect(jsonPath("$.id").value(idExistente));
        resultado.andExpect(jsonPath("$.nomeFantasia").value("Wonder SA"));
        resultado.andExpect(jsonPath("$.representanteId").value(10L));
        resultado.andExpect(jsonPath("$.representanteNome").value("Representante Teste"));
    }

    @Test
    public void findByIdDeveRetornarNotFoundQuandoIdNaoExistir() throws Exception {
        ResultActions resultado = mockMvc.perform(get("/clientes/{id}", idInexistente)
                .accept(MediaType.APPLICATION_JSON));

        resultado.andExpect(status().isNotFound()); // Esperamos HTTP 404 (Tratado pelo ExceptionHandler)
    }

    // -------------------------------------------------------------
    // CENÁRIOS DE PAGINAÇÃO
    // Confere o Pageable que chega no service (ArgumentCaptor)
    // -------------------------------------------------------------

    private Pageable pageableRecebidoPeloService() {
        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(service).findAll(any(), captor.capture());
        return captor.getValue();
    }

    @Test
    public void findAllSemParametrosDeveUsarPagina0Tamanho20OrdenadaPorId() throws Exception {
        mockMvc.perform(get("/clientes")).andExpect(status().isOk());

        Pageable pageable = pageableRecebidoPeloService();
        Assertions.assertEquals(0, pageable.getPageNumber());
        Assertions.assertEquals(20, pageable.getPageSize()); // padrão do application.properties
        Assertions.assertEquals(Sort.by("id"), pageable.getSort()); // ordem estável quando o front não manda sort
    }

    @Test
    public void findAllDeveCortarTamanhoDaPaginaEm100() throws Exception {
        mockMvc.perform(get("/clientes").param("size", "999999")).andExpect(status().isOk());

        Assertions.assertEquals(100, pageableRecebidoPeloService().getPageSize());
    }

    @Test
    public void findAllDeveRespeitarPaginaTamanhoEOrdemPedidos() throws Exception {
        mockMvc.perform(get("/clientes")
                        .param("page", "2")
                        .param("size", "5")
                        .param("sort", "nomeFantasia,desc"))
                .andExpect(status().isOk());

        Pageable pageable = pageableRecebidoPeloService();
        Assertions.assertEquals(2, pageable.getPageNumber());
        Assertions.assertEquals(5, pageable.getPageSize());
        Assertions.assertEquals(Sort.by(Sort.Direction.DESC, "nomeFantasia"), pageable.getSort());
    }

    @Test
    public void findAllDeveDevolverMetadadosDaPagina() throws Exception {
        ResultActions resultado = mockMvc.perform(get("/clientes").accept(MediaType.APPLICATION_JSON));

        resultado.andExpect(jsonPath("$.page.number").value(0));
        resultado.andExpect(jsonPath("$.page.totalElements").value(1));
        resultado.andExpect(jsonPath("$.page.totalPages").value(1));
    }

    // -------------------------------------------------------------
    // CENÁRIOS DE POST
    // -------------------------------------------------------------

    @Test
    public void insertDeveRetornarStatusCreatedEClienteAoInserir() throws Exception {
        // Converte nosso objeto Java em um JSON para enviarmos na requisição HTTP
        String corpoJson = objectMapper.writeValueAsString(requestDTO);

        ResultActions resultado = mockMvc.perform(post("/clientes")
                .content(corpoJson)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON));

        resultado.andExpect(status().isCreated()); // HTTP 201
        resultado.andExpect(header().exists("Location")); // Header URI foi adicionado na resposta?
        resultado.andExpect(jsonPath("$.id").value(idExistente));
        resultado.andExpect(jsonPath("$.nomeFantasia").value("Wonder SA"));
    }

    // -------------------------------------------------------------
    // CENÁRIOS DE DELETE
    // -------------------------------------------------------------

    @Test
    public void deleteDeveRetornarNoContentQuandoIdExistir() throws Exception {
        ResultActions resultado = mockMvc.perform(delete("/clientes/{id}", idExistente));

        resultado.andExpect(status().isNoContent()); // HTTP 204 (Deleção sem retorno de dados)
    }

    @Test
    public void deleteDeveRetornarNotFoundQuandoIdNaoExistir() throws Exception {
        ResultActions resultado = mockMvc.perform(delete("/clientes/{id}", idInexistente));

        // Note: Se o serviço for robusto isso deve ser tratado.
        resultado.andExpect(status().isNotFound()); // HTTP 404
    }

    @Test
    public void deleteDeveRetornarBadRequestQuandoHouverDependenciaNoBanco() throws Exception {
        ResultActions resultado = mockMvc.perform(delete("/clientes/{id}", idDependente));

        // Esperançosamente HTTP 400 da restrição do DB Exception Handler
        resultado.andExpect(status().isBadRequest());
    }

    // -------------------------------------------------------------
    // CENÁRIOS DE PUT
    // -------------------------------------------------------------

    @Test
    public void updateDeveRetornarClienteEStatusOkQuandoIdExistir() throws Exception {
        String corpoJson = objectMapper.writeValueAsString(requestDTO);

        ResultActions resultado = mockMvc.perform(put("/clientes/{id}", idExistente)
                .content(corpoJson)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON));

        resultado.andExpect(status().isOk());
        resultado.andExpect(jsonPath("$.id").value(idExistente));
        resultado.andExpect(jsonPath("$.nomeFantasia").value("Wonder SA"));
    }

    @Test
    public void updateDeveRetornarNotFoundQuandoIdNaoExistir() throws Exception {
        String corpoJson = objectMapper.writeValueAsString(requestDTO);

        ResultActions resultado = mockMvc.perform(put("/clientes/{id}", idInexistente)
                .content(corpoJson)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON));

        resultado.andExpect(status().isNotFound());
    }

    // -------------------------------------------------------------
    // CENÁRIOS DE VALIDAÇÃO (422 - Bean Validation)
    // O @Valid barra o request antes de chegar no service.
    // -------------------------------------------------------------

    @Test
    public void insertDeveRetornarUnprocessableEntityQuandoCamposObrigatoriosEstiveremVazios() throws Exception {
        ResultActions resultado = mockMvc.perform(post("/clientes")
                .content("{}")
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON));

        resultado.andExpect(status().isUnprocessableEntity()); // HTTP 422
        resultado.andExpect(jsonPath("$.message").value("Um ou mais campos estão inválidos"));
        resultado.andExpect(jsonPath("$.errors[*].fieldName", hasItems("razaoSocial", "nomeFantasia", "cnpj")));
        verify(service, never()).insert(any()); // o service nem é chamado
    }

    @Test
    public void insertDeveRetornarUnprocessableEntityQuandoFormatosForemInvalidos() throws Exception {
        String corpoJson = """
                {"razaoSocial": "Razão Social", "nomeFantasia": "Wonder SA",
                 "cnpj": "123", "estado": "SCC", "emailGeral": "nao-e-email"}
                """;

        ResultActions resultado = mockMvc.perform(post("/clientes")
                .content(corpoJson)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON));

        resultado.andExpect(status().isUnprocessableEntity());
        resultado.andExpect(jsonPath("$.errors", hasSize(3)));
        resultado.andExpect(jsonPath("$.errors[*].fieldName", hasItems("cnpj", "estado", "emailGeral")));
        resultado.andExpect(jsonPath("$.errors[*].message", hasItem("CNPJ deve ter 14 dígitos")));
    }

    @Test
    public void updateDeveRetornarUnprocessableEntityQuandoRequestForInvalido() throws Exception {
        ResultActions resultado = mockMvc.perform(put("/clientes/{id}", idExistente)
                .content("{}")
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON));

        resultado.andExpect(status().isUnprocessableEntity());
        verify(service, never()).update(any(), any());
    }

    // -------------------------------------------------------------
    // CENÁRIOS DE TRANSFERÊNCIA (PUT /clientes/{id}/representante)
    // Aqui os filtros estão desligados: a regra "só ADMIN" é testada no AutorizacaoPorRoleTest.
    // -------------------------------------------------------------

    @Test
    public void transferirDeveRetornarClienteEStatusOk() throws Exception {
        ResultActions resultado = mockMvc.perform(put("/clientes/{id}/representante", idExistente)
                .content("{\"representanteId\": 10}")
                .contentType(MediaType.APPLICATION_JSON));

        resultado.andExpect(status().isOk());
        resultado.andExpect(jsonPath("$.representanteId").value(10L));
    }

    @Test
    public void transferirDeveRetornarNotFoundQuandoClienteNaoExistir() throws Exception {
        ResultActions resultado = mockMvc.perform(put("/clientes/{id}/representante", idInexistente)
                .content("{\"representanteId\": 10}")
                .contentType(MediaType.APPLICATION_JSON));

        resultado.andExpect(status().isNotFound());
    }

    @Test
    public void transferirDeveRetornarUnprocessableEntitySemRepresentante() throws Exception {
        ResultActions resultado = mockMvc.perform(put("/clientes/{id}/representante", idExistente)
                .content("{}")
                .contentType(MediaType.APPLICATION_JSON));

        resultado.andExpect(status().isUnprocessableEntity());
        verify(service, never()).transferir(any(), any());
    }
}
