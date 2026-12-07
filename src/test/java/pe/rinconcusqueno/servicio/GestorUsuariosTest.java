package pe.rinconcusqueno.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import pe.rinconcusqueno.comun.AccesoDenegadoException;
import pe.rinconcusqueno.comun.ReglaNegocioException;
import pe.rinconcusqueno.modelo.Rol;
import pe.rinconcusqueno.modelo.Usuario;
import pe.rinconcusqueno.soporte.Escenario;

class GestorUsuariosTest {

    private final Escenario e = new Escenario();
    private final GestorUsuarios gestor = e.gestorUsuarios;

    @Test
    void registraUnUsuarioConLaContrasenaCifrada() {
        Usuario nuevo = gestor.registrar(e.admin, "lucia.r", "Clave2026".toCharArray(), Rol.RECEPCIONISTA, true);

        assertNotEquals("Clave2026", nuevo.passwordHash());
        assertTrue(Contrasenas.coincide("Clave2026", nuevo.passwordHash()));
        assertEquals(3, gestor.listar(e.admin).size());
    }

    @Test
    void a1RechazaNombresDeUsuarioDuplicadosOInvalidos() {
        assertThrows(ReglaNegocioException.class,
                () -> gestor.registrar(e.admin, "admin", "Clave2026".toCharArray(), Rol.ADMINISTRADOR, true));
        assertThrows(ReglaNegocioException.class,
                () -> gestor.registrar(e.admin, "a b", "Clave2026".toCharArray(), Rol.ADMINISTRADOR, true));
        assertThrows(ReglaNegocioException.class,
                () -> gestor.registrar(e.admin, null, "Clave2026".toCharArray(), Rol.ADMINISTRADOR, true));
    }

    @Test
    void exigeUnaContrasenaSegura() {
        assertThrows(ReglaNegocioException.class,
                () -> gestor.registrar(e.admin, "lucia.r", "corta1".toCharArray(), Rol.RECEPCIONISTA, true));
        assertThrows(ReglaNegocioException.class,
                () -> gestor.registrar(e.admin, "lucia.r", "sololetras".toCharArray(), Rol.RECEPCIONISTA, true));
        assertThrows(ReglaNegocioException.class,
                () -> gestor.registrar(e.admin, "lucia.r", null, Rol.RECEPCIONISTA, true));
    }

    @Test
    void cp04ElRecepcionistaNoAccedeAGestionDeUsuarios() {
        assertThrows(AccesoDenegadoException.class, () -> gestor.listar(e.recepcion));
    }

    @Test
    void actualizaRolEstadoYContrasenaSoloSiSeIngresaUnaNueva() {
        int id = e.recepcion.idUsuario();
        String hashOriginal = e.datos.usuarios.buscarPorId(id).orElseThrow().passwordHash();

        Usuario sinClave = gestor.actualizar(e.admin, id, Rol.ADMINISTRADOR, false, new char[0]);
        assertEquals(hashOriginal, sinClave.passwordHash());
        assertFalse(sinClave.activo());

        Usuario conClave = gestor.actualizar(e.admin, id, Rol.RECEPCIONISTA, true, "Nueva2026".toCharArray());
        assertTrue(Contrasenas.coincide("Nueva2026", conClave.passwordHash()));
    }

    @Test
    void elAdministradorNoPuedeDesactivarseNiQuitarseElRol() {
        int id = e.admin.idUsuario();
        assertThrows(ReglaNegocioException.class, () -> gestor.actualizar(e.admin, id, Rol.ADMINISTRADOR, false, null));
        assertThrows(ReglaNegocioException.class, () -> gestor.actualizar(e.admin, id, Rol.RECEPCIONISTA, true, null));
        assertThrows(ReglaNegocioException.class, () -> gestor.actualizar(e.admin, 99, Rol.RECEPCIONISTA, true, null));
    }
}
