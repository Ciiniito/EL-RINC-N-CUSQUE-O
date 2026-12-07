package pe.rinconcusqueno.persistencia;

import java.util.Objects;

/**
 * Patron Facade: punto unico de acceso a los DAO de Cliente, Mesa, Reserva y Usuario.
 * La capa de servicio depende de esta fachada y no de la implementacion MySQL.
 */
public record FachadaDAO(ClienteDAO clientes, MesaDAO mesas, ReservaDAO reservas, UsuarioDAO usuarios) {

    public FachadaDAO {
        Objects.requireNonNull(clientes, "clientes");
        Objects.requireNonNull(mesas, "mesas");
        Objects.requireNonNull(reservas, "reservas");
        Objects.requireNonNull(usuarios, "usuarios");
    }
}
