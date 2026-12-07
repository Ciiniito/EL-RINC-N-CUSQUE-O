package pe.rinconcusqueno.vista;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.KeyStroke;
import javax.swing.WindowConstants;
import pe.rinconcusqueno.controlador.ControladorMesas;
import pe.rinconcusqueno.controlador.ControladorReportes;
import pe.rinconcusqueno.controlador.ControladorReserva;
import pe.rinconcusqueno.controlador.ControladorUsuarios;
import pe.rinconcusqueno.modelo.Rol;
import pe.rinconcusqueno.servicio.Sesion;
import pe.rinconcusqueno.vista.componentes.Dialogos;
import pe.rinconcusqueno.vista.componentes.Tema;

/**
 * Ventana principal. Muestra solo los modulos permitidos para el rol de la sesion (RNF01):
 * el recepcionista opera reservas y clientes; el administrador gestiona mesas, usuarios y reportes.
 */
public final class VentanaPrincipal extends JFrame {

    /** Controladores MVC que la ventana necesita, ya ligados a la sesion actual. */
    public record Controladores(ControladorReserva reservas, ControladorMesas mesas, ControladorUsuarios usuarios,
                                ControladorReportes reportes) {
    }

    private static final Dimension TAMANO_INICIAL = new Dimension(1280, 800);

    private final JTabbedPane pestanas = new JTabbedPane();
    private final transient Runnable alCerrarSesion;

    public VentanaPrincipal(Sesion sesion, Controladores controladores, Runnable alCerrarSesion) {
        super("Sistema de Reservas - El Rincón Cusqueño [" + sesion.rol() + "]");
        this.alCerrarSesion = alCerrarSesion;
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setJMenuBar(construirMenu());

        JPanel contenido = new JPanel(new BorderLayout());
        contenido.add(cabecera(sesion), BorderLayout.NORTH);
        contenido.add(pestanas, BorderLayout.CENTER);
        setContentPane(contenido);

        if (sesion.tieneRol(Rol.RECEPCIONISTA)) {
            agregar("Registrar reserva", KeyEvent.VK_R, new PanelRegistroReserva(controladores.reservas()));
            agregar("Consultar reservas", KeyEvent.VK_S, new PanelConsultaReservas(controladores.reservas()));
            agregar("Clientes", KeyEvent.VK_T, new PanelClientes(controladores.reservas()));
        }
        if (sesion.tieneRol(Rol.ADMINISTRADOR)) {
            agregar("Consultar reservas", KeyEvent.VK_S, new PanelConsultaReservas(controladores.reservas()));
            agregar("Mesas", KeyEvent.VK_M, new PanelMesas(controladores.mesas()));
            agregar("Usuarios", KeyEvent.VK_U, new PanelUsuarios(controladores.usuarios()));
            agregar("Reportes", KeyEvent.VK_E, new PanelReportes(controladores.reportes()));
        }
        pestanas.addChangeListener(e -> refrescarPestanaActual());

        setPreferredSize(TAMANO_INICIAL);
        pack();
        setLocationRelativeTo(null);
    }

