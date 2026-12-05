package edu.upc.sistemas.edututor.tracking.interfaces.rest.resources;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * {"puntuacion": 5, "comentario": "..."}
 */
public record RegistrarEvaluacionRequest(@NotNull @Min(1) @Max(5) Integer puntuacion,
                                         @Size(max = 500) String comentario) {
}
