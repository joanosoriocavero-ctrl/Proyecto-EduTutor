package edu.upc.sistemas.edututor.tracking.interfaces.rest.resources;

import java.time.LocalDateTime;

public record EvaluacionSesionResource(Long id, Long sesionId, int puntuacion, String comentario,
                                       LocalDateTime createdAt) {
}
