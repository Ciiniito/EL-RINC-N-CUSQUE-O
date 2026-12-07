package pe.rinconcusqueno.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static pe.rinconcusqueno.soporte.Escenario.MANANA;
import static pe.rinconcusqueno.soporte.Escenario.SIETE_PM;

import org.junit.jupiter.api.Test;
import pe.rinconcusqueno.comun.AccesoDenegadoException;
import pe.rinconcusqueno.comun.ReglaNegocioException;
import pe.rinconcusqueno.modelo.EstadoMesa;
import pe.rinconcusqueno.modelo.Mesa;
import pe.rinconcusqueno.soporte.Escenario;

class GestorMesasTest {

    private final Escenario e = new Escenario();
    private final GestorMesas gestor = e.gestorMesas;

    @Test
    void elAdministradorRegistraUnaMesaNueva() {
        Mesa nueva = gestor.registrar(e.admin, 9, 8, EstadoMesa.DISPONIBLE);

        assertEquals(6, gestor.listar().size());
        assertEquals(9, nueva.numero());
    }

    @Test
    void elRecepcionistaNoPuedeGestionarMesas() {
        assertThrows(AccesoDenegadoException.class, () -> gestor.registrar(e.recepcion, 9, 4, EstadoMesa.DISPONIBLE));
    }

    @Test
    void validaNumeroUnicoYCapacidadPositiva() {
        assertThrows(ReglaNegocioException.class, () -> gestor.registrar(e.admin, 1, 4, EstadoMesa.DISPONIBLE));
        assertThrows(ReglaNegocioException.class, () -> gestor.registrar(e.admin, 9, 0, EstadoMesa.DISPONIBLE));
        assertThrows(ReglaNegocioException.class, () -> gestor.registrar(e.admin, 0, 4, EstadoMesa.DISPONIBLE));
        assertThrows(ReglaNegocioException.class, () -> gestor.registrar(e.admin, 9, 4, null));
        assertThrows(ReglaNegocioException.class,
                () -> gestor.actualizar(e.admin, new Mesa(e.mesa2.id(), 3, 4, EstadoMesa.DISPONIBLE)));
        assertThrows(ReglaNegocioException.class,
                () -> gestor.actualizar(e.admin, new Mesa(99, 30, 4, EstadoMesa.DISPONIBLE)));
    }

    @Test
    void permiteEditarLaMismaMesaConservandoSuNumero() {
        Mesa editada = gestor.actualizar(e.admin, new Mesa(e.mesa2.id(), 2, 5, EstadoMesa.MANTENIMIENTO));

        assertEquals(5, e.datos.mesas.buscarPorId(e.mesa2.id()).orElseThrow().capacidad());
        assertEquals(EstadoMesa.MANTENIMIENTO, editada.estado());
    }

    @Test
    void a1NoBloqueaNiAchicaUnaMesaConReservasFuturas() {
        e.reservas.registrar(e.recepcion, e.solicitud(MANANA, SIETE_PM, 4), e.mesa2.id());

        assertThrows(ReglaNegocioException.class,
                () -> gestor.actualizar(e.admin, new Mesa(e.mesa2.id(), 2, 4, EstadoMesa.INACTIVA)));
        assertThrows(ReglaNegocioException.class,
                () -> gestor.actualizar(e.admin, new Mesa(e.mesa2.id(), 2, 3, EstadoMesa.DISPONIBLE)));
        assertEquals(EstadoMesa.DISPONIBLE, e.datos.mesas.buscarPorId(e.mesa2.id()).orElseThrow().estado());
    }
}
