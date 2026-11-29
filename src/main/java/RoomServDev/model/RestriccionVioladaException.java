package RoomServDev.model;

/**
 * La base de datos ha rechazado la operación por una restricción: clave primaria o
 * campo UNIQUE repetido, o clave foránea que impide borrar un registro con datos
 * asociados.
 *
 * Los controladores la traducen a su excepción de negocio
 * (por ejemplo, ClienteDuplicadoException o ClienteConReservaException).
 */
public class RestriccionVioladaException extends PersistenciaException {

    public RestriccionVioladaException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
