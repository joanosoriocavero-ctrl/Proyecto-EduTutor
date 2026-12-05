package edu.upc.sistemas.edututor.sessions.application.internal.commandservices;

import edu.upc.sistemas.edututor.scheduling.interfaces.acl.SesionInfo;
import edu.upc.sistemas.edututor.sessions.application.internal.outboundservices.acl.ExternalSchedulingService;
import edu.upc.sistemas.edututor.sessions.domain.model.aggregates.Asistencia;
import edu.upc.sistemas.edututor.sessions.domain.model.commands.RegistrarAsistenciaCommand;
import edu.upc.sistemas.edututor.sessions.domain.model.events.InasistenciaRegistradaEvent;
import edu.upc.sistemas.edututor.sessions.infrastructure.persistence.jpa.repositories.AsistenciaRepository;
import edu.upc.sistemas.edututor.shared.domain.exceptions.BusinessRuleException;
import edu.upc.sistemas.edututor.shared.domain.exceptions.ConflictException;
import edu.upc.sistemas.edututor.shared.domain.exceptions.ForbiddenException;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

/**
 * HU10 - Registrar asistencia del alumno a la sesión.
 */
@Service
@Transactional
public class AsistenciaCommandService {

    /** Plazo máximo, desde el inicio de la sesión, para registrar la asistencia (HU10 CA2). */
    public static final int HORAS_PLAZO_REGISTRO = 48;

    private final AsistenciaRepository asistenciaRepository;
    private final ExternalSchedulingService externalSchedulingService;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    public AsistenciaCommandService(AsistenciaRepository asistenciaRepository,
                                    ExternalSchedulingService externalSchedulingService,
                                    ApplicationEventPublisher eventPublisher, Clock clock) {
        this.asistenciaRepository = asistenciaRepository;
        this.externalSchedulingService = externalSchedulingService;
        this.eventPublisher = eventPublisher;
        this.clock = clock;
    }

    public Asistencia handle(RegistrarAsistenciaCommand command) {
        SesionInfo sesion = externalSchedulingService.getSesion(command.sesionId());
        if (!sesion.tutorId().equals(command.tutorId())) {
            throw new ForbiddenException("La sesión no pertenece a su agenda");
        }
        if (asistenciaRepository.existsBySesionId(sesion.id())) {
            throw new ConflictException("La asistencia de esta sesión ya fue registrada");
        }
        if (!"RESERVADA".equals(sesion.estado())) {
            throw new BusinessRuleException("Solo se registra asistencia en sesiones reservadas (estado actual: "
                    + sesion.estado() + ")");
        }
        LocalDateTime ahora = LocalDateTime.now(clock);
        if (ahora.isBefore(sesion.inicio())) {
            throw new BusinessRuleException("La asistencia se registra a partir de la hora de inicio de la sesión");
        }
        if (ahora.isAfter(sesion.inicio().plusHours(HORAS_PLAZO_REGISTRO))) {
            throw new BusinessRuleException("El plazo de " + HORAS_PLAZO_REGISTRO
                    + " horas para registrar la asistencia ya venció");
        }

        Asistencia asistencia = asistenciaRepository.save(new Asistencia(sesion.id(), command.estado(), ahora));
        if (command.estado().alumnoAsistio()) {
            externalSchedulingService.marcarRealizada(sesion.id());
        } else {
            externalSchedulingService.marcarNoAsistio(sesion.id());
            eventPublisher.publishEvent(new InasistenciaRegistradaEvent(sesion.id(), sesion.alumnoId()));
        }
        return asistencia;
    }
}
