
package RoomServDev.persistence.dao;

import RoomServDev.model.Hotel;
import RoomServDev.util.JPAUtil;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.NoResultException;
import java.util.List;

public class HotelDAOImpl implements HotelDAO {

    @Override
    public void insertar(Hotel hotel) {
        EntityManager em = JPAUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            em.persist(hotel);
            tx.commit();
        } catch (Exception e) {
            if (tx.isActive()) tx.rollback();
            throw new RuntimeException("Error al insertar el hotel: " + e.getMessage(), e);
        } finally {
            em.close();
        }
    }

    @Override
    public Hotel obtenerPorId(int idHotel) {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            return em.find(Hotel.class, idHotel);
        } finally {
            em.close();
        }
    }

    @Override
    public Hotel obtenerPorNombres(String nombre) {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            return em.createQuery("SELECT h FROM Hotel h WHERE h.nombre = :nombre", Hotel.class)
                    .setParameter("nombre", nombre)
                    .getSingleResult();
        } catch (NoResultException e) {
            return null;
        } finally {
            em.close();
        }
    }

    @Override
    public List<Hotel> obtenerTodosHoteles() {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            return em.createQuery("SELECT h FROM Hotel h", Hotel.class)
                    .getResultList();
        } finally {
            em.close();
        }
    }

    @Override
    public void actualizar(Hotel hotel) {
        EntityManager em = JPAUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            em.merge(hotel);
            tx.commit();
        } catch (Exception e) {
            if (tx.isActive()) tx.rollback();
            throw new RuntimeException("Error al actualizar el hotel: " + e.getMessage(), e);
        } finally {
            em.close();
        }
    }

    @Override
    public void eliminar(int idHotel) {
        EntityManager em = JPAUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            Hotel hotel = em.find(Hotel.class, idHotel);
            if (hotel != null) {
                em.remove(hotel);
            }
            tx.commit();
        } catch (Exception e) {
            if (tx.isActive()) tx.rollback();
            throw new RuntimeException("Error al eliminar el hotel: " + e.getMessage(), e);
        } finally {
            em.close();
        }
    }
}