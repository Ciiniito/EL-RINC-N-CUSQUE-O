package pe.rinconcusqueno.servicio;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import pe.rinconcusqueno.config.ParametrosNegocio;
import pe.rinconcusqueno.modelo.EstadoMesa;
import pe.rinconcusqueno.modelo.FranjaHoraria;
import pe.rinconcusqueno.modelo.Mesa;
import pe.rinconcusqueno.modelo.Reserva;
import pe.rinconcusqueno.persistencia.MesaDAO;
import pe.rinconcusqueno.persistencia.ReservaDAO;

/**
 * CU03 - Consultar disponibilidad. Una mesa esta libre si esta 'Disponible', su capacidad
 * alcanza y no tiene reservas activas que se crucen con [horaInicio, horaFin] (RF12).
 * Tambien sugiere horarios alternativos cuando el turno pedido esta lleno (CU02-A2).
 */
public final class ValidadorDisponibilidad {

    private final MesaDAO mesas;
    private final ReservaDAO reservas;
    private final ParametrosNegocio parametros;
    private final Clock reloj;

    public ValidadorDisponibilidad(MesaDAO mesas, ReservaDAO reservas, ParametrosNegocio parametros, Clock reloj) {
        this.mesas = mesas;
        this.reservas = reservas;
        this.parametros = parametros;
        this.reloj = reloj;
    }

    /**
     * @param excluirReserva id de la reserva que se esta modificando (no choca consigo misma), o null
     */
    public ResultadoDisponibilidad consultar(LocalDate fecha, LocalTime horaInicio, int duracionMinutos,
                                             int cantidadPersonas, Integer excluirReserva) {
        FranjaHoraria franja = parametros.validarFranja(horaInicio, duracionMinutos);
        List<Reserva> activas = activasDelDia(fecha, excluirReserva);
        List<DisponibilidadMesa> evaluadas = mesasDelSalon().stream()
                .map(mesa -> evaluar(mesa, franja, cantidadPersonas, activas))
                .toList();
        return new ResultadoDisponibilidad(fecha, franja, cantidadPersonas, evaluadas);
    }

    /** Horarios de inicio con al menos una mesa libre, ordenados por cercania a la hora deseada. */
    public List<LocalTime> sugerirHorarios(LocalDate fecha, LocalTime horaDeseada, int duracionMinutos,
                                           int cantidadPersonas, Integer excluirReserva) {
        List<Reserva> activas = activasDelDia(fecha, excluirReserva);
        List<Mesa> salon = mesasDelSalon();
        LocalDateTime ahora = LocalDateTime.now(reloj);
        LocalTime ultimoInicio = parametros.horaCierre().minusMinutes(duracionMinutos);
        return parametros.horaApertura().isAfter(ultimoInicio)
                ? List.of()
                : candidatos(ultimoInicio).stream()
                        .filter(hora -> !hora.equals(horaDeseada))
                        .filter(hora -> LocalDateTime.of(fecha, hora).isAfter(ahora))
                        .filter(hora -> hayMesaLibre(salon, FranjaHoraria.desde(hora, duracionMinutos),
                                cantidadPersonas, activas))
                        .sorted(Comparator.comparingLong(hora -> Math.abs(Duration.between(horaDeseada, hora).toMinutes())))
                        .limit(parametros.maximoSugerencias())
                        .sorted()
                        .toList();
    }

    private List<LocalTime> candidatos(LocalTime ultimoInicio) {
        int pasos = (int) (Duration.between(parametros.horaApertura(), ultimoInicio).toMinutes()
                / parametros.intervaloMinutos());
        return java.util.stream.IntStream.rangeClosed(0, pasos)
                .mapToObj(i -> parametros.horaApertura().plusMinutes((long) i * parametros.intervaloMinutos()))
                .toList();
    }

    private boolean hayMesaLibre(List<Mesa> salon, FranjaHoraria franja, int personas, List<Reserva> activas) {
        return salon.stream().anyMatch(mesa -> evaluar(mesa, franja, personas, activas).estaLibre());
    }

    private DisponibilidadMesa evaluar(Mesa mesa, FranjaHoraria franja, int personas, List<Reserva> activas) {
        if (!mesa.esOperativa()) {
            return new DisponibilidadMesa(mesa, SituacionMesa.NO_OPERATIVA, null);
        }
        if (!mesa.admite(personas)) {
            return new DisponibilidadMesa(mesa, SituacionMesa.CAPACIDAD_INSUFICIENTE, null);
        }
        Optional<FranjaHoraria> cruce = activas.stream()
                .filter(r -> mesa.id().equals(r.idMesa()))
                .map(Reserva::franja)
                .filter(franja::seSolapaCon)
                .findFirst();
        return cruce
                .map(conflicto -> new DisponibilidadMesa(mesa, SituacionMesa.OCUPADA, conflicto))
                .orElseGet(() -> new DisponibilidadMesa(mesa, SituacionMesa.LIBRE, null));
    }

    private List<Reserva> activasDelDia(LocalDate fecha, Integer excluirReserva) {
        return reservas.listarActivasPorFecha(fecha).stream()
                .filter(r -> excluirReserva == null || !excluirReserva.equals(r.id()))
                .toList();
    }

    /** Las mesas inactivas no forman parte del salon; las de mantenimiento se muestran bloqueadas. */
    private List<Mesa> mesasDelSalon() {
        return mesas.listarTodas().stream().filter(m -> m.estado() != EstadoMesa.INACTIVA).toList();
    }
}
