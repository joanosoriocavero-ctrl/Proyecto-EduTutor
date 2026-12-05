package edu.upc.sistemas.edututor.tracking.interfaces.rest.resources;

import java.time.LocalDate;
import java.util.List;

/**
 * Indicadores de HU15. tasaAsistencia = realizadas / (realizadas + no asistió) x 100.
 */
public record DashboardResource(LocalDate desde, LocalDate hasta,
                                Sesiones sesiones, double tasaAsistencia,
                                long totalEvaluaciones, double satisfaccionPromedio,
                                long alertasActivas, long alumnosEnRiesgo,
                                double horasTotales, List<HorasTutor> horasPorTutor) {

    public record Sesiones(long programadas, long realizadas, long noAsistio, long pendientes,
                           long canceladas, long canceladasTardias) {}

    public record HorasTutor(Long tutorId, String nombreCompleto, long sesionesRealizadas, double horas) {}
}
