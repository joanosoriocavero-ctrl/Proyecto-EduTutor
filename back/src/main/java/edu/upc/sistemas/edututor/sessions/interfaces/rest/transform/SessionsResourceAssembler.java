package edu.upc.sistemas.edututor.sessions.interfaces.rest.transform;

import edu.upc.sistemas.edututor.sessions.application.internal.queryservices.AgendaQueryService.SesionAgenda;
import edu.upc.sistemas.edututor.sessions.domain.model.aggregates.Asistencia;
import edu.upc.sistemas.edututor.sessions.interfaces.rest.resources.AsistenciaResource;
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
        var alumno = sa.alumno() == null ? null : new SesionAgendaResource.AlumnoResumen(sa.alumno().id(),
                sa.alumno().codigo(), sa.alumno().nombreCompleto(), sa.alumno().email(), sa.alumno().carrera(),
                sa.alumno().ciclo());
        var curso = sa.curso() == null ? null : new SesionAgendaResource.CursoResumen(sa.curso().id(),
                sa.curso().codigo(), sa.curso().nombre());
        return new SesionAgendaResource(s.id(), s.fecha(), s.horaInicio(), s.horaFin(), s.modalidad(), s.estado(),
                s.tema(), alumno, curso, toResource(sa.asistencia()), sa.puedeRegistrarAsistencia());
    }
}
