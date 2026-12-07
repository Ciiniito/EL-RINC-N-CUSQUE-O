package pe.rinconcusqueno.persistencia.mysql;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.sql.SQLException;
import org.junit.jupiter.api.Test;
import pe.rinconcusqueno.comun.AccesoDatosException;
import pe.rinconcusqueno.comun.ReglaNegocioException;

class PlantillaJdbcTest {

    @Test
    void elErrorDelTriggerSeMuestraTalCualAlUsuario() {
        SQLException error = new SQLException("Error RF12: Solapamiento de horario en la mesa seleccionada.", "45000");

        RuntimeException traducido = PlantillaJdbc.traducir(error, "registrar la reserva");

        assertInstanceOf(ReglaNegocioException.class, traducido);
        assertEquals(error.getMessage(), traducido.getMessage());
    }

    @Test
    void traduceDuplicadosYRestriccionesAMensajesDeNegocio() {
        assertInstanceOf(ReglaNegocioException.class,
                PlantillaJdbc.traducir(new SQLException("dup", "23000", 1062), "x"));
        assertInstanceOf(ReglaNegocioException.class,
                PlantillaJdbc.traducir(new SQLException("check", "HY000", 3819), "x"));
        assertInstanceOf(ReglaNegocioException.class,
                PlantillaJdbc.traducir(new SQLException("fk", "23000", 1452), "x"));
    }

    @Test
    void losErroresTecnicosNoExponenElDetalleSql() {
        RuntimeException traducido = PlantillaJdbc.traducir(
                new SQLException("Communications link failure", "08S01", 0), "consultar datos");

        assertInstanceOf(AccesoDatosException.class, traducido);
        assertEquals("No se pudo consultar datos. Verifique la conexión con la base de datos.", traducido.getMessage());
    }

    @Test
    void sinConexionLanzaAccesoDatosException() {
        MesaDAOMySQL dao = new MesaDAOMySQL(() -> {
            throw new SQLException("Connection refused", "08001");
        });

        assertThrows(AccesoDatosException.class, dao::listarTodas);
    }
}
