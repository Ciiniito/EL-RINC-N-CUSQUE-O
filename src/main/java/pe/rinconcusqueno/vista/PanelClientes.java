package pe.rinconcusqueno.vista;

import java.awt.BorderLayout;
import java.util.List;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import pe.rinconcusqueno.controlador.ControladorReserva;
import pe.rinconcusqueno.modelo.Cliente;
import pe.rinconcusqueno.vista.componentes.Dialogos;
import pe.rinconcusqueno.vista.componentes.Formulario;
import pe.rinconcusqueno.vista.componentes.ModeloTabla;
import pe.rinconcusqueno.vista.componentes.Ventanas;

/** CU01 - Registrar cliente: busqueda, alta y edicion de los datos de contacto. */
final class PanelClientes extends JPanel {

    private final transient ControladorReserva controlador;
    private final JTextField texto = new JTextField(20);
    private final ModeloTabla<Cliente> modelo = new ModeloTabla<>(List.of(
            ModeloTabla.columna("Nombres", Cliente::nombres),
            ModeloTabla.columna("Apellidos", Cliente::apellidos),
            ModeloTabla.columna("Teléfono", Cliente::telefono),
            ModeloTabla.columna("Correo", Cliente::correo)));
    private final JTable tabla = modelo.crearTabla("Listado de clientes");

    PanelClientes(ControladorReserva controlador) {
        super(new BorderLayout(0, 8));
        this.controlador = controlador;
        setBorder(Ventanas.margen());

        JPanel filtros = Ventanas.filaBotones();
        filtros.add(Formulario.etiqueta("&Buscar", texto, "Nombre, apellido o teléfono"));
        filtros.add(texto);
        filtros.add(Ventanas.boton("Buscar", 'U', "Buscar clientes", this::buscar));
        texto.addActionListener(e -> buscar());

        JPanel norte = new JPanel(new BorderLayout());
        norte.add(Ventanas.titulo("Clientes (CU01)"), BorderLayout.NORTH);
        norte.add(filtros, BorderLayout.CENTER);
        add(norte, BorderLayout.NORTH);
        add(new JScrollPane(tabla), BorderLayout.CENTER);
        add(Ventanas.filaBotones(
                Ventanas.boton("Nuevo cliente", 'N', "Registrar un cliente nuevo", () -> editar(null)),
                Ventanas.boton("Editar cliente", 'E', "Editar el cliente seleccionado", this::editarSeleccionado)),
                BorderLayout.SOUTH);
        buscar();
    }

    void buscar() {
        Dialogos.ejecutar(this, () -> controlador.buscarClientes(texto.getText())).ifPresent(modelo::setFilas);
    }

    private void editarSeleccionado() {
        modelo.seleccion(tabla).ifPresentOrElse(this::editar,
                () -> Dialogos.advertir(this, "Seleccione un cliente de la lista."));
    }

    private void editar(Cliente cliente) {
        DialogoCliente.mostrar(SwingUtilities.getWindowAncestor(this), controlador, cliente, "")
                .ifPresent(guardado -> buscar());
    }
}
