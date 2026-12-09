package cl.backlog.api.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record RegistrarAvanceRequest(
    @NotNull(message = "Indica cuánto avanzaste")
    @Min(value = 1, message = "El avance debe ser mayor a 0")
    Integer cantidadAvanzada,

    String nota
) {}
