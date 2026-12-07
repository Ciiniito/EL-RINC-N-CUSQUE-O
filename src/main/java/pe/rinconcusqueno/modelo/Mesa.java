package pe.rinconcusqueno.modelo;

/** Recurso fisico del salon, sujeto a control de capacidad, estado y horario. */
public record Mesa(Integer id, int numero, int capacidad, EstadoMesa estado) {

    public boolean esOperativa() {
        return estado == EstadoMesa.DISPONIBLE;
    }

    public boolean admite(int cantidadPersonas) {
        return cantidadPersonas <= capacidad;
    }

    public Mesa conId(int nuevoId) {
        return new Mesa(nuevoId, numero, capacidad, estado);
    }

    @Override
    public String toString() {
        return String.format("Mesa %02d (%d personas)", numero, capacidad);
    }
}
