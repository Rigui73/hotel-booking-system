
package RoomServDev.persistence.dao;

import RoomServDev.model.Habitacion;
import RoomServDev.model.Hotel;
import RoomServDev.util.JPAUtil;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import java.util.List;

public class HabitacionDAOImpl implements HabitacionDAO {

    @Override
    public void insertar(Habitacion habitacion, int idHotel) {
        EntityManager em = JPAUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            // Obtenemos una referencia proxy del Hotel por su ID para asignar la FK
            Hotel hotelRef = em.getReference(Hotel.class, idHotel);
            habitacion.setHotel(hotelRef);
            em.persist(habitacion);
            tx.commit();
        } catch (Exception e) {
            if (tx.isActive()) tx.rollback();
            throw new RuntimeException("Error al insertar la habitación: " + e.getMessage(), e);
        } finally {
            em.close();
        }
    }

    @Override
    public Habitacion obtenerPorId(int idHabitacion) {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            return em.find(Habitacion.class, idHabitacion);
        } finally {
            em.close();
        }
    }

    @Override
    public List<Habitacion> obtenerPorHotel(int idHotel) {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            return em.createQuery(
                            "SELECT hab FROM Habitacion hab WHERE hab.hotel.idHotel = :idHotel",
                            Habitacion.class)
                    .setParameter("idHotel", idHotel)
                    .getResultList();
        } finally {
            em.close();
        }
    }

    @Override
    public void actualizar(Habitacion habitacion) {
        EntityManager em = JPAUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            em.merge(habitacion);
            tx.commit();
        } catch (Exception e) {
            if (tx.isActive()) tx.rollback();
            throw new RuntimeException("Error al actualizar la habitación: " + e.getMessage(), e);
        } finally {
            em.close();
        }
    }

    @Override
    public void eliminar(int idHabitacion) {
        EntityManager em = JPAUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            Habitacion habitacion = em.find(Habitacion.class, idHabitacion);
            if (habitacion != null) {
                em.remove(habitacion);
            }
            tx.commit();
        } catch (Exception e) {
            if (tx.isActive()) tx.rollback();
            throw new RuntimeException("Error al eliminar la habitación: " + e.getMessage(), e);
        } finally {
            em.close();
        }
    }
}