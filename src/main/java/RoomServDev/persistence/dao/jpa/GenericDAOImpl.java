package RoomServDev.persistence.dao.jpa;

import RoomServDev.persistence.dao.*;

import RoomServDev.model.EntidadNoEncontradaException;
import RoomServDev.model.PersistenciaException;
import RoomServDev.model.RestriccionVioladaException;
import RoomServDev.util.JPAUtil;
import jakarta.persistence.EntityExistsException;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;

import java.sql.SQLIntegrityConstraintViolationException;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

/**
 * Implementación JPA de las operaciones CRUD comunes.
 *
 * Centraliza el ciclo de vida de cada operación para que ningún DAO lo repita:
 *   1. abrir un EntityManager con JPAUtil,
 *   2. iniciar la transacción (solo en las operaciones que escriben),
 *   3. ejecutar la operación,
 *   4. commit() si todo va bien o rollback() si algo falla,
 *   5. cerrar siempre el EntityManager en el finally.
 *
 * Clientes hereda el CRUD genérico indicando su entidad:
 *
 *   public class ClienteDAOImpl extends GenericDAOImpl<Cliente, String> implements ClienteDAO {
 *       public ClienteDAOImpl() { super(Cliente.class); }
 *   }
 *
 * Los demás DAO reutilizan las plantillas estáticas de este paquete sin forzar herencia.
 * Reservas mantiene sus transacciones específicas para validar y bloquear habitaciones.
 */
public abstract class GenericDAOImpl<T, ID> implements GenericDAO<T, ID> {

    protected final Class<T> claseEntidad;

    protected GenericDAOImpl(Class<T> claseEntidad) {
        this.claseEntidad = Objects.requireNonNull(claseEntidad, "La clase de la entidad es obligatoria");
    }

    // ********* Operaciones CRUD comunes *********

    @Override
    public void guardar(T entidad) {
        ejecutarEnTransaccion(em -> {
            em.persist(entidad);
            return null;
        });
    }

    @Override
    public T actualizar(T entidad) {
        return ejecutarEnTransaccion(em -> {
            Object id = em.getEntityManagerFactory().getPersistenceUnitUtil().getIdentifier(entidad);
            if (id == null || em.find(claseEntidad, id) == null) {
                throw new EntidadNoEncontradaException("No existe " + claseEntidad.getSimpleName() + " a actualizar.");
            }
            return em.merge(entidad);
        });
    }

    @Override
    public void eliminar(ID id) {
        ejecutarEnTransaccion(em -> {
            T entidad = em.find(claseEntidad, id);
            if (entidad == null) {
                throw new EntidadNoEncontradaException(
                        "No existe " + claseEntidad.getSimpleName() + " con identificador " + id + ".");
            }
            em.remove(entidad);
            return null;
        });
    }

    @Override
    public T buscarPorId(ID id) {
        if (id == null) {
            return null;
        }
        return consultar(em -> em.find(claseEntidad, id));
    }

    @Override
    public List<T> listarTodos() {
        // El nombre de la entidad se obtiene del metamodelo de JPA, no de un dato del usuario
        return consultar(em -> em.createQuery(
                        "SELECT e FROM " + em.getMetamodel().entity(claseEntidad).getName() + " e",
                        claseEntidad)
                .getResultList());
    }

    // ********* Plantillas para las consultas de cada DAO *********

    /**
     * Ejecuta una operación de escritura (INSERT, UPDATE, DELETE) dentro de una
     * transacción. Si la operación lanza cualquier excepción se hace rollback, de modo
     * que en la base de datos se guarda todo o nada.
     */
    protected <R> R ejecutarEnTransaccion(Function<EntityManager, R> operacion) {
        return ejecutarEnTransaccion(claseEntidad, operacion);
    }

    static <R> R ejecutarEnTransaccion(Class<?> entidad, Function<EntityManager, R> operacion) {
        EntityManager em = abrir(entidad);
        EntityTransaction tx = null;
        Throwable fallo = null;
        try {
            tx = em.getTransaction();
            tx.begin();
            R resultado = operacion.apply(em);
            tx.commit();
            return resultado;
        } catch (RuntimeException | Error e) {
            fallo = e;
            rollback(tx, e);
            if (e instanceof RuntimeException runtime) throw traducirExcepcion(entidad, runtime);
            throw e;
        } finally {
            cerrar(em, fallo);
        }
    }

    protected <R> R consultar(Function<EntityManager, R> consulta) {
        return consultar(claseEntidad, consulta);
    }

    static <R> R consultar(Class<?> entidad, Function<EntityManager, R> consulta) {
        EntityManager em = abrir(entidad);
        Throwable fallo = null;
        try {
            return consulta.apply(em);
        } catch (RuntimeException | Error e) {
            fallo = e;
            if (e instanceof RuntimeException runtime) throw traducirExcepcion(entidad, runtime);
            throw e;
        } finally {
            cerrar(em, fallo);
        }
    }

    static EntityManager abrir(Class<?> entidad) {
        try {
            return JPAUtil.getEntityManager();
        } catch (RuntimeException e) {
            throw traducirExcepcion(entidad, e);
        }
    }

    static void rollback(EntityTransaction tx, Throwable principal) {
        try {
            if (tx != null && tx.isActive()) tx.rollback();
        } catch (RuntimeException | Error secundario) {
            if (secundario != principal) principal.addSuppressed(secundario);
        }
    }

    static void cerrar(EntityManager em, Throwable principal) {
        try {
            em.close();
        } catch (RuntimeException | Error secundario) {
            if (principal == null) {
                if (secundario instanceof RuntimeException runtime)
                    throw new PersistenciaException("Error al cerrar EntityManager.", runtime);
                throw secundario;
            }
            if (secundario != principal) principal.addSuppressed(secundario);
        }
    }

    // ********* Traducción de errores *********

    /**
     * Convierte las excepciones de JPA/Hibernate en excepciones de la aplicación:
     * si la base de datos ha rechazado la operación por una restricción (clave
     * repetida, clave foránea...) devuelve RestriccionVioladaException; si no,
     * PersistenciaException.
     */
    static RuntimeException traducirExcepcion(Class<?> claseEntidad, RuntimeException e) {
        if (e instanceof PersistenciaException || e instanceof IllegalArgumentException
                || e instanceof IllegalStateException) return e;
        String entidad = claseEntidad.getSimpleName();
        if (esViolacionDeRestriccion(e)) {
            return new RestriccionVioladaException(
                    "La base de datos ha rechazado la operación sobre " + entidad
                            + " por una restricción (dato repetido o registros asociados).", e);
        }
        return new PersistenciaException("Error de base de datos al trabajar con " + entidad + ": "
                + mensajeOriginal(e), e);
    }

    private static boolean esViolacionDeRestriccion(Throwable e) {
        for (Throwable causa = e; causa != null; causa = causa.getCause()) {
            if (causa instanceof SQLIntegrityConstraintViolationException
                    || causa instanceof EntityExistsException
                    // org.hibernate.exception.ConstraintViolationException, sin depender de Hibernate
                    || causa.getClass().getSimpleName().equals("ConstraintViolationException")) {
                return true;
            }
            if (causa.getCause() == causa) {
                break;
            }
        }
        return false;
    }

    /** Mensaje de la causa más interna, que suele ser el más claro. */
    private static String mensajeOriginal(Throwable e) {
        Throwable raiz = e;
        while (raiz.getCause() != null && raiz.getCause() != raiz) {
            raiz = raiz.getCause();
        }
        return raiz.getMessage();
    }
}
