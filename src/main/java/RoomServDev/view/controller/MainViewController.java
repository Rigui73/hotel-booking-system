package RoomServDev.view.controller;

import RoomServDev.controller.ControladorClientes;
import RoomServDev.controller.ControladorHabitaciones;
import RoomServDev.controller.ControladorHoteles;
import RoomServDev.controller.ControladorReservas;
import RoomServDev.view.VistaControlable;
import RoomServDev.util.AlertUtils;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.LoadException;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.layout.StackPane;

import java.io.IOException;
import java.net.URL;
import java.util.List;

public class MainViewController {

    @FXML
    private StackPane contentArea;
    @FXML private Button navClientes;
    @FXML private Button navHoteles;
    @FXML private Button navHabitaciones;
    @FXML private Button navReservas;

    private ControladorClientes controladorClientes;
    private ControladorHoteles controladorHoteles;
    private ControladorHabitaciones controladorHabitaciones;
    private ControladorReservas controladorReservas;

    public void setControladores(ControladorClientes clientes,
                                 ControladorHoteles hoteles,
                                 ControladorHabitaciones habitaciones,
                                 ControladorReservas reservas) {
        this.controladorClientes = clientes;
        this.controladorHoteles = hoteles;
        this.controladorHabitaciones = habitaciones;
        this.controladorReservas = reservas;
    }

    @FXML
    private void abrirClientes() {
        cargarVista("/RoomServDev.view/fxml/clientes-view.fxml", navClientes);
    }

    @FXML
    private void abrirHoteles() {
        cargarVista("/RoomServDev.view/fxml/hoteles-view.fxml", navHoteles);
    }

    @FXML
    private void abrirHabitaciones() {
        cargarVista("/RoomServDev.view/fxml/habitaciones-view.fxml", navHabitaciones);
    }

    @FXML
    private void abrirReservas() {
        cargarVista("/RoomServDev.view/fxml/reservas-view.fxml", navReservas);
    }

    private void cargarVista(String fxmlPath, Button botonActivo) {
        URL recurso = getClass().getResource(fxmlPath);
        if (recurso == null) {
            informarError("No se encuentra el recurso de la pantalla solicitada.", fxmlPath,
                    new IllegalStateException("Recurso FXML inexistente: " + fxmlPath));
            return;
        }
        FXMLLoader loader = new FXMLLoader(recurso);
        Parent vista;
        try {
            vista = loader.load();
        } catch (LoadException e) {
            informarError(esErrorInicializacion(e)
                    ? "No se pudo inicializar la pantalla solicitada."
                    : "No se pudo cargar el diseño de la pantalla solicitada.", fxmlPath, e);
            return;
        } catch (IOException | RuntimeException e) {
            informarError("No se pudo cargar la pantalla solicitada.", fxmlPath, e);
            return;
        }
        try {
            Object controller = loader.getController();
            if (!(controller instanceof VistaControlable vistaControlable)) {
                throw new IllegalStateException("El controlador de la vista no implementa VistaControlable.");
            }
            vistaControlable.setControladores(controladorClientes, controladorHoteles,
                    controladorHabitaciones, controladorReservas);
        } catch (RuntimeException e) {
            informarError("No se pudieron preparar las dependencias de la pantalla solicitada.", fxmlPath, e);
            return;
        }
        // La pantalla y su indicador solo cambian cuando carga e inyección han terminado.
        contentArea.getChildren().setAll(vista);
        for (Button boton : List.of(navClientes, navHoteles, navHabitaciones, navReservas)) {
            boton.getStyleClass().remove("button-primary");
            if (boton == botonActivo) boton.getStyleClass().add("button-primary");
            boton.setAccessibleText(boton.getText() + (boton == botonActivo ? ", módulo activo" : ""));
        }
    }

    private static boolean esErrorInicializacion(Throwable error) {
        for (Throwable causa = error; causa != null; causa = causa.getCause()) {
            for (StackTraceElement elemento : causa.getStackTrace()) {
                if ("initialize".equals(elemento.getMethodName())) return true;
            }
            if (causa.getCause() == causa) break;
        }
        return false;
    }

    private static void informarError(String mensaje, String ruta, Exception error) {
        System.err.println("Error de navegación [" + ruta + "]: " + mensaje);
        error.printStackTrace(System.err);
        AlertUtils.mostrarError("Error de navegación", mensaje
                + " La pantalla anterior se conserva. Consulta la salida de diagnóstico para más detalles.");
    }
}
