package RoomServDev;

import RoomServDev.model.*;
import RoomServDev.persistence.dao.jpa.*;
import RoomServDev.util.CalculadoraImporteReserva;
import RoomServDev.util.JPAUtil;
import RoomServDev.view.VistaHabitaciones;
import jakarta.persistence.*;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/** Dobles JPA en memoria: no se inicializa Hibernate ni se abre ninguna conexión. */
class TestIntegridadSinBD {
    private EntityManagerFactory anterior;
    private boolean instalada;
    private boolean commit, rollback, activa, persistida, eliminada;
    private boolean entidadesAusentes;
    private long asociaciones;
    private final Hotel hotel = new Hotel();
    private final Simple habitacion = new Simple(101, 2, 100, "Simple", "90x200", true);
    private final Cliente cliente = new Cliente("Ana", "Prueba", "", "12345678A", 600000001, "a@example.invalid");
    private Reserva actual;

    private Reserva reserva(int huespedes) {
        hotel.setIdHotel(1);
        hotel.setNombre("Prueba");
        habitacion.setHotel(hotel);
        habitacion.setIdHabitacion(1);
        LocalDate entrada = LocalDate.of(2030, 1, 1);
        return new Reserva(entrada, entrada.plusDays(2), huespedes, true, cliente, habitacion);
    }

    @SuppressWarnings("unchecked")
    private static <T> T doble(Class<T> tipo, InvocationHandler handler) {
        return (T) Proxy.newProxyInstance(tipo.getClassLoader(), new Class<?>[]{tipo}, handler);
    }

    private void instalarJPA() throws Exception {
        EntityTransaction tx = doble(EntityTransaction.class, (p, m, a) -> {
            switch (m.getName()) {
                case "begin" -> activa = true;
                case "commit" -> { commit = true; activa = false; }
                case "rollback" -> { rollback = true; activa = false; }
                case "isActive" -> { return activa; }
            }
            return null;
        });
        TypedQuery<?> query = doble(TypedQuery.class, (p, m, a) -> switch (m.getName()) {
            case "setParameter", "setMaxResults" -> p;
            case "getSingleResult" -> asociaciones;
            case "getResultList" -> List.of();
            default -> null;
        });
        EntityManager em = doble(EntityManager.class, (p, m, a) -> {
            return switch (m.getName()) {
                case "getTransaction" -> tx;
                case "createQuery" -> query;
                case "find" -> entidadesAusentes ? null : a[0] == Habitacion.class ? habitacion
                        : a[0] == Cliente.class ? cliente : a[0] == Hotel.class ? hotel : actual;
                case "persist" -> { persistida = true; yield null; }
                case "remove" -> { eliminada = true; yield null; }
                default -> null;
            };
        });
        EntityManagerFactory factory = doble(EntityManagerFactory.class, (p, m, a) -> switch (m.getName()) {
            case "isOpen" -> true;
            case "createEntityManager" -> em;
            default -> null;
        });
        Field campo = JPAUtil.class.getDeclaredField("emf");
        campo.setAccessible(true);
        anterior = (EntityManagerFactory) campo.get(null);
        campo.set(null, factory);
        instalada = true;
    }

    @AfterEach
    void restaurarJPA() throws Exception {
        if (instalada) {
            Field campo = JPAUtil.class.getDeclaredField("emf");
            campo.setAccessible(true);
            campo.set(null, anterior);
        }
    }

    @Test
    void altaRecalculaImporteEImpideExcesoDeCapacidad() throws Exception {
        Reserva r = reserva(2);
        habitacion.setPrecioNoche(new BigDecimal("125.00"));
        instalarJPA();
        new ReservaDAOImpl().insertar(r);
        assertEquals(0, new BigDecimal("250.00").compareTo(r.getImporteTotal()));
        assertTrue(commit && persistida);
        commit = persistida = false;
        assertThrows(IllegalArgumentException.class, () -> new ReservaDAOImpl().insertar(reserva(3)));
        assertTrue(rollback);
        assertFalse(commit || persistida);
    }

