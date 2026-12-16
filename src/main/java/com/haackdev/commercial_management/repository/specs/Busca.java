package com.haackdev.commercial_management.repository.specs;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Expression;

import java.util.Locale;

/**
 * Busca por texto que ignora maiúsculas e acentos: "calcados" encontra "Calçados".
 *
 * O banco troca as letras acentuadas com translate(), que existe no Postgres e no H2
 * dos testes. Por isso os testes cobrem o comportamento real. O custo: essa busca não
 * usa índice, o que não pesa no volume de uma carteira de representante.
 */
public final class Busca {

    // Cada letra acentuada e a equivalente sem acento, na MESMA posição
    static final String COM_ACENTO = "áàâãäéèêëíìîïóòôõöúùûüçñ";
    static final String SEM_ACENTO = "aaaaaeeeeiiiiooooouuuucn";

    private Busca() {
    }

    /** No banco: lower + translate. "Calçados" vira "calcados". */
    public static Expression<String> normalizar(CriteriaBuilder cb, Expression<String> campo) {
        return cb.function("translate", String.class, cb.lower(campo), cb.literal(COM_ACENTO), cb.literal(SEM_ACENTO));
    }

    /** No Java: a mesma troca, aplicada ao que o usuário digitou. */
    public static String normalizar(String texto) {
        StringBuilder resultado = new StringBuilder();
        for (char letra : texto.trim().toLowerCase(Locale.ROOT).toCharArray()) {
            int posicao = COM_ACENTO.indexOf(letra);
            resultado.append(posicao >= 0 ? SEM_ACENTO.charAt(posicao) : letra);
        }
        return resultado.toString();
    }

    /** Padrão "contém" do LIKE. Escapa % e _ digitados, para não virarem curinga. */
    public static String contendo(String termo) {
        String escapado = termo.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
        return "%" + escapado + "%";
    }

    public static boolean vazio(String texto) {
        return texto == null || texto.isBlank();
    }
}
