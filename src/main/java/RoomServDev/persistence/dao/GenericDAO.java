package RoomServDev.persistence.dao;

import java.util.List;

/**
 * Operaciones CRUD comunes a todas las entidades.
 *
 * Es genérica: T es la clase de la entidad (Cliente, Hotel, Habitacion, Reserva)
 * e ID el tipo de su clave primaria (String para el DNI, Integer para los
 * campos autonuméricos). Clientes y reservas amplían esta interfaz; hoteles y
 * habitaciones conservan sus contratos específicos.
 *
 * Los errores de base de datos se notifican con PersistenciaException
 * (no comprobada), así la interfaz no depende de JDBC ni de Hibernate.
 */
public interface GenericDAO<T, ID> {

    /** Inserta una entidad nueva (INSERT). */
    void guardar(T entidad);

    /** Guarda los cambios de una entidad que ya existe (UPDATE) y la devuelve actualizada. */
    T actualizar(T entidad);

    /** Elimina la entidad con esa clave primaria (DELETE). */
    void eliminar(ID id);

    /** Busca por clave primaria. Devuelve null si no existe. */
    T buscarPorId(ID id);

    /** Devuelve todas las entidades de la tabla. */
    List<T> listarTodos();

    /** Indica si existe una entidad con esa clave primaria. */
    default boolean existe(ID id) {
        return buscarPorId(id) != null;
    }
}
