package RoomServDev.persistence.dao;

import java.util.List;
import RoomServDev.model.Hotel;

public interface HotelDAO {
    void insertar(Hotel hotel);
    Hotel obtenerPorId(int idHotel);
    Hotel obtenerPorNombres(String nombre);
    List<Hotel> obtenerTodosHoteles();
    void actualizar(Hotel hotel);
    void eliminar(int idHotel);
}