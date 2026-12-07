package pe.rinconcusqueno.comun;

/** El rol de la sesion actual no permite ejecutar la operacion solicitada (RNF01). */
public class AccesoDenegadoException extends ReglaNegocioException {

    public AccesoDenegadoException(String mensaje) {
        super(mensaje);
    }
}
