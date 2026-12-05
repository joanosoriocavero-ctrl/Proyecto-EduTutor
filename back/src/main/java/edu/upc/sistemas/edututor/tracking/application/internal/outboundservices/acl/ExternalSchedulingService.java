package edu.upc.sistemas.edututor.tracking.application.internal.outboundservices.acl;

import edu.upc.sistemas.edututor.scheduling.interfaces.acl.SchedulingContextFacade;
import edu.upc.sistemas.edututor.scheduling.interfaces.acl.SesionInfo;
import edu.upc.sistemas.edututor.shared.domain.exceptions.ResourceNotFoundException;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

/**
 * Acceso de tracking a las sesiones de scheduling.
 */
@Service("trackingExternalSchedulingService")
public class ExternalSchedulingService {

    private final SchedulingContextFacade schedulingContextFacade;

    public ExternalSchedulingService(SchedulingContextFacade schedulingContextFacade) {
        this.schedulingContextFacade = schedulingContextFacade;
    }

    public SesionInfo getSesion(Long sesionId) {
        return schedulingContextFacade.fetchSesionById(sesionId)
                .orElseThrow(() -> new ResourceNotFoundException("Sesión no encontrada"));
    }

    public long contarInasistencias(Long alumnoId) {
        return schedulingContextFacade.countSesionesByAlumnoIdAndEstado(alumnoId, "NO_ASISTIO");
    }

    public List<SesionInfo> sesionesEntre(LocalDate desde, LocalDate hasta) {
        return schedulingContextFacade.fetchSesionesEntre(desde, hasta);
    }
}
