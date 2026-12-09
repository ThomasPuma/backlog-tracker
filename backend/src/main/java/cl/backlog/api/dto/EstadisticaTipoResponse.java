package cl.backlog.api.dto;

import cl.backlog.api.model.TipoObra;

public record EstadisticaTipoResponse(
    TipoObra tipo,
    long totalObras,
    long completadas,
    Double promedioPuntuacion
) {}
