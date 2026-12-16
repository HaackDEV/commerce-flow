package com.haackdev.commercial_management.resource;

import com.haackdev.commercial_management.entity.Fornecedor;
import com.haackdev.commercial_management.repository.FornecedorRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Testes de Integração da paginação com o banco H2 real (nada mockado).
 * Os filtros de segurança ficam desligados: aqui o assunto é a paginação, não o token.
 * O @Transactional desfaz os fornecedores criados ao fim de cada teste.
 */
@SpringBootTest
@AutoConfigureMockMvc(addFilters = false)
@ActiveProfiles("test")
@Transactional
public class PaginacaoIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private FornecedorRepository fornecedorRepository;

    @BeforeEach
    void setUp() {
        // 5 fornecedores inseridos fora de ordem alfabética
        for (String nome : new String[]{"Delta", "Alfa", "Echo", "Charlie", "Bravo"}) {
            Fornecedor fornecedor = new Fornecedor();
            fornecedor.setNomeFantasia(nome);
            fornecedorRepository.save(fornecedor);
        }
    }

    @Test
    public void deveDividirOsRegistrosEmPaginas() throws Exception {
        ResultActions resultado = mockMvc.perform(get("/fornecedores").param("size", "2").param("page", "1"));

        resultado.andExpect(status().isOk());
        resultado.andExpect(jsonPath("$.content.length()").value(2)); // só 2 vieram do banco
        resultado.andExpect(jsonPath("$.content[0].nomeFantasia").value("Echo")); // 3º inserido (ordem por id)
        resultado.andExpect(jsonPath("$.page.number").value(1));
        resultado.andExpect(jsonPath("$.page.totalElements").value(5)); // veio do SELECT COUNT(*)
        resultado.andExpect(jsonPath("$.page.totalPages").value(3));
    }

    @Test
    public void deveOrdenarPeloCampoPedido() throws Exception {
        ResultActions resultado = mockMvc.perform(get("/fornecedores").param("sort", "nomeFantasia"));

        resultado.andExpect(jsonPath("$.content[0].nomeFantasia").value("Alfa"));
        resultado.andExpect(jsonPath("$.content[4].nomeFantasia").value("Echo"));
    }

    @Test
    public void deveRetornarBadRequestQuandoOrdenarPorCampoInexistente() throws Exception {
        ResultActions resultado = mockMvc.perform(get("/fornecedores").param("sort", "campoQueNaoExiste"));

        resultado.andExpect(status().isBadRequest()); // HTTP 400, e não 500
        resultado.andExpect(jsonPath("$.message").value("Não é possível ordenar pelo campo 'campoQueNaoExiste'"));
    }
}
