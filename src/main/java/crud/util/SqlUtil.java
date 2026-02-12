package crud.util;

import java.util.Arrays;
import java.util.stream.Collectors;

// Utilidades para construir SQL de forma segura (evita inyeccion SQL)
public final class SqlUtil {
    private SqlUtil() {}

    // Cita un identificador SQL con comillas dobles y escapa comillas internas
    // Ejemplo: "Mi Tabla" -> "\"Mi Tabla\""
    public static String quoteIdent(String ident) {
        if (ident == null) throw new IllegalArgumentException("Identificador nulo");
        // Escapar comillas dobles duplicandolas: " -> ""
        return "\"" + ident.replace("\"", "\"\"") + "\"";
    }

    // Cita una tabla calificada (puede ser "tabla" o "schema.tabla")
    // Permite que el usuario ingrese tabla como:
    // - tabla
    // - schema.tabla
    // - "MiSchema"."MiTabla" (tambien funciona, pero se re-quotea)
    public static String quoteQualifiedTable(String table) {
        if (table == null || table.isBlank()) throw new IllegalArgumentException("Tabla vacia");
        String cleaned = table.trim();
        
        // 1. Dividir por punto para separar schema y tabla
        // 2. Remover comillas existentes y espacios
        // 3. Citar cada parte de forma segura
        String[] parts = Arrays.stream(cleaned.split("\\."))
                .map(String::trim)
                .map(p -> p.replace("\"", ""))
                .toArray(String[]::new);
        
        // 4. Unir las partes citadas con punto
        return Arrays.stream(parts).map(SqlUtil::quoteIdent).collect(Collectors.joining("."));
    }
}

