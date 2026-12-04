package edu.upc.sistemas.edututor.iam.application.internal.outboundservices.acl;

import edu.upc.sistemas.edututor.academic.interfaces.acl.AcademicContextFacade;
import edu.upc.sistemas.edututor.academic.interfaces.acl.AlumnoInfo;
import edu.upc.sistemas.edututor.academic.interfaces.acl.TutorInfo;
import edu.upc.sistemas.edututor.iam.domain.model.commands.DatosAlumno;
import edu.upc.sistemas.edututor.iam.domain.model.commands.DatosTutor;
import org.springframework.stereotype.Service;

import java.util.Optional;

/**
 * Acceso de IAM al perfil académico (alumno / tutor) de cada usuario.
 */
@Service
public class ExternalAcademicService {

    private final AcademicContextFacade academicContextFacade;

    public ExternalAcademicService(AcademicContextFacade academicContextFacade) {
        this.academicContextFacade = academicContextFacade;
    }

    public void crearAlumno(Long usuarioId, DatosAlumno d) {
        academicContextFacade.createAlumno(usuarioId, d.codigo(), d.carrera(), d.ciclo());
    }

    public void actualizarAlumno(Long usuarioId, DatosAlumno d) {
        academicContextFacade.updateAlumno(usuarioId, d.codigo(), d.carrera(), d.ciclo());
    }

    public void crearTutor(Long usuarioId, DatosTutor d) {
        academicContextFacade.createTutor(usuarioId, d.especialidad(), d.maxHorasSemana());
    }

    public void actualizarTutor(Long usuarioId, DatosTutor d) {
        academicContextFacade.updateTutor(usuarioId, d.especialidad(), d.maxHorasSemana());
    }

    public Optional<AlumnoInfo> fetchAlumno(Long usuarioId) {
        return academicContextFacade.fetchAlumnoByUsuarioId(usuarioId);
    }

    public Optional<TutorInfo> fetchTutor(Long usuarioId) {
        return academicContextFacade.fetchTutorByUsuarioId(usuarioId);
    }
}
