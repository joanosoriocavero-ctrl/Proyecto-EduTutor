package edu.upc.sistemas.edututor.tracking.application.internal.queryservices;

import edu.upc.sistemas.edututor.tracking.domain.model.aggregates.AlertaRiesgo;
import edu.upc.sistemas.edututor.tracking.domain.model.valueobjects.EstadoAlerta;
import edu.upc.sistemas.edututor.tracking.infrastructure.persistence.jpa.repositories.AlertaRiesgoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class AlertaRiesgoQueryService {

    private final AlertaRiesgoRepository repository;

    public AlertaRiesgoQueryService(AlertaRiesgoRepository repository) {
        this.repository = repository;
    }

    public List<AlertaRiesgo> listar(EstadoAlerta estado) {
        return (estado != null)
                ? repository.findByEstadoOrderByCreatedAtDesc(estado)
                : repository.findAll();
    }

    public List<AlertaRiesgo> listarPorAlumno(Long alumnoId) {
        return repository.findByAlumnoIdOrderByCreatedAtDesc(alumnoId);
    }
}