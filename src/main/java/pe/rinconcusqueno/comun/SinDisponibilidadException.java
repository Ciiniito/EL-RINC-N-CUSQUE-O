package pe.rinconcusqueno.comun;

import java.time.LocalTime;
import java.util.List;

/**
 * No hay mesa libre para la franja pedida (flujo alternativo A2 de CU02).
 * Lleva los horarios alternativos sugeridos por el validador.
 */
public class SinDisponibilidadException extends ReglaNegocioException {

    private final List<LocalTime> horariosSugeridos;

    public SinDisponibilidadException(String mensaje, List<LocalTime> horariosSugeridos) {
        super(mensaje);
        this.horariosSugeridos = List.copyOf(horariosSugeridos);
    }

    public List<LocalTime> getHorariosSugeridos() {
        return horariosSugeridos;
    }
}
