package pe.rinconcusqueno.vista;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.filechooser.FileNameExtensionFilter;
import pe.rinconcusqueno.controlador.ControladorReportes;
import pe.rinconcusqueno.modelo.EstadoReserva;
import pe.rinconcusqueno.servicio.OcupacionMesa;
import pe.rinconcusqueno.servicio.Reporte;
import pe.rinconcusqueno.vista.componentes.Campos;
import pe.rinconcusqueno.vista.componentes.Dialogos;
import pe.rinconcusqueno.vista.componentes.Formulario;
import pe.rinconcusqueno.vista.componentes.ModeloTabla;
import pe.rinconcusqueno.vista.componentes.Tema;
import pe.rinconcusqueno.vista.componentes.Ventanas;

/** CU11 - Generar reportes: reservas por estado y ocupacion de mesas por rango de fechas. */
final class PanelReportes extends JPanel {

    private static final Logger LOG = Logger.getLogger(PanelReportes.class.getName());
    private static final int DIAS_POR_DEFECTO = 30;

    private final transient ControladorReportes controlador;
    private final JSpinner desde = Campos.selectorFecha(LocalDate.now().minusDays(DIAS_POR_DEFECTO));
    private final JSpinner hasta = Campos.selectorFecha(LocalDate.now());
    private final JLabel resumen = new JLabel(" ");
    private final ModeloTabla<Map.Entry<EstadoReserva, Integer>> modeloEstados = new ModeloTabla<>(List.of(
            ModeloTabla.columna("Estado", Map.Entry::getKey),
            ModeloTabla.columna("Cantidad", Map.Entry::getValue)));
    private final ModeloTabla<OcupacionMesa> modeloOcupacion = new ModeloTabla<>(List.of(
            ModeloTabla.columna("Mesa", OcupacionMesa::numeroMesa),
            ModeloTabla.columna("Capacidad", OcupacionMesa::capacidad),
            ModeloTabla.columna("Atendidas", OcupacionMesa::reservasAtendidas),
            ModeloTabla.columna("Minutos", OcupacionMesa::minutosOcupados),
            ModeloTabla.columna("% ocupación", OcupacionMesa::porcentajeOcupacion)));
    private final JButton exportar = Ventanas.boton("Exportar a Excel (CSV)", 'X',
            "Guarda el reporte en un archivo que se abre con Excel", this::exportar);
    private transient Reporte actual;

    PanelReportes(ControladorReportes controlador) {
        super(new BorderLayout(0, 8));
        this.controlador = controlador;
        setBorder(Ventanas.margen());

        JPanel filtros = Ventanas.filaBotones();
        filtros.add(Formulario.etiqueta("&Desde", desde, "Fecha inicial del reporte"));
        filtros.add(desde);
        filtros.add(Formulario.etiqueta("&Hasta", hasta, "Fecha final del reporte"));
        filtros.add(hasta);
        filtros.add(Ventanas.boton("Generar reporte", 'G', "Calcula el reporte del periodo", this::generar));
        filtros.add(exportar);
        exportar.setEnabled(false);

        JPanel norte = new JPanel(new BorderLayout());
        norte.add(Ventanas.titulo("Generar reportes (CU11)"), BorderLayout.NORTH);
        norte.add(filtros, BorderLayout.CENTER);
        resumen.setFont(Tema.fuenteNegrita());
        norte.add(resumen, BorderLayout.SOUTH);

        JPanel tablas = new JPanel(new GridLayout(1, 2, 12, 0));
        tablas.add(conTitulo("Reservas por estado", modeloEstados.crearTabla("Reservas por estado")));
        tablas.add(conTitulo("Ocupación de mesas", modeloOcupacion.crearTabla("Ocupación de mesas")));

        add(norte, BorderLayout.NORTH);
        add(tablas, BorderLayout.CENTER);
    }

    private static JPanel conTitulo(String titulo, JTable tabla) {
        return Ventanas.seccion(titulo, new JScrollPane(tabla));
    }

    private void generar() {
        LocalDate inicio = Campos.leerFecha(desde);
        LocalDate fin = Campos.leerFecha(hasta);
        Dialogos.ejecutar(this, () -> controlador.generar(inicio, fin)).ifPresentOrElse(this::mostrar, () -> {
            actual = null;
            exportar.setEnabled(false);
        });
    }

    private void mostrar(Reporte reporte) {
        actual = reporte;
        modeloEstados.setFilas(List.copyOf(reporte.totalesPorEstado().entrySet()));
        modeloOcupacion.setFilas(reporte.ocupacion());
        resumen.setText("Del " + Campos.formatear(reporte.desde()) + " al " + Campos.formatear(reporte.hasta())
                + ": " + reporte.totalReservas() + " reserva(s). La ocupación considera reservas Confirmadas y "
                + "Completadas sobre el horario de atención.");
        exportar.setEnabled(true);
    }

    private void exportar() {
        if (actual == null) {
            return;
        }
        JFileChooser selector = new JFileChooser();
        selector.setFileFilter(new FileNameExtensionFilter("Archivo CSV (Excel)", "csv"));
        selector.setSelectedFile(new File("reporte_" + actual.desde() + "_" + actual.hasta() + ".csv"));
        if (selector.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File archivo = selector.getSelectedFile();
        File destino = archivo.getName().toLowerCase().endsWith(".csv") ? archivo
                : new File(archivo.getParentFile(), archivo.getName() + ".csv");
        try {
            controlador.exportarCsv(actual, destino.toPath());
            Dialogos.informar(this, "Reporte exportado en:\n" + destino.getAbsolutePath());
        } catch (IOException e) {
            LOG.log(Level.SEVERE, "No se pudo exportar el reporte a " + destino, e);
            Dialogos.error(this, "No se pudo guardar el archivo. Verifique que no esté abierto en Excel.");
        }
    }
}
