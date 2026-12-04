package edu.upc.sistemas.edututor.tracking.interfaces.rest.resources;

import edu.upc.sistemas.edututor.tracking.domain.model.aggregates.AlertaRiesgo;
import edu.upc.sistemas.edututor.tracking.domain.model.valueobjects.EstadoAlerta;
import edu.upc.sistemas.edututor.tracking.domain.model.valueobjects.OrigenAlerta;

import java.time.LocalDateTime;

public record AlertaRiesgoResource(
        Long id,
        Long alumnoId,
        OrigenAlerta origen,
        String motivo,
        String descripcion,
        EstadoAlerta estado,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public static AlertaRiesgoResource fromEntity(AlertaRiesgo alerta) {
        return new AlertaRiesgoResource(
                alerta.getId(),
                alerta.getAlumnoId(),
                alerta.getOrigen(),
                alerta.getMotivo(),
                alerta.getDescripcion(),
                alerta.getEstado(),
                alerta.getCreatedAt(),
                alerta.getUpdatedAt()
        );
    }
}