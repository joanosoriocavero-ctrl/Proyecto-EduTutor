package edu.upc.sistemas.edututor.sessions.application.internal.outboundservices.acl;

import edu.upc.sistemas.edututor.scheduling.interfaces.acl.SchedulingContextFacade;
import edu.upc.sistemas.edututor.scheduling.interfaces.acl.SesionInfo;
import edu.upc.sistemas.edututor.shared.domain.exceptions.ResourceNotFoundException;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

/**
 * Acceso de sessions a las sesiones reservadas en scheduling.
 */
@Service
public class ExternalSchedulingService {

    private final SchedulingContextFacade schedulingContextFacade;

    public ExternalSchedulingService(SchedulingContextFacade schedulingContextFacade) {
        this.schedulingContextFacade = schedulingContextFacade;
    }

    public SesionInfo getSesion(Long sesionId) {
        return schedulingContextFacade.fetchSesionById(sesionId)
                .orElseThrow(() -> new ResourceNotFoundException("Sesión no encontrada"));
    }

    public List<SesionInfo> sesionesDelTutor(Long tutorId, LocalDate desde, LocalDate hasta) {
        return schedulingContextFacade.fetchSesionesByTutorId(tutorId, desde, hasta);
    }

    public List<SesionInfo> sesionesDelAlumno(Long alumnoId) {
        return schedulingContextFacade.fetchSesionesByAlumnoId(alumnoId);
    }

    public void marcarRealizada(Long sesionId) {
        schedulingContextFacade.marcarSesionRealizada(sesionId);
    }

    public void marcarNoAsistio(Long sesionId) {
        schedulingContextFacade.marcarSesionNoAsistio(sesionId);
    }
}
