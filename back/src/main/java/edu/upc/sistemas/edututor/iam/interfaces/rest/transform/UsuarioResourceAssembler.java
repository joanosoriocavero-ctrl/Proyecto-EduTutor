package edu.upc.sistemas.edututor.iam.interfaces.rest.transform;

import edu.upc.sistemas.edututor.iam.application.internal.queryservices.UsuarioQueryService.UsuarioDetalle;
import edu.upc.sistemas.edututor.iam.domain.model.commands.DatosAlumno;
import edu.upc.sistemas.edututor.iam.domain.model.commands.DatosTutor;
import edu.upc.sistemas.edututor.iam.interfaces.rest.resources.DatosAlumnoResource;
import edu.upc.sistemas.edututor.iam.interfaces.rest.resources.DatosTutorResource;
import edu.upc.sistemas.edututor.iam.interfaces.rest.resources.UsuarioResource;

public final class UsuarioResourceAssembler {

    private UsuarioResourceAssembler() {
    }

    public static UsuarioResource toResource(UsuarioDetalle d) {
        var u = d.usuario();
        var alumno = d.alumno() == null ? null : new UsuarioResource.AlumnoPerfil(
                d.alumno().id(), d.alumno().codigo(), d.alumno().carrera(), d.alumno().ciclo());
        var tutor = d.tutor() == null ? null : new UsuarioResource.TutorPerfil(
                d.tutor().id(), d.tutor().especialidad(), d.tutor().maxHorasSemana(), d.tutor().cursoIds());
        return new UsuarioResource(u.getId(), u.getNombres(), u.getApellidos(), u.nombreCompleto(), u.getEmail(),
                u.getRol().name(), u.isActivo(), u.getCreatedAt(), alumno, tutor);
    }

    public static DatosAlumno toDatos(DatosAlumnoResource r) {
        return r == null ? null : new DatosAlumno(r.codigo(), r.carrera(), r.ciclo());
    }

    public static DatosTutor toDatos(DatosTutorResource r) {
        return r == null ? null : new DatosTutor(r.especialidad(), r.maxHorasSemana());
    }
}
