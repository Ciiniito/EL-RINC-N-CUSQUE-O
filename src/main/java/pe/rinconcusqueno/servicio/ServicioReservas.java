package pe.rinconcusqueno.servicio;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import pe.rinconcusqueno.comun.ReglaNegocioException;
import pe.rinconcusqueno.comun.SinDisponibilidadException;
import pe.rinconcusqueno.comun.Validaciones;
import pe.rinconcusqueno.config.ParametrosNegocio;
import pe.rinconcusqueno.modelo.EstadoReserva;
import pe.rinconcusqueno.modelo.FiltroReservas;
import pe.rinconcusqueno.modelo.Mesa;
import pe.rinconcusqueno.modelo.Reserva;
import pe.rinconcusqueno.modelo.ReservaDetalle;
import pe.rinconcusqueno.modelo.Rol;
import pe.rinconcusqueno.modelo.SolicitudReserva;
import pe.rinconcusqueno.persistencia.FachadaDAO;

/**
 * Logica de reservas: CU02 Registrar, CU04 Modificar, CU05 Cancelar, CU06 Confirmar,
 * CU07 Asignar mesa y CU08 Consultar. Antes de persistir siempre valida la franja con
 * el ValidadorDisponibilidad; la base de datos repite la validacion con su trigger.
 */
public final class ServicioReservas {

    private static final int MAX_OBSERVACION = 250;

    private final FachadaDAO datos;
    private final ValidadorDisponibilidad validador;
    private final ParametrosNegocio parametros;
    private final Clock reloj;

    public ServicioReservas(FachadaDAO datos, ValidadorDisponibilidad validador,
                            ParametrosNegocio parametros, Clock reloj) {
        this.datos = datos;
        this.validador = validador;
        this.parametros = parametros;
        this.reloj = reloj;
    }

    /** CU02. Con mesa queda 'Confirmada'; sin mesa queda 'Pendiente' (solo si hay cupo en la franja). */
    public Reserva registrar(Sesion sesion, SolicitudReserva solicitud, Integer idMesa) {
        sesion.exigirRol(Rol.RECEPCIONISTA);
        SolicitudReserva limpia = validarSolicitud(solicitud);
        ResultadoDisponibilidad disponibilidad = consultar(limpia, null);
        exigirCupo(disponibilidad, limpia, idMesa, null);
        EstadoReserva estado = idMesa == null ? EstadoReserva.PENDIENTE : EstadoReserva.CONFIRMADA;
        Reserva nueva = new Reserva(null, limpia.idCliente(), idMesa, sesion.idUsuario(), limpia.fecha(),
                limpia.horaInicio(), limpia.duracionMinutos(), limpia.cantidadPersonas(), estado,
                limpia.observacion());
        return datos.reservas().insertar(nueva);
    }

    /** CU04. Revalida la franja nueva; si se cruza, rechaza el cambio y conserva los datos originales. */
    public Reserva modificar(Sesion sesion, int idReserva, SolicitudReserva solicitud) {
        sesion.exigirRol(Rol.RECEPCIONISTA);
        Reserva actual = reservaActiva(idReserva);
        SolicitudReserva limpia = validarSolicitud(new SolicitudReserva(actual.idCliente(), solicitud.fecha(),
                solicitud.horaInicio(), solicitud.duracionMinutos(), solicitud.cantidadPersonas(),
                solicitud.observacion()));
        ResultadoDisponibilidad disponibilidad = consultar(limpia, idReserva);
        exigirCupo(disponibilidad, limpia, actual.idMesa(), idReserva);
        return datos.reservas().actualizar(actual.conDatos(limpia));
    }

    /** CU05. Cambia a 'Cancelada' conservando el historial y liberando la franja. */
    public Reserva cancelar(Sesion sesion, int idReserva) {
        sesion.exigirRol(Rol.RECEPCIONISTA);
        Reserva actual = reservaActiva(idReserva);
        return datos.reservas().actualizar(actual.conEstado(EstadoReserva.CANCELADA));
    }

    /** CU06 (incluye CU07). Vincula una mesa libre y pasa la reserva a 'Confirmada'. */
    public Reserva confirmar(Sesion sesion, int idReserva, int idMesa) {
        sesion.exigirRol(Rol.RECEPCIONISTA);
        Reserva actual = reservaActiva(idReserva);
        if (actual.estado() != EstadoReserva.PENDIENTE) {
            throw new ReglaNegocioException("Solo se pueden confirmar reservas en estado 'Pendiente'.");
        }
        return asignar(actual, idMesa);
    }

    /** CU07 sobre una reserva ya confirmada: cambia la mesa por otra libre en la misma franja. */
    public Reserva cambiarMesa(Sesion sesion, int idReserva, int idMesa) {
        sesion.exigirRol(Rol.RECEPCIONISTA);
        Reserva actual = reservaActiva(idReserva);
        if (actual.estado() != EstadoReserva.CONFIRMADA) {
            throw new ReglaNegocioException("Solo se puede cambiar la mesa de una reserva 'Confirmada'.");
        }
        return asignar(actual, idMesa);
    }

