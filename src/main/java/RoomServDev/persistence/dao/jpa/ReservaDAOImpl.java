package RoomServDev.persistence.dao.jpa;

import RoomServDev.persistence.dao.*;

import RoomServDev.model.Cliente;
import RoomServDev.model.EntidadNoEncontradaException;
import RoomServDev.model.Habitacion;
import RoomServDev.model.Reserva;
import RoomServDev.model.ReservaSolapadaException;
import RoomServDev.util.CalculadoraImporteReserva;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.LockModeType;
import org.hibernate.Hibernate;

import java.time.LocalDate;
import java.util.List;

/**
 * Implementación JPA del DAO de reservas.
 *
 * Las consultas delicadas están en JPQL (solapamiento, por cliente y activas por hotel).
 * El alta, la modificación y el cambio de estado abren su propio EntityManager con
 * JPAUtil, bloquean la habitación y hacen commit o rollback: o se guarda todo, o nada.
 */
public class ReservaDAOImpl implements ReservaDAO {

    @Override
    public boolean tieneReservasHabitacion(int idHabitacion) {
        return GenericDAOImpl.consultar(Reserva.class, em ->
            em.createQuery("SELECT COUNT(r) FROM Reserva r "
                            + "WHERE r.habitacion.idHabitacion = :idHabitacion", Long.class)
                    .setParameter("idHabitacion", idHabitacion)
                    .getSingleResult() > 0);
    }

    private static final String JPQL_CON_RELACIONES =
            "SELECT r FROM Reserva r "
                    + "JOIN FETCH r.cliente "
                    + "JOIN FETCH r.habitacion h "
                    + "JOIN FETCH h.hotel ";

    private static final String JPQL_TODAS = JPQL_CON_RELACIONES + "ORDER BY r.fechaEntrada DESC";

    private static final String JPQL_POR_ID = JPQL_CON_RELACIONES + "WHERE r.idReserva = :id";

    private static final String JPQL_POR_CLIENTE = JPQL_CON_RELACIONES
            + "WHERE UPPER(r.cliente.dni) = :dni ORDER BY r.fechaEntrada DESC";

    private static final String JPQL_ACTIVAS_POR_HOTEL = JPQL_CON_RELACIONES
            + "WHERE r.estado = true AND h.hotel.idHotel = :idHotel ORDER BY r.fechaEntrada";

    /*
     * Solo cuentan las reservas activas, y el día
     * de salida de una puede ser el día de entrada de la siguiente.
     */
    private static final String JPQL_SOLAPADAS =
            "SELECT r FROM Reserva r "
                    + "WHERE r.estado = true "
                    + "AND r.habitacion.idHabitacion = :idHabitacion "
                    + "AND r.fechaEntrada < :salida "
                    + "AND r.fechaSalida > :entrada ";

    @Override
    public void guardar(Reserva entidad) {
        try {
            insertar(entidad);
        } catch (ReservaSolapadaException e) {
            throw new IllegalStateException(e.getMessage(), e);
        }
    }

    @Override
    public Reserva actualizar(Reserva entidad) {
        try {
            modificar(entidad);
        } catch (ReservaSolapadaException e) {
            throw new IllegalStateException(e.getMessage(), e);
        }
        return entidad;
    }

    @Override
    public void eliminar(Integer id) {
        GenericDAOImpl.ejecutarEnTransaccion(Reserva.class, em -> {
            Reserva reserva = em.find(Reserva.class, id);
            if (reserva == null) {
                throw new EntidadNoEncontradaException(
                        "No existe Reserva con identificador " + id + ".");
            }
            em.remove(reserva);
            return null;
        });
    }

    @Override
    public Reserva buscarPorId(Integer id) {
        if (id == null) {
            return null;
        }
        return GenericDAOImpl.consultar(Reserva.class, em -> {
            List<Reserva> lista = em.createQuery(JPQL_POR_ID, Reserva.class)
                    .setParameter("id", id)
                    .getResultList();
            return lista.isEmpty() ? null : lista.get(0);
        });
    }

    @Override
    public List<Reserva> listarTodos() {
        return GenericDAOImpl.consultar(Reserva.class,
                em -> em.createQuery(JPQL_TODAS, Reserva.class).getResultList());
    }

