package edu.upc.sistemas.edututor.scheduling.interfaces.acl;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * Datos de una sesión reservada que scheduling expone a otros bounded contexts.
 */
public record SesionInfo(Long id, Long disponibilidadId, Long tutorId, Long alumnoId, Long cursoId, String tema,
                         String estado, LocalDate fecha, LocalTime horaInicio, LocalTime horaFin, String modalidad) {

    public LocalDateTime inicio() {
        return fecha.atTime(horaInicio);
    }

    public LocalDateTime fin() {
        return fecha.atTime(horaFin);
    }

    public long duracionMinutos() {
        return java.time.Duration.between(horaInicio, horaFin).toMinutes();
    }
}
