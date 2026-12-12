package RoomServDev.view.controller;

import java.util.List;

import RoomServDev.controller.ControladorClientes;
import RoomServDev.controller.ControladorHabitaciones;
import RoomServDev.controller.ControladorHoteles;
import RoomServDev.controller.ControladorReservas;
import RoomServDev.model.Cliente;
import RoomServDev.model.ClienteConReservaException;
import RoomServDev.model.ClienteDuplicadoException;
import RoomServDev.model.EntidadNoEncontradaException;
import RoomServDev.model.PersistenciaException;
import RoomServDev.model.ValidacionException;
import RoomServDev.util.AlertUtils;
import RoomServDev.util.Validador;
import RoomServDev.view.VistaControlable;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

public class ClienteViewController implements VistaControlable {
    private static final String CRITERIO_DNI = "DNI";
    private static final String CRITERIO_APELLIDOS = "Apellidos";
    private static final String CRITERIO_EMAIL = "Email";

    @FXML
    private ComboBox<String> criterioBusqueda;
    @FXML
    private TextField campoBusqueda;
    @FXML
    private Label etiquetaEstado;
    @FXML
    private TableView<Cliente> tablaClientes;
    @FXML
    private Label tituloFormulario;
    @FXML
    private TextField campoNombre;
    @FXML
    private TextField campoApellido1;
    @FXML
    private TextField campoApellido2;
    @FXML
    private TextField campoDni;
    @FXML
    private TextField campoTelefono;
    @FXML
    private TextField campoEmail;
    @FXML
    private Button botonRegistrar;
    @FXML
    private Button botonModificar;
    @FXML
    private Button botonEliminar;

    private final ObservableList<Cliente> clientes = FXCollections.observableArrayList();

    private ControladorClientes controladorClientes;

    // Cliente no tiene ID interno: se conserva su clave original, nunca el texto editable.
    private String dniOriginal;

    @FXML
    private void initialize() {
        criterioBusqueda.setItems(FXCollections.observableArrayList(
                CRITERIO_DNI, CRITERIO_APELLIDOS, CRITERIO_EMAIL));
        criterioBusqueda.setValue(CRITERIO_APELLIDOS);
        criterioBusqueda.valueProperty().addListener((obs, anterior, criterio) -> actualizarPromptBusqueda(criterio));
        actualizarPromptBusqueda(CRITERIO_APELLIDOS);

        tablaClientes.setItems(clientes);
        tablaClientes.setColumnResizePolicy(TableView.UNCONSTRAINED_RESIZE_POLICY);
        tablaClientes.getSelectionModel().selectedItemProperty().addListener((obs, anterior, cliente) -> {
            if (cliente != null) {
                cargarEnFormulario(cliente);
            } else if (dniOriginal != null) {
                limpiarFormulario();
            }
            actualizarAcciones();
        });

        for (TextField campo : camposFormulario()) {
            campo.textProperty().addListener((obs, anterior, actual) -> campo.getStyleClass().remove("field-error"));
        }
        actualizarAcciones();
    }

    @Override
    public void setControladores(ControladorClientes clientes,
            ControladorHoteles hoteles,
            ControladorHabitaciones habitaciones,
            ControladorReservas reservas) {
        this.controladorClientes = clientes;
        actualizarAcciones();
        listarTodos();
    }

    @FXML
    private void registrar() {
        if (!controladorListo() || !formularioEsAlta()) {
            return;
        }
        DatosFormulario datos = leerFormulario();
        if (datos == null) {
            return;
        }
        try {
            controladorClientes.crearCliente(
                    datos.nombre(), datos.apellido1(), datos.apellido2(), datos.dni(),
                    datos.telefono(), datos.email());
        } catch (ClienteDuplicadoException e) {
            notificarError("Cliente duplicado", e.getMessage());
            return;
        } catch (RuntimeException e) {
            notificarFallo(e);
            return;
        }
        finalizarOperacion("Cliente registrado", "El cliente se ha dado de alta correctamente.", null);
    }

    @FXML
    private void modificar() {
        if (!controladorListo()) {
            return;
        }
        if (dniOriginal == null || tablaClientes.getSelectionModel().getSelectedItem() == null) {
            AlertUtils.mostrarAdvertencia("Sin selección", "Selecciona un cliente de la tabla para modificarlo.");
            return;
        }
        DatosFormulario datos = leerFormulario();
        if (datos == null) {
            return;
        }
        try {
            controladorClientes.editarCliente(
                    dniOriginal, datos.dni(), datos.nombre(), datos.apellido1(), datos.apellido2(),
                    datos.telefono(), datos.email());
        } catch (ClienteDuplicadoException e) {
            notificarError("Cliente duplicado", e.getMessage());
            return;
        } catch (RuntimeException e) {
            notificarFallo(e);
            return;
        }
        finalizarOperacion("Cliente modificado", "Los datos del cliente se han actualizado correctamente.", datos.dni());
    }

