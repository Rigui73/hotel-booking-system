package RoomServDev.model;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "habitaciones_simple")
@PrimaryKeyJoinColumn(name = "id_habitacion")
public class Simple extends Habitacion {

    @Column(name = "medida_cama", nullable = false, length = 20)
    private String medidaCama;

    @Column(name = "tiene_escritorio", nullable = false)
    private boolean tieneEscritorio;

    public Simple() {
    }

    public Simple(int numHabitacion, int capacidad, double precioNoche,
                  String categoria, String medidaCama, boolean tieneEscritorio) {
        super(numHabitacion, capacidad, BigDecimal.valueOf(precioNoche), categoria, true, null);
        this.medidaCama = medidaCama;
        this.tieneEscritorio = tieneEscritorio;
    }

    public String getMedidaCama() {
        return medidaCama;
    }

    public void setMedidaCama(String medidaCama) {
        this.medidaCama = medidaCama;
    }

    public boolean isTieneEscritorio() {
        return tieneEscritorio;
    }

    public void setTieneEscritorio(boolean tieneEscritorio) {
        this.tieneEscritorio = tieneEscritorio;
    }
}