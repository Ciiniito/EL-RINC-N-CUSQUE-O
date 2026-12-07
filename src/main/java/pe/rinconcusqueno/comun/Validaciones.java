package pe.rinconcusqueno.comun;

import java.util.regex.Pattern;

/** Validaciones de entrada reutilizadas por los servicios. Lanzan mensajes listos para el usuario. */
public final class Validaciones {

    private static final Pattern CORREO = Pattern.compile("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$");
    private static final Pattern TELEFONO = Pattern.compile("^\\+?[0-9 ]{6,20}$");

    private Validaciones() {
    }

    /** Devuelve el texto sin espacios extremos; falla si esta vacio o supera el maximo. */
    public static String textoObligatorio(String valor, String campo, int maximo) {
        String limpio = valor == null ? "" : valor.trim();
        if (limpio.isEmpty()) {
            throw new ReglaNegocioException("El campo \"" + campo + "\" es obligatorio.");
        }
        return verificarLongitud(limpio, campo, maximo);
    }

    /** Devuelve el texto limpio o null si esta vacio; falla si supera el maximo. */
    public static String textoOpcional(String valor, String campo, int maximo) {
        String limpio = valor == null ? "" : valor.trim();
        return limpio.isEmpty() ? null : verificarLongitud(limpio, campo, maximo);
    }

    public static String telefono(String valor) {
        String limpio = textoObligatorio(valor, "Teléfono", 20);
        if (!TELEFONO.matcher(limpio).matches()) {
            throw new ReglaNegocioException("El teléfono debe tener entre 6 y 20 dígitos (puede iniciar con +).");
        }
        return limpio;
    }

    public static String correoOpcional(String valor) {
        String limpio = textoOpcional(valor, "Correo", 120);
        if (limpio != null && !CORREO.matcher(limpio).matches()) {
            throw new ReglaNegocioException("El correo electrónico no tiene un formato válido.");
        }
        return limpio;
    }

    public static int enRango(int valor, int minimo, int maximo, String campo) {
        if (valor < minimo || valor > maximo) {
            throw new ReglaNegocioException(
                    "El campo \"" + campo + "\" debe estar entre " + minimo + " y " + maximo + ".");
        }
        return valor;
    }

    public static <T> T requerido(T valor, String campo) {
        if (valor == null) {
            throw new ReglaNegocioException("El campo \"" + campo + "\" es obligatorio.");
        }
        return valor;
    }

    private static String verificarLongitud(String valor, String campo, int maximo) {
        if (valor.length() > maximo) {
            throw new ReglaNegocioException(
                    "El campo \"" + campo + "\" admite como máximo " + maximo + " caracteres.");
        }
        return valor;
    }
}
