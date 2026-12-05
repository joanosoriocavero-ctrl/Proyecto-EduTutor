package edu.upc.sistemas.edututor.sessions.infrastructure.persistence.jpa.repositories;

import edu.upc.sistemas.edututor.sessions.domain.model.aggregates.Observacion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface ObservacionRepository extends JpaRepository<Observacion, Long> {

    List<Observacion> findBySesionIdOrderByCreatedAtAsc(Long sesionId);

    List<Observacion> findBySesionIdInOrderByCreatedAtAsc(Collection<Long> sesionIds);
}
