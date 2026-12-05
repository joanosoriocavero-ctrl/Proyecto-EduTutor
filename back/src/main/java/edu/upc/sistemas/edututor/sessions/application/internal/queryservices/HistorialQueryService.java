package edu.upc.sistemas.edututor.sessions.application.internal.queryservices;

import edu.upc.sistemas.edututor.academic.interfaces.acl.AlumnoInfo;
import edu.upc.sistemas.edututor.academic.interfaces.acl.CursoInfo;
import edu.upc.sistemas.edututor.academic.interfaces.acl.TutorInfo;
import edu.upc.sistemas.edututor.scheduling.interfaces.acl.SesionInfo;
import edu.upc.sistemas.edututor.sessions.application.internal.outboundservices.acl.ExternalAcademicService;
import edu.upc.sistemas.edututor.sessions.application.internal.outboundservices.acl.ExternalSchedulingService;
import edu.upc.sistemas.edututor.sessions.domain.model.aggregates.Asistencia;
import edu.upc.sistemas.edututor.sessions.domain.model.aggregates.Observacion;
import edu.upc.sistemas.edututor.sessions.infrastructure.persistence.jpa.repositories.AsistenciaRepository;
import edu.upc.sistemas.edututor.sessions.infrastructure.persistence.jpa.repositories.ObservacionRepository;
import edu.upc.sistemas.edututor.shared.domain.exceptions.ForbiddenException;
import edu.upc.sistemas.edututor.shared.domain.exceptions.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * HU12 - Historial de tutorías del alumno. HU11 - Consulta de observaciones de una sesión.
 */
@Service
@Transactional(readOnly = true)
public class HistorialQueryService {

    /** Quién consulta: el rol decide qué historiales puede ver. */
    public record Solicitante(String rol, Long alumnoId, Long tutorId) {
        public static Solicitante alumno(Long alumnoId) { return new Solicitante("ALUMNO", alumnoId, null); }
        public static Solicitante tutor(Long tutorId) { return new Solicitante("TUTOR", null, tutorId); }
        public static Solicitante coordinador() { return new Solicitante("COORDINADOR", null, null); }
    }

    public record SesionHistorial(SesionInfo sesion, TutorInfo tutor, CursoInfo curso, Asistencia asistencia,
                                  List<Observacion> observaciones) {}

    public record Historial(AlumnoInfo alumno, List<SesionHistorial> sesiones) {}

    private final ExternalSchedulingService externalSchedulingService;
    private final ExternalAcademicService externalAcademicService;
    private final AsistenciaRepository asistenciaRepository;
    private final ObservacionRepository observacionRepository;

    public HistorialQueryService(ExternalSchedulingService externalSchedulingService,
                                 ExternalAcademicService externalAcademicService,
                                 AsistenciaRepository asistenciaRepository,
                                 ObservacionRepository observacionRepository) {
        this.externalSchedulingService = externalSchedulingService;
        this.externalAcademicService = externalAcademicService;
        this.asistenciaRepository = asistenciaRepository;
        this.observacionRepository = observacionRepository;
    }

    /**
     * Sesiones del alumno de la más reciente a la más antigua. Un alumno solo ve el suyo; un tutor,
     * el de alumnos que atendió; el coordinador, cualquiera.
     */
    public Historial findByAlumno(Long alumnoId, Solicitante solicitante) {
        AlumnoInfo alumno = externalAcademicService.fetchAlumno(alumnoId)
                .orElseThrow(() -> new ResourceNotFoundException("Alumno no encontrado"));
        if ("ALUMNO".equals(solicitante.rol()) && !alumnoId.equals(solicitante.alumnoId())) {
            throw new ForbiddenException("Solo puede consultar su propio historial");
        }
        List<SesionInfo> sesiones = externalSchedulingService.sesionesDelAlumno(alumnoId);
        if ("TUTOR".equals(solicitante.rol())
                && sesiones.stream().noneMatch(s -> s.tutorId().equals(solicitante.tutorId()))) {
            throw new ForbiddenException("Solo puede consultar el historial de alumnos que atendió");
        }
        return new Historial(alumno, detallar(sesiones));
    }

    /** Observaciones de una sesión de la agenda del tutor. */
    public List<Observacion> findObservaciones(Long sesionId, Long tutorId) {
        SesionInfo sesion = externalSchedulingService.getSesion(sesionId);
        if (!sesion.tutorId().equals(tutorId)) {
            throw new ForbiddenException("La sesión no pertenece a su agenda");
        }
        return observacionRepository.findBySesionIdOrderByCreatedAtAsc(sesionId);
    }

    private List<SesionHistorial> detallar(List<SesionInfo> sesiones) {
        if (sesiones.isEmpty()) {
            return List.of();
        }
        List<Long> ids = sesiones.stream().map(SesionInfo::id).toList();
        Map<Long, TutorInfo> tutores = externalAcademicService.fetchTutores(
                sesiones.stream().map(SesionInfo::tutorId).distinct().toList());
        Map<Long, CursoInfo> cursos = externalAcademicService.fetchCursos(
                sesiones.stream().map(SesionInfo::cursoId).distinct().toList());
        Map<Long, Asistencia> asistencias = asistenciaRepository.findBySesionIdIn(ids).stream()
                .collect(Collectors.toMap(Asistencia::getSesionId, Function.identity()));
        Map<Long, List<Observacion>> observaciones = observacionRepository.findBySesionIdInOrderByCreatedAtAsc(ids)
                .stream().collect(Collectors.groupingBy(Observacion::getSesionId));
        return sesiones.stream().map(s -> new SesionHistorial(s, tutores.get(s.tutorId()), cursos.get(s.cursoId()),
                asistencias.get(s.id()), observaciones.getOrDefault(s.id(), List.of()))).toList();
    }
}
