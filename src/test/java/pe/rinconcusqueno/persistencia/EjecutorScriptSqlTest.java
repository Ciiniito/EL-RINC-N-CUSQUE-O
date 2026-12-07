package pe.rinconcusqueno.persistencia;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;

class EjecutorScriptSqlTest {

    @Test
    void separaPorPuntoYComaIgnorandoComentarios() {
        List<String> sentencias = EjecutorScriptSql.dividir("-- comentario\nSELECT 1;\n\nSELECT 2;\nSELECT 3");

        assertEquals(List.of("SELECT 1", "SELECT 2", "SELECT 3"), sentencias);
    }

    @Test
    void respetaLaDirectivaDelimiterParaProcedimientosYTriggers() {
        String script = "DELIMITER //\nCREATE PROCEDURE p()\nBEGIN\n  SELECT 1;\n  SELECT 2;\nEND //\nDELIMITER ;\nSELECT 3;";

        List<String> sentencias = EjecutorScriptSql.dividir(script);

        assertEquals(2, sentencias.size());
        assertTrue(sentencias.get(0).startsWith("CREATE PROCEDURE p()"));
        assertTrue(sentencias.get(0).contains("SELECT 1;\n  SELECT 2;"));
        assertEquals("SELECT 3", sentencias.get(1));
    }

    @Test
    void elScriptDelSistemaContieneTablasTriggersYDatosIniciales() throws IOException {
        String script;
        try (InputStream entrada = getClass().getResourceAsStream(InicializadorBD.SCRIPT)) {
            script = new String(entrada.readAllBytes(), StandardCharsets.UTF_8);
        }

        List<String> sentencias = EjecutorScriptSql.dividir(script);

        assertEquals(14, sentencias.size());
        assertTrue(sentencias.stream().anyMatch(s -> s.startsWith("CREATE TRIGGER trg_validar_solapamiento_update")));
        assertTrue(sentencias.stream().anyMatch(s -> s.startsWith("CREATE PROCEDURE sp_validar_reserva")));
        assertTrue(sentencias.stream().noneMatch(s -> s.contains("DELIMITER")));
        assertEquals(12, EjecutorScriptSql.paraConexion(script).size());
        assertTrue(EjecutorScriptSql.paraConexion(script).stream().noneMatch(s -> s.startsWith("USE ")));
    }
}
