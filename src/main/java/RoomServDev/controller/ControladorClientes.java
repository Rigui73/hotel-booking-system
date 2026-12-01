package RoomServDev.controller;

import RoomServDev.model.Cliente;
import RoomServDev.model.ClienteConReservaException;
import RoomServDev.model.ClienteDuplicadoException;
import RoomServDev.model.EntidadNoEncontradaException;
import RoomServDev.model.PersistenciaException;
import RoomServDev.model.RestriccionVioladaException;
import RoomServDev.persistence.dao.ClienteDAO;
import RoomServDev.util.Validador;
import RoomServDev.view.VistaClientes;

import java.util.List;

/**
 * Controlador (gestor) del módulo de clientes.
 *
 * Recibe las peticiones de la vista, valida los datos con Validador, aplica las reglas
 * de negocio (DNI y email únicos, no borrar clientes con reservas) y usa el ClienteDAO
 * para guardar los cambios. No contiene SQL ni sabe que debajo hay JPA.
 */
public class ControladorClientes {

    private final VistaClientes vista;
    private final ClienteDAO clienteDAO;

    public ControladorClientes(VistaClientes vista, ClienteDAO clienteDAO) {
        this.vista = vista;
        this.clienteDAO = clienteDAO;
    }

    // ********************************************* Lógica de negocio *********************************************

    // ********* Crear *********

    public void crearCliente(String nombre, String apellido1, String apellido2,
                             String dni, int telefono, String email) throws ClienteDuplicadoException {
        Cliente cliente = construirCliente(nombre, apellido1, apellido2, dni, telefono, email);

        if (clienteDAO.buscarPorDni(cliente.getDni()) != null) {
            throw new ClienteDuplicadoException("Ya existe un cliente con DNI " + cliente.getDni() + ".");
        }
        comprobarEmailLibre(cliente.getEmail(), null);

        try {
            clienteDAO.guardar(cliente);
        } catch (RestriccionVioladaException e) {
            // Por si otro usuario lo ha dado de alta justo a la vez
            throw new ClienteDuplicadoException("Ya existe un cliente con ese DNI o email.");
        }
    }

    // ********* Consultar *********

    public List<Cliente> listarClientes() {
        return clienteDAO.listarTodos();
    }

    /** Devuelve el cliente con ese DNI o null si no existe (lo usa también el módulo de reservas). */
    public Cliente buscarCliente(String dni) {
        if (dni == null || dni.isBlank()) {
            return null;
        }
        return clienteDAO.buscarPorDni(dni);
    }

    public List<Cliente> buscarPorApellidos(String texto) {
        Validador.validarTextoObligatorio(texto, "El apellido a buscar", Validador.MAX_NOMBRE);
        return clienteDAO.buscarPorApellidos(texto);
    }

    public Cliente buscarPorEmail(String email) {
        return clienteDAO.buscarPorEmail(Validador.validarEmail(email));
    }

    // ********* Editar *********

    /**
     * @param dniActual DNI que tiene ahora el cliente, para encontrarlo
     * @param nuevoDni  DNI que tendrá después (puede ser el mismo)
     */
    public void editarCliente(String dniActual, String nuevoDni, String nombre, String apellido1,
                              String apellido2, int telefono, String email) throws ClienteDuplicadoException {
        Cliente existente = obtenerClienteObligatorio(dniActual);
        Cliente datosNuevos = construirCliente(nombre, apellido1, apellido2, nuevoDni, telefono, email);

        // Si cambia el DNI, el nuevo no puede pertenecer a otro cliente
        if (!datosNuevos.getDni().equals(existente.getDni())
                && clienteDAO.buscarPorDni(datosNuevos.getDni()) != null) {
            throw new ClienteDuplicadoException("Ya existe otro cliente con DNI " + datosNuevos.getDni() + ".");
        }
        comprobarEmailLibre(datosNuevos.getEmail(), existente.getDni());

        try {
            clienteDAO.actualizar(existente.getDni(), datosNuevos);
        } catch (RestriccionVioladaException e) {
            throw new ClienteDuplicadoException("Ya existe otro cliente con ese DNI o email.");
        }
    }

    // ********* Eliminar *********

    public void eliminarCliente(String dni) throws ClienteConReservaException {
        Cliente cliente = obtenerClienteObligatorio(dni);

        if (clienteDAO.tieneReservas(cliente.getDni())) {
            throw new ClienteConReservaException("No se puede eliminar el cliente con DNI " + cliente.getDni()
                    + " porque tiene reservas asociadas.");
        }
        try {
            clienteDAO.eliminar(cliente.getDni());
        } catch (RestriccionVioladaException e) {
            // La clave foránea de reservas impide el borrado
            throw new ClienteConReservaException("No se puede eliminar el cliente con DNI " + cliente.getDni()
                    + " porque tiene reservas asociadas.");
        }
    }

    // ********* Auxiliares (privados) *********

    /** Valida todos los datos y devuelve un Cliente con los valores ya normalizados. */
    private Cliente construirCliente(String nombre, String apellido1, String apellido2,
                                     String dni, int telefono, String email) {
        return new Cliente(
                Validador.validarTextoObligatorio(nombre, "El nombre", Validador.MAX_NOMBRE),
                Validador.validarTextoObligatorio(apellido1, "El primer apellido", Validador.MAX_NOMBRE),
                Validador.validarTextoOpcional(apellido2, "El segundo apellido", Validador.MAX_NOMBRE),
                Validador.validarDni(dni),
                Validador.validarTelefono(telefono),
                Validador.validarEmail(email));
    }

