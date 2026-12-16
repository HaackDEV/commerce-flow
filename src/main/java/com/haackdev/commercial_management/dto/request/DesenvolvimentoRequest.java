package com.haackdev.commercial_management.dto.request;

import com.haackdev.commercial_management.entity.enums.StatusDesenvolvimento;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;

public record DesenvolvimentoRequest(
        @Schema(example = "1", description = "ID de um cliente existente")
        @NotNull Long clienteId,

        @Schema(example = "1", description = "ID de um produto existente")
        @NotNull Long produtoId,

        @Schema(example = "Amostra")
        @NotBlank String tipo,

        @Schema(example = "2026-12-01")
        @NotNull LocalDate dataSolicitacao,

        @Schema(example = "EM_ANALISE")
        @NotNull StatusDesenvolvimento status,

        @Schema(example = "Preço acima do esperado", description = "Preencher quando o status for REPROVADO")
        String motivoReprovacao,

        @Schema(example = "false")
        Boolean virouPedido,

        @Schema(example = "1500.00")
        @DecimalMin(value = "0.0", inclusive = true)BigDecimal valorConvertido,

        @Schema(example = "2026-12-15")
        LocalDate dataConversao
) {
}
