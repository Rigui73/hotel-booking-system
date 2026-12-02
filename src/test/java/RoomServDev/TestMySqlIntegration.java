package RoomServDev;

import RoomServDev.controller.*;
import RoomServDev.model.*;
import RoomServDev.persistence.dao.*;
import RoomServDev.persistence.factory.DAOFactory;
import RoomServDev.persistence.connection.DatabaseConnection;
import RoomServDev.util.JPAUtil;
import RoomServDev.view.VistaClientes;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;

/** Integración optativa compartida por JDBC y JPA; verifica el catálogo antes de escribir. */
@EnabledIfSystemProperty(named = "roomservdev.integration", matches = "true")
class TestMySqlIntegration {
    private final DAOFactory factory = DAOFactory.getDAOFactory();
    private final ClienteDAO clienteDAO = factory.getClienteDAO();
    private final HotelDAO hotelDAO = factory.getHotelDAO();
    private final HabitacionDAO habitacionDAO = factory.getHabitacionDAO();
    private final ReservaDAO reservaDAO = factory.getReservaDAO();
    private final ControladorClientes clientes = new ControladorClientes(new VistaClientes(new Scanner("")), clienteDAO);
    private final ControladorHoteles hoteles = new ControladorHoteles(hotelDAO, habitacionDAO);
    private final ControladorHabitaciones habitaciones = new ControladorHabitaciones(habitacionDAO, reservaDAO);
    private final ControladorReservas reservas = new ControladorReservas(reservaDAO, clienteDAO, hotelDAO, habitacionDAO);
    private final Set<String> dnisPropios = new HashSet<>();
    private boolean destinoVerificado;
    private boolean tareasTerminadas = true;
    private String marca, dni, email;
    private Hotel hotel;
    private final LocalDate entrada = LocalDate.now().plusDays(10);

    @BeforeEach
    void prepararDestinoYDatos() throws Exception {
        ConfiguracionIntegracion.validarAutorizacion(System.getProperty("roomservdev.integration"));
        JPAUtil.close(); // No reutilizar una fábrica abierta con otra configuración.
        comprobarBaseReal();
        if (!esJDBC()) comprobarEsquemaJPA();
        destinoVerificado = true;
        marca = "IT-ROOMSERVDEV-" + UUID.randomUUID().toString().substring(0, 12);
        dni = nuevoDni();
        email = marca.toLowerCase(Locale.ROOT) + "@example.invalid";
        clientes.crearCliente(marca, marca, "Prueba", dni, 900000001, email);
        hoteles.crearHotel(marca, "Calle de pruebas 1", marca, 900000002);
        hotel = hotelDAO.obtenerPorNombres(marca);
        assertNotNull(hotel);
        habitaciones.crearHabitacionSimple(hotel, 101, 2, 100, true, "90x200", true);
        habitaciones.crearHabitacionDoble(hotel, 102, 3, 125, true, "Matrimonio", true, 20, true);
        habitaciones.crearHabitacionSuite(hotel, 103, 4, 200, true, 2, true, true, true, "Prueba");
    }

    private void comprobarBaseReal() {
        try (var conn=DatabaseConnection.getConnection(); var ps=conn.prepareStatement("SELECT DATABASE()"); var rs=ps.executeQuery()) {
            assertTrue(rs.next());
            ConfiguracionIntegracion.validarBaseSeleccionada(rs.getString(1));
        } catch(java.sql.SQLException e) { throw new IllegalStateException("No se pudo verificar el destino de integración.",e); }
    }

    private void comprobarEsquemaJPA() {
        try (EntityManager em = JPAUtil.getEntityManager()) {
            ConfiguracionIntegracion.validarBaseSeleccionada(em.createNativeQuery("SELECT DATABASE()").getSingleResult());
        }
    }

