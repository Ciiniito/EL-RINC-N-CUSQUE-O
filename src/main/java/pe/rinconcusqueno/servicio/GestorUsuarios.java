package pe.rinconcusqueno.servicio;

import java.util.List;
import java.util.regex.Pattern;
import pe.rinconcusqueno.comun.ReglaNegocioException;
import pe.rinconcusqueno.comun.Validaciones;
import pe.rinconcusqueno.modelo.Rol;
import pe.rinconcusqueno.modelo.Usuario;
import pe.rinconcusqueno.persistencia.UsuarioDAO;

/** CU10 - Gestionar usuarios (Administrador): cuentas, roles, estado y contrasena cifrada. */
public final class GestorUsuarios {

    static final int LONGITUD_MINIMA_CLAVE = 8;
    private static final Pattern NOMBRE_USUARIO = Pattern.compile("^[A-Za-z0-9._-]{4,50}$");

    private final UsuarioDAO usuarios;

    public GestorUsuarios(UsuarioDAO usuarios) {
        this.usuarios = usuarios;
    }

    public List<Usuario> listar(Sesion sesion) {
        sesion.exigirRol(Rol.ADMINISTRADOR);
        return usuarios.listarTodos();
    }

    public Usuario registrar(Sesion sesion, String nombreUsuario, char[] contrasena, Rol rol, boolean activo) {
        sesion.exigirRol(Rol.ADMINISTRADOR);
        String nombre = nombreUsuario == null ? "" : nombreUsuario.trim();
        if (!NOMBRE_USUARIO.matcher(nombre).matches()) {
            throw new ReglaNegocioException("El usuario debe tener de 4 a 50 caracteres: letras, números, punto, "
                    + "guion o guion bajo.");
        }
        Validaciones.requerido(rol, "Rol");
        if (usuarios.buscarPorNombre(nombre).isPresent()) {
            throw new ReglaNegocioException("El nombre de usuario \"" + nombre + "\" ya existe. Elija otro.");
        }
        String hash = Contrasenas.cifrar(validarClave(contrasena));
        return usuarios.insertar(new Usuario(null, nombre, hash, rol, activo));
    }

    /** Cambia rol y estado; la contrasena solo se cambia si se ingresa una nueva. */
    public Usuario actualizar(Sesion sesion, int idUsuario, Rol rol, boolean activo, char[] nuevaContrasena) {
        sesion.exigirRol(Rol.ADMINISTRADOR);
        Validaciones.requerido(rol, "Rol");
        Usuario actual = usuarios.buscarPorId(idUsuario)
                .orElseThrow(() -> new ReglaNegocioException("El usuario ya no existe."));
        boolean esElMismo = actual.id().equals(sesion.idUsuario());
        if (esElMismo && (!activo || rol != Rol.ADMINISTRADOR)) {
            throw new ReglaNegocioException("No puede desactivar su propia cuenta ni quitarse el rol de Administrador.");
        }
        boolean cambiaClave = nuevaContrasena != null && nuevaContrasena.length > 0;
        String hash = cambiaClave ? Contrasenas.cifrar(validarClave(nuevaContrasena)) : actual.passwordHash();
        return usuarios.actualizar(actual.conCambios(hash, rol, activo));
    }

    private static String validarClave(char[] contrasena) {
        String clave = contrasena == null ? "" : new String(contrasena);
        boolean tieneLetra = clave.chars().anyMatch(Character::isLetter);
        boolean tieneNumero = clave.chars().anyMatch(Character::isDigit);
        if (clave.length() < LONGITUD_MINIMA_CLAVE || !tieneLetra || !tieneNumero) {
            throw new ReglaNegocioException("La contraseña debe tener al menos " + LONGITUD_MINIMA_CLAVE
                    + " caracteres, con letras y números.");
        }
        return clave;
    }
}
