package com.haackdev.commercial_management.dto.filtro;

import io.swagger.v3.oas.annotations.media.Schema;

/** Filtros opcionais de GET /produtos. A busca ignora maiúsculas e acentos. */
public record ProdutoFiltro(
        @Schema(description = "Procura no código ou na descrição do produto", example = "tenis")
        String busca,
        @Schema(description = "Só produtos deste fornecedor", example = "1")
        Long fornecedorId
) {
}
