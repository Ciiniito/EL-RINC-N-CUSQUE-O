package pe.rinconcusqueno.persistencia;

import java.util.List;
import java.util.Optional;
import pe.rinconcusqueno.modelo.Usuario;

public interface UsuarioDAO {

    Usuario insertar(Usuario usuario);

    Usuario actualizar(Usuario usuario);

    Optional<Usuario> buscarPorId(int idUsuario);

    Optional<Usuario> buscarPorNombre(String nombreUsuario);

    List<Usuario> listarTodos();

    int contar();
}
