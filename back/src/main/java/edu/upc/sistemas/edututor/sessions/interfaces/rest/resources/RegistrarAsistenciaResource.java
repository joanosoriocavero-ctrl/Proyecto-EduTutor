package edu.upc.sistemas.edututor.sessions.interfaces.rest.resources;

import edu.upc.sistemas.edututor.sessions.domain.model.valueobjects.EstadoAsistencia;
import jakarta.validation.constraints.NotNull;

/**
 * {"estado": "ASISTIO" | "TARDANZA" | "NO_ASISTIO"}
 */
public record RegistrarAsistenciaResource(@NotNull EstadoAsistencia estado) {
}
