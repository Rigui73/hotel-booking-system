package RoomServDev.view.controller;

import RoomServDev.controller.ControladorClientes;
import RoomServDev.controller.ControladorHabitaciones;
import RoomServDev.controller.ControladorHoteles;
import RoomServDev.controller.ControladorReservas;
import RoomServDev.model.Cliente;
import RoomServDev.model.Habitacion;
import RoomServDev.model.Hotel;
import RoomServDev.model.PersistenciaException;
import RoomServDev.model.Reserva;
import RoomServDev.model.ReservaSolapadaException;
import RoomServDev.util.AlertUtils;
import RoomServDev.util.Validador;
import RoomServDev.view.VistaControlable;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.util.StringConverter;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.function.Function;

public class ReservaViewController implements VistaControlable {
    private static final String TODAS = "Todas las reservas";
    private static final String CLIENTE = "Por cliente";
    private static final String HOTEL = "Activas por hotel";
    private static final String ID = "Por ID";

    @FXML private ComboBox<String> criterioBusqueda;
    @FXML private ComboBox<Cliente> clienteBusqueda;
    @FXML private ComboBox<Hotel> hotelBusqueda;
    @FXML private TextField idBusqueda;
    @FXML private Label etiquetaEstado;
    @FXML private TableView<Reserva> tablaReservas;
    @FXML private TableColumn<Reserva, String> columnaCliente;
    @FXML private TableColumn<Reserva, String> columnaNoches;
    @FXML private TableColumn<Reserva, String> columnaEstado;
    @FXML private Label tituloFormulario;
    @FXML private ComboBox<Cliente> campoCliente;
    @FXML private ComboBox<Hotel> campoHotel;
    @FXML private ComboBox<Habitacion> campoHabitacion;
    @FXML private DatePicker campoEntrada;
    @FXML private DatePicker campoSalida;
    @FXML private TextField campoHuespedes;
    @FXML private Label etiquetaNoches;
    @FXML private Label etiquetaImporte;
    @FXML private Label estadoReserva;
    @FXML private Button botonRegistrar;
    @FXML private Button botonModificar;
    @FXML private Button botonCancelar;
    @FXML private Button botonEliminar;

    private final ObservableList<Reserva> reservas = FXCollections.observableArrayList();
    private ControladorClientes controladorClientes;
    private ControladorHoteles controladorHoteles;
    private ControladorHabitaciones controladorHabitaciones;
    private ControladorReservas controladorReservas;
    private Reserva reservaSeleccionada;
    private boolean cargandoFormulario;

