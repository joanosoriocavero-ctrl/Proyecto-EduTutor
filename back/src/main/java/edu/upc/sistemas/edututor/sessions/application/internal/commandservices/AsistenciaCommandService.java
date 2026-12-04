package edu.upc.sistemas.edututor.sessions.application.internal.commandservices;

import edu.upc.sistemas.edututor.scheduling.interfaces.acl.SesionInfo;
import edu.upc.sistemas.edututor.sessions.application.internal.outboundservices.acl.ExternalSchedulingService;
import edu.upc.sistemas.edututor.sessions.domain.model.aggregates.Asistencia;
import edu.upc.sistemas.edututor.sessions.domain.model.commands.RegistrarAsistenciaCommand;
import edu.upc.sistemas.edututor.sessions.infrastructure.persistence.jpa.repositories.AsistenciaRepository;
import edu.upc.sistemas.edututor.shared.domain.exceptions.BusinessRuleException;
import edu.upc.sistemas.edututor.shared.domain.exceptions.ConflictException;
import edu.upc.sistemas.edututor.shared.domain.exceptions.ForbiddenException;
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

    private final AsistenciaRepository asistenciaRepository;
    private final ExternalSchedulingService externalSchedulingService;
    private final Clock clock;

    public AsistenciaCommandService(AsistenciaRepository asistenciaRepository,
                                    ExternalSchedulingService externalSchedulingService, Clock clock) {
        this.asistenciaRepository = asistenciaRepository;
        this.externalSchedulingService = externalSchedulingService;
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

        Asistencia asistencia = asistenciaRepository.save(new Asistencia(sesion.id(), command.estado(), ahora));
        if (command.estado().alumnoAsistio()) {
            externalSchedulingService.marcarRealizada(sesion.id());
        } else {
            externalSchedulingService.marcarNoAsistio(sesion.id());
        }
        return asistencia;
    }
}