    @Test
    void crudConsultasHerenciaRelacionesYRestricciones() throws Exception {
        assertEquals(marca, clienteDAO.buscarPorDni(dni).getNombre());
        assertEquals(dni, clienteDAO.buscarPorEmail(email.toUpperCase(Locale.ROOT)).getDni());
        assertTrue(clienteDAO.buscarPorApellidos(marca).stream().anyMatch(c -> c.getDni().equals(dni)));
        assertTrue(clienteDAO.listarTodos().stream().anyMatch(c -> c.getDni().equals(dni)));
        clientes.editarCliente(dni, dni, marca + " editado", marca + " Nuevo", "Prueba", 900000003, email);
        assertEquals(marca + " editado", clienteDAO.buscarPorDni(dni).getNombre());
        assertEquals(marca + " Nuevo", clienteDAO.buscarPorDni(dni).getApellido1());
        assertThrows(ClienteDuplicadoException.class, () -> clientes.crearCliente(marca, marca, "", dni, 900000001, email));
        String otroDni = nuevoDni();
        assertThrows(RestriccionVioladaException.class, () -> clienteDAO.guardar(new Cliente(marca, marca, "", otroDni, 900000001, email)));
        assertNull(clienteDAO.buscarPorDni(otroDni));
        hoteles.editarHotel(marca, "Calle actualizada", marca, 900000004);
        assertEquals("Calle actualizada", hotelDAO.obtenerPorId(hotel.getIdHotel()).getDireccion());
        assertTrue(hotelDAO.obtenerPorCiudad(marca).stream().anyMatch(h -> h.getIdHotel() == hotel.getIdHotel()));
        assertTrue(hotelDAO.obtenerConDisponibilidad().stream().anyMatch(h -> h.getIdHotel() == hotel.getIdHotel()));
        Hotel duplicado = new Hotel();
        duplicado.setNombre(marca); duplicado.setCiudad(marca);
        duplicado.setDireccion("Prueba"); duplicado.setTelefono(900000001);
        assertThrows(RestriccionVioladaException.class, () -> hotelDAO.insertar(duplicado));
        assertInstanceOf(Simple.class, habitacion(101));
        assertInstanceOf(Doble.class, habitacion(102));
        assertInstanceOf(Suite.class, habitacion(103));
        assertEquals("90x200", ((Simple) habitacion(101)).getMedidaCama());
        assertEquals(2, ((Suite) habitacion(103)).getNumAmbientes());
        for (int tipo = 1; tipo <= 3; tipo++) assertEquals(1, habitacionDAO.obtenerPorTipo(hotel.getIdHotel(), tipo).size());
        assertEquals(3, habitacionDAO.obtenerDisponibles(hotel.getIdHotel()).size());
        habitaciones.editarHabitacion(hotel, 101, 3, 110, false);
        assertEquals(2, habitacionDAO.obtenerDisponibles(hotel.getIdHotel()).size());
        assertEquals(3, habitacion(101).getCapacidad());
        assertImporte("110", habitacion(101).getPrecioNoche());
        habitaciones.cambiarDisponibilidad(hotel, 102, false);
        habitaciones.cambiarDisponibilidad(hotel, 103, false);
        assertFalse(hotelDAO.obtenerConDisponibilidad().stream().anyMatch(h -> h.getIdHotel() == hotel.getIdHotel()));
        habitaciones.cambiarDisponibilidad(hotel, 102, true);
        habitaciones.cambiarDisponibilidad(hotel, 103, true);
        assertThrows(HotelConReservaException.class, () -> hoteles.eliminarHotel(marca));
        assertThrows(RestriccionVioladaException.class, () -> hotelDAO.eliminar(hotel.getIdHotel()));
        Reserva r = reservas.crearReserva(dni, marca, 102, entrada, entrada.plusDays(2), 2);
        Reserva leida = reservaDAO.buscarPorId(r.getIdReserva()); // El DAO ya cerró su EntityManager.
        assertEquals(marca, leida.getHabitacion().getHotel().getNombre());
        assertEquals(dni, leida.getCliente().getDni());
        assertEquals(marca, leida.getNombreHotel()); assertEquals(102, leida.getNumHabitacion());
        assertImporte("290", leida.getImporteTotal()); // (125 + 20) * 2
        assertEquals(1, reservaDAO.listarPorCliente(dni).size());
        assertEquals(1, reservaDAO.listarActivasPorHotel(hotel.getIdHotel()).size());
        assertTrue(reservaDAO.tieneReservasHabitacion(habitacion(102).getIdHabitacion()));
        String dniAnterior = dni;
        String dniNuevo = nuevoDni();
        clientes.editarCliente(dniAnterior, dniNuevo, marca, marca, "Prueba", 900000001, email);
        dni = dniNuevo;
        assertNull(clienteDAO.buscarPorDni(dniAnterior));
        assertEquals(dniNuevo, reservaDAO.buscarPorId(r.getIdReserva()).getDniCliente());
        assertEquals(1, reservaDAO.listarPorCliente(dniNuevo).size());
        assertThrows(ClienteConReservaException.class, () -> clientes.eliminarCliente(dniNuevo));
        assertThrows(RestriccionVioladaException.class, () -> clienteDAO.eliminar(dniNuevo));
        if (esJDBC()) {
            assertThrows(java.sql.SQLException.class, () -> {
                try(var conn=DatabaseConnection.getConnection(); var ps=conn.prepareStatement("DELETE FROM clientes WHERE dni=?")) {
                    ps.setString(1,dniNuevo); ps.executeUpdate();
                }
            });
        } else {
        // Forzar la FK real con JPA, sin pasar por la comprobación anticipada del DAO.
        assertThrows(jakarta.persistence.PersistenceException.class, () -> {
            try (EntityManager em = JPAUtil.getEntityManager()) {
                EntityTransaction tx = em.getTransaction();
                try { tx.begin(); em.remove(em.find(Cliente.class, dniNuevo)); em.flush(); }
                finally { if (tx.isActive()) tx.rollback(); }
            }
        });
        }
        assertNotNull(clienteDAO.buscarPorDni(dniNuevo));
        assertThrows(IllegalStateException.class, () -> habitaciones.eliminarHabitacion(hotel, 102));
        assertThrows(RestriccionVioladaException.class, () -> habitacionDAO.eliminar(habitacion(102).getIdHabitacion()));
        reservas.cancelarReserva(r.getIdReserva());
        assertTrue(reservaDAO.tieneReservasHabitacion(habitacion(102).getIdHabitacion()));
        assertThrows(IllegalStateException.class, () -> habitaciones.eliminarHabitacion(hotel, 102));
        reservas.eliminarReserva(r.getIdReserva());
        assertNull(reservaDAO.buscarPorId(r.getIdReserva()));
        assertFalse(reservaDAO.tieneReservasHabitacion(habitacion(102).getIdHabitacion()));
        habitaciones.eliminarHabitacion(hotel, 102);
        assertNull(habitacionDAO.obtenerPorHotelYNumero(hotel.getIdHotel(), 102));
        for (Habitacion h : habitacionDAO.obtenerPorHotel(hotel.getIdHotel())) habitacionDAO.eliminar(h.getIdHabitacion());
        hoteles.eliminarHotel(marca); assertNull(hotelDAO.obtenerPorNombres(marca));
        clientes.eliminarCliente(dniNuevo); assertNull(clienteDAO.buscarPorDni(dniNuevo));
    }

