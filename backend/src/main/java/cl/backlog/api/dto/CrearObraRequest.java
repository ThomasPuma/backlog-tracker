package cl.backlog.api.dto;

import cl.backlog.api.model.EstadoObra;
import cl.backlog.api.model.TipoObra;
import jakarta.validation.constraints.*;

public record CrearObraRequest(
    @NotBlank(message = "El título es obligatorio")
    @Size(max = 150, message = "El título no puede superar los 150 caracteres")
    String titulo,

    @NotNull(message = "El tipo de obra es obligatorio (VIDEOJUEGO, ANIME, SERIE o LIBRO)")
    TipoObra tipo,

    @Size(max = 30, message = "El subtipo es demasiado largo")
    String subtipo,

    @Size(max = 150, message = "El autor o estudio es demasiado largo")
    String autor,

    @Min(value = 1900, message = "El año debe ser mayor o igual a 1900")
    @Max(value = 2100, message = "El año no es válido")
    Integer anio,

    @Size(max = 500, message = "La URL de portada es demasiado larga")
    String imagenUrl,

    String unidad,

    @Min(value = 1, message = "El total de unidades debe ser al menos 1")
    Integer totalUnidades,

    @Min(value = 0, message = "El progreso inicial no puede ser negativo")
    Integer progresoActual,

    EstadoObra estado,

    @Min(value = 1, message = "La puntuación mínima es 1")
    @Max(value = 10, message = "La puntuación máxima es 10")
    Integer puntuacion,

    String notasGenerales
) {}
