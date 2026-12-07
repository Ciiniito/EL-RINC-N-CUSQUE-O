package pe.rinconcusqueno.vista;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.stream.Collectors;
import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import pe.rinconcusqueno.comun.SinDisponibilidadException;
import pe.rinconcusqueno.config.ParametrosNegocio;
import pe.rinconcusqueno.controlador.ControladorReserva;
import pe.rinconcusqueno.modelo.Cliente;
import pe.rinconcusqueno.modelo.Reserva;
import pe.rinconcusqueno.modelo.ReservaDetalle;
import pe.rinconcusqueno.modelo.SolicitudReserva;
import pe.rinconcusqueno.servicio.DisponibilidadMesa;
import pe.rinconcusqueno.servicio.ResultadoDisponibilidad;
import pe.rinconcusqueno.vista.componentes.Campos;
import pe.rinconcusqueno.vista.componentes.Dialogos;
import pe.rinconcusqueno.vista.componentes.Formulario;
import pe.rinconcusqueno.vista.componentes.TarjetaMesa;
import pe.rinconcusqueno.vista.componentes.Tema;
import pe.rinconcusqueno.vista.componentes.Ventanas;

/**
 * CU02 Registrar reserva + CU03 Consultar disponibilidad + CU07 Asignar mesa.
 * Izquierda: datos de la reserva. Derecha: monitor de mesas para la franja de 120 minutos.
 */
final class PanelRegistroReserva extends JPanel {

    private static final String SIN_CLIENTE = "Ningún cliente seleccionado";
    private static final LocalTime HORA_SUGERIDA = LocalTime.of(19, 0);
    private static final int COLUMNAS_MONITOR = 3;

    private final transient ControladorReserva controlador;
    private final transient ParametrosNegocio parametros;

    private final JTextField telefono = new JTextField(14);
    private final JLabel clienteSeleccionado = new JLabel(SIN_CLIENTE);
    private final JSpinner fecha = Campos.selectorFecha(LocalDate.now());
    private final JComboBox<LocalTime> hora;
    private final JSpinner duracion;
    private final JSpinner personas;
    private final JTextField observacion = new JTextField(20);

    private final JLabel tituloMonitor = new JLabel("Ingrese los datos y presione \"Validar disponibilidad\".");
    private final JPanel grillaMesas = new JPanel(new GridLayout(0, COLUMNAS_MONITOR, 8, 8));
    private final JTextArea mensaje = new JTextArea(4, 30);
    private final JPanel sugerencias = Ventanas.filaBotones();
    private final JButton botonConfirmar;
    private final JButton botonPendiente;
    private ButtonGroup grupoMesas = new ButtonGroup();
    private JScrollPane visorMesas;

    private transient Cliente cliente;
    private transient ResultadoDisponibilidad resultado;

    PanelRegistroReserva(ControladorReserva controlador) {
        super(new BorderLayout(12, 0));
        this.controlador = controlador;
        this.parametros = controlador.parametros();
        this.hora = Campos.selectorHora(parametros);
        this.duracion = Campos.selectorEntero(parametros.duracionEstandarMinutos(), parametros.duracionMinimaMinutos(),
                parametros.duracionMaximaMinutos(), parametros.intervaloMinutos());
        this.personas = Campos.selectorEntero(2, 1, parametros.maximoPersonas(), 1);
        this.botonConfirmar = Ventanas.boton("Confirmar reserva", 'C',
                "Registra la reserva confirmada en la mesa seleccionada", this::confirmarReserva);
        this.botonPendiente = Ventanas.boton("Guardar como pendiente", 'G',
                "Registra la reserva sin mesa; se confirmará después", this::guardarPendiente);
        hora.setSelectedItem(HORA_SUGERIDA);
        setBorder(Ventanas.margen());
        JScrollPane formulario = new JScrollPane(construirFormulario(),
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, JScrollPane.HORIZONTAL_SCROLLBAR_NEVER) {
            /** Reserva espacio para la barra vertical y asi nunca recorta el formulario a lo ancho. */
            @Override
            public java.awt.Dimension getPreferredSize() {
                java.awt.Dimension base = super.getPreferredSize();
                return new java.awt.Dimension(base.width + getVerticalScrollBar().getPreferredSize().width,
                        base.height);
            }
        };
        formulario.setBorder(BorderFactory.createEmptyBorder());
        formulario.getVerticalScrollBar().setUnitIncrement(16);
        add(Ventanas.seccion("1. Registro y validación de reserva (CU02 / CU03)", formulario), BorderLayout.WEST);
        add(construirMonitor(), BorderLayout.CENTER);
        escucharCambios();
        limpiarMonitor(null);
    }

