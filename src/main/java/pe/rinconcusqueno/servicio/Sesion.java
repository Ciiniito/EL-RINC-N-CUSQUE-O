package pe.rinconcusqueno.servicio;

import java.util.Arrays;
import java.util.Objects;
import pe.rinconcusqueno.comun.AccesoDenegadoException;
import pe.rinconcusqueno.modelo.Rol;
import pe.rinconcusqueno.modelo.Usuario;

/** Usuario autenticado. Los servicios la usan para autorizar cada operacion por rol (RNF01). */
public record Sesion(Usuario usuario) {

    public Sesion {
        Objects.requireNonNull(usuario, "usuario");
    }

    public int idUsuario() {
        return usuario.id();
    }

    public Rol rol() {
        return usuario.rol();
    }

    public boolean tieneRol(Rol rol) {
        return usuario.rol() == rol;
    }

    public void exigirRol(Rol... permitidos) {
        if (Arrays.stream(permitidos).noneMatch(this::tieneRol)) {
            throw new AccesoDenegadoException("Acceso denegado: esta opción no está disponible para el rol "
                    + usuario.rol() + ".");
        }
    }
}
