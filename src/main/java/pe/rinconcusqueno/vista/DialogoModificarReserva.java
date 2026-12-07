package pe.rinconcusqueno.vista;

import java.awt.Window;
import java.time.LocalTime;
import java.util.stream.Collectors;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import pe.rinconcusqueno.comun.SinDisponibilidadException;
import pe.rinconcusqueno.config.ParametrosNegocio;
import pe.rinconcusqueno.controlador.ControladorReserva;
import pe.rinconcusqueno.modelo.Reserva;
import pe.rinconcusqueno.modelo.ReservaDetalle;
import pe.rinconcusqueno.modelo.SolicitudReserva;
import pe.rinconcusqueno.vista.componentes.Campos;
import pe.rinconcusqueno.vista.componentes.Dialogos;
import pe.rinconcusqueno.vista.componentes.Formulario;
import pe.rinconcusqueno.vista.componentes.Ventanas;

/** CU04 - Modificar reserva. Si la nueva franja se cruza, el cambio se rechaza y nada se modifica. */
final class DialogoModificarReserva extends JDialog {

    private final transient ControladorReserva controlador;
    private final transient Reserva reserva;
    private final JSpinner fecha;
    private final JComboBox<LocalTime> hora;
    private final JSpinner duracion;
    private final JSpinner personas;
    private final JTextField observacion = new JTextField(24);
    private boolean modificada;

    private DialogoModificarReserva(Window padre, ControladorReserva controlador, ReservaDetalle detalle) {
        super(padre, "Modificar reserva " + detalle.codigo(), ModalityType.APPLICATION_MODAL);
        this.controlador = controlador;
        this.reserva = detalle.reserva();
        ParametrosNegocio p = controlador.parametros();
        fecha = Campos.selectorFecha(reserva.fecha());
        hora = Campos.selectorHora(p);
        if (((javax.swing.DefaultComboBoxModel<LocalTime>) hora.getModel()).getIndexOf(reserva.horaInicio()) < 0) {
            // Hora fuera de los turnos configurados: se agrega para no cambiarla sin que el usuario lo note
            hora.addItem(reserva.horaInicio());
        }
        hora.setSelectedItem(reserva.horaInicio());
        duracion = Campos.selectorEntero(reserva.duracionMinutos(), p.duracionMinimaMinutos(),
                p.duracionMaximaMinutos(), p.intervaloMinutos());
        personas = Campos.selectorEntero(reserva.cantidadPersonas(), 1, p.maximoPersonas(), 1);
        observacion.setText(reserva.observacion());

        Formulario formulario = new Formulario();
        String mesa = detalle.numeroMesa() == null ? "sin mesa" : "Mesa " + detalle.numeroMesa();
        formulario.agregarFilaCompleta(new JLabel("Cliente: " + detalle.nombreCliente() + "  ·  " + mesa));
        formulario.agregar("&Fecha", fecha, "Use las flechas para cambiar el día");
        formulario.agregar("&Hora de inicio", hora, null);
        formulario.agregar("&Duración (min)", duracion, null);
        formulario.agregar("Cantidad de &personas", personas, null);
        formulario.agregar("&Observación", observacion, "Opcional");
        Ventanas.armarDialogo(this, formulario,
                Ventanas.boton("Guardar cambios", 'G', "Revalida la disponibilidad y guarda", this::guardar));
    }

    /** Devuelve true si la reserva se modifico. */
    static boolean mostrar(Window padre, ControladorReserva controlador, ReservaDetalle detalle) {
        DialogoModificarReserva dialogo = new DialogoModificarReserva(padre, controlador, detalle);
        dialogo.setVisible(true);
        return dialogo.modificada;
    }

    private void guardar() {
        SolicitudReserva cambios = new SolicitudReserva(reserva.idCliente(), Campos.leerFecha(fecha),
                (LocalTime) hora.getSelectedItem(), Campos.leerEntero(duracion), Campos.leerEntero(personas),
                observacion.getText());
        Dialogos.ejecutar(this, () -> {
            try {
                return controlador.modificarReserva(reserva.id(), cambios);
            } catch (SinDisponibilidadException e) {
                String sugeridos = e.getHorariosSugeridos().stream().map(LocalTime::toString)
                        .collect(Collectors.joining(", "));
                Dialogos.advertir(this, e.getMessage() + "\nSe conservan los datos originales."
                        + (sugeridos.isEmpty() ? "" : "\nHorarios libres sugeridos: " + sugeridos));
                return null;
            }
        }).ifPresent(actualizada -> {
            modificada = true;
            dispose();
        });
    }
}
