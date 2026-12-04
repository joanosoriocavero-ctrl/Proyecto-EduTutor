package edu.upc.sistemas.edututor.scheduling.interfaces.rest.resources;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Horario libre que el alumno puede reservar (HU06).
 */
public record DisponibilidadLibreResource(Long id, LocalDate fecha,
                                          @JsonFormat(pattern = "HH:mm") LocalTime horaInicio,
                                          @JsonFormat(pattern = "HH:mm") LocalTime horaFin,
                                          String modalidad, TutorResumenResource tutor) {
}
