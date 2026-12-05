package edu.upc.sistemas.edututor.tracking.infrastructure.persistence.jpa.repositories;

import edu.upc.sistemas.edututor.tracking.domain.model.aggregates.AlertaRiesgo;
import edu.upc.sistemas.edututor.tracking.domain.model.valueobjects.EstadoAlerta;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface AlertaRiesgoRepository extends JpaRepository<AlertaRiesgo, Long> {

    /** HU14: filtros opcionales (null no filtra), de la más reciente a la más antigua. */
    @Query("""
            select a from AlertaRiesgo a
            where (:estado is null or a.estado = :estado)
              and (:motivo is null or a.motivo = :motivo)
              and (:alumnoId is null or a.alumnoId = :alumnoId)
            order by a.createdAt desc, a.id desc
            """)
    Page<AlertaRiesgo> buscar(@Param("estado") EstadoAlerta estado, @Param("motivo") String motivo,
                              @Param("alumnoId") Long alumnoId, Pageable pageable);

    boolean existsByAlumnoIdAndMotivoAndEstadoIn(Long alumnoId, String motivo, Collection<EstadoAlerta> estados);

    List<AlertaRiesgo> findByEstadoIn(Collection<EstadoAlerta> estados);

    long countByEstadoIn(Collection<EstadoAlerta> estados);
}
