package com.haackdev.commercial_management.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

public record UsuarioResponse(
        @Schema(example = "4")
        Long id,
        @Schema(example = "Maria Representante")
        String nome,
        @Schema(example = "maria@exemplo.com")
        String email,
        @Schema(example = "REPRESENTANTE", allowableValues = {"REPRESENTANTE", "ADMIN"})
        String perfil
) {
}
