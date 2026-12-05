package edu.upc.sistemas.edututor.sessions.interfaces.rest.resources;

import java.time.LocalDateTime;

public record ObservacionResource(Long id, Long sesionId, String contenido, String recomendacion,
                                  LocalDateTime createdAt) {
}
