package crud.db;

public record DbConfig(
        String host,
        int port,
        String database,
        String user,
        String password,
        String table
) {
    public String jdbcUrl() {
        return "jdbc:postgresql://" + host + ":" + port + "/" + database;
    }
}

