package RoomServDev;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class TestConfiguracionIntegracion {
    @Test
    void exigeAutorizacionExplicita() {
        for (String valor : new String[]{null, "", "false", "TRUE"})
            assertThrows(IllegalStateException.class, () -> ConfiguracionIntegracion.validarAutorizacion(valor));
    }

    @Test
    void aceptaAutorizacionExplicita() {
        assertDoesNotThrow(() -> ConfiguracionIntegracion.validarAutorizacion("true"));
    }

    @Test
    void rechazaCatalogosDistintosDelAutorizado() {
        for (String base : new String[]{null, "", "roomservdev_test", "roomservdev_db_extra"})
            assertThrows(IllegalStateException.class, () -> ConfiguracionIntegracion.validarBaseSeleccionada(base));
    }

    @Test
    void aceptaElCatalogoRealAutorizado() {
        assertDoesNotThrow(() -> ConfiguracionIntegracion.validarBaseSeleccionada("roomservdev_db"));
    }
}
