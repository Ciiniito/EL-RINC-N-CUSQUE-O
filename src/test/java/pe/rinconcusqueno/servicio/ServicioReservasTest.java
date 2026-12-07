package pe.rinconcusqueno.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static pe.rinconcusqueno.soporte.Escenario.HOY;
import static pe.rinconcusqueno.soporte.Escenario.MANANA;
import static pe.rinconcusqueno.soporte.Escenario.SIETE_PM;

import java.time.LocalTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import pe.rinconcusqueno.comun.AccesoDenegadoException;
import pe.rinconcusqueno.comun.ReglaNegocioException;
import pe.rinconcusqueno.comun.SinDisponibilidadException;
import pe.rinconcusqueno.modelo.EstadoReserva;
import pe.rinconcusqueno.modelo.FiltroReservas;
import pe.rinconcusqueno.modelo.Reserva;
import pe.rinconcusqueno.modelo.SolicitudReserva;
import pe.rinconcusqueno.soporte.Escenario;

class ServicioReservasTest {

    private final Escenario e = new Escenario();
    private final ServicioReservas servicio = e.reservas;

    @Test
    void cp01RegistraReservaConfirmadaDe120MinutosEnMesaLibre() {
        Reserva reserva = servicio.registrar(e.recepcion, e.solicitud(MANANA, SIETE_PM, 4), e.mesa2.id());

        assertEquals(EstadoReserva.CONFIRMADA, reserva.estado());
        assertEquals(120, reserva.duracionMinutos());
        assertEquals(LocalTime.of(21, 0), reserva.horaFin());
        assertEquals(e.recepcion.idUsuario(), reserva.idUsuarioCrea());
        assertTrue(e.datos.reservas.buscarPorId(reserva.id()).isPresent());
    }

    @Test
    void cp02BloqueaElCruceEnLaMismaMesaYSugiereOtraFranja() {
        servicio.registrar(e.recepcion, e.solicitud(MANANA, SIETE_PM, 4), e.mesa2.id());

        SinDisponibilidadException error = assertThrows(SinDisponibilidadException.class,
                () -> servicio.registrar(e.recepcion, e.solicitud(MANANA, LocalTime.of(20, 0), 4), e.mesa2.id()));

        assertFalse(error.getHorariosSugeridos().isEmpty());
        assertEquals(1, e.datos.reservas.listarActivasPorFecha(MANANA).size());
    }

    @Test
    void cp03SinMesasCompatiblesNoInsertaNada() {
        servicio.registrar(e.recepcion, e.solicitud(MANANA, SIETE_PM, 4), e.mesa2.id());
        servicio.registrar(e.recepcion, e.solicitud(MANANA, SIETE_PM, 4), e.mesa3.id());
        servicio.registrar(e.recepcion, e.solicitud(MANANA, SIETE_PM, 4), e.mesa4.id());

        assertThrows(SinDisponibilidadException.class,
                () -> servicio.registrar(e.recepcion, e.solicitud(MANANA, SIETE_PM, 4), null));

        assertEquals(3, e.datos.reservas.listarActivasPorFecha(MANANA).size());
    }

    @Test
    void cp04ElAdministradorNoPuedeRegistrarReservas() {
        assertThrows(AccesoDenegadoException.class,
                () -> servicio.registrar(e.admin, e.solicitud(MANANA, SIETE_PM, 2), e.mesa1.id()));
    }

    @Test
    void sinMesaQuedaPendienteYLuegoSeConfirmaAsignandoMesa() {
        Reserva pendiente = servicio.registrar(e.recepcion, e.solicitud(MANANA, SIETE_PM, 2), null);
        assertEquals(EstadoReserva.PENDIENTE, pendiente.estado());
        assertNull(pendiente.idMesa());

        List<?> libres = servicio.mesasLibresPara(pendiente.id());
        Reserva confirmada = servicio.confirmar(e.recepcion, pendiente.id(), e.mesa1.id());

        assertEquals(4, libres.size());
        assertEquals(EstadoReserva.CONFIRMADA, confirmada.estado());
        assertEquals(e.mesa1.id(), confirmada.idMesa());
    }

    @Test
    void noConfirmaConUnaMesaQueAcabaDeOcuparse() {
        Reserva pendiente = servicio.registrar(e.recepcion, e.solicitud(MANANA, SIETE_PM, 4), null);
        servicio.registrar(e.recepcion, e.solicitud(MANANA, SIETE_PM, 4), e.mesa2.id());

        assertThrows(ReglaNegocioException.class, () -> servicio.confirmar(e.recepcion, pendiente.id(), e.mesa2.id()));
        assertEquals(EstadoReserva.PENDIENTE, e.datos.reservas.buscarPorId(pendiente.id()).orElseThrow().estado());
    }

