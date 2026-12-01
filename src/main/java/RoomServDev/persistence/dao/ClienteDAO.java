package RoomServDev.persistence.dao;

import RoomServDev.model.Cliente;

import java.util.List;

/**
 * Acceso a datos de los clientes.
 *
 * Hereda de GenericDAO las operaciones CRUD (guardar, actualizar, eliminar,
 * buscarPorId, listarTodos) y añade las búsquedas propias de los clientes.
 */
public interface ClienteDAO extends GenericDAO<Cliente, String> {

    /** Busca un cliente por su DNI (sin distinguir mayúsculas). Devuelve null si no existe. */
    Cliente buscarPorDni(String dni);

    /** Clientes cuyo primer o segundo apellido contiene el texto indicado. */
    List<Cliente> buscarPorApellidos(String texto);

    /** Busca un cliente por su email (sin distinguir mayúsculas). Devuelve null si no existe. */
    Cliente buscarPorEmail(String email);

    /**
     * Actualiza un cliente permitiendo cambiar también su DNI.
     *
     * @param dniAntiguo DNI que tiene ahora el cliente en la base de datos
     * @param cliente    datos nuevos, incluido el DNI nuevo (puede ser el mismo)
     */
    void actualizar(String dniAntiguo, Cliente cliente);

    /** Indica si el cliente tiene reservas (activas o canceladas) que impidan borrarlo. */
    boolean tieneReservas(String dni);

    /** Se mantiene por compatibilidad con el código y los tests anteriores. */
    default Cliente obtenerPorDni(String dni) {
        return buscarPorDni(dni);
    }
}
