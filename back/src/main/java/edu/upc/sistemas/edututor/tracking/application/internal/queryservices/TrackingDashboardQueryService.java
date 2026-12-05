package edu.upc.sistemas.edututor.tracking.application.internal.queryservices;

import edu.upc.sistemas.edututor.tracking.domain.model.aggregates.AlertaRiesgo;
import edu.upc.sistemas.edututor.tracking.domain.model.aggregates.EvaluacionSesion;
import edu.upc.sistemas.edututor.tracking.domain.model.valueobjects.EstadoAlerta;
import edu.upc.sistemas.edututor.tracking.domain.model.valueobjects.OrigenAlerta;
import edu.upc.sistemas.edututor.tracking.infrastructure.persistence.jpa.repositories.AlertaRiesgoRepository;
import edu.upc.sistemas.edututor.tracking.infrastructure.persistence.jpa.repositories.EvaluacionSesionRepository;
import edu.upc.sistemas.edututor.tracking.interfaces.rest.resources.TrackingDashboardResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class TrackingDashboardQueryService {

    private final AlertaRiesgoRepository alertaRepository;
    private final EvaluacionSesionRepository evaluacionRepository;

    public TrackingDashboardQueryService(
            AlertaRiesgoRepository alertaRepository,
            EvaluacionSesionRepository evaluacionRepository
    ) {
        this.alertaRepository = alertaRepository;
        this.evaluacionRepository = evaluacionRepository;
    }

    public TrackingDashboardResource obtenerResumen() {
        List<AlertaRiesgo> alertas = alertaRepository.findAll();
        List<EvaluacionSesion> evaluaciones = evaluacionRepository.findAll();

        long totalAlertas = alertas.size();
        long abiertas = alertas.stream().filter(a -> a.getEstado() == EstadoAlerta.ABIERTA).count();
        long enSeguimiento = alertas.stream().filter(a -> a.getEstado() == EstadoAlerta.EN_SEGUIMIENTO).count();
        long cerradas = alertas.stream().filter(a -> a.getEstado() == EstadoAlerta.CERRADA).count();

        long manuales = alertas.stream().filter(a -> a.getOrigen() == OrigenAlerta.MANUAL).count();
        long automaticas = alertas.stream().filter(a -> a.getOrigen() == OrigenAlerta.AUTOMATICA).count();

        long totalEvaluaciones = evaluaciones.size();
        double promedio = evaluaciones.stream()
                .mapToInt(e -> e.getPuntuacion() != null ? e.getPuntuacion().intValue() : 0)
                .average()
                .orElse(0.0);

        double promedioRedondeado = Math.round(promedio * 100.0) / 100.0;

        return new TrackingDashboardResource(
                totalAlertas,
                abiertas,
                enSeguimiento,
                cerradas,
                manuales,
                automaticas,
                totalEvaluaciones,
                promedioRedondeado
        );
    }
}