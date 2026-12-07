package pe.rinconcusqueno.vista;

import java.awt.BorderLayout;
import java.awt.Window;
import java.util.List;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ListSelectionModel;
import pe.rinconcusqueno.controlador.ControladorReserva;
import pe.rinconcusqueno.modelo.EstadoReserva;
import pe.rinconcusqueno.modelo.Mesa;
import pe.rinconcusqueno.modelo.ReservaDetalle;
import pe.rinconcusqueno.vista.componentes.Dialogos;
import pe.rinconcusqueno.vista.componentes.Formulario;
import pe.rinconcusqueno.vista.componentes.Ventanas;

/**
 * CU06 Confirmar reserva (incluye CU07 Asignar mesa) y cambio de mesa de una reserva confirmada.
 * Solo lista mesas libres y compatibles con la franja; si alguien la ocupa antes, avisa y refresca.
 */
final class DialogoAsignarMesa extends JDialog {

    private final transient ControladorReserva controlador;
    private final transient ReservaDetalle detalle;
    private final JList<Mesa> lista = new JList<>();
    private boolean asignada;

    private DialogoAsignarMesa(Window padre, ControladorReserva controlador, ReservaDetalle detalle) {
        super(padre, esPendiente(detalle) ? "Confirmar reserva " + detalle.codigo()
                : "Cambiar mesa de " + detalle.codigo(), ModalityType.APPLICATION_MODAL);
        this.controlador = controlador;
        this.detalle = detalle;
        lista.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        lista.setVisibleRowCount(8);
        lista.setPrototypeCellValue(new Mesa(0, 999, 20, pe.rinconcusqueno.modelo.EstadoMesa.DISPONIBLE));
        JLabel etiqueta = Formulario.etiqueta("&Mesas libres para " + detalle.reserva().franja() + " ("
                + detalle.reserva().cantidadPersonas() + " personas)", lista, "Elija una mesa con las flechas");

        JPanel cuerpo = new JPanel(new BorderLayout(0, 6));
        cuerpo.add(etiqueta, BorderLayout.NORTH);
        cuerpo.add(new JScrollPane(lista), BorderLayout.CENTER);
        String accion = esPendiente(detalle) ? "Confirmar" : "Cambiar mesa";
        Ventanas.armarDialogo(this, cuerpo, Ventanas.boton(accion, 'C', "Asigna la mesa elegida", this::asignar));
    }

    /** Devuelve true si se asigno una mesa. Avisa y no abre el dialogo si no hay mesas libres. */
    static boolean mostrar(Window padre, ControladorReserva controlador, ReservaDetalle detalle) {
        DialogoAsignarMesa dialogo = new DialogoAsignarMesa(padre, controlador, detalle);
        if (!dialogo.cargarMesas()) {
            dialogo.dispose();
            return false;
        }
        dialogo.pack();
        dialogo.setVisible(true);
        return dialogo.asignada;
    }

    private static boolean esPendiente(ReservaDetalle detalle) {
        return detalle.reserva().estado() == EstadoReserva.PENDIENTE;
    }

    private boolean cargarMesas() {
        List<Mesa> libres = Dialogos.ejecutar(getOwner(), () -> controlador.mesasLibresPara(detalle.reserva().id()))
                .orElse(List.of());
        if (libres.isEmpty()) {
            Dialogos.advertir(getOwner(), "No hay mesas libres compatibles en la franja de esta reserva. "
                    + "La reserva se mantiene en estado '" + detalle.reserva().estado() + "'.");
            return false;
        }
        lista.setListData(libres.toArray(Mesa[]::new));
        lista.setSelectedIndex(0);
        return true;
    }

    private void asignar() {
        Mesa mesa = lista.getSelectedValue();
        if (mesa == null) {
            Dialogos.advertir(this, "Elija una mesa de la lista.");
            return;
        }
        int idReserva = detalle.reserva().id();
        boolean ok = Dialogos.ejecutar(this, () -> esPendiente(detalle)
                ? controlador.confirmarReserva(idReserva, mesa.id())
                : controlador.cambiarMesa(idReserva, mesa.id())).isPresent();
        if (ok) {
            asignada = true;
            dispose();
        } else if (!cargarMesas()) {
            // A1: la mesa se ocupo en paralelo y ya no quedan libres
            dispose();
        }
    }
}
