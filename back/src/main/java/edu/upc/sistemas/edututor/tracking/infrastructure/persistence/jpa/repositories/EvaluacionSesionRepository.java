package edu.upc.sistemas.edututor.tracking.infrastructure.persistence.jpa.repositories;

import edu.upc.sistemas.edututor.tracking.domain.model.aggregates.EvaluacionSesion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface EvaluacionSesionRepository extends JpaRepository<EvaluacionSesion, Long> {

    Optional<EvaluacionSesion> findBySesionId(Long sesionId);

    boolean existsBySesionId(Long sesionId);
}