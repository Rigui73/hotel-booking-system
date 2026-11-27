
package RoomServDev.persistence.dao;

import java.util.List;
import RoomServDev.model.Habitacion;

public interface HabitacionDAO {
    void insertar(Habitacion habitacion, int idHotel);
    Habitacion obtenerPorId(int idHabitacion);
    List<Habitacion> obtenerPorHotel(int idHotel);
    void actualizar(Habitacion habitacion);
    void eliminar(int idHabitacion);
}