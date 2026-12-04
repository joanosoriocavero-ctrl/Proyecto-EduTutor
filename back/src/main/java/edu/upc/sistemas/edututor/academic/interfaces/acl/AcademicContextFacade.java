package edu.upc.sistemas.edututor.academic.interfaces.acl;

import edu.upc.sistemas.edututor.academic.application.internal.commandservices.PerfilAcademicoCommandService;
import edu.upc.sistemas.edututor.academic.application.internal.outboundservices.acl.ExternalIamService;
import edu.upc.sistemas.edututor.academic.application.internal.queryservices.TutorQueryService;
import edu.upc.sistemas.edututor.academic.application.internal.queryservices.TutorQueryService.TutorConUsuario;
import edu.upc.sistemas.edututor.academic.domain.model.aggregates.Alumno;
import edu.upc.sistemas.edututor.academic.domain.model.aggregates.Curso;
import edu.upc.sistemas.edututor.academic.infrastructure.persistence.jpa.repositories.AlumnoRepository;
import edu.upc.sistemas.edututor.academic.infrastructure.persistence.jpa.repositories.CursoRepository;
import edu.upc.sistemas.edututor.academic.infrastructure.persistence.jpa.repositories.TutorRepository;
import edu.upc.sistemas.edututor.iam.interfaces.acl.UsuarioInfo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Punto de entrada de academic para otros bounded contexts (Anti-Corruption Layer).
 */
@Service
@Transactional(readOnly = true)
public class AcademicContextFacade {

    private final PerfilAcademicoCommandService perfilCommandService;
    private final TutorQueryService tutorQueryService;
    private final AlumnoRepository alumnoRepository;
    private final TutorRepository tutorRepository;
    private final CursoRepository cursoRepository;
    private final ExternalIamService externalIamService;

    public AcademicContextFacade(PerfilAcademicoCommandService perfilCommandService,
                                 TutorQueryService tutorQueryService,
                                 AlumnoRepository alumnoRepository,
                                 TutorRepository tutorRepository,
                                 CursoRepository cursoRepository,
                                 ExternalIamService externalIamService) {
        this.perfilCommandService = perfilCommandService;
        this.tutorQueryService = tutorQueryService;
        this.alumnoRepository = alumnoRepository;
        this.tutorRepository = tutorRepository;
        this.cursoRepository = cursoRepository;
        this.externalIamService = externalIamService;
    }

    // ---------- Comandos (usados por IAM al registrar o editar usuarios) ----------

    @Transactional
    public Long createAlumno(Long usuarioId, String codigo, String carrera, int ciclo) {
        return perfilCommandService.crearAlumno(usuarioId, codigo, carrera, ciclo).getId();
    }

    @Transactional
    public void updateAlumno(Long usuarioId, String codigo, String carrera, int ciclo) {
        perfilCommandService.actualizarAlumno(usuarioId, codigo, carrera, ciclo);
    }

    @Transactional
    public Long createTutor(Long usuarioId, String especialidad, Integer maxHorasSemana) {
        return perfilCommandService.crearTutor(usuarioId, especialidad, maxHorasSemana).getId();
    }

    @Transactional
    public void updateTutor(Long usuarioId, String especialidad, Integer maxHorasSemana) {
        perfilCommandService.actualizarTutor(usuarioId, especialidad, maxHorasSemana);
    }

    // ---------- Consultas ----------

    public Optional<AlumnoInfo> fetchAlumnoByUsuarioId(Long usuarioId) {
        return alumnoRepository.findByUsuarioId(usuarioId).flatMap(a -> toAlumnoInfos(List.of(a)).stream().findFirst());
    }

    public Optional<AlumnoInfo> fetchAlumnoById(Long alumnoId) {
        return alumnoRepository.findById(alumnoId).flatMap(a -> toAlumnoInfos(List.of(a)).stream().findFirst());
    }

    public Map<Long, AlumnoInfo> fetchAlumnosByIds(Collection<Long> alumnoIds) {
        return toAlumnoInfos(alumnoRepository.findAllById(alumnoIds)).stream()
                .collect(Collectors.toMap(AlumnoInfo::id, Function.identity()));
    }

    public Optional<TutorInfo> fetchTutorByUsuarioId(Long usuarioId) {
        return tutorRepository.findByUsuarioId(usuarioId).map(t -> tutorQueryService.findById(t.getId()))
                .map(AcademicContextFacade::toTutorInfo);
    }

    public Optional<TutorInfo> fetchTutorById(Long tutorId) {
        return fetchTutoresByIds(List.of(tutorId)).values().stream().findFirst();
    }

    public Map<Long, TutorInfo> fetchTutoresByIds(Collection<Long> tutorIds) {
        return tutorQueryService.findByIds(tutorIds).stream()
                .map(AcademicContextFacade::toTutorInfo)
                .collect(Collectors.toMap(TutorInfo::id, Function.identity()));
    }

    /** Tutores activos que dictan el curso. */
    public List<TutorInfo> fetchTutoresActivosByCursoId(Long cursoId) {
        return tutorQueryService.findAll(cursoId, true).stream().map(AcademicContextFacade::toTutorInfo).toList();
    }

    public Optional<CursoInfo> fetchCursoById(Long cursoId) {
        return cursoRepository.findById(cursoId).map(AcademicContextFacade::toCursoInfo);
    }

    public Map<Long, CursoInfo> fetchCursosByIds(Collection<Long> cursoIds) {
        return cursoRepository.findAllById(cursoIds).stream()
                .map(AcademicContextFacade::toCursoInfo)
                .collect(Collectors.toMap(CursoInfo::id, Function.identity()));
    }

    // ---------- Conversión ----------

    private List<AlumnoInfo> toAlumnoInfos(List<Alumno> alumnos) {
        Map<Long, UsuarioInfo> usuarios = externalIamService.fetchUsuarios(
                alumnos.stream().map(Alumno::getUsuarioId).toList());
        return alumnos.stream()
                .filter(a -> usuarios.containsKey(a.getUsuarioId()))
                .map(a -> {
                    UsuarioInfo u = usuarios.get(a.getUsuarioId());
                    return new AlumnoInfo(a.getId(), a.getUsuarioId(), a.getCodigo(), u.nombreCompleto(), u.email(),
                            a.getCarrera(), a.getCiclo(), u.activo());
                })
                .toList();
    }

    private static TutorInfo toTutorInfo(TutorConUsuario t) {
        return new TutorInfo(t.tutor().getId(), t.tutor().getUsuarioId(), t.usuario().nombreCompleto(),
                t.usuario().email(), t.tutor().getEspecialidad(), t.tutor().getMaxHorasSemana(),
                t.usuario().activo(), Set.copyOf(t.tutor().getCursoIds()));
    }

    private static CursoInfo toCursoInfo(Curso c) {
        return new CursoInfo(c.getId(), c.getCodigo(), c.getNombre(), c.isActivo());
    }
}
