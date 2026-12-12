package RoomServDev.view.controller;

import RoomServDev.controller.ControladorClientes;
import RoomServDev.controller.ControladorHabitaciones;
import RoomServDev.controller.ControladorHoteles;
import RoomServDev.controller.ControladorReservas;
import RoomServDev.model.Doble;
import RoomServDev.model.EntidadNoEncontradaException;
import RoomServDev.model.Habitacion;
import RoomServDev.model.Hotel;
import RoomServDev.model.PersistenciaException;
import RoomServDev.model.Simple;
import RoomServDev.model.Suite;
import RoomServDev.model.ValidacionException;
import RoomServDev.util.AlertUtils;
import RoomServDev.util.Validador;
import RoomServDev.view.VistaControlable;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.List;
import java.util.function.UnaryOperator;

/**
 * Controlador de la vista JavaFX de habitaciones (habitaciones-view.fxml).
 *
 * Solo se encarga de la interfaz: lee y valida lo que escribe el usuario, llama a los
 * métodos de ControladorHabitaciones y ControladorHoteles (el controlador MVC) y muestra
 * el resultado. No accede a los DAO ni a la base de datos.
 */
public class HabitacionViewController implements VistaControlable {

    // Opciones de los desplegables
    private static final String FILTRO_TODAS = "Todas";
    private static final String FILTRO_SIMPLES = "Simples";
    private static final String FILTRO_DOBLES = "Dobles";
    private static final String FILTRO_SUITES = "Suites";
    private static final String FILTRO_DISPONIBLES = "Operativas";

    private static final String TIPO_SIMPLE = "Simple";
    private static final String TIPO_DOBLE = "Doble";
    private static final String TIPO_SUITE = "Suite";

    /** Máximo que admite una columna DECIMAL(8,2) de MySQL. */
    private static final BigDecimal IMPORTE_MAXIMO = new BigDecimal("999999.99");
    private static final int MAX_MEDIDA_CAMA = 20;
    private static final int MAX_TIPO_CAMA = 30;
    private static final int MAX_OTROS_SERVICIOS = 255;

    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ISO_LOCAL_DATE;
    private static final DateTimeFormatter FECHA_MANUAL = DateTimeFormatter.ofPattern("dd/MM/uuuu")
            .withResolverStyle(ResolverStyle.STRICT);

    // ********* Elementos del FXML *********

    @FXML private ComboBox<Hotel> comboHotel;
    @FXML private ComboBox<String> comboFiltro;
    @FXML private DatePicker fechaEntrada;
    @FXML private DatePicker fechaSalida;
    @FXML private Label etiquetaEstado;

    @FXML private TableView<Habitacion> tablaHabitaciones;
    @FXML private TableColumn<Habitacion, Integer> colNumero;
    @FXML private TableColumn<Habitacion, String> colTipo;
    @FXML private TableColumn<Habitacion, Integer> colCapacidad;
    @FXML private TableColumn<Habitacion, String> colPrecio;
    @FXML private TableColumn<Habitacion, String> colDisponible;

    @FXML private Label detalleTitulo;
    @FXML private Label detalleTexto;

    @FXML private Label tituloFormulario;
    @FXML private TextField campoNumero;
    @FXML private ComboBox<String> comboTipo;
    @FXML private TextField campoCapacidad;
    @FXML private TextField campoPrecio;
    @FXML private CheckBox checkDisponible;

    @FXML private VBox panelSimple;
    @FXML private TextField campoMedidaCama;
    @FXML private CheckBox checkEscritorio;

    @FXML private VBox panelDoble;
    @FXML private TextField campoTipoCama;
    @FXML private CheckBox checkSupletoria;
    @FXML private TextField campoSuplemento;
    @FXML private CheckBox checkBalcon;

    @FXML private VBox panelSuite;
    @FXML private TextField campoAmbientes;
    @FXML private CheckBox checkJacuzzi;
    @FXML private CheckBox checkSpa;
    @FXML private CheckBox checkTerraza;
    @FXML private TextField campoOtrosServicios;

    @FXML private Button botonCrear;
    @FXML private Button botonModificar;
    @FXML private Button botonEliminar;

    // ********* Estado de la vista *********

    private final ObservableList<Habitacion> habitaciones = FXCollections.observableArrayList();

