package RoomServDev.view;

import RoomServDev.model.Cliente;

import java.util.List;
import java.util.Scanner;

/**
 * Vista del submenú de clientes: muestra la información y pide los datos por consola.
 * No contiene lógica de negocio ni validaciones; eso lo hace el controlador.
 */
public class VistaClientes {

    private final Scanner scanner;

    public VistaClientes(Scanner scanner) {
        this.scanner = scanner;
    }

    // ********* Menú *********

    public int mostrarMenu() {
        System.out.println();
        System.out.println("==================== MENÚ DE CLIENTES ====================");
        System.out.println("1. Registrar nuevo cliente");
        System.out.println("2. Buscar cliente por DNI");
        System.out.println("3. Buscar clientes por apellidos");
        System.out.println("4. Buscar cliente por email");
        System.out.println("5. Listar todos los clientes");
        System.out.println("6. Modificar datos de un cliente");
        System.out.println("7. Eliminar un cliente");
        System.out.println("0. Volver al menú principal");
        System.out.println("==========================================================");
        System.out.print("Elige una opción: ");
        return leerEntero();
    }

    // ********* Pedir datos *********

    public String pedirDNI() {
        return pedirTexto("DNI del cliente: ");
    }

    public String pedirNombre() {
        return pedirTexto("Nombre: ");
    }

    public String pedirApellido1() {
        return pedirTexto("Primer apellido: ");
    }

    public String pedirApellido2() {
        return pedirTexto("Segundo apellido (Enter si no tiene): ");
    }

    public String pedirTelefono() {
        return pedirTexto("Teléfono (9 cifras): ");
    }

    public String pedirEmail() {
        return pedirTexto("Email: ");
    }

    public String pedirTextoApellidos() {
        return pedirTexto("Apellido o parte del apellido a buscar: ");
    }

    /**
     * Pide un dato mostrando el valor actual entre corchetes.
     * Si el usuario pulsa Enter sin escribir nada, se mantiene el valor actual.
     */
    public String pedirConValorActual(String campo, Object valorActual) {
        String actual = valorActual == null ? "" : valorActual.toString();
        String respuesta = pedirTexto(campo + " [" + actual + "]: ");
        return respuesta.isEmpty() ? actual : respuesta;
    }

    public boolean confirmar(String pregunta) {
        while (true) {
            String respuesta = pedirTexto(pregunta + " (S/N): ").toUpperCase();
            if (respuesta.equals("S") || respuesta.equals("SI") || respuesta.equals("SÍ")) return true;
            if (respuesta.equals("N") || respuesta.equals("NO")) return false;
            mostrarError("Responde S o N.");
        }
    }

    // ********* Mostrar datos *********

    public void mostrarListaClientes(List<Cliente> clientes) {
        if (clientes == null || clientes.isEmpty()) {
            mostrarMensaje("No hay clientes que mostrar.");
            return;
        }
        System.out.println();
        System.out.println("-------------------------------- CLIENTES --------------------------------");
        System.out.printf("%-10s | %-32s | %-9s | %s%n", "DNI", "Nombre", "Teléfono", "Email");
        System.out.println("--------------------------------------------------------------------------");
        for (Cliente c : clientes) {
            System.out.printf("%-10s | %-32s | %-9d | %s%n",
                    c.getDni(), c.getNombreCompleto(), c.getTelefono(), c.getEmail());
        }
        System.out.println("--------------------------------------------------------------------------");
        System.out.println("Total: " + clientes.size() + (clientes.size() == 1 ? " cliente" : " clientes"));
    }

    public void mostrarDetalleCliente(Cliente cliente) {
        System.out.println();
        System.out.println("------------------ FICHA DEL CLIENTE ------------------");
        System.out.println("DNI:       " + cliente.getDni());
        System.out.println("Nombre:    " + cliente.getNombreCompleto());
        System.out.println("Teléfono:  " + cliente.getTelefono());
        System.out.println("Email:     " + cliente.getEmail());
        System.out.println("-------------------------------------------------------");
    }

    public void mostrarMensaje(String mensaje) {
        System.out.println("[INFO] " + mensaje);
    }

    public void mostrarError(String error) {
        System.out.println("[ERROR] " + error);
    }

    // ********* Auxiliares *********

    private String pedirTexto(String mensaje) {
        System.out.print(mensaje);
        return scanner.nextLine().trim();
    }

    private int leerEntero() {
        while (true) {
            try {
                return Integer.parseInt(scanner.nextLine().trim());
            } catch (NumberFormatException e) {
                System.out.print("Entrada no válida. Introduce un número: ");
            }
        }
    }
}
