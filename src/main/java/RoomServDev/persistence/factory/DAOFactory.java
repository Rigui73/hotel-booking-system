package RoomServDev.persistence.factory;

import RoomServDev.persistence.dao.ClienteDAO;
import RoomServDev.persistence.dao.HabitacionDAO;
import RoomServDev.persistence.dao.HotelDAO;
import RoomServDev.persistence.dao.ReservaDAO;

public abstract class DAOFactory {

    public static final int JPA = 1;
    public static final int MYSQL = 2;

    /** Se selecciona una vez al arrancar; JPA es la opción predeterminada. */
    public static DAOFactory getDAOFactory() {
        return switch (System.getProperty("roomservdev.persistence", "jpa")) {
            case "jpa" -> getDAOFactory(JPA);
            case "jdbc" -> getDAOFactory(MYSQL);
            default -> throw new IllegalArgumentException(
                    "roomservdev.persistence debe ser jpa o jdbc.");
        };
    }

    public abstract ClienteDAO getClienteDAO();
    public abstract HotelDAO getHotelDAO();
    public abstract HabitacionDAO getHabitacionDAO();
    public abstract ReservaDAO getReservaDAO();

    public static DAOFactory getDAOFactory(int tipo){
        switch (tipo){
            case JPA:
                return new JPADAOFactory();
            case MYSQL:
                return new MySQLDAOFactory();
                default:
                    throw  new IllegalArgumentException("Motor de base de datos no soportado");
        }
    }
}
