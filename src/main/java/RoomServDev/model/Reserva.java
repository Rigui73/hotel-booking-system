package RoomServDev.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PostLoad;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Date;
import java.time.LocalDate;
import java.time.ZoneId;

/**
 * Entidad Reserva, mapeada a la tabla reservas.
 *
 * La fecha de entrada, la de salida, el importe y el estado se guardan en la tabla.
 * El cliente y la habitación son relaciones @ManyToOne (claves foráneas dni_cliente
 * e id_habitacion). El nombre del hotel, el número de habitación y el DNI se pueden
 * leer desde esas relaciones; si la reserva todavía no está enlazada, se usan los
 * valores sueltos que llegan del constructor (los necesitan Datos y las pruebas).
 */
@Entity
@Table(name = "reservas")
public class Reserva {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_reserva")
    private int idReserva;

    /** No existe en la tabla; se conserva para el modelo en memoria y el constructor anterior. */
    @Transient
    private java.util.Date fechaReserva;

    @Column(name = "fecha_entrada", nullable = false)
    private LocalDate fechaEntrada;

    @Column(name = "fecha_salida", nullable = false)
    private LocalDate fechaSalida;

    @Column(name = "num_huespedes", nullable = false)
    private int numHuespedes;

    @Column(name = "importe_total", nullable = false, precision = 10, scale = 2)
    private BigDecimal importeTotal;

    /** true = activa, false = cancelada. La ocupación de fechas solo mira las activas. */
    @Column(name = "estado", nullable = false)
    private boolean estado;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "dni_cliente", nullable = false)
    private Cliente cliente;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_habitacion", nullable = false)
    private Habitacion habitacion;

    @Transient
    private String nombreHotel;

    @Transient
    private int numeroHabitacion;

    @Transient
    private String dniCliente;

    /** Constructor vacío obligatorio para JPA/Hibernate. */
    public Reserva() {
    }

    public Reserva(int idReserva, java.util.Date fechaReserva, java.util.Date fechaEntrada, java.util.Date fechaSalida,
                   int numHuespedes, double importeTotal, boolean estado,
                   String nombreHotel, int numHabitacion, String dniCliente) {
        this.idReserva = idReserva;
        this.fechaReserva = fechaReserva;
        this.fechaEntrada = aLocalDate(fechaEntrada);
        this.fechaSalida = aLocalDate(fechaSalida);
        this.numHuespedes = numHuespedes;
        this.importeTotal = BigDecimal.valueOf(importeTotal).setScale(2, RoundingMode.HALF_UP);
        this.estado = estado;
        this.nombreHotel = nombreHotel;
        this.numeroHabitacion = numHabitacion;
        this.dniCliente = dniCliente;
    }

    public int getIdReserva() {
        return idReserva;
    }

    public void setIdReserva(int idReserva) {
        this.idReserva = idReserva;
    }

    public java.util.Date getFechaReserva() {
        return fechaReserva;
    }

    public void setFechaReserva(java.util.Date fechaReserva) {
        this.fechaReserva = fechaReserva;
    }

    public LocalDate getFechaEntradaLocal() {
        return fechaEntrada;
    }

    public LocalDate getFechaSalidaLocal() {
        return fechaSalida;
    }

    /** java.util.Date para el modelo en memoria (Datos) y las pruebas ya escritas. */
    public java.util.Date getFechaEntrada() {
        return aDate(fechaEntrada);
    }

    public void setFechaEntrada(java.util.Date fechaEntrada) {
        this.fechaEntrada = aLocalDate(fechaEntrada);
    }

    public void setFechaEntrada(LocalDate fechaEntrada) {
        this.fechaEntrada = fechaEntrada;
    }

    public java.util.Date getFechaSalida() {
        return aDate(fechaSalida);
    }

    public void setFechaSalida(java.util.Date fechaSalida) {
        this.fechaSalida = aLocalDate(fechaSalida);
    }

    public void setFechaSalida(LocalDate fechaSalida) {
        this.fechaSalida = fechaSalida;
    }

    public int getNumHuespedes() {
        return numHuespedes;
    }

    public void setNumHuespedes(int numHuespedes) {
        this.numHuespedes = numHuespedes;
    }

    public BigDecimal getImporteTotal() {
        return importeTotal;
    }

    public void setImporteTotal(BigDecimal importeTotal) {
        this.importeTotal = importeTotal;
    }

    public void setImporteTotal(double importeTotal) {
        this.importeTotal = BigDecimal.valueOf(importeTotal).setScale(2, RoundingMode.HALF_UP);
    }

    public boolean isEstado() {
        return estado;
    }

    public void setEstado(boolean estado) {
        this.estado = estado;
    }

    public Cliente getCliente() {
        return cliente;
    }

    public void setCliente(Cliente cliente) {
        this.cliente = cliente;
        if (cliente != null) {
            this.dniCliente = cliente.getDni();
        }
    }

    public Habitacion getHabitacion() {
        return habitacion;
    }

    public void setHabitacion(Habitacion habitacion) {
        this.habitacion = habitacion;
        if (habitacion != null && habitacion.getNumHabitacion() > 0) {
            this.numeroHabitacion = habitacion.getNumHabitacion();
        }
    }

    public String getNombreHotel() {
        if (nombreHotel != null && !nombreHotel.isBlank()) {
            return nombreHotel;
        }
        if (habitacion != null && habitacion.getHotel() != null) {
            return habitacion.getHotel().getNombre();
        }
        return nombreHotel;
    }

    public void setNombreHotel(String nombreHotel) {
        this.nombreHotel = nombreHotel;
    }

    public int getNumHabitacion() {
        if (numeroHabitacion > 0) {
            return numeroHabitacion;
        }
        if (habitacion != null) {
            return habitacion.getNumHabitacion();
        }
        return numeroHabitacion;
    }

    public void setNumHabitacion(int numHabitacion) {
        this.numeroHabitacion = numHabitacion;
    }

    public String getDniCliente() {
        if (dniCliente != null && !dniCliente.isBlank()) {
            return dniCliente;
        }
        if (cliente != null) {
            return cliente.getDni();
        }
        return dniCliente;
    }

    /** Copia hotel, número y DNI mientras la sesión sigue abierta, para poder mostrarlos después. */
    @PostLoad
    private void completarDatosDerivados() {
        if (cliente != null) {
            dniCliente = cliente.getDni();
        }
        if (habitacion != null) {
            numeroHabitacion = habitacion.getNumHabitacion();
            if (habitacion.getHotel() != null) {
                nombreHotel = habitacion.getHotel().getNombre();
            }
        }
    }

    public void setDniCliente(String dniCliente) {
        this.dniCliente = dniCliente;
    }

    private static LocalDate aLocalDate(java.util.Date fecha) {
        if (fecha == null) {
            return null;
        }
        if (fecha instanceof Date sql) {
            return sql.toLocalDate();
        }
        return fecha.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }

    private static Date aDate(LocalDate fecha) {
        return fecha == null ? null : Date.valueOf(fecha);
    }

    @Override
    public String toString() {
        return "Reserva{" +
                "idReserva=" + idReserva +
                ", fechaReserva=" + fechaReserva +
                ", fechaEntrada=" + fechaEntrada +
                ", fechaSalida=" + fechaSalida +
                ", numHuespedes=" + numHuespedes +
                ", importeTotal=" + importeTotal +
                ", estado=" + estado +
                ", nombreHotel='" + nombreHotel + '\'' +
                ", numHabitacion=" + numeroHabitacion +
                ", dniCliente='" + dniCliente + '\'' +
                '}';
    }
}
