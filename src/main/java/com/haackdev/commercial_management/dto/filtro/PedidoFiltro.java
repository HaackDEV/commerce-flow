package com.haackdev.commercial_management.dto.filtro;

import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

/** Filtros opcionais de GET /pedidos. As datas incluem o próprio dia. */
public record PedidoFiltro(
        @Schema(description = "Só pedidos deste cliente", example = "1")
        Long clienteId,
        @Schema(description = "Pedidos a partir desta data (inclusive)", example = "2026-10-01")
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        LocalDate dataInicio,
        @Schema(description = "Pedidos até esta data (inclusive)", example = "2026-12-31")
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        LocalDate dataFim
) {
}
