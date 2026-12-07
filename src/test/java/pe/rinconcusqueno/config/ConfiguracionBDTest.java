package pe.rinconcusqueno.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ConfiguracionBDTest {

    @TempDir
    Path carpeta;

    @Test
    void usaValoresPorDefectoSiNoExisteElArchivo() {
        ConfiguracionBD config = ConfiguracionBD.cargar(carpeta.resolve("no-existe.properties"), Map.of());
        assertEquals(ConfiguracionBD.URL_POR_DEFECTO, config.url());
        assertEquals("root", config.usuario());
        assertEquals("", config.password());
    }

    @Test
    void leeElArchivoYPermiteSobrescribirConVariablesDeEntorno() throws IOException {
        Path archivo = carpeta.resolve("db.properties");
        Files.writeString(archivo, "db.usuario=recepcion\ndb.password=secreta\n");
        ConfiguracionBD config = ConfiguracionBD.cargar(archivo, Map.of("RC_DB_PASSWORD", "desdeEntorno"));
        assertEquals("recepcion", config.usuario());
        assertEquals("desdeEntorno", config.password());
    }

    @Test
    void noMuestraLaContrasenaAlImprimirse() {
        assertFalse(new ConfiguracionBD("jdbc:mysql://x", "root", "secreta").toString().contains("secreta"));
    }
}