    private ControladorHabitaciones controladorHabitaciones;
    private ControladorHoteles controladorHoteles;

    /** Habitación cargada en el formulario para modificarla (null = modo alta). */
    private Habitacion habitacionSeleccionada;

    /** Fechas de la última consulta de disponibilidad (null = sin filtro de fechas). */
    private LocalDate entradaConsultada;
    private LocalDate salidaConsultada;

    // ********************************************* Inicialización *********************************************

    @FXML
    private void initialize() {
        configurarTabla();
        configurarDesplegables();
        configurarValidacionesNumericas();
        configurarFecha(fechaEntrada);
        configurarFecha(fechaSalida);

        // Al escribir en un campo marcado con error, se quita la marca
        for (TextField campo : camposTexto()) {
            campo.textProperty().addListener((obs, anterior, actual) -> campo.getStyleClass().remove("field-error"));
        }
        comboTipo.valueProperty().addListener((obs, anterior, tipo) -> {
            comboTipo.getStyleClass().remove("field-error");
            mostrarPanelDelTipo(tipo);
        });
        checkSupletoria.selectedProperty().addListener((obs, anterior, conSupletoria) -> actualizarCampoSuplemento());

        limpiarFormulario();
    }

    @Override
    public void setControladores(ControladorClientes clientes,
                                 ControladorHoteles hoteles,
                                 ControladorHabitaciones habitaciones,
                                 ControladorReservas reservas) {
        this.controladorHoteles = hoteles;
        this.controladorHabitaciones = habitaciones;
        cargarHoteles();
    }

