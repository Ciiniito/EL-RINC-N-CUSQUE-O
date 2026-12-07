package pe.rinconcusqueno.persistencia;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import pe.rinconcusqueno.modelo.FiltroReservas;
import pe.rinconcusqueno.modelo.Reserva;
import pe.rinconcusqueno.modelo.ReservaDetalle;

public interface ReservaDAO {

    /** Inserta en una transaccion que bloquea la mesa para evitar cruces concurrentes. */
    Reserva insertar(Reserva reserva);

    /** Actualiza en una transaccion que bloquea la mesa para evitar cruces concurrentes. */
    Reserva actualizar(Reserva reserva);

    Optional<Reserva> buscarPorId(int idReserva);

    /** Reservas Pendiente o Confirmada de una fecha. */
    List<Reserva> listarActivasPorFecha(LocalDate fecha);

    /** Reservas Pendiente o Confirmada de una mesa desde una fecha (inclusive). */
    List<Reserva> listarActivasDeMesaDesde(int idMesa, LocalDate desde);

    List<ReservaDetalle> buscar(FiltroReservas filtro);

    List<Reserva> listarPorRango(LocalDate desde, LocalDate hasta);
}