    @FXML
    private void eliminar() {
        if (!controladorListo()) {
            return;
        }
        Cliente seleccionado = tablaClientes.getSelectionModel().getSelectedItem();
        if (seleccionado == null) {
            AlertUtils.mostrarAdvertencia("Sin selección", "Selecciona un cliente para eliminarlo.");
            return;
        }
        boolean confirmado = AlertUtils.mostrarConfirmacion("Eliminar cliente", "¿Seguro que quieres eliminar a " +
                seleccionado.getNombreCompleto() + " (" + seleccionado.getDni() + ")?");
        if (!confirmado) {
            mostrarEstado("Eliminación cancelada", false);
            return;
        }
        try {
            controladorClientes.eliminarCliente(seleccionado.getDni());
        } catch (ClienteConReservaException e) {
            notificarError("No se puede eliminar", e.getMessage());
            return;
        } catch (RuntimeException e) {
            notificarFallo(e);
            return;
        }
        finalizarOperacion("Cliente eliminado", "El cliente se ha eliminado correctamente.", null);
    }

    @FXML
    private void buscar() {
        if (!controladorListo()) {
            return;
        }
        String criterio = criterioBusqueda.getValue();
        String texto = texto(campoBusqueda);
        if (criterio == null) {
            AlertUtils.mostrarAdvertencia("Búsqueda", "Elige un criterio de búsqueda.");
            return;
        }
        if (texto.isEmpty()) {
            AlertUtils.mostrarAdvertencia("Búsqueda vacía",
                    "Escribe un DNI, un apellido o un email para buscar.");
            campoBusqueda.requestFocus();
            return;
        }
        try {
            switch (criterio) {
                case CRITERIO_DNI -> buscarPorDni(texto);
                case CRITERIO_EMAIL -> buscarPorEmail(texto);
                case CRITERIO_APELLIDOS -> buscarPorApellidos(texto);
                default -> AlertUtils.mostrarAdvertencia("Búsqueda", "Criterio de búsqueda no válido.");
            }
        } catch (RuntimeException e) {
            notificarFallo(e);
        }
    }

    @FXML
    private void listarTodos() {
        if (!controladorListo()) {
            return;
        }
        try {
            recargarListado();
        } catch (RuntimeException e) {
            notificarFallo(e);
        }
    }

    private void recargarListado() {
        mostrarResultados(controladorClientes.listarClientes());
    }

    private void finalizarOperacion(String titulo, String mensaje, String dniActualizado) {
        limpiarFormulario();
        try {
            recargarListado();
            if (dniActualizado != null) {
                seleccionarPorDni(dniActualizado);
            }
        } catch (RuntimeException e) {
            limpiarFormulario();
            clientes.clear();
            notificarError("Operación realizada; listado sin actualizar", mensaje
                    + " No se pudo actualizar el listado. Pulsa Listar todos. "
                    + (e.getMessage() == null ? "Se ha producido un error inesperado." : e.getMessage()));
            return;
        }
        notificarExito(titulo, mensaje + " Listado actualizado.");
    }

    @FXML
    private void limpiarFormulario() {
        for (TextField campo : camposFormulario()) {
            campo.clear();
            campo.getStyleClass().remove("field-error");
        }
        dniOriginal = null;
        tituloFormulario.setText("Alta de cliente");
        tablaClientes.getSelectionModel().clearSelection();
        actualizarAcciones();
    }

    private void buscarPorDni(String dni) {
        if (!Validador.esDniValido(dni)) {
            AlertUtils.mostrarError("DNI no válido",
                    "El DNI debe tener 8 números y una letra (por ejemplo, 12345678A).");
            campoBusqueda.requestFocus();
            return;
        }
        Cliente cliente = controladorClientes.buscarCliente(Validador.validarDni(dni));
        if (cliente == null) {
            mostrarResultados(List.of());
            mostrarEstado("Sin resultados para el DNI indicado.", true);
            AlertUtils.mostrarAdvertencia("Sin resultados", "No existe ningún cliente con ese DNI.");
            return;
        }
        mostrarResultados(List.of(cliente));
    }

