package pe.rinconcusqueno.persistencia;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Divide un script SQL en sentencias respetando la directiva DELIMITER de MySQL,
 * para que el mismo archivo funcione en MySQL Workbench y desde la aplicacion.
 */
public final class EjecutorScriptSql {

    private static final String DIRECTIVA = "DELIMITER";

    private EjecutorScriptSql() {
    }

    public static List<String> dividir(String script) {
        List<String> sentencias = new ArrayList<>();
        StringBuilder actual = new StringBuilder();
        String delimitador = ";";
        for (String linea : script.split("\\R")) {
            String recortada = linea.trim();
            if (actual.isEmpty() && (recortada.isEmpty() || recortada.startsWith("--"))) {
                continue;
            }
            if (recortada.toUpperCase(Locale.ROOT).startsWith(DIRECTIVA + " ")) {
                delimitador = recortada.substring(DIRECTIVA.length()).trim();
                continue;
            }
            if (recortada.endsWith(delimitador)) {
                String sinDelimitador = linea.substring(0, linea.lastIndexOf(delimitador));
                actual.append(sinDelimitador);
                agregarSiNoVacia(sentencias, actual.toString());
                actual.setLength(0);
            } else {
                actual.append(linea).append('\n');
            }
        }
        agregarSiNoVacia(sentencias, actual.toString());
        return List.copyOf(sentencias);
    }

    /**
     * Sentencias a ejecutar desde la aplicacion: omite CREATE DATABASE y USE porque la base
     * de datos ya viene indicada en la URL de conexion (asi se puede usar otro nombre o una base de pruebas).
     */
    public static List<String> paraConexion(String script) {
        return dividir(script).stream()
                .filter(sql -> !sql.toUpperCase(Locale.ROOT).startsWith("CREATE DATABASE"))
                .filter(sql -> !sql.toUpperCase(Locale.ROOT).startsWith("USE "))
                .toList();
    }

    private static void agregarSiNoVacia(List<String> sentencias, String sentencia) {
        String limpia = sentencia.trim();
        if (!limpia.isEmpty()) {
            sentencias.add(limpia);
        }
    }
}
