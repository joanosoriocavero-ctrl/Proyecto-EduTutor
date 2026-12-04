package edu.upc.sistemas.edututor.scheduling.domain.model.commands;

import edu.upc.sistemas.edututor.scheduling.domain.model.valueobjects.Modalidad;

import java.time.LocalDate;
import java.time.LocalTime;

public record RegistrarDisponibilidadCommand(Long tutorId, LocalDate fecha, LocalTime horaInicio, LocalTime horaFin,
                                             Modalidad modalidad) {
}