    @Test
    void capacidadImportesFechasSolapamientosYCancelacion() throws Exception {
        assertThrows(IllegalArgumentException.class, () -> reservas.crearReserva(dni, marca, 101, entrada, entrada.plusDays(2), 3));
        assertThrows(IllegalArgumentException.class, () -> reservaDAO.insertar(nuevaReserva(101, entrada, entrada.plusDays(2), 3, true)));
        assertThrows(IllegalArgumentException.class, () -> reservas.crearReserva(dni, marca, 101, entrada, entrada, 1));
        assertThrows(IllegalArgumentException.class, () -> reservas.crearReserva(dni, marca, 101, LocalDate.now().minusDays(1), entrada, 1));
        habitaciones.cambiarDisponibilidad(hotel, 101, false);
        assertThrows(IllegalStateException.class, () -> reservaDAO.insertar(nuevaReserva(101, entrada, entrada.plusDays(2), 1, true)));
        habitaciones.cambiarDisponibilidad(hotel, 101, true);
        Reserva primera = reservas.crearReserva(dni, marca, 101, entrada, entrada.plusDays(3), 2);
        assertImporte("300", reservaDAO.buscarPorId(primera.getIdReserva()).getImporteTotal());
        assertFalse(reservaDAO.estaLibre(habitacion(101).getIdHabitacion(), entrada, entrada.plusDays(1), null));
        assertTrue(reservaDAO.estaLibre(habitacion(101).getIdHabitacion(), entrada.plusDays(3), entrada.plusDays(5), null));
        Reserva consecutiva = reservas.crearReserva(dni, marca, 101, entrada.plusDays(3), entrada.plusDays(5), 1);
        assertThrows(ReservaSolapadaException.class, () -> reservas.crearReserva(dni, marca, 101, entrada.plusDays(1), entrada.plusDays(4), 1));
        assertEquals(2, reservaDAO.listarPorCliente(dni).size());
        assertThrows(ReservaSolapadaException.class, () -> reservas.editarReserva(consecutiva.getIdReserva(), entrada.plusDays(1), entrada.plusDays(4), 1));
        assertEquals(entrada.plusDays(3), reservaDAO.buscarPorId(consecutiva.getIdReserva()).getFechaEntrada());
        habitaciones.editarHabitacion(hotel, 101, 2, 150, true);
        Reserva cambios = reservaDAO.buscarPorId(consecutiva.getIdReserva());
        cambios.setFechaEntrada(entrada.plusDays(10)); cambios.setFechaSalida(entrada.plusDays(12));
        cambios.setImporteTotal(BigDecimal.ONE); cambios.setNumHuespedes(3);
        assertThrows(IllegalArgumentException.class, () -> reservaDAO.modificar(cambios));
        cambios.setNumHuespedes(1); reservaDAO.modificar(cambios);
        assertImporte("300", reservaDAO.buscarPorId(cambios.getIdReserva()).getImporteTotal());
        habitaciones.cambiarDisponibilidad(hotel, 101, false);
        assertThrows(IllegalStateException.class, () -> reservaDAO.modificar(cambios));
        habitaciones.cambiarDisponibilidad(hotel, 101, true);
        Reserva alta = nuevaReserva(103, entrada, entrada.plusDays(2), 1, true);
        reservaDAO.insertar(alta);
        assertImporte("400", reservaDAO.buscarPorId(alta.getIdReserva()).getImporteTotal());
        Reserva inactiva = nuevaReserva(101, entrada.plusDays(30), entrada.plusDays(33), 1, false);
        reservaDAO.insertar(inactiva);
        reservas.crearReserva(dni, marca, 101, entrada.plusDays(30), entrada.plusDays(33), 1);
        assertThrows(ReservaSolapadaException.class, () -> reservaDAO.actualizarEstado(inactiva.getIdReserva(), true));
        assertFalse(reservaDAO.buscarPorId(inactiva.getIdReserva()).isEstado());
        habitaciones.editarHabitacion(hotel, 101, 2, 999, true);
        reservas.cancelarReserva(primera.getIdReserva());
        Reserva cancelada = reservaDAO.buscarPorId(primera.getIdReserva());
        assertFalse(cancelada.isEstado()); assertImporte("300", cancelada.getImporteTotal());
        assertTrue(habitacion(101).isDisponible());
        assertTrue(reservaDAO.estaLibre(habitacion(101).getIdHabitacion(), entrada, entrada.plusDays(3), null));
    }

