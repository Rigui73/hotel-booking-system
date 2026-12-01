package RoomServDev.model;

/**
 * Error al acceder a la base de datos a través de JPA.
 *
 * Es una excepción no comprobada (como las de JPA), de modo que las interfaces DAO
 * no dependen de java.sql ni de Hibernate. La lanza GenericDAOImpl envolviendo el
 * error original.
 */
public class PersistenciaException extends RuntimeException {

    public PersistenciaException(String mensaje) {
        super(mensaje);
    }

    public PersistenciaException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
