package edu.upc.sistemas.edututor.tracking.interfaces.rest;

import edu.upc.sistemas.edututor.shared.domain.exceptions.ResourceNotFoundException;
import edu.upc.sistemas.edututor.shared.infrastructure.security.SecurityConfig;
import edu.upc.sistemas.edututor.support.ControllerTestSupport;
import edu.upc.sistemas.edututor.tracking.application.internal.commandservices.EvaluacionSesionCommandService;
import edu.upc.sistemas.edututor.tracking.application.internal.outboundservices.acl.ExternalAcademicService;
import edu.upc.sistemas.edututor.tracking.application.internal.queryservices.EvaluacionSesionQueryService;
import edu.upc.sistemas.edututor.tracking.domain.model.aggregates.EvaluacionSesion;
import org.junit.jupiter.api.Test;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.LocalDateTime;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** HU16: cada rol consulta la evaluación con la restricción que le corresponde. */
@WebMvcTest(EvaluacionSesionController.class)
@Import(SecurityConfig.class)
class EvaluacionSesionControllerTest extends ControllerTestSupport {

    @MockitoBean EvaluacionSesionCommandService commandService;
    @MockitoBean EvaluacionSesionQueryService queryService;
    @MockitoBean ExternalAcademicService externalAcademicService;

    private static EvaluacionSesion evaluacion() {
        return new EvaluacionSesion(50L, 5, "Muy clara", LocalDateTime.of(2026, 12, 8, 9, 0));
    }

    @Test
    void get_alumno_filtraPorSuPerfilDeAlumno() throws Exception {
        when(externalAcademicService.alumnoIdDelUsuario(ALUMNO_USUARIO_ID)).thenReturn(4L);
        when(queryService.findBySesion(50L, 4L, null)).thenReturn(evaluacion());

        mvc.perform(get("/api/v1/sesiones/50/evaluacion").with(alumno()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.puntuacion").value(5));
        verify(externalAcademicService, never()).tutorIdDelUsuario(anyLong());
    }

    @Test
    void get_tutor_filtraPorSuPerfilDeTutor() throws Exception {
        when(externalAcademicService.tutorIdDelUsuario(TUTOR_USUARIO_ID)).thenReturn(3L);
        when(queryService.findBySesion(50L, null, 3L)).thenReturn(evaluacion());

        mvc.perform(get("/api/v1/sesiones/50/evaluacion").with(tutor()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.comentario").value("Muy clara"));
    }

    @Test
    void get_coordinador_sinEvaluacion_responde404() throws Exception {
        when(queryService.findBySesion(50L, null, null))
                .thenThrow(new ResourceNotFoundException("La sesión aún no ha sido evaluada"));

        mvc.perform(get("/api/v1/sesiones/50/evaluacion").with(coordinador()))
                .andExpect(status().isNotFound());
        verifyNoInteractions(externalAcademicService);
    }
}
