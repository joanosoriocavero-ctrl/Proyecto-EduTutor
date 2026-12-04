package edu.upc.sistemas.edututor.tracking.application.internal.commandservices;

import edu.upc.sistemas.edututor.shared.domain.exceptions.ResourceNotFoundException;
import edu.upc.sistemas.edututor.tracking.domain.model.aggregates.AlertaRiesgo;
import edu.upc.sistemas.edututor.tracking.domain.model.valueobjects.EstadoAlerta;
import edu.upc.sistemas.edututor.tracking.domain.model.valueobjects.OrigenAlerta;
import edu.upc.sistemas.edututor.tracking.infrastructure.persistence.jpa.repositories.AlertaRiesgoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
@Transactional
public class AlertaRiesgoCommandService {

    private static final int UMBRAL_INASISTENCIAS = 3;
    private static final String MOTIVO_INASISTENCIA = "INASISTENCIA";

    private final AlertaRiesgoRepository repository;

    public AlertaRiesgoCommandService(AlertaRiesgoRepository repository) {
        this.repository = repository;
    }

    public AlertaRiesgo crearAlertaManual(Long alumnoId, String motivo, String descripcion) {
        AlertaRiesgo alerta = AlertaRiesgo.builder()
                .alumnoId(alumnoId)
                .origen(OrigenAlerta.MANUAL)
                .motivo(motivo.trim().toUpperCase())
                .descripcion(descripcion != null ? descripcion.trim() : null)
                .estado(EstadoAlerta.ABIERTA)
                .build();

        return repository.save(alerta);
    }

    public Optional<AlertaRiesgo> evaluarAlertaAutomaticaPorInasistencias(Long alumnoId, int totalInasistencias) {
        if (totalInasistencias < UMBRAL_INASISTENCIAS) {
            return Optional.empty();
        }
        if (repository.existsByAlumnoIdAndMotivoAndEstado(alumnoId, MOTIVO_INASISTENCIA, EstadoAlerta.ABIERTA)) {
            return Optional.empty();
        }

        AlertaRiesgo alerta = AlertaRiesgo.builder()
                .alumnoId(alumnoId)
                .origen(OrigenAlerta.AUTOMATICA)
                .motivo(MOTIVO_INASISTENCIA)
                .descripcion("Alerta automática por acumular " + totalInasistencias + " inasistencias en el ciclo.")
                .estado(EstadoAlerta.ABIERTA)
                .build();

        return Optional.of(repository.save(alerta));
    }

    public AlertaRiesgo actualizarEstado(Long id, EstadoAlerta nuevoEstado) {
        AlertaRiesgo alerta = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Alerta no encontrada con id: " + id));
        alerta.setEstado(nuevoEstado);
        return repository.save(alerta);
    }
}