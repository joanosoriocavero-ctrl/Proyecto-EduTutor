package edu.upc.sistemas.edututor.shared.domain.exceptions;

/**
 * Recurso no encontrado (404).
 */
public class ResourceNotFoundException extends DomainException {
    public ResourceNotFoundException(String message) {
        super(message);
    }
}
