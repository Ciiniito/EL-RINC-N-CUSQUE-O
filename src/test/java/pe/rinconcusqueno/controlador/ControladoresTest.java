package pe.rinconcusqueno.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static pe.rinconcusqueno.soporte.Escenario.MANANA;
import static pe.rinconcusqueno.soporte.Escenario.SIETE_PM;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalTime;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import pe.rinconcusqueno.comun.AccesoDenegadoException;
import pe.rinconcusqueno.modelo.Cliente;
import pe.rinconcusqueno.modelo.EstadoMesa;
import pe.rinconcusqueno.modelo.EstadoReserva;
import pe.rinconcusqueno.modelo.FiltroReservas;
import pe.rinconcusqueno.modelo.Reserva;
import pe.rinconcusqueno.modelo.Rol;
import pe.rinconcusqueno.servicio.ServicioAutenticacion;
import pe.rinconcusqueno.servicio.Sesion;
import pe.rinconcusqueno.soporte.Escenario;

/** Los controladores ligan la sesion y delegan; se prueban los flujos completos de cada rol. */
class ControladoresTest {

    private final Escenario e = new Escenario();

    @TempDir
    Path carpeta;

    private ControladorReserva reservas(Sesion sesion) {
        return new ControladorReserva(sesion, e.reservas, e.clientes, e.validador, e.parametros);
    }

    @Test
    void elRecepcionistaCompletaElCicloDeUnaReserva() {
        ControladorReserva c = reservas(e.recepcion);
        Cliente nuevo = c.guardarCliente(new Cliente(null, "Rosa", "Condori", "956321478", null));
        Cliente editado = c.guardarCliente(new Cliente(nuevo.id(), "Rosa", "Condori Apaza", "956321478", null));
        assertEquals("Condori Apaza", c.buscarClientePorId(nuevo.id()).orElseThrow().apellidos());
        assertEquals(editado, c.buscarClientePorTelefono("956321478").orElseThrow());
        assertEquals(2, c.buscarClientes("").size());

        var disponibilidad = c.consultarDisponibilidad(MANANA, SIETE_PM, 120, 4);
        assertTrue(disponibilidad.hayDisponibilidad());

        Reserva pendiente = c.registrarReserva(
                new pe.rinconcusqueno.modelo.SolicitudReserva(nuevo.id(), MANANA, SIETE_PM, 120, 4, null), null);
        assertEquals(3, c.mesasLibresPara(pendiente.id()).size());
        c.confirmarReserva(pendiente.id(), e.mesa2.id());
        c.cambiarMesa(pendiente.id(), e.mesa3.id());
        c.modificarReserva(pendiente.id(),
                new pe.rinconcusqueno.modelo.SolicitudReserva(null, MANANA, LocalTime.of(20, 0), 120, 4, "Aniversario"));
        c.completarReserva(pendiente.id());

        Reserva otra = c.registrarReserva(e.solicitud(MANANA, SIETE_PM, 2), e.mesa1.id());
        c.cancelarReserva(otra.id());

        assertEquals(EstadoReserva.COMPLETADA, c.buscarReservas(new FiltroReservas(MANANA, null, "Rosa"))
                .get(0).reserva().estado());
        assertTrue(c.puedeOperarReservas());
        assertFalse(c.sugerirHorarios(MANANA, SIETE_PM, 120, 2).isEmpty());
        assertEquals(120, c.parametros().duracionEstandarMinutos());
    }

    @Test
    void elAdministradorSoloConsultaReservas() {
        ControladorReserva c = reservas(e.admin);

        assertFalse(c.puedeOperarReservas());
        assertTrue(c.buscarReservas(null).isEmpty());
        assertThrows(AccesoDenegadoException.class, () -> c.registrarReserva(e.solicitud(MANANA, SIETE_PM, 2), null));
    }

    @Test
    void elAdministradorGestionaMesasUsuariosYReportes() throws IOException {
        ControladorMesas mesas = new ControladorMesas(e.admin, e.gestorMesas);
        int id = mesas.guardar(null, 10, 6, EstadoMesa.DISPONIBLE).id();
        mesas.guardar(id, 10, 8, EstadoMesa.MANTENIMIENTO);
        assertEquals(6, mesas.listar().size());

        ControladorUsuarios usuarios = new ControladorUsuarios(e.admin, e.gestorUsuarios);
        int idUsuario = usuarios.registrar("lucia.r", "Clave2026".toCharArray(), Rol.RECEPCIONISTA, true).id();
        usuarios.actualizar(idUsuario, Rol.RECEPCIONISTA, false, null);
        assertEquals(3, usuarios.listar().size());

        e.reservas.registrar(e.recepcion, e.solicitud(MANANA, SIETE_PM, 4), e.mesa2.id());
        ControladorReportes reportes = new ControladorReportes(e.admin, e.reportes);
        Path archivo = carpeta.resolve("r.csv");
        reportes.exportarCsv(reportes.generar(MANANA, MANANA), archivo);
        assertTrue(Files.size(archivo) > 0);
    }

    @Test
    void elControladorDeSesionAutentica() {
        ServicioAutenticacion autenticacion = new ServicioAutenticacion(
                new pe.rinconcusqueno.soporte.DatosEnMemoria().usuarios, e.reloj);
        autenticacion.crearUsuariosInicialesSiNoExisten();

        Sesion sesion = new ControladorSesion(autenticacion).iniciarSesion(ServicioAutenticacion.RECEPCION_INICIAL,
                ServicioAutenticacion.CLAVE_RECEPCION_INICIAL.toCharArray());

        assertEquals(Rol.RECEPCIONISTA, sesion.rol());
    }
}
