package com.haackdev.commercial_management.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.util.List;

public record PedidoRequest(
    @Schema(example = "1", description = "ID de um cliente existente")
    @NotNull(message = "O ID do cliente é obrigatório")
    Long clienteId,

    @Schema(example = "2026-12-16")
    @NotNull(message = "A data do pedido é obrigatória")
    LocalDate dataPedido,

    @Schema(example = "Boleto")
    String condicaoPagamento,

    @Schema(example = "3x")
    String parcelas,

    @NotEmpty(message = "O pedido deve conter pelo menos um item")
    @Valid
    List<ItemPedidoRequest> itens
) {
}
