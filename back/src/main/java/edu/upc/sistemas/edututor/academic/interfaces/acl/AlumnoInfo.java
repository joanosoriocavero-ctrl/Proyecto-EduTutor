package edu.upc.sistemas.edututor.academic.interfaces.acl;

public record AlumnoInfo(Long id, Long usuarioId, String codigo, String nombreCompleto, String email,
                         String carrera, int ciclo, boolean activo) {
}
