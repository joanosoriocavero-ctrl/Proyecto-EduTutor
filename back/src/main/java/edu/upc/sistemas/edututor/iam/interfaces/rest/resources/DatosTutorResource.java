package edu.upc.sistemas.edututor.iam.interfaces.rest.resources;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * @param maxHorasSemana opcional, por defecto 10
 */
public record DatosTutorResource(
        @NotBlank @Size(max = 100) String especialidad,
        @Min(1) @Max(40) Integer maxHorasSemana) {
}
