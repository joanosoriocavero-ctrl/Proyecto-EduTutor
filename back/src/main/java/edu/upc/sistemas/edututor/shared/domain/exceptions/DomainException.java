package edu.upc.sistemas.edututor.shared.domain.exceptions;

/**
 * Excepción base del dominio. El GlobalExceptionHandler la traduce a un código HTTP.
 */
public abstract class DomainException extends RuntimeException {
    protected DomainException(String message) {
        super(message);
    }
}
