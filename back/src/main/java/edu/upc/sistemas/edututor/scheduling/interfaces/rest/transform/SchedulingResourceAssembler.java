package edu.upc.sistemas.edututor.scheduling.interfaces.rest.transform;

import edu.upc.sistemas.edututor.academic.interfaces.acl.CursoInfo;
import edu.upc.sistemas.edututor.academic.interfaces.acl.TutorInfo;
import edu.upc.sistemas.edututor.scheduling.application.internal.queryservices.DisponibilidadQueryService.DisponibilidadConTutor;
import edu.upc.sistemas.edututor.scheduling.application.internal.queryservices.ReservaQueryService.ReservaDetalle;
import edu.upc.sistemas.edututor.scheduling.domain.model.aggregates.Disponibilidad;
import edu.upc.sistemas.edututor.scheduling.interfaces.rest.resources.*;

public final class SchedulingResourceAssembler {

    private SchedulingResourceAssembler() {
    }

    public static DisponibilidadResource toResource(Disponibilidad d) {
        return new DisponibilidadResource(d.getId(), d.getTutorId(), d.getFecha(), d.getHoraInicio(), d.getHoraFin(),
                d.getModalidad().name(), d.getEstado().name(), d.duracionMinutos());
    }

    public static DisponibilidadLibreResource toResource(DisponibilidadConTutor dt) {
        Disponibilidad d = dt.disponibilidad();
        return new DisponibilidadLibreResource(d.getId(), d.getFecha(), d.getHoraInicio(), d.getHoraFin(),
                d.getModalidad().name(), toResumen(dt.tutor()));
    }

    public static ReservaResource toResource(ReservaDetalle r) {
        Disponibilidad d = r.disponibilidad();
        return new ReservaResource(r.sesion().getId(), r.sesion().getEstado().name(), r.sesion().getTema(),
                d.getFecha(), d.getHoraInicio(), d.getHoraFin(), d.getModalidad().name(),
                toResumen(r.curso()), toResumen(r.tutor()), r.sesion().getCreatedAt());
    }

    private static TutorResumenResource toResumen(TutorInfo t) {
        return t == null ? null : new TutorResumenResource(t.id(), t.nombreCompleto(), t.especialidad());
    }

    private static CursoResumenResource toResumen(CursoInfo c) {
        return c == null ? null : new CursoResumenResource(c.id(), c.codigo(), c.nombre());
    }
}
