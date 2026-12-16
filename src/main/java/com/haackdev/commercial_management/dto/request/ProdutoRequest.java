package com.haackdev.commercial_management.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record ProdutoRequest(
        @Schema(example = "1", description = "ID de um fornecedor existente")
        @NotNull Long fornecedorId,

        @Schema(example = "TEN-001")
        @NotNull String codigoProduto,

        @Schema(example = "Tênis de corrida")
        @NotNull String descricao,

        @Schema(example = "Calçado")
        String tipo,

        @Schema(example = "Azul")
        String cor,

        @Schema(example = "Couro sintético")
        String material,

        @Schema(example = "80.00")
        @DecimalMin(value = "0.0", inclusive = true)BigDecimal valorCusto,

        @Schema(example = "149.90")
        @DecimalMin(value = "0.0", inclusive = true)BigDecimal valorVenda
) {
}