    private Formulario construirFormulario() {
        Formulario formulario = new Formulario();
        formulario.agregar("&Teléfono del cliente", telefono, "Escriba el teléfono y presione Enter para buscar");
        telefono.addActionListener(e -> buscarCliente());
        formulario.agregarFilaCompleta(Ventanas.filaBotones(
                Ventanas.boton("Buscar cliente", 'B', "Busca el cliente por teléfono", this::buscarCliente),
                Ventanas.boton("Nuevo cliente", 'N', "Registra un cliente nuevo (CU01)", this::nuevoCliente)));
        clienteSeleccionado.setFont(Tema.fuenteNegrita());
        clienteSeleccionado.getAccessibleContext().setAccessibleName("Cliente seleccionado");
        formulario.agregarFilaCompleta(clienteSeleccionado);
        formulario.agregar("&Fecha", fecha, "Use las flechas arriba y abajo para cambiar el día");
        formulario.agregar("&Hora de inicio", hora, "Horario de atención " + parametros.horaApertura() + " a "
                + parametros.horaCierre());
        formulario.agregar("&Duración (min)", duracion, "Duración estándar: "
                + parametros.duracionEstandarMinutos() + " minutos");
        formulario.agregar("Cantidad de &personas", personas, null);
        formulario.agregar("&Observación", observacion, "Opcional, máximo 250 caracteres");
        formulario.agregarFilaCompleta(Ventanas.filaBotones(
                Ventanas.boton("Validar disponibilidad", 'V', "Consulta qué mesas están libres en la franja",
                        this::validarDisponibilidad)));
        formulario.agregarFilaCompleta(Ventanas.filaBotones(botonConfirmar, botonPendiente));
        formulario.agregarFilaCompleta(Ventanas.filaBotones(
                Ventanas.boton("Limpiar", 'L', "Limpia el formulario para una nueva reserva", this::limpiarFormulario)));
        formulario.cerrar();
        return formulario;
    }

    private JPanel construirMonitor() {
        JPanel monitor = new JPanel(new BorderLayout(0, 8));
        tituloMonitor.setFont(Tema.fuenteNegrita());
        monitor.add(tituloMonitor, BorderLayout.NORTH);

        grillaMesas.setOpaque(false);
        JPanel contenedorGrilla = new JPanel(new BorderLayout());
        contenedorGrilla.add(grillaMesas, BorderLayout.NORTH);
        JScrollPane desplazamiento = new JScrollPane(contenedorGrilla,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        desplazamiento.setBorder(BorderFactory.createEmptyBorder());
        desplazamiento.getVerticalScrollBar().setUnitIncrement(16);
        desplazamiento.getViewport().addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override
            public void componentResized(java.awt.event.ComponentEvent e) {
                ajustarColumnas(desplazamiento.getViewport().getWidth());
            }
        });
        this.visorMesas = desplazamiento;
        monitor.add(desplazamiento, BorderLayout.CENTER);

