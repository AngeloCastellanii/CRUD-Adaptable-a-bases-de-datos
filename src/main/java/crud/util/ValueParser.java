package crud.util;

import java.math.BigDecimal;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;

// Convierte strings del usuario a los tipos de datos correctos para JDBC
public final class ValueParser {
    private ValueParser() {}

    // Parsea un string segun el tipo JDBC y devuelve el objeto correspondiente
    public static Object parse(String raw, int jdbcType) {
        // 1. Validar entrada nula o vacia
        if (raw == null) return null;
        String s = raw.trim();
        if (s.isEmpty()) return null;

        try {
            // 2. Convertir segun el tipo JDBC usando switch expression
            return switch (jdbcType) {
                case Types.INTEGER, Types.SMALLINT, Types.TINYINT -> Integer.valueOf(s);
                case Types.BIGINT -> Long.valueOf(s);
                case Types.DECIMAL, Types.NUMERIC -> new BigDecimal(s);
                case Types.REAL, Types.FLOAT -> Float.valueOf(s);
                case Types.DOUBLE -> Double.valueOf(s);
                case Types.BOOLEAN, Types.BIT -> parseBoolean(s);
                case Types.DATE -> LocalDate.parse(s);
                case Types.TIMESTAMP -> LocalDateTime.parse(s);
                case Types.TIMESTAMP_WITH_TIMEZONE -> OffsetDateTime.parse(s);
                default -> s;  // Por defecto, devolver como string
            };
        } catch (NumberFormatException | DateTimeParseException ex) {
            // 3. Si falla el parseo, devolver string (para no bloquear al usuario)
            return s;
        }
    }

    // Parsea un string a boolean aceptando varios formatos (true, t, 1, yes, si, etc.)
    private static boolean parseBoolean(String s) {
        String v = s.toLowerCase();
        return v.equals("true") || v.equals("t") || v.equals("1") 
            || v.equals("yes") || v.equals("y") || v.equals("si") || v.equals("sí");
    }
}

