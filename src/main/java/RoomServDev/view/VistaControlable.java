package RoomServDev.view;

import RoomServDev.controller.ControladorClientes;
import RoomServDev.controller.ControladorHabitaciones;
import RoomServDev.controller.ControladorHoteles;
import RoomServDev.controller.ControladorReservas;

public interface VistaControlable {
    void setControladores(ControladorClientes clientes,
                          ControladorHoteles hoteles,
                          ControladorHabitaciones habitaciones,
                          ControladorReservas reservas);
}