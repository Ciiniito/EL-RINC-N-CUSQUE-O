package pe.rinconcusqueno;

import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.SwingUtilities;
import pe.rinconcusqueno.config.RegistroEventos;
import pe.rinconcusqueno.vista.componentes.Dialogos;
import pe.rinconcusqueno.vista.componentes.Tema;

/** Inicio del Sistema de Reservas de "El Rincón Cusqueño". */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        RegistroEventos.configurar();
        Thread.setDefaultUncaughtExceptionHandler((hilo, error) -> {
            Logger.getLogger(Main.class.getName()).log(Level.SEVERE, "Error no controlado en " + hilo.getName(), error);
            SwingUtilities.invokeLater(() -> Dialogos.error(null,
                    "Ocurrió un error inesperado. El detalle quedó registrado en la carpeta logs."));
        });
        SwingUtilities.invokeLater(() -> {
            Tema.aplicarLookAndFeel();
            new Aplicacion().iniciar();
        });
    }
}
