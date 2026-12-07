package pe.rinconcusqueno.persistencia;

import java.sql.Connection;
import java.sql.SQLException;

/** Entrega conexiones JDBC abiertas; quien la pide la cierra. */
@FunctionalInterface
public interface ProveedorConexion {

    Connection obtenerConexion() throws SQLException;
}
