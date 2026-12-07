package pe.rinconcusqueno.modelo;

/** Roles de acceso del personal interno (RNF01). */
public enum Rol {
    RECEPCIONISTA("Recepcionista"),
    ADMINISTRADOR("Administrador");

    private final String valorBD;

    Rol(String valorBD) {
        this.valorBD = valorBD;
    }

    public String valorBD() {
        return valorBD;
    }

    public static Rol desdeBD(String valor) {
        for (Rol rol : values()) {
            if (rol.valorBD.equals(valor)) {
                return rol;
            }
        }
        throw new IllegalArgumentException("Rol desconocido: " + valor);
    }

    @Override
    public String toString() {
        return valorBD;
    }
}
