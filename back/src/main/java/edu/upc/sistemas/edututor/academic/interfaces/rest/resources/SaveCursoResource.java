package edu.upc.sistemas.edututor.academic.interfaces.rest.resources;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Cuerpo para registrar o editar un curso.
 */
public record SaveCursoResource(
        @NotBlank @Size(max = 20) @Pattern(regexp = "^[A-Za-z0-9-]+$", message = "solo letras, números y guiones")
        String codigo,
        @NotBlank @Size(max = 120) String nombre,
        @Size(max = 500) String descripcion) {
}
