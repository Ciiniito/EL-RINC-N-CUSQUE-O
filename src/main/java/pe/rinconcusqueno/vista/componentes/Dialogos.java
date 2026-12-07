package pe.rinconcusqueno.vista.componentes;

import java.awt.Component;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.JOptionPane;
import pe.rinconcusqueno.comun.AccesoDatosException;
import pe.rinconcusqueno.comun.ReglaNegocioException;

/**
 * Mensajes al usuario y manejo uniforme de errores en la vista: las reglas de negocio se
 * muestran como aviso, los fallos tecnicos como error con un texto comprensible, y el
 * detalle tecnico se registra en el log (nunca se muestra la traza al usuario).
 */
public final class Dialogos {

    private static final Logger LOG = Logger.getLogger(Dialogos.class.getName());
    private static final String TITULO = "El Rincón Cusqueño";

    private Dialogos() {
    }

    public static void informar(Component padre, String mensaje) {
        JOptionPane.showMessageDialog(padre, mensaje, TITULO, JOptionPane.INFORMATION_MESSAGE);
    }

    public static void advertir(Component padre, String mensaje) {
        JOptionPane.showMessageDialog(padre, mensaje, TITULO, JOptionPane.WARNING_MESSAGE);
    }

    public static void error(Component padre, String mensaje) {
        JOptionPane.showMessageDialog(padre, mensaje, TITULO, JOptionPane.ERROR_MESSAGE);
    }

    public static boolean confirmar(Component padre, String pregunta) {
        return JOptionPane.showConfirmDialog(padre, pregunta, TITULO, JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE) == JOptionPane.YES_OPTION;
    }

    /** Ejecuta una accion de la vista mostrando cualquier error de forma amigable. */
    public static boolean ejecutar(Component padre, Runnable accion) {
        return ejecutar(padre, () -> {
            accion.run();
            return Boolean.TRUE;
        }).isPresent();
    }

    /** Igual que ejecutar, pero devuelve el resultado o vacio si hubo un error. */
    public static <T> Optional<T> ejecutar(Component padre, Supplier<T> accion) {
        try {
            return Optional.ofNullable(accion.get());
        } catch (ReglaNegocioException e) {
            advertir(padre, e.getMessage());
        } catch (AccesoDatosException e) {
            LOG.log(Level.SEVERE, "Fallo de acceso a datos", e);
            error(padre, e.getMessage());
        } catch (RuntimeException e) {
            LOG.log(Level.SEVERE, "Error inesperado en la vista", e);
            error(padre, "Ocurrió un error inesperado. El detalle quedó registrado en la carpeta logs.");
        }
        return Optional.empty();
    }
}
