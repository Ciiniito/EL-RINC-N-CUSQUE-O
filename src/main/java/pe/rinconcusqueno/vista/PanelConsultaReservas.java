package pe.rinconcusqueno.vista;

import java.awt.BorderLayout;
import java.awt.Window;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import pe.rinconcusqueno.controlador.ControladorReserva;
import pe.rinconcusqueno.modelo.EstadoReserva;
import pe.rinconcusqueno.modelo.FiltroReservas;
import pe.rinconcusqueno.modelo.ReservaDetalle;
import pe.rinconcusqueno.vista.componentes.Campos;
import pe.rinconcusqueno.vista.componentes.Dialogos;
import pe.rinconcusqueno.vista.componentes.Formulario;
import pe.rinconcusqueno.vista.componentes.ModeloTabla;
import pe.rinconcusqueno.vista.componentes.Ventanas;

/**
 * CU08 Consultar reservas (Recepcionista y Administrador). Para el recepcionista agrega las
 * acciones CU04 Modificar, CU05 Cancelar, CU06/CU07 Confirmar o cambiar mesa y Completar.
 */
final class PanelConsultaReservas extends JPanel {

    private static final String TODOS = "Todos";

    private final transient ControladorReserva controlador;
    private final JCheckBox filtrarFecha = new JCheckBox("Filtrar por fecha", true);
    private final JSpinner fecha = Campos.selectorFecha(LocalDate.now());
    private final JComboBox<Object> estado = new JComboBox<>();
    private final JTextField cliente = new JTextField(16);
    private final JLabel resumen = new JLabel(" ");
    private final ModeloTabla<ReservaDetalle> modelo = new ModeloTabla<>(List.of(
            ModeloTabla.columna("Código", ReservaDetalle::codigo),
            ModeloTabla.columna("Fecha", d -> Campos.formatear(d.reserva().fecha())),
            ModeloTabla.columna("Inicio", d -> d.reserva().horaInicio()),
            ModeloTabla.columna("Fin", d -> d.reserva().horaFin()),
            ModeloTabla.columna("Min", d -> d.reserva().duracionMinutos()),
            ModeloTabla.columna("Cliente", ReservaDetalle::nombreCliente),
            ModeloTabla.columna("Teléfono", ReservaDetalle::telefonoCliente),
            ModeloTabla.columna("Personas", d -> d.reserva().cantidadPersonas()),
            ModeloTabla.columna("Mesa", ReservaDetalle::numeroMesa),
            ModeloTabla.columna("Estado", d -> d.reserva().estado()),
            ModeloTabla.columna("Registró", ReservaDetalle::usuarioCrea),
            ModeloTabla.columna("Observación", d -> d.reserva().observacion())));
    private final JTable tabla = modelo.crearTabla("Listado de reservas");
    private final JButton modificar = Ventanas.boton("Modificar", 'M', "CU04: cambiar fecha, hora o personas",
            this::modificar);
    private final JButton cancelar = Ventanas.boton("Cancelar reserva", 'A', "CU05: cancelar y liberar la mesa",
            this::cancelar);
    private final JButton confirmar = Ventanas.boton("Confirmar / asignar mesa", 'O',
            "CU06 y CU07: asignar una mesa libre", this::asignarMesa);
    private final JButton completar = Ventanas.boton("Marcar completada", 'P',
            "El cliente ya fue atendido", this::completar);

    PanelConsultaReservas(ControladorReserva controlador) {
        super(new BorderLayout(0, 8));
        this.controlador = controlador;
        setBorder(Ventanas.margen());
        estado.addItem(TODOS);
        for (EstadoReserva valor : EstadoReserva.values()) {
            estado.addItem(valor);
        }
        add(construirFiltros(), BorderLayout.NORTH);
        Ventanas.anchosColumnas(tabla, 130, 95, 60, 60, 45, 190, 100, 70, 50, 95, 90, 160);
        add(new JScrollPane(tabla), BorderLayout.CENTER);
        add(construirAcciones(), BorderLayout.SOUTH);
        tabla.getSelectionModel().addListSelectionListener(e -> actualizarBotones());
        filtrarFecha.addActionListener(e -> fecha.setEnabled(filtrarFecha.isSelected()));
        buscar();
    }

