package com.haackdev.commercial_management.security;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * Testes Unitários do JwtService.
 * Não sobe o Spring: os valores de @Value são injetados com ReflectionTestUtils.
 */
public class JwtServiceTest {

    // Segredos fictícios, só para os testes (HS256 exige pelo menos 32 bytes)
    private static final String SEGREDO = "segredo-de-teste-com-mais-de-32-bytes-123456";
    private static final String OUTRO_SEGREDO = "outro-segredo-de-teste-com-mais-de-32-bytes-99";

    private JwtService jwtService;
    private String email;

    @BeforeEach
    void setUp() {
        jwtService = criarJwtService(SEGREDO, 3600000L); // token válido por 1 hora
        email = "usuario@teste.com";
    }

    private JwtService criarJwtService(String segredo, long expirationMs) {
        JwtService service = new JwtService();
        ReflectionTestUtils.setField(service, "secretKey", segredo);
        ReflectionTestUtils.setField(service, "expirationMs", expirationMs);
        return service;
    }

    @Test
    public void generateTokenDeveGerarTokenComEmailNoSubject() {
        // ACT
        String token = jwtService.generateToken(email);

        // ASSERT
        Assertions.assertNotNull(token);
        Assertions.assertEquals(email, jwtService.extractEmail(token));
    }

    @Test
    public void isValidTokenDeveRetornarTrueQuandoTokenForDoMesmoEmailENaoEstiverExpirado() {
        String token = jwtService.generateToken(email);

        Assertions.assertTrue(jwtService.isValidToken(token, email));
        Assertions.assertFalse(jwtService.isTokenExpired(token));
    }

    @Test
    public void isValidTokenDeveRetornarFalseQuandoEmailForDiferente() {
        String token = jwtService.generateToken(email);

        Assertions.assertFalse(jwtService.isValidToken(token, "outro@teste.com"));
    }

    @Test
    public void isValidTokenDeveRetornarFalseQuandoTokenEstiverExpirado() {
        // ARRANGE: expiração negativa gera um token que já nasce vencido
        JwtService serviceExpirado = criarJwtService(SEGREDO, -1000L);
        String token = serviceExpirado.generateToken(email);

        Assertions.assertTrue(jwtService.isTokenExpired(token));
        Assertions.assertFalse(jwtService.isValidToken(token, email));
    }

    @Test
    public void isValidTokenDeveRetornarFalseQuandoTokenForAssinadoComOutraChave() {
        // ARRANGE: token assinado por quem não conhece o nosso segredo
        String tokenFalsificado = criarJwtService(OUTRO_SEGREDO, 3600000L).generateToken(email);

        Assertions.assertFalse(jwtService.isValidToken(tokenFalsificado, email));
    }

    @Test
    public void isValidTokenDeveRetornarFalseQuandoTokenForMalformado() {
        Assertions.assertFalse(jwtService.isValidToken("isso-nao-e-um-jwt", email));
    }
}
