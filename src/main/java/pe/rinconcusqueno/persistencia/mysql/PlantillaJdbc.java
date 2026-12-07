package pe.rinconcusqueno.persistencia.mysql;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;
import pe.rinconcusqueno.comun.AccesoDatosException;
import pe.rinconcusqueno.comun.ReglaNegocioException;
import pe.rinconcusqueno.persistencia.ProveedorConexion;

/**
 * Plantilla JDBC comun a los DAO: abre y cierra recursos, usa siempre sentencias
 * parametrizadas (sin concatenar datos del usuario) y traduce los errores de MySQL.
 */
final class PlantillaJdbc {

    private static final Logger LOG = Logger.getLogger(PlantillaJdbc.class.getName());
    private static final String ESTADO_REGLA_NEGOCIO = "45000";
    private static final int ERROR_DUPLICADO = 1062;
    private static final int ERROR_CHECK = 3819;
    private static final int ERROR_CLAVE_FORANEA = 1452;

    @FunctionalInterface
    interface MapeadorFila<T> {
        T mapear(ResultSet fila) throws SQLException;
    }

    @FunctionalInterface
    interface OperacionTransaccional<T> {
        T ejecutar(Connection conexion) throws SQLException;
    }

    private final ProveedorConexion proveedor;

    PlantillaJdbc(ProveedorConexion proveedor) {
        this.proveedor = proveedor;
    }

    <T> List<T> consultar(String sql, MapeadorFila<T> mapeador, Object... parametros) {
        try (Connection conexion = proveedor.obtenerConexion()) {
            return consultar(conexion, sql, mapeador, parametros);
        } catch (SQLException e) {
            throw traducir(e, "consultar datos");
        }
    }

    <T> Optional<T> consultarUno(String sql, MapeadorFila<T> mapeador, Object... parametros) {
        return consultar(sql, mapeador, parametros).stream().findFirst();
    }

    int insertar(String sql, Object... parametros) {
        try (Connection conexion = proveedor.obtenerConexion()) {
            return insertar(conexion, sql, parametros);
        } catch (SQLException e) {
            throw traducir(e, "registrar datos");
        }
    }

    void actualizar(String sql, Object... parametros) {
        try (Connection conexion = proveedor.obtenerConexion()) {
            actualizar(conexion, sql, parametros);
        } catch (SQLException e) {
            throw traducir(e, "actualizar datos");
        }
    }

    /** Ejecuta la operacion en una transaccion READ COMMITTED con commit o rollback. */
    <T> T enTransaccion(OperacionTransaccional<T> operacion, String descripcion) {
        try (Connection conexion = proveedor.obtenerConexion()) {
            conexion.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
            conexion.setAutoCommit(false);
            try {
                T resultado = operacion.ejecutar(conexion);
                conexion.commit();
                return resultado;
            } catch (SQLException | RuntimeException e) {
                conexion.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw traducir(e, descripcion);
        }
    }

    static <T> List<T> consultar(Connection conexion, String sql, MapeadorFila<T> mapeador,
                                 Object... parametros) throws SQLException {
        try (PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            asignar(sentencia, parametros);
            try (ResultSet filas = sentencia.executeQuery()) {
                List<T> resultado = new ArrayList<>();
                while (filas.next()) {
                    resultado.add(mapeador.mapear(filas));
                }
                return resultado;
            }
        }
    }

    static int insertar(Connection conexion, String sql, Object... parametros) throws SQLException {
        try (PreparedStatement sentencia = conexion.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            asignar(sentencia, parametros);
            sentencia.executeUpdate();
            try (ResultSet claves = sentencia.getGeneratedKeys()) {
                if (!claves.next()) {
                    throw new SQLException("La base de datos no devolvio el identificador generado");
                }
                return claves.getInt(1);
            }
        }
    }

    static int actualizar(Connection conexion, String sql, Object... parametros) throws SQLException {
        try (PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            asignar(sentencia, parametros);
            return sentencia.executeUpdate();
        }
    }

    static Integer enteroNulable(ResultSet fila, String columna) throws SQLException {
        int valor = fila.getInt(columna);
        return fila.wasNull() ? null : valor;
    }

    /** Convierte errores conocidos de MySQL en mensajes para el usuario; el resto se registra. */
    static RuntimeException traducir(SQLException e, String operacion) {
        if (ESTADO_REGLA_NEGOCIO.equals(e.getSQLState())) {
            return new ReglaNegocioException(e.getMessage());
        }
        switch (e.getErrorCode()) {
            case ERROR_DUPLICADO:
                return new ReglaNegocioException("Ya existe un registro con ese valor (debe ser único).");
            case ERROR_CHECK:
                return new ReglaNegocioException("Los datos no cumplen las restricciones de la base de datos.");
            case ERROR_CLAVE_FORANEA:
                return new ReglaNegocioException("El registro relacionado no existe.");
            default:
                LOG.log(Level.SEVERE, "Error SQL al " + operacion + " [estado=" + e.getSQLState()
                        + ", codigo=" + e.getErrorCode() + "]", e);
                return new AccesoDatosException("No se pudo " + operacion
                        + ". Verifique la conexión con la base de datos.", e);
        }
    }

    private static void asignar(PreparedStatement sentencia, Object... parametros) throws SQLException {
        for (int i = 0; i < parametros.length; i++) {
            sentencia.setObject(i + 1, parametros[i]);
        }
    }
}
