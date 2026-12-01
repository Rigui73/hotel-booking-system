package RoomServDev.model;

/**
 * Se lanza cuando un dato introducido por el usuario no tiene un formato válido
 * (DNI, email, teléfono, fecha, número...).
 *
 * Hereda de IllegalArgumentException para que los controladores que ya capturan
 * IllegalArgumentException sigan funcionando sin cambios.
 */
public class ValidacionException extends IllegalArgumentException {

    public ValidacionException(String mensaje) {
        super(mensaje);
    }
}
