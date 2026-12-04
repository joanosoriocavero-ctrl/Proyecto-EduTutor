package edu.upc.sistemas.edututor.academic.domain.model.commands;

public record UpdateCursoCommand(Long cursoId, String codigo, String nombre, String descripcion) {
}