    @Override
    public boolean estaLibre(int idHabitacion, LocalDate entrada, LocalDate salida, Integer idReservaIgnorar) {
        if (entrada == null || salida == null || !salida.isAfter(entrada)) {
            throw new IllegalArgumentException("La salida debe ser posterior a la entrada.");
        }
        return GenericDAOImpl.consultar(Reserva.class,
                em -> buscarSolapadas(em, idHabitacion, entrada, salida, idReservaIgnorar).isEmpty());
    }

    @Override
    public List<Reserva> listarPorCliente(String dniCliente) {
        if (dniCliente == null || dniCliente.isBlank()) {
            return List.of();
        }
        return GenericDAOImpl.consultar(Reserva.class, em -> em.createQuery(JPQL_POR_CLIENTE, Reserva.class)
                    .setParameter("dni", dniCliente.trim().toUpperCase())
                    .getResultList());
    }

    @Override
    public List<Reserva> listarActivasPorHotel(int idHotel) {
        return GenericDAOImpl.consultar(Reserva.class, em -> em.createQuery(JPQL_ACTIVAS_POR_HOTEL, Reserva.class)
                    .setParameter("idHotel", idHotel)
                    .getResultList());
    }

    @Override
    public void insertar(Reserva reserva) throws ReservaSolapadaException {
        validar(reserva);
        EntityManager em = GenericDAOImpl.abrir(Reserva.class);
        EntityTransaction tx = null;
        Throwable fallo = null;
        try {
            tx = em.getTransaction();
            tx.begin();
            // El bloqueo de la habitación evita que dos altas simultáneas reserven las mismas fechas
            Habitacion habitacion = cargarHabitacion(em, reserva);
            Cliente cliente = cargarCliente(em, reserva);
            validarCapacidad(habitacion, reserva.getNumHuespedes());
            // También al guardar una reserva inactiva: no puede pisar una activa que ya ocupe esas fechas
            comprobarSolapamiento(em, habitacion.getIdHabitacion(),
                    reserva.getFechaEntrada(), reserva.getFechaSalida(), null);
            reserva.setCliente(cliente);
            reserva.setHabitacion(habitacion);
            reserva.setImporteTotal(CalculadoraImporteReserva.calcular(habitacion,
                    reserva.getFechaEntrada(), reserva.getFechaSalida()));
            em.persist(reserva);
            tx.commit();
        } catch (ReservaSolapadaException e) {
            fallo = e;
            GenericDAOImpl.rollback(tx, e);
            throw e;
        } catch (RuntimeException | Error e) {
            fallo = e;
            GenericDAOImpl.rollback(tx, e);
            if (e instanceof RuntimeException runtime)
                throw GenericDAOImpl.traducirExcepcion(Reserva.class, runtime);
            throw e;
        } finally {
            GenericDAOImpl.cerrar(em, fallo);
        }
    }

    @Override
    public void modificar(Reserva reserva) throws ReservaSolapadaException {
        validar(reserva);
        if (reserva.getIdReserva() <= 0) {
            throw new IllegalArgumentException("No se ha indicado la reserva a modificar.");
        }
        EntityManager em = GenericDAOImpl.abrir(Reserva.class);
        EntityTransaction tx = null;
        Throwable fallo = null;
        try {
            tx = em.getTransaction();
            tx.begin();
            Reserva actual = em.find(Reserva.class, reserva.getIdReserva());
            if (actual == null) {
                throw new EntidadNoEncontradaException("No existe la reserva " + reserva.getIdReserva() + ".");
            }
            int idHabitacion = actual.getHabitacion().getIdHabitacion();
            Habitacion habitacion = bloquearHabitacion(em, idHabitacion, reserva.getIdReserva());
            em.refresh(actual, LockModeType.PESSIMISTIC_WRITE);
            if (actual.getHabitacion().getIdHabitacion() != idHabitacion) {
                throw new IllegalStateException(
                        "La habitación asociada a la reserva cambió durante la operación.");
            }
            if (!actual.isEstado()) {
                throw new IllegalStateException("La reserva " + reserva.getIdReserva() + " está cancelada.");
            }
            if (!habitacion.isDisponible()) {
                throw new IllegalStateException("La habitación asociada a la reserva " + reserva.getIdReserva()
                        + " está fuera de servicio.");
            }
            comprobarSolapamiento(em, habitacion.getIdHabitacion(),
                    reserva.getFechaEntrada(), reserva.getFechaSalida(), actual.getIdReserva());
            validarCapacidad(habitacion, reserva.getNumHuespedes());
            actual.setFechaEntrada(reserva.getFechaEntrada());
            actual.setFechaSalida(reserva.getFechaSalida());
            actual.setNumHuespedes(reserva.getNumHuespedes());
            actual.setImporteTotal(CalculadoraImporteReserva.calcular(habitacion,
                    reserva.getFechaEntrada(), reserva.getFechaSalida()));
            tx.commit();
        } catch (ReservaSolapadaException e) {
            fallo = e;
            GenericDAOImpl.rollback(tx, e);
            throw e;
        } catch (RuntimeException | Error e) {
            fallo = e;
            GenericDAOImpl.rollback(tx, e);
            if (e instanceof RuntimeException runtime)
                throw GenericDAOImpl.traducirExcepcion(Reserva.class, runtime);
            throw e;
        } finally {
            GenericDAOImpl.cerrar(em, fallo);
        }
    }