    @Test
    void callbacksYRollbackRealNoDejanFilasPersistidas() {
        int antes = habitacionDAO.obtenerPorHotel(hotel.getIdHotel()).size();
        Simple repetida = new Simple(101, 1, 50, "Simple", "90x200", true);
        assertThrows(RestriccionVioladaException.class, () -> habitacionDAO.insertar(repetida, hotel.getIdHotel()));
        assertEquals(antes, habitacionDAO.obtenerPorHotel(hotel.getIdHotel()).size());
        Simple incoherente = new Simple(104, 1, 50, "Suite", "90x200", true);
        RuntimeException error = assertThrows(RuntimeException.class, () -> habitacionDAO.insertar(incoherente, hotel.getIdHotel()));
        assertTrue(tieneCausa(error, ValidacionException.class));
        assertNull(habitacionDAO.obtenerPorHotelYNumero(hotel.getIdHotel(), 104));
        Simple invalida = new Simple(105, 1, 50, "Simple", null, true);
        assertThrows(PersistenciaException.class, () -> habitacionDAO.insertar(invalida, hotel.getIdHotel()));
        assertEquals(antes, habitacionDAO.obtenerPorHotel(hotel.getIdHotel()).size());
        assertNull(habitacionDAO.obtenerPorHotelYNumero(hotel.getIdHotel(), 105));
        Simple normalizada = new Simple(106, 1, 50, "simple", "90x200", true);
        habitacionDAO.insertar(normalizada, hotel.getIdHotel());
        assertEquals("Simple", habitacion(106).getCategoria());
        Habitacion cambio = habitacion(106); cambio.setCategoria("Doble");
        RuntimeException actualizacion = assertThrows(RuntimeException.class, () -> habitacionDAO.actualizar(cambio));
        assertTrue(tieneCausa(actualizacion, ValidacionException.class));
        assertEquals("Simple", habitacion(106).getCategoria());
        String dniRollback = nuevoDni();
        if(esJDBC()) {
            try(var conn=DatabaseConnection.getConnection()) {
                conn.setAutoCommit(false);
                try(var ps=conn.prepareStatement("INSERT INTO clientes (dni,nombre,apellido1,telefono,email) VALUES (?,?,?,?,?)")) {
                    ps.setString(1,dniRollback); ps.setString(2,marca); ps.setString(3,marca);
                    ps.setInt(4,900000001); ps.setString(5,marca+"-rollback@example.invalid");
                    assertEquals(1,ps.executeUpdate());
                } finally { conn.rollback(); }
            } catch(java.sql.SQLException e) { throw new IllegalStateException(e); }
        } else {
        // flush envía una inserción real al servidor antes de solicitar rollback.
        try (EntityManager em = JPAUtil.getEntityManager()) {
            EntityTransaction tx = em.getTransaction();
            try {
                tx.begin();
                em.persist(new Cliente(marca, marca, "", dniRollback, 900000001, marca + "-rollback@example.invalid"));
                em.flush(); assertNotNull(em.find(Cliente.class, dniRollback));
            } finally { if (tx.isActive()) tx.rollback(); }
        }
        }
        assertNull(clienteDAO.buscarPorDni(dniRollback));
    }