    @Test
    void soloConfirmaReservasPendientesYSoloCambiaMesaDeConfirmadas() {
        Reserva confirmada = servicio.registrar(e.recepcion, e.solicitud(MANANA, SIETE_PM, 4), e.mesa2.id());
        Reserva pendiente = servicio.registrar(e.recepcion, e.solicitud(MANANA, SIETE_PM, 2), null);

        assertThrows(ReglaNegocioException.class, () -> servicio.confirmar(e.recepcion, confirmada.id(), e.mesa3.id()));
        assertThrows(ReglaNegocioException.class, () -> servicio.cambiarMesa(e.recepcion, pendiente.id(), e.mesa3.id()));
        assertEquals(e.mesa3.id(), servicio.cambiarMesa(e.recepcion, confirmada.id(), e.mesa3.id()).idMesa());
    }

    @Test
    void modificaElHorarioSiLaMesaSigueLibre() {
        Reserva original = servicio.registrar(e.recepcion, e.solicitud(MANANA, SIETE_PM, 4), e.mesa2.id());

        Reserva modificada = servicio.modificar(e.recepcion, original.id(),
                new SolicitudReserva(null, MANANA, LocalTime.of(20, 0), 90, 3, "  Cumpleaños  "));

        assertEquals(LocalTime.of(20, 0), modificada.horaInicio());
        assertEquals(90, modificada.duracionMinutos());
        assertEquals("Cumpleaños", modificada.observacion());
        assertEquals(e.cliente.id(), modificada.idCliente());
        assertEquals(e.mesa2.id(), modificada.idMesa());
    }

    @Test
    void rechazaLaModificacionQueCruzaYConservaLosDatosOriginales() {
        Reserva primera = servicio.registrar(e.recepcion, e.solicitud(MANANA, SIETE_PM, 4), e.mesa2.id());
        Reserva segunda = servicio.registrar(e.recepcion, e.solicitud(MANANA, LocalTime.of(14, 0), 4), e.mesa2.id());

        assertThrows(SinDisponibilidadException.class, () -> servicio.modificar(e.recepcion, segunda.id(),
                e.solicitud(MANANA, LocalTime.of(18, 0), 4)));

        assertEquals(LocalTime.of(14, 0), e.datos.reservas.buscarPorId(segunda.id()).orElseThrow().horaInicio());
        assertEquals(SIETE_PM, e.datos.reservas.buscarPorId(primera.id()).orElseThrow().horaInicio());
    }

    @Test
    void cancelarLiberaLaFranjaYConservaElHistorial() {
        Reserva reserva = servicio.registrar(e.recepcion, e.solicitud(MANANA, SIETE_PM, 4), e.mesa2.id());

        servicio.cancelar(e.recepcion, reserva.id());

        assertEquals(EstadoReserva.CANCELADA, e.datos.reservas.buscarPorId(reserva.id()).orElseThrow().estado());
        assertTrue(e.validador.consultar(MANANA, SIETE_PM, 120, 4, null).estaLibre(e.mesa2.id()));
    }

    @Test
    void noPermiteCambiarReservasCanceladasOCompletadas() {
        Reserva reserva = servicio.registrar(e.recepcion, e.solicitud(MANANA, SIETE_PM, 4), e.mesa2.id());
        servicio.completar(e.recepcion, reserva.id());

        assertThrows(ReglaNegocioException.class, () -> servicio.cancelar(e.recepcion, reserva.id()));
        assertThrows(ReglaNegocioException.class, () -> servicio.completar(e.recepcion, reserva.id()));
        assertThrows(ReglaNegocioException.class, () -> servicio.cancelar(e.recepcion, 999));
    }

    @Test
    void validaLosDatosDeLaSolicitud() {
        assertThrows(ReglaNegocioException.class,
                () -> servicio.registrar(e.recepcion, e.solicitud(HOY, LocalTime.of(9, 0), 2), null));
        assertThrows(ReglaNegocioException.class,
                () -> servicio.registrar(e.recepcion, e.solicitud(HOY.minusDays(1), SIETE_PM, 2), null));
        assertThrows(ReglaNegocioException.class,
                () -> servicio.registrar(e.recepcion, e.solicitud(MANANA, SIETE_PM, 0), null));
        assertThrows(ReglaNegocioException.class, () -> servicio.registrar(e.recepcion,
                new SolicitudReserva(999, MANANA, SIETE_PM, 120, 2, null), null));
        assertThrows(ReglaNegocioException.class, () -> servicio.registrar(e.recepcion,
                new SolicitudReserva(null, MANANA, SIETE_PM, 120, 2, null), null));
        assertThrows(ReglaNegocioException.class, () -> servicio.registrar(e.recepcion,
                new SolicitudReserva(e.cliente.id(), MANANA, SIETE_PM, 120, 2, "x".repeat(251)), null));
    }

    @Test
    void consultaReservasConFiltros() {
        servicio.registrar(e.recepcion, e.solicitud(MANANA, SIETE_PM, 4), e.mesa2.id());
        servicio.registrar(e.recepcion, e.solicitud(MANANA, SIETE_PM, 2), null);

        assertEquals(2, servicio.buscar(null).size());
        assertEquals(1, servicio.buscar(new FiltroReservas(MANANA, EstadoReserva.PENDIENTE, null)).size());
        assertEquals(Integer.valueOf(2), servicio.buscar(new FiltroReservas(null, EstadoReserva.CONFIRMADA, "Quispe"))
                .get(0).numeroMesa());
    }
}