    private void buscarPorEmail(String email) {
        if (!Validador.esEmailValido(email)) {
            AlertUtils.mostrarError("Email no válido",
                    "El correo electrónico no tiene un formato válido (por ejemplo, nombre@dominio.com).");
            campoBusqueda.requestFocus();
            return;
        }
        Cliente cliente = controladorClientes.buscarPorEmail(email);
        if (cliente == null) {
            mostrarResultados(List.of());
            mostrarEstado("Sin resultados para el email indicado.", true);
            AlertUtils.mostrarAdvertencia("Sin resultados", "No existe ningún cliente con ese email.");
            return;
        }
        mostrarResultados(List.of(cliente));
    }

    private void buscarPorApellidos(String apellidos) {
        List<Cliente> encontrados = controladorClientes.buscarPorApellidos(apellidos);
        mostrarResultados(encontrados);
        if (encontrados.isEmpty()) {
            mostrarEstado("Sin resultados para el apellido indicado.", true);
            AlertUtils.mostrarAdvertencia("Sin resultados", "No hay clientes con ese apellido.");
        }
    }

    private void mostrarResultados(List<Cliente> lista) {
        String dniSeleccionado = dniOriginal;
        limpiarFormulario();
        clientes.setAll(lista);
        if (dniSeleccionado != null) {
            seleccionarPorDni(dniSeleccionado);
        }
        if (lista.isEmpty()) {
            mostrarEstado("No hay clientes para mostrar.", false);
        } else {
            mostrarEstado("Se muestran " + lista.size()
                    + (lista.size() == 1 ? " cliente." : " clientes."), false);
        }
    }

    private void actualizarAcciones() {
        boolean listo = controladorClientes != null;
        boolean editando = dniOriginal != null && tablaClientes.getSelectionModel().getSelectedItem() != null;
        botonRegistrar.setDisable(!listo || editando);
        botonModificar.setDisable(!listo || !editando);
        botonEliminar.setDisable(!listo || !editando);
    }

    private DatosFormulario leerFormulario() {
        limpiarMarcas();

        String nombre = texto(campoNombre);
        String apellido1 = texto(campoApellido1);
        String apellido2 = texto(campoApellido2);
        String dni = texto(campoDni);
        String telefono = texto(campoTelefono);
        String email = texto(campoEmail);

        if (nombre.isEmpty()) {
            return rechazar("Datos incompletos", "El nombre es obligatorio.", campoNombre);
        }
        if (apellido1.isEmpty()) {
            return rechazar("Datos incompletos", "El primer apellido es obligatorio.", campoApellido1);
        }
        if (dni.isEmpty()) {
            return rechazar("Datos incompletos", "El DNI es obligatorio.", campoDni);
        }
        if (!Validador.esDniValido(dni)) {
            return rechazar("DNI no válido",
                    "El DNI debe tener 8 números y una letra (por ejemplo, 12345678A).", campoDni);
        }
        if (telefono.isEmpty()) {
            return rechazar("Datos incompletos", "El teléfono es obligatorio.", campoTelefono);
        }
        if (email.isEmpty()) {
            return rechazar("Datos incompletos", "El email es obligatorio.", campoEmail);
        }
        if (!Validador.esEmailValido(email)) {
            return rechazar("Email no válido",
                    "El correo electrónico no tiene un formato válido (por ejemplo, nombre@dominio.com).",
                    campoEmail);
        }

        try {
            int telefonoNumero = Validador.validarTelefono(telefono);
            return new DatosFormulario(
                    Validador.validarTextoObligatorio(nombre, "El nombre", Validador.MAX_NOMBRE),
                    Validador.validarTextoObligatorio(apellido1, "El primer apellido", Validador.MAX_NOMBRE),
                    Validador.validarTextoOpcional(apellido2, "El segundo apellido", Validador.MAX_NOMBRE),
                    Validador.validarDni(dni),
                    telefonoNumero,
                    Validador.validarEmail(email));
        } catch (ValidacionException e) {
            TextField campo = campoDelMensaje(e.getMessage());
            if (campo != null) {
                marcarError(campo);
            }
            notificarError("Datos no válidos", e.getMessage());
            if (campo != null) {
                campo.requestFocus();
            }
            return null;
        }
    }

    private DatosFormulario rechazar(String titulo, String mensaje, TextField campo) {
        marcarError(campo);
        notificarError(titulo, mensaje);
        campo.requestFocus();
        return null;
    }

