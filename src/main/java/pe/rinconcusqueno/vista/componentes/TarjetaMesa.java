package pe.rinconcusqueno.vista.componentes;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.JToggleButton;
import pe.rinconcusqueno.servicio.DisponibilidadMesa;

/**
 * Tarjeta del monitor de disponibilidad. Es un boton de alternar, asi que se recorre con
 * Tab y se elige con Espacio. El estado se escribe en texto ademas de usar color, y el
 * lector de pantalla anuncia "Mesa 4, capacidad 4 personas, libre".
 */
public final class TarjetaMesa extends JToggleButton {

    private static final int ARCO = 14;
    private static final int GROSOR = 2;
    private static final int GROSOR_SELECCION = 4;
    private static final int ANCHO_MINIMO = 170;
    private static final int ALTO_MINIMO = 96;

    private final transient DisponibilidadMesa disponibilidad;

    public TarjetaMesa(DisponibilidadMesa disponibilidad) {
        this.disponibilidad = disponibilidad;
        setContentAreaFilled(false);
        setFocusPainted(false);
        setBorderPainted(false);
        setOpaque(false);
        setText(textoHtml(false));
        getAccessibleContext().setAccessibleName(textoAccesible());
        addItemListener(evento -> setText(textoHtml(isSelected())));
    }

    /** El tamano crece con la letra para que el texto nunca se corte. */
    @Override
    public Dimension getPreferredSize() {
        Dimension texto = super.getPreferredSize();
        int relleno = 6 * GROSOR_SELECCION;
        return new Dimension(Math.max(ANCHO_MINIMO, texto.width + relleno), Math.max(ALTO_MINIMO, texto.height + relleno));
    }

    public DisponibilidadMesa getDisponibilidad() {
        return disponibilidad;
    }

    public boolean esSeleccionable() {
        return disponibilidad.estaLibre();
    }

    private String textoHtml(boolean seleccionada) {
        String estado = seleccionada ? "&#10003; SELECCIONADA" : estadoCorto();
        String detalle = disponibilidad.conflicto() == null ? "" : "<br>" + disponibilidad.conflicto();
        return String.format("<html><center><b>Mesa %02d</b> (%dp)<br><font color='%s'><b>%s</b></font>%s</center></html>",
                disponibilidad.mesa().numero(), disponibilidad.mesa().capacidad(), colorHex(colorBorde(seleccionada)),
                estado, detalle);
    }

    private String estadoCorto() {
        return switch (disponibilidad.situacion()) {
            case LIBRE -> "LIBRE";
            case OCUPADA -> "OCUPADA";
            case CAPACIDAD_INSUFICIENTE -> "CAPACIDAD INSUFICIENTE";
            case NO_OPERATIVA -> "MANTENIMIENTO";
        };
    }

    private String textoAccesible() {
        String texto = "Mesa " + disponibilidad.mesa().numero() + ", capacidad " + disponibilidad.mesa().capacidad()
                + " personas, " + disponibilidad.situacion().descripcion();
        return disponibilidad.conflicto() == null ? texto : texto + " de " + disponibilidad.conflicto();
    }

    private Color colorFondo(boolean seleccionada) {
        if (seleccionada) {
            return Tema.SELECCION_FONDO;
        }
        return switch (disponibilidad.situacion()) {
            case LIBRE -> Tema.LIBRE_FONDO;
            case OCUPADA -> Tema.OCUPADA_FONDO;
            case NO_OPERATIVA -> Tema.BLOQUEADA_FONDO;
            case CAPACIDAD_INSUFICIENTE -> Tema.NEUTRA_FONDO;
        };
    }

    private Color colorBorde(boolean seleccionada) {
        if (seleccionada) {
            return Tema.SELECCION_BORDE;
        }
        return switch (disponibilidad.situacion()) {
            case LIBRE -> Tema.LIBRE_BORDE;
            case OCUPADA -> Tema.OCUPADA_BORDE;
            case NO_OPERATIVA -> Tema.BLOQUEADA_BORDE;
            case CAPACIDAD_INSUFICIENTE -> Tema.NEUTRA_BORDE;
        };
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            boolean seleccionada = isSelected();
            int margen = GROSOR_SELECCION;
            int ancho = getWidth() - 2 * margen;
            int alto = getHeight() - 2 * margen;
            g2.setColor(colorFondo(seleccionada));
            g2.fillRoundRect(margen, margen, ancho, alto, ARCO, ARCO);
            g2.setColor(colorBorde(seleccionada));
            g2.setStroke(new BasicStroke(seleccionada ? GROSOR_SELECCION : GROSOR));
            g2.drawRoundRect(margen, margen, ancho, alto, ARCO, ARCO);
            if (isFocusOwner()) {
                pintarFoco(g2);
            }
        } finally {
            g2.dispose();
        }
        super.paintComponent(g);
    }

    /** Indicador de foco visible para quien navega con teclado. */
    private void pintarFoco(Graphics2D g2) {
        g2.setColor(Tema.TEXTO);
        g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 1f, new float[] {4f, 3f}, 0f));
        g2.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, ARCO + 4, ARCO + 4);
    }

    private static String colorHex(Color color) {
        return String.format("#%02x%02x%02x", color.getRed(), color.getGreen(), color.getBlue());
    }
}
