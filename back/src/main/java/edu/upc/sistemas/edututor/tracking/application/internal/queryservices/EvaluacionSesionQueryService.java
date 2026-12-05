package edu.upc.sistemas.edututor.tracking.application.internal.queryservices;

import edu.upc.sistemas.edututor.scheduling.interfaces.acl.SesionInfo;
import edu.upc.sistemas.edututor.shared.domain.exceptions.ForbiddenException;
import edu.upc.sistemas.edututor.shared.domain.exceptions.ResourceNotFoundException;
import edu.upc.sistemas.edututor.tracking.application.internal.outboundservices.acl.ExternalSchedulingService;
import edu.upc.sistemas.edututor.tracking.domain.model.aggregates.EvaluacionSesion;
import edu.upc.sistemas.edututor.tracking.infrastructure.persistence.jpa.repositories.EvaluacionSesionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class EvaluacionSesionQueryService {

    private final EvaluacionSesionRepository repository;
    private final ExternalSchedulingService externalSchedulingService;

    public EvaluacionSesionQueryService(EvaluacionSesionRepository repository,
                                        ExternalSchedulingService externalSchedulingService) {
        this.repository = repository;
        this.externalSchedulingService = externalSchedulingService;
    }

    /**
     * Evaluación de la sesión. El alumno solo ve la de sus sesiones y el tutor la de las suyas;
     * con alumnoId y tutorId en null (coordinador) no se restringe.
     */
    public EvaluacionSesion findBySesion(Long sesionId, Long alumnoId, Long tutorId) {
        SesionInfo sesion = externalSchedulingService.getSesion(sesionId);
        if (alumnoId != null && !sesion.alumnoId().equals(alumnoId)) {
            throw new ForbiddenException("La sesión no le pertenece");
        }
        if (tutorId != null && !sesion.tutorId().equals(tutorId)) {
            throw new ForbiddenException("La sesión no pertenece a su agenda");
        }
        return repository.findBySesionId(sesionId)
                .orElseThrow(() -> new ResourceNotFoundException("La sesión aún no ha sido evaluada"));
    }
}
