package pe.rinconcusqueno.config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;

/**
 * Datos de conexion a MySQL. Se leen de config/db.properties (fuera del codigo y del
 * repositorio) y pueden sobrescribirse con las variables RC_DB_URL, RC_DB_USER y RC_DB_PASSWORD.
 */
public record ConfiguracionBD(String url, String usuario, String password) {

    public static final Path ARCHIVO_POR_DEFECTO = Path.of("config", "db.properties");
    static final String URL_POR_DEFECTO = "jdbc:mysql://localhost:3306/rincon_cusqueno"
            + "?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true"
            + "&serverTimezone=America/Lima&characterEncoding=UTF-8";

    public ConfiguracionBD {
        Objects.requireNonNull(url, "url");
        Objects.requireNonNull(usuario, "usuario");
        password = password == null ? "" : password;
    }

    public static ConfiguracionBD cargar(Path archivo, Map<String, String> entorno) {
        Properties propiedades = new Properties();
        if (Files.isRegularFile(archivo)) {
            try (InputStream entrada = Files.newInputStream(archivo)) {
                propiedades.load(entrada);
            } catch (IOException e) {
                throw new IllegalStateException("No se pudo leer " + archivo.toAbsolutePath(), e);
            }
        }
        return new ConfiguracionBD(
                valor(entorno, "RC_DB_URL", propiedades, "db.url", URL_POR_DEFECTO),
                valor(entorno, "RC_DB_USER", propiedades, "db.usuario", "root"),
                valor(entorno, "RC_DB_PASSWORD", propiedades, "db.password", ""));
    }

    private static String valor(Map<String, String> entorno, String variable,
                                Properties propiedades, String clave, String porDefecto) {
        String desdeEntorno = entorno.get(variable);
        if (desdeEntorno != null && !desdeEntorno.isBlank()) {
            return desdeEntorno.trim();
        }
        return propiedades.getProperty(clave, porDefecto).trim();
    }

    /** No imprime la contrasena. */
    @Override
    public String toString() {
        return "ConfiguracionBD[url=" + url + ", usuario=" + usuario + "]";
    }
}
