package pe.rinconcusqueno.soporte;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import pe.rinconcusqueno.modelo.Cliente;
import pe.rinconcusqueno.modelo.FiltroReservas;
import pe.rinconcusqueno.modelo.Mesa;
import pe.rinconcusqueno.modelo.Reserva;
import pe.rinconcusqueno.modelo.ReservaDetalle;
import pe.rinconcusqueno.modelo.Usuario;
import pe.rinconcusqueno.persistencia.ClienteDAO;
import pe.rinconcusqueno.persistencia.FachadaDAO;
import pe.rinconcusqueno.persistencia.MesaDAO;
import pe.rinconcusqueno.persistencia.ReservaDAO;
import pe.rinconcusqueno.persistencia.UsuarioDAO;

/** Implementaciones en memoria de los DAO para probar la logica sin MySQL. */
public final class DatosEnMemoria {

    public final Clientes clientes = new Clientes();
    public final Mesas mesas = new Mesas();
    public final Usuarios usuarios = new Usuarios();
    public final Reservas reservas = new Reservas();

    public FachadaDAO fachada() {
        return new FachadaDAO(clientes, mesas, reservas, usuarios);
    }

    /** Tabla generica con id autoincremental. */
    private abstract static class Tabla<T> {
        protected final Map<Integer, T> filas = new LinkedHashMap<>();
        private int secuencia;

        protected int siguienteId() {
            return ++secuencia;
        }

        protected List<T> todas() {
            return List.copyOf(filas.values());
        }
    }

    public final class Clientes extends Tabla<Cliente> implements ClienteDAO {
        @Override
        public Cliente insertar(Cliente c) {
            Cliente nuevo = c.conId(siguienteId());
            filas.put(nuevo.id(), nuevo);
            return nuevo;
        }

        @Override
        public Cliente actualizar(Cliente c) {
            filas.put(c.id(), c);
            return c;
        }

        @Override
        public Optional<Cliente> buscarPorId(int id) {
            return Optional.ofNullable(filas.get(id));
        }

        @Override
        public Optional<Cliente> buscarPorTelefono(String telefono) {
            return todas().stream().filter(c -> c.telefono().equals(telefono)).findFirst();
        }

        @Override
        public List<Cliente> buscar(String texto) {
            String t = texto == null ? "" : texto.toLowerCase(Locale.ROOT);
            return todas().stream()
                    .filter(c -> c.nombreCompleto().toLowerCase(Locale.ROOT).contains(t) || c.telefono().contains(t))
                    .toList();
        }
    }

    public final class Mesas extends Tabla<Mesa> implements MesaDAO {
        @Override
        public Mesa insertar(Mesa m) {
            Mesa nueva = m.conId(siguienteId());
            filas.put(nueva.id(), nueva);
            return nueva;
        }

        @Override
        public Mesa actualizar(Mesa m) {
            filas.put(m.id(), m);
            return m;
        }

        @Override
        public Optional<Mesa> buscarPorId(int id) {
            return Optional.ofNullable(filas.get(id));
        }

        @Override
        public Optional<Mesa> buscarPorNumero(int numero) {
            return todas().stream().filter(m -> m.numero() == numero).findFirst();
        }

        @Override
        public List<Mesa> listarTodas() {
            return todas();
        }
    }

    public final class Usuarios extends Tabla<Usuario> implements UsuarioDAO {
        @Override
        public Usuario insertar(Usuario u) {
            Usuario nuevo = u.conId(siguienteId());
            filas.put(nuevo.id(), nuevo);
            return nuevo;
        }

        @Override
        public Usuario actualizar(Usuario u) {
            filas.put(u.id(), u);
            return u;
        }

        @Override
        public Optional<Usuario> buscarPorId(int id) {
            return Optional.ofNullable(filas.get(id));
        }

        @Override
        public Optional<Usuario> buscarPorNombre(String nombre) {
            return todas().stream().filter(u -> u.nombreUsuario().equals(nombre)).findFirst();
        }

        @Override
        public List<Usuario> listarTodos() {
            return todas();
        }

        @Override
        public int contar() {
            return filas.size();
        }
    }

    public final class Reservas extends Tabla<Reserva> implements ReservaDAO {
        @Override
        public Reserva insertar(Reserva r) {
            Reserva nueva = r.conId(siguienteId());
            filas.put(nueva.id(), nueva);
            return nueva;
        }

        @Override
        public Reserva actualizar(Reserva r) {
            filas.put(r.id(), r);
            return r;
        }

        @Override
        public Optional<Reserva> buscarPorId(int id) {
            return Optional.ofNullable(filas.get(id));
        }

        @Override
        public List<Reserva> listarActivasPorFecha(LocalDate fecha) {
            return todas().stream().filter(r -> r.fecha().equals(fecha) && r.estado().esActiva()).toList();
        }

        @Override
        public List<Reserva> listarActivasDeMesaDesde(int idMesa, LocalDate desde) {
            return todas().stream()
                    .filter(r -> Integer.valueOf(idMesa).equals(r.idMesa()) && !r.fecha().isBefore(desde)
                            && r.estado().esActiva())
                    .toList();
        }

        @Override
        public List<ReservaDetalle> buscar(FiltroReservas f) {
            List<ReservaDetalle> resultado = new ArrayList<>();
            for (Reserva r : todas()) {
                Cliente c = clientes.filas.get(r.idCliente());
                boolean coincide = (f.fecha() == null || f.fecha().equals(r.fecha()))
                        && (f.estado() == null || f.estado() == r.estado())
                        && (f.textoCliente() == null || c.nombreCompleto().contains(f.textoCliente()));
                if (coincide) {
                    Integer numero = r.idMesa() == null ? null : mesas.filas.get(r.idMesa()).numero();
                    resultado.add(new ReservaDetalle(r, c.nombreCompleto(), c.telefono(), numero,
                            usuarios.filas.get(r.idUsuarioCrea()).nombreUsuario()));
                }
            }
            return resultado;
        }

        @Override
        public List<Reserva> listarPorRango(LocalDate desde, LocalDate hasta) {
            return todas().stream().filter(r -> !r.fecha().isBefore(desde) && !r.fecha().isAfter(hasta)).toList();
        }
    }
}
