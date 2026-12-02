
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
import RoomServDev.persistence.dao.HabitacionDAO;

public class HabitacionDAOImpl implements HabitacionDAO {

    private static final String SQL_INSERT = "INSERT INTO habitaciones " +
            "(num_habitacion, capacidad, precio_noche, disponible, categoria, id_hotel) " +
            "VALUES (?, ?, ?, ?, ?, ?)";

    private static final String SQL_SELECT = "SELECT h.id_habitacion, h.id_hotel, h.num_habitacion, " +
            "h.capacidad, h.precio_noche, h.disponible, h.categoria, " +
            "hot.nombre AS hotel_nombre, hot.direccion AS hotel_direccion, hot.ciudad AS hotel_ciudad, hot.telefono AS hotel_telefono, " +
            "s.medida_cama, s.tiene_escritorio, " +
            "d.tipo_cama_doble, d.supletoria, d.suplemento_supletoria, d.balcon, " +
            "su.num_ambientes, su.jacuzzi, su.incluye_spa, " +
            "su.incluye_terraza, su.otros_servicios " +
            "FROM habitaciones h " +
            "JOIN hoteles hot ON hot.id_hotel=h.id_hotel " +
            "LEFT JOIN habitaciones_simple s ON h.id_habitacion = s.id_habitacion " +
            "LEFT JOIN habitaciones_doble d ON h.id_habitacion = d.id_habitacion " +
            "LEFT JOIN habitaciones_suite su ON h.id_habitacion = su.id_habitacion ";

    private static final String SQL_SELECT_BY_ID = SQL_SELECT + "WHERE h.id_habitacion = ?";

    private static final String SQL_SELECT_BY_HOTEL = SQL_SELECT + "WHERE h.id_hotel = ? ORDER BY h.num_habitacion";

    private static final String SQL_UPDATE = "UPDATE habitaciones SET num_habitacion = ?, capacidad = ?, " +
            "precio_noche = ?, disponible = ?, categoria = ?, id_hotel = ? " +
            "WHERE id_habitacion = ?";

    private static final String SQL_DELETE = "DELETE FROM habitaciones WHERE id_habitacion = ?";

    @Override
    public void insertar(Habitacion habitacion, int idHotel) {
        habitacion.validarCategoria();

        try (Connection conn = DatabaseConnection.getConnection()) {

            conn.setAutoCommit(false);
            int idAnterior = habitacion.getIdHabitacion();
            Hotel hotelAnterior = habitacion.getHotel();

            try {
                cargarHotel(conn, idHotel);
                int idGenerado;

                try (PreparedStatement ps = conn.prepareStatement(
                        SQL_INSERT, Statement.RETURN_GENERATED_KEYS)) {

                    ps.setInt(1, habitacion.getNumHabitacion());
                    ps.setInt(2, habitacion.getCapacidad());
                    ps.setBigDecimal(3, habitacion.getPrecioNoche());
                    ps.setBoolean(4, habitacion.isDisponible());
                    ps.setString(5, determinarCategoria(habitacion));
                    ps.setInt(6, idHotel);

                    if (ps.executeUpdate() != 1)
                        throw new SQLException("No se pudo insertar la habitación.");

                    try (ResultSet rs = ps.getGeneratedKeys()) {
                        if (!rs.next()) {
                            throw new SQLException(
                                    "No se ha podido recuperar el ID de la habitación");
                        }

                        idGenerado = rs.getInt(1);
                    }
                }

                habitacion.setIdHabitacion(idGenerado);
                habitacion.setHotel(cargarHotel(conn, idHotel));

                insertarDatosEspecificos(conn, habitacion);

                conn.commit();

            } catch (SQLException | RuntimeException | Error e) {
                try {
                    conn.rollback();
                } catch (SQLException rollbackError) {
                    e.addSuppressed(rollbackError);
                }
                habitacion.setIdHabitacion(idAnterior);
                habitacion.setHotel(hotelAnterior);
                throw e;
            }
        } catch (SQLException e) {
            throw JDBCUtil.traducir(e);
        }
    }

