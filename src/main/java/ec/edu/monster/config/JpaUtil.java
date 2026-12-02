package ec.edu.monster.config;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;
import java.util.HashMap;
import java.util.Map;

/**
 * Crea una sola EntityManagerFactory por aplicación.
 *
 * Las credenciales NO están en persistence.xml: se leen de propiedades de la JVM
 * (-DEUREKA_DB_URL=...) o de variables de entorno con el mismo nombre.
 */
public class JpaUtil {

    private static final EntityManagerFactory FACTORY =
        Persistence.createEntityManagerFactory("EurekaBankPU", configuracionExterna());

    private JpaUtil() {
    }

    private static Map<String, String> configuracionExterna() {
        Map<String, String> props = new HashMap<>();
        agregar(props, "jakarta.persistence.jdbc.url", "EUREKA_DB_URL");
        agregar(props, "jakarta.persistence.jdbc.user", "EUREKA_DB_USER");
        agregar(props, "jakarta.persistence.jdbc.password", "EUREKA_DB_PASSWORD");
        return props;
    }

    private static void agregar(Map<String, String> props, String propiedadJpa, String variable) {
        String valor = System.getProperty(variable, System.getenv(variable));
        if (valor != null && !valor.isBlank()) {
            props.put(propiedadJpa, valor);
        }
    }

    public static EntityManager getEntityManager() {
        return FACTORY.createEntityManager();
    }

    public static void close() {
        if (FACTORY.isOpen()) {
            FACTORY.close();
        }
    }
}
