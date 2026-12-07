package pe.rinconcusqueno.comun;

/**
 * Error esperado que se muestra al usuario tal cual: datos invalidos o una regla
 * del negocio incumplida (por ejemplo, un cruce de horario en una mesa).
 */
public class ReglaNegocioException extends RuntimeException {

    public ReglaNegocioException(String mensaje) {
        super(mensaje);
    }
}