    @Override
    public Habitacion obtenerPorId(int idHabitacion) {

        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(SQL_SELECT_BY_ID)) {

            ps.setInt(1, idHabitacion);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapearHabitacion(rs);
                }
            }
        } catch (SQLException e) {
            throw JDBCUtil.traducir(e);
        }

        return null;
    }

    @Override
    public List<Habitacion> obtenerPorHotel(int idHotel) {

        List<Habitacion> habitaciones = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(SQL_SELECT_BY_HOTEL)) {

            ps.setInt(1, idHotel);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    habitaciones.add(mapearHabitacion(rs));
                }
            }
        } catch (SQLException e) {
            throw JDBCUtil.traducir(e);
        }

        return habitaciones;
    }

    @Override
    public void actualizar(Habitacion habitacion) {
        habitacion.validarCategoria();

        try (Connection conn = DatabaseConnection.getConnection()) {

            conn.setAutoCommit(false);

            try {
                Habitacion actual = obtenerPorId(conn, habitacion.getIdHabitacion(), true);
                if (actual == null) throw new EntidadNoEncontradaException("No existe la habitación que se quiere actualizar.");
                if (actual.getClass() != habitacion.getClass()) throw new ValidacionException("No se puede cambiar el subtipo de una habitación existente.");
                cargarHotel(conn, habitacion.getHotel().getIdHotel());
                try (PreparedStatement ps = conn.prepareStatement(SQL_UPDATE)) {

                    ps.setInt(1, habitacion.getNumHabitacion());
                    ps.setInt(2, habitacion.getCapacidad());
                    ps.setBigDecimal(3, habitacion.getPrecioNoche());
                    ps.setBoolean(4, habitacion.isDisponible());
                    ps.setString(5, determinarCategoria(habitacion));
                    ps.setInt(6, habitacion.getHotel().getIdHotel());
                    ps.setInt(7, habitacion.getIdHabitacion());

                    int filas = ps.executeUpdate();

                    if (filas == 0 && obtenerPorId(conn, habitacion.getIdHabitacion(), false) == null) {
                        throw new EntidadNoEncontradaException(
                                "No existe la habitación que se quiere actualizar");
                    }
                }

                eliminarDatosEspecificos(conn, habitacion.getIdHabitacion());

                insertarDatosEspecificos(conn, habitacion);

                conn.commit();

            } catch (SQLException | RuntimeException | Error e) {
                try {
                    conn.rollback();
                } catch (SQLException rollbackError) {
                    e.addSuppressed(rollbackError);
                }
                throw e;
            }
        } catch (SQLException e) {
            throw JDBCUtil.traducir(e);
        }
    }

    @Override
    public void eliminar(int idHabitacion) {

        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(SQL_DELETE)) {

            ps.setInt(1, idHabitacion);
            if (ps.executeUpdate() != 1) {
                throw new EntidadNoEncontradaException("No existe la habitación " + idHabitacion + " para eliminar.");
            }
        } catch (SQLException e) {
            throw JDBCUtil.traducir(e);
        }
    }

    /**
     * Determina la categoría según la subclase del objeto.
     */
    private String determinarCategoria(Habitacion habitacion) {
        return habitacion.getCategoria();
    }

    /**
     * Inserta los atributos específicos en la tabla correspondiente.
     */
    private void insertarDatosEspecificos(
            Connection conn, Habitacion habitacion) throws SQLException {

        if (habitacion instanceof Simple simple) {

            String sql = "INSERT INTO habitaciones_simple " +
                    "(id_habitacion, medida_cama, tiene_escritorio) " +
                    "VALUES (?, ?, ?)";

            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, habitacion.getIdHabitacion());
                ps.setString(2, simple.getMedidaCama());
                ps.setBoolean(3, simple.isTieneEscritorio());
                ps.executeUpdate();
            }

        } else if (habitacion instanceof Doble doble) {

            String sql = "INSERT INTO habitaciones_doble " +
                    "(id_habitacion, tipo_cama_doble, supletoria, " +
                    "suplemento_supletoria, balcon) VALUES (?, ?, ?, ?, ?)";

            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, habitacion.getIdHabitacion());
                ps.setString(2, doble.getTipoCamaDoble());
                ps.setBoolean(3, doble.isSupletoria());
                ps.setBigDecimal(4, doble.getSuplementSupletoria());
                ps.setBoolean(5, doble.isBalcon());
                ps.executeUpdate();
            }

        } else if (habitacion instanceof Suite suite) {

            String sql = "INSERT INTO habitaciones_suite " +
                    "(id_habitacion, num_ambientes, jacuzzi, incluye_spa, " +
                    "incluye_terraza, otros_servicios) VALUES (?, ?, ?, ?, ?, ?)";

            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, habitacion.getIdHabitacion());
                ps.setInt(2, suite.getNumAmbientes());
                ps.setBoolean(3, suite.isJacuzzi());
                ps.setBoolean(4, suite.isIncluyeSpa());
                ps.setBoolean(5, suite.isIncluyeTerraza());
                ps.setString(6, suite.getOtrosServs());
                ps.executeUpdate();
            }
        }
    }

    /**
     * Elimina los datos específicos anteriores de una habitación.
     */
    private void eliminarDatosEspecificos(
            Connection conn, int idHabitacion) throws SQLException {

        String[] tablas = {
                "habitaciones_simple",
                "habitaciones_doble",
                "habitaciones_suite"
        };

        for (String tabla : tablas) {

            String sql = "DELETE FROM " + tabla + " WHERE id_habitacion = ?";

            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, idHabitacion);
                ps.executeUpdate();
            }
        }
    }

    /**
     * Reconstruye el objeto Java correspondiente a la categoría almacenada.
     */
    static Habitacion mapearHabitacion(ResultSet rs) throws SQLException {

        int idHabitacion = rs.getInt("id_habitacion");
        int idHotel = rs.getInt("id_hotel");
        int numero = rs.getInt("num_habitacion");
        int capacidad = rs.getInt("capacidad");
        double precio = rs.getDouble("precio_noche");
        boolean disponible = rs.getBoolean("disponible");
        String categoria = rs.getString("categoria");

        Habitacion habitacion;

        switch (categoria.toLowerCase()) {

            case "simple":
                habitacion = new Simple(
                        numero,
                        capacidad,
                        precio,
                        "Simple",
                        rs.getString("medida_cama"),
                        rs.getBoolean("tiene_escritorio"));
                break;

            case "doble":
                habitacion = new Doble(
                        numero,
                        capacidad,
                        precio,
                        "Doble",
                        rs.getString("tipo_cama_doble"),
                        rs.getBoolean("supletoria"),
                        rs.getDouble("suplemento_supletoria"),
                        rs.getBoolean("balcon"));
                break;

            case "suite":
                habitacion = new Suite(
                        numero,
                        capacidad,
                        precio,
                        "Suite",
                        rs.getInt("num_ambientes"),
                        rs.getBoolean("jacuzzi"),
                        rs.getBoolean("incluye_spa"),
                        rs.getBoolean("incluye_terraza"),
                        rs.getString("otros_servicios"));
                break;

            default:
                throw new SQLException(
                        "Categoría de habitación desconocida: " + categoria);
        }

        habitacion.setIdHabitacion(idHabitacion);
        Hotel hotel = new Hotel();
        hotel.setIdHotel(idHotel);
        hotel.setNombre(rs.getString("hotel_nombre"));
        hotel.setDireccion(rs.getString("hotel_direccion"));
        hotel.setCiudad(rs.getString("hotel_ciudad"));
        hotel.setTelefono(rs.getInt("hotel_telefono"));
        habitacion.setHotel(hotel);
        habitacion.setPrecioNoche(rs.getBigDecimal("precio_noche"));
        if(habitacion instanceof Doble doble) doble.setSuplementSupletoria(rs.getBigDecimal("suplemento_supletoria"));
        habitacion.setDisponible(disponible);

        return habitacion;
    }

    @Override
    public Habitacion obtenerPorHotelYNumero(int idHotel, int numero) {
        List<Habitacion> lista = consultar(SQL_SELECT + "WHERE h.id_hotel=? AND h.num_habitacion=?", idHotel, numero);
        return lista.isEmpty() ? null : lista.get(0);
    }

    @Override
    public List<Habitacion> obtenerPorTipo(int idHotel, int tipo) {
        if(tipo < 1 || tipo > 3) return List.of();
        String categoria = switch(tipo) { case 1 -> "Simple"; case 2 -> "Doble"; default -> "Suite"; };
        return consultar(SQL_SELECT + "WHERE h.id_hotel=? AND h.categoria=? ORDER BY h.num_habitacion", idHotel, categoria);
    }

    @Override
    public List<Habitacion> obtenerDisponibles(int idHotel) {
        return consultar(SQL_SELECT + "WHERE h.id_hotel=? AND h.disponible=1 ORDER BY h.num_habitacion", idHotel);
    }

    private List<Habitacion> consultar(String sql, Object... parametros) {
        List<Habitacion> lista=new ArrayList<>();
        try(Connection conn=DatabaseConnection.getConnection(); PreparedStatement ps=conn.prepareStatement(sql)) {
            for(int i=0;i<parametros.length;i++) ps.setObject(i+1,parametros[i]);
            try(ResultSet rs=ps.executeQuery()) { while(rs.next()) lista.add(mapearHabitacion(rs)); }
            return lista;
        } catch(SQLException e) { throw JDBCUtil.traducir(e); }
    }

    /** Bloqueo de la fila base antes de leer los atributos JOINED; mismo orden que JPA. */
    static Habitacion obtenerPorId(Connection conn, int id, boolean bloquear) throws SQLException {
        if(bloquear) {
            try(PreparedStatement ps=conn.prepareStatement("SELECT id_habitacion FROM habitaciones WHERE id_habitacion=? FOR UPDATE")) {
                ps.setInt(1,id);
                try(ResultSet rs=ps.executeQuery()) { if(!rs.next()) return null; }
            }
        }
        try(PreparedStatement ps=conn.prepareStatement(SQL_SELECT_BY_ID)) {
            ps.setInt(1,id);
            try(ResultSet rs=ps.executeQuery()) { return rs.next() ? mapearHabitacion(rs) : null; }
        }
    }

    private static Hotel cargarHotel(Connection conn, int id) throws SQLException {
        try(PreparedStatement ps=conn.prepareStatement("SELECT * FROM hoteles WHERE id_hotel=?")) {
            ps.setInt(1,id);
            try(ResultSet rs=ps.executeQuery()) {
                if(!rs.next()) throw new EntidadNoEncontradaException("No existe el hotel indicado.");
                return HotelDAOImpl.mapearHotel(rs);
            }
        }
    }
}
