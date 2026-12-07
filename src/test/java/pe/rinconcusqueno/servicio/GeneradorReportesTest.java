package pe.rinconcusqueno.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static pe.rinconcusqueno.soporte.Escenario.MANANA;
import static pe.rinconcusqueno.soporte.Escenario.SIETE_PM;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import pe.rinconcusqueno.comun.AccesoDenegadoException;
import pe.rinconcusqueno.comun.ReglaNegocioException;
import pe.rinconcusqueno.modelo.EstadoReserva;
import pe.rinconcusqueno.modelo.Reserva;
import pe.rinconcusqueno.soporte.Escenario;

class GeneradorReportesTest {

    private final Escenario e = new Escenario();

    @TempDir
    Path carpeta;

    private Reporte generarConDatos() {
        e.reservas.registrar(e.recepcion, e.solicitud(MANANA, SIETE_PM, 4), e.mesa2.id());
        Reserva otra = e.reservas.registrar(e.recepcion, e.solicitud(MANANA, LocalTime.of(13, 0), 4), e.mesa2.id());
        e.reservas.completar(e.recepcion, otra.id());
        Reserva cancelada = e.reservas.registrar(e.recepcion, e.solicitud(MANANA, SIETE_PM, 2), e.mesa1.id());
        e.reservas.cancelar(e.recepcion, cancelada.id());
        return e.reportes.generar(e.admin, MANANA, MANANA);
    }

    @Test
    void cuentaReservasPorEstado() {
        Reporte reporte = generarConDatos();

        assertEquals(1, reporte.totalesPorEstado().get(EstadoReserva.CONFIRMADA));
        assertEquals(1, reporte.totalesPorEstado().get(EstadoReserva.COMPLETADA));
        assertEquals(1, reporte.totalesPorEstado().get(EstadoReserva.CANCELADA));
        assertEquals(0, reporte.totalesPorEstado().get(EstadoReserva.PENDIENTE));
        assertEquals(3, reporte.totalReservas());
    }

    @Test
    void calculaLaOcupacionSoloConReservasAtendidas() {
        Reporte reporte = generarConDatos();
        OcupacionMesa mesa1 = reporte.ocupacion().get(0);
        OcupacionMesa mesa2 = reporte.ocupacion().get(1);

        // 240 minutos de 720 minutos de atencion (11:00 a 23:00) = 33.3 %
        assertEquals(2, mesa2.reservasAtendidas());
        assertEquals(240, mesa2.minutosOcupados());
        assertEquals(33.3, mesa2.porcentajeOcupacion());
        assertEquals(0, mesa1.minutosOcupados());
    }

    @Test
    void validaElRangoYElRol() {
        assertThrows(AccesoDenegadoException.class, () -> e.reportes.generar(e.recepcion, MANANA, MANANA));
        assertThrows(ReglaNegocioException.class, () -> e.reportes.generar(e.admin, MANANA, MANANA.minusDays(1)));
        assertThrows(ReglaNegocioException.class, () -> e.reportes.generar(e.admin, MANANA, MANANA.plusDays(400)));
        assertThrows(ReglaNegocioException.class, () -> e.reportes.generar(e.admin, null, MANANA));
        ReglaNegocioException vacio = assertThrows(ReglaNegocioException.class,
                () -> e.reportes.generar(e.admin, MANANA, MANANA));
        assertTrue(vacio.getMessage().contains("No existen reservas"));
    }

    @Test
    void exportaElReporteACsvParaExcel() throws IOException {
        Path archivo = carpeta.resolve("reporte.csv");

        ExportadorCsv.exportar(generarConDatos(), archivo);

        List<String> lineas = Files.readAllLines(archivo);
        assertTrue(lineas.get(0).startsWith("﻿Reporte de reservas"));
        assertTrue(lineas.contains("Confirmada;1"));
        assertTrue(lineas.contains("2;4;2;240;33.3"));
    }

    @Test
    void escapaCeldasPeligrosasOConSeparadores() {
        assertEquals("'=SUMA(A1)", ExportadorCsv.escapar("=SUMA(A1)"));
        assertEquals("\"a;b\"", ExportadorCsv.escapar("a;b"));
        assertEquals("\"di \"\"hola\"\"\"", ExportadorCsv.escapar("di \"hola\""));
        assertEquals("", ExportadorCsv.escapar(null));
        assertFalse(ExportadorCsv.escapar("Mesa").startsWith("'"));
    }
}
