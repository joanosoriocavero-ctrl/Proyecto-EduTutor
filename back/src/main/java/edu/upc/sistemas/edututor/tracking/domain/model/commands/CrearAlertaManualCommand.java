package edu.upc.sistemas.edututor.tracking.domain.model.commands;

public record CrearAlertaManualCommand(Long alumnoId, String motivo, String descripcion) {
}
