package edu.upc.sistemas.edututor.sessions.interfaces.rest.resources;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * {"contenido": "...", "recomendacion": "..."} - la recomendación es opcional.
 */
public record RegistrarObservacionResource(@NotBlank @Size(max = 1000) String contenido,
                                           @Size(max = 1000) String recomendacion) {
}
