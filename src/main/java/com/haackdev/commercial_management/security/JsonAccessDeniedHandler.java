package com.haackdev.commercial_management.security;

import com.haackdev.commercial_management.resource.exceptions.StandardError;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;

/**
 * Chamado pelo Spring Security quando o usuário ESTÁ autenticado, mas o perfil (role)
 * dele não permite a operação. Ex.: um REPRESENTANTE tentando apagar um pedido.
 * Responde 403 no mesmo formato JSON (StandardError) dos outros erros.
 *
 * Diferença para o JwtAuthenticationEntryPoint:
 * 401 = "não sei quem você é" | 403 = "sei quem você é, mas você não pode".
 */
@Component
public class JsonAccessDeniedHandler implements AccessDeniedHandler {

    private final JsonMapper jsonMapper;

    public JsonAccessDeniedHandler(JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
    }

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response,
                       AccessDeniedException accessDeniedException) throws IOException {
        HttpStatus status = HttpStatus.FORBIDDEN; // Retorna código 403
        StandardError err = new StandardError(
                Instant.now(),
                status.value(),
                "Acesso negado",
                "Seu perfil não tem permissão para esta operação",
                request.getRequestURI()
        );

        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        jsonMapper.writeValue(response.getOutputStream(), err);
    }
}
