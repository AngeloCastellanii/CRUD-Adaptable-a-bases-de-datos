package crud.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

public final class DbConnection {
    private DbConnection() {}

    // Abre una conexion JDBC a PostgreSQL usando la configuracion proporcionada
    public static Connection open(DbConfig config) throws SQLException {
        // 1. Crear objeto Properties para las credenciales
        Properties props = new Properties();
        props.setProperty("user", config.user());
        props.setProperty("password", config.password());

        // 2. Usar DriverManager para obtener la conexion con la URL JDBC y las propiedades
        return DriverManager.getConnection(config.jdbcUrl(), props);
    }
}

