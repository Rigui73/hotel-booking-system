package RoomServDev.persistence.dao;

import RoomServDev.model.Reserva;
import RoomServDev.model.ReservaSolapadaException;

import java.time.LocalDate;
import java.util.List;


public interface ReservaDAO extends GenericDAO<Reserva, Integer> {

    /**
     * @param idReservaIgnorar reserva que no cuenta (al modificarla); null al crear
     */
    boolean estaLibre(int idHabitacion, LocalDate entrada, LocalDate salida, Integer idReservaIgnorar);

    /** Reservas del cliente, de la más reciente a la más antigua. */
    List<Reserva> listarPorCliente(String dniCliente);

    /** Reservas activas (estado = true) de todas las habitaciones del hotel. */
    List<Reserva> listarActivasPorHotel(int idHotel);

    /** Alta atómica: resuelve cliente y habitación, comprueba solapamiento y persiste. */
    void insertar(Reserva reserva) throws ReservaSolapadaException;

    /** Modifica fechas, huéspedes e importe dentro de una transacción, revalidando el solapamiento. */
    void modificar(Reserva reserva) throws ReservaSolapadaException;

    void actualizarEstado(int idReserva, boolean activa) throws ReservaSolapadaException;

    /** Cancelación atómica: la reserva queda en el historial y libera sus fechas. */
    void cancelar(int idReserva) throws ReservaSolapadaException;

    /** Se mantiene por compatibilidad con el código y los tests anteriores. */
    default Reserva obtenerPorId(int idReserva) {
        return buscarPorId(idReserva);
    }

    /** Se mantiene por compatibilidad con el código y los tests anteriores. */
    default List<Reserva> obtenerPorCliente(String dniCliente) {
        return listarPorCliente(dniCliente);
    }

    /** Se mantiene por compatibilidad con el código y los tests anteriores. */
    default List<Reserva> obtenerTodas() {
        return listarTodos();
    }
}