    private boolean esJDBC() { return "jdbc".equals(System.getProperty("roomservdev.persistence")); }

    private Habitacion habitacion(int numero) { return habitacionDAO.obtenerPorHotelYNumero(hotel.getIdHotel(), numero); }

    @Test
    void dosReservasSimultaneasSoloPermitenUnaConfirmacion() throws Exception {
        Reserva primera = nuevaReserva(101, entrada, entrada.plusDays(2), 1, true);
        Reserva segunda = nuevaReserva(101, entrada, entrada.plusDays(2), 1, true);
        CountDownLatch preparadas = new CountDownLatch(2);
        CountDownLatch inicio = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(2, tarea -> {
            Thread hilo = new Thread(tarea, "integracion-reserva");
            hilo.setDaemon(true);
            return hilo;
        });
        try {
            List<Future<Boolean>> resultados = new ArrayList<>();
            for (Reserva r : List.of(primera, segunda)) {
                resultados.add(pool.submit(() -> {
                    preparadas.countDown();
                    if (!inicio.await(5, TimeUnit.SECONDS)) throw new IllegalStateException("No comenzó la prueba concurrente.");
                    try {
                        // Cada llamada abre y cierra sus propios recursos y transacción.
                        reservaDAO.insertar(r);
                        return true;
                    } catch (ReservaSolapadaException esperado) {
                        return false;
                    }
                }));
            }
            assertTrue(preparadas.await(5, TimeUnit.SECONDS));
            inicio.countDown();
            int confirmadas = 0;
            for (Future<Boolean> resultado : resultados) if (resultado.get(30, TimeUnit.SECONDS)) confirmadas++;
            assertEquals(1, confirmadas);
            assertEquals(1, reservaDAO.listarPorCliente(dni).size());
        } finally {
            inicio.countDown();
            pool.shutdownNow();
            tareasTerminadas = pool.awaitTermination(10, TimeUnit.SECONDS);
            assertTrue(tareasTerminadas, "Trabajadores pendientes: no se limpia ni se cierra JPA mientras puedan escribir.");
        }
    }

    @Test
    void contratosGenericosBusquedasYEntidadesInexistentes() throws Exception {
        assertNull(clienteDAO.buscarPorId(null));
        assertNull(clienteDAO.buscarPorDni(" ")); assertNull(clienteDAO.buscarPorEmail(null));
        assertNull(reservaDAO.buscarPorId(null));
        assertTrue(habitacionDAO.obtenerPorTipo(hotel.getIdHotel(),99).isEmpty());
        assertTrue(clienteDAO.buscarPorApellidos("Nuevo apellido no presente").isEmpty());
        Cliente cliente=clienteDAO.buscarPorDni(dni);
        cliente.setApellido2(marca+" Segundo"); clienteDAO.actualizar(cliente);
        assertEquals(1,clienteDAO.buscarPorApellidos(marca+" Segundo").size());
        Hotel leido=hotelDAO.obtenerPorId(hotel.getIdHotel());
        hotelDAO.actualizar(leido); // Guardar sin cambios también es una actualización válida.
        Habitacion simple=habitacion(101); habitacionDAO.actualizar(simple);
        assertTrue(hotelDAO.obtenerPorCiudad(marca.substring(1)).isEmpty()); // Ciudad completa, no búsqueda parcial.
        String inexistente=nuevoDni();
        Cliente ausente=new Cliente(marca,marca,"",inexistente,900000001,marca+"-missing@example.invalid");
        assertThrows(EntidadNoEncontradaException.class,() -> clienteDAO.actualizar(ausente));
        assertThrows(EntidadNoEncontradaException.class,() -> clienteDAO.eliminar(inexistente));
        int idHotel=hotel.getIdHotel();
        for(Habitacion h:habitacionDAO.obtenerPorHotel(idHotel)) habitacionDAO.eliminar(h.getIdHabitacion());
        assertThrows(EntidadNoEncontradaException.class,() -> habitacionDAO.actualizar(simple));
        assertThrows(EntidadNoEncontradaException.class,() -> habitacionDAO.eliminar(simple.getIdHabitacion()));
        hotelDAO.eliminar(idHotel);
        assertThrows(EntidadNoEncontradaException.class,() -> hotelDAO.actualizar(leido));
        assertThrows(EntidadNoEncontradaException.class,() -> hotelDAO.eliminar(idHotel));
        Reserva r=new Reserva(entrada,entrada.plusDays(2),1,true,cliente,simple);
        assertThrows(EntidadNoEncontradaException.class,() -> reservaDAO.guardar(r));
    }

