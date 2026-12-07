package pe.rinconcusqueno.modelo;

/** Persona que solicita la reserva por telefono, redes sociales o en persona. */
public record Cliente(Integer id, String nombres, String apellidos, String telefono, String correo) {

    public String nombreCompleto() {
        return nombres + " " + apellidos;
    }

    public Cliente conId(int nuevoId) {
        return new Cliente(nuevoId, nombres, apellidos, telefono, correo);
    }

    @Override
    public String toString() {
        return nombreCompleto() + " (" + telefono + ")";
    }
}
