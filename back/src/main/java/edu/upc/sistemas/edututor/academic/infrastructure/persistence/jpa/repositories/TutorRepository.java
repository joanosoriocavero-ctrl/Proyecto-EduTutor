package edu.upc.sistemas.edututor.academic.infrastructure.persistence.jpa.repositories;

import edu.upc.sistemas.edututor.academic.domain.model.aggregates.Tutor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TutorRepository extends JpaRepository<Tutor, Long> {

    Optional<Tutor> findByUsuarioId(Long usuarioId);

    @Query("select distinct t from Tutor t join t.cursoIds c where c = :cursoId")
    List<Tutor> findByCursoId(@Param("cursoId") Long cursoId);
}
