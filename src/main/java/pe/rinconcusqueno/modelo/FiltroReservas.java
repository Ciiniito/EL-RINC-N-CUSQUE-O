package pe.rinconcusqueno.modelo;

import java.time.LocalDate;

/** Criterios opcionales de busqueda de reservas (CU08). Un campo null no filtra. */
public record FiltroReservas(LocalDate fecha, EstadoReserva estado, String textoCliente) {

    public static FiltroReservas todas() {
        return new FiltroReservas(null, null, null);
    }
}
