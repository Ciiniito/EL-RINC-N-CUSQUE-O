package pe.rinconcusqueno.servicio;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import pe.rinconcusqueno.comun.ReglaNegocioException;
import pe.rinconcusqueno.modelo.Rol;
import pe.rinconcusqueno.modelo.Usuario;
import pe.rinconcusqueno.persistencia.UsuarioDAO;

/**
 * Inicio de sesion con roles. Tras varios intentos fallidos seguidos bloquea
 * temporalmente el usuario para frenar ataques de fuerza bruta.
 */
public final class ServicioAutenticacion {

    static final int MAXIMO_INTENTOS = 5;
    static final Duration BLOQUEO = Duration.ofMinutes(1);
    private static final String CREDENCIALES_INVALIDAS = "Usuario o contraseña incorrectos.";

    public static final String ADMIN_INICIAL = "admin";
    public static final String CLAVE_ADMIN_INICIAL = "Admin2026";
    public static final String RECEPCION_INICIAL = "recepcion";
    public static final String CLAVE_RECEPCION_INICIAL = "Recepcion2026";

    private record Intentos(int fallidos, Instant bloqueadoHasta) {
    }

    private final UsuarioDAO usuarios;
    private final Clock reloj;
    private final Map<String, Intentos> intentos = new HashMap<>();

    public ServicioAutenticacion(UsuarioDAO usuarios, Clock reloj) {
        this.usuarios = usuarios;
        this.reloj = reloj;
    }

    public synchronized Sesion iniciarSesion(String nombreUsuario, char[] contrasena) {
        String nombre = nombreUsuario == null ? "" : nombreUsuario.trim();
        if (nombre.isEmpty() || contrasena == null || contrasena.length == 0) {
            throw new ReglaNegocioException("Ingrese usuario y contraseña.");
        }
        String clave = nombre.toLowerCase(Locale.ROOT);
        verificarBloqueo(clave);
        Optional<Usuario> encontrado = usuarios.buscarPorNombre(nombre);
        if (encontrado.isEmpty() || !Contrasenas.coincide(new String(contrasena), encontrado.get().passwordHash())) {
            registrarFallo(clave);
            throw new ReglaNegocioException(CREDENCIALES_INVALIDAS);
        }
        intentos.remove(clave);
        Usuario usuario = encontrado.get();
        if (!usuario.activo()) {
            throw new ReglaNegocioException("La cuenta está desactivada. Consulte con el administrador.");
        }
        return new Sesion(usuario);
    }

    /** Crea las cuentas de demostracion la primera vez que se usa la base de datos. */
    public void crearUsuariosInicialesSiNoExisten() {
        if (usuarios.contar() > 0) {
            return;
        }
        usuarios.insertar(new Usuario(null, ADMIN_INICIAL, Contrasenas.cifrar(CLAVE_ADMIN_INICIAL),
                Rol.ADMINISTRADOR, true));
        usuarios.insertar(new Usuario(null, RECEPCION_INICIAL, Contrasenas.cifrar(CLAVE_RECEPCION_INICIAL),
                Rol.RECEPCIONISTA, true));
    }

    private void verificarBloqueo(String clave) {
        Intentos actual = intentos.get(clave);
        if (actual != null && actual.bloqueadoHasta() != null && reloj.instant().isBefore(actual.bloqueadoHasta())) {
            throw new ReglaNegocioException("Demasiados intentos fallidos. Espere un minuto e intente de nuevo.");
        }
    }

    private void registrarFallo(String clave) {
        Intentos previo = intentos.getOrDefault(clave, new Intentos(0, null));
        int fallidos = previo.bloqueadoHasta() != null ? 1 : previo.fallidos() + 1;
        Instant bloqueo = fallidos >= MAXIMO_INTENTOS ? reloj.instant().plus(BLOQUEO) : null;
        intentos.put(clave, new Intentos(fallidos, bloqueo));
    }
}
