package pe.rinconcusqueno.vista.componentes;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import javax.swing.JComboBox;
import javax.swing.JSpinner;
import javax.swing.SpinnerDateModel;
import javax.swing.SpinnerNumberModel;
import pe.rinconcusqueno.config.ParametrosNegocio;

/**
 * Campos de entrada que evitan errores de escritura: la fecha se cambia con flechas
 * (teclado), la hora se elige de una lista de turnos validos y los numeros tienen limites.
 */
public final class Campos {

    public static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final String PATRON_SPINNER = "dd/MM/yyyy";

    private Campos() {
    }

    public static JSpinner selectorFecha(LocalDate inicial) {
        SpinnerDateModel modelo = new SpinnerDateModel(aDate(inicial), null, null, Calendar.DAY_OF_MONTH);
        JSpinner spinner = new JSpinner(modelo);
        spinner.setEditor(new JSpinner.DateEditor(spinner, PATRON_SPINNER));
        return spinner;
    }

    public static LocalDate leerFecha(JSpinner selector) {
        confirmarTexto(selector);
        Date valor = (Date) selector.getValue();
        return valor.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }

    public static void escribirFecha(JSpinner selector, LocalDate fecha) {
        selector.setValue(aDate(fecha));
    }

    /** Lista de horas de inicio posibles segun el horario de atencion y el intervalo configurado. */
    public static JComboBox<LocalTime> selectorHora(ParametrosNegocio parametros) {
        List<LocalTime> horas = new ArrayList<>();
        LocalTime hora = parametros.horaApertura();
        LocalTime limite = parametros.horaCierre().minusMinutes(parametros.duracionMinimaMinutos());
        while (!hora.isAfter(limite)) {
            horas.add(hora);
            hora = hora.plusMinutes(parametros.intervaloMinutos());
        }
        return new JComboBox<>(horas.toArray(LocalTime[]::new));
    }

    public static JSpinner selectorEntero(int inicial, int minimo, int maximo, int paso) {
        return new JSpinner(new SpinnerNumberModel(inicial, minimo, maximo, paso));
    }

    public static int leerEntero(JSpinner selector) {
        confirmarTexto(selector);
        return ((Number) selector.getValue()).intValue();
    }

    public static String formatear(LocalDate fecha) {
        return fecha == null ? "" : FORMATO_FECHA.format(fecha);
    }

    /** Toma lo que el usuario escribio a mano; si no es valido, el campo vuelve al ultimo valor correcto. */
    private static void confirmarTexto(JSpinner selector) {
        try {
            selector.commitEdit();
        } catch (java.text.ParseException e) {
            ((JSpinner.DefaultEditor) selector.getEditor()).getTextField().setValue(selector.getValue());
        }
    }

    private static Date aDate(LocalDate fecha) {
        return Date.from(fecha.atStartOfDay(ZoneId.systemDefault()).toInstant());
    }
}
