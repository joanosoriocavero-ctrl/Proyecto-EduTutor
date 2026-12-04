package edu.upc.sistemas.edututor.iam.interfaces.rest.resources;

import edu.upc.sistemas.edututor.iam.domain.model.valueobjects.Rol;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

/**
 * Registro de usuario. Enviar "alumno" si rol = ALUMNO y "tutor" si rol = TUTOR.
 */
public record CreateUsuarioResource(
        @NotBlank @Size(max = 100) String nombres,
        @NotBlank @Size(max = 100) String apellidos,
        @NotBlank @Email @Size(max = 120) String email,
        @NotBlank @Size(min = 8, max = 72)
        @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).+$", message = "debe tener al menos una letra y un número")
        String password,
        @NotNull Rol rol,
        @Valid DatosAlumnoResource alumno,
        @Valid DatosTutorResource tutor) {
}
