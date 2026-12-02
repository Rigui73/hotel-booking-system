package RoomServDev.persistence.dao.mysql;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import RoomServDev.model.*;
import RoomServDev.persistence.connection.DatabaseConnection;
import RoomServDev.persistence.dao.ClienteDAO;

//para evitar ataques SQL Injection
public class ClienteDAOImpl implements ClienteDAO {

    private static final String SQL_INSERT = "INSERT INTO clientes (dni, nombre, apellido1, apellido2, telefono, email) VALUES (?, ?, ?, ?, ?, ?)";
    private static final String SQL_SELECT_BY_DNI = "SELECT dni,nombre,apellido1,apellido2,telefono,email FROM clientes WHERE dni = ?";
    private static final String SQL_SELECT_ALL = "SELECT dni,nombre,apellido1,apellido2,telefono,email FROM clientes ORDER BY apellido1, apellido2, nombre";
    private static final String SQL_UPDATE = "UPDATE clientes SET dni=? , nombre = ?, apellido1 = ?, apellido2=?, telefono=?, email=? WHERE dni=?";
    private static final String SQL_DELETE = "DELETE FROM clientes WHERE dni=?";

    @Override

    public void guardar(Cliente cliente) {
        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(SQL_INSERT)) {
            ps.setString(1, cliente.getDni().toUpperCase().trim());
            ps.setString(2, cliente.getNombre().trim());
            ps.setString(3, cliente.getApellido1().trim());
            ps.setString(4, cliente.getApellido2() != null ? cliente.getApellido2().trim() : null);
            ps.setInt(5, cliente.getTelefono());
            ps.setString(6, cliente.getEmail());

            if (ps.executeUpdate() != 1)
                throw new SQLException("No se pudo insertar el cliente.");
        } catch (SQLException e) {
            throw JDBCUtil.traducir(e);
        }
    }

    @Override

    public Cliente buscarPorDni(String dni) {
        if (dni == null || dni.isBlank()) return null;
        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(SQL_SELECT_BY_DNI)) {

            ps.setString(1, dni.toUpperCase().trim());

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapearCliente(rs);
                }
            }
        } catch (SQLException e) {
            throw JDBCUtil.traducir(e);
        }
        return null;
    }

    @Override
    public List<Cliente> listarTodos() {
        List<Cliente> lista = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(SQL_SELECT_ALL);
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(mapearCliente(rs));
            }
        } catch (SQLException e) {
            throw JDBCUtil.traducir(e);
        }
        return lista;
    }

    @Override
    public void actualizar(String dniAntiguo, Cliente cliente) {
        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(SQL_UPDATE)) {

            ps.setString(1, cliente.getDni().toUpperCase().trim());
            ps.setString(2, cliente.getNombre().trim());
            ps.setString(3, cliente.getApellido1().trim());
            ps.setString(4, cliente.getApellido2() != null ? cliente.getApellido2().trim() : null);
            ps.setInt(5, cliente.getTelefono());
            ps.setString(6, cliente.getEmail());
            ps.setString(7, dniAntiguo.toUpperCase().trim());

            if (ps.executeUpdate() == 0 && !existeCliente(conn, dniAntiguo)) {
                throw new EntidadNoEncontradaException("No existe el cliente " + dniAntiguo + " para actualizar.");
            }
        } catch (SQLException e) {
            throw JDBCUtil.traducir(e);
        }
    }

    @Override
    public void eliminar(String dni) {
        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(SQL_DELETE)) {

            ps.setString(1, dni.toUpperCase().trim());
            if (ps.executeUpdate() != 1)
                throw new EntidadNoEncontradaException("No existe el cliente " + dni + " para eliminar.");
        } catch (SQLException e) {
            throw JDBCUtil.traducir(e);
        }
    }

    // Metodo auxiliar para transformar una fila de ResultSet en una entidad Cliente

    static Cliente mapearCliente(ResultSet rs) throws SQLException {
        return new Cliente(
                rs.getString("nombre"),
                rs.getString("apellido1"),
                rs.getString("apellido2"),
                rs.getString("dni"),
                rs.getInt("telefono"),
                rs.getString("email"));
    }

    private boolean existeCliente(Connection conn, String dni) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT 1 FROM clientes WHERE dni = ?")) {
            ps.setString(1, dni.toUpperCase().trim());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    @Override
    public Cliente buscarPorId(String dni) { return buscarPorDni(dni); }

    @Override
    public Cliente actualizar(Cliente cliente) {
        actualizar(cliente.getDni(), cliente);
        return cliente;
    }

    @Override
    public Cliente buscarPorEmail(String email) {
        if (email == null || email.isBlank()) return null;
        List<Cliente> lista = consultar("SELECT * FROM clientes WHERE LOWER(email)=?", email.trim().toLowerCase());
        return lista.isEmpty() ? null : lista.get(0);
    }

    @Override
    public List<Cliente> buscarPorApellidos(String texto) {
        String patron = "%" + (texto == null ? "" : texto.trim().toLowerCase()) + "%";
        return consultar("SELECT * FROM clientes WHERE LOWER(apellido1) LIKE ? OR LOWER(apellido2) LIKE ? "
                + "ORDER BY apellido1, apellido2, nombre", patron, patron);
    }

    @Override
    public boolean tieneReservas(String dni) {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT 1 FROM reservas WHERE dni_cliente=? LIMIT 1")) {
            ps.setString(1, dni.trim().toUpperCase());
            try (ResultSet rs = ps.executeQuery()) { return rs.next(); }
        } catch (SQLException e) { throw JDBCUtil.traducir(e); }
    }

    private List<Cliente> consultar(String sql, String... parametros) {
        List<Cliente> lista = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i=0; i<parametros.length; i++) ps.setString(i+1, parametros[i]);
            try (ResultSet rs=ps.executeQuery()) { while(rs.next()) lista.add(mapearCliente(rs)); }
            return lista;
        } catch (SQLException e) { throw JDBCUtil.traducir(e); }
    }
}
