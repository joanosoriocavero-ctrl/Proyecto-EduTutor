package edu.upc.sistemas.edututor.sessions.domain.model.commands;

import edu.upc.sistemas.edututor.sessions.domain.model.valueobjects.EstadoAsistencia;

public record RegistrarAsistenciaCommand(Long tutorId, Long sesionId, EstadoAsistencia estado) {
}