    private boolean formularioEsAlta() {
        if (dniOriginal == null) {
            return true;
        }
        AlertUtils.mostrarAdvertencia("Alta de cliente",
                "El formulario tiene un cliente ya existente. Pulsa Limpiar para registrar uno nuevo, "
                        + "o Modificar para guardar los cambios.");
        return false;
    }

    private void cargarEnFormulario(Cliente cliente) {
        campoNombre.setText(cliente.getNombre());
        campoApellido1.setText(cliente.getApellido1());
        campoApellido2.setText(cliente.getApellido2() == null ? "" : cliente.getApellido2());
        campoDni.setText(cliente.getDni());
        campoTelefono.setText(String.valueOf(cliente.getTelefono()));
        campoEmail.setText(cliente.getEmail());
        dniOriginal = cliente.getDni();
        tituloFormulario.setText("Datos del cliente");
        limpiarMarcas();
    }

    private void seleccionarPorDni(String dni) {
        for (Cliente cliente : clientes) {
            if (cliente.getDni().equalsIgnoreCase(dni)) {
                tablaClientes.getSelectionModel().select(cliente);
                tablaClientes.scrollTo(cliente);
                return;
            }
        }
    }

    private void actualizarPromptBusqueda(String criterio) {
        String prompt = switch (criterio == null ? "" : criterio) {
            case CRITERIO_DNI -> "Ejemplo: 12345678A";
            case CRITERIO_EMAIL -> "Ejemplo: nombre@dominio.com";
            case CRITERIO_APELLIDOS -> "Apellido o parte del apellido";
            default -> "Texto a buscar";
        };
        campoBusqueda.setPromptText(prompt);
    }

    private boolean controladorListo() {
        if (controladorClientes != null) {
            return true;
        }
        AlertUtils.mostrarError("Error", "El módulo de clientes no está inicializado.");
        return false;
    }

    private void notificarExito(String titulo, String mensaje) {
        mostrarEstado(mensaje, false);
        AlertUtils.mostrarInfo(titulo, mensaje);
    }

    private void notificarError(String titulo, String mensaje) {
        mostrarEstado(mensaje, true);
        AlertUtils.mostrarError(titulo, mensaje);
    }

    private void notificarFallo(RuntimeException e) {
        if (e instanceof ValidacionException || e instanceof EntidadNoEncontradaException) {
            notificarError("No se ha podido completar", e.getMessage());
        } else if (e instanceof PersistenciaException) {
            notificarError("Error de base de datos",
                    "No se ha podido completar la operación en la base de datos. " + e.getMessage());
        } else {
            notificarError("Error inesperado", e.getMessage() == null
                    ? "Se ha producido un error inesperado."
                    : e.getMessage());
        }
    }

    private void mostrarEstado(String mensaje, boolean error) {
        etiquetaEstado.setText(mensaje);
        etiquetaEstado.getStyleClass().removeAll("status-ok", "status-error");
        etiquetaEstado.getStyleClass().add(error ? "status-error" : "status-ok");
    }

    private void marcarError(TextField campo) {
        if (!campo.getStyleClass().contains("field-error")) {
            campo.getStyleClass().add("field-error");
        }
        campo.requestFocus();
    }

    private void limpiarMarcas() {
        for (TextField campo : camposFormulario()) {
            campo.getStyleClass().remove("field-error");
        }
    }

    private TextField campoDelMensaje(String mensaje) {
        String textoMensaje = mensaje == null ? "" : mensaje.toLowerCase();
        if (textoMensaje.contains("dni")) {
            return campoDni;
        }
        if (textoMensaje.contains("correo") || textoMensaje.contains("email")) {
            return campoEmail;
        }
        if (textoMensaje.contains("teléfono") || textoMensaje.contains("telefono")) {
            return campoTelefono;
        }
        if (textoMensaje.contains("segundo apellido")) {
            return campoApellido2;
        }
        if (textoMensaje.contains("primer apellido")) {
            return campoApellido1;
        }
        if (textoMensaje.contains("nombre")) {
            return campoNombre;
        }
        return null;
    }

    private List<TextField> camposFormulario() {
        return List.of(campoNombre, campoApellido1, campoApellido2, campoDni, campoTelefono, campoEmail);
    }

    private static String texto(TextField campo) {
        return campo.getText() == null ? "" : campo.getText().trim();
    }

    private record DatosFormulario(String nombre, String apellido1, String apellido2,
            String dni, int telefono, String email) {
    }
}
