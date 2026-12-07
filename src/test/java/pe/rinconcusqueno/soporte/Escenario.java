package pe.rinconcusqueno.soporte;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import pe.rinconcusqueno.config.ParametrosNegocio;
import pe.rinconcusqueno.modelo.Cliente;
import pe.rinconcusqueno.modelo.EstadoMesa;
import pe.rinconcusqueno.modelo.Mesa;
import pe.rinconcusqueno.modelo.Rol;
import pe.rinconcusqueno.modelo.SolicitudReserva;
import pe.rinconcusqueno.modelo.Usuario;
import pe.rinconcusqueno.servicio.GeneradorReportes;
import pe.rinconcusqueno.servicio.GestorMesas;
import pe.rinconcusqueno.servicio.GestorUsuarios;
import pe.rinconcusqueno.servicio.ServicioAutenticacion;
import pe.rinconcusqueno.servicio.ServicioClientes;
import pe.rinconcusqueno.servicio.ServicioReservas;
import pe.rinconcusqueno.servicio.Sesion;
import pe.rinconcusqueno.servicio.ValidadorDisponibilidad;

/**
 * Restaurante de prueba: hoy es 07/12/2026 10:00 (Lima). Mesas 1 (2p), 2 (4p), 3 (4p),
 * 4 (6p) y 5 (4p, en mantenimiento). Un cliente, un administrador y un recepcionista.
 */
public final class Escenario {

    public static final ZoneId ZONA = ZoneId.of("America/Lima");
    public static final LocalDate HOY = LocalDate.of(2026, 12, 7);
    public static final LocalDate MANANA = HOY.plusDays(1);
    public static final LocalTime SIETE_PM = LocalTime.of(19, 0);

    public final DatosEnMemoria datos = new DatosEnMemoria();
    public final ParametrosNegocio parametros = ParametrosNegocio.porDefecto();
    public final Clock reloj = Clock.fixed(LocalDateTime.of(HOY, LocalTime.of(10, 0)).atZone(ZONA).toInstant(), ZONA);
    public final ValidadorDisponibilidad validador =
            new ValidadorDisponibilidad(datos.mesas, datos.reservas, parametros, reloj);
    public final ServicioReservas reservas = new ServicioReservas(datos.fachada(), validador, parametros, reloj);
    public final ServicioClientes clientes = new ServicioClientes(datos.clientes);
    public final GestorMesas gestorMesas = new GestorMesas(datos.mesas, datos.reservas, reloj);
    public final GestorUsuarios gestorUsuarios = new GestorUsuarios(datos.usuarios);
    public final GeneradorReportes reportes = new GeneradorReportes(datos.reservas, datos.mesas, parametros);
    public final ServicioAutenticacion autenticacion = new ServicioAutenticacion(datos.usuarios, reloj);

    public final Mesa mesa1;
    public final Mesa mesa2;
    public final Mesa mesa3;
    public final Mesa mesa4;
    public final Mesa mesa5;
    public final Cliente cliente;
    public final Sesion admin;
    public final Sesion recepcion;

    public Escenario() {
        mesa1 = datos.mesas.insertar(new Mesa(null, 1, 2, EstadoMesa.DISPONIBLE));
        mesa2 = datos.mesas.insertar(new Mesa(null, 2, 4, EstadoMesa.DISPONIBLE));
        mesa3 = datos.mesas.insertar(new Mesa(null, 3, 4, EstadoMesa.DISPONIBLE));
        mesa4 = datos.mesas.insertar(new Mesa(null, 4, 6, EstadoMesa.DISPONIBLE));
        mesa5 = datos.mesas.insertar(new Mesa(null, 5, 4, EstadoMesa.MANTENIMIENTO));
        cliente = datos.clientes.insertar(new Cliente(null, "Carlos", "Quispe Mendoza", "984112390", null));
        admin = new Sesion(datos.usuarios.insertar(new Usuario(null, "admin", "$2a$hash", Rol.ADMINISTRADOR, true)));
        recepcion = new Sesion(datos.usuarios.insertar(
                new Usuario(null, "recepcion", "$2a$hash", Rol.RECEPCIONISTA, true)));
    }

    public SolicitudReserva solicitud(LocalDate fecha, LocalTime hora, int personas) {
        return new SolicitudReserva(cliente.id(), fecha, hora, parametros.duracionEstandarMinutos(), personas, null);
    }
}
