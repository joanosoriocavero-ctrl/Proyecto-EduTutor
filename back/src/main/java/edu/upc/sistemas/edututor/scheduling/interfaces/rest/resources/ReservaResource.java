package edu.upc.sistemas.edututor.scheduling.interfaces.rest.resources;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public record ReservaResource(Long id, String estado, String tema, LocalDate fecha,
                              @JsonFormat(pattern = "HH:mm") LocalTime horaInicio,
                              @JsonFormat(pattern = "HH:mm") LocalTime horaFin,
                              String modalidad, CursoResumenResource curso, TutorResumenResource tutor,
                              LocalDateTime createdAt) {
}
