package com.haackdev.commercial_management.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

public record TransferenciaClienteRequest(
    @Schema(example = "2", description = "Id do usuário que passa a ser o representante do cliente")
    @NotNull(message = "O novo representante é obrigatório")
    Long representanteId
) {
}
