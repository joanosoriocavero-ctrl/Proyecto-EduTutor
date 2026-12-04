package edu.upc.sistemas.edututor.iam.interfaces.rest.resources;

import java.time.LocalDateTime;
import java.util.Set;

/**
 * Usuario con su perfil. "alumno" y "tutor" vienen en null cuando no aplican al rol.
 */
public record UsuarioResource(Long id, String nombres, String apellidos, String nombreCompleto, String email,
                              String rol, boolean activo, LocalDateTime createdAt,
                              AlumnoPerfil alumno, TutorPerfil tutor) {

    public record AlumnoPerfil(Long id, String codigo, String carrera, int ciclo) {}

    public record TutorPerfil(Long id, String especialidad, int maxHorasSemana, Set<Long> cursoIds) {}
}
