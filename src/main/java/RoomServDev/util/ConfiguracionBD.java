package RoomServDev.util;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Configuración externa compartida por JDBC y JPA. */
public final class ConfiguracionBD {
    private ConfiguracionBD() {
    }

    public static Properties cargar() {
        String alternativa = System.getProperty("roomservdev.db.config");
        if (alternativa != null && alternativa.isBlank()) {
            throw new IllegalStateException("roomservdev.db.config debe indicar un fichero de configuración.");
        }
        Path archivo = Path.of(alternativa == null ? "db.properties" : alternativa);
        Properties config = new Properties();
        try (InputStream input = Files.newInputStream(archivo)) {
            config.load(input);
        } catch (IOException e) {
            throw new IllegalStateException(
                    "No se ha podido leer la configuración de base de datos. "
                            + "Crea db.properties en el directorio de trabajo "
                            + " o indica -Droomservdev.db.config=ruta-al-fichero.",
                    e);
        }
        for (String nombre : new String[] { "db.url", "db.user", "db.password" }) {
            if (config.getProperty(nombre) == null || config.getProperty(nombre).isBlank()) {
                throw new IllegalStateException("Falta la propiedad obligatoria " + nombre + " en la configuración.");
            }
        }
        return config;
    }
}
