package pe.rinconcusqueno.servicio;

import java.time.LocalDate;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import pe.rinconcusqueno.modelo.EstadoReserva;

/** CU11 - Reporte consolidado de reservas por estado y ocupacion de mesas en un rango de fechas. */
public record Reporte(LocalDate desde, LocalDate hasta, Map<EstadoReserva, Integer> totalesPorEstado,
                      List<OcupacionMesa> ocupacion) {

    public Reporte {
        totalesPorEstado = Collections.unmodifiableMap(new EnumMap<>(totalesPorEstado));
        ocupacion = List.copyOf(ocupacion);
    }

    public int totalReservas() {
        return totalesPorEstado.values().stream().mapToInt(Integer::intValue).sum();
    }
}
