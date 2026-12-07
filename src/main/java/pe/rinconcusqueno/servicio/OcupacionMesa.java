package pe.rinconcusqueno.servicio;

/** Fila del reporte de ocupacion: minutos reservados frente a los minutos de atencion del periodo. */
public record OcupacionMesa(int numeroMesa, int capacidad, int reservasAtendidas, int minutosOcupados,
                            double porcentajeOcupacion) {
}
