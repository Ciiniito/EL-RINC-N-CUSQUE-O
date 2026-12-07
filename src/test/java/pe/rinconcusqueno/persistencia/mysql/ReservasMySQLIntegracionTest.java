package pe.rinconcusqueno.persistencia.mysql;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Connection;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import pe.rinconcusqueno.comun.ReglaNegocioException;
import pe.rinconcusqueno.config.ConfiguracionBD;
import pe.rinconcusqueno.modelo.Cliente;
import pe.rinconcusqueno.modelo.EstadoMesa;
import pe.rinconcusqueno.modelo.EstadoReserva;
import pe.rinconcusqueno.modelo.FiltroReservas;
import pe.rinconcusqueno.modelo.Mesa;
import pe.rinconcusqueno.modelo.Reserva;
import pe.rinconcusqueno.modelo.Rol;
import pe.rinconcusqueno.modelo.Usuario;
import pe.rinconcusqueno.persistencia.ConexionBD;
import pe.rinconcusqueno.persistencia.InicializadorBD;

/**
 * Prueba contra un MySQL real: el esquema, el trigger anti-solapamiento (RF12) y el bloqueo
 * de la mesa ante dos registros simultaneos. Se ejecuta solo si existe la variable
 * RC_TEST_DB_URL, que debe apuntar a una base de datos de PRUEBA (se vacia en cada test).
 * Ejemplo: RC_TEST_DB_URL=jdbc:mysql://localhost:3306/rincon_cusqueno_test?createDatabaseIfNotExist=true
 */
@EnabledIfEnvironmentVariable(named = "RC_TEST_DB_URL", matches = ".+test.+")
class ReservasMySQLIntegracionTest {

    private static final LocalDate FECHA = LocalDate.now().plusDays(3);

    private ConexionBD conexion;
    private ReservaDAOMySQL reservas;
    private int idCliente;
    private int idUsuario;
    private Mesa mesa;

    @BeforeEach
    void prepararBaseDePrueba() throws Exception {
        Map<String, String> entorno = Map.of(
                "RC_DB_URL", System.getenv("RC_TEST_DB_URL"),
                "RC_DB_USER", System.getenv().getOrDefault("RC_TEST_DB_USER", "root"),
                "RC_DB_PASSWORD", System.getenv().getOrDefault("RC_TEST_DB_PASSWORD", ""));
        conexion = ConexionBD.inicializar(ConfiguracionBD.cargar(java.nio.file.Path.of("no-existe"), entorno));
        try (Connection c = conexion.obtenerConexion(); Statement s = c.createStatement()) {
            s.execute("DROP DATABASE IF EXISTS " + c.getCatalog());
            s.execute("CREATE DATABASE " + c.getCatalog());
        }
        new InicializadorBD(conexion).ejecutar();
        reservas = new ReservaDAOMySQL(conexion);
        idCliente = new ClienteDAOMySQL(conexion).insertar(new Cliente(null, "Prueba", "Integracion", "900000001", null)).id();
        idUsuario = new UsuarioDAOMySQL(conexion).insertar(new Usuario(null, "prueba", "$2a$10$x", Rol.RECEPCIONISTA, true)).id();
        mesa = new MesaDAOMySQL(conexion).buscarPorNumero(4).orElseThrow();
    }

    private Reserva reserva(LocalTime hora, int personas) {
        return new Reserva(null, idCliente, mesa.id(), idUsuario, FECHA, hora, 120, personas,
                EstadoReserva.CONFIRMADA, null);
    }

    @Test
    void elScriptCreaElCatalogoDeMesasYLosDaoFuncionan() {
        List<Mesa> mesas = new MesaDAOMySQL(conexion).listarTodas();
        assertEquals(8, mesas.size());
        assertEquals(EstadoMesa.MANTENIMIENTO, mesas.get(5).estado());
        assertEquals(1, new ClienteDAOMySQL(conexion).buscar("Integracion").size());
        assertEquals(1, new UsuarioDAOMySQL(conexion).contar());
    }

    @Test
    void cp02ElTriggerBloqueaElCruceDeHorarioEnLaMismaMesa() {
        Reserva primera = reservas.insertar(reserva(LocalTime.of(19, 0), 4));

        ReglaNegocioException error = assertThrows(ReglaNegocioException.class,
                () -> reservas.insertar(reserva(LocalTime.of(20, 0), 4)));

        assertTrue(error.getMessage().contains("RF12"));
        assertEquals(1, reservas.listarActivasPorFecha(FECHA).size());
        assertEquals(LocalTime.of(21, 0), reservas.buscarPorId(primera.id()).orElseThrow().horaFin());
    }

    @Test
    void elTriggerDeActualizacionTambienBloqueaYPermiteFranjasConsecutivas() {
        reservas.insertar(reserva(LocalTime.of(19, 0), 4));
        Reserva tarde = reservas.insertar(reserva(LocalTime.of(21, 0), 4));

        assertThrows(ReglaNegocioException.class, () -> reservas.actualizar(
                new Reserva(tarde.id(), idCliente, mesa.id(), idUsuario, FECHA, LocalTime.of(20, 0), 120, 4,
                        EstadoReserva.CONFIRMADA, null)));
        reservas.actualizar(tarde.conEstado(EstadoReserva.CANCELADA));

        assertEquals(EstadoReserva.CANCELADA, reservas.buscarPorId(tarde.id()).orElseThrow().estado());
        assertEquals(2, reservas.buscar(new FiltroReservas(FECHA, null, "Prueba")).size());
    }

    @Test
    void laBaseRechazaCapacidadExcedidaYReservasQuePasanMedianoche() {
        assertThrows(ReglaNegocioException.class, () -> reservas.insertar(reserva(LocalTime.of(19, 0), 50)));
        assertThrows(ReglaNegocioException.class, () -> reservas.insertar(reserva(LocalTime.of(23, 0), 2)));
    }

    @Test
    void dosRegistrosSimultaneosEnLaMismaFranjaSoloGuardanUno() throws Exception {
        ExecutorService hilos = Executors.newFixedThreadPool(2);
        try {
            Callable<Boolean> intento = () -> {
                try {
                    reservas.insertar(reserva(LocalTime.of(19, 0), 4));
                    return true;
                } catch (ReglaNegocioException e) {
                    return false;
                }
            };
            List<Future<Boolean>> resultados = hilos.invokeAll(List.of(intento, intento));
            long exitos = 0;
            for (Future<Boolean> r : resultados) {
                exitos += r.get() ? 1 : 0;
            }
            assertEquals(1, exitos);
            assertFalse(reservas.listarActivasDeMesaDesde(mesa.id(), FECHA).size() > 1);
        } finally {
            hilos.shutdownNow();
        }
    }
}
