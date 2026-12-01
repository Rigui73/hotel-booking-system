package RoomServDev.model;

/**
 * Se intenta modificar o eliminar un registro que no existe en la base de datos.
 */
public class EntidadNoEncontradaException extends PersistenciaException {

    public EntidadNoEncontradaException(String mensaje) {
        super(mensaje);
    }
}
