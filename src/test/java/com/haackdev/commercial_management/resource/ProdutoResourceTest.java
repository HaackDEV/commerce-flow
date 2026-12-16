package com.haackdev.commercial_management.resource;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.haackdev.commercial_management.dto.request.ProdutoRequest;
import com.haackdev.commercial_management.dto.response.ProdutoResponse;
import com.haackdev.commercial_management.security.JwtService;
import com.haackdev.commercial_management.security.UserDetailsServiceImpl;
import com.haackdev.commercial_management.service.ProdutoService;
import com.haackdev.commercial_management.service.exceptions.DatabaseException;
import com.haackdev.commercial_management.service.exceptions.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Testes de Integração da Camada Web (Controller) para Produto.
 */
@WebMvcTest(ProdutoResource.class)
@AutoConfigureMockMvc(addFilters = false)
public class ProdutoResourceTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProdutoService service;
    @MockitoBean
    private JwtService jwtService;
    @MockitoBean
    private UserDetailsServiceImpl userDetailsService;

    private ObjectMapper objectMapper = new ObjectMapper();

    private Long idExistente;
    private Long idInexistente;
    private Long idDependente;
    private ProdutoRequest requestDTO;

    @BeforeEach
    void setUp() throws Exception {
        idExistente = 1L;
        idInexistente = 99L;
        idDependente = 2L;

        ProdutoResponse responseDTO = new ProdutoResponse(
                idExistente,
                "PROD-01",
                "Camiseta Wonder",
                "Vestuário",
                "Azul",
                "Algodão",
                BigDecimal.valueOf(40.0),
                BigDecimal.valueOf(89.90),
                1L,
                "Fornecedor SA"
        );

        requestDTO = new ProdutoRequest(
                1L,
                "PROD-01",
                "Camiseta Wonder",
                "Vestuário",
                "Azul",
                "Algodão",
                BigDecimal.valueOf(40.0),
                BigDecimal.valueOf(89.90)
        );

        // FIND ALL
        when(service.findAll(any(), any(Pageable.class))).thenReturn(new PageImpl<>(List.of(responseDTO)));

        // FIND BY ID
        when(service.findById(idExistente)).thenReturn(responseDTO);
        when(service.findById(idInexistente)).thenThrow(ResourceNotFoundException.class);

        // INSERT
        when(service.insert(any(ProdutoRequest.class))).thenReturn(responseDTO);

        // UPDATE
        when(service.update(eq(idExistente), any(ProdutoRequest.class))).thenReturn(responseDTO);
        when(service.update(eq(idInexistente), any(ProdutoRequest.class))).thenThrow(ResourceNotFoundException.class);

        // DELETE
        doNothing().when(service).delete(idExistente);
        doThrow(ResourceNotFoundException.class).when(service).delete(idInexistente);
        doThrow(DatabaseException.class).when(service).delete(idDependente);
    }

    @Test
    public void findAllDeveRetornarListaEStatusOk() throws Exception {
        ResultActions resultado = mockMvc.perform(get("/produtos")
                .accept(MediaType.APPLICATION_JSON));

        resultado.andExpect(status().isOk());
        resultado.andExpect(jsonPath("$.content[0].id").value(idExistente));
        resultado.andExpect(jsonPath("$.content[0].descricao").value("Camiseta Wonder"));
        resultado.andExpect(jsonPath("$.content[0].fornecedorNomeFantasia").value("Fornecedor SA"));
    }

    @Test
    public void findByIdDeveRetornarProdutoEStatusOkQuandoIdExistir() throws Exception {
        ResultActions resultado = mockMvc.perform(get("/produtos/{id}", idExistente)
                .accept(MediaType.APPLICATION_JSON));

        resultado.andExpect(status().isOk());
        resultado.andExpect(jsonPath("$.id").value(idExistente));
        resultado.andExpect(jsonPath("$.descricao").value("Camiseta Wonder"));
    }

    @Test
    public void findByIdDeveRetornarNotFoundQuandoIdNaoExistir() throws Exception {
        ResultActions resultado = mockMvc.perform(get("/produtos/{id}", idInexistente)
                .accept(MediaType.APPLICATION_JSON));

        resultado.andExpect(status().isNotFound());
    }

    @Test
    public void insertDeveRetornarCreatedEProduto() throws Exception {
        String jsonBody = objectMapper.writeValueAsString(requestDTO);

        ResultActions resultado = mockMvc.perform(post("/produtos")
                .content(jsonBody)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON));

        resultado.andExpect(status().isCreated());
        resultado.andExpect(header().exists("Location"));
        resultado.andExpect(jsonPath("$.id").value(idExistente));
    }

    @Test
    public void deleteDeveRetornarNoContentQuandoIdExistir() throws Exception {
        ResultActions resultado = mockMvc.perform(delete("/produtos/{id}", idExistente));
        resultado.andExpect(status().isNoContent());
    }

    @Test
    public void deleteDeveRestornarBadRequestParaDatabaseException() throws Exception {
        ResultActions resultado = mockMvc.perform(delete("/produtos/{id}", idDependente));
        resultado.andExpect(status().isBadRequest());
    }

    @Test
    public void updateDeveRetornarOkQuandoIdExistir() throws Exception {
        String jsonBody = objectMapper.writeValueAsString(requestDTO);

        ResultActions resultado = mockMvc.perform(put("/produtos/{id}", idExistente)
                .content(jsonBody)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON));

        resultado.andExpect(status().isOk());
        resultado.andExpect(jsonPath("$.id").value(idExistente));
        resultado.andExpect(jsonPath("$.descricao").value("Camiseta Wonder"));
    }

    // -------------------------------------------------------------
    // CENÁRIOS DE VALIDAÇÃO (422 - Bean Validation)
    // O @Valid barra o request antes de chegar no service.
    // -------------------------------------------------------------

    @Test
    public void insertDeveRetornarUnprocessableEntityQuandoCamposObrigatoriosEstiveremVazios() throws Exception {
        ResultActions resultado = mockMvc.perform(post("/produtos")
                .content("{}")
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON));

        resultado.andExpect(status().isUnprocessableEntity()); // HTTP 422
        resultado.andExpect(jsonPath("$.errors[*].fieldName", hasItems("fornecedorId", "codigoProduto", "descricao")));
        verify(service, never()).insert(any());
    }

    @Test
    public void insertDeveRetornarUnprocessableEntityQuandoValorForNegativo() throws Exception {
        String corpoJson = """
                {"fornecedorId": 1, "codigoProduto": "P-001", "descricao": "Camiseta",
                 "valorCusto": 10.0, "valorVenda": -5.0}
                """;

        ResultActions resultado = mockMvc.perform(post("/produtos")
                .content(corpoJson)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON));

        resultado.andExpect(status().isUnprocessableEntity());
        resultado.andExpect(jsonPath("$.errors", hasSize(1)));
        resultado.andExpect(jsonPath("$.errors[0].fieldName").value("valorVenda"));
    }

    @Test
    public void updateDeveRetornarUnprocessableEntityQuandoRequestForInvalido() throws Exception {
        ResultActions resultado = mockMvc.perform(put("/produtos/{id}", idExistente)
                .content("{}")
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON));

        resultado.andExpect(status().isUnprocessableEntity());
        verify(service, never()).update(any(), any());
    }
}
