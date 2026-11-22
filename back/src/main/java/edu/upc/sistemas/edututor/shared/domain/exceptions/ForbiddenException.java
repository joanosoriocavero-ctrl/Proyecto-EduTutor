package edu.upc.sistemas.edututor.shared.domain.exceptions;

/**
 * Acceso denegado, p. ej. usuario inactivo (403).
 */
public class ForbiddenException extends DomainException {
    public ForbiddenException(String message) {
        super(message);
    }
}
