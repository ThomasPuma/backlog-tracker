package cl.backlog.api.dto;

import cl.backlog.api.model.EstadoObra;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

public record ActualizarObraRequest(
    EstadoObra estado,

    @Min(value = 1, message = "La puntuación mínima es 1")
    @Max(value = 10, message = "La puntuación máxima es 10")
    Integer puntuacion,

    String notasGenerales
) {}
