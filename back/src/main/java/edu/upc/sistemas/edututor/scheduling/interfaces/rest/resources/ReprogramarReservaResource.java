package edu.upc.sistemas.edututor.scheduling.interfaces.rest.resources;

import jakarta.validation.constraints.NotNull;

/**
 * {"disponibilidadId": 25} - nuevo bloque libre del mismo tutor.
 */
public record ReprogramarReservaResource(@NotNull Long disponibilidadId) {
}
