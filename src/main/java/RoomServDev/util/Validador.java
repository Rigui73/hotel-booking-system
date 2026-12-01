package RoomServDev.util;

import RoomServDev.model.ValidacionException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Validación de los datos que introduce el usuario, común a los tres módulos
 * (clientes, hoteles/habitaciones y reservas).
 *
 * Cada método comprueba un dato y, si es correcto, lo devuelve ya normalizado
 * (sin espacios, en mayúsculas, convertido a número o a fecha...). Si no es correcto,
 * lanza una ValidacionException con un mensaje pensado para mostrarlo al usuario.
 *
 * Es una clase de utilidad: solo tiene métodos estáticos y no se puede instanciar.
 */
public final class Validador {

    /** 8 números y una letra. */
    private static final Pattern PATRON_DNI = Pattern.compile("\\d{8}[A-Za-z]");

    /** texto@dominio.extension */
    private static final Pattern PATRON_EMAIL =
            Pattern.compile("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)*\\.[A-Za-z]{2,}$");

    /** 9 cifras que no empiezan por 0. */
    private static final Pattern PATRON_TELEFONO = Pattern.compile("[1-9]\\d{8}");

    /** Formatos de fecha aceptados: 2026-12-24 o 24/12/2026. */
    private static final List<DateTimeFormatter> FORMATOS_FECHA = List.of(
            DateTimeFormatter.ISO_LOCAL_DATE,
            DateTimeFormatter.ofPattern("dd/MM/yyyy"));

    // Longitudes máximas, iguales que en las columnas de schema.sql
    public static final int MAX_NOMBRE = 50;
    public static final int MAX_EMAIL = 100;

    private Validador() {
    }

    // ********* DNI *********

    public static boolean esDniValido(String dni) {
        return dni != null && PATRON_DNI.matcher(dni.trim()).matches();
    }

    /** Devuelve el DNI sin espacios y con la letra en mayúscula. */
    public static String validarDni(String dni) {
        if (!esDniValido(dni)) {
            throw new ValidacionException("El DNI debe tener 8 números y una letra (por ejemplo, 12345678A).");
        }
        return dni.trim().toUpperCase();
    }

    // ********* Email *********

    public static boolean esEmailValido(String email) {
        return email != null && PATRON_EMAIL.matcher(email.trim()).matches();
    }

    /** Devuelve el email sin espacios y en minúsculas. */
    public static String validarEmail(String email) {
        if (!esEmailValido(email)) {
            throw new ValidacionException("El correo electrónico no tiene un formato válido (por ejemplo, nombre@dominio.com).");
        }
        String limpio = email.trim().toLowerCase();
        validarLongitud(limpio, "El correo electrónico", MAX_EMAIL);
        return limpio;
    }

    // ********* Teléfono *********

    /** Convierte el texto a número comprobando que son 9 cifras. */
    public static int validarTelefono(String telefono) {
        String limpio = telefono == null ? "" : telefono.replace(" ", "").trim();
        if (!PATRON_TELEFONO.matcher(limpio).matches()) {
            throw new ValidacionException("El teléfono debe tener 9 cifras y no puede empezar por 0.");
        }
        return Integer.parseInt(limpio);
    }

    public static int validarTelefono(int telefono) {
        return validarTelefono(String.valueOf(telefono));
    }

    // ********* Textos *********

    /** Campo obligatorio: no puede estar vacío ni superar la longitud máxima. */
    public static String validarTextoObligatorio(String valor, String campo, int longitudMaxima) {
        if (valor == null || valor.isBlank()) {
            throw new ValidacionException(campo + " es obligatorio.");
        }
        String limpio = valor.trim();
        validarLongitud(limpio, campo, longitudMaxima);
        return limpio;
    }

    /** Campo opcional: si está vacío devuelve null (se guarda como NULL en la base de datos). */
    public static String validarTextoOpcional(String valor, String campo, int longitudMaxima) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        String limpio = valor.trim();
        validarLongitud(limpio, campo, longitudMaxima);
        return limpio;
    }

    private static void validarLongitud(String valor, String campo, int longitudMaxima) {
        if (valor.length() > longitudMaxima) {
            throw new ValidacionException(campo + " no puede tener más de " + longitudMaxima + " caracteres.");
        }
    }

    // ********* Números *********

    public static int parsearEntero(String texto, String campo) {
        try {
            return Integer.parseInt(texto.trim());
        } catch (NumberFormatException | NullPointerException e) {
            throw new ValidacionException(campo + " debe ser un número entero.");
        }
    }

    /** Entero entre un mínimo y un máximo, ambos incluidos. */
    public static int validarRango(int valor, int minimo, int maximo, String campo) {
        if (valor < minimo || valor > maximo) {
            throw new ValidacionException(campo + " debe estar entre " + minimo + " y " + maximo + ".");
        }
        return valor;
    }

    public static int validarPositivo(int valor, String campo) {
        if (valor <= 0) {
            throw new ValidacionException(campo + " debe ser mayor que 0.");
        }
        return valor;
    }

    /**
     * Importe en euros (acepta coma o punto decimal). Devuelve un BigDecimal con
     * 2 decimales, igual que las columnas DECIMAL(8,2) de la base de datos.
     */
    public static BigDecimal parsearImporte(String texto, String campo) {
        try {
            BigDecimal importe = new BigDecimal(texto.trim().replace(',', '.'));
            if (importe.signum() < 0) {
                throw new ValidacionException(campo + " no puede ser negativo.");
            }
            return importe.setScale(2, RoundingMode.HALF_UP);
        } catch (NumberFormatException | NullPointerException e) {
            throw new ValidacionException(campo + " debe ser un número (por ejemplo, 75.50).");
        }
    }

    // ********* Fechas *********

    /** Acepta los formatos AAAA-MM-DD y DD/MM/AAAA. */
    public static LocalDate parsearFecha(String texto, String campo) {
        if (texto != null) {
            for (DateTimeFormatter formato : FORMATOS_FECHA) {
                try {
                    return LocalDate.parse(texto.trim(), formato);
                } catch (DateTimeParseException e) {
                    // se prueba el siguiente formato
                }
            }
        }
        throw new ValidacionException(campo + " no es válida. Usa el formato AAAA-MM-DD o DD/MM/AAAA.");
    }

    /** La entrada no puede ser anterior a hoy y la salida debe ser posterior a la entrada. */
    public static void validarRangoFechas(LocalDate entrada, LocalDate salida) {
        if (entrada == null || salida == null) {
            throw new ValidacionException("Las fechas de entrada y salida son obligatorias.");
        }
        if (entrada.isBefore(LocalDate.now())) {
            throw new ValidacionException("La fecha de entrada no puede ser anterior a hoy.");
        }
        if (!salida.isAfter(entrada)) {
            throw new ValidacionException("La fecha de salida debe ser posterior a la de entrada.");
        }
    }
}
