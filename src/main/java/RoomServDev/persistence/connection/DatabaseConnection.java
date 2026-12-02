package RoomServDev.persistence.connection;

import RoomServDev.util.ConfiguracionBD;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/** Una conexión independiente por operación, cerrada por el DAO. */
public final class DatabaseConnection {
    private DatabaseConnection() { }

    public static Connection getConnection() throws SQLException {
        Properties config = ConfiguracionBD.cargar();
        return DriverManager.getConnection(config.getProperty("db.url"),
                config.getProperty("db.user"), config.getProperty("db.password"));
    }
}
