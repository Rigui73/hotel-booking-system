package RoomServDev.controller;

import RoomServDev.model.Cliente;
import RoomServDev.model.Doble;
import RoomServDev.model.Habitacion;
import RoomServDev.model.Hotel;
import RoomServDev.model.Reserva;
import RoomServDev.model.ReservaSolapadaException;
import RoomServDev.persistence.dao.ReservaDAO;
import RoomServDev.util.Validador;
import RoomServDev.view.VistaReservas;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

public class ControladorReservas {

    private final ReservaDAO reservaDAO;
    private final ControladorClientes ctrlClientes;
    private final ControladorHoteles ctrlHoteles;
    private final ControladorHabitaciones ctrlHabitaciones;

    // Necesita los otros controladores para comprobar que cliente, hotel y habitación existen
    public ControladorReservas(ReservaDAO reservaDAO, ControladorClientes ctrlClientes,
                               ControladorHoteles ctrlHoteles, ControladorHabitaciones ctrlHabitaciones) {
        this.reservaDAO = reservaDAO;
        this.ctrlClientes = ctrlClientes;
        this.ctrlHoteles = ctrlHoteles;
        this.ctrlHabitaciones = ctrlHabitaciones;
    }

    // ********* Crear *********

    // El id, la fecha de reserva, el estado y el importe los pone el controlador, no el usuario
    public Reserva crearReserva(String dni, String nombreHotel, int numHabitacion,
                                LocalDate entrada, LocalDate salida, int numHuespedes)
            throws ReservaSolapadaException {

        Cliente cliente = ctrlClientes.buscarCliente(dni);
        if (cliente == null) {
            throw new IllegalArgumentException("No existe ningún cliente con DNI " + dni);
        }

        Hotel hotel = obtenerHotel(nombreHotel);
        Habitacion habitacion = obtenerHabitacion(hotel, numHabitacion);

        if (!habitacion.isDisponible()) {
            throw new IllegalStateException("La habitación " + numHabitacion + " no está disponible.");
        }

        Validador.validarRangoFechas(entrada, salida);
        validarHuespedes(habitacion, numHuespedes);

        BigDecimal importe = calcularImporte(habitacion, entrada, salida);
        // (idReserva=0 para que MySQL asigne el AUTO_INCREMENT al persistir)
        Reserva reserva = new Reserva(
                0,
                java.sql.Date.valueOf(LocalDate.now()),
                java.sql.Date.valueOf(entrada),
                java.sql.Date.valueOf(salida),
                numHuespedes,
                importe.doubleValue(),
                true,
                hotel.getNombre(),
                numHabitacion,
                cliente.getDni()
        );
        reserva.setCliente(cliente);
        reserva.setHabitacion(habitacion);
        reserva.setImporteTotal(importe);

        reservaDAO.insertar(reserva);
        return reserva;
    }

    public List<Reserva> listarReservas() {
        return  reservaDAO.listarTodos();
    }

    public List<Reserva> listarReservasCliente(String dni){
        if (dni == null || dni.isBlank()) {
            return new ArrayList<>();
        }
        return reservaDAO.listarPorCliente(dni.trim());
    }

    public List<Reserva> listarReservasActivasHotel(String nombreHotel) {
        Hotel hotel = obtenerHotel(nombreHotel);
        return reservaDAO.listarActivasPorHotel(hotel.getIdHotel());
    }

    public Reserva buscarReserva(int idReserva){
        return reservaDAO.buscarPorId(idReserva);
    }

    // Editar: la reserva
    public void editarReserva(int idReserva, LocalDate nuevaEntrada, LocalDate nuevaSalida, int nuevosHuespedes)
            throws ReservaSolapadaException {

        Reserva reserva = obtenerReservaActiva(idReserva);
        Hotel hotel = obtenerHotel(reserva.getNombreHotel());
        Habitacion habitacion = obtenerHabitacion(hotel, reserva.getNumHabitacion());

        Validador.validarRangoFechas(nuevaEntrada, nuevaSalida);
        validarHuespedes(habitacion, nuevosHuespedes);

        // El DAO vuelve a validar el solapamiento dentro de su transacción.
        reserva.setFechaEntrada(nuevaEntrada);
        reserva.setFechaSalida(nuevaSalida);
        reserva.setNumHuespedes(nuevosHuespedes);
        reserva.setImporteTotal(calcularImporte(habitacion, nuevaEntrada, nuevaSalida));
        reservaDAO.modificar(reserva);
    }

    // Cancelar: la reserva queda en el historial pero deja de estar activa
    public void cancelarReserva(int idReserva) throws ReservaSolapadaException {
        reservaDAO.cancelar(idReserva);
    }

