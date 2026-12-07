package pe.rinconcusqueno.modelo;

/** Ciclo de vida de una reserva. Solo Pendiente y Confirmada bloquean la franja horaria. */
public enum EstadoReserva {
    PENDIENTE("Pendiente"),
    CONFIRMADA("Confirmada"),
    CANCELADA("Cancelada"),
    COMPLETADA("Completada");

    private final String valorBD;

    EstadoReserva(String valorBD) {
        this.valorBD = valorBD;
    }

    public String valorBD() {
        return valorBD;
    }

    /** Una reserva activa ocupa su franja y todavia puede modificarse o cancelarse. */
    public boolean esActiva() {
        return this == PENDIENTE || this == CONFIRMADA;
    }

    public static EstadoReserva desdeBD(String valor) {
        for (EstadoReserva estado : values()) {
            if (estado.valorBD.equals(valor)) {
                return estado;
            }
        }
        throw new IllegalArgumentException("Estado de reserva desconocido: " + valor);
    }

    @Override
    public String toString() {
        return valorBD;
    }
}
