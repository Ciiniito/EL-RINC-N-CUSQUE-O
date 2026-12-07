package pe.rinconcusqueno.comun;

/** Fallo tecnico al comunicarse con la base de datos. El detalle queda en el log. */
public class AccesoDatosException extends RuntimeException {

    public AccesoDatosException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