    @Test
    void datosPersistidosSonIntercambiablesEntreJDBCYJPA() throws Exception {
        DAOFactory otra = DAOFactory.getDAOFactory(esJDBC() ? DAOFactory.JPA : DAOFactory.MYSQL);
        assertEquals(marca,otra.getClienteDAO().buscarPorId(dni).getNombre());
        Hotel compartido=otra.getHotelDAO().obtenerPorId(hotel.getIdHotel());
        compartido.setDireccion("Actualizado desde la otra implementación");
        otra.getHotelDAO().actualizar(compartido);
        assertEquals(compartido.getDireccion(),hotelDAO.obtenerPorId(hotel.getIdHotel()).getDireccion());
        Cliente cliente=otra.getClienteDAO().buscarPorDni(dni);
        cliente.setApellido2("Compartido"); otra.getClienteDAO().actualizar(cliente);
        assertEquals("Compartido",clienteDAO.buscarPorDni(dni).getApellido2());
        Habitacion doble=otra.getHabitacionDAO().obtenerPorHotelYNumero(hotel.getIdHotel(),102);
        doble.setPrecioNoche(new BigDecimal("130.15")); otra.getHabitacionDAO().actualizar(doble);
        assertInstanceOf(Doble.class,habitacion(102));
        assertInstanceOf(Simple.class,otra.getHabitacionDAO().obtenerPorHotelYNumero(hotel.getIdHotel(),101));
        assertInstanceOf(Suite.class,otra.getHabitacionDAO().obtenerPorHotelYNumero(hotel.getIdHotel(),103));
        Reserva alta=nuevaReserva(102,entrada,entrada.plusDays(2),2,true);
        reservaDAO.guardar(alta);
        Reserva leida=otra.getReservaDAO().buscarPorId(alta.getIdReserva());
        assertImporte("300.30",leida.getImporteTotal());
        assertEquals(marca,leida.getCliente().getNombre());
        assertEquals(marca,leida.getHabitacion().getHotel().getNombre());
        leida.setFechaSalida(entrada.plusDays(3)); otra.getReservaDAO().actualizar(leida);
        assertImporte("450.45",reservaDAO.buscarPorId(alta.getIdReserva()).getImporteTotal());
        otra.getReservaDAO().cancelar(alta.getIdReserva());
        assertFalse(reservaDAO.buscarPorId(alta.getIdReserva()).isEstado());
        reservaDAO.eliminar(alta.getIdReserva());
        assertNull(otra.getReservaDAO().buscarPorId(alta.getIdReserva()));
    }

    @Test
    void altasCruzadasJDBCJPASoloConfirmanUna() throws Exception {
        ReservaDAO jdbc=DAOFactory.getDAOFactory(DAOFactory.MYSQL).getReservaDAO();
        ReservaDAO jpa=DAOFactory.getDAOFactory(DAOFactory.JPA).getReservaDAO();
        // Repetir con periodos distintos cubre ambos posibles ganadores sin tocar las demostraciones.
        for(int i=0;i<6;i++) {
            LocalDate desde=entrada.plusDays(i*5L);
            Reserva a=nuevaReserva(101,desde,desde.plusDays(2),1,true);
            Reserva b=nuevaReserva(101,desde,desde.plusDays(2),1,true);
            assertEquals(1,competir(() -> jdbc.insertar(a),() -> jpa.insertar(b)));
        }
        assertEquals(6,reservaDAO.listarPorCliente(dni).size());
    }

    @Test
    void modificacionesCruzadasNoPermitenSolapamiento() throws Exception {
        ReservaDAO jdbc=DAOFactory.getDAOFactory(DAOFactory.MYSQL).getReservaDAO();
        ReservaDAO jpa=DAOFactory.getDAOFactory(DAOFactory.JPA).getReservaDAO();
        for(int i=0;i<6;i++) {
            LocalDate desde=entrada.plusDays(i*20L);
            Reserva a=nuevaReserva(101,desde,desde.plusDays(2),1,true);
            Reserva b=nuevaReserva(101,desde.plusDays(3),desde.plusDays(5),1,true);
            jdbc.insertar(a); jpa.insertar(b);
            a.setFechaEntrada(desde.plusDays(7)); a.setFechaSalida(desde.plusDays(9));
            b.setFechaEntrada(desde.plusDays(7)); b.setFechaSalida(desde.plusDays(9));
            assertEquals(1,competir(() -> jdbc.modificar(a),() -> jpa.modificar(b)));
        }
    }

