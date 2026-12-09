package cl.backlog.api.dto;

import cl.backlog.api.model.EstadoObra;
import cl.backlog.api.model.Obra;
import cl.backlog.api.model.TipoObra;
import java.time.OffsetDateTime;

public record ObraResponse(
    Long id,
    String titulo,
    TipoObra tipo,
    String subtipo,
    String autor,
    Integer anio,
    String imagenUrl,
    String unidad,
    Integer totalUnidades,
    Integer progresoActual,
    Integer porcentajeProgreso,
    EstadoObra estado,
    Integer puntuacion,
    String notasGenerales,
    OffsetDateTime creadoEn,
    OffsetDateTime actualizadoEn
) {
    public static ObraResponse desde(Obra obra) {
        Integer porcentaje = (obra.getTotalUnidades() != null && obra.getTotalUnidades() > 0)
            ? (int) Math.round((obra.getProgresoActual() * 100.0) / obra.getTotalUnidades())
            : null;

        return new ObraResponse(
            obra.getId(),
            obra.getTitulo(),
            obra.getTipo(),
            obra.getSubtipo(),
            obra.getAutor(),
            obra.getAnio(),
            obra.getImagenUrl(),
            obra.getUnidad(),
            obra.getTotalUnidades(),
            obra.getProgresoActual(),
            porcentaje,
            obra.getEstado(),
            obra.getPuntuacion(),
            obra.getNotasGenerales(),
            obra.getCreadoEn(),
            obra.getActualizadoEn()
        );
    }
}
