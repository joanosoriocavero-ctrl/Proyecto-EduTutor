package edu.upc.sistemas.edututor.sessions.application.internal.commandservices;

import edu.upc.sistemas.edututor.scheduling.interfaces.acl.SesionInfo;
import edu.upc.sistemas.edututor.sessions.application.internal.outboundservices.acl.ExternalSchedulingService;
import edu.upc.sistemas.edututor.sessions.domain.model.aggregates.Observacion;
import edu.upc.sistemas.edututor.sessions.domain.model.commands.RegistrarObservacionCommand;
import edu.upc.sistemas.edututor.sessions.infrastructure.persistence.jpa.repositories.ObservacionRepository;
import edu.upc.sistemas.edututor.shared.domain.exceptions.BusinessRuleException;
import edu.upc.sistemas.edututor.shared.domain.exceptions.ForbiddenException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

/**
 * HU11 - Registrar observaciones y recomendaciones de la sesión.
 */
@Service
@Transactional
public class ObservacionCommandService {

    private final ObservacionRepository observacionRepository;
    private final ExternalSchedulingService externalSchedulingService;
    private final Clock clock;

    public ObservacionCommandService(ObservacionRepository observacionRepository,
                                     ExternalSchedulingService externalSchedulingService, Clock clock) {
        this.observacionRepository = observacionRepository;
        this.externalSchedulingService = externalSchedulingService;
        this.clock = clock;
    }

    public Observacion handle(RegistrarObservacionCommand command) {
        SesionInfo sesion = externalSchedulingService.getSesion(command.sesionId());
        if (!sesion.tutorId().equals(command.tutorId())) {
            throw new ForbiddenException("La sesión no pertenece a su agenda");
        }
        if (!"REALIZADA".equals(sesion.estado())) {
            throw new BusinessRuleException("Solo se registran observaciones en sesiones realizadas (estado actual: "
                    + sesion.estado() + ")");
        }
        return observacionRepository.save(new Observacion(sesion.id(), command.contenido(), command.recomendacion(),
                LocalDateTime.now(clock)));
    }
}
