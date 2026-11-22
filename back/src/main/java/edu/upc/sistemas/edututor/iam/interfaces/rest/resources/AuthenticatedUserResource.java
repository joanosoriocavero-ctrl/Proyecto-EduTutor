package edu.upc.sistemas.edututor.iam.interfaces.rest.resources;

public record AuthenticatedUserResource(Long id, String nombreCompleto, String email, String rol, String token) {
}
