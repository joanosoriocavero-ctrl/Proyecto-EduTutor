package edu.upc.sistemas.edututor.tracking.application.internal.queryservices;

import edu.upc.sistemas.edututor.academic.interfaces.acl.AlumnoInfo;
import edu.upc.sistemas.edututor.tracking.application.internal.outboundservices.acl.ExternalAcademicService;
import edu.upc.sistemas.edututor.tracking.domain.model.aggregates.AlertaRiesgo;
import edu.upc.sistemas.edututor.tracking.domain.model.valueobjects.EstadoAlerta;
import edu.upc.sistemas.edututor.tracking.infrastructure.persistence.jpa.repositories.AlertaRiesgoRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * HU14 - Consultar alertas y alumnos en riesgo.
 */
@Service
@Transactional(readOnly = true)
public class AlertaRiesgoQueryService {

    public static final int TAMANO_PAGINA_MAXIMO = 100;

    public record AlertaConAlumno(AlertaRiesgo alerta, AlumnoInfo alumno) {}

    /** Alumno con al menos una alerta ABIERTA o EN_SEGUIMIENTO. */
    public record AlumnoEnRiesgo(AlumnoInfo alumno, List<AlertaRiesgo> alertasActivas) {}

    private final AlertaRiesgoRepository repository;
    private final ExternalAcademicService externalAcademicService;

    public AlertaRiesgoQueryService(AlertaRiesgoRepository repository,
                                    ExternalAcademicService externalAcademicService) {
        this.repository = repository;
        this.externalAcademicService = externalAcademicService;
    }

    /** @param estado, motivo, alumnoId null no filtran */
    public Page<AlertaConAlumno> buscar(EstadoAlerta estado, String motivo, Long alumnoId, int page, int size) {
        String motivoNormalizado = motivo == null || motivo.isBlank() ? null : AlertaRiesgo.normalizarMotivo(motivo);
        int tamano = Math.min(Math.max(size, 1), TAMANO_PAGINA_MAXIMO);
        Page<AlertaRiesgo> alertas = repository.buscar(estado, motivoNormalizado, alumnoId,
                PageRequest.of(Math.max(page, 0), tamano));
        Map<Long, AlumnoInfo> alumnos = externalAcademicService.fetchAlumnos(
                alertas.getContent().stream().map(AlertaRiesgo::getAlumnoId).distinct().toList());
        return alertas.map(a -> new AlertaConAlumno(a, alumnos.get(a.getAlumnoId())));
    }

    public List<AlumnoEnRiesgo> alumnosEnRiesgo() {
        Map<Long, List<AlertaRiesgo>> porAlumno = repository.findByEstadoIn(
                        EnumSet.of(EstadoAlerta.ABIERTA, EstadoAlerta.EN_SEGUIMIENTO)).stream()
                .collect(Collectors.groupingBy(AlertaRiesgo::getAlumnoId));
        Map<Long, AlumnoInfo> alumnos = externalAcademicService.fetchAlumnos(porAlumno.keySet());
        return porAlumno.entrySet().stream()
                .map(e -> new AlumnoEnRiesgo(alumnos.get(e.getKey()), e.getValue()))
                .sorted(Comparator.comparing((AlumnoEnRiesgo a) -> a.alertasActivas().size()).reversed())
                .toList();
    }
}
