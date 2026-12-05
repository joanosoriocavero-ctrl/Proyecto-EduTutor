package edu.upc.sistemas.edututor.tracking.interfaces.rest.resources;

import edu.upc.sistemas.edututor.tracking.domain.model.valueobjects.EstadoAlerta;
import jakarta.validation.constraints.NotNull;

public record ActualizarEstadoAlertaRequest(
        @NotNull EstadoAlerta estado
) {}