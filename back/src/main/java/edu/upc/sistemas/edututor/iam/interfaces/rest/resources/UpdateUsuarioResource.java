package edu.upc.sistemas.edututor.iam.interfaces.rest.resources;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Edición de usuario. El rol no se modifica; "alumno" / "tutor" son opcionales.
 */
public record UpdateUsuarioResource(
        @NotBlank @Size(max = 100) String nombres,
        @NotBlank @Size(max = 100) String apellidos,
        @NotBlank @Email @Size(max = 120) String email,
        @Valid DatosAlumnoResource alumno,
        @Valid DatosTutorResource tutor) {
}
