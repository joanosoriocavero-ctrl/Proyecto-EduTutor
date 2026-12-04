package edu.upc.sistemas.edututor.scheduling.application.internal.queryservices;

import edu.upc.sistemas.edututor.academic.interfaces.acl.CursoInfo;
import edu.upc.sistemas.edututor.academic.interfaces.acl.TutorInfo;
import edu.upc.sistemas.edututor.scheduling.application.internal.outboundservices.acl.ExternalAcademicService;
import edu.upc.sistemas.edututor.scheduling.domain.model.aggregates.Disponibilidad;
import edu.upc.sistemas.edututor.scheduling.domain.model.aggregates.SesionTutoria;
import edu.upc.sistemas.edututor.scheduling.domain.model.valueobjects.EstadoSesion;
import edu.upc.sistemas.edututor.scheduling.infrastructure.persistence.jpa.repositories.DisponibilidadRepository;
import edu.upc.sistemas.edututor.scheduling.infrastructure.persistence.jpa.repositories.SesionTutoriaRepository;
import edu.upc.sistemas.edututor.shared.domain.exceptions.ForbiddenException;
import edu.upc.sistemas.edututor.shared.domain.exceptions.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class ReservaQueryService {

    /** Reserva con el horario, el tutor y el curso. */
    public record ReservaDetalle(SesionTutoria sesion, Disponibilidad disponibilidad, TutorInfo tutor, CursoInfo curso) {}

    private final SesionTutoriaRepository sesionRepository;
    private final DisponibilidadRepository disponibilidadRepository;
    private final ExternalAcademicService externalAcademicService;

    public ReservaQueryService(SesionTutoriaRepository sesionRepository,
                               DisponibilidadRepository disponibilidadRepository,
                               ExternalAcademicService externalAcademicService) {
        this.sesionRepository = sesionRepository;
        this.disponibilidadRepository = disponibilidadRepository;
        this.externalAcademicService = externalAcademicService;
    }

    /** Reservas del alumno, de la más próxima a la más lejana. @param estado null no filtra */
    public List<ReservaDetalle> findByAlumno(Long alumnoId, EstadoSesion estado) {
        List<SesionTutoria> sesiones = sesionRepository.findByAlumnoIdOrderByCreatedAtDesc(alumnoId).stream()
                .filter(s -> estado == null || s.getEstado() == estado)
                .toList();
        return detallar(sesiones).stream()
                .sorted(Comparator.comparing((ReservaDetalle r) -> r.disponibilidad().inicio()))
                .toList();
    }

    public ReservaDetalle findByIdForAlumno(Long sesionId, Long alumnoId) {
        SesionTutoria sesion = sesionRepository.findById(sesionId)
                .orElseThrow(() -> new ResourceNotFoundException("Reserva no encontrada"));
        if (!sesion.getAlumnoId().equals(alumnoId)) {
            throw new ForbiddenException("La reserva no le pertenece");
        }
        return detallar(List.of(sesion)).get(0);
    }

    private List<ReservaDetalle> detallar(List<SesionTutoria> sesiones) {
        Map<Long, Disponibilidad> disponibilidades = disponibilidadRepository.findAllById(
                        sesiones.stream().map(SesionTutoria::getDisponibilidadId).toList()).stream()
                .collect(Collectors.toMap(Disponibilidad::getId, Function.identity()));
        Map<Long, TutorInfo> tutores = externalAcademicService.fetchTutores(
                disponibilidades.values().stream().map(Disponibilidad::getTutorId).distinct().toList());
        Map<Long, CursoInfo> cursos = externalAcademicService.fetchCursos(
                sesiones.stream().map(SesionTutoria::getCursoId).distinct().toList());
        return sesiones.stream().map(s -> {
            Disponibilidad d = disponibilidades.get(s.getDisponibilidadId());
            return new ReservaDetalle(s, d, tutores.get(d.getTutorId()), cursos.get(s.getCursoId()));
        }).toList();
    }
}
