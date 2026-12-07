package pe.rinconcusqueno.modelo;

import java.time.LocalTime;
import java.util.Objects;
import pe.rinconcusqueno.comun.ReglaNegocioException;

/**
 * Intervalo [inicio, fin) de una reserva dentro de un mismo dia.
 * Dos franjas se cruzan si inicio1 &lt; fin2 y fin1 &gt; inicio2 (RN-Solapamiento),
 * por lo que una reserva que termina a las 21:00 no choca con otra que empieza a las 21:00.
 */
public record FranjaHoraria(LocalTime inicio, LocalTime fin) {

    public FranjaHoraria {
        Objects.requireNonNull(inicio, "inicio");
        Objects.requireNonNull(fin, "fin");
        if (!inicio.isBefore(fin)) {
            throw new ReglaNegocioException("La hora de fin debe ser posterior a la hora de inicio.");
        }
    }

    /** Construye la franja a partir de la duracion; rechaza reservas que pasen de medianoche. */
    public static FranjaHoraria desde(LocalTime inicio, int duracionMinutos) {
        Objects.requireNonNull(inicio, "inicio");
        if (duracionMinutos <= 0) {
            throw new ReglaNegocioException("La duración debe ser mayor que cero.");
        }
        int minutoFinal = inicio.toSecondOfDay() / 60 + duracionMinutos;
        if (minutoFinal >= 24 * 60) {
            throw new ReglaNegocioException("La reserva no puede terminar después de la medianoche.");
        }
        return new FranjaHoraria(inicio, inicio.plusMinutes(duracionMinutos));
    }

    public boolean seSolapaCon(FranjaHoraria otra) {
        return inicio.isBefore(otra.fin) && fin.isAfter(otra.inicio);
    }

    @Override
    public String toString() {
        return inicio + " - " + fin;
    }
}
