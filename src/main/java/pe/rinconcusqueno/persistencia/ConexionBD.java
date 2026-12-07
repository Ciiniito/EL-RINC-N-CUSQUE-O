package pe.rinconcusqueno.persistencia;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import pe.rinconcusqueno.config.ConfiguracionBD;

/**
 * Patron Singleton: unico punto que conoce los datos de conexion al esquema
 * rincon_cusqueno (MySQL, puerto 3306). Cada operacion abre y cierra su propia conexion.
 */
public final class ConexionBD implements ProveedorConexion {

    private static ConexionBD instancia;

    private final ConfiguracionBD configuracion;

    private ConexionBD(ConfiguracionBD configuracion) {
        this.configuracion = configuracion;
    }

    public static synchronized ConexionBD inicializar(ConfiguracionBD configuracion) {
        instancia = new ConexionBD(configuracion);
        return instancia;
    }

    public static synchronized ConexionBD getInstancia() {
        if (instancia == null) {
            throw new IllegalStateException("ConexionBD no fue inicializada");
        }
        return instancia;
    }

    @Override
    public Connection obtenerConexion() throws SQLException {
        return DriverManager.getConnection(
                configuracion.url(), configuracion.usuario(), configuracion.password());
    }
}
