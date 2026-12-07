package pe.rinconcusqueno.controlador;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import pe.rinconcusqueno.config.ParametrosNegocio;
import pe.rinconcusqueno.modelo.Cliente;
import pe.rinconcusqueno.modelo.FiltroReservas;
import pe.rinconcusqueno.modelo.Mesa;
import pe.rinconcusqueno.modelo.Reserva;
import pe.rinconcusqueno.modelo.ReservaDetalle;
import pe.rinconcusqueno.modelo.Rol;
import pe.rinconcusqueno.modelo.SolicitudReserva;
import pe.rinconcusqueno.servicio.ResultadoDisponibilidad;
import pe.rinconcusqueno.servicio.ServicioClientes;
import pe.rinconcusqueno.servicio.ServicioReservas;
import pe.rinconcusqueno.servicio.Sesion;
import pe.rinconcusqueno.servicio.ValidadorDisponibilidad;

/**
 * Controlador MVC de recepcion (CU01 a CU08). Recibe los eventos de la vista, agrega la
 * sesion actual y delega en la capa de servicio; la vista nunca accede a los DAO.
 */
public final class ControladorReserva {

    private final Sesion sesion;
    private final ServicioReservas reservas;
    private final ServicioClientes clientes;
    private final ValidadorDisponibilidad validador;
    private final ParametrosNegocio parametros;

    public ControladorReserva(Sesion sesion, ServicioReservas reservas, ServicioClientes clientes,
                              ValidadorDisponibilidad validador, ParametrosNegocio parametros) {
        this.sesion = sesion;
        this.reservas = reservas;
        this.clientes = clientes;
        this.validador = validador;
        this.parametros = parametros;
    }

    public ParametrosNegocio parametros() {
        return parametros;
    }

    /** Solo el recepcionista registra y modifica; el administrador consulta. */
    public boolean puedeOperarReservas() {
        return sesion.tieneRol(Rol.RECEPCIONISTA);
    }

    public Optional<Cliente> buscarClientePorTelefono(String telefono) {
        return clientes.buscarPorTelefono(telefono);
    }

    public Optional<Cliente> buscarClientePorId(int idCliente) {
        return clientes.buscarPorId(idCliente);
    }

    public List<Cliente> buscarClientes(String texto) {
        return clientes.buscar(texto);
    }

    public Cliente guardarCliente(Cliente cliente) {
        return cliente.id() == null ? clientes.registrar(sesion, cliente) : clientes.actualizar(sesion, cliente);
    }

    public ResultadoDisponibilidad consultarDisponibilidad(LocalDate fecha, LocalTime hora, int duracion,
                                                          int personas) {
        return validador.consultar(fecha, hora, duracion, personas, null);
    }

    /** CU03-A1: horarios cercanos con mesas libres cuando el turno pedido esta lleno. */
    public List<LocalTime> sugerirHorarios(LocalDate fecha, LocalTime hora, int duracion, int personas) {
        return validador.sugerirHorarios(fecha, hora, duracion, personas, null);
    }

    public Reserva registrarReserva(SolicitudReserva solicitud, Integer idMesa) {
        return reservas.registrar(sesion, solicitud, idMesa);
    }

    public Reserva modificarReserva(int idReserva, SolicitudReserva solicitud) {
        return reservas.modificar(sesion, idReserva, solicitud);
    }

    public Reserva cancelarReserva(int idReserva) {
        return reservas.cancelar(sesion, idReserva);
    }

    public Reserva confirmarReserva(int idReserva, int idMesa) {
        return reservas.confirmar(sesion, idReserva, idMesa);
    }

    public Reserva cambiarMesa(int idReserva, int idMesa) {
        return reservas.cambiarMesa(sesion, idReserva, idMesa);
    }

    public Reserva completarReserva(int idReserva) {
        return reservas.completar(sesion, idReserva);
    }

    public List<Mesa> mesasLibresPara(int idReserva) {
        return reservas.mesasLibresPara(idReserva);
    }

    public List<ReservaDetalle> buscarReservas(FiltroReservas filtro) {
        return reservas.buscar(filtro);
    }
}
