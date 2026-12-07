package pe.rinconcusqueno.modelo;

/** Trabajador interno autorizado para operar el sistema. */
public record Usuario(Integer id, String nombreUsuario, String passwordHash, Rol rol, boolean activo) {

    public Usuario conId(int nuevoId) {
        return new Usuario(nuevoId, nombreUsuario, passwordHash, rol, activo);
    }

    public Usuario conCambios(String nuevoHash, Rol nuevoRol, boolean nuevoActivo) {
        return new Usuario(id, nombreUsuario, nuevoHash, nuevoRol, nuevoActivo);
    }

    /** Nunca expone el hash de la contrasena en logs o mensajes. */
    @Override
    public String toString() {
        return nombreUsuario + " (" + rol + (activo ? "" : ", inactivo") + ")";
    }
}
