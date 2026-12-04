package edu.upc.sistemas.edututor.academic.infrastructure.persistence.jpa.repositories;

import edu.upc.sistemas.edututor.academic.domain.model.aggregates.Curso;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CursoRepository extends JpaRepository<Curso, Long> {

    boolean existsByCodigoIgnoreCase(String codigo);

    boolean existsByCodigoIgnoreCaseAndIdNot(String codigo, Long id);

    List<Curso> findAllByOrderByNombreAsc();

    List<Curso> findByActivoOrderByNombreAsc(boolean activo);
}
