package crud.db;

// Record que almacena la configuracion de conexion a la base de datos
public record DbConfig(
        String host,
        int port,
        String database,
        String user,
        String password,
        String table
) {
    // Construye la URL JDBC para PostgreSQL
    // Formato: jdbc:postgresql://host:puerto/nombre_base
    public String jdbcUrl() {
        return "jdbc:postgresql://" + host + ":" + port + "/" + database;
    }
}

