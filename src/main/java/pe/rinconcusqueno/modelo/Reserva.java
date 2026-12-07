package pe.rinconcusqueno.modelo;

import java.time.LocalDate;
import java.time.LocalTime;

/** Compromiso de ocupacion de una mesa en un intervalo horario definido. */
public record Reserva(
        Integer id,
        int idCliente,
        Integer idMesa,
        int idUsuarioCrea,
        LocalDate fecha,
        LocalTime horaInicio,
        int duracionMinutos,
        int cantidadPersonas,
        EstadoReserva estado,
        String observacion) {

    public FranjaHoraria franja() {
        return FranjaHoraria.desde(horaInicio, duracionMinutos);
    }

    public LocalTime horaFin() {
        return horaInicio.plusMinutes(duracionMinutos);
    }

    public boolean tieneMesa() {
        return idMesa != null;
    }

    public Reserva conId(int nuevoId) {
        return new Reserva(nuevoId, idCliente, idMesa, idUsuarioCrea, fecha, horaInicio,
                duracionMinutos, cantidadPersonas, estado, observacion);
    }

    public Reserva conEstado(EstadoReserva nuevoEstado) {
        return new Reserva(id, idCliente, idMesa, idUsuarioCrea, fecha, horaInicio,
                duracionMinutos, cantidadPersonas, nuevoEstado, observacion);
    }

    public Reserva conMesa(Integer nuevaMesa, EstadoReserva nuevoEstado) {
        return new Reserva(id, idCliente, nuevaMesa, idUsuarioCrea, fecha, horaInicio,
                duracionMinutos, cantidadPersonas, nuevoEstado, observacion);
    }

    /** Copia con los datos editables (CU04) reemplazados; conserva mesa, estado y creador. */
    public Reserva conDatos(SolicitudReserva datos) {
        return new Reserva(id, idCliente, idMesa, idUsuarioCrea, datos.fecha(), datos.horaInicio(),
                datos.duracionMinutos(), datos.cantidadPersonas(), estado, datos.observacion());
    }
}
