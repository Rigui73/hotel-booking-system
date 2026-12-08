package RoomServDev.view;

import RoomServDev.controller.ControladorClientes;
import RoomServDev.controller.ControladorHabitaciones;
import RoomServDev.controller.ControladorHoteles;
import RoomServDev.controller.ControladorReservas;
import RoomServDev.persistence.factory.DAOFactory;
import RoomServDev.util.JPAUtil;
import RoomServDev.view.controller.MainViewController;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class MainApp extends Application {

    @Override
    public void start(Stage stage) throws Exception {
        // 1. Inicializar persistencia y los 4 controladores MVC existentes
        DAOFactory factory = DAOFactory.getDAOFactory();

        ControladorClientes clientes = new ControladorClientes(null, factory.getClienteDAO()); // *Ver nota abajo
        ControladorHoteles hoteles = new ControladorHoteles(factory.getHotelDAO(), factory.getHabitacionDAO());
        ControladorHabitaciones habitaciones = new ControladorHabitaciones(
                factory.getHabitacionDAO(), factory.getReservaDAO());
        ControladorReservas reservas = new ControladorReservas(
                factory.getReservaDAO(), factory.getClienteDAO(), factory.getHotelDAO(), factory.getHabitacionDAO());

        // 2. Cargar la vista principal
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/RoomServDev.view/fxml/main-view.fxml"));
        Scene scene = new Scene(loader.load(), 1000, 650);
        scene.getStylesheets().add(getClass().getResource("/RoomServDev.view.css/styles.css").toExternalForm());

        // 3. Inyectar los controladores en MainViewController
        MainViewController mainController = loader.getController();
        mainController.setControladores(clientes, hoteles, habitaciones, reservas);

        // 4. Mostrar la ventana
        stage.setTitle("RoomServDev - Gestión Hotelera");
        stage.setMinWidth(900);
        stage.setMinHeight(600);
        stage.setScene(scene);
        stage.show();
    }

    @Override
    public void stop() {
        // Se ejecuta automáticamente al cerrar la ventana de JavaFX
        JPAUtil.close();
    }

    public static void main(String[] args) {
        launch(args);
    }
}