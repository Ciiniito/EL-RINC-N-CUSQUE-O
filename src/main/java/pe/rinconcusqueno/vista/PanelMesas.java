package pe.rinconcusqueno.vista;

import java.awt.BorderLayout;
import java.util.List;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import pe.rinconcusqueno.controlador.ControladorMesas;
import pe.rinconcusqueno.modelo.EstadoMesa;
import pe.rinconcusqueno.modelo.Mesa;
import pe.rinconcusqueno.vista.componentes.Campos;
import pe.rinconcusqueno.vista.componentes.Dialogos;
import pe.rinconcusqueno.vista.componentes.Formulario;
import pe.rinconcusqueno.vista.componentes.ModeloTabla;
import pe.rinconcusqueno.vista.componentes.Ventanas;

/** CU09 - Gestionar mesas (Administrador): numero, capacidad y estado operativo. */
final class PanelMesas extends JPanel {

    private static final int CAPACIDAD_MAXIMA = 20;
    private static final int NUMERO_MAXIMO = 999;

    private final transient ControladorMesas controlador;
    private final ModeloTabla<Mesa> modelo = new ModeloTabla<>(List.of(
            ModeloTabla.columna("Número", Mesa::numero),
            ModeloTabla.columna("Capacidad", Mesa::capacidad),
            ModeloTabla.columna("Estado", Mesa::estado)));
    private final JTable tabla = modelo.crearTabla("Catálogo de mesas");
    private final JLabel modo = new JLabel();
    private final JSpinner numero = Campos.selectorEntero(1, 1, NUMERO_MAXIMO, 1);
    private final JSpinner capacidad = Campos.selectorEntero(4, 1, CAPACIDAD_MAXIMA, 1);
    private final JComboBox<EstadoMesa> estado = new JComboBox<>(EstadoMesa.values());
    private Integer idEditando;

    PanelMesas(ControladorMesas controlador) {
        super(new BorderLayout(12, 8));
        this.controlador = controlador;
        setBorder(Ventanas.margen());
        add(Ventanas.titulo("Gestionar mesas (CU09)"), BorderLayout.NORTH);
        add(new JScrollPane(tabla), BorderLayout.CENTER);
        add(construirFormulario(), BorderLayout.EAST);
        tabla.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                modelo.seleccion(tabla).ifPresent(this::cargar);
            }
        });
        recargar();
        nueva();
    }

    private JPanel construirFormulario() {
        Formulario formulario = new Formulario();
        formulario.agregarFilaCompleta(modo);
        formulario.agregar("&Número", numero, "Número físico de la mesa, único");
        formulario.agregar("&Capacidad", capacidad, "Personas que caben en la mesa");
        formulario.agregar("&Estado", estado, "Disponible, Mantenimiento o Inactiva");
        formulario.agregarFilaCompleta(Ventanas.filaBotones(
                Ventanas.boton("Guardar", 'G', "Guardar la mesa", this::guardar),
                Ventanas.boton("Nueva mesa", 'N', "Limpiar el formulario para registrar otra mesa", this::nueva)));
        formulario.cerrar();
        return Ventanas.seccion("Datos de la mesa", formulario);
    }

    void recargar() {
        Dialogos.ejecutar(this, controlador::listar).ifPresent(modelo::setFilas);
    }

    private void cargar(Mesa mesa) {
        idEditando = mesa.id();
        modo.setText("Editando mesa " + mesa.numero());
        numero.setValue(mesa.numero());
        capacidad.setValue(mesa.capacidad());
        estado.setSelectedItem(mesa.estado());
    }

    private void nueva() {
        idEditando = null;
        tabla.clearSelection();
        modo.setText("Registrando mesa nueva");
        int siguiente = modelo.getFilas().stream().mapToInt(Mesa::numero).max().orElse(0) + 1;
        numero.setValue(Math.min(siguiente, NUMERO_MAXIMO));
        capacidad.setValue(4);
        estado.setSelectedItem(EstadoMesa.DISPONIBLE);
        numero.requestFocusInWindow();
    }

    private void guardar() {
        Integer id = idEditando;
        int valorNumero = Campos.leerEntero(numero);
        int valorCapacidad = Campos.leerEntero(capacidad);
        EstadoMesa valorEstado = (EstadoMesa) estado.getSelectedItem();
        Dialogos.ejecutar(this, () -> controlador.guardar(id, valorNumero, valorCapacidad, valorEstado))
                .ifPresent(mesa -> {
                    recargar();
                    Dialogos.informar(this, "Mesa " + mesa.numero() + " guardada.");
                    nueva();
                });
    }
}
