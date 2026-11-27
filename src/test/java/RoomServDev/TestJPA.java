package RoomServDev;

import RoomServDev.util.JPAUtil;
import jakarta.persistence.EntityManager;

public class TestJPA {
    public static void main(String[] args) {
        try (EntityManager em = JPAUtil.getEntityManager()) {
            System.out.println("¡Conexión con Hibernate/JPA establecida correctamente!");
        } catch (Exception e) {
            System.err.println("Error al conectar con JPA:");
            e.printStackTrace();
        } finally {
            JPAUtil.close();
        }
    }
}