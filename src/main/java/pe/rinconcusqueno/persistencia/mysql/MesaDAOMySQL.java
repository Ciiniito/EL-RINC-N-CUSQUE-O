package pe.rinconcusqueno.persistencia.mysql;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import pe.rinconcusqueno.modelo.EstadoMesa;
import pe.rinconcusqueno.modelo.Mesa;
import pe.rinconcusqueno.persistencia.MesaDAO;
import pe.rinconcusqueno.persistencia.ProveedorConexion;

public final class MesaDAOMySQL implements MesaDAO {

    private static final String COLUMNAS = "SELECT id_mesa, numero, capacidad, estado FROM mesa ";

    private final PlantillaJdbc jdbc;

    public MesaDAOMySQL(ProveedorConexion proveedor) {
        this.jdbc = new PlantillaJdbc(proveedor);
    }

    @Override
    public Mesa insertar(Mesa m) {
        int id = jdbc.insertar("INSERT INTO mesa (numero, capacidad, estado) VALUES (?, ?, ?)",
                m.numero(), m.capacidad(), m.estado().valorBD());
        return m.conId(id);
    }

    @Override
    public Mesa actualizar(Mesa m) {
        jdbc.actualizar("UPDATE mesa SET numero = ?, capacidad = ?, estado = ? WHERE id_mesa = ?",
                m.numero(), m.capacidad(), m.estado().valorBD(), m.id());
        return m;
    }

    @Override
    public Optional<Mesa> buscarPorId(int idMesa) {
        return jdbc.consultarUno(COLUMNAS + "WHERE id_mesa = ?", MesaDAOMySQL::mapear, idMesa);
    }

    @Override
    public Optional<Mesa> buscarPorNumero(int numero) {
        return jdbc.consultarUno(COLUMNAS + "WHERE numero = ?", MesaDAOMySQL::mapear, numero);
    }

    @Override
    public List<Mesa> listarTodas() {
        return jdbc.consultar(COLUMNAS + "ORDER BY numero", MesaDAOMySQL::mapear);
    }

    private static Mesa mapear(ResultSet fila) throws SQLException {
        return new Mesa(fila.getInt("id_mesa"), fila.getInt("numero"), fila.getInt("capacidad"),
                EstadoMesa.desdeBD(fila.getString("estado")));
    }
}
