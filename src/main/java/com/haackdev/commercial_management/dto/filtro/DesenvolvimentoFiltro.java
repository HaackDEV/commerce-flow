package com.haackdev.commercial_management.dto.filtro;

import com.haackdev.commercial_management.entity.enums.StatusDesenvolvimento;
import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

/** Filtros opcionais de GET /desenvolvimentos. As datas (de solicitação) incluem o próprio dia. */
public record DesenvolvimentoFiltro(
        @Schema(description = "Só desenvolvimentos deste cliente", example = "1")
        Long clienteId,
        @Schema(description = "Situação do desenvolvimento", example = "APROVADO")
        StatusDesenvolvimento status,
        @Schema(description = "Solicitados a partir desta data (inclusive)", example = "2026-10-01")
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        LocalDate dataInicio,
        @Schema(description = "Solicitados até esta data (inclusive)", example = "2026-12-31")
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        LocalDate dataFim
) {
}
