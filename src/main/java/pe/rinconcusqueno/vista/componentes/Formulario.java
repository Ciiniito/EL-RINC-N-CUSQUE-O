package pe.rinconcusqueno.vista.componentes;

import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;

/**
 * Formulario en dos columnas (etiqueta / campo). Cada etiqueta queda asociada a su campo
 * (setLabelFor) para que el lector de pantalla la anuncie, y la letra marcada con '&amp;'
 * se convierte en atajo de teclado Alt+letra.
 */
public final class Formulario extends JPanel {

    private static final int ESPACIO = 6;
    private int fila;

    public Formulario() {
        super(new GridBagLayout());
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(ESPACIO, ESPACIO, ESPACIO, ESPACIO));
    }

    /**
     * Agrega una fila con etiqueta y campo.
     *
     * @param etiqueta    texto visible; "&amp;Telefono" define Alt+T como atajo
     * @param descripcion ayuda adicional para el lector de pantalla y el tooltip (puede ser null)
     */
    public <T extends JComponent> T agregar(String etiqueta, T campo, String descripcion) {
        JLabel label = Formulario.etiqueta(etiqueta, campo, descripcion);
        add(label, restricciones(0, 0, GridBagConstraints.NONE));
        add(campo, restricciones(1, 1, GridBagConstraints.HORIZONTAL));
        fila++;
        return campo;
    }

    /** Agrega un componente que ocupa las dos columnas (botones, mensajes). */
    public void agregarFilaCompleta(JComponent componente) {
        GridBagConstraints c = restricciones(0, 1, GridBagConstraints.HORIZONTAL);
        c.gridwidth = 2;
        add(componente, c);
        fila++;
    }

    /** Empuja las filas hacia arriba cuando el panel es mas alto que el contenido. */
    public void cerrar() {
        GridBagConstraints c = restricciones(0, 1, GridBagConstraints.BOTH);
        c.gridwidth = 2;
        c.weighty = 1;
        add(new JLabel(), c);
    }

    /** Crea una etiqueta accesible ligada a su campo. */
    public static JLabel etiqueta(String texto, JComponent campo, String descripcion) {
        int indice = texto.indexOf('&');
        String limpio = texto.replace("&", "");
        JLabel label = new JLabel(limpio + ":");
        label.setLabelFor(campo);
        if (indice >= 0 && indice < limpio.length()) {
            label.setDisplayedMnemonic(limpio.charAt(indice));
            label.setDisplayedMnemonicIndex(indice);
        }
        campo.getAccessibleContext().setAccessibleName(limpio);
        if (descripcion != null) {
            campo.getAccessibleContext().setAccessibleDescription(descripcion);
            campo.setToolTipText(descripcion);
        }
        return label;
    }

    private GridBagConstraints restricciones(int columna, double pesoX, int relleno) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = columna;
        c.gridy = fila;
        c.weightx = pesoX;
        c.fill = relleno;
        c.anchor = GridBagConstraints.LINE_START;
        c.insets = new Insets(ESPACIO, ESPACIO, ESPACIO, ESPACIO);
        return c;
    }
}