    @Test
    void reactivacionesCruzadasNoPermitenSolapamiento() throws Exception {
        ReservaDAO jdbc=DAOFactory.getDAOFactory(DAOFactory.MYSQL).getReservaDAO();
        ReservaDAO jpa=DAOFactory.getDAOFactory(DAOFactory.JPA).getReservaDAO();
        for(int i=0;i<6;i++) {
            LocalDate desde=entrada.plusDays(i*5L);
            Reserva a=nuevaReserva(101,desde,desde.plusDays(2),1,false);
            Reserva b=nuevaReserva(101,desde,desde.plusDays(2),1,false);
            jdbc.insertar(a); jpa.insertar(b);
            assertEquals(1,competir(() -> jdbc.actualizarEstado(a.getIdReserva(),true),
                    () -> jpa.actualizarEstado(b.getIdReserva(),true)));
        }
    }

    @Test
    void jpaVeUnaReservaConfirmadaPorJDBCMientrasEsperabaElBloqueo() throws Exception {
        Reserva original=nuevaReserva(101,entrada,entrada.plusDays(2),1,true);
        reservaDAO.insertar(original);
        original.setFechaEntrada(entrada.plusDays(10)); original.setFechaSalida(entrada.plusDays(12));
        comprobarLecturaTrasBloqueo(original,false);
    }

    @Test
    void jpaVeUnaCancelacionConfirmadaPorJDBCMientrasEsperabaElBloqueo() throws Exception {
        Reserva original=nuevaReserva(101,entrada,entrada.plusDays(2),1,true);
        reservaDAO.insertar(original);
        comprobarLecturaTrasBloqueo(original,true);
    }

