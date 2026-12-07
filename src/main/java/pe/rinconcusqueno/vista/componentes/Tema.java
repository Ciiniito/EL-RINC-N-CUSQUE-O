package pe.rinconcusqueno.vista.componentes;

import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Font;
import java.awt.Window;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.JComponent;
import javax.swing.JTable;
import javax.swing.UIManager;
import javax.swing.plaf.FontUIResource;

/**
 * Colores, tipografia y tamano de letra de la aplicacion. Los colores cumplen contraste
 * WCAG AA y el estado de cada mesa se comunica tambien con texto (no solo con color).
 */
public final class Tema {

    public static final Color PRIMARIO = new Color(0x1F3A5F);
    public static final Color SOBRE_PRIMARIO = Color.WHITE;
    public static final Color FONDO = new Color(0xF7F8FA);
    public static final Color TEXTO = new Color(0x1B1B1F);
    public static final Color TEXTO_SECUNDARIO = new Color(0x44474E);

    public static final Color LIBRE_FONDO = new Color(0xE6F4EA);
    public static final Color LIBRE_BORDE = new Color(0x146C2E);
    public static final Color OCUPADA_FONDO = new Color(0xFCE8E6);
    public static final Color OCUPADA_BORDE = new Color(0xA50E0E);
    public static final Color BLOQUEADA_FONDO = new Color(0xFEF7E0);
    public static final Color BLOQUEADA_BORDE = new Color(0x7A4B00);
    public static final Color NEUTRA_FONDO = new Color(0xF1F3F4);
    public static final Color NEUTRA_BORDE = new Color(0x5F6368);
    public static final Color SELECCION_FONDO = new Color(0xD3E3FD);
    public static final Color SELECCION_BORDE = new Color(0x0B57D0);
    public static final Color EXITO = new Color(0x146C2E);
    public static final Color ALERTA = new Color(0xA50E0E);

    private static final int TAMANO_BASE = 15;
    private static final int TAMANO_MINIMO = 12;
    private static final int TAMANO_MAXIMO = 26;
    private static final Logger LOG = Logger.getLogger(Tema.class.getName());

    private static int tamanoActual = TAMANO_BASE;

    private Tema() {
    }

    public static void aplicarLookAndFeel() {
        try {
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (ReflectiveOperationException | javax.swing.UnsupportedLookAndFeelException e) {
            LOG.log(Level.WARNING, "No se pudo aplicar Nimbus; se usa el aspecto por defecto", e);
        }
        UIManager.put("control", FONDO);
        UIManager.put("nimbusBase", PRIMARIO);
        UIManager.put("nimbusFocus", SELECCION_BORDE);
        UIManager.put("nimbusSelectionBackground", PRIMARIO);
        UIManager.put("text", TEXTO);
        aplicarFuenteGlobal(tamanoActual);
    }

    public static int tamanoActual() {
        return tamanoActual;
    }

    /** Titulo grande relativo al tamano de letra actual. */
    public static Font fuenteTitulo() {
        return new Font(Font.SANS_SERIF, Font.BOLD, Math.round(tamanoActual * 1.35f));
    }

    public static Font fuenteNegrita() {
        return new Font(Font.SANS_SERIF, Font.BOLD, tamanoActual);
    }

    /** Aumenta o reduce la letra de toda la ventana (accesibilidad para baja vision). */
    public static void cambiarTamano(int delta, Window ventana) {
        int nuevo = Math.max(TAMANO_MINIMO, Math.min(TAMANO_MAXIMO, tamanoActual + delta));
        if (nuevo == tamanoActual) {
            return;
        }
        float factor = (float) nuevo / tamanoActual;
        tamanoActual = nuevo;
        aplicarFuenteGlobal(nuevo);
        escalar(ventana, factor);
        ventana.revalidate();
        ventana.repaint();
    }

    public static void restablecerTamano(Window ventana) {
        cambiarTamano(TAMANO_BASE - tamanoActual, ventana);
    }

    private static void aplicarFuenteGlobal(int tamano) {
        FontUIResource fuente = new FontUIResource(Font.SANS_SERIF, Font.PLAIN, tamano);
        UIManager.getLookAndFeelDefaults().put("defaultFont", fuente);
        UIManager.put("defaultFont", fuente);
        for (Object clave : UIManager.getLookAndFeelDefaults().keySet().toArray()) {
            if (clave.toString().endsWith(".font")) {
                UIManager.put(clave, fuente);
            }
        }
    }

    private static void escalar(Component componente, float factor) {
        Font fuente = componente.getFont();
        if (fuente != null) {
            componente.setFont(fuente.deriveFont(fuente.getSize2D() * factor));
        }
        if (componente instanceof javax.swing.JSpinner spinner
                && spinner.getEditor() instanceof javax.swing.JSpinner.DefaultEditor editor) {
            editor.getTextField().setFont(spinner.getFont());
            return;
        }
        if (componente instanceof JTable tabla) {
            tabla.setRowHeight(Math.round(tamanoActual * 1.9f));
            escalar(tabla.getTableHeader(), factor);
        }
        if (componente instanceof JComponent jc && jc.getComponentPopupMenu() != null) {
            escalar(jc.getComponentPopupMenu(), factor);
        }
        if (componente instanceof javax.swing.JMenu menu) {
            for (Component item : menu.getMenuComponents()) {
                escalar(item, factor);
            }
        }
        if (componente instanceof Container contenedor) {
            for (Component hijo : contenedor.getComponents()) {
                escalar(hijo, factor);
            }
        }
    }
}
