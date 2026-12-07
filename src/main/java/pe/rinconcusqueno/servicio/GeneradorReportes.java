package pe.rinconcusqueno.servicio;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import pe.rinconcusqueno.comun.ReglaNegocioException;
import pe.rinconcusqueno.comun.Validaciones;
import pe.rinconcusqueno.config.ParametrosNegocio;
import pe.rinconcusqueno.modelo.EstadoReserva;
import pe.rinconcusqueno.modelo.Mesa;
import pe.rinconcusqueno.modelo.Reserva;
import pe.rinconcusqueno.modelo.Rol;
import pe.rinconcusqueno.persistencia.MesaDAO;
import pe.rinconcusqueno.persistencia.ReservaDAO;

/** CU11 - Generar reportes (Administrador). */
public final class GeneradorReportes {

    static final int MAXIMO_DIAS = 366;
    private static final double CIEN = 100.0;

    private final ReservaDAO reservas;
    private final MesaDAO mesas;
    private final ParametrosNegocio parametros;

    public GeneradorReportes(ReservaDAO reservas, MesaDAO mesas, ParametrosNegocio parametros) {
        this.reservas = reservas;
        this.mesas = mesas;
        this.parametros = parametros;
    }

    public Reporte generar(Sesion sesion, LocalDate desde, LocalDate hasta) {
        sesion.exigirRol(Rol.ADMINISTRADOR);
        Validaciones.requerido(desde, "Desde");
        Validaciones.requerido(hasta, "Hasta");
        if (hasta.isBefore(desde)) {
            throw new ReglaNegocioException("La fecha \"Hasta\" no puede ser anterior a \"Desde\".");
        }
        long dias = ChronoUnit.DAYS.between(desde, hasta) + 1;
        if (dias > MAXIMO_DIAS) {
            throw new ReglaNegocioException("El rango máximo del reporte es de " + MAXIMO_DIAS + " días.");
        }
        List<Reserva> delPeriodo = reservas.listarPorRango(desde, hasta);
        if (delPeriodo.isEmpty()) {
            throw new ReglaNegocioException("No existen reservas para el rango de fechas consultado.");
        }
        return new Reporte(desde, hasta, totalesPorEstado(delPeriodo), ocupacion(delPeriodo, dias));
    }

    private static Map<EstadoReserva, Integer> totalesPorEstado(List<Reserva> delPeriodo) {
        Map<EstadoReserva, Integer> contados = delPeriodo.stream()
                .collect(Collectors.groupingBy(Reserva::estado, Collectors.summingInt(r -> 1)));
        return Arrays.stream(EstadoReserva.values())
                .collect(Collectors.toMap(Function.identity(), e -> contados.getOrDefault(e, 0)));
    }

    /** Solo cuentan las reservas que realmente usaron la mesa: Confirmada o Completada. */
    private List<OcupacionMesa> ocupacion(List<Reserva> delPeriodo, long dias) {
        double minutosDisponibles = (double) dias * parametros.minutosAtencionPorDia();
        return mesas.listarTodas().stream()
                .map(mesa -> ocupacionDe(mesa, delPeriodo, minutosDisponibles))
                .toList();
    }

    private static OcupacionMesa ocupacionDe(Mesa mesa, List<Reserva> delPeriodo, double minutosDisponibles) {
        List<Reserva> atendidas = delPeriodo.stream()
                .filter(r -> mesa.id().equals(r.idMesa()))
                .filter(r -> r.estado() == EstadoReserva.CONFIRMADA || r.estado() == EstadoReserva.COMPLETADA)
                .toList();
        int minutos = atendidas.stream().mapToInt(Reserva::duracionMinutos).sum();
        double porcentaje = Math.round(minutos * CIEN * 10 / minutosDisponibles) / 10.0;
        return new OcupacionMesa(mesa.numero(), mesa.capacidad(), atendidas.size(), minutos, porcentaje);
    }
}