    @Override
    public void actualizarEstado(int idReserva, boolean activa) throws ReservaSolapadaException {
        EntityManager em = GenericDAOImpl.abrir(Reserva.class);
        EntityTransaction tx = null;
        Throwable fallo = null;
        try {
            tx = em.getTransaction();
            tx.begin();
            Reserva actual = em.find(Reserva.class, idReserva);
            if (actual == null) {
                throw new EntidadNoEncontradaException("No existe la reserva " + idReserva + ".");
            }
            int idHabitacion = actual.getHabitacion().getIdHabitacion();
            Habitacion habitacion = bloquearHabitacion(em, idHabitacion, idReserva);
            em.refresh(actual, LockModeType.PESSIMISTIC_WRITE);
            if (actual.getHabitacion().getIdHabitacion() != idHabitacion) {
                throw new IllegalStateException(
                        "La habitación asociada a la reserva cambió durante la operación.");
            }
            if (actual.isEstado() == activa) {
                throw new IllegalStateException("La reserva ya se encuentra en ese estado.");
            }
            if (activa) {
                if (!habitacion.isDisponible()) {
                    throw new IllegalStateException("La habitación asociada a la reserva " + idReserva
                            + " está fuera de servicio.");
                }
                comprobarSolapamiento(em, habitacion.getIdHabitacion(),
                        actual.getFechaEntrada(), actual.getFechaSalida(), idReserva);
            }
            actual.setEstado(activa);
            tx.commit();
        } catch (ReservaSolapadaException e) {
            fallo = e;
            GenericDAOImpl.rollback(tx, e);
            throw e;
        } catch (RuntimeException | Error e) {
            fallo = e;
            GenericDAOImpl.rollback(tx, e);
            if (e instanceof RuntimeException runtime)
                throw GenericDAOImpl.traducirExcepcion(Reserva.class, runtime);
            throw e;
        } finally {
            GenericDAOImpl.cerrar(em, fallo);
        }
    }

    @Override
    public void cancelar(int idReserva) throws ReservaSolapadaException {
        actualizarEstado(idReserva, false);
    }

    // ********* Auxiliares *********

    private Habitacion cargarHabitacion(EntityManager em, Reserva reserva) {
        Habitacion habitacion = em.find(Habitacion.class, reserva.getHabitacion().getIdHabitacion(),
                LockModeType.PESSIMISTIC_WRITE);
        if (habitacion == null) {
            throw new EntidadNoEncontradaException("No existe la habitación indicada.");
        }
        // Puede haberse cargado antes del bloqueo: releemos los datos vigentes bajo el mismo bloqueo.
        em.refresh(habitacion, LockModeType.PESSIMISTIC_WRITE);
        if (habitacion.getHotel() != null) {
            habitacion.getHotel().getNombre();
        }
        if (!habitacion.isDisponible()) {
            throw new IllegalStateException("La habitación " + habitacion.getNumHabitacion()
                    + " está fuera de servicio.");
        }
        // El proxy de Habitacion debe recuperar su subtipo real para calcular la supletoria.
        return Hibernate.unproxy(habitacion, Habitacion.class);
    }

