package RoomServDev;

/** Solo verifica la autorización y el catálogo real; JPAUtil gestiona toda la configuración. */
final class ConfiguracionIntegracion {
    static final String BASE_AUTORIZADA = "roomservdev_db";

    private ConfiguracionIntegracion() { }

    static void validarAutorizacion(String valor) {
        if (!"true".equals(valor)) {
            throw new IllegalStateException("La integración exige roomservdev.integration=true.");
        }
    }

    static void validarBaseSeleccionada(Object base) {
        if (!BASE_AUTORIZADA.equals(base)) {
            throw new IllegalStateException("Integración bloqueada: la conexión JPA no ha seleccionado roomservdev_db.");
        }
    }
}
