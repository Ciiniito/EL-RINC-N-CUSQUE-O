package pe.rinconcusqueno.modelo;

/** Estado operativo de una mesa del salon. */
public enum EstadoMesa {
    DISPONIBLE("Disponible"),
    MANTENIMIENTO("Mantenimiento"),
    INACTIVA("Inactiva");

    private final String valorBD;

    EstadoMesa(String valorBD) {
        this.valorBD = valorBD;
    }

    public String valorBD() {
        return valorBD;
    }

    public static EstadoMesa desdeBD(String valor) {
        for (EstadoMesa estado : values()) {
            if (estado.valorBD.equals(valor)) {
                return estado;
            }
        }
        throw new IllegalArgumentException("Estado de mesa desconocido: " + valor);
    }

    @Override
    public String toString() {
        return valorBD;
    }
}
