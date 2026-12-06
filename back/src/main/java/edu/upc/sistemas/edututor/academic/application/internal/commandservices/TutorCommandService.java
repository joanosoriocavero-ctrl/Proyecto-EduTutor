package edu.upc.sistemas.edututor.academic.application.internal.commandservices;

import edu.upc.sistemas.edututor.academic.domain.model.aggregates.Curso;
import edu.upc.sistemas.edututor.academic.domain.model.aggregates.Tutor;
import edu.upc.sistemas.edututor.academic.infrastructure.persistence.jpa.repositories.CursoRepository;
import edu.upc.sistemas.edututor.academic.infrastructure.persistence.jpa.repositories.TutorRepository;
import edu.upc.sistemas.edututor.shared.domain.exceptions.BusinessRuleException;
import edu.upc.sistemas.edututor.shared.domain.exceptions.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * HU03 - Asignar a cada tutor los cursos que puede dictar.
 */
@Service
@Transactional
public class TutorCommandService {

    private final TutorRepository tutorRepository;
    private final CursoRepository cursoRepository;

    public TutorCommandService(TutorRepository tutorRepository, CursoRepository cursoRepository) {
        this.tutorRepository = tutorRepository;
        this.cursoRepository = cursoRepository;
    }

    public Tutor asignarCursos(Long tutorId, Set<Long> cursoIds) {
        Tutor tutor = buscarTutor(tutorId);
        List<Curso> cursos = cursoRepository.findAllById(cursoIds);
        if (cursos.size() != cursoIds.size()) {
            throw new ResourceNotFoundException("Uno o más cursos no existen");
        }
        String inactivos = cursos.stream().filter(c -> !c.isActivo())
                .map(Curso::getCodigo).collect(Collectors.joining(", "));
        if (!inactivos.isEmpty()) {
            throw new BusinessRuleException("No se pueden asignar cursos inactivos: " + inactivos);
        }
        tutor.asignarCursos(cursoIds);
        return tutor;
    }

    public Tutor asignarCurso(Long tutorId, Long cursoId) {
        Tutor tutor = buscarTutor(tutorId);
        Curso curso = cursoRepository.findById(cursoId)
                .orElseThrow(() -> new ResourceNotFoundException("Curso no encontrado"));
        if (!curso.isActivo()) {
            throw new BusinessRuleException("No se pueden asignar cursos inactivos: " + curso.getCodigo());
        }
        tutor.asignarCurso(cursoId);
        return tutor;
    }

    public Tutor retirarCurso(Long tutorId, Long cursoId) {
        Tutor tutor = buscarTutor(tutorId);
        tutor.retirarCurso(cursoId);
        return tutor;
    }

    private Tutor buscarTutor(Long tutorId) {
        return tutorRepository.findById(tutorId)
                .orElseThrow(() -> new ResourceNotFoundException("Tutor no encontrado"));
    }
}
