package pe.rinconcusqueno;

import java.time.Clock;
import java.util.logging.Level;
import java.util.logging.Logger;
import pe.rinconcusqueno.comun.AccesoDatosException;
import pe.rinconcusqueno.config.ConfiguracionBD;
import pe.rinconcusqueno.config.ParametrosNegocio;
import pe.rinconcusqueno.controlador.ControladorMesas;
import pe.rinconcusqueno.controlador.ControladorReportes;
import pe.rinconcusqueno.controlador.ControladorReserva;
import pe.rinconcusqueno.controlador.ControladorSesion;
import pe.rinconcusqueno.controlador.ControladorUsuarios;
import pe.rinconcusqueno.persistencia.ConexionBD;
import pe.rinconcusqueno.persistencia.FachadaDAO;
import pe.rinconcusqueno.persistencia.InicializadorBD;
import pe.rinconcusqueno.persistencia.mysql.ClienteDAOMySQL;
import pe.rinconcusqueno.persistencia.mysql.MesaDAOMySQL;
import pe.rinconcusqueno.persistencia.mysql.ReservaDAOMySQL;
import pe.rinconcusqueno.persistencia.mysql.UsuarioDAOMySQL;
import pe.rinconcusqueno.servicio.GeneradorReportes;
import pe.rinconcusqueno.servicio.GestorMesas;
import pe.rinconcusqueno.servicio.GestorUsuarios;
import pe.rinconcusqueno.servicio.ServicioAutenticacion;
import pe.rinconcusqueno.servicio.ServicioClientes;
import pe.rinconcusqueno.servicio.ServicioReservas;
import pe.rinconcusqueno.servicio.Sesion;
import pe.rinconcusqueno.servicio.ValidadorDisponibilidad;
import pe.rinconcusqueno.vista.LoginVista;
import pe.rinconcusqueno.vista.VentanaPrincipal;
import pe.rinconcusqueno.vista.componentes.Dialogos;

/**
 * Punto de ensamblaje de las capas: Persistencia (DAO + Facade + Singleton) -> Servicio
 * (reglas de negocio) -> Controlador -> Vista. Es el unico lugar que conoce las implementaciones MySQL.
 */
final class Aplicacion {

    private static final Logger LOG = Logger.getLogger(Aplicacion.class.getName());

    private ParametrosNegocio parametros;
    private FachadaDAO datos;
    private ServicioAutenticacion autenticacion;
    private ValidadorDisponibilidad validador;
    private ServicioReservas reservas;
    private ServicioClientes clientes;
    private GestorMesas gestorMesas;
    private GestorUsuarios gestorUsuarios;
    private GeneradorReportes reportes;

    /** Prepara la base de datos y muestra el inicio de sesion. Debe llamarse en el hilo de Swing. */
    void iniciar() {
        try {
            ensamblar();
        } catch (AccesoDatosException e) {
            LOG.log(Level.SEVERE, "No se pudo preparar la base de datos", e);
            Dialogos.error(null, """
                    No se pudo conectar con MySQL.

                    1. Verifique que el servicio MySQL esté iniciado (puerto 3306).
                    2. Revise usuario y contraseña en config/db.properties
                       (copie config/db.properties.example si no existe).

                    Detalle: """ + e.getMessage());
            System.exit(1);
        }
        mostrarLogin();
    }

    private void ensamblar() {
        Clock reloj = Clock.systemDefaultZone();
        parametros = ParametrosNegocio.cargar();
        ConfiguracionBD configuracion = ConfiguracionBD.cargar(ConfiguracionBD.ARCHIVO_POR_DEFECTO, System.getenv());
        LOG.info("Conectando con " + configuracion);
        ConexionBD conexion = ConexionBD.inicializar(configuracion);
        new InicializadorBD(conexion).ejecutar();

        datos = new FachadaDAO(new ClienteDAOMySQL(conexion), new MesaDAOMySQL(conexion),
                new ReservaDAOMySQL(conexion), new UsuarioDAOMySQL(conexion));
        autenticacion = new ServicioAutenticacion(datos.usuarios(), reloj);
        autenticacion.crearUsuariosInicialesSiNoExisten();
        validador = new ValidadorDisponibilidad(datos.mesas(), datos.reservas(), parametros, reloj);
        reservas = new ServicioReservas(datos, validador, parametros, reloj);
        clientes = new ServicioClientes(datos.clientes());
        gestorMesas = new GestorMesas(datos.mesas(), datos.reservas(), reloj);
        gestorUsuarios = new GestorUsuarios(datos.usuarios());
        reportes = new GeneradorReportes(datos.reservas(), datos.mesas(), parametros);
    }

    private void mostrarLogin() {
        new LoginVista(new ControladorSesion(autenticacion), this::abrirVentanaPrincipal).setVisible(true);
    }

    private void abrirVentanaPrincipal(Sesion sesion) {
        LOG.info("Inicio de sesion: " + sesion.usuario());
        VentanaPrincipal.Controladores controladores = new VentanaPrincipal.Controladores(
                new ControladorReserva(sesion, reservas, clientes, validador, parametros),
                new ControladorMesas(sesion, gestorMesas),
                new ControladorUsuarios(sesion, gestorUsuarios),
                new ControladorReportes(sesion, reportes));
        new VentanaPrincipal(sesion, controladores, this::mostrarLogin).setVisible(true);
    }
}
