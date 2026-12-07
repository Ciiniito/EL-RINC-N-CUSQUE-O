package pe.rinconcusqueno.modelo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalTime;
import org.junit.jupiter.api.Test;
import pe.rinconcusqueno.comun.ReglaNegocioException;

class FranjaHorariaTest {

    private static FranjaHoraria franja(int hora, int minuto, int duracion) {
        return FranjaHoraria.desde(LocalTime.of(hora, minuto), duracion);
    }

    @Test
    void calculaHoraFinSumandoLaDuracion() {
        assertEquals(LocalTime.of(21, 0), franja(19, 0, 120).fin());
    }

    @Test
    void detectaCruceCuandoUnaReservaEmpiezaAntesDeQueTermineLaOtra() {
        assertTrue(franja(19, 0, 120).seSolapaCon(franja(20, 0, 120)));
        assertTrue(franja(20, 0, 120).seSolapaCon(franja(19, 0, 120)));
    }

    @Test
    void detectaCruceCuandoUnaFranjaContieneALaOtra() {
        assertTrue(franja(18, 0, 240).seSolapaCon(franja(19, 0, 60)));
    }

    @Test
    void franjasConsecutivasNoSeCruzan() {
        assertFalse(franja(19, 0, 120).seSolapaCon(franja(21, 0, 120)));
        assertFalse(franja(21, 0, 120).seSolapaCon(franja(19, 0, 120)));
    }

    @Test
    void rechazaReservasQuePasanLaMedianoche() {
        assertThrows(ReglaNegocioException.class, () -> franja(23, 0, 120));
    }

    @Test
    void rechazaDuracionNoPositivaYFinAnteriorAlInicio() {
        assertThrows(ReglaNegocioException.class, () -> franja(19, 0, 0));
        assertThrows(ReglaNegocioException.class,
                () -> new FranjaHoraria(LocalTime.of(20, 0), LocalTime.of(19, 0)));
    }
}
