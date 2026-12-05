package edu.upc.sistemas.edututor.tracking.interfaces.rest.transform;

import edu.upc.sistemas.edututor.academic.interfaces.acl.AlumnoInfo;
import edu.upc.sistemas.edututor.tracking.application.internal.queryservices.AlertaRiesgoQueryService.AlertaConAlumno;
import edu.upc.sistemas.edututor.tracking.application.internal.queryservices.AlertaRiesgoQueryService.AlumnoEnRiesgo;
import edu.upc.sistemas.edututor.tracking.application.internal.queryservices.DashboardQueryService.Dashboard;
import edu.upc.sistemas.edututor.tracking.domain.model.aggregates.AlertaRiesgo;
import edu.upc.sistemas.edututor.tracking.domain.model.aggregates.EvaluacionSesion;
import edu.upc.sistemas.edututor.tracking.interfaces.rest.resources.*;
import org.springframework.data.domain.Page;

public final class TrackingResourceAssembler {

    private TrackingResourceAssembler() {
    }

    public static AlertaRiesgoResource toResource(AlertaRiesgo a, AlumnoInfo alumno) {
        return new AlertaRiesgoResource(a.getId(), toResumen(alumno, a.getAlumnoId()), a.getOrigen().name(),
                a.getMotivo(), a.getDescripcion(), a.getEstado().name(), a.getCreatedAt(), a.getUpdatedAt());
    }

    public static AlertaRiesgoResource toResource(AlertaConAlumno a) {
        return toResource(a.alerta(), a.alumno());
    }

    public static PaginaResource<AlertaRiesgoResource> toResource(Page<AlertaConAlumno> page) {
        return new PaginaResource<>(page.getContent().stream().map(TrackingResourceAssembler::toResource).toList(),
                page.getNumber(), page.getSize(), page.getTotalElements(), page.getTotalPages());
    }

    public static AlumnoEnRiesgoResource toResource(AlumnoEnRiesgo a) {
        Long alumnoId = a.alertasActivas().get(0).getAlumnoId();
        return new AlumnoEnRiesgoResource(toResumen(a.alumno(), alumnoId), a.alertasActivas().size(),
                a.alertasActivas().stream().map(al -> toResource(al, a.alumno())).toList());
    }

    public static EvaluacionSesionResource toResource(EvaluacionSesion e) {
        return new EvaluacionSesionResource(e.getId(), e.getSesionId(), e.getPuntuacion(), e.getComentario(),
                e.getCreatedAt());
    }

    public static DashboardResource toResource(Dashboard d) {
        return new DashboardResource(d.desde(), d.hasta(),
                new DashboardResource.Sesiones(d.sesionesProgramadas(), d.sesionesRealizadas(), d.sesionesNoAsistio(),
                        d.sesionesPendientes(), d.cancelaciones(), d.cancelacionesTardias()),
                d.tasaAsistencia(), d.totalEvaluaciones(), d.satisfaccionPromedio(), d.alertasActivas(),
                d.alumnosEnRiesgo(), d.horasTotales(),
                d.horasPorTutor().stream().map(h -> new DashboardResource.HorasTutor(h.tutorId(), h.nombreCompleto(),
                        h.sesionesRealizadas(), h.horas())).toList());
    }

    private static AlumnoResumenResource toResumen(AlumnoInfo a, Long alumnoId) {
        return a == null ? new AlumnoResumenResource(alumnoId, null, null, null, 0)
                : new AlumnoResumenResource(a.id(), a.codigo(), a.nombreCompleto(), a.carrera(), a.ciclo());
    }
}