    private JPanel construirFiltros() {
        JPanel norte = new JPanel(new BorderLayout());
        norte.add(Ventanas.titulo("Consultar reservas (CU08)"), BorderLayout.NORTH);
        JPanel filtros = Ventanas.filaBotones();
        filtros.add(filtrarFecha);
        filtros.add(Formulario.etiqueta("&Fecha", fecha, "Fecha de la reserva"));
        filtros.add(fecha);
        filtros.add(Formulario.etiqueta("&Estado", estado, null));
        filtros.add(estado);
        filtros.add(Formulario.etiqueta("C&liente", cliente, "Nombre, apellido o teléfono"));
        filtros.add(cliente);
        filtros.add(Ventanas.boton("Buscar", 'B', "Aplicar filtros", this::buscar));
        cliente.addActionListener(e -> buscar());
        norte.add(filtros, BorderLayout.CENTER);
        return norte;
    }

    private JPanel construirAcciones() {
        JPanel sur = new JPanel(new BorderLayout());
        sur.add(resumen, BorderLayout.NORTH);
        if (controlador.puedeOperarReservas()) {
            sur.add(Ventanas.filaBotones(modificar, confirmar, cancelar, completar), BorderLayout.CENTER);
        }
        actualizarBotones();
        return sur;
    }

    /** Vuelve a cargar el listado con los filtros actuales (tambien lo usa la ventana al cambiar de pestana). */
    void buscar() {
        LocalDate dia = filtrarFecha.isSelected() ? Campos.leerFecha(fecha) : null;
        EstadoReserva elegido = estado.getSelectedItem() instanceof EstadoReserva e ? e : null;
        FiltroReservas filtro = new FiltroReservas(dia, elegido, cliente.getText());
        Dialogos.ejecutar(this, () -> controlador.buscarReservas(filtro)).ifPresent(filas -> {
            modelo.setFilas(filas);
            resumen.setText(filas.size() + " reserva(s) encontrada(s).");
            actualizarBotones();
        });
    }

    private Optional<ReservaDetalle> seleccion() {
        return modelo.seleccion(tabla);
    }

    private void actualizarBotones() {
        Optional<EstadoReserva> actual = seleccion().map(d -> d.reserva().estado());
        boolean activa = actual.map(EstadoReserva::esActiva).orElse(false);
        modificar.setEnabled(activa);
        cancelar.setEnabled(activa);
        confirmar.setEnabled(activa);
        confirmar.setText(actual.orElse(null) == EstadoReserva.CONFIRMADA ? "Cambiar mesa" : "Confirmar / asignar mesa");
        completar.setEnabled(actual.orElse(null) == EstadoReserva.CONFIRMADA);
    }

    private Window ventana() {
        return SwingUtilities.getWindowAncestor(this);
    }

    private void modificar() {
        seleccion().filter(d -> DialogoModificarReserva.mostrar(ventana(), controlador, d))
                .ifPresent(d -> despuesDeCambio("Reserva " + d.codigo() + " modificada."));
    }

    private void asignarMesa() {
        seleccion().filter(d -> DialogoAsignarMesa.mostrar(ventana(), controlador, d))
                .ifPresent(d -> despuesDeCambio("Mesa asignada a la reserva " + d.codigo() + "."));
    }

    private void cancelar() {
        seleccion().filter(d -> Dialogos.confirmar(this, "¿Cancelar la reserva " + d.codigo() + " de "
                        + d.nombreCliente() + "?\nLa mesa quedará libre en esa franja."))
                .filter(d -> Dialogos.ejecutar(this, () -> controlador.cancelarReserva(d.reserva().id())).isPresent())
                .ifPresent(d -> despuesDeCambio("Reserva " + d.codigo() + " cancelada."));
    }

    private void completar() {
        seleccion().filter(d -> Dialogos.ejecutar(this, () -> controlador.completarReserva(d.reserva().id()))
                        .isPresent())
                .ifPresent(d -> despuesDeCambio("Reserva " + d.codigo() + " marcada como completada."));
    }

    private void despuesDeCambio(String texto) {
        buscar();
        resumen.setText(texto + " " + resumen.getText());
    }
}
