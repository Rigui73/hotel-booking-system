package RoomServDev.view.controller;

import RoomServDev.controller.ControladorClientes;
import RoomServDev.controller.ControladorHabitaciones;
import RoomServDev.controller.ControladorHoteles;
import RoomServDev.controller.ControladorReservas;
import RoomServDev.model.Hotel;
import RoomServDev.model.HotelConReservaException;
import RoomServDev.model.HotelDuplicadoException;
import RoomServDev.model.PersistenciaException;
import RoomServDev.util.AlertUtils;
import RoomServDev.view.VistaControlable;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import java.util.List;

public class HotelViewController implements VistaControlable {
    private static final String TODOS = "Todos los hoteles";
    private static final String NOMBRE = "Nombre";
    private static final String CIUDAD = "Ciudad";
    private static final String OPERATIVOS = "Con habitaciones operativas";

    @FXML private ComboBox<String> criterioBusqueda;
    @FXML private TextField campoBusqueda;
    @FXML private Label etiquetaEstado;
    @FXML private TableView<Hotel> tablaHoteles;
    @FXML private Label tituloFormulario;
    @FXML private TextField campoNombre;
    @FXML private TextField campoDireccion;
    @FXML private TextField campoCiudad;
    @FXML private TextField campoTelefono;
    @FXML private Button botonRegistrar;
    @FXML private Button botonModificar;
    @FXML private Button botonEliminar;

    private final ObservableList<Hotel> hoteles = FXCollections.observableArrayList();
    private ControladorHoteles controladorHoteles;

    @FXML
    private void initialize() {
        criterioBusqueda.setItems(FXCollections.observableArrayList(TODOS, NOMBRE, CIUDAD, OPERATIVOS));
        criterioBusqueda.valueProperty().addListener((obs, anterior, actual) -> actualizarBusqueda());
        criterioBusqueda.setValue(TODOS);
        tablaHoteles.setItems(hoteles);
        tablaHoteles.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        tablaHoteles.getSelectionModel().selectedItemProperty().addListener((obs, anterior, actual) -> {
            if (actual == null) {
                vaciarFormulario();
            } else {
                cargarFormulario(actual);
            }
            actualizarAcciones();
        });
        for (TextField campo : camposFormulario()) {
            campo.textProperty().addListener((obs, anterior, actual) -> campo.getStyleClass().remove("field-error"));
        }
        actualizarAcciones();
    }

    @Override
    public void setControladores(ControladorClientes clientes, ControladorHoteles hoteles,
                                 ControladorHabitaciones habitaciones, ControladorReservas reservas) {
        controladorHoteles = hoteles;
        actualizarAcciones();
        actualizarListado();
    }

    private void actualizarBusqueda() {
        String criterio = criterioBusqueda.getValue();
        boolean necesitaTexto = NOMBRE.equals(criterio) || CIUDAD.equals(criterio);
        campoBusqueda.setDisable(!necesitaTexto);
        campoBusqueda.clear();
        campoBusqueda.setPromptText(NOMBRE.equals(criterio) ? "Nombre completo del hotel"
                : CIUDAD.equals(criterio) ? "Ciudad completa" : "No se necesita texto");
    }

    @FXML
    private void buscar() {
        if (!controladorListo()) return;
        String criterio = criterioBusqueda.getValue();
        String texto = texto(campoBusqueda);
        if ((NOMBRE.equals(criterio) || CIUDAD.equals(criterio)) && texto.isEmpty()) {
            AlertUtils.mostrarAdvertencia("Búsqueda vacía", "Escribe el nombre o la ciudad que quieres buscar.");
            campoBusqueda.requestFocus();
            return;
        }
        try {
            List<Hotel> resultados;
            if (NOMBRE.equals(criterio)) {
                Hotel hotel = controladorHoteles.buscarHotel(texto);
                resultados = hotel == null ? List.of() : List.of(hotel);
            } else if (CIUDAD.equals(criterio)) {
                resultados = controladorHoteles.listarHotelesPorCiudad(texto);
            } else if (OPERATIVOS.equals(criterio)) {
                resultados = controladorHoteles.listarHotelesConDisponibilidad();
            } else {
                resultados = controladorHoteles.listarHoteles();
            }
            mostrarResultados(resultados);
        } catch (RuntimeException e) {
            notificarFallo(e);
        }
    }

    @FXML
    private void actualizarListado() {
        if (!controladorListo()) return;
        try {
            recargarListado();
        } catch (RuntimeException e) {
            notificarFallo(e);
        }
    }

    private void recargarListado() {
        List<Hotel> resultados = controladorHoteles.listarHoteles();
        criterioBusqueda.setValue(TODOS);
        campoBusqueda.clear();
        mostrarResultados(resultados);
    }

    private void mostrarResultados(List<Hotel> resultados) {
        limpiarFormulario();
        hoteles.setAll(resultados);
        mostrarEstado(resultados.isEmpty() ? "No hay hoteles para mostrar."
                : "Se muestran " + resultados.size() + (resultados.size() == 1 ? " hotel." : " hoteles."), false);
    }

    @FXML
    private void registrar() {
        if (!controladorListo() || seleccionado() != null) return;
        if (!validarFormulario()) return;
        try {
            controladorHoteles.crearHotel(texto(campoNombre), texto(campoDireccion), texto(campoCiudad),
                    Integer.parseInt(texto(campoTelefono)));
        } catch (HotelDuplicadoException e) {
            mostrarError("Hotel duplicado", e.getMessage());
            return;
        } catch (RuntimeException e) {
            notificarFallo(e);
            return;
        }
        finalizarOperacion("Hotel registrado correctamente.");
    }

