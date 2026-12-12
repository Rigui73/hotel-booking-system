package RoomServDev.controller;

import RoomServDev.model.Doble;
import RoomServDev.model.Habitacion;
import RoomServDev.model.Hotel;
import RoomServDev.model.Simple;
import RoomServDev.model.Suite;
import RoomServDev.persistence.dao.HabitacionDAO;
import RoomServDev.persistence.dao.ReservaDAO;
import RoomServDev.util.Validador;
import RoomServDev.view.VistaHabitaciones;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class ControladorHabitaciones {

    private final HabitacionDAO habitacionDAO;
    private final ReservaDAO reservaDAO;

    public ControladorHabitaciones(HabitacionDAO habitacionDAO, ReservaDAO reservaDAO) {
        this.habitacionDAO = habitacionDAO;
        this.reservaDAO = reservaDAO;
    }

    // ********* Crear (uno por tipo, cada tipo tiene atributos distintos) *********

    public void crearHabitacionSimple(Hotel hotel, int numHabitacion, int capacidad, double precioNoche,
                                      boolean disponible, String medidaCama, boolean tieneEscritorio) {
        validarDatos(hotel, numHabitacion, capacidad, precioNoche);

        Simple simple = new Simple(numHabitacion, capacidad, precioNoche, "Simple", medidaCama, tieneEscritorio);
        simple.setDisponible(disponible);
        habitacionDAO.insertar(simple, hotel.getIdHotel());
    }

    public void crearHabitacionDoble(Hotel hotel, int numHabitacion, int capacidad, double precioNoche,
                                     boolean disponible, String tipoCama, boolean supletoria,
                                     double suplementoSupletoria, boolean balcon) {
        validarDatos(hotel, numHabitacion, capacidad, precioNoche);
        if (supletoria && suplementoSupletoria < 0) {
            throw new IllegalArgumentException("El suplemento de la supletoria no puede ser negativo.");
        }
        if (!supletoria) suplementoSupletoria = 0;

        Doble doble = new Doble(numHabitacion, capacidad, precioNoche, "Doble",
                tipoCama, supletoria, suplementoSupletoria, balcon);
        doble.setDisponible(disponible);
        habitacionDAO.insertar(doble, hotel.getIdHotel());
    }

    public void crearHabitacionSuite(Hotel hotel, int numHabitacion, int capacidad, double precioNoche,
                                     boolean disponible, int numAmbientes, boolean jacuzzi,
                                     boolean incluyeSpa, boolean incluyeTerraza, String otrosServicios) {
        validarDatos(hotel, numHabitacion, capacidad, precioNoche);
        if (numAmbientes <= 0) {
            throw new IllegalArgumentException("Una suite debe tener al menos un ambiente.");
        }

        Suite suite = new Suite(numHabitacion, capacidad, precioNoche, "Suite", numAmbientes,
                jacuzzi, incluyeSpa, incluyeTerraza, otrosServicios);
        suite.setDisponible(disponible);
        habitacionDAO.insertar(suite, hotel.getIdHotel());
    }

    // ********* Consultar *********

    public List<Habitacion> listarHabitaciones(Hotel hotel) {
        if (hotel == null) return new ArrayList<>();
        return List.copyOf(habitacionDAO.obtenerPorHotel(hotel.getIdHotel()));
    }

    // tipo: 1 = Simple, 2 = Doble, 3 = Suite (igual que el menú de la vista)
    public List<Habitacion> listarHabitacionesPorTipo(Hotel hotel, int tipo) {
        if (hotel == null) return List.of();
        return habitacionDAO.obtenerPorTipo(hotel.getIdHotel(), tipo);
    }

    public List<Habitacion> listarHabitacionesDisponibles(Hotel hotel) {
        if (hotel == null) return List.of();
        return habitacionDAO.obtenerDisponibles(hotel.getIdHotel());
    }

    /**
     * Habitaciones del hotel que se pueden reservar entre dos fechas: están marcadas
     * como disponibles y no tienen ninguna reserva activa que se solape con esas fechas.
     */
    public List<Habitacion> listarHabitacionesLibres(Hotel hotel, LocalDate entrada, LocalDate salida) {
        if (hotel == null) {
            throw new IllegalArgumentException("No se ha seleccionado ningún hotel.");
        }
        Validador.validarRangoFechas(entrada, salida);
        List<Habitacion> libres = new ArrayList<>();
        for (Habitacion habitacion : habitacionDAO.obtenerDisponibles(hotel.getIdHotel())) {
            if (reservaDAO.estaLibre(habitacion.getIdHabitacion(), entrada, salida, null)) {
                libres.add(habitacion);
            }
        }
        return libres;
    }

    public Habitacion buscarHabitacion(Hotel hotel, int numHabitacion) {
        if (hotel == null) return null;
        return habitacionDAO.obtenerPorHotelYNumero(hotel.getIdHotel(), numHabitacion);
    }

    // ********* Editar (atributos comunes a todos los tipos) *********

    public void editarHabitacion(Hotel hotel, int numHabitacion, int capacidad,
                                 double precioNoche, boolean disponible) {
        Habitacion h = buscarHabitacionObligatoria(hotel, numHabitacion);
        if (capacidad <= 0 || precioNoche <= 0) {
            throw new IllegalArgumentException("La capacidad y el precio deben ser mayores que 0.");
        }
        h.setCapacidad(capacidad);
        h.setPrecioNoche(BigDecimal.valueOf(precioNoche));
        h.setDisponible(disponible);
        habitacionDAO.actualizar(h);
    }

    public void cambiarDisponibilidad(Hotel hotel, int numHabitacion, boolean disponible) {
        Habitacion habitacion = buscarHabitacionObligatoria(hotel, numHabitacion);
        habitacion.setDisponible(disponible);
        habitacionDAO.actualizar(habitacion);
    }

    // ********* Eliminar *********

    public void eliminarHabitacion(Hotel hotel, int numHabitacion) {
        Habitacion h = buscarHabitacionObligatoria(hotel, numHabitacion);
        if (reservaDAO.tieneReservasHabitacion(h.getIdHabitacion())) {
            throw new IllegalStateException("No se puede eliminar la habitación " + numHabitacion
                    + " porque tiene reservas asociadas, incluidas las canceladas.");
        }
        habitacionDAO.eliminar(h.getIdHabitacion());
    }

    public void gestionarMenu(VistaHabitaciones vista, ControladorHoteles controladorHoteles) {
        boolean volver = false;
        while (!volver) {
            char opcion = vista.mostrarMenuHabitaciones();
            try {
                switch (opcion) {
                    case '1' -> {
                        Hotel hotel = seleccionarHotel(vista, controladorHoteles);
                        if (hotel != null) vista.listarHabitaciones(listarHabitaciones(hotel));
                    }
                    case '2' -> {
                        Hotel hotel = seleccionarHotel(vista, controladorHoteles);
                        if (hotel != null) {
                            int numero = vista.pedirNumHabitacion();
                            int capacidad = vista.pedirCapacidad();
                            double precio = vista.pedirPrecio();
                            boolean disponible = vista.pedirDisponibilidad();
                            String categoria = vista.pedirCategoria();
                            if ("Doble".equalsIgnoreCase(categoria)) {
                                crearHabitacionDoble(hotel, numero, capacidad, precio, disponible,
                                        "Matrimonio", true, 25.0, vista.pedirBalcon());
                            } else if ("Suite".equalsIgnoreCase(categoria)) {
                                crearHabitacionSuite(hotel, numero, capacidad, precio, disponible,
                                        2, true, true, true, "Servicio completo");
                            } else if ("Simple".equalsIgnoreCase(categoria)) {
                                crearHabitacionSimple(hotel, numero, capacidad, precio, disponible,
                                        "90x200", true);
                            } else {
                                throw new IllegalArgumentException("Categoría inválida. Indica Simple, Doble o Suite.");
                            }
                            vista.mostrarMensaje("Habitación añadida al hotel '" + hotel.getNombre() + "'.");
                        }
                    }
                    case '3' -> {
                        Hotel hotel = seleccionarHotel(vista, controladorHoteles);
                        if (hotel != null) {
                            int numero = vista.pedirNumHabitacion();
                            int capacidad = vista.pedirNuevaCapacidad();
                            double precio = vista.pedirPrecio();
                            boolean operativa = vista.pedirEstadoOperativo();
                            editarHabitacion(hotel, numero, capacidad, precio, operativa);
                            vista.mostrarMensaje("Habitación modificada correctamente.");
                        }
                    }
                    case '4' -> {
                        Hotel hotel = seleccionarHotel(vista, controladorHoteles);
                        if (hotel != null) {
                            eliminarHabitacion(hotel, vista.pedirNumHabitacion());
                            vista.mostrarMensaje("Habitación eliminada correctamente.");
                        }
                    }
                    case '0' -> volver = true;
                    default -> vista.mostrarError("Opción no válida.");
                }
            } catch (Exception e) {
                vista.mostrarError(e.getMessage());
            }
        }
    }

    private Hotel seleccionarHotel(VistaHabitaciones vista, ControladorHoteles controladorHoteles) {
        Hotel hotel = controladorHoteles.buscarHotel(vista.pedirNombreHotel());
        if (hotel == null) vista.mostrarError("No existe ningún hotel con ese nombre.");
        return hotel;
    }

    // ********* Auxiliares (privados) *********

    private Habitacion buscarHabitacionObligatoria(Hotel hotel, int numHabitacion) {
        if (hotel == null) throw new IllegalArgumentException("No se ha seleccionado ningún hotel.");
        Habitacion h = buscarHabitacion(hotel, numHabitacion);
        if (h == null) {
            throw new IllegalArgumentException("El hotel " + hotel.getNombre()
                    + " no tiene la habitación " + numHabitacion);
        }
        return h;
    }

    private void validarDatos(Hotel hotel, int numHabitacion, int capacidad, double precioNoche) {
        if (hotel == null || hotel.getIdHotel() <= 0) {
            throw new IllegalArgumentException("No se ha seleccionado ningún hotel.");
        }
        if (numHabitacion <= 0 || capacidad <= 0 || precioNoche <= 0) {
            throw new IllegalArgumentException("Número, capacidad y precio deben ser mayores que 0.");
        }
        if (buscarHabitacion(hotel, numHabitacion) != null) {
            throw new IllegalArgumentException("Ya existe la habitación " + numHabitacion
                    + " en el hotel " + hotel.getNombre());
        }
    }
}
