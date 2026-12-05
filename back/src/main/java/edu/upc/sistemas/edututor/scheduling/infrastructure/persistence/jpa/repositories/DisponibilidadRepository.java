package edu.upc.sistemas.edututor.scheduling.infrastructure.persistence.jpa.repositories;

import edu.upc.sistemas.edututor.scheduling.domain.model.aggregates.Disponibilidad;
import edu.upc.sistemas.edututor.scheduling.domain.model.valueobjects.EstadoDisponibilidad;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

@Repository
public interface DisponibilidadRepository extends JpaRepository<Disponibilidad, Long> {

    List<Disponibilidad> findByTutorIdAndFechaBetweenAndEstadoNot(Long tutorId, LocalDate desde, LocalDate hasta,
                                                                  EstadoDisponibilidad estado);

    List<Disponibilidad> findByTutorIdAndFechaBetweenOrderByFechaAscHoraInicioAsc(Long tutorId, LocalDate desde,
                                                                                  LocalDate hasta);

    List<Disponibilidad> findByTutorIdInAndEstadoAndFechaBetweenOrderByFechaAscHoraInicioAsc(
            Collection<Long> tutorIds, EstadoDisponibilidad estado, LocalDate desde, LocalDate hasta);

    List<Disponibilidad> findByFechaBetween(LocalDate desde, LocalDate hasta);

    List<Disponibilidad> findByTutorIdAndFechaGreaterThanEqual(Long tutorId, LocalDate fecha);
}
