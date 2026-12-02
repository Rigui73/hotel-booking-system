package RoomServDev.persistence.dao.mysql;

import RoomServDev.model.*;
import RoomServDev.persistence.connection.DatabaseConnection;
import RoomServDev.persistence.dao.ReservaDAO;
import RoomServDev.util.CalculadoraImporteReserva;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** JDBC del Producto 3 adaptado a los contratos y relaciones del Producto 4. */
public class ReservaDAOImpl implements ReservaDAO {
    private static final String SQL_INSERT = "INSERT INTO reservas (fecha_entrada, fecha_salida, num_huespedes, importe_total, estado, dni_cliente, id_habitacion) VALUES (?, ?, ?, ?, ?, ?, ?)";
    private static final String SQL_UPDATE = "UPDATE reservas SET fecha_entrada=?, fecha_salida=?, num_huespedes=?, importe_total=? WHERE id_reserva=? AND estado=1";
    private static final String SQL_UPDATE_ESTADO = "UPDATE reservas SET estado=? WHERE id_reserva=? AND estado<>?";
    private static final String SQL_DELETE = "DELETE FROM reservas WHERE id_reserva=?";

    @Override public void guardar(Reserva reserva) {
        try { insertar(reserva); }
        catch(ReservaSolapadaException e) { throw new IllegalStateException(e.getMessage(),e); }
    }
    @Override public Reserva actualizar(Reserva reserva) {
        try { modificar(reserva); }
        catch(ReservaSolapadaException e) { throw new IllegalStateException(e.getMessage(),e); }
        return reserva;
    }
    @Override public Reserva buscarPorId(Integer id) {
        if(id==null) return null;
        List<Reserva> lista=consultar("WHERE id_reserva=?",id);
        return lista.isEmpty() ? null : lista.get(0);
    }
    @Override public List<Reserva> listarTodos() { return consultar("ORDER BY fecha_entrada DESC"); }
    @Override public List<Reserva> listarPorCliente(String dni) {
        if(dni==null || dni.isBlank()) return List.of();
        return consultar("WHERE dni_cliente=? ORDER BY fecha_entrada DESC",dni.trim().toUpperCase());
    }
    @Override public List<Reserva> listarActivasPorHotel(int idHotel) {
        return consultar("WHERE estado=1 AND id_habitacion IN (SELECT id_habitacion FROM habitaciones WHERE id_hotel=?) ORDER BY fecha_entrada",idHotel);
    }
    @Override public boolean tieneReservasHabitacion(int id) {
        try(Connection conn=DatabaseConnection.getConnection();
            PreparedStatement ps=conn.prepareStatement("SELECT 1 FROM reservas WHERE id_habitacion=? LIMIT 1")) {
            ps.setInt(1,id);
            try(ResultSet rs=ps.executeQuery()) { return rs.next(); }
        } catch(SQLException e) { throw JDBCUtil.traducir(e); }
    }
    @Override public boolean estaLibre(int id, LocalDate entrada, LocalDate salida, Integer ignorar) {
        validarFechas(entrada,salida);
        try(Connection conn=DatabaseConnection.getConnection()) {
            return !haySolapamiento(conn,id,entrada,salida,ignorar);
        } catch(SQLException e) { throw JDBCUtil.traducir(e); }
    }

    @Override public void insertar(Reserva reserva) throws ReservaSolapadaException {
        validarReserva(reserva);
        try(Connection conn=DatabaseConnection.getConnection()) {
            // Tras esperar un bloqueo hay que ver lo que acaba de confirmar el otro DAO.
            conn.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
            conn.setAutoCommit(false);
            try {
                Habitacion habitacion=bloquearHabitacion(conn,reserva.getHabitacion().getIdHabitacion());
                comprobarHabitacionOperativa(habitacion);
                Cliente cliente=cargarCliente(conn,reserva.getDniCliente().trim().toUpperCase());
                validarCapacidad(habitacion,reserva.getNumHuespedes());
                comprobarSolapamiento(conn,habitacion.getIdHabitacion(),reserva.getFechaEntrada(),reserva.getFechaSalida(),null);
                var importe=CalculadoraImporteReserva.calcular(habitacion,reserva.getFechaEntrada(),reserva.getFechaSalida());
                int idGenerado;
                try(PreparedStatement ps=conn.prepareStatement(SQL_INSERT,Statement.RETURN_GENERATED_KEYS)) {
                    ps.setDate(1,Date.valueOf(reserva.getFechaEntrada())); ps.setDate(2,Date.valueOf(reserva.getFechaSalida()));
                    ps.setInt(3,reserva.getNumHuespedes()); ps.setBigDecimal(4,importe);
                    ps.setBoolean(5,reserva.isEstado()); ps.setString(6,cliente.getDni());
                    ps.setInt(7,habitacion.getIdHabitacion()); ps.executeUpdate();
                    try(ResultSet rs=ps.getGeneratedKeys()) {
                        if(!rs.next()) throw new SQLException("MySQL no devolvió el identificador de la reserva.");
                        idGenerado=rs.getInt(1);
                    }
                }
                conn.commit();
                reserva.setIdReserva(idGenerado); reserva.setCliente(cliente);
                reserva.setHabitacion(habitacion); reserva.setImporteTotal(importe);
            } catch(SQLException | RuntimeException | ReservaSolapadaException | Error e) {
                JDBCUtil.rollback(conn,e); throw e;
            }
        } catch(SQLException e) { throw JDBCUtil.traducir(e); }
    }

