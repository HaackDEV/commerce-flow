package com.haackdev.commercial_management.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ClienteRequest(
    @Schema(example = "Calçados Exemplo LTDA")
    @NotBlank(message = "Razão Social é obrigatória")
    String razaoSocial,

    @Schema(example = "Calçados Exemplo")
    @NotBlank(message = "Nome Fantasia é obrigatório")
    String nomeFantasia,

    @Schema(example = "12345678000190", description = "Somente os 14 dígitos")
    @NotBlank(message = "CNPJ é obrigatório")
    @Size(min = 14, max = 14, message = "CNPJ deve ter 14 dígitos")
    String cnpj,

    @Schema(example = "Rua das Flores, 100 - Centro")
    String enderecoCompleto,

    @Schema(example = "Blumenau")
    String cidade,

    @Schema(example = "SC", description = "UF com 2 letras")
    @Size(min = 2, max = 2, message = "Estado deve ter 2 caracteres")
    String estado,

    @Schema(example = "4733330000")
    String telefoneGeral,

    @Schema(example = "contato@exemplo.com")
    @Email(message = "Email inválido")
    String emailGeral,

    @Schema(example = "Ana (Desenvolvimento)")
    String contatoDesenvolvimento,

    @Schema(example = "Carlos (Compras)")
    String contatoCompras,

    @Schema(example = "30/60/90 dias")
    String condicoesPagamento
) {
}