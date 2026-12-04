package edu.upc.sistemas.edututor.iam.interfaces.rest.resources;

import jakarta.validation.constraints.*;

public record DatosAlumnoResource(
        @NotBlank @Size(max = 20) String codigo,
        @NotBlank @Size(max = 100) String carrera,
        @NotNull @Min(1) @Max(10) Integer ciclo) {
}
