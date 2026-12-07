package pe.rinconcusqueno.controlador;

import pe.rinconcusqueno.servicio.ServicioAutenticacion;
import pe.rinconcusqueno.servicio.Sesion;

/** Controlador MVC del inicio de sesion. */
public final class ControladorSesion {

    private final ServicioAutenticacion autenticacion;

    public ControladorSesion(ServicioAutenticacion autenticacion) {
        this.autenticacion = autenticacion;
    }

    public Sesion iniciarSesion(String usuario, char[] contrasena) {
        return autenticacion.iniciarSesion(usuario, contrasena);
    }
}
