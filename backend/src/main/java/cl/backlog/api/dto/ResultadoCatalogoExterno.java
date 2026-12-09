package cl.backlog.api.dto;

import cl.backlog.api.model.TipoObra;

public record ResultadoCatalogoExterno(
    String titulo,
    TipoObra tipo,
    String subtipo,
    String autor,
    Integer anio,
    String imagenUrl,
    Integer totalSugerido,
    String unidadSugerida,
    String fuente
) {}
