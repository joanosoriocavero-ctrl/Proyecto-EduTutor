package edu.upc.sistemas.edututor.iam.interfaces.acl;

/**
 * Datos de un usuario que IAM expone a otros bounded contexts.
 */
public record UsuarioInfo(Long id, String nombres, String apellidos, String email, String rol, boolean activo) {

    public String nombreCompleto() {
        return nombres + " " + apellidos;
    }
}
