package pe.rinconcusqueno.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalTime;
import java.util.Properties;
import org.junit.jupiter.api.Test;
import pe.rinconcusqueno.comun.ReglaNegocioException;

class ParametrosNegocioTest {

    private final ParametrosNegocio parametros = ParametrosNegocio.porDefecto();

    @Test
    void laDuracionEstandarEsDe120Minutos() {
        assertEquals(120, parametros.duracionEstandarMinutos());
        assertEquals(120, ParametrosNegocio.cargar().duracionEstandarMinutos());
    }

    @Test
    void aceptaUnaReservaDentroDelHorarioDeAtencion() {
        assertEquals(LocalTime.of(21, 0), parametros.validarFranja(LocalTime.of(19, 0), 120).fin());
        assertEquals(LocalTime.of(23, 0), parametros.validarFranja(LocalTime.of(21, 0), 120).fin());
    }

    @Test
    void rechazaReservasFueraDelHorarioOConDuracionInvalida() {
        assertThrows(ReglaNegocioException.class, () -> parametros.validarFranja(LocalTime.of(10, 0), 120));
        assertThrows(ReglaNegocioException.class, () -> parametros.validarFranja(LocalTime.of(21, 30), 120));
        assertThrows(ReglaNegocioException.class, () -> parametros.validarFranja(LocalTime.of(19, 0), 20));
        assertThrows(ReglaNegocioException.class, () -> parametros.validarFranja(LocalTime.of(19, 0), 300));
        assertThrows(ReglaNegocioException.class, () -> parametros.validarFranja(null, 120));
    }

    @Test
    void leeLaDuracionDesdePropiedadesSinTocarElCodigo() {
        Properties propiedades = new Properties();
        propiedades.setProperty("reserva.duracion.estandar", "90");
        propiedades.setProperty("restaurante.hora.cierre", "22:00");
        ParametrosNegocio festivo = ParametrosNegocio.desde(propiedades);
        assertEquals(90, festivo.duracionEstandarMinutos());
        assertEquals(LocalTime.of(22, 0), festivo.horaCierre());
        assertEquals(11 * 60 - 0, festivo.minutosAtencionPorDia());
    }

    @Test
    void rechazaConfiguracionesIncoherentes() {
        Properties numeroInvalido = new Properties();
        numeroInvalido.setProperty("reserva.duracion.estandar", "dos horas");
        assertThrows(IllegalArgumentException.class, () -> ParametrosNegocio.desde(numeroInvalido));
        assertThrows(IllegalArgumentException.class, () -> new ParametrosNegocio(
                120, 30, 240, LocalTime.of(23, 0), LocalTime.of(11, 0), 30, 20, 5));
        assertThrows(IllegalArgumentException.class, () -> new ParametrosNegocio(
                300, 30, 240, LocalTime.of(11, 0), LocalTime.of(23, 0), 30, 20, 5));
    }
}
