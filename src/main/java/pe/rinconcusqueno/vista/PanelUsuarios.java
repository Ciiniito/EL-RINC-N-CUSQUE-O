package pe.rinconcusqueno.vista;

import java.awt.BorderLayout;
import java.util.Arrays;
import java.util.List;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import pe.rinconcusqueno.controlador.ControladorUsuarios;
import pe.rinconcusqueno.modelo.Rol;
import pe.rinconcusqueno.modelo.Usuario;
import pe.rinconcusqueno.vista.componentes.Dialogos;
import pe.rinconcusqueno.vista.componentes.Formulario;
import pe.rinconcusqueno.vista.componentes.ModeloTabla;
import pe.rinconcusqueno.vista.componentes.Ventanas;

/** CU10 - Gestionar usuarios (Administrador): cuentas, roles, estado activo y contrasena. */
final class PanelUsuarios extends JPanel {

    private final transient ControladorUsuarios controlador;
    private final ModeloTabla<Usuario> modelo = new ModeloTabla<>(List.of(
            ModeloTabla.columna("Usuario", Usuario::nombreUsuario),
            ModeloTabla.columna("Rol", Usuario::rol),
            ModeloTabla.columna("Estado", u -> u.activo() ? "Activo" : "Inactivo")));
    private final JTable tabla = modelo.crearTabla("Usuarios del sistema");
    private final JLabel modo = new JLabel();
    private final JTextField nombre = new JTextField(16);
    private final JPasswordField contrasena = new JPasswordField(16);
    private final JComboBox<Rol> rol = new JComboBox<>(Rol.values());
    private final JCheckBox activo = new JCheckBox("Cuenta activa", true);
    private Integer idEditando;

    PanelUsuarios(ControladorUsuarios controlador) {
        super(new BorderLayout(12, 8));
        this.controlador = controlador;
        setBorder(Ventanas.margen());
        add(Ventanas.titulo("Gestionar usuarios (CU10)"), BorderLayout.NORTH);
        add(new JScrollPane(tabla), BorderLayout.CENTER);
        add(construirFormulario(), BorderLayout.EAST);
        tabla.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                modelo.seleccion(tabla).ifPresent(this::cargar);
            }
        });
        recargar();
        nuevo();
    }

    private JPanel construirFormulario() {
        Formulario formulario = new Formulario();
        formulario.agregarFilaCompleta(modo);
        formulario.agregar("&Usuario", nombre, "De 4 a 50 caracteres: letras, números, punto o guion");
        formulario.agregar("&Contraseña", contrasena,
                "Mínimo 8 caracteres con letras y números. Al editar, déjela vacía para no cambiarla");
        formulario.agregar("&Rol", rol, null);
        activo.setMnemonic('A');
        formulario.agregarFilaCompleta(activo);
        formulario.agregarFilaCompleta(Ventanas.filaBotones(
                Ventanas.boton("Guardar", 'G', "Guardar la cuenta", this::guardar),
                Ventanas.boton("Nuevo usuario", 'N', "Limpiar el formulario para crear otra cuenta", this::nuevo)));
        formulario.cerrar();
        return Ventanas.seccion("Datos de la cuenta", formulario);
    }

    void recargar() {
        Dialogos.ejecutar(this, controlador::listar).ifPresent(modelo::setFilas);
    }

    private void cargar(Usuario usuario) {
        idEditando = usuario.id();
        modo.setText("Editando a " + usuario.nombreUsuario());
        nombre.setText(usuario.nombreUsuario());
        nombre.setEditable(false);
        contrasena.setText("");
        rol.setSelectedItem(usuario.rol());
        activo.setSelected(usuario.activo());
    }

    private void nuevo() {
        idEditando = null;
        tabla.clearSelection();
        modo.setText("Creando cuenta nueva");
        nombre.setText("");
        nombre.setEditable(true);
        contrasena.setText("");
        rol.setSelectedItem(Rol.RECEPCIONISTA);
        activo.setSelected(true);
        nombre.requestFocusInWindow();
    }

    private void guardar() {
        char[] clave = contrasena.getPassword();
        try {
            Rol elegido = (Rol) rol.getSelectedItem();
            boolean esActivo = activo.isSelected();
            Integer id = idEditando;
            Dialogos.ejecutar(this, () -> id == null
                    ? controlador.registrar(nombre.getText(), clave, elegido, esActivo)
                    : controlador.actualizar(id, elegido, esActivo, clave))
                    .ifPresent(usuario -> {
                        recargar();
                        Dialogos.informar(this, "Cuenta \"" + usuario.nombreUsuario() + "\" guardada.");
                        nuevo();
                    });
        } finally {
            // No dejar la contrasena en memoria mas tiempo del necesario
            Arrays.fill(clave, '\0');
        }
    }
}
