package com.haackdev.commercial_management.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record CadastroUsuarioRequest (
        @Schema(example = "Maria Representante")
        @NotBlank
        String nome,

        @Schema(example = "maria@exemplo.com")
        @NotBlank
        @Email
        String email,

        @Schema(example = "senha123")
        @NotBlank
        String senha
){
}
