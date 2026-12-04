package edu.upc.sistemas.edututor.scheduling.application.internal.queryservices;

import edu.upc.sistemas.edututor.academic.interfaces.acl.TutorInfo;
import edu.upc.sistemas.edututor.scheduling.application.internal.outboundservices.acl.ExternalAcademicService;
import edu.upc.sistemas.edututor.scheduling.domain.model.aggregates.Disponibilidad;
import edu.upc.sistemas.edututor.scheduling.domain.model.valueobjects.EstadoDisponibilidad;
import edu.upc.sistemas.edututor.scheduling.domain.model.valueobjects.Modalidad;
import edu.upc.sistemas.edututor.scheduling.infrastructure.persistence.jpa.repositories.DisponibilidadRepository;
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

@Service
@Transactional(readOnly = true)
public class DisponibilidadQueryService {

    /** Días hacia adelante que se muestran cuando no se indica un rango. */
    public static final int DIAS_POR_DEFECTO = 30;

    /** Bloque libre junto con el tutor que lo ofrece. */
    public record DisponibilidadConTutor(Disponibilidad disponibilidad, TutorInfo tutor) {}

    private final DisponibilidadRepository disponibilidadRepository;
    private final ExternalAcademicService externalAcademicService;
    private final Clock clock;

    public DisponibilidadQueryService(DisponibilidadRepository disponibilidadRepository,
                                      ExternalAcademicService externalAcademicService, Clock clock) {
        this.disponibilidadRepository = disponibilidadRepository;
        this.externalAcademicService = externalAcademicService;
        this.clock = clock;
    }

    /** Bloques del tutor en el rango (por defecto, desde hoy y 30 días). */
    public List<Disponibilidad> findByTutor(Long tutorId, LocalDate desde, LocalDate hasta) {
        LocalDate inicio = desde != null ? desde : LocalDate.now(clock);
        LocalDate fin = hasta != null ? hasta : inicio.plusDays(DIAS_POR_DEFECTO);
        return disponibilidadRepository.findByTutorIdAndFechaBetweenOrderByFechaAscHoraInicioAsc(tutorId, inicio, fin);
    }

    /**
     * HU06 - Buscar horarios libres de los tutores que dictan un curso.
     *
     * @param fecha     un día concreto; null busca desde hoy y 30 días
     * @param modalidad null no filtra
     * @param tutorId   null no filtra
     */
    public List<DisponibilidadConTutor> buscarLibres(Long cursoId, LocalDate fecha, Modalidad modalidad, Long tutorId) {
        externalAcademicService.fetchCurso(cursoId)
                .orElseThrow(() -> new ResourceNotFoundException("Curso no encontrado"));
        Map<Long, TutorInfo> tutores = externalAcademicService.fetchTutoresActivosDelCurso(cursoId).stream()
                .filter(t -> tutorId == null || t.id().equals(tutorId))
                .collect(Collectors.toMap(TutorInfo::id, Function.identity()));
        if (tutores.isEmpty()) {
            return List.of();
        }
        LocalDateTime ahora = LocalDateTime.now(clock);
        LocalDate desde = fecha != null ? fecha : ahora.toLocalDate();
        LocalDate hasta = fecha != null ? fecha : desde.plusDays(DIAS_POR_DEFECTO);
        return disponibilidadRepository.findByTutorIdInAndEstadoAndFechaBetweenOrderByFechaAscHoraInicioAsc(
                        tutores.keySet(), EstadoDisponibilidad.LIBRE, desde, hasta).stream()
                .filter(d -> !d.yaInicio(ahora))
                .filter(d -> modalidad == null || d.getModalidad() == modalidad)
                .map(d -> new DisponibilidadConTutor(d, tutores.get(d.getTutorId())))
                .toList();
    }
}
