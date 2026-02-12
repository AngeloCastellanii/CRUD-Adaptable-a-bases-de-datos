package crud.util;

import java.util.Arrays;
import java.util.stream.Collectors;

public final class SqlUtil {
    private SqlUtil() {}

    public static String quoteIdent(String ident) {
        if (ident == null) throw new IllegalArgumentException("Identificador nulo");
        return "\"" + ident.replace("\"", "\"\"") + "\"";
    }

    /**
     * Permite que el usuario ingrese tabla como:
     * - tabla
     * - schema.tabla
     * - "MiSchema"."MiTabla" (también funciona, pero se re-quotea)
     */
    public static String quoteQualifiedTable(String table) {
        if (table == null || table.isBlank()) throw new IllegalArgumentException("Tabla vacía");
        String cleaned = table.trim();
        // Si el usuario incluyó comillas, las removemos y aplicamos quoting seguro.
        String[] parts = Arrays.stream(cleaned.split("\\."))
                .map(String::trim)
                .map(p -> p.replace("\"", ""))
                .toArray(String[]::new);
        return Arrays.stream(parts).map(SqlUtil::quoteIdent).collect(Collectors.joining("."));
    }
}