    private void configurarTabla() {
        tablaHabitaciones.setItems(habitaciones);
        tablaHabitaciones.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        colNumero.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getNumHabitacion()));
        colTipo.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getCategoria()));
        colCapacidad.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getCapacidad()));
        colPrecio.setCellValueFactory(c -> new ReadOnlyStringWrapper(formatearImporte(c.getValue().getPrecioNoche())));
        colDisponible.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().isDisponible() ? "Sí" : "No"));

        tablaHabitaciones.getSelectionModel().selectedItemProperty().addListener((obs, anterior, habitacion) -> {
            if (habitacion != null) {
                mostrarDetalles(habitacion);
                cargarEnFormulario(habitacion);
            } else if (habitacionSeleccionada != null) {
                limpiarFormulario();
            }
        });
    }

    private void configurarDesplegables() {
        comboHotel.setConverter(new StringConverter<>() {
            @Override
            public String toString(Hotel hotel) {
                return hotel == null ? "" : hotel.getNombre() + " (" + hotel.getCiudad() + ")";
            }

            @Override
            public Hotel fromString(String texto) {
                return null; // el desplegable no es editable
            }
        });
        // Refresco automático al cambiar de hotel o de filtro
        comboHotel.valueProperty().addListener((obs, anterior, hotel) -> {
            limpiarFormulario();
            recargarTabla();
        });

        comboFiltro.setItems(FXCollections.observableArrayList(
                FILTRO_TODAS, FILTRO_SIMPLES, FILTRO_DOBLES, FILTRO_SUITES, FILTRO_DISPONIBLES));
        comboFiltro.setValue(FILTRO_TODAS);
        comboFiltro.valueProperty().addListener((obs, anterior, filtro) -> recargarTabla());

        comboTipo.setItems(FXCollections.observableArrayList(TIPO_SIMPLE, TIPO_DOBLE, TIPO_SUITE));
    }

    /**
     * Los campos numéricos solo dejan escribir cifras (y una coma o punto decimal en los
     * importes), de modo que el usuario no puede introducir letras por error.
     */
    private void configurarValidacionesNumericas() {
        campoNumero.setTextFormatter(new TextFormatter<>(soloEnteros()));
        campoCapacidad.setTextFormatter(new TextFormatter<>(soloEnteros()));
        campoAmbientes.setTextFormatter(new TextFormatter<>(soloEnteros()));
        campoPrecio.setTextFormatter(new TextFormatter<>(soloImportes()));
        campoSuplemento.setTextFormatter(new TextFormatter<>(soloImportes()));
    }

    private static UnaryOperator<TextFormatter.Change> soloEnteros() {
        return cambio -> cambio.getControlNewText().matches("[0-9]*") ? cambio : null;
    }

    private static UnaryOperator<TextFormatter.Change> soloImportes() {
        // Hasta 6 cifras enteras y 2 decimales, igual que DECIMAL(8,2)
        return cambio -> cambio.getControlNewText().matches("\\d{0,6}([.,]\\d{0,2})?") ? cambio : null;
    }

    // ********************************************* Listado *********************************************

    private void cargarHoteles() {
        if (!controladorListo()) {
            return;
        }
        try {
            List<Hotel> hoteles = controladorHoteles.listarHoteles();
            comboHotel.setItems(FXCollections.observableArrayList(hoteles));
            if (hoteles.isEmpty()) {
                mostrarEstado("No hay hoteles registrados. Da de alta un hotel antes de crear habitaciones.", true);
            } else {
                comboHotel.getSelectionModel().selectFirst(); // dispara la carga de la tabla
            }
        } catch (RuntimeException e) {
            notificarFallo(e);
        }
    }

    @FXML
    private void actualizarListado() {
        recargarTabla();
    }

    /**
     * Vuelve a leer las habitaciones del hotel seleccionado aplicando el filtro activo.
     * Se llama automáticamente al cambiar de hotel o de filtro y después de crear,
     * modificar o eliminar una habitación, para que la tabla esté siempre actualizada.
     */
    private void recargarTabla() {
        if (controladorHabitaciones == null) {
            return;
        }
        try {
            cargarListado();
        } catch (RuntimeException e) {
            limpiarFormulario();
            habitaciones.clear();
            tablaHabitaciones.setPlaceholder(new Label("Consulta no realizada. Pulsa Actualizar listado para reintentar."));
            notificarFallo(e);
        }
    }

    /** Propaga el error para distinguir una consulta fallida de una escritura ya realizada. */
    private void cargarListado() {
        Hotel hotel = comboHotel.getValue();
        if (hotel == null) {
            limpiarFormulario();
            habitaciones.clear();
            tablaHabitaciones.setPlaceholder(new Label("Selecciona un hotel para ver sus habitaciones."));
            mostrarEstado("Selecciona un hotel para ver sus habitaciones.", false);
            return;
        }
        List<Habitacion> lista;
        String descripcion;
        String filtro = comboFiltro.getValue() == null ? FILTRO_TODAS : comboFiltro.getValue();
        if (entradaConsultada != null) {
            lista = controladorHabitaciones.listarHabitacionesLibres(hotel, entradaConsultada, salidaConsultada);
            // La disponibilidad la resuelve el negocio; aquí solo se filtra el subtipo mostrado.
            lista = lista.stream().filter(h -> switch (filtro) {
                case FILTRO_SIMPLES -> h instanceof Simple;
                case FILTRO_DOBLES -> h instanceof Doble;
                case FILTRO_SUITES -> h instanceof Suite;
                default -> true;
            }).toList();
            descripcion = "libres del " + entradaConsultada.format(FORMATO_FECHA)
                    + " al " + salidaConsultada.format(FORMATO_FECHA)
                    + (FILTRO_TODAS.equals(filtro) ? "" : " (" + filtro.toLowerCase() + ")");
        } else {
            lista = switch (filtro) {
                case FILTRO_SIMPLES -> controladorHabitaciones.listarHabitacionesPorTipo(hotel, 1);
                case FILTRO_DOBLES -> controladorHabitaciones.listarHabitacionesPorTipo(hotel, 2);
                case FILTRO_SUITES -> controladorHabitaciones.listarHabitacionesPorTipo(hotel, 3);
                case FILTRO_DISPONIBLES -> controladorHabitaciones.listarHabitacionesDisponibles(hotel);
                default -> controladorHabitaciones.listarHabitaciones(hotel);
            };
            descripcion = FILTRO_TODAS.equals(filtro) ? "en total" : "(" + filtro.toLowerCase() + ")";
        }
        mostrarResultados(lista, hotel, descripcion);
    }

    private void mostrarResultados(List<Habitacion> lista, Hotel hotel, String descripcion) {
        Integer idSeleccionado = habitacionSeleccionada == null ? null : habitacionSeleccionada.getIdHabitacion();
        limpiarFormulario();
        habitaciones.setAll(lista);
        tablaHabitaciones.setPlaceholder(new Label(entradaConsultada == null
                ? "No hay habitaciones que cumplan los filtros."
                : "No hay habitaciones libres por fechas que cumplan los filtros."));
        mostrarEstado(hotel.getNombre() + ": " + lista.size()
                + (lista.size() == 1 ? " habitación " : " habitaciones ") + descripcion + ".", false);
        // Si había una habitación seleccionada y sigue en la lista, se vuelve a seleccionar
        if (idSeleccionado != null) {
            seleccionarPorId(idSeleccionado);
        }
    }

    // ********************************************* Disponibilidad *********************************************

    @FXML
    private void consultarDisponibilidad() {
        if (!controladorListo() || !hotelSeleccionado()) {
            return;
        }
        LocalDate entrada = leerFecha(fechaEntrada, "La fecha de entrada");
        if (entrada == null) {
            return;
        }
        LocalDate salida = leerFecha(fechaSalida, "La fecha de salida");
        if (salida == null) {
            return;
        }
        try {
            // Se comprueba aquí para avisar antes de cambiar el listado
            Validador.validarRangoFechas(entrada, salida);
        } catch (ValidacionException e) {
            notificarError("Fechas no válidas", e.getMessage());
            return;
        }
        entradaConsultada = entrada;
        salidaConsultada = salida;
        recargarTabla();
        // El estado de la consulta comunica también los resultados vacíos; un error no es falta de plazas.
    }

    @FXML
    private void quitarFiltroFechas() {
        entradaConsultada = null;
        salidaConsultada = null;
        fechaEntrada.setValue(null);
        fechaEntrada.getEditor().clear();
        fechaSalida.setValue(null);
        fechaSalida.getEditor().clear();
        recargarTabla();
    }

    private void configurarFecha(DatePicker selector) {
        selector.setConverter(new StringConverter<>() {
            @Override public String toString(LocalDate fecha) {
                return fecha == null ? "" : fecha.format(FORMATO_FECHA);
            }
            @Override public LocalDate fromString(String texto) {
                // Como en reservas, una entrada inválida no conserva una fecha anterior válida.
                return interpretarFecha(texto);
            }
        });
    }

    private static LocalDate interpretarFecha(String texto) {
        if (texto == null || texto.isBlank()) return null;
        for (DateTimeFormatter formato : List.of(FORMATO_FECHA, FECHA_MANUAL)) {
            try {
                return LocalDate.parse(texto.trim(), formato);
            } catch (DateTimeParseException e) {
                // Ambos formatos son estrictos: nunca se ajustan días inexistentes.
            }
        }
        return null;
    }

    /** Lee el editor incluso si se ha borrado una fecha seleccionada anteriormente. */
    private LocalDate leerFecha(DatePicker selector, String nombreCampo) {
        String escrito = selector.getEditor().getText() == null ? "" : selector.getEditor().getText().trim();
        if (escrito.isEmpty()) {
            selector.setValue(null);
            notificarError("Fecha obligatoria", nombreCampo + " es obligatoria.");
            selector.requestFocus();
            return null;
        }
        LocalDate fecha = interpretarFecha(escrito);
        if (fecha != null) {
            selector.setValue(fecha);
            selector.getEditor().setText(fecha.format(FORMATO_FECHA));
            return fecha;
        }
        notificarError("Fecha no válida", nombreCampo + " no es válida. Usa aaaa-mm-dd o dd/mm/aaaa.");
        selector.requestFocus();
        return null;
    }

    // ********************************************* Detalles *********************************************

    private void mostrarDetalles(Habitacion habitacion) {
        if (habitacion == null) {
            detalleTitulo.setText("Detalles de la habitación");
            detalleTexto.setText("Selecciona una habitación de la tabla para ver sus detalles.");
            return;
        }
        StringBuilder texto = new StringBuilder();
        texto.append("Tipo: ").append(habitacion.getCategoria()).append('\n')
                .append("Capacidad: ").append(habitacion.getCapacidad())
                .append(habitacion.getCapacidad() == 1 ? " persona" : " personas").append('\n')
                .append("Precio por noche: ").append(formatearImporte(habitacion.getPrecioNoche())).append('\n')
                .append("Estado: ").append(habitacion.isDisponible() ? "Operativa" : "Fuera de servicio").append('\n');

        if (habitacion instanceof Simple simple) {
            texto.append("Medida de la cama: ").append(simple.getMedidaCama()).append('\n')
                    .append("Escritorio: ").append(siNo(simple.isTieneEscritorio()));
        } else if (habitacion instanceof Doble doble) {
            texto.append("Tipo de cama: ").append(doble.getTipoCamaDoble()).append('\n')
                    .append("Cama supletoria: ").append(doble.isSupletoria()
                            ? "Sí (+" + formatearImporte(doble.getSuplementSupletoria()) + " por noche)"
                            : "No").append('\n')
                    .append("Balcón: ").append(siNo(doble.isBalcon()));
        } else if (habitacion instanceof Suite suite) {
            texto.append("Ambientes: ").append(suite.getNumAmbientes()).append('\n')
                    .append("Jacuzzi: ").append(siNo(suite.isJacuzzi())).append('\n')
                    .append("Spa: ").append(siNo(suite.isIncluyeSpa())).append('\n')
                    .append("Terraza: ").append(siNo(suite.isIncluyeTerraza()));
            String otros = suite.getOtrosServs();
            if (otros != null && !otros.isBlank()) {
                texto.append('\n').append("Otros servicios: ").append(otros);
            }
        }
        detalleTitulo.setText("Habitación nº " + habitacion.getNumHabitacion());
        detalleTexto.setText(texto.toString());
    }

    // ********************************************* Alta, modificación y baja *********************************************

    @FXML
    private void crear() {
        if (!controladorListo() || !hotelSeleccionado()) {
            return;
        }
        if (habitacionSeleccionada != null) {
            AlertUtils.mostrarAdvertencia("Alta de habitación",
                    "El formulario tiene una habitación existente. Pulsa Limpiar para crear una nueva, "
                            + "o Modificar para guardar los cambios.");
            return;
        }
        DatosComunes datos = leerDatosComunes(true);
        if (datos == null) {
            return;
        }
        Hotel hotel = comboHotel.getValue();
        try {
            switch (datos.tipo()) {
                case TIPO_SIMPLE -> {
                    String medida = leerTexto(campoMedidaCama, "La medida de la cama", MAX_MEDIDA_CAMA, true);
                    if (medida == null) return;
                    controladorHabitaciones.crearHabitacionSimple(hotel, datos.numero(), datos.capacidad(),
                            datos.precio().doubleValue(), datos.disponible(), medida, checkEscritorio.isSelected());
                }
                case TIPO_DOBLE -> {
                    String tipoCama = leerTexto(campoTipoCama, "El tipo de cama", MAX_TIPO_CAMA, true);
                    if (tipoCama == null) return;
                    BigDecimal suplemento = BigDecimal.ZERO;
                    if (checkSupletoria.isSelected()) {
                        suplemento = leerImporte(campoSuplemento, "El suplemento de la supletoria", false);
                        if (suplemento == null) return;
                    }
                    controladorHabitaciones.crearHabitacionDoble(hotel, datos.numero(), datos.capacidad(),
                            datos.precio().doubleValue(), datos.disponible(), tipoCama,
                            checkSupletoria.isSelected(), suplemento.doubleValue(), checkBalcon.isSelected());
                }
                case TIPO_SUITE -> {
                    Integer ambientes = leerEntero(campoAmbientes, "El número de ambientes");
                    if (ambientes == null) return;
                    String otros = leerTexto(campoOtrosServicios, "Otros servicios", MAX_OTROS_SERVICIOS, false);
                    if (otros == null) return;
                    controladorHabitaciones.crearHabitacionSuite(hotel, datos.numero(), datos.capacidad(),
                            datos.precio().doubleValue(), datos.disponible(), ambientes,
                            checkJacuzzi.isSelected(), checkSpa.isSelected(), checkTerraza.isSelected(),
                            otros.isEmpty() ? null : otros);
                }
                default -> {
                    return;
                }
            }
        } catch (RuntimeException e) {
            notificarFallo(e);
            return;
        }
        finalizarOperacion("La habitación " + datos.numero() + " se ha creado en el hotel "
                + hotel.getNombre() + ".", null, datos.numero());
    }

    @FXML
    private void modificar() {
        if (!controladorListo() || !hotelSeleccionado()) {
            return;
        }
        if (habitacionSeleccionada == null) {
            AlertUtils.mostrarAdvertencia("Sin selección", "Selecciona una habitación de la tabla para modificarla.");
            return;
        }
        DatosComunes datos = leerDatosComunes(false);
        if (datos == null) {
            return;
        }
        int numero = habitacionSeleccionada.getNumHabitacion();
        int id = habitacionSeleccionada.getIdHabitacion();
        try {
            controladorHabitaciones.editarHabitacion(comboHotel.getValue(), numero,
                    datos.capacidad(), datos.precio().doubleValue(), datos.disponible());
        } catch (RuntimeException e) {
            notificarFallo(e);
            return;
        }
        finalizarOperacion("Los datos de la habitación " + numero + " se han actualizado.", id, null);
    }

    @FXML
    private void eliminar() {
        if (!controladorListo() || !hotelSeleccionado()) {
            return;
        }
        Habitacion seleccionada = tablaHabitaciones.getSelectionModel().getSelectedItem();
        if (seleccionada == null) {
            AlertUtils.mostrarAdvertencia("Sin selección", "Selecciona una habitación de la tabla para eliminarla.");
            return;
        }
        int numero = seleccionada.getNumHabitacion();
        boolean confirmado = AlertUtils.mostrarConfirmacion("Eliminar habitación",
                "¿Seguro que quieres eliminar la habitación " + numero + " del hotel "
                        + comboHotel.getValue().getNombre() + "?");
        if (!confirmado) {
            mostrarEstado("Eliminación cancelada.", false);
            return;
        }
        try {
            controladorHabitaciones.eliminarHabitacion(comboHotel.getValue(), numero);
        } catch (RuntimeException e) {
            notificarFallo(e);
            return;
        }
        finalizarOperacion("La habitación " + numero + " se ha eliminado correctamente.", null, null);
    }

    private void finalizarOperacion(String mensaje, Integer id, Integer numeroCreado) {
        limpiarFormulario();
        try {
            cargarListado();
            if (id != null) seleccionarPorId(id);
            if (numeroCreado != null) {
                // El alta no devuelve ID. Se localiza únicamente en el listado del hotel actual.
                habitaciones.stream().filter(h -> h.getNumHabitacion() == numeroCreado).findFirst()
                        .ifPresent(h -> seleccionarPorId(h.getIdHabitacion()));
            }
        } catch (RuntimeException e) {
            limpiarFormulario();
            habitaciones.clear();
            tablaHabitaciones.setPlaceholder(new Label("Operación realizada; listado pendiente de actualizar."));
            notificarError("Operación realizada; listado sin actualizar", mensaje
                    + " No se pudo actualizar el listado. Pulsa Actualizar listado. "
                    + (e.getMessage() == null ? "Error inesperado." : e.getMessage()));
            return;
        }
        notificarExito("Operación realizada", mensaje + " Listado actualizado.");
    }

    @FXML
    private void limpiarFormulario() {
        habitacionSeleccionada = null;
        for (TextField campo : camposTexto()) {
            campo.clear();
            campo.getStyleClass().remove("field-error");
        }
        comboTipo.getStyleClass().remove("field-error");
        comboTipo.setValue(TIPO_SIMPLE);
        for (CheckBox check : List.of(checkEscritorio, checkSupletoria, checkBalcon,
                checkJacuzzi, checkSpa, checkTerraza)) {
            check.setSelected(false);
        }
        checkDisponible.setSelected(true);
        mostrarPanelDelTipo(TIPO_SIMPLE);
        modoAlta(true);
        tituloFormulario.setText("Alta de habitación");
        tablaHabitaciones.getSelectionModel().clearSelection();
        mostrarDetalles(null);
    }

    private void cargarEnFormulario(Habitacion habitacion) {
        habitacionSeleccionada = habitacion;
        limpiarMarcas();
        campoNumero.setText(String.valueOf(habitacion.getNumHabitacion()));
        comboTipo.setValue(habitacion.getCategoria());
        campoCapacidad.setText(String.valueOf(habitacion.getCapacidad()));
        campoPrecio.setText(habitacion.getPrecioNoche() == null ? "" : habitacion.getPrecioNoche().toPlainString());
        checkDisponible.setSelected(habitacion.isDisponible());

        if (habitacion instanceof Simple simple) {
            campoMedidaCama.setText(simple.getMedidaCama());
            checkEscritorio.setSelected(simple.isTieneEscritorio());
        } else if (habitacion instanceof Doble doble) {
            campoTipoCama.setText(doble.getTipoCamaDoble());
            checkSupletoria.setSelected(doble.isSupletoria());
            campoSuplemento.setText(doble.getSuplementSupletoria() == null
                    ? "" : doble.getSuplementSupletoria().toPlainString());
            checkBalcon.setSelected(doble.isBalcon());
        } else if (habitacion instanceof Suite suite) {
            campoAmbientes.setText(String.valueOf(suite.getNumAmbientes()));
            checkJacuzzi.setSelected(suite.isJacuzzi());
            checkSpa.setSelected(suite.isIncluyeSpa());
            checkTerraza.setSelected(suite.isIncluyeTerraza());
            campoOtrosServicios.setText(suite.getOtrosServs() == null ? "" : suite.getOtrosServs());
        }
        mostrarPanelDelTipo(habitacion.getCategoria());
        modoAlta(false);
        tituloFormulario.setText("Habitación nº " + habitacion.getNumHabitacion() + " (" + habitacion.getCategoria() + ")");
    }

    /**
     * En modo alta se pueden rellenar todos los campos. Al modificar, el número, el tipo
     * y los datos propios del tipo quedan bloqueados, porque el controlador solo permite
     * cambiar la capacidad, el precio y la disponibilidad.
     */
    private void modoAlta(boolean alta) {
        campoNumero.setDisable(!alta);
        comboTipo.setDisable(!alta);
        panelSimple.setDisable(!alta);
        panelDoble.setDisable(!alta);
        panelSuite.setDisable(!alta);
        botonCrear.setDisable(!alta);
        botonModificar.setDisable(alta);
        botonEliminar.setDisable(alta);
        actualizarCampoSuplemento();
    }

    private void mostrarPanelDelTipo(String tipo) {
        mostrar(panelSimple, TIPO_SIMPLE.equalsIgnoreCase(tipo));
        mostrar(panelDoble, TIPO_DOBLE.equalsIgnoreCase(tipo));
        mostrar(panelSuite, TIPO_SUITE.equalsIgnoreCase(tipo));
    }

    private static void mostrar(Node nodo, boolean visible) {
        nodo.setVisible(visible);
        nodo.setManaged(visible); // si no se gestiona, no ocupa espacio
    }

    private void actualizarCampoSuplemento() {
        campoSuplemento.setDisable(!checkSupletoria.isSelected());
        if (!checkSupletoria.isSelected()) {
            campoSuplemento.getStyleClass().remove("field-error");
        }
    }

    // ********************************************* Lectura y validación del formulario *********************************************

    /** Lee y valida los datos comunes. Devuelve null si alguno no es válido (ya se ha avisado al usuario). */
    private DatosComunes leerDatosComunes(boolean alta) {
        limpiarMarcas();

        int numero = 0;
        String tipo = comboTipo.getValue();
        if (alta) {
            Integer leido = leerEntero(campoNumero, "El número de habitación");
            if (leido == null) return null;
            numero = leido;
            if (tipo == null) {
                marcarError(comboTipo);
                notificarError("Datos incompletos", "Elige el tipo de habitación.");
                return null;
            }
        }
        Integer capacidad = leerEntero(campoCapacidad, "La capacidad");
        if (capacidad == null) return null;

        BigDecimal precio = leerImporte(campoPrecio, "El precio por noche", true);
        if (precio == null) return null;

        return new DatosComunes(numero, tipo, capacidad, precio, checkDisponible.isSelected());
    }

    /** Entero positivo dentro del rango de int utilizado por el negocio y MySQL. */
    private Integer leerEntero(TextField campo, String nombreCampo) {
        String texto = texto(campo);
        if (texto.isEmpty()) {
            return rechazar(campo, "Datos incompletos", nombreCampo + " es obligatorio.");
        }
        try {
            int valor = Validador.parsearEntero(texto, nombreCampo);
            return Validador.validarPositivo(valor, nombreCampo);
        } catch (ValidacionException e) {
            return rechazar(campo, "Dato no válido", e.getMessage());
        }
    }

    /**
     * Importe en euros. Si es estrictamente positivo debe ser mayor que 0 (precio);
     * si no, puede ser 0 (suplemento). Nunca puede superar el máximo de DECIMAL(8,2).
     */
    private BigDecimal leerImporte(TextField campo, String nombreCampo, boolean estrictamentePositivo) {
        String texto = texto(campo);
        if (texto.isEmpty()) {
            return rechazar(campo, "Datos incompletos", nombreCampo + " es obligatorio.");
        }
        try {
            BigDecimal importe = Validador.parsearImporte(texto, nombreCampo);
            if (estrictamentePositivo && importe.signum() <= 0) {
                return rechazar(campo, "Dato no válido", nombreCampo + " debe ser mayor que 0.");
            }
            if (importe.compareTo(IMPORTE_MAXIMO) > 0) {
                return rechazar(campo, "Dato no válido",
                        nombreCampo + " no puede superar " + formatearImporte(IMPORTE_MAXIMO) + ".");
            }
            return importe;
        } catch (ValidacionException e) {
            return rechazar(campo, "Dato no válido", e.getMessage());
        }
    }

    /** Texto con longitud máxima. Devuelve "" si es opcional y está vacío, o null si no es válido. */
    private String leerTexto(TextField campo, String nombreCampo, int longitudMaxima, boolean obligatorio) {
        try {
            if (obligatorio) {
                return Validador.validarTextoObligatorio(texto(campo), nombreCampo, longitudMaxima);
            }
            String valor = Validador.validarTextoOpcional(texto(campo), nombreCampo, longitudMaxima);
            return valor == null ? "" : valor;
        } catch (ValidacionException e) {
            return rechazar(campo, "Dato no válido", e.getMessage());
        }
    }

    private <T> T rechazar(TextField campo, String titulo, String mensaje) {
        marcarError(campo);
        notificarError(titulo, mensaje);
        campo.requestFocus();
        return null;
    }

    // ********************************************* Auxiliares *********************************************

    private boolean controladorListo() {
        if (controladorHabitaciones != null && controladorHoteles != null) {
            return true;
        }
        AlertUtils.mostrarError("Error", "El módulo de habitaciones no está inicializado.");
        return false;
    }

    private boolean hotelSeleccionado() {
        if (comboHotel.getValue() != null) {
            return true;
        }
        marcarError(comboHotel);
        AlertUtils.mostrarAdvertencia("Sin hotel", "Selecciona primero un hotel.");
        return false;
    }

    private void seleccionarPorId(int id) {
        for (Habitacion habitacion : habitaciones) {
            if (habitacion.getIdHabitacion() == id) {
                tablaHabitaciones.getSelectionModel().select(habitacion);
                tablaHabitaciones.scrollTo(habitacion);
                return;
            }
        }
    }

    private void notificarExito(String titulo, String mensaje) {
        mostrarEstado(mensaje, false);
        AlertUtils.mostrarInfo(titulo, mensaje);
    }

    private void notificarError(String titulo, String mensaje) {
        mostrarEstado(mensaje, true);
        AlertUtils.mostrarError(titulo, mensaje);
    }

    /** Muestra al usuario los errores que lanza el controlador MVC. */
    private void notificarFallo(RuntimeException e) {
        if (e instanceof IllegalArgumentException || e instanceof IllegalStateException
                || e instanceof EntidadNoEncontradaException) {
            // Datos no válidos (incluye ValidacionException), número repetido, habitación con reservas...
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

    private static void marcarError(Node campo) {
        if (!campo.getStyleClass().contains("field-error")) {
            campo.getStyleClass().add("field-error");
        }
    }

    private void limpiarMarcas() {
        for (TextField campo : camposTexto()) {
            campo.getStyleClass().remove("field-error");
        }
        comboTipo.getStyleClass().remove("field-error");
        comboHotel.getStyleClass().remove("field-error");
    }

    private List<TextField> camposTexto() {
        return List.of(campoNumero, campoCapacidad, campoPrecio, campoMedidaCama, campoTipoCama,
                campoSuplemento, campoAmbientes, campoOtrosServicios);
    }

    private static String texto(TextField campo) {
        return campo.getText() == null ? "" : campo.getText().trim();
    }

    private static String siNo(boolean valor) {
        return valor ? "Sí" : "No";
    }

    private static String formatearImporte(BigDecimal importe) {
        return importe == null ? "-" : String.format("%.2f €", importe);
    }

    private record DatosComunes(int numero, String tipo, int capacidad, BigDecimal precio, boolean disponible) {
    }
}
