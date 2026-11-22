package edu.upc.sistemas.edututor.shared.domain.exceptions;

/**
 * Conflicto con el estado actual, p. ej. dato duplicado o traslape (409).
 */
public class ConflictException extends DomainException {
    public ConflictException(String message) {
        super(message);
    }
}
