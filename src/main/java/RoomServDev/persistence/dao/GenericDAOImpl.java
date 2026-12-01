package RoomServDev.persistence.dao;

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
 * Para crear un DAO basta con heredar de esta clase indicando la entidad:
 *
 *   public class HotelDAOImpl extends GenericDAOImpl<Hotel, Integer> implements HotelDAO {
 *       public HotelDAOImpl() { super(Hotel.class); }
 *   }
 *
 * y las consultas propias se escriben con los métodos protegidos
 * ejecutarEnTransaccion() y consultar(), que ya gestionan el EntityManager.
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
        return ejecutarEnTransaccion(em -> em.merge(entidad));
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
        EntityManager em = JPAUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            R resultado = operacion.apply(em);
            tx.commit();
            return resultado;
        } catch (RuntimeException e) {
            if (tx.isActive()) {
                tx.rollback();
            }
            throw traducirExcepcion(e);
        } finally {
            em.close();
        }
    }

    /**
     * Ejecuta una consulta de solo lectura (SELECT). No abre transacción porque no
     * modifica la base de datos, pero sí cierra siempre el EntityManager.
     */
    protected <R> R consultar(Function<EntityManager, R> consulta) {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            return consulta.apply(em);
        } catch (RuntimeException e) {
            throw traducirExcepcion(e);
        } finally {
            em.close();
        }
    }

    // ********* Traducción de errores *********

    /**
     * Convierte las excepciones de JPA/Hibernate en excepciones de la aplicación:
     * si la base de datos ha rechazado la operación por una restricción (clave
     * repetida, clave foránea...) devuelve RestriccionVioladaException; si no,
     * PersistenciaException.
     */
    private PersistenciaException traducirExcepcion(RuntimeException e) {
        if (e instanceof PersistenciaException propia) {
            return propia;
        }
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