    /** El email no puede estar usado por otro cliente. dniPropio es null al crear un cliente nuevo. */
    private void comprobarEmailLibre(String email, String dniPropio) throws ClienteDuplicadoException {
        Cliente conEseEmail = clienteDAO.buscarPorEmail(email);
        if (conEseEmail != null && !conEseEmail.getDni().equalsIgnoreCase(dniPropio)) {
            throw new ClienteDuplicadoException("El email " + email + " ya está registrado por otro cliente.");
        }
    }

    private Cliente obtenerClienteObligatorio(String dni) {
        Cliente cliente = buscarCliente(dni);
        if (cliente == null) {
            throw new EntidadNoEncontradaException("No existe ningún cliente con DNI " + dni + ".");
        }
        return cliente;
    }

    // ********************************************* Menú (conexión con la vista) *********************************************

    public void gestionarMenu() {
        int opcion;
        do {
            opcion = vista.mostrarMenu();
            switch (opcion) {
                case 1 -> ejecutar(this::registrarDesdeVista);
                case 2 -> ejecutar(this::buscarPorDniDesdeVista);
                case 3 -> ejecutar(this::buscarPorApellidosDesdeVista);
                case 4 -> ejecutar(this::buscarPorEmailDesdeVista);
                case 5 -> ejecutar(this::listarDesdeVista);
                case 6 -> ejecutar(this::modificarDesdeVista);
                case 7 -> ejecutar(this::eliminarDesdeVista);
                case 0 -> vista.mostrarMensaje("Volviendo al menú principal...");
                default -> vista.mostrarError("Opción no válida. Introduce un número del 0 al 7.");
            }
        } while (opcion != 0);
    }

    /** Acción del menú que puede lanzar las excepciones de negocio. */
    @FunctionalInterface
    private interface AccionMenu {
        void ejecutar() throws ClienteDuplicadoException, ClienteConReservaException;
    }

    /**
     * Ejecuta una opción del menú y muestra cualquier error al usuario,
     * de modo que la aplicación nunca se cierra por un dato incorrecto o un fallo de la base de datos.
     */
    private void ejecutar(AccionMenu accion) {
        try {
            accion.ejecutar();
        } catch (ClienteDuplicadoException | ClienteConReservaException e) {
            vista.mostrarError(e.getMessage());
        } catch (EntidadNoEncontradaException | IllegalArgumentException e) {
            // IllegalArgumentException incluye ValidacionException (datos con formato incorrecto)
            vista.mostrarError(e.getMessage());
        } catch (PersistenciaException e) {
            vista.mostrarError("No se ha podido completar la operación en la base de datos. " + e.getMessage());
        } catch (RuntimeException e) {
            vista.mostrarError("Error inesperado: " + e.getMessage());
        }
    }

    private void registrarDesdeVista() throws ClienteDuplicadoException {
        String dni = vista.pedirDNI();
        String nombre = vista.pedirNombre();
        String apellido1 = vista.pedirApellido1();
        String apellido2 = vista.pedirApellido2();
        int telefono = Validador.validarTelefono(vista.pedirTelefono());
        String email = vista.pedirEmail();

        crearCliente(nombre, apellido1, apellido2, dni, telefono, email);
        vista.mostrarMensaje("Cliente registrado correctamente.");
    }

    private void buscarPorDniDesdeVista() {
        String dni = vista.pedirDNI();
        Cliente cliente = buscarCliente(dni);
        if (cliente == null) {
            vista.mostrarError("No existe ningún cliente con DNI " + dni + ".");
        } else {
            vista.mostrarDetalleCliente(cliente);
        }
    }

    private void buscarPorApellidosDesdeVista() {
        vista.mostrarListaClientes(buscarPorApellidos(vista.pedirTextoApellidos()));
    }

    private void buscarPorEmailDesdeVista() {
        Cliente cliente = buscarPorEmail(vista.pedirEmail());
        if (cliente == null) {
            vista.mostrarError("No existe ningún cliente con ese email.");
        } else {
            vista.mostrarDetalleCliente(cliente);
        }
    }

    private void listarDesdeVista() {
        vista.mostrarListaClientes(listarClientes());
    }

    private void modificarDesdeVista() throws ClienteDuplicadoException {
        Cliente cliente = obtenerClienteObligatorio(vista.pedirDNI());

        vista.mostrarDetalleCliente(cliente);
        vista.mostrarMensaje("Escribe los datos nuevos (pulsa Enter para mantener el valor actual).");

        String nuevoDni = vista.pedirConValorActual("DNI", cliente.getDni());
        String nombre = vista.pedirConValorActual("Nombre", cliente.getNombre());
        String apellido1 = vista.pedirConValorActual("Primer apellido", cliente.getApellido1());
        String apellido2 = vista.pedirConValorActual("Segundo apellido", cliente.getApellido2());
        int telefono = Validador.validarTelefono(vista.pedirConValorActual("Teléfono", cliente.getTelefono()));
        String email = vista.pedirConValorActual("Email", cliente.getEmail());

        editarCliente(cliente.getDni(), nuevoDni, nombre, apellido1, apellido2, telefono, email);
        vista.mostrarMensaje("Cliente modificado correctamente.");
    }

    private void eliminarDesdeVista() throws ClienteConReservaException {
        Cliente cliente = obtenerClienteObligatorio(vista.pedirDNI());
        vista.mostrarDetalleCliente(cliente);

        if (vista.confirmar("¿Seguro que quieres eliminar este cliente?")) {
            eliminarCliente(cliente.getDni());
            vista.mostrarMensaje("Cliente eliminado correctamente.");
        } else {
            vista.mostrarMensaje("Operación cancelada.");
        }
    }
}
