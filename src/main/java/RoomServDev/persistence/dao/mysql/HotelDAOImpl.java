
package RoomServDev.persistence.dao.mysql;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import RoomServDev.model.*;
import RoomServDev.persistence.connection.DatabaseConnection;
import RoomServDev.persistence.dao.HotelDAO;

public class HotelDAOImpl implements HotelDAO {

    private static final String SQL_INSERT = "INSERT INTO hoteles (nombre, direccion, ciudad, telefono) VALUES (?, ?, ?, ?)";

    private static final String SQL_SELECT_BY_ID = "SELECT id_hotel, nombre, direccion, ciudad, telefono FROM hoteles WHERE id_hotel = ?";

    private static final String SQL_SELECT_BY_NOMBRE = "SELECT id_hotel, nombre, direccion, ciudad, telefono FROM hoteles WHERE LOWER(nombre) = LOWER(?)";

    private static final String SQL_SELECT_ALL = "SELECT id_hotel, nombre, direccion, ciudad, telefono FROM hoteles ORDER BY nombre";

    private static final String SQL_UPDATE = "UPDATE hoteles SET nombre = ?, direccion = ?, ciudad = ?, telefono = ? WHERE id_hotel = ?";

    private static final String SQL_DELETE = "DELETE FROM hoteles WHERE id_hotel = ?";

    @Override
    public void insertar(Hotel hotel) {

        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(
                        SQL_INSERT, Statement.RETURN_GENERATED_KEYS)) {

            ps.setString(1, hotel.getNombre().trim());
            ps.setString(2, hotel.getDireccion().trim());
            ps.setString(3, hotel.getCiudad().trim());
            ps.setInt(4, hotel.getTelefono());

            if (ps.executeUpdate() != 1) {
                throw new SQLException("No se pudo insertar el hotel.");
            }

            // Recuperar el ID autoincremental generado por MySQL.
            try (ResultSet generatedKeys = ps.getGeneratedKeys()) {

                if (!generatedKeys.next())
                    throw new SQLException("MySQL no devolvió el ID del hotel.");
                hotel.setIdHotel(generatedKeys.getInt(1));
            }
        } catch (SQLException e) {
            throw JDBCUtil.traducir(e);
        }
    }

    @Override
    public Hotel obtenerPorId(int idHotel) {

        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(SQL_SELECT_BY_ID)) {

            ps.setInt(1, idHotel);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {
                    return mapearHotel(rs);
                }
            }
        } catch (SQLException e) {
            throw JDBCUtil.traducir(e);
        }

        return null;
    }

    @Override
    public Hotel obtenerPorNombres(String nombre) {

        if (nombre == null || nombre.isBlank()) {
            return null;
        }

        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(SQL_SELECT_BY_NOMBRE)) {

            ps.setString(1, nombre.trim());

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {
                    return mapearHotel(rs);
                }
            }
        } catch (SQLException e) {
            throw JDBCUtil.traducir(e);
        }

        return null;
    }

    @Override
    public List<Hotel> obtenerTodosHoteles() {

        List<Hotel> lista = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(SQL_SELECT_ALL);
                ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                lista.add(mapearHotel(rs));
            }
        } catch (SQLException e) {
            throw JDBCUtil.traducir(e);
        }

        return lista;
    }

    @Override
    public void actualizar(Hotel hotel) {

        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(SQL_UPDATE)) {

            ps.setString(1, hotel.getNombre().trim());
            ps.setString(2, hotel.getDireccion().trim());
            ps.setString(3, hotel.getCiudad().trim());
            ps.setInt(4, hotel.getTelefono());
            ps.setInt(5, hotel.getIdHotel());

            if (ps.executeUpdate() == 0 && !existeHotel(conn, hotel.getIdHotel())) {
                throw new EntidadNoEncontradaException("No existe el hotel " + hotel.getIdHotel() + " para actualizar.");
            }
        } catch (SQLException e) {
            throw JDBCUtil.traducir(e);
        }
    }

    @Override
    public void eliminar(int idHotel) {
        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                // Impide que otra conexión inserte habitaciones entre la comprobación y el borrado.
                try (PreparedStatement ps=conn.prepareStatement("SELECT id_hotel FROM hoteles WHERE id_hotel=? FOR UPDATE")) {
                    ps.setInt(1,idHotel);
                    try(ResultSet rs=ps.executeQuery()) {
                        if(!rs.next()) throw new EntidadNoEncontradaException("No existe el hotel indicado.");
                    }
                }
                try (PreparedStatement ps=conn.prepareStatement("SELECT 1 FROM habitaciones WHERE id_hotel=? LIMIT 1")) {
                    ps.setInt(1,idHotel);
                    try(ResultSet rs=ps.executeQuery()) {
                        if(rs.next()) throw new RestriccionVioladaException("No se puede eliminar un hotel con habitaciones.", null);
                    }
                }
                try(PreparedStatement ps=conn.prepareStatement(SQL_DELETE)) {
                    ps.setInt(1,idHotel); ps.executeUpdate();
                }
                conn.commit();
            } catch(SQLException | RuntimeException | Error e) { JDBCUtil.rollback(conn,e); throw e; }
        } catch (SQLException e) { throw JDBCUtil.traducir(e); }
    }

    /**
     * Convierte una fila del ResultSet en un objeto Hotel.
     */
    static Hotel mapearHotel(ResultSet rs) throws SQLException {

        Hotel hotel = new Hotel();

        hotel.setIdHotel(rs.getInt("id_hotel"));
        hotel.setNombre(rs.getString("nombre"));
        hotel.setDireccion(rs.getString("direccion"));
        hotel.setCiudad(rs.getString("ciudad"));
        hotel.setTelefono(rs.getInt("telefono"));

        return hotel;
    }

    private boolean existeHotel(Connection conn, int idHotel) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT 1 FROM hoteles WHERE id_hotel = ?")) {
            ps.setInt(1, idHotel);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    @Override
    public List<Hotel> obtenerPorCiudad(String ciudad) {
        return consultar("SELECT * FROM hoteles WHERE LOWER(ciudad) = ? ORDER BY nombre",
                ciudad.trim().toLowerCase(java.util.Locale.ROOT));
    }

    @Override
    public List<Hotel> obtenerConDisponibilidad() {
        return consultar("SELECT h.* FROM hoteles h WHERE EXISTS (SELECT 1 FROM habitaciones r "
                + "WHERE r.id_hotel=h.id_hotel AND r.disponible=1) ORDER BY h.nombre");
    }

    private List<Hotel> consultar(String sql, String... parametros) {
        List<Hotel> lista = new ArrayList<>();
        try (Connection conn=DatabaseConnection.getConnection(); PreparedStatement ps=conn.prepareStatement(sql)) {
            for(int i=0;i<parametros.length;i++) ps.setString(i+1,parametros[i]);
            try(ResultSet rs=ps.executeQuery()) { while(rs.next()) lista.add(mapearHotel(rs)); }
            return lista;
        } catch(SQLException e) { throw JDBCUtil.traducir(e); }
    }
}
