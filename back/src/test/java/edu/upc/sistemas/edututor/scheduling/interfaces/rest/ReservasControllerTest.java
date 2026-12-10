package edu.upc.sistemas.edututor.scheduling.interfaces.rest;

import edu.upc.sistemas.edututor.scheduling.application.internal.commandservices.ReservaCommandService;
import edu.upc.sistemas.edututor.scheduling.application.internal.outboundservices.acl.ExternalAcademicService;
import edu.upc.sistemas.edututor.scheduling.application.internal.queryservices.ReservaQueryService;
import edu.upc.sistemas.edututor.shared.domain.exceptions.ForbiddenException;
import edu.upc.sistemas.edututor.shared.domain.exceptions.ResourceNotFoundException;
import edu.upc.sistemas.edututor.shared.infrastructure.security.SecurityConfig;
import edu.upc.sistemas.edututor.support.ControllerTestSupport;
import org.junit.jupiter.api.Test;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ReservasController.class)
@Import(SecurityConfig.class)
class ReservasControllerTest extends ControllerTestSupport {

    @MockitoBean ReservaCommandService commandService;
    @MockitoBean ReservaQueryService queryService;
    @MockitoBean ExternalAcademicService externalAcademicService;

    @Test
    void getById_reservaInexistente_responde404() throws Exception {
        when(externalAcademicService.alumnoIdDelUsuario(ALUMNO_USUARIO_ID)).thenReturn(4L);
        when(queryService.findByIdForAlumno(77L, 4L)).thenThrow(new ResourceNotFoundException("Reserva no encontrada"));

        mvc.perform(get("/api/v1/reservas/77").with(alumno()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Reserva no encontrada"));
    }

    @Test
    void getById_usuarioSinPerfilDeAlumno_responde403() throws Exception {
        when(externalAcademicService.alumnoIdDelUsuario(ALUMNO_USUARIO_ID))
                .thenThrow(new ForbiddenException("El usuario no tiene perfil de alumno"));

        mvc.perform(get("/api/v1/reservas/77").with(alumno())).andExpect(status().isForbidden());
        verifyNoInteractions(queryService);
    }

    @Test
    void estadoInvalido_responde400() throws Exception {
        mvc.perform(get("/api/v1/reservas/mias").param("estado", "PENDIENTE").with(alumno()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void tutor_noPuedeVerReservas_responde403() throws Exception {
        mvc.perform(get("/api/v1/reservas/mias").with(tutor())).andExpect(status().isForbidden());
        verifyNoInteractions(queryService);
    }
}
