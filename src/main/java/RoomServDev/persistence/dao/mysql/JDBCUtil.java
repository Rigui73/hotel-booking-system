package RoomServDev.persistence.dao.mysql;

import RoomServDev.model.PersistenciaException;
import RoomServDev.model.RestriccionVioladaException;
import java.sql.Connection;
import java.sql.SQLException;

/** Auxiliares pequeños compartidos por los cuatro DAO JDBC. */
final class JDBCUtil {
    private JDBCUtil() { }

    static PersistenciaException traducir(SQLException error) {
        if (error.getSQLState() != null && error.getSQLState().startsWith("23")) {
            return new RestriccionVioladaException("La operación incumple una restricción de los datos.", error);
        }
        return new PersistenciaException("No se ha podido completar la operación JDBC.", error);
    }

    static void rollback(Connection conn, Throwable error) {
        try { conn.rollback(); }
        catch (SQLException fallo) { error.addSuppressed(fallo); }
    }
}
