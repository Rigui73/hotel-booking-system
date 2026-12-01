package RoomServDev.persistence.dao;

import RoomServDev.model.Cliente;
import RoomServDev.model.EntidadNoEncontradaException;

import java.util.List;

/**
 * Implementación JPA del DAO de clientes.
 *
 * Las operaciones CRUD y la gestión del EntityManager y las transacciones las hereda
 * de GenericDAOImpl. Aquí solo están las consultas propias, escritas en JPQL con
 * parámetros con nombre (:dni, :patron...): los valores se envían aparte de la
 * consulta, lo que evita la inyección SQL.
 */
public class ClienteDAOImpl extends GenericDAOImpl<Cliente, String> implements ClienteDAO {

    private static final String JPQL_TODOS =
            "SELECT c FROM Cliente c ORDER BY c.apellido1, c.apellido2, c.nombre";

    private static final String JPQL_POR_DNI =
            "SELECT c FROM Cliente c WHERE c.dni = :dni";

    private static final String JPQL_POR_APELLIDOS =
            "SELECT c FROM Cliente c "
                    + "WHERE LOWER(c.apellido1) LIKE :patron OR LOWER(c.apellido2) LIKE :patron "
                    + "ORDER BY c.apellido1, c.apellido2, c.nombre";

    private static final String JPQL_POR_EMAIL =
            "SELECT c FROM Cliente c WHERE LOWER(c.email) = :email";

    /*
     * Cambiar el DNI es cambiar la clave primaria, y JPA no permite modificar el
     * identificador de una entidad. Por eso se usa una consulta nativa parametrizada.
     * La clave foránea de reservas tiene ON UPDATE CASCADE, así que MySQL actualiza
     * también el DNI en todas las reservas del cliente.
     */
    private static final String SQL_ACTUALIZAR_CON_DNI =
            "UPDATE clientes SET dni = ?1, nombre = ?2, apellido1 = ?3, apellido2 = ?4, "
                    + "telefono = ?5, email = ?6 WHERE dni = ?7";

    /*
     * Consulta nativa porque la entidad Reserva todavía no está mapeada con JPA.
     * Cuando lo esté, se puede sustituir por:
     *   SELECT COUNT(r) FROM Reserva r WHERE r.cliente.dni = :dni
     */
    private static final String SQL_CONTAR_RESERVAS =
            "SELECT COUNT(*) FROM reservas WHERE dni_cliente = ?1";

    public ClienteDAOImpl() {
        super(Cliente.class);
    }

    @Override
    public List<Cliente> listarTodos() {
        return consultar(em -> em.createQuery(JPQL_TODOS, Cliente.class).getResultList());
    }

    @Override
    public Cliente buscarPorDni(String dni) {
        if (dni == null || dni.isBlank()) {
            return null;
        }
        return consultar(em -> em.createQuery(JPQL_POR_DNI, Cliente.class)
                .setParameter("dni", dni.trim().toUpperCase())
                .getResultStream()
                .findFirst()
                .orElse(null));
    }

    @Override
    public List<Cliente> buscarPorApellidos(String texto) {
        String patron = "%" + (texto == null ? "" : texto.trim().toLowerCase()) + "%";
        return consultar(em -> em.createQuery(JPQL_POR_APELLIDOS, Cliente.class)
                .setParameter("patron", patron)
                .getResultList());
    }

    @Override
    public Cliente buscarPorEmail(String email) {
        if (email == null || email.isBlank()) {
            return null;
        }
        return consultar(em -> em.createQuery(JPQL_POR_EMAIL, Cliente.class)
                .setParameter("email", email.trim().toLowerCase())
                .getResultStream()
                .findFirst()
                .orElse(null));
    }

    @Override
    public void actualizar(String dniAntiguo, Cliente cliente) {
        // Si el DNI no cambia, basta con el merge() heredado de GenericDAOImpl
        if (cliente.getDni().equalsIgnoreCase(dniAntiguo)) {
            actualizar(cliente);
            return;
        }
        ejecutarEnTransaccion(em -> {
            int filas = em.createNativeQuery(SQL_ACTUALIZAR_CON_DNI)
                    .setParameter(1, cliente.getDni())
                    .setParameter(2, cliente.getNombre())
                    .setParameter(3, cliente.getApellido1())
                    .setParameter(4, cliente.getApellido2())
                    .setParameter(5, cliente.getTelefono())
                    .setParameter(6, cliente.getEmail())
                    .setParameter(7, dniAntiguo.trim().toUpperCase())
                    .executeUpdate();
            if (filas != 1) {
                // Lanzar la excepción dentro de la transacción provoca el rollback
                throw new EntidadNoEncontradaException("No existe ningún cliente con DNI " + dniAntiguo + ".");
            }
            return null;
        });
    }

    @Override
    public boolean tieneReservas(String dni) {
        return consultar(em -> {
            Number total = (Number) em.createNativeQuery(SQL_CONTAR_RESERVAS)
                    .setParameter(1, dni.trim().toUpperCase())
                    .getSingleResult();
            return total.longValue() > 0;
        });
    }
}
