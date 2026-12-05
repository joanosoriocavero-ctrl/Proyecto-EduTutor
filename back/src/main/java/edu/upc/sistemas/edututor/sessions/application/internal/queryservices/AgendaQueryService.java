package edu.upc.sistemas.edututor.sessions.application.internal.queryservices;

import edu.upc.sistemas.edututor.academic.interfaces.acl.AlumnoInfo;
import edu.upc.sistemas.edututor.academic.interfaces.acl.CursoInfo;
import edu.upc.sistemas.edututor.scheduling.interfaces.acl.SesionInfo;
import edu.upc.sistemas.edututor.sessions.application.internal.commandservices.AsistenciaCommandService;
import edu.upc.sistemas.edututor.sessions.application.internal.outboundservices.acl.ExternalAcademicService;
import edu.upc.sistemas.edututor.sessions.application.internal.outboundservices.acl.ExternalSchedulingService;
import edu.upc.sistemas.edututor.sessions.domain.model.aggregates.Asistencia;
import edu.upc.sistemas.edututor.sessions.infrastructure.persistence.jpa.repositories.AsistenciaRepository;
import edu.upc.sistemas.edututor.shared.domain.exceptions.ForbiddenException;
import edu.upc.sistemas.edututor.shared.domain.exceptions.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * HU09 - Consultar agenda de sesiones del tutor.
 */
@Service
@Transactional(readOnly = true)
public class AgendaQueryService {

    /** Días que abarca la agenda cuando no se indica "hasta". */
    public static final int DIAS_POR_DEFECTO = 7;

    /**
     * Sesión de la agenda con datos del alumno y curso.
     *
     * @param asistencia             null si aún no se registra
     * @param puedeRegistrarAsistencia true si ya empezó, sigue RESERVADA y no tiene asistencia
     */
    public record SesionAgenda(SesionInfo sesion, AlumnoInfo alumno, CursoInfo curso, Asistencia asistencia,
                               boolean puedeRegistrarAsistencia) {}

    private final ExternalSchedulingService externalSchedulingService;
    private final ExternalAcademicService externalAcademicService;
    private final AsistenciaRepository asistenciaRepository;
    private final Clock clock;

    public AgendaQueryService(ExternalSchedulingService externalSchedulingService,
                              ExternalAcademicService externalAcademicService,
                              AsistenciaRepository asistenciaRepository, Clock clock) {
        this.externalSchedulingService = externalSchedulingService;
        this.externalAcademicService = externalAcademicService;
        this.asistenciaRepository = asistenciaRepository;
        this.clock = clock;
    }

    /**
     * @param estado null no filtra (RESERVADA, REALIZADA, NO_ASISTIO, CANCELADA, CANCELADA_TARDIA)
     */
    public List<SesionAgenda> findByTutor(Long tutorId, LocalDate desde, LocalDate hasta, String estado) {
        LocalDate inicio = desde != null ? desde : LocalDate.now(clock);
        LocalDate fin = hasta != null ? hasta : inicio.plusDays(DIAS_POR_DEFECTO);
        List<SesionInfo> sesiones = externalSchedulingService.sesionesDelTutor(tutorId, inicio, fin).stream()
                .filter(s -> estado == null || s.estado().equalsIgnoreCase(estado))
                .toList();
        return detallar(sesiones);
    }

    public SesionAgenda findByIdForTutor(Long sesionId, Long tutorId) {
        SesionInfo sesion = externalSchedulingService.getSesion(sesionId);
        if (!sesion.tutorId().equals(tutorId)) {
            throw new ForbiddenException("La sesión no pertenece a su agenda");
        }
        return detallar(List.of(sesion)).get(0);
    }

    public Asistencia findAsistencia(Long sesionId, Long tutorId) {
        findByIdForTutor(sesionId, tutorId);
        return asistenciaRepository.findBySesionId(sesionId)
                .orElseThrow(() -> new ResourceNotFoundException("La sesión aún no tiene asistencia registrada"));
    }

    private List<SesionAgenda> detallar(List<SesionInfo> sesiones) {
        if (sesiones.isEmpty()) {
            return List.of();
        }
        Map<Long, AlumnoInfo> alumnos = externalAcademicService.fetchAlumnos(
                sesiones.stream().map(SesionInfo::alumnoId).distinct().toList());
        Map<Long, CursoInfo> cursos = externalAcademicService.fetchCursos(
                sesiones.stream().map(SesionInfo::cursoId).distinct().toList());
        Map<Long, Asistencia> asistencias = asistenciaRepository.findBySesionIdIn(
                        sesiones.stream().map(SesionInfo::id).toList()).stream()
                .collect(Collectors.toMap(Asistencia::getSesionId, Function.identity()));
        LocalDateTime ahora = LocalDateTime.now(clock);
        return sesiones.stream().map(s -> {
            Asistencia asistencia = asistencias.get(s.id());
            boolean puedeRegistrar = asistencia == null && "RESERVADA".equals(s.estado())
                    && !ahora.isBefore(s.inicio())
                    && !ahora.isAfter(s.inicio().plusHours(AsistenciaCommandService.HORAS_PLAZO_REGISTRO));
            return new SesionAgenda(s, alumnos.get(s.alumnoId()), cursos.get(s.cursoId()), asistencia, puedeRegistrar);
        }).toList();
    }
}
