package RoomServDev.util;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;

import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

public class JPAUtil {

    private static final String PERSISTENCE_UNIT_NAME = "HotelPU";
    private static EntityManagerFactory emf;

    private JPAUtil() {
    }

    public static EntityManager getEntityManager() {
        if (emf == null || !emf.isOpen()) {
            emf = Persistence.createEntityManagerFactory(PERSISTENCE_UNIT_NAME, cargarConfiguracion());
        }
        return emf.createEntityManager();
    }

    /** El fichero explícito tiene prioridad y nunca se sustituye por otro si falla. */
    private static Map<String, Object> cargarConfiguracion() {
        Properties config = ConfiguracionBD.cargar();

        Map<String, Object> propiedades = new HashMap<>();
        propiedades.put("jakarta.persistence.jdbc.url", config.getProperty("db.url"));
        propiedades.put("jakarta.persistence.jdbc.user", config.getProperty("db.user"));
        propiedades.put("jakarta.persistence.jdbc.password", config.getProperty("db.password"));
        propiedades.put("hibernate.show_sql", Boolean.parseBoolean(
                System.getProperty("roomservdev.jpa.show_sql", "false")));
        return propiedades;
    }

    public static void close() {
        if (emf != null && emf.isOpen()) {
            emf.close();
        }
    }
}
