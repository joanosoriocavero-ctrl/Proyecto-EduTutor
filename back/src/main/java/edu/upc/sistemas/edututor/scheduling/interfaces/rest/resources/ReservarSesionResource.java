package edu.upc.sistemas.edututor.scheduling.interfaces.rest.resources;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ReservarSesionResource(
        @NotNull Long disponibilidadId,
        @NotNull Long cursoId,
        @NotBlank @Size(min = 3, max = 200) String tema) {
}
