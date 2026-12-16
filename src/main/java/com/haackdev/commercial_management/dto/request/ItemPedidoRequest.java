package com.haackdev.commercial_management.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;

public record ItemPedidoRequest(
    @Schema(example = "1", description = "ID de um produto existente")
    @NotNull(message = "O ID do produto é obrigatório")
    Long produtoId,

    @Schema(example = "10")
    @NotNull(message = "A quantidade é obrigatória")
    @Positive(message = "A quantidade deve ser maior que zero")
    Integer quantidade,

    @Schema(example = "149.90")
    @NotNull(message = "O valor unitário é obrigatório")
    @Positive(message = "O valor unitário deve ser maior que zero")
    BigDecimal valorUnitario
) {
}
