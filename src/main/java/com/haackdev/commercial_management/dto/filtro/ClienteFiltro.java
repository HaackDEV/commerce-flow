package com.haackdev.commercial_management.dto.filtro;

import io.swagger.v3.oas.annotations.media.Schema;

/** Filtros opcionais de GET /clientes. Ignoram maiúsculas e acentos. */
public record ClienteFiltro(
        @Schema(description = "Procura na razão social, no nome fantasia ou no CNPJ (com ou sem pontuação)", example = "calcados")
        String busca,
        @Schema(description = "Cidade exata", example = "Blumenau")
        String cidade
) {
}
