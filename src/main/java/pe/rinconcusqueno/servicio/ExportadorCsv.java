package pe.rinconcusqueno.servicio;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import pe.rinconcusqueno.modelo.EstadoReserva;

/** Exporta el reporte (CU11) a CSV con separador ';' para abrirlo directamente en Excel. */
public final class ExportadorCsv {

    private static final String SEPARADOR = ";";
    private static final String BOM_UTF8 = "﻿";

    private ExportadorCsv() {
    }

    public static void exportar(Reporte reporte, Path destino) throws IOException {
        Files.writeString(destino, BOM_UTF8 + String.join("\r\n", lineas(reporte)) + "\r\n", StandardCharsets.UTF_8);
    }

    static List<String> lineas(Reporte reporte) {
        List<String> lineas = new ArrayList<>();
        lineas.add(fila("Reporte de reservas - El Rincón Cusqueño"));
        lineas.add(fila("Desde", reporte.desde().toString(), "Hasta", reporte.hasta().toString()));
        lineas.add("");
        lineas.add(fila("Estado", "Cantidad"));
        for (EstadoReserva estado : EstadoReserva.values()) {
            lineas.add(fila(estado.toString(), String.valueOf(reporte.totalesPorEstado().get(estado))));
        }
        lineas.add(fila("Total", String.valueOf(reporte.totalReservas())));
        lineas.add("");
        lineas.add(fila("Mesa", "Capacidad", "Reservas atendidas", "Minutos ocupados", "% ocupación"));
        for (OcupacionMesa o : reporte.ocupacion()) {
            lineas.add(fila(String.valueOf(o.numeroMesa()), String.valueOf(o.capacidad()),
                    String.valueOf(o.reservasAtendidas()), String.valueOf(o.minutosOcupados()),
                    String.format(Locale.ROOT, "%.1f", o.porcentajeOcupacion())));
        }
        return lineas;
    }

    private static String fila(String... celdas) {
        List<String> escapadas = new ArrayList<>();
        for (String celda : celdas) {
            escapadas.add(escapar(celda));
        }
        return String.join(SEPARADOR, escapadas);
    }

    /** Evita la inyeccion de formulas en Excel y escapa comillas y separadores. */
    static String escapar(String valor) {
        String texto = valor == null ? "" : valor;
        if (!texto.isEmpty() && "=+-@".indexOf(texto.charAt(0)) >= 0) {
            texto = "'" + texto;
        }
        if (texto.contains(SEPARADOR) || texto.contains("\"") || texto.contains("\n")) {
            texto = "\"" + texto.replace("\"", "\"\"") + "\"";
        }
        return texto;
    }
}
