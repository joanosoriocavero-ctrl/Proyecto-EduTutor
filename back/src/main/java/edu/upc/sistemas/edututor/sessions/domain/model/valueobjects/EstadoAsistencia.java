package edu.upc.sistemas.edututor.sessions.domain.model.valueobjects;

public enum EstadoAsistencia {
    ASISTIO,
    TARDANZA,
    NO_ASISTIO;

    /** ASISTIO y TARDANZA cuentan como sesión realizada. */
    public boolean alumnoAsistio() {
        return this != NO_ASISTIO;
    }
}
