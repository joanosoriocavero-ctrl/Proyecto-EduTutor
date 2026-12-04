package edu.upc.sistemas.edututor.sessions.interfaces.rest.resources;

import java.time.LocalDateTime;

public record AsistenciaResource(Long id, Long sesionId, String estado, LocalDateTime registradoEn) {
}
