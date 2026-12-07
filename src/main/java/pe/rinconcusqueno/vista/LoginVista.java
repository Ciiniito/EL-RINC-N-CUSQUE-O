package pe.rinconcusqueno.vista;

import java.awt.BorderLayout;
import java.util.Arrays;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.WindowConstants;
import pe.rinconcusqueno.controlador.ControladorSesion;
import pe.rinconcusqueno.servicio.Sesion;
import pe.rinconcusqueno.vista.componentes.Dialogos;
import pe.rinconcusqueno.vista.componentes.Formulario;
import pe.rinconcusqueno.vista.componentes.Tema;
import pe.rinconcusqueno.vista.componentes.Ventanas;

/** Inicio de sesion del personal (Recepcionista o Administrador). */
public final class LoginVista extends JFrame {

    private final transient ControladorSesion controlador;
    private final transient Consumer<Sesion> alIngresar;
    private final JTextField usuario = new JTextField(18);
    private final JPasswordField contrasena = new JPasswordField(18);

    public LoginVista(ControladorSesion controlador, Consumer<Sesion> alIngresar) {
        super("Sistema de Reservas - El Rincón Cusqueño");
        this.controlador = controlador;
        this.alIngresar = alIngresar;
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);

        JLabel titulo = new JLabel("El Rincón Cusqueño", SwingConstants.CENTER);
        titulo.setFont(Tema.fuenteTitulo());
        titulo.setForeground(Tema.SOBRE_PRIMARIO);
        JLabel subtitulo = new JLabel("Sistema de Reservas · Inicio de sesión", SwingConstants.CENTER);
        subtitulo.setForeground(Tema.SOBRE_PRIMARIO);
        JPanel cabecera = new JPanel(new BorderLayout(0, 4));
        cabecera.setBackground(Tema.PRIMARIO);
        cabecera.setBorder(BorderFactory.createEmptyBorder(18, 24, 18, 24));
        cabecera.add(titulo, BorderLayout.CENTER);
        cabecera.add(subtitulo, BorderLayout.SOUTH);

        Formulario formulario = new Formulario();
        formulario.agregar("&Usuario", usuario, "Nombre de usuario asignado por el administrador");
        formulario.agregar("&Contraseña", contrasena, null);
        JButton ingresar = Ventanas.boton("Ingresar", 'I', "Iniciar sesión", this::ingresar);
        formulario.agregarFilaCompleta(Ventanas.filaBotones(ingresar));

        JPanel contenido = new JPanel(new BorderLayout());
        contenido.add(cabecera, BorderLayout.NORTH);
        contenido.add(formulario, BorderLayout.CENTER);
        setContentPane(contenido);
        getRootPane().setDefaultButton(ingresar);
        pack();
        setResizable(false);
        setLocationRelativeTo(null);
    }

    private void ingresar() {
        char[] clave = contrasena.getPassword();
        try {
            Dialogos.ejecutar(this, () -> controlador.iniciarSesion(usuario.getText(), clave)).ifPresentOrElse(
                    sesion -> {
                        dispose();
                        alIngresar.accept(sesion);
                    },
                    () -> {
                        contrasena.setText("");
                        contrasena.requestFocusInWindow();
                    });
        } finally {
            Arrays.fill(clave, '\0');
        }
    }
}