        mensaje.setEditable(false);
        mensaje.setLineWrap(true);
        mensaje.setWrapStyleWord(true);
        mensaje.getAccessibleContext().setAccessibleName("Resultado de la validación");
        JPanel inferior = new JPanel(new BorderLayout(0, 4));
        inferior.add(leyenda(), BorderLayout.NORTH);
        inferior.add(new JScrollPane(mensaje), BorderLayout.CENTER);
        inferior.add(sugerencias, BorderLayout.SOUTH);
        monitor.add(inferior, BorderLayout.SOUTH);
        return Ventanas.seccion("2. Monitor de disponibilidad por franja (RF12)", monitor);
    }

    private static JPanel leyenda() {
        JPanel leyenda = new JPanel(new GridLayout(0, 2, 6, 4));
        leyenda.setOpaque(false);
        for (JLabel elemento : List.of(
                muestra("Libre", Tema.LIBRE_FONDO, Tema.LIBRE_BORDE),
                muestra("Ocupada (cruce)", Tema.OCUPADA_FONDO, Tema.OCUPADA_BORDE),
                muestra("Mantenimiento", Tema.BLOQUEADA_FONDO, Tema.BLOQUEADA_BORDE),
                muestra("Capacidad insuficiente", Tema.NEUTRA_FONDO, Tema.NEUTRA_BORDE),
                muestra("Seleccionada", Tema.SELECCION_FONDO, Tema.SELECCION_BORDE))) {
            leyenda.add(elemento);
        }
        return leyenda;
    }

    private static JLabel muestra(String texto, Color fondo, Color borde) {
        JLabel etiqueta = new JLabel(texto);
        etiqueta.setOpaque(true);
        etiqueta.setBackground(fondo);
        etiqueta.setForeground(Tema.TEXTO);
        etiqueta.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(borde, 2),
                BorderFactory.createEmptyBorder(2, 6, 2, 6)));
        return etiqueta;
    }

    /** Si cambian fecha, hora, duracion o personas, la validacion anterior deja de servir. */
    private void escucharCambios() {
        String aviso = "Los datos cambiaron. Presione \"Validar disponibilidad\" otra vez.";
        fecha.addChangeListener(e -> limpiarMonitor(aviso));
        duracion.addChangeListener(e -> limpiarMonitor(aviso));
        personas.addChangeListener(e -> limpiarMonitor(aviso));
        hora.addActionListener(e -> limpiarMonitor(aviso));
    }

    // ------------------------------------------------------------------ cliente (CU01)

    private void buscarCliente() {
        String texto = telefono.getText().trim();
        if (texto.isEmpty()) {
            Dialogos.advertir(this, "Escriba el teléfono del cliente.");
            telefono.requestFocusInWindow();
            return;
        }
        Dialogos.ejecutar(this, () -> controlador.buscarClientePorTelefono(texto)).ifPresent(encontrado ->
                encontrado.ifPresentOrElse(this::seleccionarCliente, () -> {
                    if (Dialogos.confirmar(this, "No existe un cliente con el teléfono " + texto
                            + ".\n¿Desea registrarlo ahora?")) {
                        nuevoCliente();
                    }
                }));
    }

    private void nuevoCliente() {
        DialogoCliente.mostrar(SwingUtilities.getWindowAncestor(this), controlador, null, telefono.getText().trim())
                .ifPresent(this::seleccionarCliente);
    }

    private void seleccionarCliente(Cliente seleccionado) {
        cliente = seleccionado;
        telefono.setText(seleccionado.telefono());
        clienteSeleccionado.setText("Cliente: " + seleccionado.nombreCompleto());
    }

    // ------------------------------------------------------------------ disponibilidad (CU03)

    private void validarDisponibilidad() {
        LocalDate dia = Campos.leerFecha(fecha);
        LocalTime inicio = (LocalTime) hora.getSelectedItem();
        int minutos = Campos.leerEntero(duracion);
        int cantidad = Campos.leerEntero(personas);
        Dialogos.ejecutar(this, () -> controlador.consultarDisponibilidad(dia, inicio, minutos, cantidad))
                .ifPresent(this::mostrarResultado);
    }

    private void mostrarResultado(ResultadoDisponibilidad nuevo) {
        resultado = nuevo;
        grillaMesas.removeAll();
        grupoMesas = new ButtonGroup();
        for (DisponibilidadMesa disponibilidad : nuevo.mesas()) {
            grillaMesas.add(crearTarjeta(disponibilidad));
        }
        tituloMonitor.setText(String.format("Franja [%s - %s] · %d personas · %s", nuevo.franja().inicio(),
                nuevo.franja().fin(), nuevo.cantidadPersonas(), Campos.formatear(nuevo.fecha())));
        sugerencias.removeAll();
        if (nuevo.hayDisponibilidad()) {
            String libres = nuevo.mesasLibres().stream().map(m -> String.format("%02d", m.numero()))
                    .collect(Collectors.joining(", "));
            escribirMensaje("Validación exitosa. Mesas libres: " + libres
                    + ". Elija una mesa (Tab y Espacio) y presione \"Confirmar reserva\".", Tema.EXITO);
        } else {
            mostrarSinDisponibilidad("No hay mesas libres para " + nuevo.cantidadPersonas()
                            + " personas en la franja " + nuevo.franja() + ".",
                    controlador.sugerirHorarios(nuevo.fecha(), nuevo.franja().inicio(),
                            Campos.leerEntero(duracion), nuevo.cantidadPersonas()));
        }
        actualizarBotones();
        ajustarColumnas(visorMesas.getViewport().getWidth());
        grillaMesas.repaint();
        mensaje.requestFocusInWindow();
    }

    /** Tantas columnas de tarjetas como quepan a lo ancho (crece o baja con el tamano de letra). */
    private void ajustarColumnas(int anchoDisponible) {
        int anchoTarjeta = java.util.Arrays.stream(grillaMesas.getComponents())
                .mapToInt(c -> c.getPreferredSize().width).max().orElse(1) + 8;
        int columnas = Math.max(1, Math.min(COLUMNAS_MONITOR, anchoDisponible / anchoTarjeta));
        ((GridLayout) grillaMesas.getLayout()).setColumns(columnas);
        grillaMesas.revalidate();
    }

    private TarjetaMesa crearTarjeta(DisponibilidadMesa disponibilidad) {
        TarjetaMesa tarjeta = new TarjetaMesa(disponibilidad);
        if (tarjeta.esSeleccionable()) {
            grupoMesas.add(tarjeta);
            tarjeta.addItemListener(e -> actualizarBotones());
        } else {
            tarjeta.addActionListener(e -> {
                tarjeta.setSelected(false);
                escribirMensaje("La mesa " + disponibilidad.mesa().numero() + " no se puede elegir: "
                        + disponibilidad.situacion().descripcion()
                        + (disponibilidad.conflicto() == null ? "" : " (" + disponibilidad.conflicto() + ")") + ".",
                        Tema.ALERTA);
            });
        }
        return tarjeta;
    }

    /** Flujo alternativo A2: avisa la falta de cupo y ofrece horarios libres con un clic. */
    private void mostrarSinDisponibilidad(String texto, List<LocalTime> horarios) {
        sugerencias.removeAll();
        if (horarios.isEmpty()) {
            escribirMensaje(texto + " No hay otros horarios libres ese día.", Tema.ALERTA);
        } else {
            escribirMensaje(texto + " Horarios sugeridos: " + horarios.stream().map(LocalTime::toString)
                    .collect(Collectors.joining(", ")) + ".", Tema.ALERTA);
            sugerencias.add(new JLabel("Usar horario:"));
            for (LocalTime sugerida : horarios) {
                sugerencias.add(Ventanas.boton(sugerida.toString(), '\0', "Cambiar la hora de inicio a " + sugerida,
                        () -> usarHorario(sugerida)));
            }
        }
        sugerencias.revalidate();
        sugerencias.repaint();
    }

    private void usarHorario(LocalTime sugerida) {
        hora.setSelectedItem(sugerida);
        validarDisponibilidad();
    }

    // ------------------------------------------------------------------ registro (CU02 / CU07)

    private void confirmarReserva() {
        mesaSeleccionada().ifPresentOrElse(
                mesa -> registrar(mesa.mesa().id()),
                () -> Dialogos.advertir(this, "Primero valide la disponibilidad y elija una mesa libre."));
    }

    private void guardarPendiente() {
        if (Dialogos.confirmar(this, "La reserva quedará 'Pendiente' sin mesa asignada. ¿Continuar?")) {
            registrar(null);
        }
    }

    private void registrar(Integer idMesa) {
        if (cliente == null) {
            Dialogos.advertir(this, "Busque o registre primero al cliente.");
            telefono.requestFocusInWindow();
            return;
        }
        SolicitudReserva solicitud = new SolicitudReserva(cliente.id(), Campos.leerFecha(fecha),
                (LocalTime) hora.getSelectedItem(), Campos.leerEntero(duracion), Campos.leerEntero(personas),
                observacion.getText());
        Dialogos.ejecutar(this, () -> {
            try {
                return controlador.registrarReserva(solicitud, idMesa);
            } catch (SinDisponibilidadException e) {
                mostrarSinDisponibilidad(e.getMessage(), e.getHorariosSugeridos());
                return null;
            }
        }).ifPresent(this::reservaRegistrada);
    }

    private void reservaRegistrada(Reserva reserva) {
        String codigo = ReservaDetalle.codigoDe(reserva);
        Dialogos.informar(this, "Reserva registrada con código " + codigo + ".\nEstado: " + reserva.estado()
                + "\nFranja: " + reserva.franja());
        observacion.setText("");
        validarDisponibilidad();
        escribirMensaje("Reserva " + codigo + " registrada (" + reserva.estado() + ").", Tema.EXITO);
    }

    private java.util.Optional<DisponibilidadMesa> mesaSeleccionada() {
        for (java.awt.Component componente : grillaMesas.getComponents()) {
            if (componente instanceof TarjetaMesa tarjeta && tarjeta.isSelected() && tarjeta.esSeleccionable()) {
                return java.util.Optional.of(tarjeta.getDisponibilidad());
            }
        }
        return java.util.Optional.empty();
    }

    private void actualizarBotones() {
        botonConfirmar.setEnabled(resultado != null && mesaSeleccionada().isPresent());
        botonPendiente.setEnabled(resultado != null && resultado.hayDisponibilidad());
    }

    private void limpiarMonitor(String aviso) {
        resultado = null;
        grillaMesas.removeAll();
        grupoMesas = new ButtonGroup();
        sugerencias.removeAll();
        tituloMonitor.setText("Ingrese los datos y presione \"Validar disponibilidad\".");
        escribirMensaje(aviso == null ? "" : aviso, Tema.TEXTO_SECUNDARIO);
        actualizarBotones();
        revalidate();
        repaint();
    }

    private void limpiarFormulario() {
        cliente = null;
        telefono.setText("");
        clienteSeleccionado.setText(SIN_CLIENTE);
        observacion.setText("");
        personas.setValue(2);
        duracion.setValue(parametros.duracionEstandarMinutos());
        hora.setSelectedItem(HORA_SUGERIDA);
        limpiarMonitor(null);
        telefono.requestFocusInWindow();
    }

    private void escribirMensaje(String texto, Color color) {
        mensaje.setForeground(color);
        mensaje.setText(texto);
        mensaje.setCaretPosition(0);
    }
}
