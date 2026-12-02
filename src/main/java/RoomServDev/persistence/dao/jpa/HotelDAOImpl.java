package RoomServDev.persistence.dao.jpa;

import RoomServDev.persistence.dao.*;

import RoomServDev.model.Hotel;
import RoomServDev.model.EntidadNoEncontradaException;
import RoomServDev.model.RestriccionVioladaException;
import java.util.List;
import java.util.Locale;

public class HotelDAOImpl implements HotelDAO {
    @Override
    public void insertar(Hotel hotel) {
        GenericDAOImpl.ejecutarEnTransaccion(Hotel.class, em -> { em.persist(hotel); return null; });
    }

    @Override
    public Hotel obtenerPorId(int idHotel) {
        return GenericDAOImpl.consultar(Hotel.class, em -> em.find(Hotel.class, idHotel));
    }

    @Override
    public Hotel obtenerPorNombres(String nombre) {
        return GenericDAOImpl.consultar(Hotel.class, em -> em.createQuery(
                "SELECT h FROM Hotel h WHERE h.nombre = :nombre", Hotel.class)
                .setParameter("nombre", nombre).getResultList().stream().findFirst().orElse(null));
    }

    @Override
    public List<Hotel> obtenerTodosHoteles() {
        return GenericDAOImpl.consultar(Hotel.class, em -> em.createQuery(
                "SELECT h FROM Hotel h", Hotel.class).getResultList());
    }

    @Override
    public List<Hotel> obtenerPorCiudad(String ciudad) {
        return GenericDAOImpl.consultar(Hotel.class, em -> em.createQuery(
                "SELECT h FROM Hotel h WHERE LOWER(h.ciudad) = :ciudad", Hotel.class)
                .setParameter("ciudad", ciudad.trim().toLowerCase(Locale.ROOT)).getResultList());
    }

    @Override
    public List<Hotel> obtenerConDisponibilidad() {
        return GenericDAOImpl.consultar(Hotel.class, em -> em.createQuery(
                "SELECT h FROM Hotel h WHERE EXISTS (SELECT hab.idHabitacion FROM Habitacion hab "
                        + "WHERE hab.hotel = h AND hab.disponible = true)", Hotel.class).getResultList());
    }

    @Override
    public void actualizar(Hotel hotel) {
        GenericDAOImpl.ejecutarEnTransaccion(Hotel.class, em -> {
            if (em.find(Hotel.class, hotel.getIdHotel()) == null)
                throw new EntidadNoEncontradaException("No existe el hotel a actualizar.");
            em.merge(hotel);
            return null;
        });
    }

    @Override
    public void eliminar(int idHotel) {
        GenericDAOImpl.ejecutarEnTransaccion(Hotel.class, em -> {
            Hotel hotel = em.find(Hotel.class, idHotel);
            if (hotel == null) throw new EntidadNoEncontradaException("No existe el hotel indicado.");
            Long habitaciones = em.createQuery("SELECT COUNT(h) FROM Habitacion h "
                    + "WHERE h.hotel.idHotel = :idHotel", Long.class)
                    .setParameter("idHotel", idHotel).getSingleResult();
            if (habitaciones > 0) throw new RestriccionVioladaException(
                    "No se puede eliminar el hotel porque tiene habitaciones asociadas.", null);
            em.remove(hotel);
            return null;
        });
    }
}
