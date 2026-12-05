package edu.upc.sistemas.edututor.tracking.application.internal.commandservices;

import edu.upc.sistemas.edututor.shared.domain.exceptions.ConflictException;
import edu.upc.sistemas.edututor.shared.domain.exceptions.ResourceNotFoundException;
import edu.upc.sistemas.edututor.tracking.domain.model.aggregates.EvaluacionSesion;
import edu.upc.sistemas.edututor.tracking.infrastructure.persistence.jpa.repositories.EvaluacionSesionRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class EvaluacionSesionCommandService {

    private final EvaluacionSesionRepository repository;
    private final JdbcTemplate jdbcTemplate;

    public EvaluacionSesionCommandService(EvaluacionSesionRepository repository, JdbcTemplate jdbcTemplate) {
        this.repository = repository;
        this.jdbcTemplate = jdbcTemplate;
    }

    public EvaluacionSesion registrarEvaluacion(Long sesionId, Short puntuacion, String comentario) {
        if (puntuacion == null || puntuacion < 1 || puntuacion > 5) {
            throw new IllegalArgumentException("La puntuación debe estar entre 1 y 5.");
        }

        Integer countSesion = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM sesion_tutoria WHERE id = ?",
                Integer.class,
                sesionId
        );
        if (countSesion == null || countSesion == 0) {
            throw new ResourceNotFoundException("No existe la sesión de tutoría con id: " + sesionId);
        }

        if (repository.existsBySesionId(sesionId)) {
            throw new ConflictException("Ya existe una evaluación registrada para la sesión con id: " + sesionId);
        }

        EvaluacionSesion evaluacion = EvaluacionSesion.builder()
                .sesionId(sesionId)
                .puntuacion(puntuacion)
                .comentario(comentario != null && !comentario.isBlank() ? comentario.trim() : null)
                .build();

        return repository.save(evaluacion);
    }

    public EvaluacionSesion obtenerPorSesionId(Long sesionId) {
        return repository.findBySesionId(sesionId)
                .orElseThrow(() -> new ResourceNotFoundException("Evaluación no encontrada para la sesión con id: " + sesionId));
    }
}