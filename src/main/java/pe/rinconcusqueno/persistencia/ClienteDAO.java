package pe.rinconcusqueno.persistencia;

import java.util.List;
import java.util.Optional;
import pe.rinconcusqueno.modelo.Cliente;

public interface ClienteDAO {

    Cliente insertar(Cliente cliente);

    Cliente actualizar(Cliente cliente);

    Optional<Cliente> buscarPorId(int idCliente);

    Optional<Cliente> buscarPorTelefono(String telefono);

    /** Busca por nombre, apellido o telefono; texto vacio lista los ultimos registrados. */
    List<Cliente> buscar(String texto);
}
