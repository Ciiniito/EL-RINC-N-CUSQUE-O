package pe.rinconcusqueno.servicio;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import pe.rinconcusqueno.comun.AccesoDenegadoException;
import pe.rinconcusqueno.modelo.Rol;
import pe.rinconcusqueno.modelo.Usuario;

class SesionTest {

    private final Sesion recepcion = new Sesion(new Usuario(1, "recepcion", "$2a$x", Rol.RECEPCIONISTA, true));

    @Test
    void permiteLosRolesIndicadosYRechazaElResto() {
        assertDoesNotThrow(() -> recepcion.exigirRol(Rol.RECEPCIONISTA, Rol.ADMINISTRADOR));
        assertThrows(AccesoDenegadoException.class, () -> recepcion.exigirRol(Rol.ADMINISTRADOR));
        assertThrows(NullPointerException.class, () -> new Sesion(null));
    }
}
