package edu.upc.sistemas.edututor.scheduling.interfaces.rest.resources;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalDate;
import java.time.LocalTime;

public record DisponibilidadResource(Long id, Long tutorId, LocalDate fecha,
                                     @JsonFormat(pattern = "HH:mm") LocalTime horaInicio,
                                     @JsonFormat(pattern = "HH:mm") LocalTime horaFin,
                                     String modalidad, String estado, long duracionMinutos) {
}