    @FXML
    private void modificar() {
        if (!controladorListo()) return;
        Hotel hotel = seleccionado();
        if (hotel == null || !validarFormulario()) return;
        try {
            controladorHoteles.editarHotel(hotel.getNombre(), texto(campoDireccion), texto(campoCiudad),
                    Integer.parseInt(texto(campoTelefono)));
        } catch (RuntimeException e) {
            notificarFallo(e);
            return;
        }
        finalizarOperacion("Hotel modificado correctamente.");
    }

    @FXML
    private void eliminar() {
        if (!controladorListo()) return;
        Hotel hotel = seleccionado();
        if (hotel == null) return;
        if (!AlertUtils.mostrarConfirmacion("Eliminar hotel",
                "¿Seguro que quieres eliminar el hotel " + hotel.getNombre() + "?")) return;
        try {
            controladorHoteles.eliminarHotel(hotel.getNombre());
        } catch (HotelConReservaException e) {
            mostrarError("No se puede eliminar", e.getMessage());
            return;
        } catch (RuntimeException e) {
            notificarFallo(e);
            return;
        }
        finalizarOperacion("Hotel eliminado correctamente.");
    }

    private void finalizarOperacion(String mensaje) {
        limpiarFormulario();
        try {
            recargarListado();
        } catch (RuntimeException e) {
            // La escritura ya terminó: un fallo de consulta no significa que deba repetirse.
            hoteles.clear();
            mostrarError("Listado sin actualizar", mensaje
                    + " No se pudo actualizar el listado. Pulsa Listar todos. " + detalle(e));
            return;
        }
        mostrarEstado(mensaje, false);
        AlertUtils.mostrarInfo("Operación realizada", mensaje);
    }

    private boolean validarFormulario() {
        limpiarMarcas();
        if (!validarTexto(campoNombre, "El nombre", 100)) return false;
        if (!validarTexto(campoDireccion, "La dirección", 200)) return false;
        if (!validarTexto(campoCiudad, "La ciudad", 100)) return false;
        if (!texto(campoTelefono).matches("[1-9][0-9]{8}")) {
            return rechazar(campoTelefono, "El teléfono debe tener nueve cifras y no empezar por cero.");
        }
        return true;
    }

    private boolean validarTexto(TextField campo, String nombre, int maximo) {
        String valor = texto(campo);
        if (valor.isEmpty()) return rechazar(campo, nombre + " es obligatorio.");
        if (valor.length() > maximo) return rechazar(campo, nombre + " no puede superar " + maximo + " caracteres.");
        return true;
    }

    private boolean rechazar(TextField campo, String mensaje) {
        campo.getStyleClass().add("field-error");
        mostrarError("Datos no válidos", mensaje);
        campo.requestFocus();
        return false;
    }

    private void cargarFormulario(Hotel hotel) {
        campoNombre.setText(hotel.getNombre());
        campoDireccion.setText(hotel.getDireccion());
        campoCiudad.setText(hotel.getCiudad());
        campoTelefono.setText(String.valueOf(hotel.getTelefono()));
        tituloFormulario.setText("Datos del hotel");
        limpiarMarcas();
    }

    @FXML
    private void limpiarFormulario() {
        tablaHoteles.getSelectionModel().clearSelection();
        vaciarFormulario();
        actualizarAcciones();
    }

    private void vaciarFormulario() {
        for (TextField campo : camposFormulario()) campo.clear();
        limpiarMarcas();
        tituloFormulario.setText("Alta de hotel");
    }

    private void actualizarAcciones() {
        boolean haySeleccion = seleccionado() != null;
        campoNombre.setEditable(!haySeleccion);
        botonRegistrar.setDisable(controladorHoteles == null || haySeleccion);
        botonModificar.setDisable(controladorHoteles == null || !haySeleccion);
        botonEliminar.setDisable(controladorHoteles == null || !haySeleccion);
    }

    private Hotel seleccionado() {
        return tablaHoteles.getSelectionModel().getSelectedItem();
    }

    private List<TextField> camposFormulario() {
        return List.of(campoNombre, campoDireccion, campoCiudad, campoTelefono);
    }

    private void limpiarMarcas() {
        for (TextField campo : camposFormulario()) campo.getStyleClass().remove("field-error");
    }

    private boolean controladorListo() {
        if (controladorHoteles != null) return true;
        mostrarError("Error", "El módulo de hoteles no está inicializado.");
        return false;
    }

    private void notificarFallo(RuntimeException e) {
        mostrarError(e instanceof PersistenciaException ? "Error de persistencia"
                : e instanceof IllegalArgumentException || e instanceof IllegalStateException
                ? "No se ha podido completar" : "Error inesperado", detalle(e));
    }

    private static String detalle(RuntimeException e) {
        return e.getMessage() == null ? "Se ha producido un error inesperado." : e.getMessage();
    }

    private void mostrarError(String titulo, String mensaje) {
        mostrarEstado(mensaje, true);
        AlertUtils.mostrarError(titulo, mensaje);
    }

    private void mostrarEstado(String mensaje, boolean error) {
        etiquetaEstado.setText(mensaje);
        etiquetaEstado.getStyleClass().removeAll("status-ok", "status-error");
        etiquetaEstado.getStyleClass().add(error ? "status-error" : "status-ok");
    }

    private static String texto(TextField campo) {
        return campo.getText() == null ? "" : campo.getText().trim();
    }
}
