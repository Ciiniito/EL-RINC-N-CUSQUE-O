package pe.rinconcusqueno.persistencia.mysql;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import pe.rinconcusqueno.modelo.EstadoReserva;
import pe.rinconcusqueno.modelo.FiltroReservas;
import pe.rinconcusqueno.modelo.Reserva;
import pe.rinconcusqueno.modelo.ReservaDetalle;
import pe.rinconcusqueno.persistencia.ProveedorConexion;
import pe.rinconcusqueno.persistencia.ReservaDAO;

/**
 * Persistencia de reservas. Insertar y actualizar bloquean la fila de la mesa
 * (SELECT ... FOR UPDATE) para que dos recepcionistas no tomen la misma franja a la vez;
 * el trigger de la base de datos vuelve a validar el solapamiento (RF12).
 */
public final class ReservaDAOMySQL implements ReservaDAO {

    private static final String COLUMNAS = "SELECT r.id_reserva, r.id_cliente, r.id_mesa, r.id_usuario_crea, "
            + "r.fecha, r.hora_inicio, r.duracion_minutos, r.cantidad_personas, r.estado, r.observacion ";
    private static final String ACTIVAS = "r.estado IN ('Pendiente', 'Confirmada')";
    private static final String DETALLE = COLUMNAS
            + ", CONCAT(c.nombres, ' ', c.apellidos) AS nombre_cliente, c.telefono, m.numero AS numero_mesa, "
            + "u.nombre_usuario FROM reserva r "
            + "JOIN cliente c ON c.id_cliente = r.id_cliente "
            + "LEFT JOIN mesa m ON m.id_mesa = r.id_mesa "
            + "JOIN usuario u ON u.id_usuario = r.id_usuario_crea ";
    private static final int LIMITE_BUSQUEDA = 500;

    private final PlantillaJdbc jdbc;

    public ReservaDAOMySQL(ProveedorConexion proveedor) {
        this.jdbc = new PlantillaJdbc(proveedor);
    }

    @Override
    public Reserva insertar(Reserva r) {
        return jdbc.enTransaccion(conexion -> {
            bloquearMesa(conexion, r.idMesa());
            int id = PlantillaJdbc.insertar(conexion,
                    "INSERT INTO reserva (id_cliente, id_mesa, id_usuario_crea, fecha, hora_inicio, "
                            + "duracion_minutos, cantidad_personas, estado, observacion) "
                            + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                    r.idCliente(), r.idMesa(), r.idUsuarioCrea(), r.fecha(), r.horaInicio(),
                    r.duracionMinutos(), r.cantidadPersonas(), r.estado().valorBD(), r.observacion());
            return r.conId(id);
        }, "registrar la reserva");
    }

    @Override
    public Reserva actualizar(Reserva r) {
        return jdbc.enTransaccion(conexion -> {
            bloquearMesa(conexion, r.idMesa());
            PlantillaJdbc.actualizar(conexion,
                    "UPDATE reserva SET id_mesa = ?, fecha = ?, hora_inicio = ?, duracion_minutos = ?, "
                            + "cantidad_personas = ?, estado = ?, observacion = ? WHERE id_reserva = ?",
                    r.idMesa(), r.fecha(), r.horaInicio(), r.duracionMinutos(), r.cantidadPersonas(),
                    r.estado().valorBD(), r.observacion(), r.id());
            return r;
        }, "actualizar la reserva");
    }

    @Override
    public Optional<Reserva> buscarPorId(int idReserva) {
        return jdbc.consultarUno(COLUMNAS + "FROM reserva r WHERE r.id_reserva = ?",
                ReservaDAOMySQL::mapear, idReserva);
    }

    @Override
    public List<Reserva> listarActivasPorFecha(LocalDate fecha) {
        return jdbc.consultar(COLUMNAS + "FROM reserva r WHERE r.fecha = ? AND " + ACTIVAS,
                ReservaDAOMySQL::mapear, fecha);
    }

    @Override
    public List<Reserva> listarActivasDeMesaDesde(int idMesa, LocalDate desde) {
        return jdbc.consultar(COLUMNAS + "FROM reserva r WHERE r.id_mesa = ? AND r.fecha >= ? AND " + ACTIVAS,
                ReservaDAOMySQL::mapear, idMesa, desde);
    }

    @Override
    public List<ReservaDetalle> buscar(FiltroReservas filtro) {
        StringBuilder sql = new StringBuilder(DETALLE).append("WHERE 1 = 1 ");
        List<Object> parametros = new ArrayList<>();
        if (filtro.fecha() != null) {
            sql.append("AND r.fecha = ? ");
            parametros.add(filtro.fecha());
        }
        if (filtro.estado() != null) {
            sql.append("AND r.estado = ? ");
            parametros.add(filtro.estado().valorBD());
        }
        if (filtro.textoCliente() != null && !filtro.textoCliente().isBlank()) {
            String patron = "%" + filtro.textoCliente().trim() + "%";
            sql.append("AND (CONCAT(c.nombres, ' ', c.apellidos) LIKE ? OR c.telefono LIKE ?) ");
            parametros.add(patron);
            parametros.add(patron);
        }
        sql.append("ORDER BY r.fecha DESC, r.hora_inicio LIMIT ").append(LIMITE_BUSQUEDA);
        return jdbc.consultar(sql.toString(), ReservaDAOMySQL::mapearDetalle, parametros.toArray());
    }

    @Override
    public List<Reserva> listarPorRango(LocalDate desde, LocalDate hasta) {
        return jdbc.consultar(COLUMNAS + "FROM reserva r WHERE r.fecha BETWEEN ? AND ?",
                ReservaDAOMySQL::mapear, desde, hasta);
    }

    private static void bloquearMesa(Connection conexion, Integer idMesa) throws SQLException {
        if (idMesa != null) {
            PlantillaJdbc.consultar(conexion, "SELECT id_mesa FROM mesa WHERE id_mesa = ? FOR UPDATE",
                    fila -> fila.getInt(1), idMesa);
        }
    }

    private static Reserva mapear(ResultSet fila) throws SQLException {
        return new Reserva(
                fila.getInt("id_reserva"),
                fila.getInt("id_cliente"),
                PlantillaJdbc.enteroNulable(fila, "id_mesa"),
                fila.getInt("id_usuario_crea"),
                fila.getObject("fecha", LocalDate.class),
                fila.getObject("hora_inicio", LocalTime.class),
                fila.getInt("duracion_minutos"),
                fila.getInt("cantidad_personas"),
                EstadoReserva.desdeBD(fila.getString("estado")),
                fila.getString("observacion"));
    }

    private static ReservaDetalle mapearDetalle(ResultSet fila) throws SQLException {
        return new ReservaDetalle(mapear(fila), fila.getString("nombre_cliente"), fila.getString("telefono"),
                PlantillaJdbc.enteroNulable(fila, "numero_mesa"), fila.getString("nombre_usuario"));
    }
}
