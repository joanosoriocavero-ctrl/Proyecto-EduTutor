package edu.upc.sistemas.edututor.scheduling.interfaces.acl;

import edu.upc.sistemas.edututor.scheduling.domain.model.aggregates.Disponibilidad;
import edu.upc.sistemas.edututor.scheduling.domain.model.aggregates.SesionTutoria;
import edu.upc.sistemas.edututor.scheduling.domain.model.valueobjects.EstadoSesion;
import edu.upc.sistemas.edututor.scheduling.infrastructure.persistence.jpa.repositories.DisponibilidadRepository;
import edu.upc.sistemas.edututor.scheduling.infrastructure.persistence.jpa.repositories.SesionTutoriaRepository;
import edu.upc.sistemas.edututor.shared.domain.exceptions.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Punto de entrada de scheduling para otros bounded contexts (Anti-Corruption Layer).
 */
@Service
@Transactional(readOnly = true)
public class SchedulingContextFacade {

    private final SesionTutoriaRepository sesionRepository;
    private final DisponibilidadRepository disponibilidadRepository;

    public SchedulingContextFacade(SesionTutoriaRepository sesionRepository,
                                   DisponibilidadRepository disponibilidadRepository) {
        this.sesionRepository = sesionRepository;
        this.disponibilidadRepository = disponibilidadRepository;
    }

    /** Sesiones (en cualquier estado) de los bloques del tutor entre las fechas, ordenadas por inicio. */
    public List<SesionInfo> fetchSesionesByTutorId(Long tutorId, LocalDate desde, LocalDate hasta) {
        Map<Long, Disponibilidad> bloques = disponibilidadRepository
                .findByTutorIdAndFechaBetweenOrderByFechaAscHoraInicioAsc(tutorId, desde, hasta).stream()
                .collect(Collectors.toMap(Disponibilidad::getId, Function.identity()));
        if (bloques.isEmpty()) {
            return List.of();
        }
        return sesionRepository.findByDisponibilidadIdIn(bloques.keySet()).stream()
                .map(s -> toInfo(s, bloques.get(s.getDisponibilidadId())))
                .sorted(Comparator.comparing(SesionInfo::inicio))
                .toList();
    }

    public Optional<SesionInfo> fetchSesionById(Long sesionId) {
        return sesionRepository.findById(sesionId)
                .map(s -> toInfo(s, disponibilidadRepository.findById(s.getDisponibilidadId()).orElseThrow()));
    }

    /** Sesiones del alumno en cualquier estado, de la más reciente a la más antigua. */
    public List<SesionInfo> fetchSesionesByAlumnoId(Long alumnoId) {
        return conBloques(sesionRepository.findByAlumnoIdOrderByCreatedAtDesc(alumnoId)).stream()
                .sorted(Comparator.comparing(SesionInfo::inicio).reversed())
                .toList();
    }

    /** Sesiones de todos los tutores cuyos bloques caen entre las fechas (para indicadores). */
    public List<SesionInfo> fetchSesionesEntre(LocalDate desde, LocalDate hasta) {
        Map<Long, Disponibilidad> bloques = disponibilidadRepository.findByFechaBetween(desde, hasta).stream()
                .collect(Collectors.toMap(Disponibilidad::getId, Function.identity()));
        if (bloques.isEmpty()) {
            return List.of();
        }
        return sesionRepository.findByDisponibilidadIdIn(bloques.keySet()).stream()
                .map(s -> toInfo(s, bloques.get(s.getDisponibilidadId())))
                .sorted(Comparator.comparing(SesionInfo::inicio))
                .toList();
    }

    public long countSesionesByAlumnoIdAndEstado(Long alumnoId, String estado) {
        return sesionRepository.countByAlumnoIdAndEstado(alumnoId, EstadoSesion.valueOf(estado));
    }

    @Transactional
    public void marcarSesionRealizada(Long sesionId) {
        getSesion(sesionId).marcarRealizada();
    }

    @Transactional
    public void marcarSesionNoAsistio(Long sesionId) {
        getSesion(sesionId).marcarNoAsistio();
    }

    private List<SesionInfo> conBloques(List<SesionTutoria> sesiones) {
        Map<Long, Disponibilidad> bloques = disponibilidadRepository.findAllById(
                        sesiones.stream().map(SesionTutoria::getDisponibilidadId).toList()).stream()
                .collect(Collectors.toMap(Disponibilidad::getId, Function.identity()));
        return sesiones.stream().map(s -> toInfo(s, bloques.get(s.getDisponibilidadId()))).toList();
    }

    private SesionTutoria getSesion(Long sesionId) {
        return sesionRepository.findById(sesionId)
                .orElseThrow(() -> new ResourceNotFoundException("Sesión no encontrada"));
    }

    private static SesionInfo toInfo(SesionTutoria s, Disponibilidad d) {
        return new SesionInfo(s.getId(), d.getId(), d.getTutorId(), s.getAlumnoId(), s.getCursoId(), s.getTema(),
                s.getEstado().name(), d.getFecha(), d.getHoraInicio(), d.getHoraFin(), d.getModalidad().name());
    }
}