    @Test
    void modificacionUsaPrecioYCapacidadActuales() throws Exception {
        actual = reserva(1);
        actual.setIdReserva(10);
        Reserva cambios = reserva(2);
        cambios.setIdReserva(10);
        habitacion.setPrecioNoche(new BigDecimal("150.00"));
        instalarJPA();
        new ReservaDAOImpl().modificar(cambios);
        assertEquals(0, new BigDecimal("300.00").compareTo(actual.getImporteTotal()));
        habitacion.setCapacidad(1);
        assertThrows(IllegalArgumentException.class, () -> new ReservaDAOImpl().modificar(cambios));
        assertTrue(rollback);
    }

    @Test
    void habitacionFueraDeServicioRechazaAlta() throws Exception {
        Reserva r = reserva(1);
        habitacion.setDisponible(false);
        instalarJPA();
        assertThrows(IllegalStateException.class, () -> new ReservaDAOImpl().insertar(r));
        assertTrue(rollback);
        assertFalse(persistida);
    }

    @Test
    void borradosRechazanAsociacionesSinEliminar() throws Exception {
        reserva(1);
        asociaciones = 1;
        instalarJPA();
        assertTrue(new ReservaDAOImpl().tieneReservasHabitacion(1));
        assertThrows(RestriccionVioladaException.class, () -> new HabitacionDAOImpl().eliminar(1));
        assertThrows(RestriccionVioladaException.class, () -> new HotelDAOImpl().eliminar(1));
        assertTrue(rollback);
        assertFalse(eliminada || commit);
        OneToMany relacion = Hotel.class.getDeclaredField("habitaciones").getAnnotation(OneToMany.class);
        assertFalse(Arrays.asList(relacion.cascade()).contains(CascadeType.REMOVE));
        assertFalse(Arrays.asList(relacion.cascade()).contains(CascadeType.ALL));
    }

    @Test
    void borradoInexistenteNoConfirmaExito() throws Exception {
        entidadesAusentes = true;
        instalarJPA();
        assertThrows(EntidadNoEncontradaException.class, () -> new HabitacionDAOImpl().eliminar(999));
        assertThrows(EntidadNoEncontradaException.class, () -> new HotelDAOImpl().eliminar(999));
        assertTrue(rollback);
        assertFalse(commit || eliminada);
    }

    @Test
    void cancelarNoRecalculaImporte() throws Exception {
        actual = reserva(1);
        actual.setIdReserva(10);
        BigDecimal importeAnterior = actual.getImporteTotal();
        habitacion.setPrecioNoche(new BigDecimal("999.00"));
        instalarJPA();
        new ReservaDAOImpl().cancelar(10);
        assertFalse(actual.isEstado());
        assertEquals(importeAnterior, actual.getImporteTotal());
        assertTrue(commit);
    }

    @Test
    void categoriasSeNormalizanYRechazanIncoherencias() throws Exception {
        Method validar = Habitacion.class.getDeclaredMethod("validarCategoria");
        validar.setAccessible(true);
        habitacion.setCategoria(" sImPlE ");
        validar.invoke(habitacion);
        assertEquals("Simple", habitacion.getCategoria());
        habitacion.setCategoria("Suite");
        InvocationTargetException error = assertThrows(InvocationTargetException.class,
                () -> validar.invoke(habitacion));
        assertInstanceOf(ValidacionException.class, error.getCause());
    }

    @Test
    void booleanosReintentanYFormulaConservaSuplemento() {
        VistaHabitaciones vista = new VistaHabitaciones(new Scanner("incorrecto\nSÍ\nNo\ntrue\nfalse\n"));
        assertTrue(vista.pedirDisponibilidad());
        assertFalse(vista.pedirEstadoOperativo());
        assertTrue(vista.pedirBalcon());
        assertFalse(vista.pedirBalcon());
        Doble doble = new Doble(102, 3, 100, "Doble", "Matrimonio", true, 25, false);
        LocalDate entrada = LocalDate.of(2030, 1, 1);
        assertEquals(0, new BigDecimal("250.00").compareTo(
                CalculadoraImporteReserva.calcular(doble, entrada, entrada.plusDays(2))));
    }
}
