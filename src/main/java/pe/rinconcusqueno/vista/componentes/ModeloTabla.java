package pe.rinconcusqueno.vista.componentes;

import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.AbstractTableModel;

/** Modelo de tabla de solo lectura definido por columnas; los datos se reemplazan, no se mutan. */
public final class ModeloTabla<T> extends AbstractTableModel {

    /** Columna con su titulo y la funcion que obtiene el valor de cada fila. */
    public record Columna<T>(String titulo, Function<T, Object> valor) {
    }

    private final List<Columna<T>> columnas;
    private List<T> filas = List.of();

    public ModeloTabla(List<Columna<T>> columnas) {
        this.columnas = List.copyOf(columnas);
    }

    public static <T> Columna<T> columna(String titulo, Function<T, Object> valor) {
        return new Columna<>(titulo, valor);
    }

    public void setFilas(List<T> nuevas) {
        filas = List.copyOf(nuevas);
        fireTableDataChanged();
    }

    public List<T> getFilas() {
        return filas;
    }

    /** Fila seleccionada en la tabla, respetando el orden si el usuario ordeno las columnas. */
    public Optional<T> seleccion(JTable tabla) {
        int vista = tabla.getSelectedRow();
        return vista < 0 ? Optional.empty() : Optional.of(filas.get(tabla.convertRowIndexToModel(vista)));
    }

    /** Crea una tabla accesible: seleccion simple, ordenable y con nombre para el lector de pantalla. */
    public JTable crearTabla(String nombreAccesible) {
        JTable tabla = new JTable(this);
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.setAutoCreateRowSorter(true);
        tabla.setFillsViewportHeight(true);
        tabla.setRowHeight(Math.round(Tema.tamanoActual() * 1.9f));
        tabla.getTableHeader().setReorderingAllowed(false);
        tabla.getAccessibleContext().setAccessibleName(nombreAccesible);
        // Tab sale de la tabla en lugar de moverse entre celdas (navegacion por teclado mas simple)
        tabla.setFocusTraversalKeys(java.awt.KeyboardFocusManager.FORWARD_TRAVERSAL_KEYS, null);
        tabla.setFocusTraversalKeys(java.awt.KeyboardFocusManager.BACKWARD_TRAVERSAL_KEYS, null);
        return tabla;
    }

    @Override
    public int getRowCount() {
        return filas.size();
    }

    @Override
    public int getColumnCount() {
        return columnas.size();
    }

    @Override
    public String getColumnName(int columna) {
        return columnas.get(columna).titulo();
    }

    /** Permite ordenar numeros como numeros (y no como texto) al hacer clic en el encabezado. */
    @Override
    public Class<?> getColumnClass(int columna) {
        return filas.stream()
                .map(fila -> columnas.get(columna).valor().apply(fila))
                .filter(java.util.Objects::nonNull)
                .<Class<?>>map(Object::getClass)
                .filter(Number.class::isAssignableFrom)
                .findFirst()
                .orElse(Object.class);
    }

    @Override
    public Object getValueAt(int fila, int columna) {
        return columnas.get(columna).valor().apply(filas.get(fila));
    }
}
