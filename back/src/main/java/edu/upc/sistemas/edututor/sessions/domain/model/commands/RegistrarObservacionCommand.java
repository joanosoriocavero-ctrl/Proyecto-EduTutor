package edu.upc.sistemas.edututor.sessions.domain.model.commands;

public record RegistrarObservacionCommand(Long tutorId, Long sesionId, String contenido, String recomendacion) {
}
