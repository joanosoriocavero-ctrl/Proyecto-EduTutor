package edu.upc.sistemas.edututor.academic.interfaces.rest.resources;

import java.time.LocalDateTime;

public record CursoResource(Long id, String codigo, String nombre, String descripcion, boolean activo,
                            LocalDateTime createdAt, LocalDateTime updatedAt) {
}
