package edu.upc.sistemas.edututor.tracking.domain.model.commands;

public record RegistrarEvaluacionCommand(Long alumnoId, Long sesionId, int puntuacion, String comentario) {
}
