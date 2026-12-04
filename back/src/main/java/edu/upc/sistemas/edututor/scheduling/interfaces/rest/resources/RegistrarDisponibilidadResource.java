package edu.upc.sistemas.edututor.scheduling.interfaces.rest.resources;

import com.fasterxml.jackson.annotation.JsonFormat;
import edu.upc.sistemas.edututor.scheduling.domain.model.valueobjects.Modalidad;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Ejemplo: {"fecha": "2026-12-10", "horaInicio": "10:00", "horaFin": "11:00", "modalidad": "VIRTUAL"}
 */
public record RegistrarDisponibilidadResource(
        @NotNull LocalDate fecha,
        @NotNull @JsonFormat(pattern = "HH:mm") LocalTime horaInicio,
        @NotNull @JsonFormat(pattern = "HH:mm") LocalTime horaFin,
        @NotNull Modalidad modalidad) {
}
