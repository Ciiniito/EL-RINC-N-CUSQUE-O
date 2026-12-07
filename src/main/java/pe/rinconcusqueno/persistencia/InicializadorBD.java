package pe.rinconcusqueno.persistencia;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.logging.Logger;
import pe.rinconcusqueno.comun.AccesoDatosException;

/** Crea o actualiza el esquema rincon_cusqueno ejecutando el script SQL incluido en la aplicacion. */
public final class InicializadorBD {

    public static final String SCRIPT = "/db/rincon_cusqueno.sql";
    private static final Logger LOG = Logger.getLogger(InicializadorBD.class.getName());

    private final ProveedorConexion proveedor;

    public InicializadorBD(ProveedorConexion proveedor) {
        this.proveedor = proveedor;
    }

    public void ejecutar() {
        String script = leerScript();
        try (Connection conexion = proveedor.obtenerConexion();
             Statement sentencia = conexion.createStatement()) {
            for (String sql : EjecutorScriptSql.paraConexion(script)) {
                sentencia.execute(sql);
            }
            LOG.info("Esquema rincon_cusqueno verificado");
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudo conectar o preparar la base de datos: " + e.getMessage(), e);
        }
    }

    private static String leerScript() {
        try (InputStream entrada = InicializadorBD.class.getResourceAsStream(SCRIPT)) {
            if (entrada == null) {
                throw new IllegalStateException("No se encontro el script " + SCRIPT);
            }
            return new String(entrada.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo leer el script " + SCRIPT, e);
        }
    }
}
