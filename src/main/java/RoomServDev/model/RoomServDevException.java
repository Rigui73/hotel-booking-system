package RoomServDev.model;

/**
 * Excepción base de las reglas de negocio de la aplicación.
 *
 * Todas las excepciones comprobadas propias (cliente duplicado, hotel con reservas,
 * reserva solapada...) heredan de ella. Así un controlador puede capturarlas todas
 * juntas con un solo catch cuando no necesita distinguirlas.
 */
public class RoomServDevException extends Exception {

    public RoomServDevException(String mensaje) {
        super(mensaje);
    }

    public RoomServDevException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