    private JPanel cabecera(Sesion sesion) {
        JLabel titulo = new JLabel("Sistema de Reservas — Restaurante \"El Rincón Cusqueño\"");
        titulo.setFont(Tema.fuenteTitulo());
        titulo.setForeground(Tema.SOBRE_PRIMARIO);
        JLabel usuario = new JLabel("Usuario: " + sesion.usuario().nombreUsuario() + "  ·  Rol: " + sesion.rol());
        usuario.setForeground(Tema.SOBRE_PRIMARIO);
        JPanel cabecera = new JPanel(new BorderLayout());
        cabecera.setBackground(Tema.PRIMARIO);
        cabecera.setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));
        cabecera.add(titulo, BorderLayout.WEST);
        cabecera.add(usuario, BorderLayout.EAST);
        return cabecera;
    }

    private void agregar(String titulo, int atajo, JComponent panel) {
        pestanas.addTab(titulo, panel);
        pestanas.setMnemonicAt(pestanas.getTabCount() - 1, atajo);
    }

    /** Al volver a una pestana se recargan sus datos para ver los cambios hechos en otras. */
    private void refrescarPestanaActual() {
        Object panel = pestanas.getSelectedComponent();
        if (panel instanceof PanelConsultaReservas consulta) {
            consulta.buscar();
        } else if (panel instanceof PanelClientes clientes) {
            clientes.buscar();
        } else if (panel instanceof PanelMesas mesas) {
            mesas.recargar();
        } else if (panel instanceof PanelUsuarios usuarios) {
            usuarios.recargar();
        }
    }

    private JMenuBar construirMenu() {
        JMenu sesion = new JMenu("Sesión");
        sesion.setMnemonic(KeyEvent.VK_N);
        sesion.add(item("Cerrar sesión", KeyStroke.getKeyStroke(KeyEvent.VK_Q, InputEvent.CTRL_DOWN_MASK),
                this::cerrarSesion));
        sesion.add(item("Salir", null, this::salir));

        JMenu accesibilidad = new JMenu("Accesibilidad");
        accesibilidad.setMnemonic(KeyEvent.VK_A);
        accesibilidad.add(item("Aumentar tamaño de letra",
                KeyStroke.getKeyStroke(KeyEvent.VK_PLUS, InputEvent.CTRL_DOWN_MASK), () -> Tema.cambiarTamano(2, this)));
        accesibilidad.add(item("Reducir tamaño de letra",
                KeyStroke.getKeyStroke(KeyEvent.VK_MINUS, InputEvent.CTRL_DOWN_MASK), () -> Tema.cambiarTamano(-2, this)));
        accesibilidad.add(item("Tamaño de letra normal",
                KeyStroke.getKeyStroke(KeyEvent.VK_0, InputEvent.CTRL_DOWN_MASK), () -> Tema.restablecerTamano(this)));
        accesibilidad.addSeparator();
        accesibilidad.add(item("Atajos de teclado", KeyStroke.getKeyStroke("F1"), this::mostrarAyuda));

        JMenuBar barra = new JMenuBar();
        barra.add(sesion);
        barra.add(accesibilidad);
        // Ctrl + "+" del teclado numerico y Ctrl + "=" (misma tecla que "+" en muchos teclados)
        registrarAtajo(KeyStroke.getKeyStroke(KeyEvent.VK_ADD, InputEvent.CTRL_DOWN_MASK), () -> Tema.cambiarTamano(2, this));
        registrarAtajo(KeyStroke.getKeyStroke(KeyEvent.VK_EQUALS, InputEvent.CTRL_DOWN_MASK), () -> Tema.cambiarTamano(2, this));
        registrarAtajo(KeyStroke.getKeyStroke(KeyEvent.VK_SUBTRACT, InputEvent.CTRL_DOWN_MASK), () -> Tema.cambiarTamano(-2, this));
        return barra;
    }

    private static JMenuItem item(String texto, KeyStroke atajo, Runnable accion) {
        JMenuItem item = new JMenuItem(texto);
        if (atajo != null) {
            item.setAccelerator(atajo);
        }
        item.addActionListener(e -> accion.run());
        return item;
    }

    private void registrarAtajo(KeyStroke atajo, Runnable accion) {
        getRootPane().registerKeyboardAction(e -> accion.run(), atajo, JComponent.WHEN_IN_FOCUSED_WINDOW);
    }

    private void mostrarAyuda() {
        Dialogos.informar(this, """
                Atajos de teclado:
                  Alt + letra subrayada: ir a un campo o pulsar un botón
                  Alt + R / S / T / M / U / E: cambiar de pestaña
                  Tab / Shift+Tab: moverse entre campos y mesas
                  Espacio: elegir una mesa en el monitor
                  Enter: botón principal de cada ventana · Escape: cerrar diálogo
                  Ctrl + / Ctrl -: aumentar o reducir la letra · Ctrl 0: tamaño normal
                  Ctrl Q: cerrar sesión""");
    }

    private void cerrarSesion() {
        if (Dialogos.confirmar(this, "¿Cerrar la sesión actual?")) {
            dispose();
            alCerrarSesion.run();
        }
    }

    private void salir() {
        if (Dialogos.confirmar(this, "¿Salir del sistema?")) {
            dispose();
            System.exit(0);
        }
    }
}
