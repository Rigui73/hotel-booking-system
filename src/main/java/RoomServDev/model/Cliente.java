package RoomServDev.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.Objects;

/**
 * Entidad Cliente, mapeada a la tabla clientes.
 *
 * El DNI es la clave primaria (clave natural, no autonumérica). Las anotaciones
 * @Column replican las restricciones de schema.sql: longitud, NOT NULL y UNIQUE.
 */
@Entity
@Table(name = "clientes")
public class Cliente {

    @Id
    @Column(name = "dni", length = 9, nullable = false, unique = true)
    private String dni;

    @Column(name = "nombre", length = 50, nullable = false)
    private String nombre;

    @Column(name = "apellido1", length = 50, nullable = false)
    private String apellido1;

    @Column(name = "apellido2", length = 50)
    private String apellido2;

    @Column(name = "telefono", nullable = false)
    private int telefono;

    @Column(name = "email", length = 100, nullable = false, unique = true)
    private String email;

    /** Constructor vacío obligatorio para que JPA pueda crear los objetos al leer de la base de datos. */
    protected Cliente() {
    }

    public Cliente(String nombre, String apellido1, String apellido2,
                   String dni, int telefono, String email) {
        this.nombre = nombre;
        this.apellido1 = apellido1;
        this.apellido2 = apellido2;
        this.dni = dni;
        this.telefono = telefono;
        this.email = email;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getApellido1() {
        return apellido1;
    }

    public void setApellido1(String apellido1) {
        this.apellido1 = apellido1;
    }

    public String getApellido2() {
        return apellido2;
    }

    public void setApellido2(String apellido2) {
        this.apellido2 = apellido2;
    }

    public String getDni() {
        return dni;
    }

    public void setDni(String dni) {
        this.dni = dni;
    }

    public int getTelefono() {
        return telefono;
    }

    public void setTelefono(int telefono) {
        this.telefono = telefono;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    /** Nombre y apellidos juntos, sin el segundo apellido si no tiene. */
    public String getNombreCompleto() {
        return nombre + " " + apellido1 + (apellido2 == null || apellido2.isBlank() ? "" : " " + apellido2);
    }

    // Dos clientes son el mismo si tienen el mismo DNI (su clave primaria)
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Cliente otro)) return false;
        return dni != null && dni.equalsIgnoreCase(otro.dni);
    }

    @Override
    public int hashCode() {
        return dni == null ? 0 : Objects.hash(dni.toUpperCase());
    }

    @Override
    public String toString() {
        return "Cliente{" +
                "dni='" + dni + '\'' +
                ", nombre='" + nombre + '\'' +
                ", apellido1='" + apellido1 + '\'' +
                ", apellido2='" + apellido2 + '\'' +
                ", telefono=" + telefono +
                ", email='" + email + '\'' +
                '}';
    }
}
