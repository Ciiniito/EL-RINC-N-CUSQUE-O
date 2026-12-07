package pe.rinconcusqueno.persistencia.mysql;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import pe.rinconcusqueno.modelo.Cliente;
import pe.rinconcusqueno.persistencia.ClienteDAO;
import pe.rinconcusqueno.persistencia.ProveedorConexion;

public final class ClienteDAOMySQL implements ClienteDAO {

    private static final String COLUMNAS = "SELECT id_cliente, nombres, apellidos, telefono, correo FROM cliente ";
    private static final int LIMITE_BUSQUEDA = 200;

    private final PlantillaJdbc jdbc;

    public ClienteDAOMySQL(ProveedorConexion proveedor) {
        this.jdbc = new PlantillaJdbc(proveedor);
    }

    @Override
    public Cliente insertar(Cliente c) {
        int id = jdbc.insertar(
                "INSERT INTO cliente (nombres, apellidos, telefono, correo) VALUES (?, ?, ?, ?)",
                c.nombres(), c.apellidos(), c.telefono(), c.correo());
        return c.conId(id);
    }

    @Override
    public Cliente actualizar(Cliente c) {
        jdbc.actualizar(
                "UPDATE cliente SET nombres = ?, apellidos = ?, telefono = ?, correo = ? WHERE id_cliente = ?",
                c.nombres(), c.apellidos(), c.telefono(), c.correo(), c.id());
        return c;
    }

    @Override
    public Optional<Cliente> buscarPorId(int idCliente) {
        return jdbc.consultarUno(COLUMNAS + "WHERE id_cliente = ?", ClienteDAOMySQL::mapear, idCliente);
    }

    @Override
    public Optional<Cliente> buscarPorTelefono(String telefono) {
        return jdbc.consultarUno(COLUMNAS + "WHERE telefono = ?", ClienteDAOMySQL::mapear, telefono);
    }

    @Override
    public List<Cliente> buscar(String texto) {
        String patron = "%" + (texto == null ? "" : texto.trim()) + "%";
        return jdbc.consultar(COLUMNAS
                        + "WHERE CONCAT(nombres, ' ', apellidos) LIKE ? OR telefono LIKE ? "
                        + "ORDER BY apellidos, nombres LIMIT " + LIMITE_BUSQUEDA,
                ClienteDAOMySQL::mapear, patron, patron);
    }

    private static Cliente mapear(ResultSet fila) throws SQLException {
        return new Cliente(fila.getInt("id_cliente"), fila.getString("nombres"), fila.getString("apellidos"),
                fila.getString("telefono"), fila.getString("correo"));
    }
}
