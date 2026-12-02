package RoomServDev.model;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "habitaciones")
@Inheritance(strategy = InheritanceType.JOINED)
public class Habitacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_habitacion")
    private int idHabitacion;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_hotel", nullable = false)
    private Hotel hotel;

    @Column(name = "num_habitacion", nullable = false)
    private int numHabitacion;

    @Column(name = "capacidad", nullable = false)
    private int capacidad;

    @Column(name = "precio_noche", nullable = false, precision = 8, scale = 2)
    private BigDecimal precioNoche;

    @Column(name = "categoria", nullable = false, length = 20)
    private String categoria;

    @Column(name = "disponible", nullable = false)
    private boolean disponible = true;

    // Constructor vacío obligatorio para JPA/Hibernate
    public Habitacion() {
    }

    @PrePersist
    @PreUpdate
    public void validarCategoria() {
        String esperada;
        if (this instanceof Simple) esperada = "Simple";
        else if (this instanceof Doble) esperada = "Doble";
        else if (this instanceof Suite) esperada = "Suite";
        else throw new ValidacionException("La habitación debe ser Simple, Doble o Suite.");
        if (categoria == null || !esperada.equalsIgnoreCase(categoria.trim())) {
            throw new ValidacionException("La categoría debe coincidir con el tipo " + esperada + ".");
        }
        categoria = esperada;
    }

    public Habitacion(int numHabitacion, int capacidad, BigDecimal precioNoche,
                      String categoria, boolean disponible, Hotel hotel) {
        this.numHabitacion = numHabitacion;
        this.capacidad = capacidad;
        this.precioNoche = precioNoche;
        this.categoria = categoria;
        this.disponible = disponible;
        this.hotel = hotel;
    }

    public int getIdHabitacion() {
        return idHabitacion;
    }

    public void setIdHabitacion(int idHabitacion) {
        this.idHabitacion = idHabitacion;
    }

    public Hotel getHotel() {
        return hotel;
    }

    public void setHotel(Hotel hotel) {
        this.hotel = hotel;
    }

    public int getNumHabitacion() {
        return numHabitacion;
    }

    public void setNumHabitacion(int numHabitacion) {
        this.numHabitacion = numHabitacion;
    }

    public int getCapacidad() {
        return capacidad;
    }

    public void setCapacidad(int capacidad) {
        this.capacidad = capacidad;
    }

    public BigDecimal getPrecioNoche() {
        return precioNoche;
    }

    public void setPrecioNoche(BigDecimal precioNoche) {
        this.precioNoche = precioNoche;
    }

    public String getCategoria() {
        return categoria;
    }

    public void setCategoria(String categoria) {
        this.categoria = categoria;
    }

    public boolean isDisponible() {
        return disponible;
    }

    public void setDisponible(boolean disponible) {
        this.disponible = disponible;
    }

    @Override
    public String toString() {
        return "Habitacion{" +
                "idHabitacion=" + idHabitacion +
                ", numHabitacion=" + numHabitacion +
                ", capacidad=" + capacidad +
                ", precioNoche=" + precioNoche +
                ", categoria='" + categoria + '\'' +
                ", disponible=" + disponible +
                '}';
    }
}
