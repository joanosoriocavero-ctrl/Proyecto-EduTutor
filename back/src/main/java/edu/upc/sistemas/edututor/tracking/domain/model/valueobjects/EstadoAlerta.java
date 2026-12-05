package edu.upc.sistemas.edututor.tracking.domain.model.valueobjects;

public enum EstadoAlerta {
    ABIERTA,
    EN_SEGUIMIENTO,
    CERRADA;

    /** Mientras la alerta no se cierre, el alumno se considera en riesgo. */
    public boolean activa() {
        return this != CERRADA;
    }
}
