package pe.rinconcusqueno.servicio;

/** Resultado de evaluar una mesa para una franja y cantidad de personas (CU03). */
public enum SituacionMesa {
    LIBRE("Libre"),
    OCUPADA("Ocupada (cruce de horario)"),
    CAPACIDAD_INSUFICIENTE("Capacidad insuficiente"),
    NO_OPERATIVA("En mantenimiento");

    private final String descripcion;

    SituacionMesa(String descripcion) {
        this.descripcion = descripcion;
    }

    public String descripcion() {
        return descripcion;
    }
}
