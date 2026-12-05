package edu.upc.sistemas.edututor.sessions.interfaces.rest.transform;

import edu.upc.sistemas.edututor.academic.interfaces.acl.AlumnoInfo;
import edu.upc.sistemas.edututor.academic.interfaces.acl.CursoInfo;
import edu.upc.sistemas.edututor.sessions.application.internal.queryservices.AgendaQueryService.SesionAgenda;
import edu.upc.sistemas.edututor.sessions.application.internal.queryservices.HistorialQueryService.Historial;
import edu.upc.sistemas.edututor.sessions.application.internal.queryservices.HistorialQueryService.SesionHistorial;
import edu.upc.sistemas.edututor.sessions.domain.model.aggregates.Asistencia;
import edu.upc.sistemas.edututor.sessions.domain.model.aggregates.Observacion;
import edu.upc.sistemas.edututor.sessions.interfaces.rest.resources.AsistenciaResource;
import edu.upc.sistemas.edututor.sessions.interfaces.rest.resources.HistorialResource;
import edu.upc.sistemas.edututor.sessions.interfaces.rest.resources.ObservacionResource;
import edu.upc.sistemas.edututor.sessions.interfaces.rest.resources.SesionAgendaResource;

public final class SessionsResourceAssembler {

    private SessionsResourceAssembler() {
    }

    public static AsistenciaResource toResource(Asistencia a) {
        return a == null ? null : new AsistenciaResource(a.getId(), a.getSesionId(), a.getEstado().name(),
                a.getRegistradoEn());
    }

    public static SesionAgendaResource toResource(SesionAgenda sa) {
        var s = sa.sesion();
        return new SesionAgendaResource(s.id(), s.fecha(), s.horaInicio(), s.horaFin(), s.modalidad(), s.estado(),
                s.tema(), toResumen(sa.alumno()), toResumen(sa.curso()), toResource(sa.asistencia()),
                sa.puedeRegistrarAsistencia());
    }

    public static ObservacionResource toResource(Observacion o) {
        return new ObservacionResource(o.getId(), o.getSesionId(), o.getContenido(), o.getRecomendacion(),
                o.getCreatedAt());
    }

    public static HistorialResource toResource(Historial h) {
        var items = h.sesiones().stream().map(SessionsResourceAssembler::toItem).toList();
        return new HistorialResource(toResumen(h.alumno()), items.size(), items);
    }

    private static HistorialResource.Item toItem(SesionHistorial sh) {
        var s = sh.sesion();
        var tutor = sh.tutor() == null ? null
                : new HistorialResource.TutorResumen(sh.tutor().id(), sh.tutor().nombreCompleto(),
                sh.tutor().especialidad());
        return new HistorialResource.Item(s.id(), s.fecha(), s.horaInicio(), s.horaFin(), s.modalidad(), s.estado(),
                s.tema(), tutor, toResumen(sh.curso()),
                sh.asistencia() == null ? null : sh.asistencia().getEstado().name(),
                sh.observaciones().stream().map(SessionsResourceAssembler::toResource).toList());
    }

    private static SesionAgendaResource.AlumnoResumen toResumen(AlumnoInfo a) {
        return a == null ? null : new SesionAgendaResource.AlumnoResumen(a.id(), a.codigo(), a.nombreCompleto(),
                a.email(), a.carrera(), a.ciclo());
    }

    private static SesionAgendaResource.CursoResumen toResumen(CursoInfo c) {
        return c == null ? null : new SesionAgendaResource.CursoResumen(c.id(), c.codigo(), c.nombre());
    }
}
