package pe.rinconcusqueno.modelo;

/** Reserva con los datos relacionados que se muestran en los listados (CU08). */
public record ReservaDetalle(
        Reserva reserva,
        String nombreCliente,
        String telefonoCliente,
        Integer numeroMesa,
        String usuarioCrea) {

    public String codigo() {
        return codigoDe(reserva);
    }

    /** Codigo legible de la reserva, por ejemplo RES-2026-0148. */
    public static String codigoDe(Reserva reserva) {
        return String.format("RES-%d-%04d", reserva.fecha().getYear(), reserva.id());
    }
}
