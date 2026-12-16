package com.haackdev.commercial_management.resource;

import com.haackdev.commercial_management.dto.request.CadastroUsuarioRequest;
import com.haackdev.commercial_management.dto.response.CadastroUsuarioResponse;
import com.haackdev.commercial_management.dto.response.UsuarioResponse;
import com.haackdev.commercial_management.security.JwtService;
import com.haackdev.commercial_management.security.UserDetailsServiceImpl;
import com.haackdev.commercial_management.service.UsuarioService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Testes da Camada Web (Controller) para o cadastro de Usuario.
 * Usa Mocks (MockitoBean) para isolar a camada de serviço.
 */
@WebMvcTest(UsuarioResource.class)
@AutoConfigureMockMvc(addFilters = false)
public class UsuarioResourceTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UsuarioService service;
    @MockitoBean
    private JwtService jwtService;
    @MockitoBean
    private UserDetailsServiceImpl userDetailsService;

    @Test
    public void cadastrarDeveRetornarStatusCreatedQuandoRequestForValido() throws Exception {
        // ARRANGE
        when(service.cadastrar(any(CadastroUsuarioRequest.class)))
                .thenReturn(new CadastroUsuarioResponse(1L, "Usuario Teste", "usuario@teste.com"));

        String corpoJson = """
                {"nome": "Usuario Teste", "email": "usuario@teste.com", "senha": "senha123"}
                """;

        // ACT
        ResultActions resultado = mockMvc.perform(post("/usuarios")
                .content(corpoJson)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON));

        // ASSERT
        resultado.andExpect(status().isCreated()); // HTTP 201
        resultado.andExpect(header().exists("Location"));
        resultado.andExpect(jsonPath("$.id").value(1L));
        resultado.andExpect(jsonPath("$.senha").doesNotExist());
    }

    // -------------------------------------------------------------
    // CENÁRIOS DE VALIDAÇÃO (422 - Bean Validation)
    // -------------------------------------------------------------

    @Test
    public void cadastrarDeveRetornarUnprocessableEntityQuandoCamposEstiveremVazios() throws Exception {
        ResultActions resultado = mockMvc.perform(post("/usuarios")
                .content("{}")
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON));

        resultado.andExpect(status().isUnprocessableEntity()); // HTTP 422
        resultado.andExpect(jsonPath("$.errors[*].fieldName", hasItems("nome", "email", "senha")));
        verify(service, never()).cadastrar(any());
    }

    @Test
    public void cadastrarDeveRetornarUnprocessableEntityQuandoEmailForInvalido() throws Exception {
        String corpoJson = """
                {"nome": "Usuario Teste", "email": "nao-e-email", "senha": "senha123"}
                """;

        ResultActions resultado = mockMvc.perform(post("/usuarios")
                .content(corpoJson)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON));

        resultado.andExpect(status().isUnprocessableEntity());
        resultado.andExpect(jsonPath("$.errors", hasSize(1)));
        resultado.andExpect(jsonPath("$.errors[0].fieldName").value("email"));
        verify(service, never()).cadastrar(any());
    }

    @Test
    public void meDeveRetornarUsuarioLogadoEStatusOk() throws Exception {
        when(service.me()).thenReturn(new UsuarioResponse(4L, "Usuario Teste", "usuario@teste.com", "ADMIN"));

        mockMvc.perform(get("/usuarios/me").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(4L))
                .andExpect(jsonPath("$.perfil").value("ADMIN"));
    }
}
