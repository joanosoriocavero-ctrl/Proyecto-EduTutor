package edu.upc.sistemas.edututor.scheduling.application.internal.outboundservices.acl;

import edu.upc.sistemas.edututor.academic.interfaces.acl.AcademicContextFacade;
import edu.upc.sistemas.edututor.academic.interfaces.acl.AlumnoInfo;
import edu.upc.sistemas.edututor.academic.interfaces.acl.CursoInfo;
import edu.upc.sistemas.edututor.academic.interfaces.acl.TutorInfo;
import edu.upc.sistemas.edututor.shared.domain.exceptions.ForbiddenException;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Acceso de scheduling a tutores, alumnos y cursos del contexto academic.
 */
@Service("schedulingExternalAcademicService")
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

    public Optional<Long> buscarAlumnoIdDelUsuario(Long usuarioId) {
        return academicContextFacade.fetchAlumnoByUsuarioId(usuarioId).map(AlumnoInfo::id);
    }

    public Optional<Long> buscarTutorIdDelUsuario(Long usuarioId) {
        return academicContextFacade.fetchTutorByUsuarioId(usuarioId).map(TutorInfo::id);
    }

    public Optional<TutorInfo> fetchTutor(Long tutorId) {
        return academicContextFacade.fetchTutorById(tutorId);
    }

    public Map<Long, TutorInfo> fetchTutores(Collection<Long> tutorIds) {
        return academicContextFacade.fetchTutoresByIds(tutorIds);
    }

    public List<TutorInfo> fetchTutoresActivosDelCurso(Long cursoId) {
        return academicContextFacade.fetchTutoresActivosByCursoId(cursoId);
    }

    public Optional<CursoInfo> fetchCurso(Long cursoId) {
        return academicContextFacade.fetchCursoById(cursoId);
    }

    public Map<Long, CursoInfo> fetchCursos(Collection<Long> cursoIds) {
        return academicContextFacade.fetchCursosByIds(cursoIds);
    }
}
