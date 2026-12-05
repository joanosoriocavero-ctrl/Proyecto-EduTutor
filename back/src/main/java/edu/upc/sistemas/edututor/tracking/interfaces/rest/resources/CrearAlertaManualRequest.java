package edu.upc.sistemas.edututor.tracking.interfaces.rest.resources;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * {"alumnoId": 5, "motivo": "BAJO_RENDIMIENTO", "descripcion": "..."}
 */
public record CrearAlertaManualRequest(@NotNull Long alumnoId,
                                       @NotBlank @Size(max = 50) String motivo,
                                       @Size(max = 1000) String descripcion) {
}
