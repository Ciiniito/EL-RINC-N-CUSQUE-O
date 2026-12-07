package pe.rinconcusqueno.persistencia.mysql;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import pe.rinconcusqueno.modelo.Rol;
import pe.rinconcusqueno.modelo.Usuario;
import pe.rinconcusqueno.persistencia.ProveedorConexion;
import pe.rinconcusqueno.persistencia.UsuarioDAO;

public final class UsuarioDAOMySQL implements UsuarioDAO {

    private static final String COLUMNAS =
            "SELECT id_usuario, nombre_usuario, password_hash, rol, activo FROM usuario ";

    private final PlantillaJdbc jdbc;

    public UsuarioDAOMySQL(ProveedorConexion proveedor) {
        this.jdbc = new PlantillaJdbc(proveedor);
    }

    @Override
    public Usuario insertar(Usuario u) {
        int id = jdbc.insertar(
                "INSERT INTO usuario (nombre_usuario, password_hash, rol, activo) VALUES (?, ?, ?, ?)",
                u.nombreUsuario(), u.passwordHash(), u.rol().valorBD(), u.activo());
        return u.conId(id);
    }

    @Override
    public Usuario actualizar(Usuario u) {
        jdbc.actualizar("UPDATE usuario SET password_hash = ?, rol = ?, activo = ? WHERE id_usuario = ?",
                u.passwordHash(), u.rol().valorBD(), u.activo(), u.id());
        return u;
    }

    @Override
    public Optional<Usuario> buscarPorId(int idUsuario) {
        return jdbc.consultarUno(COLUMNAS + "WHERE id_usuario = ?", UsuarioDAOMySQL::mapear, idUsuario);
    }

    @Override
    public Optional<Usuario> buscarPorNombre(String nombreUsuario) {
        return jdbc.consultarUno(COLUMNAS + "WHERE nombre_usuario = ?", UsuarioDAOMySQL::mapear, nombreUsuario);
    }

    @Override
    public List<Usuario> listarTodos() {
        return jdbc.consultar(COLUMNAS + "ORDER BY nombre_usuario", UsuarioDAOMySQL::mapear);
    }

    @Override
    public int contar() {
        return jdbc.consultarUno("SELECT COUNT(*) AS total FROM usuario", fila -> fila.getInt("total"))
                .orElse(0);
    }

    private static Usuario mapear(ResultSet fila) throws SQLException {
        return new Usuario(fila.getInt("id_usuario"), fila.getString("nombre_usuario"),
                fila.getString("password_hash"), Rol.desdeBD(fila.getString("rol")), fila.getBoolean("activo"));
    }
}
