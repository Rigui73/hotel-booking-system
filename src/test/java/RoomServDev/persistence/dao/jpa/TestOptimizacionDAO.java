package RoomServDev.persistence.dao.jpa;

import RoomServDev.persistence.dao.*;

import RoomServDev.controller.ControladorHabitaciones;
import RoomServDev.controller.ControladorHoteles;
import RoomServDev.model.*;
import RoomServDev.util.JPAUtil;
import jakarta.persistence.*;
import org.junit.jupiter.api.Test;

import java.lang.reflect.*;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/** Comprueba delegación, parámetros y errores secundarios sin inicializar Hibernate. */
class TestOptimizacionDAO {
    @SuppressWarnings("unchecked")
    private static <T> T doble(Class<T> tipo, InvocationHandler handler) {
        return (T) Proxy.newProxyInstance(tipo.getClassLoader(), new Class<?>[]{tipo}, handler);
    }

    @Test
    void rollbackYCierreNoOcultanLaExcepcionPrincipal() {
        RuntimeException principal = new IllegalArgumentException("principal");
        RuntimeException rollback = new IllegalStateException("rollback");
        RuntimeException cierre = new IllegalStateException("cierre");
        EntityTransaction tx = doble(EntityTransaction.class, (p, m, a) -> {
            if (m.getName().equals("isActive")) return true;
            if (m.getName().equals("rollback")) throw rollback;
            return null;
        });
        EntityManager em = doble(EntityManager.class, (p, m, a) -> {
            if (m.getName().equals("close")) throw cierre;
            return null;
        });
        GenericDAOImpl.rollback(tx, principal);
        GenericDAOImpl.cerrar(em, principal);
        assertArrayEquals(new Throwable[]{rollback, cierre}, principal.getSuppressed());
        assertSame(principal, GenericDAOImpl.traducirExcepcion(Hotel.class, principal));
        RuntimeException origen = new PersistenceException("proveedor");
        assertSame(origen, GenericDAOImpl.traducirExcepcion(Hotel.class, origen).getCause());
    }

    @Test
    void controladoresDeleganFiltrosSinCargarListasCompletas() {
        List<String> llamadas = new ArrayList<>();
        HotelDAO hoteles = doble(HotelDAO.class, (p, m, a) -> {
            llamadas.add(m.getName());
            if (m.getName().equals("obtenerTodosHoteles")) fail("No cargar todos los hoteles");
            return List.of();
        });
        HabitacionDAO habitaciones = doble(HabitacionDAO.class, (p, m, a) -> {
            llamadas.add(m.getName());
            if (m.getName().equals("obtenerPorHotel")) fail("No cargar todas las habitaciones");
            return m.getName().equals("obtenerPorHotelYNumero") ? null : List.of();
        });
        ControladorHoteles ctrlHoteles = new ControladorHoteles(hoteles, habitaciones);
        ctrlHoteles.listarHotelesPorCiudad("Madrid");
        ctrlHoteles.listarHotelesConDisponibilidad();
        Hotel hotel = new Hotel();
        hotel.setIdHotel(1);
        ControladorHabitaciones ctrlHabitaciones = new ControladorHabitaciones(habitaciones, null);
        ctrlHabitaciones.listarHabitacionesPorTipo(hotel, 1);
        ctrlHabitaciones.listarHabitacionesDisponibles(hotel);
        ctrlHabitaciones.buscarHabitacion(hotel, 101);
        assertEquals(List.of("obtenerPorCiudad", "obtenerConDisponibilidad", "obtenerPorTipo",
                "obtenerDisponibles", "obtenerPorHotelYNumero"), llamadas);
    }

    @Test
    void filtrosUsanParametrosYUnaConsultaPorOperacion() throws Exception {
        List<String> consultas = new ArrayList<>();
        Map<String, Object> parametros = new HashMap<>();
        int[] cierres = {0};
        TypedQuery<?> query = doble(TypedQuery.class, (p, m, a) -> {
            if (m.getName().equals("setParameter")) { parametros.put((String) a[0], a[1]); return p; }
            if (m.getName().equals("getResultList")) return List.of();
            return null;
        });
        EntityManager em = doble(EntityManager.class, (p, m, a) -> {
            if (m.getName().equals("createQuery")) { consultas.add((String) a[0]); return query; }
            if (m.getName().equals("close")) cierres[0]++;
            return null;
        });
        EntityManagerFactory factory = doble(EntityManagerFactory.class, (p, m, a) -> {
            if (m.getName().equals("isOpen")) return true;
            if (m.getName().equals("createEntityManager")) return em;
            return null;
        });
        Field campo = JPAUtil.class.getDeclaredField("emf");
        campo.setAccessible(true);
        Object anterior = campo.get(null);
        try {
            campo.set(null, factory);
            new HotelDAOImpl().obtenerPorCiudad(" Madrid ");
            assertEquals("madrid", parametros.get("ciudad"));
            new HotelDAOImpl().obtenerConDisponibilidad();
            new HabitacionDAOImpl().obtenerPorTipo(7, 2);
            assertEquals(Doble.class, parametros.get("tipo"));
            new HabitacionDAOImpl().obtenerDisponibles(7);
            new HabitacionDAOImpl().obtenerPorHotelYNumero(7, 101);
            assertEquals(7, parametros.get("hotel"));
            assertEquals(101, parametros.get("numero"));
            assertEquals(5, consultas.size());
            assertTrue(consultas.get(1).contains("EXISTS"));
            assertTrue(consultas.get(2).contains("TYPE(h) = :tipo"));
            assertTrue(consultas.get(3).contains("h.disponible = true"));
            assertTrue(consultas.get(4).contains("JOIN FETCH h.hotel"));
            assertEquals(5, cierres[0]);
        } finally {
            campo.set(null, anterior);
        }
    }

    @Test
    void reservaDerivaDatosActualesDeSusRelaciones() {
        Reserva reserva = new Reserva();
        assertNull(reserva.getNombreHotel());
        assertNull(reserva.getDniCliente());
        assertEquals(0, reserva.getNumHabitacion());
        Hotel hotel = new Hotel();
        hotel.setNombre("actual");
        Simple habitacion = new Simple(101, 1, 50, "Simple", "90x200", true);
        habitacion.setHotel(hotel);
        reserva.setHabitacion(habitacion);
        Cliente cliente = new Cliente("Ana", "Prueba", "", "12345678A", 600000001, "a@example.invalid");
        reserva.setCliente(cliente);
        hotel.setNombre("actualizado");
        habitacion.setNumHabitacion(102);
        cliente.setDni("87654321B");
        assertEquals("actualizado", reserva.getNombreHotel());
        assertEquals(102, reserva.getNumHabitacion());
        assertEquals("87654321B", reserva.getDniCliente());
    }
}
