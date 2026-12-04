package edu.upc.sistemas.edututor.iam.domain.model.commands;

/**
 * El rol no se puede cambiar. Los datos de perfil solo se aplican si corresponden al rol del usuario.
 */
public record UpdateUsuarioCommand(Long usuarioId, String nombres, String apellidos, String email,
                                   DatosAlumno alumno, DatosTutor tutor) {
}
