package edu.upc.sistemas.edututor.academic.application.internal.commandservices;

import edu.upc.sistemas.edututor.academic.domain.model.aggregates.Curso;
import edu.upc.sistemas.edututor.academic.domain.model.commands.CreateCursoCommand;
import edu.upc.sistemas.edututor.academic.domain.model.commands.UpdateCursoCommand;
import edu.upc.sistemas.edututor.academic.infrastructure.persistence.jpa.repositories.CursoRepository;
import edu.upc.sistemas.edututor.shared.domain.exceptions.ConflictException;
import edu.upc.sistemas.edututor.shared.domain.exceptions.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * HU04 - Gestionar cursos.
 */
@Service
@Transactional
public class CursoCommandService {

    private final CursoRepository cursoRepository;

    public CursoCommandService(CursoRepository cursoRepository) {
        this.cursoRepository = cursoRepository;
    }

    public Curso handle(CreateCursoCommand command) {
        if (cursoRepository.existsByCodigoIgnoreCase(command.codigo().trim())) {
            throw new ConflictException("Ya existe un curso con el código " + command.codigo().trim().toUpperCase());
        }
        return cursoRepository.save(new Curso(command.codigo(), command.nombre(), command.descripcion()));
    }

    public Curso handle(UpdateCursoCommand command) {
        Curso curso = getCurso(command.cursoId());
        if (cursoRepository.existsByCodigoIgnoreCaseAndIdNot(command.codigo().trim(), curso.getId())) {
            throw new ConflictException("Ya existe un curso con el código " + command.codigo().trim().toUpperCase());
        }
        curso.actualizar(command.codigo(), command.nombre(), command.descripcion());
        return curso;
    }

    public Curso cambiarEstado(Long cursoId, boolean activo) {
        Curso curso = getCurso(cursoId);
        if (activo) {
            curso.activar();
        } else {
            curso.desactivar();
        }
        return curso;
    }

    private Curso getCurso(Long cursoId) {
        return cursoRepository.findById(cursoId)
                .orElseThrow(() -> new ResourceNotFoundException("Curso no encontrado"));
    }
}
