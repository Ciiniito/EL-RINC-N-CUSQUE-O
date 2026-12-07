package pe.rinconcusqueno.servicio;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import pe.rinconcusqueno.comun.ReglaNegocioException;
import pe.rinconcusqueno.comun.Validaciones;
import pe.rinconcusqueno.modelo.EstadoMesa;
import pe.rinconcusqueno.modelo.Mesa;
import pe.rinconcusqueno.modelo.Reserva;
import pe.rinconcusqueno.modelo.Rol;
import pe.rinconcusqueno.persistencia.MesaDAO;
import pe.rinconcusqueno.persistencia.ReservaDAO;

/** CU09 - Gestionar mesas (Administrador): alta, capacidad y estado operativo. */
public final class GestorMesas {

    static final int CAPACIDAD_MAXIMA = 20;
    static final int NUMERO_MAXIMO = 999;

    private final MesaDAO mesas;
    private final ReservaDAO reservas;
    private final Clock reloj;

    public GestorMesas(MesaDAO mesas, ReservaDAO reservas, Clock reloj) {
        this.mesas = mesas;
        this.reservas = reservas;
        this.reloj = reloj;
    }

    public List<Mesa> listar() {
        return mesas.listarTodas();
    }

    public Mesa registrar(Sesion sesion, int numero, int capacidad, EstadoMesa estado) {
        sesion.exigirRol(Rol.ADMINISTRADOR);
        Mesa nueva = validar(new Mesa(null, numero, capacidad, Validaciones.requerido(estado, "Estado")));
        return mesas.insertar(nueva);
    }

    /** A1: no permite bloquear o achicar una mesa que tiene reservas futuras activas. */
    public Mesa actualizar(Sesion sesion, Mesa cambios) {
        sesion.exigirRol(Rol.ADMINISTRADOR);
        Validaciones.requerido(cambios.id(), "Mesa");
        mesas.buscarPorId(cambios.id()).orElseThrow(() -> new ReglaNegocioException("La mesa ya no existe."));
        Mesa valida = validar(cambios);
        List<Reserva> futuras = reservas.listarActivasDeMesaDesde(valida.id(), LocalDate.now(reloj));
        if (!valida.esOperativa() && !futuras.isEmpty()) {
            throw new ReglaNegocioException("La mesa tiene " + futuras.size()
                    + " reserva(s) futura(s) activa(s). Reasígnelas antes de pasarla a '" + valida.estado() + "'.");
        }
        int mayorGrupo = futuras.stream().mapToInt(Reserva::cantidadPersonas).max().orElse(0);
        if (mayorGrupo > valida.capacidad()) {
            throw new ReglaNegocioException("La mesa tiene reservas futuras de hasta " + mayorGrupo
                    + " personas; la capacidad no puede ser menor.");
        }
        return mesas.actualizar(valida);
    }

    private Mesa validar(Mesa mesa) {
        Validaciones.enRango(mesa.numero(), 1, NUMERO_MAXIMO, "Número de mesa");
        Validaciones.enRango(mesa.capacidad(), 1, CAPACIDAD_MAXIMA, "Capacidad");
        Validaciones.requerido(mesa.estado(), "Estado");
        mesas.buscarPorNumero(mesa.numero())
                .filter(existente -> !existente.id().equals(mesa.id()))
                .ifPresent(existente -> {
                    throw new ReglaNegocioException("Ya existe la mesa número " + mesa.numero() + ".");
                });
        return mesa;
    }
}
