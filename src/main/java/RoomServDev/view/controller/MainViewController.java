package RoomServDev.view.controller;

import RoomServDev.controller.ControladorClientes;
import RoomServDev.controller.ControladorHabitaciones;
import RoomServDev.controller.ControladorHoteles;
import RoomServDev.controller.ControladorReservas;
import RoomServDev.view.VistaControlable;
import RoomServDev.util.AlertUtils;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.layout.StackPane;

import java.io.IOException;

public class MainViewController {

    @FXML
    private StackPane contentArea;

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
        cargarVista("/RoomServDev.view/fxml/clientes-view.fxml");
    }

    @FXML
    private void abrirHoteles() {
        cargarVista("/RoomServDev.view/fxml/hoteles-view.fxml");
    }

    @FXML
    private void abrirHabitaciones() {
        cargarVista("/RoomServDev.view/fxml/habitaciones-view.fxml");
    }

    @FXML
    private void abrirReservas() {
        cargarVista("/RoomServDev.view/fxml/reservas-view.fxml");
    }

    private void cargarVista(String fxmlPath) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(fxmlPath));
            Parent vista = loader.load();

            Object controller = loader.getController();
            if (controller instanceof VistaControlable vistaControlable) {
                vistaControlable.setControladores(
                        controladorClientes,
                        controladorHoteles,
                        controladorHabitaciones,
                        controladorReservas
                );
            }

            contentArea.getChildren().setAll(vista);
        } catch (IOException | NullPointerException e) {
            AlertUtils.mostrarError("Error de navegación",
                    "No se pudo cargar la vista: " + fxmlPath + "\n(Comprueba que el archivo FXML existe).");
        }
    }
}