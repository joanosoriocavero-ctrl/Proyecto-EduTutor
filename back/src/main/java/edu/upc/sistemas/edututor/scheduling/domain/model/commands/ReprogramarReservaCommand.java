package edu.upc.sistemas.edututor.scheduling.domain.model.commands;

public record ReprogramarReservaCommand(Long alumnoId, Long sesionId, Long nuevaDisponibilidadId) {
}
