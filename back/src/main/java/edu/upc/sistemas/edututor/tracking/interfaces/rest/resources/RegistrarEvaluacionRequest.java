package edu.upc.sistemas.edututor.tracking.interfaces.rest.resources;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record RegistrarEvaluacionRequest(
        @NotNull Long sesionId,
        @NotNull @Min(1) @Max(5) Short puntuacion,
        @Size(max = 500) String comentario
) {}