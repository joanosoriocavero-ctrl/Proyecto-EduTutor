package edu.upc.sistemas.edututor.tracking.interfaces.rest.resources;

public record TrackingDashboardResource(
        long totalAlertas,
        long alertasAbiertas,
        long alertasEnSeguimiento,
        long alertasCerradas,
        long alertasManuales,
        long alertasAutomaticas,
        long totalEvaluaciones,
        double promedioPuntuacion
) {}