    /** Cierra el ciclo de una reserva atendida ('Confirmada' -> 'Completada'). */
    public Reserva completar(Sesion sesion, int idReserva) {
        sesion.exigirRol(Rol.RECEPCIONISTA);
        Reserva actual = existente(idReserva);
        if (actual.estado() != EstadoReserva.CONFIRMADA) {
            throw new ReglaNegocioException("Solo se pueden completar reservas en estado 'Confirmada'.");
        }
        return datos.reservas().actualizar(actual.conEstado(EstadoReserva.COMPLETADA));
    }

    /** Mesas libres para la franja de una reserva existente (lista de CU07). */
    public List<Mesa> mesasLibresPara(int idReserva) {
        Reserva reserva = existente(idReserva);
        return validador.consultar(reserva.fecha(), reserva.horaInicio(), reserva.duracionMinutos(),
                reserva.cantidadPersonas(), idReserva).mesasLibres();
    }

    /** CU08 - Consultar reservas (Recepcionista y Administrador). */
    public List<ReservaDetalle> buscar(FiltroReservas filtro) {
        return datos.reservas().buscar(filtro == null ? FiltroReservas.todas() : filtro);
    }

    private Reserva asignar(Reserva actual, int idMesa) {
        ResultadoDisponibilidad disponibilidad = validador.consultar(actual.fecha(), actual.horaInicio(),
                actual.duracionMinutos(), actual.cantidadPersonas(), actual.id());
        if (!disponibilidad.estaLibre(idMesa)) {
            throw new ReglaNegocioException("La mesa acaba de ocuparse o no es compatible. "
                    + "Actualice la lista y elija otra mesa.");
        }
        return datos.reservas().actualizar(actual.conMesa(idMesa, EstadoReserva.CONFIRMADA));
    }

    private ResultadoDisponibilidad consultar(SolicitudReserva s, Integer excluir) {
        return validador.consultar(s.fecha(), s.horaInicio(), s.duracionMinutos(), s.cantidadPersonas(), excluir);
    }

    /** Con mesa: esa mesa debe estar libre. Sin mesa: debe existir al menos una mesa libre (A2). */
    private void exigirCupo(ResultadoDisponibilidad disponibilidad, SolicitudReserva s, Integer idMesa,
                            Integer excluir) {
        boolean hayCupo = idMesa == null ? disponibilidad.hayDisponibilidad() : disponibilidad.estaLibre(idMesa);
        if (hayCupo) {
            return;
        }
        String motivo = idMesa == null
                ? "No hay mesas libres para " + s.cantidadPersonas() + " personas en la franja "
                : "La mesa elegida no está libre o no tiene capacidad en la franja ";
        throw new SinDisponibilidadException(motivo + disponibilidad.franja() + ".",
                validador.sugerirHorarios(s.fecha(), s.horaInicio(), s.duracionMinutos(),
                        s.cantidadPersonas(), excluir));
    }

    private SolicitudReserva validarSolicitud(SolicitudReserva s) {
        Validaciones.requerido(s, "Reserva");
        Validaciones.requerido(s.idCliente(), "Cliente");
        Validaciones.requerido(s.fecha(), "Fecha");
        Validaciones.requerido(s.horaInicio(), "Hora de inicio");
        Validaciones.enRango(s.cantidadPersonas(), 1, parametros.maximoPersonas(), "Cantidad de personas");
        parametros.validarFranja(s.horaInicio(), s.duracionMinutos());
        if (!LocalDateTime.of(s.fecha(), s.horaInicio()).isAfter(LocalDateTime.now(reloj))) {
            throw new ReglaNegocioException("La fecha y hora de la reserva deben ser futuras.");
        }
        datos.clientes().buscarPorId(s.idCliente())
                .orElseThrow(() -> new ReglaNegocioException("El cliente seleccionado no existe."));
        return new SolicitudReserva(s.idCliente(), s.fecha(), s.horaInicio(), s.duracionMinutos(),
                s.cantidadPersonas(), Validaciones.textoOpcional(s.observacion(), "Observación", MAX_OBSERVACION));
    }

    private Reserva existente(int idReserva) {
        return datos.reservas().buscarPorId(idReserva)
                .orElseThrow(() -> new ReglaNegocioException("La reserva ya no existe."));
    }

    /** A1 de CU05: una reserva 'Cancelada' o 'Completada' ya no admite cambios. */
    private Reserva reservaActiva(int idReserva) {
        Reserva reserva = existente(idReserva);
        if (!reserva.estado().esActiva()) {
            throw new ReglaNegocioException("La reserva está '" + reserva.estado()
                    + "' y ya no admite cambios.");
        }
        return reserva;
    }
}
