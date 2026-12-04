package edu.upc.sistemas.edututor.academic.interfaces.rest.resources;

import jakarta.validation.constraints.NotNull;

import java.util.Set;

/**
 * Lista completa de cursos del tutor (reemplaza la asignación anterior). Vacía quita todos.
 */
public record AsignarCursosResource(@NotNull Set<@NotNull Long> cursoIds) {
}
