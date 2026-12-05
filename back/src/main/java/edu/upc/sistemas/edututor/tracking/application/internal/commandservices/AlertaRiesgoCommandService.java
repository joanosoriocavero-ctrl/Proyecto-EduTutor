package edu.upc.sistemas.edututor.tracking.application.internal.commandservices;

import edu.upc.sistemas.edututor.shared.domain.exceptions.ConflictException;
import edu.upc.sistemas.edututor.shared.domain.exceptions.ResourceNotFoundException;
import edu.upc.sistemas.edututor.tracking.application.internal.outboundservices.acl.ExternalAcademicService;
import edu.upc.sistemas.edututor.tracking.domain.model.aggregates.AlertaRiesgo;
import edu.upc.sistemas.edututor.tracking.domain.model.commands.CrearAlertaManualCommand;
import edu.upc.sistemas.edututor.tracking.domain.model.valueobjects.EstadoAlerta;
import edu.upc.sistemas.edututor.tracking.infrastructure.persistence.jpa.repositories.AlertaRiesgoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.Optional;
import java.util.Set;

/**
 * HU13 - Alertas de riesgo manuales y automáticas. HU14 - Cambio de estado.
 */
@Service
@Transactional
public class AlertaRiesgoCommandService {

    /** Inasistencias que disparan la alerta automática. */
    public static final int UMBRAL_INASISTENCIAS = 3;
    static final Set<EstadoAlerta> ACTIVAS = EnumSet.of(EstadoAlerta.ABIERTA, EstadoAlerta.EN_SEGUIMIENTO);

    private final AlertaRiesgoRepository repository;
    private final ExternalAcademicService externalAcademicService;
    private final Clock clock;

    public AlertaRiesgoCommandService(AlertaRiesgoRepository repository,
                                      ExternalAcademicService externalAcademicService, Clock clock) {
        this.repository = repository;
        this.externalAcademicService = externalAcademicService;
        this.clock = clock;
    }

    /** CA1 alerta manual; CA3 no se duplica si el alumno ya tiene una activa por el mismo motivo (409). */
    public AlertaRiesgo handle(CrearAlertaManualCommand command) {
        externalAcademicService.fetchAlumno(command.alumnoId())
                .orElseThrow(() -> new ResourceNotFoundException("Alumno no encontrado"));
        String motivo = AlertaRiesgo.normalizarMotivo(command.motivo());
        if (repository.existsByAlumnoIdAndMotivoAndEstadoIn(command.alumnoId(), motivo, ACTIVAS)) {
            throw new ConflictException("El alumno ya tiene una alerta activa por el motivo " + motivo);
        }
        return repository.save(AlertaRiesgo.manual(command.alumnoId(), motivo, command.descripcion(),
                LocalDateTime.now(clock)));
    }

    /** CA2: con 3 o más inasistencias crea una alerta AUTOMATICA, salvo que ya exista una activa (CA3). */
    public Optional<AlertaRiesgo> evaluarInasistencias(Long alumnoId, long totalInasistencias) {
        if (totalInasistencias < UMBRAL_INASISTENCIAS) {
            return Optional.empty();
        }
        if (repository.existsByAlumnoIdAndMotivoAndEstadoIn(alumnoId, AlertaRiesgo.MOTIVO_INASISTENCIA, ACTIVAS)) {
            return Optional.empty();
        }
        return Optional.of(repository.save(AlertaRiesgo.porInasistencias(alumnoId, totalInasistencias,
                LocalDateTime.now(clock))));
    }

    public AlertaRiesgo cambiarEstado(Long alertaId, EstadoAlerta nuevoEstado) {
        AlertaRiesgo alerta = repository.findById(alertaId)
                .orElseThrow(() -> new ResourceNotFoundException("Alerta no encontrada"));
        alerta.cambiarEstado(nuevoEstado, LocalDateTime.now(clock));
        return repository.save(alerta);
    }
}
