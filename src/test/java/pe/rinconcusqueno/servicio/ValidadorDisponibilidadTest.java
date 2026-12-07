package pe.rinconcusqueno.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static pe.rinconcusqueno.soporte.Escenario.HOY;
import static pe.rinconcusqueno.soporte.Escenario.MANANA;
import static pe.rinconcusqueno.soporte.Escenario.SIETE_PM;

import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import pe.rinconcusqueno.modelo.EstadoMesa;
import pe.rinconcusqueno.modelo.Mesa;
import pe.rinconcusqueno.soporte.Escenario;

class ValidadorDisponibilidadTest {

    private final Escenario e = new Escenario();

    private Map<Integer, SituacionMesa> situaciones(ResultadoDisponibilidad resultado) {
        return resultado.mesas().stream().collect(Collectors.toMap(d -> d.mesa().numero(), DisponibilidadMesa::situacion));
    }

    @Test
    void clasificaCadaMesaSegunEstadoCapacidadYCruce() {
        e.reservas.registrar(e.recepcion, e.solicitud(MANANA, LocalTime.of(18, 30), 4), e.mesa2.id());

        ResultadoDisponibilidad resultado = e.validador.consultar(MANANA, SIETE_PM, 120, 4, null);

        Map<Integer, SituacionMesa> s = situaciones(resultado);
        assertEquals(SituacionMesa.CAPACIDAD_INSUFICIENTE, s.get(1));
        assertEquals(SituacionMesa.OCUPADA, s.get(2));
        assertEquals(SituacionMesa.LIBRE, s.get(3));
        assertEquals(SituacionMesa.LIBRE, s.get(4));
        assertEquals(SituacionMesa.NO_OPERATIVA, s.get(5));
        assertEquals(List.of(e.mesa3, e.mesa4), resultado.mesasLibres());
        assertEquals(LocalTime.of(21, 0), resultado.franja().fin());
    }

    @Test
    void informaLaFranjaQueProvocaElCruce() {
        e.reservas.registrar(e.recepcion, e.solicitud(MANANA, LocalTime.of(18, 30), 4), e.mesa2.id());

        DisponibilidadMesa mesa2 = e.validador.consultar(MANANA, SIETE_PM, 120, 4, null).mesas().stream()
                .filter(d -> d.mesa().equals(e.mesa2)).findFirst().orElseThrow();

        assertEquals(LocalTime.of(18, 30), mesa2.conflicto().inicio());
        assertEquals(LocalTime.of(20, 30), mesa2.conflicto().fin());
    }

    @Test
    void lasMesasInactivasNoAparecenEnElSalon() {
        e.datos.mesas.actualizar(new Mesa(e.mesa4.id(), 4, 6, EstadoMesa.INACTIVA));

        ResultadoDisponibilidad resultado = e.validador.consultar(MANANA, SIETE_PM, 120, 2, null);

        assertFalse(resultado.mesas().stream().anyMatch(d -> d.mesa().numero() == 4));
    }

    @Test
    void laReservaQueSeModificaNoChocaConsigoMisma() {
        int id = e.reservas.registrar(e.recepcion, e.solicitud(MANANA, SIETE_PM, 4), e.mesa2.id()).id();

        assertFalse(e.validador.consultar(MANANA, SIETE_PM, 120, 4, null).estaLibre(e.mesa2.id()));
        assertTrue(e.validador.consultar(MANANA, SIETE_PM, 120, 4, id).estaLibre(e.mesa2.id()));
    }

    @Test
    void sugiereLosHorariosLibresMasCercanosALaHoraPedida() {
        ocuparTodasLasMesasDeCuatro(SIETE_PM);

        List<LocalTime> sugeridos = e.validador.sugerirHorarios(MANANA, SIETE_PM, 120, 4, null);

        // Bloqueadas: inicios de 17:30 a 20:30. Las 5 mas cercanas a las 19:00, en orden.
        assertEquals(List.of(LocalTime.of(15, 30), LocalTime.of(16, 0), LocalTime.of(16, 30),
                LocalTime.of(17, 0), LocalTime.of(21, 0)), sugeridos);
        assertFalse(sugeridos.contains(SIETE_PM));
    }

    @Test
    void noSugiereHorariosQueYaPasaron() {
        java.time.Clock tresDeLaTarde = java.time.Clock.fixed(
                HOY.atTime(15, 0).atZone(Escenario.ZONA).toInstant(), Escenario.ZONA);
        ValidadorDisponibilidad validador = new ValidadorDisponibilidad(
                e.datos.mesas, e.datos.reservas, e.parametros, tresDeLaTarde);

        List<LocalTime> sugeridos = validador.sugerirHorarios(HOY, LocalTime.of(12, 0), 120, 2, null);

        assertEquals(List.of(LocalTime.of(15, 30), LocalTime.of(16, 0), LocalTime.of(16, 30),
                LocalTime.of(17, 0), LocalTime.of(17, 30)), sugeridos);
        assertTrue(e.validador.sugerirHorarios(MANANA, SIETE_PM, 240, 50, null).isEmpty());
    }

    @Test
    void noSugiereNadaSiLaDuracionNoCabeEnElHorario() {
        Escenario corto = new Escenario();
        ValidadorDisponibilidad validador = new ValidadorDisponibilidad(corto.datos.mesas, corto.datos.reservas,
                new pe.rinconcusqueno.config.ParametrosNegocio(60, 30, 240, LocalTime.of(20, 0),
                        LocalTime.of(21, 0), 30, 20, 5), corto.reloj);

        assertTrue(validador.sugerirHorarios(MANANA, LocalTime.of(20, 0), 120, 2, null).isEmpty());
    }

    private void ocuparTodasLasMesasDeCuatro(LocalTime hora) {
        Function<Mesa, Object> ocupar = mesa ->
                e.reservas.registrar(e.recepcion, e.solicitud(MANANA, hora, 4), mesa.id());
        List.of(e.mesa2, e.mesa3, e.mesa4).forEach(ocupar::apply);
    }
}