    @Override public void modificar(Reserva reserva) throws ReservaSolapadaException {
        validarReserva(reserva);
        if(reserva.getIdReserva()<=0) throw new IllegalArgumentException("No se ha indicado la reserva a modificar.");
        try(Connection conn=DatabaseConnection.getConnection()) {
            conn.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED); conn.setAutoCommit(false);
            try {
                ReservaBloqueada actual=bloquearReserva(conn,reserva.getIdReserva());
                if(!actual.activa()) throw new IllegalStateException("La reserva está cancelada.");
                Habitacion habitacion=actual.habitacion(); comprobarHabitacionOperativa(habitacion);
                comprobarSolapamiento(conn,habitacion.getIdHabitacion(),reserva.getFechaEntrada(),reserva.getFechaSalida(),reserva.getIdReserva());
                validarCapacidad(habitacion,reserva.getNumHuespedes());
                var importe=CalculadoraImporteReserva.calcular(habitacion,reserva.getFechaEntrada(),reserva.getFechaSalida());
                try(PreparedStatement ps=conn.prepareStatement(SQL_UPDATE)) {
                    ps.setDate(1,Date.valueOf(reserva.getFechaEntrada())); ps.setDate(2,Date.valueOf(reserva.getFechaSalida()));
                    ps.setInt(3,reserva.getNumHuespedes()); ps.setBigDecimal(4,importe); ps.setInt(5,reserva.getIdReserva()); ps.executeUpdate();
                }
                conn.commit();
            } catch(SQLException | RuntimeException | ReservaSolapadaException | Error e) { JDBCUtil.rollback(conn,e); throw e; }
        } catch(SQLException e) { throw JDBCUtil.traducir(e); }
    }

    @Override public void actualizarEstado(int id, boolean activa) throws ReservaSolapadaException {
        try(Connection conn=DatabaseConnection.getConnection()) {
            conn.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED); conn.setAutoCommit(false);
            try {
                ReservaBloqueada actual=bloquearReserva(conn,id);
                if(actual.activa()==activa) throw new IllegalStateException("La reserva ya se encuentra en ese estado.");
                if(activa) {
                    comprobarHabitacionOperativa(actual.habitacion());
                    comprobarSolapamiento(conn,actual.habitacion().getIdHabitacion(),actual.entrada(),actual.salida(),id);
                }
                try(PreparedStatement ps=conn.prepareStatement(SQL_UPDATE_ESTADO)) {
                    ps.setBoolean(1,activa); ps.setInt(2,id); ps.setBoolean(3,activa); ps.executeUpdate();
                }
                conn.commit();
            } catch(SQLException | RuntimeException | ReservaSolapadaException | Error e) { JDBCUtil.rollback(conn,e); throw e; }
        } catch(SQLException e) { throw JDBCUtil.traducir(e); }
    }
    @Override public void cancelar(int id) throws ReservaSolapadaException { actualizarEstado(id,false); }
    @Override public void eliminar(Integer id) {
        try(Connection conn=DatabaseConnection.getConnection(); PreparedStatement ps=conn.prepareStatement(SQL_DELETE)) {
            ps.setInt(1,id);
            if(ps.executeUpdate()!=1) throw new EntidadNoEncontradaException("No existe la reserva indicada.");
        } catch(SQLException e) { throw JDBCUtil.traducir(e); }
    }

    private List<Reserva> consultar(String filtro, Object... parametros) {
        List<Reserva> lista=new ArrayList<>();
        try(Connection conn=DatabaseConnection.getConnection(); PreparedStatement ps=conn.prepareStatement("SELECT * FROM reservas " + filtro)) {
            for(int i=0;i<parametros.length;i++) ps.setObject(i+1,parametros[i]);
            try(ResultSet rs=ps.executeQuery()) {
                while(rs.next()) {
                    Reserva reserva=new Reserva(rs.getDate("fecha_entrada").toLocalDate(),rs.getDate("fecha_salida").toLocalDate(),
                            rs.getInt("num_huespedes"),rs.getBoolean("estado"),cargarCliente(conn,rs.getString("dni_cliente")),
                            HabitacionDAOImpl.obtenerPorId(conn,rs.getInt("id_habitacion"),false));
                    reserva.setIdReserva(rs.getInt("id_reserva")); reserva.setImporteTotal(rs.getBigDecimal("importe_total")); lista.add(reserva);
                }
            }
            return lista;
        } catch(SQLException e) { throw JDBCUtil.traducir(e); }
    }
    private static Cliente cargarCliente(Connection conn, String dni) throws SQLException {
        try(PreparedStatement ps=conn.prepareStatement("SELECT * FROM clientes WHERE dni=?")) {
            ps.setString(1,dni);
            try(ResultSet rs=ps.executeQuery()) {
                if(!rs.next()) throw new EntidadNoEncontradaException("No existe el cliente indicado.");
                return ClienteDAOImpl.mapearCliente(rs);
            }
        }
    }
    private static Habitacion bloquearHabitacion(Connection conn, int id) throws SQLException {
        Habitacion habitacion=HabitacionDAOImpl.obtenerPorId(conn,id,true);
        if(habitacion==null) throw new EntidadNoEncontradaException("No existe la habitación indicada.");
        return habitacion;
    }
    /** Leer el identificador sin bloquear; después habitación y finalmente reserva, igual que JPA. */
    private static ReservaBloqueada bloquearReserva(Connection conn, int id) throws SQLException {
        int idHabitacion;
        try(PreparedStatement ps=conn.prepareStatement("SELECT id_habitacion FROM reservas WHERE id_reserva=?")) {
            ps.setInt(1,id);
            try(ResultSet rs=ps.executeQuery()) {
                if(!rs.next()) throw new EntidadNoEncontradaException("No existe la reserva indicada.");
                idHabitacion=rs.getInt(1);
            }
        }
        Habitacion habitacion=bloquearHabitacion(conn,idHabitacion);
        try(PreparedStatement ps=conn.prepareStatement("SELECT * FROM reservas WHERE id_reserva=? FOR UPDATE")) {
            ps.setInt(1,id);
            try(ResultSet rs=ps.executeQuery()) {
                if(!rs.next()) throw new EntidadNoEncontradaException("No existe la reserva indicada.");
                if(rs.getInt("id_habitacion")!=idHabitacion) throw new IllegalStateException("La habitación asociada cambió durante la operación.");
                return new ReservaBloqueada(habitacion,rs.getBoolean("estado"),rs.getDate("fecha_entrada").toLocalDate(),rs.getDate("fecha_salida").toLocalDate());
            }
        }
    }
    private record ReservaBloqueada(Habitacion habitacion, boolean activa, LocalDate entrada, LocalDate salida) { }
    private static boolean haySolapamiento(Connection conn, int id, LocalDate entrada, LocalDate salida, Integer ignorar) throws SQLException {
        String sql="SELECT 1 FROM reservas WHERE estado=1 AND id_habitacion=? AND fecha_entrada<? AND fecha_salida>? "
                + (ignorar==null ? "" : "AND id_reserva<>? ") + "LIMIT 1";
        try(PreparedStatement ps=conn.prepareStatement(sql)) {
            ps.setInt(1,id); ps.setDate(2,Date.valueOf(salida)); ps.setDate(3,Date.valueOf(entrada));
            if(ignorar!=null) ps.setInt(4,ignorar);
            try(ResultSet rs=ps.executeQuery()) { return rs.next(); }
        }
    }
    private static void comprobarSolapamiento(Connection conn, int id, LocalDate entrada, LocalDate salida, Integer ignorar)
            throws SQLException, ReservaSolapadaException {
        if(haySolapamiento(conn,id,entrada,salida,ignorar)) throw new ReservaSolapadaException("La habitación ya está reservada en esas fechas.");
    }
    private static void comprobarHabitacionOperativa(Habitacion habitacion) {
        if(!habitacion.isDisponible()) throw new IllegalStateException("La habitación está fuera de servicio.");
    }
    private static void validarCapacidad(Habitacion habitacion, int huespedes) {
        if(huespedes>habitacion.getCapacidad()) throw new IllegalArgumentException("La habitación admite como máximo " + habitacion.getCapacidad() + " huéspedes.");
    }
    private static void validarFechas(LocalDate entrada, LocalDate salida) {
        if(entrada==null || salida==null || !salida.isAfter(entrada)) throw new IllegalArgumentException("La salida debe ser posterior a la entrada.");
    }
    private static void validarReserva(Reserva reserva) {
        if(reserva==null) throw new IllegalArgumentException("La reserva es obligatoria.");
        validarFechas(reserva.getFechaEntrada(),reserva.getFechaSalida());
        if(reserva.getNumHuespedes()<=0) throw new IllegalArgumentException("Debe haber al menos un huésped.");
        if(reserva.getImporteTotal()==null || reserva.getImporteTotal().signum()<0) throw new IllegalArgumentException("El importe no puede ser negativo.");
        if(reserva.getDniCliente()==null || reserva.getDniCliente().isBlank()) throw new IllegalArgumentException("El DNI del cliente es obligatorio.");
        if(reserva.getHabitacion()==null || reserva.getHabitacion().getIdHabitacion()<=0) throw new IllegalArgumentException("La habitación asociada es obligatoria.");
    }
}
