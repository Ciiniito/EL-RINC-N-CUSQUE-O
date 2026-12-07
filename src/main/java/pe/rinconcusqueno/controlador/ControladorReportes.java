package pe.rinconcusqueno.controlador;

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDate;
import pe.rinconcusqueno.servicio.ExportadorCsv;
import pe.rinconcusqueno.servicio.GeneradorReportes;
import pe.rinconcusqueno.servicio.Reporte;
import pe.rinconcusqueno.servicio.Sesion;

/** Controlador MVC de CU11 - Generar reportes. */
public final class ControladorReportes {

    private final Sesion sesion;
    private final GeneradorReportes generador;

    public ControladorReportes(Sesion sesion, GeneradorReportes generador) {
        this.sesion = sesion;
        this.generador = generador;
    }

    public Reporte generar(LocalDate desde, LocalDate hasta) {
        return generador.generar(sesion, desde, hasta);
    }

    public void exportarCsv(Reporte reporte, Path destino) throws IOException {
        ExportadorCsv.exportar(reporte, destino);
    }
}
