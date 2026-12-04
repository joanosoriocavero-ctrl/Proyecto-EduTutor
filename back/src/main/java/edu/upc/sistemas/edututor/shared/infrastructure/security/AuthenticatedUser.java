package edu.upc.sistemas.edututor.shared.infrastructure.security;

/**
 * Usuario autenticado que se guarda como principal en el SecurityContext.
 * Los controladores lo reciben con {@code @AuthenticationPrincipal}.
 */
public record AuthenticatedUser(Long id, String email, String rol) {
}
