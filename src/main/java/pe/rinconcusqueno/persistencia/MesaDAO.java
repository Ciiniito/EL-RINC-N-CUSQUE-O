package pe.rinconcusqueno.persistencia;

import java.util.List;
import java.util.Optional;
import pe.rinconcusqueno.modelo.Mesa;

public interface MesaDAO {

    Mesa insertar(Mesa mesa);

    Mesa actualizar(Mesa mesa);

    Optional<Mesa> buscarPorId(int idMesa);

    Optional<Mesa> buscarPorNumero(int numero);

    List<Mesa> listarTodas();
}