    /** Bloquea primero la habitación para que todas las escrituras de esa habitación vayan en el mismo orden. */
    private Habitacion bloquearHabitacion(EntityManager em, int idHabitacion, int idReserva) {
        Habitacion habitacion = em.find(Habitacion.class, idHabitacion, LockModeType.PESSIMISTIC_WRITE);
        if (habitacion == null) {
            throw new EntidadNoEncontradaException(
                    "No existe la habitación asociada a la reserva " + idReserva + ".");
        }
        em.refresh(habitacion, LockModeType.PESSIMISTIC_WRITE);
        // El proxy de Habitacion debe recuperar su subtipo real para calcular la supletoria.
        return Hibernate.unproxy(habitacion, Habitacion.class);
    }

    private Cliente cargarCliente(EntityManager em, Reserva reserva) {
        String dni = reserva.getDniCliente().trim().toUpperCase();
        Cliente cliente = em.find(Cliente.class, dni);
        if (cliente == null) {
            throw new EntidadNoEncontradaException("No existe ningún cliente con DNI " + dni + ".");
        }
        return cliente;
    }

    private void comprobarSolapamiento(EntityManager em, int idHabitacion, LocalDate entrada, LocalDate salida,
                                       Integer idIgnorar) throws ReservaSolapadaException {
        List<Reserva> conflictos = buscarSolapadas(em, idHabitacion, entrada, salida, idIgnorar);
        if (!conflictos.isEmpty()) {
            Reserva conflicto = conflictos.get(0);
            throw new ReservaSolapadaException("La habitación ya está reservada del "
                    + conflicto.getFechaEntrada() + " al " + conflicto.getFechaSalida());
        }
    }

    private List<Reserva> buscarSolapadas(EntityManager em, int idHabitacion, LocalDate entrada, LocalDate salida,
                                          Integer idIgnorar) {
        String jpql = JPQL_SOLAPADAS + (idIgnorar == null ? "" : "AND r.idReserva <> :idIgnorar ");
        var consulta = em.createQuery(jpql, Reserva.class)
                .setParameter("idHabitacion", idHabitacion)
                .setParameter("salida", salida)
                .setParameter("entrada", entrada)
                .setMaxResults(1);
        // MySQL puede conservar la instantánea de una lectura previa al bloqueo de la habitación.
        // La lectura bloqueante ve los conflictos confirmados mientras esperábamos.
        if (em.getTransaction().isActive()) {
            consulta.setLockMode(LockModeType.PESSIMISTIC_WRITE);
        }
        if (idIgnorar != null) {
            consulta.setParameter("idIgnorar", idIgnorar);
        }
        return consulta.getResultList();
    }

    private void validar(Reserva reserva) {
        if (reserva == null) {
            throw new IllegalArgumentException("La reserva es obligatoria.");
        }
        LocalDate entrada = reserva.getFechaEntrada();
        LocalDate salida = reserva.getFechaSalida();
        if (entrada == null || salida == null || !salida.isAfter(entrada)) {
            throw new IllegalArgumentException("La salida debe ser posterior a la entrada.");
        }
        if (reserva.getNumHuespedes() <= 0) {
            throw new IllegalArgumentException("Debe haber al menos un huésped.");
        }
        if (reserva.getImporteTotal() == null || reserva.getImporteTotal().signum() < 0) {
            throw new IllegalArgumentException("El importe no puede ser negativo.");
        }
        if (reserva.getDniCliente() == null || reserva.getDniCliente().isBlank()) {
            throw new IllegalArgumentException("El DNI del cliente es obligatorio.");
        }
        if (reserva.getHabitacion() == null || reserva.getHabitacion().getIdHabitacion() <= 0) {
            throw new IllegalArgumentException("La habitación asociada es obligatoria.");
        }
    }

    private void validarCapacidad(Habitacion habitacion, int huespedes) {
        if (huespedes > habitacion.getCapacidad()) {
            throw new IllegalArgumentException("La habitación admite como máximo "
                    + habitacion.getCapacidad() + " huéspedes.");
        }
    }
}
