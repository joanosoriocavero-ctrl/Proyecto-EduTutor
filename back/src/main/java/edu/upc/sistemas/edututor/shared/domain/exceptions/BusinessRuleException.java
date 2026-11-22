package edu.upc.sistemas.edututor.shared.domain.exceptions;

/**
 * Regla de negocio incumplida (422).
 */
public class BusinessRuleException extends DomainException {
    public BusinessRuleException(String message) {
        super(message);
    }
}
