package pe.rinconcusqueno.vista;

import java.awt.Window;
import java.util.Optional;
import javax.swing.JDialog;
import javax.swing.JTextField;
import pe.rinconcusqueno.controlador.ControladorReserva;
import pe.rinconcusqueno.modelo.Cliente;
import pe.rinconcusqueno.vista.componentes.Dialogos;
import pe.rinconcusqueno.vista.componentes.Formulario;
import pe.rinconcusqueno.vista.componentes.Ventanas;

/** CU01 - Registrar o actualizar cliente. Escape cancela y Enter guarda. */
final class DialogoCliente extends JDialog {

    private static final int COLUMNAS = 24;

    private final transient ControladorReserva controlador;
    private final Integer idCliente;
    private final JTextField nombres = new JTextField(COLUMNAS);
    private final JTextField apellidos = new JTextField(COLUMNAS);
    private final JTextField telefono = new JTextField(COLUMNAS);
    private final JTextField correo = new JTextField(COLUMNAS);
    private transient Cliente guardado;

    private DialogoCliente(Window padre, ControladorReserva controlador, Cliente existente, String telefonoInicial) {
        super(padre, existente == null ? "Registrar cliente" : "Editar cliente", ModalityType.APPLICATION_MODAL);
        this.controlador = controlador;
        this.idCliente = existente == null ? null : existente.id();
        if (existente != null) {
            nombres.setText(existente.nombres());
            apellidos.setText(existente.apellidos());
            telefono.setText(existente.telefono());
            correo.setText(existente.correo());
        } else {
            telefono.setText(telefonoInicial);
        }
        Formulario formulario = new Formulario();
        formulario.agregar("&Nombres", nombres, "Obligatorio, máximo 80 caracteres");
        formulario.agregar("&Apellidos", apellidos, "Obligatorio, máximo 80 caracteres");
        formulario.agregar("&Teléfono", telefono, "Obligatorio, de 6 a 20 dígitos");
        formulario.agregar("C&orreo", correo, "Opcional");
        Ventanas.armarDialogo(this, formulario,
                Ventanas.boton("Guardar", 'G', "Guardar los datos del cliente", this::guardar));
    }

    /** Abre el dialogo y devuelve el cliente guardado, o vacio si se cancelo. */
    static Optional<Cliente> mostrar(Window padre, ControladorReserva controlador, Cliente existente,
                                     String telefonoInicial) {
        DialogoCliente dialogo = new DialogoCliente(padre, controlador, existente, telefonoInicial);
        dialogo.setVisible(true);
        return Optional.ofNullable(dialogo.guardado);
    }

    private void guardar() {
        Cliente datos = new Cliente(idCliente, nombres.getText(), apellidos.getText(), telefono.getText(),
                correo.getText());
        Dialogos.ejecutar(this, () -> controlador.guardarCliente(datos)).ifPresent(cliente -> {
            guardado = cliente;
            dispose();
        });
    }
}
