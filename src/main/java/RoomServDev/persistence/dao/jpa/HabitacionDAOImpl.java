package RoomServDev.persistence.dao.jpa;

import RoomServDev.persistence.dao.*;

import RoomServDev.model.*;
import java.util.List;

public class HabitacionDAOImpl implements HabitacionDAO {
    @Override
    public void insertar(Habitacion habitacion, int idHotel) {
        GenericDAOImpl.ejecutarEnTransaccion(Habitacion.class, em -> {
            Hotel hotel = em.find(Hotel.class, idHotel);
            if (hotel == null) throw new EntidadNoEncontradaException("No existe el hotel indicado.");
            habitacion.setHotel(hotel);
            em.persist(habitacion);
            return null;
        });
    }

    @Override
    public Habitacion obtenerPorId(int idHabitacion) {
        // El consumidor solo utiliza los atributos propios; no necesita cargar el hotel.
        return GenericDAOImpl.consultar(Habitacion.class, em -> em.find(Habitacion.class, idHabitacion));
    }

    @Override
    public List<Habitacion> obtenerPorHotel(int idHotel) {
        return GenericDAOImpl.consultar(Habitacion.class, em -> em.createQuery(
                "SELECT h FROM Habitacion h WHERE h.hotel.idHotel = :hotel", Habitacion.class)
                .setParameter("hotel", idHotel).getResultList());
    }

    @Override
    public Habitacion obtenerPorHotelYNumero(int idHotel, int numero) {
        return GenericDAOImpl.consultar(Habitacion.class, em -> em.createQuery(
                "SELECT h FROM Habitacion h JOIN FETCH h.hotel WHERE h.hotel.idHotel = :hotel AND h.numHabitacion = :numero",
                Habitacion.class).setParameter("hotel", idHotel).setParameter("numero", numero)
                .getResultList().stream().findFirst().orElse(null));
    }

    @Override
    public List<Habitacion> obtenerPorTipo(int idHotel, int tipo) {
        Class<? extends Habitacion> clase = switch (tipo) {
            case 1 -> Simple.class;
            case 2 -> Doble.class;
            case 3 -> Suite.class;
            default -> null;
        };
        if (clase == null) return List.of();
        return GenericDAOImpl.consultar(Habitacion.class, em -> em.createQuery(
                "SELECT h FROM Habitacion h WHERE h.hotel.idHotel = :hotel AND TYPE(h) = :tipo",
                Habitacion.class).setParameter("hotel", idHotel).setParameter("tipo", clase).getResultList());
    }

    @Override
    public List<Habitacion> obtenerDisponibles(int idHotel) {
        return GenericDAOImpl.consultar(Habitacion.class, em -> em.createQuery(
                "SELECT h FROM Habitacion h WHERE h.hotel.idHotel = :hotel AND h.disponible = true",
                Habitacion.class).setParameter("hotel", idHotel).getResultList());
    }

    @Override
    public void actualizar(Habitacion habitacion) {
        GenericDAOImpl.ejecutarEnTransaccion(Habitacion.class, em -> {
            if (em.find(Habitacion.class, habitacion.getIdHabitacion()) == null)
                throw new EntidadNoEncontradaException("No existe la habitacion a actualizar.");
            em.merge(habitacion);
            return null;
        });
    }

    @Override
    public void eliminar(int idHabitacion) {
        GenericDAOImpl.ejecutarEnTransaccion(Habitacion.class, em -> {
            Habitacion habitacion = em.find(Habitacion.class, idHabitacion);
            if (habitacion == null) throw new EntidadNoEncontradaException("No existe la habitacion indicada.");
            Long reservas = em.createQuery("SELECT COUNT(r) FROM Reserva r "
                    + "WHERE r.habitacion.idHabitacion = :idHabitacion", Long.class)
                    .setParameter("idHabitacion", idHabitacion).getSingleResult();
            if (reservas > 0) throw new RestriccionVioladaException(
                    "No se puede eliminar la habitacion porque tiene reservas asociadas, incluidas las canceladas.", null);
            em.remove(habitacion);
            return null;
        });
    }
}
