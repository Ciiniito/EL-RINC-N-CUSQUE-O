package pe.rinconcusqueno.controlador;

import java.util.List;
import pe.rinconcusqueno.modelo.EstadoMesa;
import pe.rinconcusqueno.modelo.Mesa;
import pe.rinconcusqueno.servicio.GestorMesas;
import pe.rinconcusqueno.servicio.Sesion;

/** Controlador MVC de CU09 - Gestionar mesas. */
public final class ControladorMesas {

    private final Sesion sesion;
    private final GestorMesas gestor;

    public ControladorMesas(Sesion sesion, GestorMesas gestor) {
        this.sesion = sesion;
        this.gestor = gestor;
    }

    public List<Mesa> listar() {
        return gestor.listar();
    }

    public Mesa guardar(Integer idMesa, int numero, int capacidad, EstadoMesa estado) {
        return idMesa == null
                ? gestor.registrar(sesion, numero, capacidad, estado)
                : gestor.actualizar(sesion, new Mesa(idMesa, numero, capacidad, estado));
    }
}
