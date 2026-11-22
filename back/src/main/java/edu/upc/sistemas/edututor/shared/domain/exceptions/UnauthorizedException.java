package edu.upc.sistemas.edututor.shared.domain.exceptions;

/**
 * Credenciales inválidas (401).
 */
public class UnauthorizedException extends DomainException {
    public UnauthorizedException(String message) {
        super(message);
    }
}
