package com.haackdev.commercial_management.security;

import com.haackdev.commercial_management.dto.request.LoginRequest;
import com.haackdev.commercial_management.dto.response.LoginResponse;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;

/**
 * Testes Unitários do AuthenticationService (fluxo de login).
 */
@ExtendWith(MockitoExtension.class)
public class AuthenticationServiceTest {

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthenticationService authenticationService;

    private LoginRequest request;

    @BeforeEach
    void setUp() {
        request = new LoginRequest("usuario@teste.com", "senha123");
    }

    @Test
    public void loginDeveRetornarTokenQuandoCredenciaisForemValidas() {
        // ARRANGE
        Mockito.when(jwtService.generateToken(request.email())).thenReturn("token-gerado");

        // ACT
        LoginResponse response = authenticationService.login(request);

        // ASSERT
        Assertions.assertEquals("token-gerado", response.token());

        // Confere que o email e a senha do request foram enviados para o AuthenticationManager
        ArgumentCaptor<UsernamePasswordAuthenticationToken> captor =
                ArgumentCaptor.forClass(UsernamePasswordAuthenticationToken.class);
        Mockito.verify(authenticationManager).authenticate(captor.capture());
        Assertions.assertEquals(request.email(), captor.getValue().getPrincipal());
        Assertions.assertEquals(request.senha(), captor.getValue().getCredentials());
    }

    @Test
    public void loginDeveLancarExcecaoENaoGerarTokenQuandoCredenciaisForemInvalidas() {
        // ARRANGE
        Mockito.when(authenticationManager.authenticate(any()))
                .thenThrow(new BadCredentialsException("Credenciais inválidas"));

        // ACT + ASSERT
        Assertions.assertThrows(BadCredentialsException.class, () -> authenticationService.login(request));
        Mockito.verify(jwtService, Mockito.never()).generateToken(anyString());
    }
}
