package edu.upc.sistemas.edututor.tracking.infrastructure.persistence.jpa.repositories;

import edu.upc.sistemas.edututor.tracking.domain.model.aggregates.AlertaRiesgo;
import edu.upc.sistemas.edututor.tracking.domain.model.valueobjects.EstadoAlerta;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AlertaRiesgoRepository extends JpaRepository<AlertaRiesgo, Long> {

    List<AlertaRiesgo> findByAlumnoIdOrderByCreatedAtDesc(Long alumnoId);

    List<AlertaRiesgo> findByEstadoOrderByCreatedAtDesc(EstadoAlerta estado);

    boolean existsByAlumnoIdAndMotivoAndEstado(Long alumnoId, String motivo, EstadoAlerta estado);
}