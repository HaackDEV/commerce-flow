package com.haackdev.commercial_management.config;

import com.haackdev.commercial_management.resource.exceptions.StandardError;
import com.haackdev.commercial_management.resource.exceptions.ValidationError;
import io.swagger.v3.core.converter.ModelConverters;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import jakarta.validation.Valid;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.MethodParameter;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.method.HandlerMethod;

import java.util.Arrays;
import java.util.List;
import java.util.Set;

/**
 * Documenta no Swagger os erros que cada endpoint pode devolver, por REGRA, num lugar só,
 * em vez de repetir @ApiResponse em cada método dos controllers.
 *
 * As regras de 401 e 403 espelham o WebSecurityConfig. Se uma mudar sem a outra, o teste
 * OpenApiErrorResponsesTest falha: ele lê o /v3/api-docs e confere cada endpoint de verdade.
 */
@Configuration
public class OpenApiErrorResponsesConfig {

    private static final String STANDARD_ERROR_REF = "#/components/schemas/StandardError";
    private static final String VALIDATION_ERROR_REF = "#/components/schemas/ValidationError";

    // Espelho das rotas públicas do WebSecurityConfig (POST /auth/login e POST /usuarios)
    private static final Set<String> ROTAS_PUBLICAS = Set.of("POST /auth/login", "POST /usuarios");

    // Espelho do catálogo do WebSecurityConfig (criar e editar só com ADMIN)
    private static final List<String> CATALOGO = List.of("/fornecedores", "/produtos");

    // Espelho da transferência de cliente do WebSecurityConfig (PUT /clientes/{id}/representante)
    private static final String TRANSFERENCIA_DE_CLIENTE = "/clientes/{id}/representante";

    // Espelho da listagem de usuários do WebSecurityConfig (GET /usuarios)
    private static final String LISTAGEM_DE_USUARIOS = "/usuarios";

    /** Registra os formatos de erro (StandardError e ValidationError) nos schemas do Swagger. */
    @Bean
    public OpenApiCustomizer errorSchemasCustomizer() {
        return openApi -> {
            ModelConverters.getInstance().readAll(StandardError.class)
                    .forEach((nome, schema) -> openApi.getComponents().addSchemas(nome, schema));
            ModelConverters.getInstance().readAll(ValidationError.class)
                    .forEach((nome, schema) -> openApi.getComponents().addSchemas(nome, schema));
        };
    }

    /** Para cada endpoint, adiciona os erros possíveis de acordo com as regras abaixo. */
    @Bean
    public OperationCustomizer errorResponsesCustomizer() {
        return (operation, handlerMethod) -> {
            String metodo = metodoHttp(handlerMethod);
            String rota = rotaCompleta(handlerMethod);
            ApiResponses respostas = operation.getResponses();

            if (ROTAS_PUBLICAS.contains(metodo + " " + rota)) {
                operation.setSecurity(List.of()); // tira o cadeado: não precisa de token
            } else {
                respostas.addApiResponse("401", erro("Não autorizado: token ausente, inválido ou expirado", STANDARD_ERROR_REF));
            }

            if (somenteAdmin(metodo, rota)) {
                respostas.addApiResponse("403", erro("Acesso negado: somente ADMIN", STANDARD_ERROR_REF));
                acrescentarNaDescricao(operation, "**Somente ADMIN.**");
            }

            if (temParametro(handlerMethod, PathVariable.class)) {
                respostas.addApiResponse("404", erro("Recurso não encontrado", STANDARD_ERROR_REF));
            }

            if (temBodyValidado(handlerMethod)) {
                respostas.addApiResponse("422", erro("Erro de validação: um ou mais campos inválidos (lista em errors)", VALIDATION_ERROR_REF));
            }

            if (temPageable(handlerMethod)) {
                respostas.addApiResponse("400", erro("Ordenação inválida: campo de sort inexistente", STANDARD_ERROR_REF));
            }

            return operation;
        };
    }

    // ---------------------------------------------------------------
    // Regras
    // ---------------------------------------------------------------

    private boolean somenteAdmin(String metodo, String rota) {
        if (metodo.equals("DELETE")) {
            return true; // apagar qualquer coisa
        }
        boolean escritaNoCatalogo = (metodo.equals("POST") || metodo.equals("PUT"))
                && CATALOGO.stream().anyMatch(rota::startsWith);
        boolean transferencia = metodo.equals("PUT") && rota.equals(TRANSFERENCIA_DE_CLIENTE);
        boolean listagemDeUsuarios = metodo.equals("GET") && rota.equals(LISTAGEM_DE_USUARIOS);
        return escritaNoCatalogo || transferencia || listagemDeUsuarios;
    }

    private boolean temParametro(HandlerMethod handlerMethod, Class<? extends java.lang.annotation.Annotation> anotacao) {
        return Arrays.stream(handlerMethod.getMethodParameters()).anyMatch(p -> p.hasParameterAnnotation(anotacao));
    }

    private boolean temBodyValidado(HandlerMethod handlerMethod) {
        return Arrays.stream(handlerMethod.getMethodParameters())
                .anyMatch(p -> p.hasParameterAnnotation(RequestBody.class) && p.hasParameterAnnotation(Valid.class));
    }

    private boolean temPageable(HandlerMethod handlerMethod) {
        return Arrays.stream(handlerMethod.getMethodParameters())
                .map(MethodParameter::getParameterType)
                .anyMatch(Pageable.class::isAssignableFrom);
    }

    // ---------------------------------------------------------------
    // Auxiliares
    // ---------------------------------------------------------------

    private String metodoHttp(HandlerMethod handlerMethod) {
        RequestMapping mapping = AnnotatedElementUtils.findMergedAnnotation(handlerMethod.getMethod(), RequestMapping.class);
        RequestMethod[] metodos = mapping == null ? new RequestMethod[0] : mapping.method();
        return metodos.length == 0 ? "" : metodos[0].name();
    }

    private String rotaCompleta(HandlerMethod handlerMethod) {
        return primeiroPath(handlerMethod.getBeanType()) + primeiroPath(handlerMethod.getMethod());
    }

    private String primeiroPath(java.lang.reflect.AnnotatedElement elemento) {
        RequestMapping mapping = AnnotatedElementUtils.findMergedAnnotation(elemento, RequestMapping.class);
        if (mapping == null || mapping.path().length == 0) {
            return "";
        }
        return mapping.path()[0];
    }

    private ApiResponse erro(String descricao, String schemaRef) {
        return new ApiResponse()
                .description(descricao)
                .content(new Content().addMediaType("application/json",
                        new MediaType().schema(new Schema<>().$ref(schemaRef))));
    }

    private void acrescentarNaDescricao(Operation operation, String texto) {
        String atual = operation.getDescription();
        operation.setDescription(atual == null || atual.isBlank() ? texto : atual + " " + texto);
    }
}
