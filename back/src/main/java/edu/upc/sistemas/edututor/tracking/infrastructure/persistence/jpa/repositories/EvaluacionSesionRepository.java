package edu.upc.sistemas.edututor.tracking.infrastructure.persistence.jpa.repositories;

import edu.upc.sistemas.edututor.tracking.domain.model.aggregates.EvaluacionSesion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface EvaluacionSesionRepository extends JpaRepository<EvaluacionSesion, Long> {

    Optional<EvaluacionSesion> findBySesionId(Long sesionId);

    boolean existsBySesionId(Long sesionId);

    List<EvaluacionSesion> findBySesionIdIn(Collection<Long> sesionIds);
}
