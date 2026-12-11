package com.haackdev.commercial_management.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.haackdev.commercial_management.dto.request.LoginRequest;
import com.haackdev.commercial_management.dto.response.LoginResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Testes da Camada Web (Controller) do AuthResource.
 * Usa Mocks (MockitoBean) para isolar o AuthenticationService.
 */
@WebMvcTest(AuthResource.class)
@AutoConfigureMockMvc(addFilters = false)
public class AuthResourceTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthenticationService authenticationService;
    @MockitoBean
    private JwtService jwtService;
    @MockitoBean
    private UserDetailsServiceImpl userDetailsService;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    public void loginDeveRetornarTokenEStatusOkQuandoRequestForValido() throws Exception {
        // ARRANGE
        LoginRequest request = new LoginRequest("usuario@teste.com", "senha123");
        when(authenticationService.login(any(LoginRequest.class))).thenReturn(new LoginResponse("token-gerado"));

        // ACT
        ResultActions resultado = mockMvc.perform(post("/auth/login")
                .content(objectMapper.writeValueAsString(request))
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON));

        // ASSERT
        resultado.andExpect(status().isOk());
        resultado.andExpect(jsonPath("$.token").value("token-gerado"));
    }

    @Test
    public void loginDeveRetornarUnprocessableEntityQuandoEmailForInvalido() throws Exception {
        LoginRequest request = new LoginRequest("nao-e-email", "senha123");

        ResultActions resultado = mockMvc.perform(post("/auth/login")
                .content(objectMapper.writeValueAsString(request))
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON));

        resultado.andExpect(status().isUnprocessableEntity()); // HTTP 422 (Bean Validation)
        resultado.andExpect(jsonPath("$.errors[0].fieldName").value("email"));
        verify(authenticationService, never()).login(any()); // nem chega no service
    }

    @Test
    public void loginDeveRetornarUnprocessableEntityQuandoSenhaEstiverEmBranco() throws Exception {
        LoginRequest request = new LoginRequest("usuario@teste.com", "");

        ResultActions resultado = mockMvc.perform(post("/auth/login")
                .content(objectMapper.writeValueAsString(request))
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON));

        resultado.andExpect(status().isUnprocessableEntity());
        resultado.andExpect(jsonPath("$.errors[0].fieldName").value("senha"));
    }
}
