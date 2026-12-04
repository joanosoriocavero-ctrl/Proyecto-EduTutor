package edu.upc.sistemas.edututor.scheduling.infrastructure.persistence.jpa.repositories;

import edu.upc.sistemas.edututor.scheduling.domain.model.aggregates.SesionTutoria;
import edu.upc.sistemas.edututor.scheduling.domain.model.valueobjects.EstadoSesion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Collection;
import java.util.List;

@Repository
public interface SesionTutoriaRepository extends JpaRepository<SesionTutoria, Long> {

    List<SesionTutoria> findByAlumnoIdOrderByCreatedAtDesc(Long alumnoId);

    List<SesionTutoria> findByDisponibilidadIdIn(Collection<Long> disponibilidadIds);

    /** ¿El alumno ya tiene una sesión reservada que se cruza con ese horario? */
    @Query("""
            select count(s) > 0 from SesionTutoria s, Disponibilidad d
            where s.disponibilidadId = d.id
              and s.alumnoId = :alumnoId
              and s.estado = :estado
              and d.fecha = :fecha
              and d.horaInicio < :horaFin
              and d.horaFin > :horaInicio
            """)
    boolean existeCruce(@Param("alumnoId") Long alumnoId, @Param("estado") EstadoSesion estado,
                        @Param("fecha") LocalDate fecha, @Param("horaInicio") LocalTime horaInicio,
                        @Param("horaFin") LocalTime horaFin);
}
