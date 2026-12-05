package edu.upc.sistemas.edututor.tracking.interfaces.rest.resources;

import edu.upc.sistemas.edututor.tracking.domain.model.aggregates.EvaluacionSesion;

import java.time.LocalDateTime;

public record EvaluacionSesionResource(
        Long id,
        Long sesionId,
        Short puntuacion,
        String comentario,
        LocalDateTime createdAt
) {
    public static EvaluacionSesionResource fromEntity(EvaluacionSesion evaluacion) {
        return new EvaluacionSesionResource(
                evaluacion.getId(),
                evaluacion.getSesionId(),
                evaluacion.getPuntuacion(),
                evaluacion.getComentario(),
                evaluacion.getCreatedAt()
        );
    }
}