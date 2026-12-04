package edu.upc.sistemas.edututor.academic.application.internal.commandservices;

import edu.upc.sistemas.edututor.academic.domain.model.aggregates.Alumno;
import edu.upc.sistemas.edututor.academic.domain.model.aggregates.Tutor;
import edu.upc.sistemas.edututor.academic.infrastructure.persistence.jpa.repositories.AlumnoRepository;
import edu.upc.sistemas.edututor.academic.infrastructure.persistence.jpa.repositories.TutorRepository;
import edu.upc.sistemas.edututor.shared.domain.exceptions.ConflictException;
import edu.upc.sistemas.edututor.shared.domain.exceptions.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * HU02 - Crea y actualiza el perfil académico (alumno o tutor) de un usuario registrado en IAM.
 */
@Service
@Transactional
public class PerfilAcademicoCommandService {

    private final AlumnoRepository alumnoRepository;
    private final TutorRepository tutorRepository;

    public PerfilAcademicoCommandService(AlumnoRepository alumnoRepository, TutorRepository tutorRepository) {
        this.alumnoRepository = alumnoRepository;
        this.tutorRepository = tutorRepository;
    }

    public Alumno crearAlumno(Long usuarioId, String codigo, String carrera, int ciclo) {
        if (alumnoRepository.existsByCodigoIgnoreCase(codigo.trim())) {
            throw new ConflictException("Ya existe un alumno con el código " + codigo.trim().toUpperCase());
        }
        return alumnoRepository.save(new Alumno(usuarioId, codigo, carrera, ciclo));
    }

    public Alumno actualizarAlumno(Long usuarioId, String codigo, String carrera, int ciclo) {
        Alumno alumno = alumnoRepository.findByUsuarioId(usuarioId)
                .orElseThrow(() -> new ResourceNotFoundException("El usuario no tiene perfil de alumno"));
        if (alumnoRepository.existsByCodigoIgnoreCaseAndIdNot(codigo.trim(), alumno.getId())) {
            throw new ConflictException("Ya existe un alumno con el código " + codigo.trim().toUpperCase());
        }
        alumno.actualizar(codigo, carrera, ciclo);
        return alumno;
    }

    public Tutor crearTutor(Long usuarioId, String especialidad, Integer maxHorasSemana) {
        return tutorRepository.save(new Tutor(usuarioId, especialidad, maxHorasSemana));
    }

    public Tutor actualizarTutor(Long usuarioId, String especialidad, Integer maxHorasSemana) {
        Tutor tutor = tutorRepository.findByUsuarioId(usuarioId)
                .orElseThrow(() -> new ResourceNotFoundException("El usuario no tiene perfil de tutor"));
        tutor.actualizar(especialidad, maxHorasSemana);
        return tutor;
    }
}
