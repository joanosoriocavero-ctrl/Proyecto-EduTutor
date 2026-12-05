package edu.upc.sistemas.edututor.sessions.interfaces.rest.resources;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/**
 * Historial de tutorías de un alumno (HU12). "asistencia" es null si no se registró.
 */
public record HistorialResource(SesionAgendaResource.AlumnoResumen alumno, int totalSesiones, List<Item> sesiones) {

    public record Item(Long id, LocalDate fecha,
                       @JsonFormat(pattern = "HH:mm") LocalTime horaInicio,
                       @JsonFormat(pattern = "HH:mm") LocalTime horaFin,
                       String modalidad, String estado, String tema,
                       TutorResumen tutor, SesionAgendaResource.CursoResumen curso,
                       String asistencia, List<ObservacionResource> observaciones) {}

    public record TutorResumen(Long id, String nombreCompleto, String especialidad) {}
}