    private void comprobarLecturaTrasBloqueo(Reserva original, boolean cancelar) throws Exception {
        ReservaDAO jpa=DAOFactory.getDAOFactory(DAOFactory.JPA).getReservaDAO();
        // Inicializar Hibernate antes de abrir el bloqueo de la prueba.
        assertNotNull(jpa.buscarPorId(original.getIdReserva()));
        ExecutorService pool=Executors.newSingleThreadExecutor(tarea -> {
            Thread hilo=new Thread(tarea,"integracion-espera-bloqueo"); hilo.setDaemon(true); return hilo;
        });
        try(var conn=DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                long conexion;
                try(var ps=conn.prepareStatement("SELECT CONNECTION_ID()"); var rs=ps.executeQuery()) {
                    assertTrue(rs.next()); conexion=rs.getLong(1);
                }
                try(var ps=conn.prepareStatement("SELECT id_habitacion FROM habitaciones WHERE id_habitacion=? FOR UPDATE")) {
                    ps.setInt(1,original.getHabitacion().getIdHabitacion());
                    try(var rs=ps.executeQuery()) { assertTrue(rs.next()); }
                }
                if(cancelar) {
                    try(var ps=conn.prepareStatement("UPDATE reservas SET estado=0 WHERE id_reserva=?")) {
                        ps.setInt(1,original.getIdReserva()); assertEquals(1,ps.executeUpdate());
                    }
                } else {
                    try(var ps=conn.prepareStatement("INSERT INTO reservas (fecha_entrada,fecha_salida,num_huespedes,importe_total,estado,dni_cliente,id_habitacion) VALUES (?,?,?,?,?,?,?)")) {
                        ps.setDate(1,java.sql.Date.valueOf(original.getFechaEntrada()));
                        ps.setDate(2,java.sql.Date.valueOf(original.getFechaSalida()));
                        ps.setInt(3,1); ps.setBigDecimal(4,new BigDecimal("200")); ps.setBoolean(5,true);
                        ps.setString(6,dni); ps.setInt(7,original.getHabitacion().getIdHabitacion()); assertEquals(1,ps.executeUpdate());
                    }
                }
                Future<Throwable> resultado=pool.submit(() -> {
                    try { jpa.modificar(original); return null; }
                    catch(Exception error) { return error; }
                });
                // Comprobar una espera real evita depender de una pausa arbitraria o del ganador habitual.
                esperarBloqueo(conexion);
                conn.commit();
                Throwable error=resultado.get(30,TimeUnit.SECONDS);
                if(cancelar) {
                    assertInstanceOf(IllegalStateException.class,error);
                    assertFalse(jpa.buscarPorId(original.getIdReserva()).isEstado());
                } else {
                    assertInstanceOf(ReservaSolapadaException.class,error);
                    assertEquals(entrada,jpa.buscarPorId(original.getIdReserva()).getFechaEntrada());
                }
            } finally { conn.rollback(); }
        } finally {
            pool.shutdownNow(); tareasTerminadas=pool.awaitTermination(10,TimeUnit.SECONDS);
            assertTrue(tareasTerminadas,"Trabajador pendiente: no se limpian datos mientras pueda escribir.");
        }
    }

    private void esperarBloqueo(long conexion) throws Exception {
        long limite=System.nanoTime()+TimeUnit.SECONDS.toNanos(10);
        try(var conn=DatabaseConnection.getConnection(); var ps=conn.prepareStatement(
                "SELECT COUNT(*) FROM performance_schema.data_lock_waits w JOIN performance_schema.threads t "
                + "ON t.THREAD_ID=w.BLOCKING_THREAD_ID WHERE t.PROCESSLIST_ID=?")) {
            ps.setLong(1,conexion);
            while(System.nanoTime()<limite) {
                try(var rs=ps.executeQuery()) { if(rs.next() && rs.getInt(1)>0) return; }
                Thread.sleep(20);
            }
        }
        fail("JPA no llegó a esperar el bloqueo de la habitación.");
    }

    @FunctionalInterface
    private interface OperacionReserva { void ejecutar() throws Exception; }

    private int competir(OperacionReserva primera, OperacionReserva segunda) throws Exception {
        CountDownLatch preparadas=new CountDownLatch(2), inicio=new CountDownLatch(1);
        ExecutorService pool=Executors.newFixedThreadPool(2,tarea -> {
            Thread hilo=new Thread(tarea,"integracion-cruzada"); hilo.setDaemon(true); return hilo;
        });
        try {
            List<Future<Boolean>> resultados=new ArrayList<>();
            for(OperacionReserva operacion:List.of(primera,segunda)) resultados.add(pool.submit(() -> {
                preparadas.countDown();
                if(!inicio.await(5,TimeUnit.SECONDS)) throw new IllegalStateException("No comenzó la prueba cruzada.");
                try { operacion.ejecutar(); return true; }
                catch(ReservaSolapadaException esperado) { return false; }
            }));
            assertTrue(preparadas.await(5,TimeUnit.SECONDS)); inicio.countDown();
            int confirmadas=0;
            for(Future<Boolean> resultado:resultados) if(resultado.get(30,TimeUnit.SECONDS)) confirmadas++;
            return confirmadas;
        } finally {
            inicio.countDown(); pool.shutdownNow();
            tareasTerminadas=pool.awaitTermination(10,TimeUnit.SECONDS);
            assertTrue(tareasTerminadas,"Trabajadores pendientes: no se limpian datos mientras puedan escribir.");
        }
    }

    private Reserva nuevaReserva(int numero, LocalDate desde, LocalDate hasta, int huespedes, boolean activa) {
        return new Reserva(desde, hasta, huespedes, activa, clienteDAO.buscarPorDni(dni), habitacion(numero));
    }

    private String nuevoDni() {
        String candidato;
        do { candidato = ThreadLocalRandom.current().nextInt(10_000_000, 100_000_000) + "Z"; }
        while (dnisPropios.contains(candidato) || clienteDAO.buscarPorDni(candidato) != null);
        dnisPropios.add(candidato);
        return candidato;
    }

    private static void assertImporte(String esperado, BigDecimal actual) { assertEquals(0, new BigDecimal(esperado).compareTo(actual), "Esperado " + esperado + ", obtenido " + actual); }

    private static boolean tieneCausa(Throwable error, Class<? extends Throwable> tipo) {
        for (Throwable causa = error; causa != null; causa = causa.getCause()) {
            if (tipo.isInstance(causa)) return true;
            if (causa.getCause() == causa) break;
        }
        return false;
    }

    @AfterEach
    void limpiarSoloDatosPropiosYCerrarJPA() {
        if (!tareasTerminadas) return;
        try {
            if (!destinoVerificado) return; // Un fallo de protección no activa limpieza alguna.
            comprobarBaseReal();
            if (marca != null) {
                Hotel propio = hotelDAO.obtenerPorNombres(marca);
                if (propio != null) {
                    List<Integer> ids = reservaDAO.listarTodos().stream()
                            .filter(r -> r.getHabitacion().getHotel().getIdHotel()==propio.getIdHotel())
                            .map(Reserva::getIdReserva).toList();
                    for (int id : ids) reservaDAO.eliminar(id);
                    for (Habitacion h : habitacionDAO.obtenerPorHotel(propio.getIdHotel())) habitacionDAO.eliminar(h.getIdHabitacion());
                    hotelDAO.eliminar(propio.getIdHotel());
                }
                for (String propioDni : dnisPropios) {
                    Cliente c = clienteDAO.buscarPorDni(propioDni);
                    if (c != null && c.getNombre().startsWith(marca)) clienteDAO.eliminar(propioDni);
                }
            }
        } finally { JPAUtil.close(); }
    }
}
