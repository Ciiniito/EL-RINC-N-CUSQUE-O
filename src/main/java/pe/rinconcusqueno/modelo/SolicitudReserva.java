package pe.rinconcusqueno.modelo;

import java.time.LocalDate;
import java.time.LocalTime;

/** Datos que el recepcionista ingresa para registrar o modificar una reserva. */
public record SolicitudReserva(
        Integer idCliente,
        LocalDate fecha,
        LocalTime horaInicio,
        int duracionMinutos,
        int cantidadPersonas,
        String observacion) {
}
