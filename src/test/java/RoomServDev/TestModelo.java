package RoomServDev;

import RoomServDev.model.Cliente;
import RoomServDev.model.Simple;
import RoomServDev.util.CalculadoraImporteReserva;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;

/** Cobertura válida de TestDatos trasladada al modelo y la calculadora actuales. */
class TestModelo {
    @Test
    void modificarNombreYPrimerApellidoDelCliente() {
        Cliente cliente = new Cliente("Jordi", "Roig", "Cosido", "59439439B", 654984325, "prueba@example.invalid");
        cliente.setNombre("Jordi_New");
        cliente.setApellido1("Roig_New");
        assertEquals("Jordi_New", cliente.getNombre());
        assertEquals("Roig_New", cliente.getApellido1());
        assertEquals("59439439B", cliente.getDni());
    }

    @Test
    void cuatroNochesA139EurosCuestan556() {
        Simple habitacion = new Simple(101, 4, 139, "Simple", "Sencilla", true);
        BigDecimal importe = CalculadoraImporteReserva.calcular(habitacion,
                LocalDate.of(2026, 10, 2), LocalDate.of(2026, 10, 6));
        assertEquals(0, new BigDecimal("556.00").compareTo(importe));
    }
}
