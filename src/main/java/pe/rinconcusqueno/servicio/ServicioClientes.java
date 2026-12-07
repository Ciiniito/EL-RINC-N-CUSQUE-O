package pe.rinconcusqueno.servicio;

import java.util.List;
import java.util.Optional;
import pe.rinconcusqueno.comun.ReglaNegocioException;
import pe.rinconcusqueno.comun.Validaciones;
import pe.rinconcusqueno.modelo.Cliente;
import pe.rinconcusqueno.modelo.Rol;
import pe.rinconcusqueno.persistencia.ClienteDAO;

/** CU01 - Registrar cliente: alta, actualizacion y busqueda de clientes. */
public final class ServicioClientes {

    private static final int MAX_NOMBRE = 80;

    private final ClienteDAO clientes;

    public ServicioClientes(ClienteDAO clientes) {
        this.clientes = clientes;
    }

    public Cliente registrar(Sesion sesion, Cliente datos) {
        sesion.exigirRol(Rol.RECEPCIONISTA);
        Cliente limpio = validar(datos, null);
        return clientes.insertar(limpio);
    }

    public Cliente actualizar(Sesion sesion, Cliente datos) {
        sesion.exigirRol(Rol.RECEPCIONISTA);
        Validaciones.requerido(datos.id(), "Cliente");
        clientes.buscarPorId(datos.id())
                .orElseThrow(() -> new ReglaNegocioException("El cliente ya no existe."));
        return clientes.actualizar(validar(datos, datos.id()));
    }

    public Optional<Cliente> buscarPorTelefono(String telefono) {
        String limpio = telefono == null ? "" : telefono.trim();
        return limpio.isEmpty() ? Optional.empty() : clientes.buscarPorTelefono(limpio);
    }

    public Optional<Cliente> buscarPorId(int idCliente) {
        return clientes.buscarPorId(idCliente);
    }

    public List<Cliente> buscar(String texto) {
        return clientes.buscar(texto);
    }

    private Cliente validar(Cliente datos, Integer idActual) {
        String telefono = Validaciones.telefono(datos.telefono());
        Cliente limpio = new Cliente(idActual,
                Validaciones.textoObligatorio(datos.nombres(), "Nombres", MAX_NOMBRE),
                Validaciones.textoObligatorio(datos.apellidos(), "Apellidos", MAX_NOMBRE),
                telefono,
                Validaciones.correoOpcional(datos.correo()));
        clientes.buscarPorTelefono(telefono)
                .filter(existente -> !existente.id().equals(idActual))
                .ifPresent(existente -> {
                    throw new ReglaNegocioException("El teléfono ya está registrado para "
                            + existente.nombreCompleto() + ".");
                });
        return limpio;
    }
}
