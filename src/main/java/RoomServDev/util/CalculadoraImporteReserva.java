package RoomServDev.util;

import RoomServDev.model.Doble;
import RoomServDev.model.Habitacion;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** Cálculo del importe definitivo, utilizado por el DAO dentro de su transacción. */
public final class CalculadoraImporteReserva {
    private CalculadoraImporteReserva() { }

    public static BigDecimal calcular(Habitacion habitacion, LocalDate entrada, LocalDate salida) {
        long noches = ChronoUnit.DAYS.between(entrada, salida);
        BigDecimal precioNoche = habitacion.getPrecioNoche();
        if (habitacion instanceof Doble doble && doble.isSupletoria()
                && doble.getSuplementSupletoria() != null) {
            precioNoche = precioNoche.add(doble.getSuplementSupletoria());
        }
        return precioNoche.multiply(BigDecimal.valueOf(noches).setScale(2, RoundingMode.HALF_UP));
    }
}