    @FXML
    private void initialize() {
        configurarCombo(campoCliente, c -> c.getNombreCompleto() + " (" + c.getDni() + ")");
        configurarCombo(clienteBusqueda, c -> c.getNombreCompleto() + " (" + c.getDni() + ")");
        configurarCombo(campoHotel, Hotel::getNombre);
        configurarCombo(hotelBusqueda, Hotel::getNombre);
        configurarCombo(campoHabitacion, h -> h.getNumHabitacion() + " · " + h.getCategoria()
                + " · " + h.getCapacidad() + " huéspedes · " + h.getPrecioNoche() + " €/noche"
                + (h.isDisponible() ? "" : " · Fuera de servicio"));
        configurarFecha(campoEntrada);
        configurarFecha(campoSalida);
        criterioBusqueda.setItems(FXCollections.observableArrayList(TODAS, CLIENTE, HOTEL, ID));
        criterioBusqueda.valueProperty().addListener((obs, anterior, actual) -> actualizarBusqueda());
        criterioBusqueda.setValue(TODAS);
        tablaReservas.setItems(reservas);
        columnaCliente.setCellValueFactory(c -> new ReadOnlyStringWrapper(
                c.getValue().getCliente().getNombreCompleto() + " (" + c.getValue().getDniCliente() + ")"));
        columnaNoches.setCellValueFactory(c -> new ReadOnlyStringWrapper(String.valueOf(
                ChronoUnit.DAYS.between(c.getValue().getFechaEntrada(), c.getValue().getFechaSalida()))));
        columnaEstado.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().isEstado() ? "Activa" : "Cancelada"));
        tablaReservas.getSelectionModel().selectedItemProperty().addListener((obs, anterior, actual) -> {
            if (!cargandoFormulario) {
                if (actual == null) limpiarFormulario();
                else cargarFormulario(actual);
            }
        });
        campoHotel.valueProperty().addListener((obs, anterior, actual) -> {
            if (!cargandoFormulario) {
                try {
                    cargarHabitacionesOperativas();
                } catch (RuntimeException e) {
                    notificarFallo(e);
                }
            }
        });
        for (Control campo : camposFormulario()) {
            if (campo instanceof ComboBox<?> combo) {
                combo.valueProperty().addListener((obs, anterior, actual) -> campo.getStyleClass().remove("field-error"));
            }
        }
        campoHuespedes.textProperty().addListener((obs, anterior, actual) -> {
            campoHuespedes.getStyleClass().remove("field-error");
            actualizarResumen();
        });
        idBusqueda.textProperty().addListener((obs, anterior, actual) -> idBusqueda.getStyleClass().remove("field-error"));
        limpiarFormulario();
    }

    private static <T> void configurarCombo(ComboBox<T> combo, Function<T, String> descripcion) {
        combo.setConverter(new StringConverter<>() {
            @Override public String toString(T valor) { return valor == null ? "" : descripcion.apply(valor); }
            @Override public T fromString(String texto) { return null; }
        });
    }

    private void configurarFecha(DatePicker campo) {
        campo.setConverter(new StringConverter<>() {
            @Override public String toString(LocalDate fecha) { return fecha == null ? "" : fecha.toString(); }
            @Override public LocalDate fromString(String texto) { return interpretarFecha(texto); }
        });
        campo.getEditor().textProperty().addListener((obs, anterior, actual) -> {
            campo.getStyleClass().remove("field-error");
            actualizarResumen();
        });
    }

    @Override
    public void setControladores(ControladorClientes clientes, ControladorHoteles hoteles,
                                 ControladorHabitaciones habitaciones, ControladorReservas reservas) {
        controladorClientes = clientes;
        controladorHoteles = hoteles;
        controladorHabitaciones = habitaciones;
        controladorReservas = reservas;
        actualizarAcciones();
        actualizarListado();
    }

    private void actualizarBusqueda() {
        mostrarControl(clienteBusqueda, CLIENTE.equals(criterioBusqueda.getValue()));
        mostrarControl(hotelBusqueda, HOTEL.equals(criterioBusqueda.getValue()));
        mostrarControl(idBusqueda, ID.equals(criterioBusqueda.getValue()));
    }

    private static void mostrarControl(Control control, boolean visible) {
        control.setVisible(visible);
        control.setManaged(visible);
    }

    @FXML
    private void buscar() {
        if (!controladoresListos()) return;
        try {
            List<Reserva> resultados;
            String criterio = criterioBusqueda.getValue();
            if (CLIENTE.equals(criterio)) {
                if (clienteBusqueda.getValue() == null) {
                    rechazar(clienteBusqueda, "Selecciona un cliente para buscar.");
                    return;
                }
                resultados = controladorReservas.listarReservasCliente(clienteBusqueda.getValue().getDni());
            } else if (HOTEL.equals(criterio)) {
                if (hotelBusqueda.getValue() == null) {
                    rechazar(hotelBusqueda, "Selecciona un hotel para buscar.");
                    return;
                }
                resultados = controladorReservas.listarReservasActivasHotel(hotelBusqueda.getValue().getNombre());
            } else if (ID.equals(criterio)) {
                Integer id = enteroPositivo(idBusqueda);
                if (id == null) return;
                Reserva reserva = controladorReservas.buscarReserva(id);
                resultados = reserva == null ? List.of() : List.of(reserva);
            } else {
                resultados = controladorReservas.listarReservas();
            }
            limpiarFormulario();
            reservas.setAll(resultados);
            mostrarEstado(resultados.isEmpty() ? "No hay reservas para mostrar."
                    : "Se muestran " + resultados.size() + " reservas.", false);
        } catch (RuntimeException e) {
            notificarFallo(e);
        }
    }

    @FXML
    private void actualizarListado() {
        if (!controladoresListos()) return;
        try {
            recargarDatos(reservaSeleccionada == null ? null : reservaSeleccionada.getIdReserva());
            mostrarEstado("Datos actualizados. Se muestran " + reservas.size() + " reservas.", false);
        } catch (RuntimeException e) {
            notificarFallo(e);
        }
    }

    private void recargarDatos(Integer idSeleccionado) {
        String dni = campoCliente.getValue() == null ? null : campoCliente.getValue().getDni();
        Integer idHotel = campoHotel.getValue() == null ? null : campoHotel.getValue().getIdHotel();
        Integer idHabitacion = campoHabitacion.getValue() == null ? null : campoHabitacion.getValue().getIdHabitacion();
        String dniFiltro = clienteBusqueda.getValue() == null ? null : clienteBusqueda.getValue().getDni();
        Integer hotelFiltro = hotelBusqueda.getValue() == null ? null : hotelBusqueda.getValue().getIdHotel();
        List<Cliente> clientes = controladorClientes.listarClientes();
        List<Hotel> hoteles = controladorHoteles.listarHoteles();
        List<Reserva> resultado = controladorReservas.listarReservas();
        cargandoFormulario = true;
        try {
            campoCliente.getItems().setAll(clientes);
            clienteBusqueda.getItems().setAll(clientes);
            campoHotel.getItems().setAll(hoteles);
            hotelBusqueda.getItems().setAll(hoteles);
            campoCliente.setValue(clientes.stream().filter(c -> c.getDni().equals(dni)).findFirst().orElse(null));
            campoHotel.setValue(hoteles.stream().filter(h -> Integer.valueOf(h.getIdHotel()).equals(idHotel)).findFirst().orElse(null));
            clienteBusqueda.setValue(clientes.stream().filter(c -> c.getDni().equals(dniFiltro)).findFirst().orElse(null));
            hotelBusqueda.setValue(hoteles.stream().filter(h -> Integer.valueOf(h.getIdHotel()).equals(hotelFiltro)).findFirst().orElse(null));
            reservas.setAll(resultado);
            tablaReservas.getSelectionModel().clearSelection();
            criterioBusqueda.setValue(TODAS);
        } finally {
            cargandoFormulario = false;
        }
        Reserva seleccion = resultado.stream().filter(r -> Integer.valueOf(r.getIdReserva()).equals(idSeleccionado))
                .findFirst().orElse(null);
        if (seleccion != null) {
            tablaReservas.getSelectionModel().select(seleccion);
            tablaReservas.scrollTo(seleccion);
        } else {
            if (idSeleccionado != null) limpiarFormulario();
            else {
                cargarHabitacionesOperativas();
                campoHabitacion.setValue(campoHabitacion.getItems().stream()
                        .filter(h -> Integer.valueOf(h.getIdHabitacion()).equals(idHabitacion)).findFirst().orElse(null));
            }
        }
    }

    private void cargarHabitacionesOperativas() {
        campoHabitacion.setValue(null);
        campoHabitacion.getItems().clear();
        actualizarAcciones();
        Hotel hotel = campoHotel.getValue();
        if (hotel == null || controladorHabitaciones == null) return;
        List<Habitacion> habitaciones = controladorHabitaciones.listarHabitacionesDisponibles(hotel);
        campoHabitacion.getItems().setAll(habitaciones);
        if (habitaciones.isEmpty()) mostrarEstado("El hotel no tiene habitaciones operativas.", false);
    }

    private void cargarFormulario(Reserva reserva) {
        cargandoFormulario = true;
        try {
            reservaSeleccionada = reserva;
            Cliente cliente = reserva.getCliente();
            Habitacion habitacion = reserva.getHabitacion();
            Hotel hotel = habitacion.getHotel();
            campoCliente.setValue(campoCliente.getItems().stream()
                    .filter(c -> c.getDni().equals(cliente.getDni())).findFirst().orElse(cliente));
            campoHotel.setValue(campoHotel.getItems().stream()
                    .filter(h -> h.getIdHotel() == hotel.getIdHotel()).findFirst().orElse(hotel));
            // La consulta de reservas ya carga esta habitación, aunque esté fuera de servicio.
            campoHabitacion.getItems().setAll(habitacion);
            campoHabitacion.setValue(habitacion);
            campoEntrada.setValue(reserva.getFechaEntrada());
            campoSalida.setValue(reserva.getFechaSalida());
            campoHuespedes.setText(String.valueOf(reserva.getNumHuespedes()));
            tituloFormulario.setText("Datos de la reserva " + reserva.getIdReserva());
            estadoReserva.setText(reserva.isEstado() ? "Activa" : "Cancelada");
            limpiarMarcas();
        } finally {
            cargandoFormulario = false;
        }
        actualizarAcciones();
        actualizarResumen();
    }

    @FXML
    private void registrar() {
        if (!controladoresListos() || reservaSeleccionada != null || !validarFormulario()) return;
        Reserva creada;
        try {
            creada = controladorReservas.crearReserva(campoCliente.getValue().getDni(), campoHotel.getValue().getNombre(),
                    campoHabitacion.getValue().getNumHabitacion(), fecha(campoEntrada), fecha(campoSalida),
                    Integer.parseInt(campoHuespedes.getText().trim()));
        } catch (ReservaSolapadaException e) {
            mostrarError("Reserva solapada", e.getMessage());
            return;
        } catch (RuntimeException e) {
            notificarFallo(e);
            return;
        }
        finalizarOperacion("Reserva " + creada.getIdReserva() + " registrada. Importe confirmado: "
                + creada.getImporteTotal() + " €.", creada.getIdReserva());
    }

    @FXML
    private void modificar() {
        if (!controladoresListos() || !seleccionActiva() || !validarFormulario()) return;
        int id = reservaSeleccionada.getIdReserva();
        try {
            controladorReservas.editarReserva(id, fecha(campoEntrada), fecha(campoSalida),
                    Integer.parseInt(campoHuespedes.getText().trim()));
        } catch (ReservaSolapadaException e) {
            mostrarError("Reserva solapada", e.getMessage());
            return;
        } catch (RuntimeException e) {
            notificarFallo(e);
            return;
        }
        finalizarOperacion("Reserva modificada correctamente.", id);
    }

    @FXML
    private void cancelar() {
        if (!controladoresListos() || !seleccionActiva()) return;
        int id = reservaSeleccionada.getIdReserva();
        if (!AlertUtils.mostrarConfirmacion("Cancelar reserva", "¿Cancelar la reserva " + id
                + "? Se conservarán su historial y su importe.")) return;
        try {
            controladorReservas.cancelarReserva(id);
        } catch (ReservaSolapadaException e) {
            mostrarError("No se pudo cancelar", e.getMessage());
            return;
        } catch (RuntimeException e) {
            notificarFallo(e);
            return;
        }
        finalizarOperacion("Reserva cancelada. Se conservan el historial y el importe.", id);
    }

    @FXML
    private void eliminar() {
        if (!controladoresListos() || reservaSeleccionada == null) return;
        int id = reservaSeleccionada.getIdReserva();
        if (!AlertUtils.mostrarConfirmacion("Eliminar definitivamente", "¿Eliminar definitivamente la reserva "
                + id + "? Esta operación elimina el registro y no se puede deshacer.")) return;
        try {
            controladorReservas.eliminarReserva(id);
        } catch (RuntimeException e) {
            notificarFallo(e);
            return;
        }
        finalizarOperacion("Reserva eliminada definitivamente.", null);
    }

    private void finalizarOperacion(String mensaje, Integer id) {
        limpiarFormulario();
        try {
            recargarDatos(id);
        } catch (RuntimeException e) {
            limpiarFormulario();
            reservas.clear();
            mostrarError("Operación realizada; datos sin actualizar", mensaje
                    + " No se pudieron actualizar los datos. Pulsa Listar todos. " + detalle(e));
            return;
        }
        if (id != null && reservaSeleccionada == null) {
            mostrarError("Operación realizada; reserva no encontrada", mensaje
                    + " La reserva ya no aparece en el listado actualizado.");
            return;
        }
        String resultado = mensaje;
        if (reservaSeleccionada != null) resultado += " Importe guardado: " + reservaSeleccionada.getImporteTotal() + " €.";
        mostrarEstado(resultado, false);
        AlertUtils.mostrarInfo("Operación realizada", resultado);
    }

    private boolean validarFormulario() {
        limpiarMarcas();
        if (campoCliente.getValue() == null) return rechazar(campoCliente, "Selecciona un cliente.");
        if (campoHotel.getValue() == null) return rechazar(campoHotel, "Selecciona un hotel.");
        if (campoHabitacion.getValue() == null) return rechazar(campoHabitacion, "Selecciona una habitación operativa.");
        LocalDate entrada = fecha(campoEntrada);
        LocalDate salida = fecha(campoSalida);
        if (entrada == null) return rechazar(campoEntrada, "Introduce una entrada válida con formato aaaa-mm-dd.");
        if (salida == null) return rechazar(campoSalida, "Introduce una salida válida con formato aaaa-mm-dd.");
        try {
            Validador.validarRangoFechas(entrada, salida);
        } catch (IllegalArgumentException e) {
            return rechazar(entrada.isBefore(LocalDate.now()) ? campoEntrada : campoSalida, e.getMessage());
        }
        return enteroPositivo(campoHuespedes) != null;
    }

    private Integer enteroPositivo(TextField campo) {
        try {
            int valor = Integer.parseInt(campo.getText().trim());
            if (valor > 0) return valor;
        } catch (NumberFormatException e) {
            // Se informa junto al campo que originó el error.
        }
        rechazar(campo, campo == idBusqueda ? "El ID debe ser un entero positivo."
                : "El número de huéspedes debe ser un entero positivo.");
        return null;
    }

    private static LocalDate interpretarFecha(String texto) {
        if (texto == null || texto.isBlank()) return null;
        try { return LocalDate.parse(texto.trim()); }
        catch (DateTimeParseException e) { return null; }
    }

    private static LocalDate fecha(DatePicker campo) {
        return interpretarFecha(campo.getEditor().getText());
    }

    private void actualizarResumen() {
        if (cargandoFormulario || etiquetaNoches == null) return;
        LocalDate entrada = fecha(campoEntrada);
        LocalDate salida = fecha(campoSalida);
        etiquetaNoches.setText(entrada != null && salida != null && salida.isAfter(entrada)
                ? "Noches: " + ChronoUnit.DAYS.between(entrada, salida) : "Noches: —");
        if (reservaSeleccionada == null) {
            etiquetaImporte.setText("Importe: pendiente de confirmar al guardar.");
        } else {
            boolean cambios = !reservaSeleccionada.getFechaEntrada().equals(entrada)
                    || !reservaSeleccionada.getFechaSalida().equals(salida)
                    || !String.valueOf(reservaSeleccionada.getNumHuespedes()).equals(campoHuespedes.getText().trim());
            etiquetaImporte.setText("Importe guardado: " + reservaSeleccionada.getImporteTotal() + " €."
                    + (cambios ? " Cambios pendientes de confirmar." : ""));
        }
    }

    @FXML
    private void limpiarFormulario() {
        cargandoFormulario = true;
        try {
            tablaReservas.getSelectionModel().clearSelection();
            reservaSeleccionada = null;
            campoCliente.setValue(null);
            campoHotel.setValue(null);
            campoHabitacion.setValue(null);
            campoHabitacion.getItems().clear();
            campoEntrada.setValue(null);
            campoEntrada.getEditor().clear();
            campoSalida.setValue(null);
            campoSalida.getEditor().clear();
            campoHuespedes.setText("1");
            tituloFormulario.setText("Alta de reserva");
            estadoReserva.setText("Nueva reserva");
            limpiarMarcas();
        } finally {
            cargandoFormulario = false;
        }
        actualizarAcciones();
        actualizarResumen();
    }

    private boolean seleccionActiva() {
        return reservaSeleccionada != null && reservaSeleccionada.isEstado();
    }

    private void actualizarAcciones() {
        boolean editando = reservaSeleccionada != null;
        boolean listo = controladorReservas != null && controladorClientes != null
                && controladorHoteles != null && controladorHabitaciones != null;
        campoCliente.setDisable(editando || !listo);
        campoHotel.setDisable(editando || !listo);
        campoHabitacion.setDisable(editando || !listo || campoHotel.getValue() == null);
        campoEntrada.setDisable(editando && !seleccionActiva());
        campoSalida.setDisable(editando && !seleccionActiva());
        campoHuespedes.setDisable(editando && !seleccionActiva());
        botonRegistrar.setDisable(!listo || editando);
        botonModificar.setDisable(!listo || !seleccionActiva());
        botonCancelar.setDisable(!listo || !seleccionActiva());
        botonEliminar.setDisable(!listo || !editando);
    }

    private List<Control> camposFormulario() {
        return List.of(campoCliente, campoHotel, campoHabitacion, campoEntrada, campoSalida, campoHuespedes,
                clienteBusqueda, hotelBusqueda, idBusqueda);
    }

    private void limpiarMarcas() {
        for (Control campo : camposFormulario()) campo.getStyleClass().remove("field-error");
    }

    private boolean rechazar(Control campo, String mensaje) {
        if (!campo.getStyleClass().contains("field-error")) campo.getStyleClass().add("field-error");
        mostrarError("Datos no válidos", mensaje);
        campo.requestFocus();
        return false;
    }

    private boolean controladoresListos() {
        if (controladorReservas != null && controladorClientes != null
                && controladorHoteles != null && controladorHabitaciones != null) return true;
        mostrarError("Error", "El módulo de reservas no está inicializado.");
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
}
