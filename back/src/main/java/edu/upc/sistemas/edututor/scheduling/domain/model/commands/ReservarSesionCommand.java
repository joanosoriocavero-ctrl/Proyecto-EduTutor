package edu.upc.sistemas.edututor.scheduling.domain.model.commands;

public record ReservarSesionCommand(Long alumnoId, Long disponibilidadId, Long cursoId, String tema) {
}
