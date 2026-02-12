package crud.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

public final class DbConnection {
    private DbConnection() {}

    public static Connection open(DbConfig config) throws SQLException {
        Properties props = new Properties();
        props.setProperty("user", config.user());
        props.setProperty("password", config.password());
        // props.setProperty("ssl", "false");

        return DriverManager.getConnection(config.jdbcUrl(), props);
    }
}

