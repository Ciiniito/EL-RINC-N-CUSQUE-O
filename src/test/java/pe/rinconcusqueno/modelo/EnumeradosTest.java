package pe.rinconcusqueno.modelo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class EnumeradosTest {

    @Test
    void convierteLosValoresDeLaBaseDeDatosEnAmbosSentidos() {
        for (Rol rol : Rol.values()) {
            assertEquals(rol, Rol.desdeBD(rol.valorBD()));
        }
        for (EstadoMesa estado : EstadoMesa.values()) {
            assertEquals(estado, EstadoMesa.desdeBD(estado.toString()));
        }
        for (EstadoReserva estado : EstadoReserva.values()) {
            assertEquals(estado, EstadoReserva.desdeBD(estado.valorBD()));
        }
    }

    @Test
    void rechazaValoresDesconocidos() {
        assertThrows(IllegalArgumentException.class, () -> Rol.desdeBD("Cocinero"));
        assertThrows(IllegalArgumentException.class, () -> EstadoMesa.desdeBD("Rota"));
        assertThrows(IllegalArgumentException.class, () -> EstadoReserva.desdeBD("Perdida"));
    }

    @Test
    void soloPendienteYConfirmadaSonActivas() {
        assertTrue(EstadoReserva.PENDIENTE.esActiva());
        assertTrue(EstadoReserva.CONFIRMADA.esActiva());
        assertFalse(EstadoReserva.CANCELADA.esActiva());
        assertFalse(EstadoReserva.COMPLETADA.esActiva());
    }

    @Test
    void elUsuarioNoExponeSuHashAlImprimirse() {
        Usuario usuario = new Usuario(1, "admin", "$2a$10$secreto", Rol.ADMINISTRADOR, false);
        assertFalse(usuario.toString().contains("secreto"));
        assertTrue(usuario.toString().contains("inactivo"));
    }

    @Test
    void generaElCodigoLegibleDeLaReserva() {
        Reserva reserva = new Reserva(148, 1, 4, 1, java.time.LocalDate.of(2026, 11, 28),
                java.time.LocalTime.of(19, 0), 120, 4, EstadoReserva.CONFIRMADA, null);
        assertEquals("RES-2026-0148", ReservaDetalle.codigoDe(reserva));
        assertEquals(java.time.LocalTime.of(21, 0), reserva.horaFin());
        assertEquals("Mesa 04 (4 personas)", new Mesa(4, 4, 4, EstadoMesa.DISPONIBLE).toString());
    }
}
