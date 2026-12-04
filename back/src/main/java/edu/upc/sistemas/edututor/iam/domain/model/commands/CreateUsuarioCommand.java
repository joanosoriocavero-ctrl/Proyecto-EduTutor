package edu.upc.sistemas.edututor.iam.domain.model.commands;

import edu.upc.sistemas.edututor.iam.domain.model.valueobjects.Rol;

/**
 * @param alumno obligatorio si el rol es ALUMNO
 * @param tutor  obligatorio si el rol es TUTOR
 */
public record CreateUsuarioCommand(String nombres, String apellidos, String email, String password, Rol rol,
                                   DatosAlumno alumno, DatosTutor tutor) {
}
