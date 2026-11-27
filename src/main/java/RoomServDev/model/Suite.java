package RoomServDev.model;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "habitaciones_suite")
@PrimaryKeyJoinColumn(name = "id_habitacion")
public class Suite extends Habitacion {

    @Column(name = "num_ambientes", nullable = false)
    private int numAmbientes;

    @Column(name = "jacuzzi", nullable = false)
    private boolean jacuzzi;

    @Column(name = "incluye_spa", nullable = false)
    private boolean incluyeSpa;

    @Column(name = "incluye_terraza", nullable = false)
    private boolean incluyeTerraza;

    @Column(name = "otros_servicios", length = 255)
    private String otrosServs;

    public Suite() {
    }

    public Suite(int numHabitacion, int capacidad, double precioNoche, String categoria,
                 int numAmbientes, boolean jacuzzi, boolean incluyeSpa,
                 boolean incluyeTerraza, String otrosServs) {
        super(numHabitacion, capacidad, BigDecimal.valueOf(precioNoche), categoria, true, null);
        this.numAmbientes = numAmbientes;
        this.jacuzzi = jacuzzi;
        this.incluyeSpa = incluyeSpa;
        this.incluyeTerraza = incluyeTerraza;
        this.otrosServs = otrosServs;
    }

    public int getNumAmbientes() {
        return numAmbientes;
    }

    public void setNumAmbientes(int numAmbientes) {
        this.numAmbientes = numAmbientes;
    }

    public boolean isJacuzzi() {
        return jacuzzi;
    }

    public void setJacuzzi(boolean jacuzzi) {
        this.jacuzzi = jacuzzi;
    }

    public boolean isIncluyeSpa() {
        return incluyeSpa;
    }

    public void setIncluyeSpa(boolean incluyeSpa) {
        this.incluyeSpa = incluyeSpa;
    }

    public boolean isIncluyeTerraza() {
        return incluyeTerraza;
    }

    public void setIncluyeTerraza(boolean incluyeTerraza) {
        this.incluyeTerraza = incluyeTerraza;
    }

    public String getOtrosServs() {
        return otrosServs;
    }

    public void setOtrosServs(String otrosServs) {
        this.otrosServs = otrosServs;
    }
}