package edu.upc.sistemas.edututor.sessions.infrastructure.persistence.jpa.repositories;

import edu.upc.sistemas.edututor.sessions.domain.model.aggregates.Asistencia;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface AsistenciaRepository extends JpaRepository<Asistencia, Long> {

    Optional<Asistencia> findBySesionId(Long sesionId);

    boolean existsBySesionId(Long sesionId);

    List<Asistencia> findBySesionIdIn(Collection<Long> sesionIds);
}
