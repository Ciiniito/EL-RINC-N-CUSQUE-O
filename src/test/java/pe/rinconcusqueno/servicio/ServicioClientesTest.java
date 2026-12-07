package pe.rinconcusqueno.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import pe.rinconcusqueno.comun.AccesoDenegadoException;
import pe.rinconcusqueno.comun.ReglaNegocioException;
import pe.rinconcusqueno.modelo.Cliente;
import pe.rinconcusqueno.soporte.Escenario;

class ServicioClientesTest {

    private final Escenario e = new Escenario();
    private final ServicioClientes servicio = e.clientes;

    @Test
    void registraUnClienteLimpiandoEspaciosYCorreoVacio() {
        Cliente nuevo = servicio.registrar(e.recepcion, new Cliente(null, " María ", "Huamán", "987 654 321", "  "));

        assertEquals("María", nuevo.nombres());
        assertNull(nuevo.correo());
        assertEquals(nuevo, servicio.buscarPorTelefono("987 654 321").orElseThrow());
    }

    @Test
    void validaCamposObligatoriosTelefonoYCorreo() {
        assertThrows(ReglaNegocioException.class,
                () -> servicio.registrar(e.recepcion, new Cliente(null, "", "Huamán", "987654321", null)));
        assertThrows(ReglaNegocioException.class,
                () -> servicio.registrar(e.recepcion, new Cliente(null, "Ana", "Huamán", "12ab", null)));
        assertThrows(ReglaNegocioException.class,
                () -> servicio.registrar(e.recepcion, new Cliente(null, "Ana", "Huamán", "987654321", "ana@")));
        assertThrows(ReglaNegocioException.class,
                () -> servicio.registrar(e.recepcion, new Cliente(null, "A".repeat(81), "Huamán", "987654321", null)));
    }

    @Test
    void noPermiteDosClientesConElMismoTelefono() {
        assertThrows(ReglaNegocioException.class,
                () -> servicio.registrar(e.recepcion, new Cliente(null, "Otro", "Cliente", "984112390", null)));
    }

    @Test
    void actualizaLosDatosDeUnClienteExistente() {
        Cliente cambiado = servicio.actualizar(e.recepcion,
                new Cliente(e.cliente.id(), "Carlos A.", "Quispe Mendoza", "984112390", "carlos@correo.pe"));

        assertEquals("carlos@correo.pe", servicio.buscarPorId(e.cliente.id()).orElseThrow().correo());
        assertEquals("Carlos A.", cambiado.nombres());
        assertThrows(ReglaNegocioException.class,
                () -> servicio.actualizar(e.recepcion, new Cliente(99, "X", "Y", "999999999", null)));
    }

    @Test
    void buscaPorNombreOTelefonoYSoloOperaRecepcion() {
        assertEquals(1, servicio.buscar("Quispe").size());
        assertTrue(servicio.buscarPorTelefono("  ").isEmpty());
        assertThrows(AccesoDenegadoException.class,
                () -> servicio.registrar(e.admin, new Cliente(null, "Ana", "Ruiz", "911111111", null)));
    }
}
