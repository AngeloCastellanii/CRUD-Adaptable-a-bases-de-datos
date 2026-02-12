package crud.model;

// Informacion de una columna de la base de datos obtenida de los metadatos
public record ColumnInfo(
        String name,           // Nombre de la columna
        int jdbcType,          // Tipo JDBC (Types.INTEGER, Types.VARCHAR, etc.)
        String typeName,       // Nombre del tipo en la BD (ej: "VARCHAR", "INTEGER")
        boolean nullable,      // Si la columna permite valores NULL
        boolean autoIncrement, // Si la columna es auto-incremental (SERIAL en PostgreSQL)
        boolean primaryKey     // Si la columna es parte de la clave primaria
) {}

