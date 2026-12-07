package pe.rinconcusqueno.config;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.FileHandler;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

/** Guarda el detalle tecnico de los errores en logs/rincon-cusqueno.log (el usuario ve mensajes simples). */
public final class RegistroEventos {

    private static final Path CARPETA = Path.of("logs");
    private static final int TAMANO_MAXIMO = 1_000_000;
    private static final int ARCHIVOS = 3;

    private RegistroEventos() {
    }

    public static void configurar() {
        System.setProperty("java.util.logging.SimpleFormatter.format",
                "%1$tF %1$tT %4$s %2$s - %5$s%6$s%n");
        try {
            Files.createDirectories(CARPETA);
            FileHandler archivo = new FileHandler(CARPETA.resolve("rincon-cusqueno%g.log").toString(),
                    TAMANO_MAXIMO, ARCHIVOS, true);
            archivo.setFormatter(new SimpleFormatter());
            archivo.setLevel(Level.INFO);
            Logger.getLogger("pe.rinconcusqueno").addHandler(archivo);
        } catch (IOException e) {
            Logger.getLogger(RegistroEventos.class.getName())
                    .log(Level.WARNING, "No se pudo crear el archivo de log; se usara solo la consola", e);
        }
    }
}
