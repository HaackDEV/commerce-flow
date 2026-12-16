package com.haackdev.commercial_management.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record FornecedorRequest(
    @Schema(example = "Fábrica Exemplo S/A")
    @NotBlank(message = "Nome Fantasia é obrigatório")
    @Size(max = 255)
    String nomeFantasia
) {
}
