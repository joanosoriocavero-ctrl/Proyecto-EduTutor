package edu.upc.sistemas.edututor.sessions.application.internal.outboundservices.acl;

import edu.upc.sistemas.edututor.academic.interfaces.acl.AcademicContextFacade;
import edu.upc.sistemas.edututor.academic.interfaces.acl.AlumnoInfo;
import edu.upc.sistemas.edututor.academic.interfaces.acl.CursoInfo;
import edu.upc.sistemas.edututor.academic.interfaces.acl.TutorInfo;
import edu.upc.sistemas.edututor.shared.domain.exceptions.ForbiddenException;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.Map;

/**
 * Acceso de sessions a alumnos, tutores y cursos del contexto academic.
 */
@Service("sessionsExternalAcademicService")
public class ExternalAcademicService {

    private final AcademicContextFacade academicContextFacade;

    public ExternalAcademicService(AcademicContextFacade academicContextFacade) {
        this.academicContextFacade = academicContextFacade;
    }

    public Long tutorIdDelUsuario(Long usuarioId) {
        return academicContextFacade.fetchTutorByUsuarioId(usuarioId).map(TutorInfo::id)
                .orElseThrow(() -> new ForbiddenException("El usuario no tiene perfil de tutor"));
    }

    public Long alumnoIdDelUsuario(Long usuarioId) {
        return academicContextFacade.fetchAlumnoByUsuarioId(usuarioId).map(AlumnoInfo::id)
                .orElseThrow(() -> new ForbiddenException("El usuario no tiene perfil de alumno"));
    }

    public java.util.Optional<AlumnoInfo> fetchAlumno(Long alumnoId) {
        return academicContextFacade.fetchAlumnoById(alumnoId);
    }

    public Map<Long, TutorInfo> fetchTutores(Collection<Long> tutorIds) {
        return academicContextFacade.fetchTutoresByIds(tutorIds);
    }

    public Map<Long, AlumnoInfo> fetchAlumnos(Collection<Long> alumnoIds) {
        return academicContextFacade.fetchAlumnosByIds(alumnoIds);
    }

    public Map<Long, CursoInfo> fetchCursos(Collection<Long> cursoIds) {
        return academicContextFacade.fetchCursosByIds(cursoIds);
    }
}
