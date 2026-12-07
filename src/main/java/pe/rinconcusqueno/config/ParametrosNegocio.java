package pe.rinconcusqueno.config;

import java.io.IOException;
import java.io.InputStream;
import java.time.LocalTime;
import java.util.Properties;
import pe.rinconcusqueno.comun.ReglaNegocioException;
import pe.rinconcusqueno.modelo.FranjaHoraria;

/**
 * Parametros del negocio configurables sin tocar el codigo (recomendacion de la empresa):
 * duracion estandar de la reserva, limites y horario de atencion.
 */
public record ParametrosNegocio(
        int duracionEstandarMinutos,
        int duracionMinimaMinutos,
        int duracionMaximaMinutos,
        LocalTime horaApertura,
        LocalTime horaCierre,
        int intervaloMinutos,
        int maximoPersonas,
        int maximoSugerencias) {

    public static final String RECURSO = "/app.properties";

    public ParametrosNegocio {
        if (duracionMinimaMinutos <= 0 || duracionMinimaMinutos > duracionMaximaMinutos) {
            throw new IllegalArgumentException("Rango de duracion invalido");
        }
        if (duracionEstandarMinutos < duracionMinimaMinutos || duracionEstandarMinutos > duracionMaximaMinutos) {
            throw new IllegalArgumentException("La duracion estandar debe estar dentro del rango");
        }
        if (!horaApertura.isBefore(horaCierre)) {
            throw new IllegalArgumentException("La hora de apertura debe ser anterior al cierre");
        }
        if (intervaloMinutos <= 0 || maximoPersonas <= 0 || maximoSugerencias <= 0) {
            throw new IllegalArgumentException("Intervalo, maximo de personas y sugerencias deben ser positivos");
        }
    }

    public static ParametrosNegocio porDefecto() {
        return new ParametrosNegocio(120, 30, 240, LocalTime.of(11, 0), LocalTime.of(23, 0), 30, 20, 5);
    }

    /** Lee app.properties del classpath; si falta, usa los valores por defecto. */
    public static ParametrosNegocio cargar() {
        try (InputStream entrada = ParametrosNegocio.class.getResourceAsStream(RECURSO)) {
            if (entrada == null) {
                return porDefecto();
            }
            Properties propiedades = new Properties();
            propiedades.load(entrada);
            return desde(propiedades);
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo leer " + RECURSO, e);
        }
    }

    public static ParametrosNegocio desde(Properties p) {
        ParametrosNegocio base = porDefecto();
        return new ParametrosNegocio(
                entero(p, "reserva.duracion.estandar", base.duracionEstandarMinutos),
                entero(p, "reserva.duracion.minima", base.duracionMinimaMinutos),
                entero(p, "reserva.duracion.maxima", base.duracionMaximaMinutos),
                hora(p, "restaurante.hora.apertura", base.horaApertura),
                hora(p, "restaurante.hora.cierre", base.horaCierre),
                entero(p, "reserva.intervalo.minutos", base.intervaloMinutos),
                entero(p, "reserva.personas.maximo", base.maximoPersonas),
                entero(p, "reserva.sugerencias.maximo", base.maximoSugerencias));
    }

    /**
     * Valida duracion y horario de atencion y devuelve la franja resultante.
     * La reserva debe empezar desde la apertura y terminar a mas tardar al cierre.
     */
    public FranjaHoraria validarFranja(LocalTime horaInicio, int duracionMinutos) {
        if (horaInicio == null) {
            throw new ReglaNegocioException("El campo \"Hora de inicio\" es obligatorio.");
        }
        if (duracionMinutos < duracionMinimaMinutos || duracionMinutos > duracionMaximaMinutos) {
            throw new ReglaNegocioException("La duración debe estar entre " + duracionMinimaMinutos
                    + " y " + duracionMaximaMinutos + " minutos.");
        }
        FranjaHoraria franja = FranjaHoraria.desde(horaInicio, duracionMinutos);
        if (horaInicio.isBefore(horaApertura) || franja.fin().isAfter(horaCierre)) {
            throw new ReglaNegocioException("La reserva debe estar dentro del horario de atención ("
                    + horaApertura + " a " + horaCierre + ").");
        }
        return franja;
    }

    /** Minutos de atencion por dia; base para el porcentaje de ocupacion (CU11). */
    public int minutosAtencionPorDia() {
        return (horaCierre.toSecondOfDay() - horaApertura.toSecondOfDay()) / 60;
    }

    private static int entero(Properties p, String clave, int porDefecto) {
        String valor = p.getProperty(clave);
        if (valor == null || valor.isBlank()) {
            return porDefecto;
        }
        try {
            return Integer.parseInt(valor.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Valor numerico invalido en " + clave + ": " + valor, e);
        }
    }

    private static LocalTime hora(Properties p, String clave, LocalTime porDefecto) {
        String valor = p.getProperty(clave);
        return valor == null || valor.isBlank() ? porDefecto : LocalTime.parse(valor.trim());
    }
}
