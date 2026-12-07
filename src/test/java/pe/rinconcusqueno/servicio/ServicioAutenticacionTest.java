package pe.rinconcusqueno.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;
import pe.rinconcusqueno.comun.ReglaNegocioException;
import pe.rinconcusqueno.modelo.Rol;
import pe.rinconcusqueno.modelo.Usuario;
import pe.rinconcusqueno.soporte.DatosEnMemoria;

class ServicioAutenticacionTest {

    /** Reloj que el test puede adelantar para comprobar el desbloqueo. */
    private static final class RelojMovible extends Clock {
        private Instant ahora = Instant.parse("2026-12-07T15:00:00Z");

        @Override
        public ZoneId getZone() {
            return ZoneId.of("UTC");
        }

        @Override
        public Clock withZone(ZoneId zona) {
            return this;
        }

        @Override
        public Instant instant() {
            return ahora;
        }
    }

    private final DatosEnMemoria datos = new DatosEnMemoria();
    private final RelojMovible reloj = new RelojMovible();
    private final ServicioAutenticacion servicio = new ServicioAutenticacion(datos.usuarios, reloj);

    @Test
    void creaLasCuentasInicialesUnaSolaVez() {
        servicio.crearUsuariosInicialesSiNoExisten();
        servicio.crearUsuariosInicialesSiNoExisten();

        assertEquals(2, datos.usuarios.contar());
    }

    @Test
    void iniciaSesionConCredencialesCorrectasYDevuelveElRol() {
        servicio.crearUsuariosInicialesSiNoExisten();

        Sesion sesion = servicio.iniciarSesion(" admin ", ServicioAutenticacion.CLAVE_ADMIN_INICIAL.toCharArray());

        assertEquals(Rol.ADMINISTRADOR, sesion.rol());
        assertTrue(sesion.tieneRol(Rol.ADMINISTRADOR));
    }

    @Test
    void rechazaCredencialesIncorrectasVaciasOCuentaInactiva() {
        servicio.crearUsuariosInicialesSiNoExisten();
        datos.usuarios.insertar(new Usuario(null, "baja", Contrasenas.cifrar("Clave2026"), Rol.RECEPCIONISTA, false));

        assertThrows(ReglaNegocioException.class, () -> servicio.iniciarSesion("admin", "mala".toCharArray()));
        assertThrows(ReglaNegocioException.class, () -> servicio.iniciarSesion("nadie", "Clave2026".toCharArray()));
        assertThrows(ReglaNegocioException.class, () -> servicio.iniciarSesion("", "x".toCharArray()));
        assertThrows(ReglaNegocioException.class, () -> servicio.iniciarSesion("admin", new char[0]));
        ReglaNegocioException inactiva = assertThrows(ReglaNegocioException.class,
                () -> servicio.iniciarSesion("baja", "Clave2026".toCharArray()));
        assertTrue(inactiva.getMessage().contains("desactivada"));
    }

    @Test
    void bloqueaTemporalmenteTrasCincoIntentosFallidos() {
        servicio.crearUsuariosInicialesSiNoExisten();
        char[] correcta = ServicioAutenticacion.CLAVE_ADMIN_INICIAL.toCharArray();
        for (int i = 0; i < ServicioAutenticacion.MAXIMO_INTENTOS; i++) {
            assertThrows(ReglaNegocioException.class, () -> servicio.iniciarSesion("admin", "mala".toCharArray()));
        }

        ReglaNegocioException bloqueo = assertThrows(ReglaNegocioException.class,
                () -> servicio.iniciarSesion("admin", correcta));
        assertTrue(bloqueo.getMessage().contains("intentos"));

        reloj.ahora = reloj.ahora.plus(ServicioAutenticacion.BLOQUEO).plusSeconds(1);
        assertEquals("admin", servicio.iniciarSesion("admin", correcta).usuario().nombreUsuario());
    }

    @Test
    void lasContrasenasInvalidasOMalFormadasNoCoinciden() {
        assertFalse(Contrasenas.coincide("x", null));
        assertFalse(Contrasenas.coincide(null, "$2a$10$abc"));
        assertFalse(Contrasenas.coincide("x", "texto-plano"));
        assertFalse(Contrasenas.coincide("x", "$2a$10$corto"));
    }
}
