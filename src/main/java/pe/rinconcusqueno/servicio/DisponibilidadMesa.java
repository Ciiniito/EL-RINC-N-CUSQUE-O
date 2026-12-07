package pe.rinconcusqueno.servicio;

import pe.rinconcusqueno.modelo.FranjaHoraria;
import pe.rinconcusqueno.modelo.Mesa;

/** Una mesa con su situacion en la franja consultada; conflicto es la franja que la ocupa, si la hay. */
public record DisponibilidadMesa(Mesa mesa, SituacionMesa situacion, FranjaHoraria conflicto) {

    public boolean estaLibre() {
        return situacion == SituacionMesa.LIBRE;
    }
}
