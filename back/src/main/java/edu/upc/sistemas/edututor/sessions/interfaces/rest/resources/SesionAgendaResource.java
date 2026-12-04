package edu.upc.sistemas.edututor.sessions.interfaces.rest.resources;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Sesión en la agenda del tutor (HU09). "asistencia" es null si aún no se registra.
 */
public record SesionAgendaResource(Long id, LocalDate fecha,
                                   @JsonFormat(pattern = "HH:mm") LocalTime horaInicio,
                                   @JsonFormat(pattern = "HH:mm") LocalTime horaFin,
                                   String modalidad, String estado, String tema,
                                   AlumnoResumen alumno, CursoResumen curso,
                                   AsistenciaResource asistencia, boolean puedeRegistrarAsistencia) {

    public record AlumnoResumen(Long id, String codigo, String nombreCompleto, String email, String carrera, int ciclo) {}

    public record CursoResumen(Long id, String codigo, String nombre) {}
}
