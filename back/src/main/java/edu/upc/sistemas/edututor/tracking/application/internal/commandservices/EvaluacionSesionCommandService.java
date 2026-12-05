package edu.upc.sistemas.edututor.tracking.application.internal.commandservices;

import edu.upc.sistemas.edututor.scheduling.interfaces.acl.SesionInfo;
import edu.upc.sistemas.edututor.shared.domain.exceptions.BusinessRuleException;
import edu.upc.sistemas.edututor.shared.domain.exceptions.ConflictException;
import edu.upc.sistemas.edututor.shared.domain.exceptions.ForbiddenException;
import edu.upc.sistemas.edututor.tracking.application.internal.outboundservices.acl.ExternalSchedulingService;
import edu.upc.sistemas.edututor.tracking.domain.model.aggregates.EvaluacionSesion;
import edu.upc.sistemas.edututor.tracking.domain.model.commands.RegistrarEvaluacionCommand;
import edu.upc.sistemas.edututor.tracking.infrastructure.persistence.jpa.repositories.EvaluacionSesionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

/**
 * HU16 - Evaluar sesión de tutoría.
 */
@Service
@Transactional
public class EvaluacionSesionCommandService {

    /** Días, desde el fin de la sesión, en que el alumno puede evaluarla. */
    public static final int DIAS_PLAZO_EVALUACION = 7;

    private final EvaluacionSesionRepository repository;
    private final ExternalSchedulingService externalSchedulingService;
    private final Clock clock;

    public EvaluacionSesionCommandService(EvaluacionSesionRepository repository,
                                          ExternalSchedulingService externalSchedulingService, Clock clock) {
        this.repository = repository;
        this.externalSchedulingService = externalSchedulingService;
        this.clock = clock;
    }

    public EvaluacionSesion handle(RegistrarEvaluacionCommand command) {
        SesionInfo sesion = externalSchedulingService.getSesion(command.sesionId());
        if (!sesion.alumnoId().equals(command.alumnoId())) {
            throw new ForbiddenException("Solo puede evaluar sus propias sesiones");
        }
        // REALIZADA implica que el alumno asistió (ASISTIO o TARDANZA)
        if (!"REALIZADA".equals(sesion.estado())) {
            throw new BusinessRuleException("Solo se evalúan sesiones realizadas a las que asistió (estado actual: "
                    + sesion.estado() + ")");
        }
        if (repository.existsBySesionId(sesion.id())) {
            throw new ConflictException("La sesión ya fue evaluada");
        }
        LocalDateTime ahora = LocalDateTime.now(clock);
        if (ahora.isAfter(sesion.fin().plusDays(DIAS_PLAZO_EVALUACION))) {
            throw new BusinessRuleException("El plazo de " + DIAS_PLAZO_EVALUACION
                    + " días para evaluar la sesión ya venció");
        }
        return repository.save(new EvaluacionSesion(sesion.id(), command.puntuacion(), command.comentario(), ahora));
    }
}
