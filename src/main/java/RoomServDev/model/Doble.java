package RoomServDev.model;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "habitaciones_doble")
@PrimaryKeyJoinColumn(name = "id_habitacion")
public class Doble extends Habitacion {

    @Column(name = "tipo_cama_doble", nullable = false, length = 30)
    private String tipoCamaDoble;

    @Column(name = "supletoria", nullable = false)
    private boolean supletoria;

    @Column(name = "suplemento_supletoria", nullable = false, precision = 8, scale = 2)
    private BigDecimal suplementSupletoria;

    @Column(name = "balcon", nullable = false)
    private boolean balcon;

    public Doble() {
    }

    public Doble(int numHabitacion, int capacidadMax, double precioNoche, int capacidad, String categoria,
                 String tipoCamaDoble, boolean supletoria, double suplementSupletoria, boolean balcon) {
        super(numHabitacion, capacidad, BigDecimal.valueOf(precioNoche), categoria, true, null);
        this.tipoCamaDoble = tipoCamaDoble;
        this.supletoria = supletoria;
        this.suplementSupletoria = BigDecimal.valueOf(suplementSupletoria);
        this.balcon = balcon;
    }

    public String getTipoCamaDoble() {
        return tipoCamaDoble;
    }

    public void setTipoCamaDoble(String tipoCamaDoble) {
        this.tipoCamaDoble = tipoCamaDoble;
    }

    public boolean isSupletoria() {
        return supletoria;
    }

    public void setSupletoria(boolean supletoria) {
        this.supletoria = supletoria;
    }

    public BigDecimal getSuplementSupletoria() {
        return suplementSupletoria;
    }

    public void setSuplementSupletoria(BigDecimal suplementSupletoria) {
        this.suplementSupletoria = suplementSupletoria;
    }

    public boolean isBalcon() {
        return balcon;
    }

    public void setBalcon(boolean balcon) {
        this.balcon = balcon;
    }
}