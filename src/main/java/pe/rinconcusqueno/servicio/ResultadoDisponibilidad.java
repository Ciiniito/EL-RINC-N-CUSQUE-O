package pe.rinconcusqueno.servicio;

import java.time.LocalDate;
import java.util.List;
import pe.rinconcusqueno.modelo.FranjaHoraria;
import pe.rinconcusqueno.modelo.Mesa;

/** Respuesta de CU03: situacion de cada mesa del salon en la franja consultada. */
public record ResultadoDisponibilidad(LocalDate fecha, FranjaHoraria franja, int cantidadPersonas,
                                      List<DisponibilidadMesa> mesas) {

    public ResultadoDisponibilidad {
        mesas = List.copyOf(mesas);
    }

    public List<Mesa> mesasLibres() {
        return mesas.stream().filter(DisponibilidadMesa::estaLibre).map(DisponibilidadMesa::mesa).toList();
    }

    public boolean hayDisponibilidad() {
        return mesas.stream().anyMatch(DisponibilidadMesa::estaLibre);
    }

    public boolean estaLibre(int idMesa) {
        return mesas.stream().anyMatch(d -> d.estaLibre() && d.mesa().id() == idMesa);
    }
}
