package edu.upc.sistemas.edututor.shared.interfaces.rest.resources;

import jakarta.validation.constraints.NotNull;

/**
 * Cuerpo para activar o desactivar un registro: {"activo": true|false}.
 */
public record CambiarEstadoResource(@NotNull Boolean activo) {
}
