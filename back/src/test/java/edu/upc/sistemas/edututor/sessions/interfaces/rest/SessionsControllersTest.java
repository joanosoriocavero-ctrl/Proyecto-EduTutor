package edu.upc.sistemas.edututor.sessions.interfaces.rest;

import edu.upc.sistemas.edututor.academic.interfaces.acl.AlumnoInfo;
import edu.upc.sistemas.edututor.academic.interfaces.acl.CursoInfo;
import edu.upc.sistemas.edututor.academic.interfaces.acl.TutorInfo;
import edu.upc.sistemas.edututor.scheduling.interfaces.acl.SesionInfo;
import edu.upc.sistemas.edututor.sessions.application.internal.commandservices.AsistenciaCommandService;
import edu.upc.sistemas.edututor.sessions.application.internal.outboundservices.acl.ExternalAcademicService;
import edu.upc.sistemas.edututor.sessions.application.internal.queryservices.AgendaQueryService;
import edu.upc.sistemas.edututor.sessions.application.internal.queryservices.HistorialQueryService;
import edu.upc.sistemas.edututor.sessions.application.internal.queryservices.HistorialQueryService.Historial;
import edu.upc.sistemas.edututor.sessions.application.internal.queryservices.HistorialQueryService.SesionHistorial;
import edu.upc.sistemas.edututor.sessions.application.internal.queryservices.HistorialQueryService.Solicitante;
import edu.upc.sistemas.edututor.sessions.domain.model.aggregates.Asistencia;
import edu.upc.sistemas.edututor.sessions.domain.model.aggregates.Observacion;
import edu.upc.sistemas.edututor.sessions.domain.model.valueobjects.EstadoAsistencia;
import edu.upc.sistemas.edututor.shared.domain.exceptions.ForbiddenException;
import edu.upc.sistemas.edututor.shared.domain.exceptions.ResourceNotFoundException;
import edu.upc.sistemas.edututor.shared.infrastructure.security.SecurityConfig;
import edu.upc.sistemas.edututor.support.ControllerTestSupport;
import org.junit.jupiter.api.Test;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Asistencia (HU10) e historial (HU12): consulta según el rol del solicitante. */
@WebMvcTest({AsistenciaController.class, HistorialController.class})
@Import(SecurityConfig.class)
class SessionsControllersTest extends ControllerTestSupport {

    static final long TUTOR_ID = 3L;
    static final long ALUMNO_ID = 4L;

    @MockitoBean AsistenciaCommandService asistenciaCommandService;
    @MockitoBean AgendaQueryService agendaQueryService;
    @MockitoBean HistorialQueryService historialQueryService;
    @MockitoBean ExternalAcademicService externalAcademicService;

    private static Historial historial() {
        var sesion = new SesionInfo(50L, 11L, TUTOR_ID, ALUMNO_ID, 5L, "Derivadas", "REALIZADA",
                LocalDate.of(2026, 12, 7), LocalTime.of(10, 0), LocalTime.of(11, 0), "VIRTUAL");
        var tutor = new TutorInfo(TUTOR_ID, 20L, "Luis Ramos", "luis@horizonte.edu.pe", "Matemática", 10, true, Set.of(5L));
        var item = new SesionHistorial(sesion, tutor, new CursoInfo(5L, "MAT101", "Matemática", true),
                new Asistencia(50L, EstadoAsistencia.ASISTIO, LocalDateTime.of(2026, 12, 7, 10, 5)),
                List.of(new Observacion(50L, "Repasar límites", null, LocalDateTime.of(2026, 12, 7, 11, 0))));
        var alumno = new AlumnoInfo(ALUMNO_ID, 30L, "A2026001", "Ana Pérez", "ana@horizonte.edu.pe", "Computación", 3, true);
        return new Historial(alumno, List.of(item));
    }

    @Test
    void asistencia_get_sinRegistro_responde404() throws Exception {
        when(externalAcademicService.tutorIdDelUsuario(TUTOR_USUARIO_ID)).thenReturn(TUTOR_ID);
        when(agendaQueryService.findAsistencia(50L, TUTOR_ID))
                .thenThrow(new ResourceNotFoundException("La sesión aún no tiene asistencia registrada"));

        mvc.perform(get("/api/v1/sesiones/50/asistencia").with(tutor()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("La sesión aún no tiene asistencia registrada"));
    }

    @Test
    void asistencia_get_devuelveElEstadoRegistrado() throws Exception {
        when(externalAcademicService.tutorIdDelUsuario(TUTOR_USUARIO_ID)).thenReturn(TUTOR_ID);
        when(agendaQueryService.findAsistencia(50L, TUTOR_ID))
                .thenReturn(new Asistencia(50L, EstadoAsistencia.TARDANZA, LocalDateTime.of(2026, 12, 7, 10, 10)));

        mvc.perform(get("/api/v1/sesiones/50/asistencia").with(tutor()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("TARDANZA"));
    }

    @Test
    void asistencia_alumno_responde403() throws Exception {
        mvc.perform(get("/api/v1/sesiones/50/asistencia").with(alumno())).andExpect(status().isForbidden());
    }

    @Test
    void historial_tutorQueAtendioAlAlumno_loVe() throws Exception {
        when(externalAcademicService.tutorIdDelUsuario(TUTOR_USUARIO_ID)).thenReturn(TUTOR_ID);
        when(historialQueryService.findByAlumno(ALUMNO_ID, Solicitante.tutor(TUTOR_ID))).thenReturn(historial());

        mvc.perform(get("/api/v1/alumnos/4/historial").with(tutor()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalSesiones").value(1))
                .andExpect(jsonPath("$.sesiones[0].asistencia").value("ASISTIO"))
                .andExpect(jsonPath("$.sesiones[0].tutor.nombreCompleto").value("Luis Ramos"))
                .andExpect(jsonPath("$.sesiones[0].observaciones[0].contenido").value("Repasar límites"));
    }

    @Test
    void historial_tutorSinRelacion_responde403() throws Exception {
        when(externalAcademicService.tutorIdDelUsuario(TUTOR_USUARIO_ID)).thenReturn(TUTOR_ID);
        when(historialQueryService.findByAlumno(ALUMNO_ID, Solicitante.tutor(TUTOR_ID)))
                .thenThrow(new ForbiddenException("Solo puede ver el historial de alumnos que atendió"));

        mvc.perform(get("/api/v1/alumnos/4/historial").with(tutor())).andExpect(status().isForbidden());
    }

    @Test
    void historial_coordinador_noSeRestringe() throws Exception {
        when(historialQueryService.findByAlumno(ALUMNO_ID, Solicitante.coordinador())).thenReturn(historial());

        mvc.perform(get("/api/v1/alumnos/4/historial").with(coordinador()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.alumno.codigo").value("A2026001"));
    }

    @Test
    void historial_alumnoConsultaElSuyoPorId() throws Exception {
        when(externalAcademicService.alumnoIdDelUsuario(ALUMNO_USUARIO_ID)).thenReturn(ALUMNO_ID);
        when(historialQueryService.findByAlumno(ALUMNO_ID, Solicitante.alumno(ALUMNO_ID))).thenReturn(historial());

        mvc.perform(get("/api/v1/alumnos/4/historial").with(alumno())).andExpect(status().isOk());
    }
}
