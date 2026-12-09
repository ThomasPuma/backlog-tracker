package cl.backlog.api.dto;

import cl.backlog.api.model.RegistroAvance;
import java.time.OffsetDateTime;

public record AvanceResponse(
    Long id,
    Long obraId,
    Integer cantidadAvanzada,
    String nota,
    OffsetDateTime registradoEn
) {
    public static AvanceResponse desde(RegistroAvance registro) {
        return new AvanceResponse(
            registro.getId(),
            registro.getObra().getId(),
            registro.getCantidadAvanzada(),
            registro.getNota(),
            registro.getRegistradoEn()
        );
    }
}
