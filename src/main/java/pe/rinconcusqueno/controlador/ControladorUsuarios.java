package pe.rinconcusqueno.controlador;

import java.util.List;
import pe.rinconcusqueno.modelo.Rol;
import pe.rinconcusqueno.modelo.Usuario;
import pe.rinconcusqueno.servicio.GestorUsuarios;
import pe.rinconcusqueno.servicio.Sesion;

/** Controlador MVC de CU10 - Gestionar usuarios. */
public final class ControladorUsuarios {

    private final Sesion sesion;
    private final GestorUsuarios gestor;

    public ControladorUsuarios(Sesion sesion, GestorUsuarios gestor) {
        this.sesion = sesion;
        this.gestor = gestor;
    }

    public List<Usuario> listar() {
        return gestor.listar(sesion);
    }

    public Usuario registrar(String nombreUsuario, char[] contrasena, Rol rol, boolean activo) {
        return gestor.registrar(sesion, nombreUsuario, contrasena, rol, activo);
    }

    public Usuario actualizar(int idUsuario, Rol rol, boolean activo, char[] nuevaContrasena) {
        return gestor.actualizar(sesion, idUsuario, rol, activo, nuevaContrasena);
    }
}
