package pe.rinconcusqueno.vista.componentes;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;

/** Piezas comunes de las ventanas: dialogos con Aceptar/Cancelar, titulos y botones accesibles. */
public final class Ventanas {

    private static final int MARGEN = 10;

    private Ventanas() {
    }

    /** Arma un dialogo modal: Enter ejecuta el boton principal y Escape cierra sin guardar. */
    public static void armarDialogo(JDialog dialogo, JComponent cuerpo, JButton principal) {
        JButton cancelar = new JButton("Cancelar");
        cancelar.addActionListener(e -> dialogo.dispose());

        JPanel botones = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        botones.add(cancelar);
        botones.add(principal);

        JPanel contenido = new JPanel(new BorderLayout());
        contenido.setBorder(margen());
        contenido.add(cuerpo, BorderLayout.CENTER);
        contenido.add(botones, BorderLayout.SOUTH);
        dialogo.setContentPane(contenido);
        dialogo.getRootPane().setDefaultButton(principal);
        dialogo.getRootPane().registerKeyboardAction(e -> dialogo.dispose(), KeyStroke.getKeyStroke("ESCAPE"),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        dialogo.pack();
        dialogo.setLocationRelativeTo(dialogo.getOwner());
    }

    /** Boton con atajo Alt+letra y descripcion para el lector de pantalla. */
    public static JButton boton(String texto, char atajo, String descripcion, Runnable accion) {
        JButton boton = new JButton(texto);
        boton.setMnemonic(atajo);
        boton.setToolTipText(descripcion);
        boton.getAccessibleContext().setAccessibleDescription(descripcion);
        boton.addActionListener(e -> accion.run());
        return boton;
    }

    public static JLabel titulo(String texto) {
        JLabel titulo = new JLabel(texto);
        titulo.setFont(Tema.fuenteTitulo());
        titulo.setForeground(Tema.PRIMARIO);
        titulo.setBorder(BorderFactory.createEmptyBorder(0, 0, MARGEN, 0));
        return titulo;
    }

    /** Bloque con subtitulo en negrita y borde; el subtitulo escala con el tamano de letra. */
    public static JPanel seccion(String titulo, JComponent contenido) {
        JLabel etiqueta = new JLabel(titulo);
        etiqueta.setFont(Tema.fuenteNegrita());
        etiqueta.setForeground(Tema.PRIMARIO);
        JPanel panel = new JPanel(new BorderLayout(0, 6));
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Tema.NEUTRA_BORDE), BorderFactory.createEmptyBorder(8, 8, 8, 8)));
        panel.add(etiqueta, BorderLayout.NORTH);
        panel.add(contenido, BorderLayout.CENTER);
        return panel;
    }

    /** Anchos preferidos de las columnas, en el mismo orden que el modelo. */
    public static void anchosColumnas(javax.swing.JTable tabla, int... anchos) {
        for (int i = 0; i < anchos.length && i < tabla.getColumnCount(); i++) {
            tabla.getColumnModel().getColumn(i).setPreferredWidth(anchos[i]);
        }
    }

    public static javax.swing.border.Border margen() {
        return BorderFactory.createEmptyBorder(MARGEN, MARGEN, MARGEN, MARGEN);
    }

    public static JPanel filaBotones(JComponent... componentes) {
        JPanel fila = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        fila.setOpaque(false);
        for (JComponent componente : componentes) {
            fila.add(componente);
        }
        return fila;
    }
}