    // Eliminar: la reserva desaparece por completo
    public void eliminarReserva(int idReserva) {
        if (buscarReserva(idReserva) == null) {
            throw new IllegalArgumentException("No existe ninguna reserva con id " + idReserva);
        }
        reservaDAO.eliminar(idReserva);
    }

    public void gestionarMenu(VistaReservas vista) {
        boolean volver = false;
        while (!volver) {
            char opcion = vista.mostrarMenuReservas();
            try {
                switch (opcion) {
                    case '1' -> vista.listarReservas(listarReservas());
                    case '2' -> {
                        String dni = vista.pedirDni();
                        vista.listarReservas("Reserva del cliente " + dni, listarReservasCliente(dni));
                    }
                    case '3' -> {
                        String hotel = vista.pedirNombreHotel();
                        vista.listarReservas("Reservas activas del hotel " + hotel, listarReservasActivasHotel(hotel));
                    }
                    case '4' -> {
                        String dni = vista.pedirDni();
                        String hotel = vista.pedirNombreHotel();
                        int habitacion = vista.pedirNumHabitacion();
                        int huespedes = vista.pedirHuespedes();
                        LocalDate entrada = vista.pedirFechaEntrada();
                        LocalDate salida = vista.pedirFechaSalida();
                        Reserva reserva = crearReserva(dni, hotel, habitacion, entrada, salida, huespedes);
                        vista.mostrarMensaje("Reserva confirmada. Id: " + reserva.getIdReserva()
                                + ". Importe: " + reserva.getImporteTotal() + "€");
                    }
                    case '5' -> {
                        int id = vista.pedirIdReserva();
                        LocalDate entrada = vista.pedirNuevaFechaEntrada();
                        LocalDate salida = vista.pedirNuevaFechaSalida();
                        int huespedes = vista.pedirNuevosHuespedes();
                        editarReserva(id, entrada, salida, huespedes);
                        vista.mostrarMensaje("Reserva modificada correctamente.");
                    }
                    case '6' -> {
                        int id = vista.pedirIdReserva();
                        String modo = vista.pedirModoCancelacion();
                        if (modo.equalsIgnoreCase("E")) {
                            eliminarReserva(id);
                            vista.mostrarMensaje("Reserva eliminada; las fechas vuelven a estar disponibles.");
                        } else if (modo.equalsIgnoreCase("C")) {
                            cancelarReserva(id);
                            vista.mostrarMensaje("Reserva cancelada; las fechas vuelven a estar disponibles.");
                        } else {
                            vista.mostrarError("Indica C para cancelar o E para eliminar.");
                        }
                    }
                    case '0' -> volver = true;
                    default -> vista.mostrarError("Opción no válida.");
                }
            } catch (Exception e) {
                vista.mostrarError(e.getMessage() == null ? "Error inesperado.": e.getMessage());
            }
        }
    }

    // ********* Auxiliares (privados) *********

    private BigDecimal calcularImporte(Habitacion habitacion, LocalDate entrada, LocalDate salida) {
        long noches = ChronoUnit.DAYS.between(entrada, salida);
        BigDecimal precioNoche = habitacion.getPrecioNoche();
        if (habitacion instanceof Doble doble && doble.isSupletoria() && doble.getSuplementSupletoria() != null){
            precioNoche = precioNoche.add(doble.getSuplementSupletoria());
        }
        return precioNoche.multiply(BigDecimal.valueOf(noches).setScale(2, RoundingMode.HALF_UP));
    }

    private void validarHuespedes(Habitacion habitacion, int numHuespedes) {
        if (numHuespedes <= 0) {
            throw new IllegalArgumentException("Debe haber al menos un huésped.");
        }
        if (numHuespedes > habitacion.getCapacidad()) {
            throw new IllegalArgumentException("La habitación admite como máximo "
                    + habitacion.getCapacidad() + " huéspedes.");
        }
    }

    private Hotel obtenerHotel(String nombreHotel) {
        Hotel hotel = ctrlHoteles.buscarHotel(nombreHotel);
        if (hotel == null) {
            throw new IllegalArgumentException("No existe ningún hotel llamado " + nombreHotel);
        }
        return hotel;
    }

    private Habitacion obtenerHabitacion(Hotel hotel, int numHabitacion) {
        Habitacion habitacion = ctrlHabitaciones.buscarHabitacion(hotel, numHabitacion);
        if (habitacion == null) {
            throw new IllegalArgumentException("El hotel " + hotel.getNombre()
                    + " no tiene la habitación " + numHabitacion);
        }
        return habitacion;
    }

    private Reserva obtenerReservaActiva(int idReserva) {
        Reserva reserva = buscarReserva(idReserva);
        if (reserva == null) {
            throw new IllegalArgumentException("No existe ninguna reserva con id " + idReserva);
        }
        if (!reserva.isEstado()) {
            throw new IllegalStateException("La reserva " + idReserva + " está cancelada.");
        }
        return reserva;
    }
}
