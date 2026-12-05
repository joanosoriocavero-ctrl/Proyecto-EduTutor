package edu.upc.sistemas.edututor.tracking.interfaces.rest.resources;

import java.time.LocalDateTime;

public record AlertaRiesgoResource(Long id, AlumnoResumenResource alumno, String origen, String motivo,
                                   String descripcion, String estado, LocalDateTime createdAt,
                                   LocalDateTime updatedAt) {
}
