package edu.upc.sistemas.edututor.shared.interfaces.rest.resources;

import java.time.LocalDateTime;

/**
 * Respuesta de error uniforme: {timestamp, status, error, message, path}.
 */
public record ErrorResource(LocalDateTime timestamp, int status, String error, String message, String path) {

    public static ErrorResource of(int status, String error, String message, String path) {
        return new ErrorResource(LocalDateTime.now(), status, error, message, path);
    }
}
