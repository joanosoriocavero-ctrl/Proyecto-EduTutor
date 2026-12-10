package edu.upc.sistemas.edututor.scheduling.interfaces.rest;

import edu.upc.sistemas.edututor.scheduling.application.internal.commandservices.DisponibilidadCommandService;
import edu.upc.sistemas.edututor.scheduling.application.internal.outboundservices.acl.ExternalAcademicService;
import edu.upc.sistemas.edututor.scheduling.application.internal.queryservices.DisponibilidadQueryService;
import edu.upc.sistemas.edututor.scheduling.domain.model.aggregates.Disponibilidad;
import edu.upc.sistemas.edututor.scheduling.domain.model.commands.RegistrarDisponibilidadCommand;
import edu.upc.sistemas.edututor.scheduling.domain.model.valueobjects.Modalidad;
import edu.upc.sistemas.edututor.shared.domain.exceptions.ForbiddenException;
import edu.upc.sistemas.edututor.shared.infrastructure.security.SecurityConfig;
import edu.upc.sistemas.edututor.support.ControllerTestSupport;
import org.junit.jupiter.api.Test;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(DisponibilidadesController.class)
@Import(SecurityConfig.class)
class DisponibilidadesControllerTest extends ControllerTestSupport {

    static final long TUTOR_ID = 3L;

    @MockitoBean DisponibilidadCommandService commandService;
    @MockitoBean DisponibilidadQueryService queryService;
    @MockitoBean ExternalAcademicService externalAcademicService;

    private static Disponibilidad bloque(long id) {
        Disponibilidad d = new Disponibilidad(TUTOR_ID, LocalDate.of(2026, 12, 10), LocalTime.of(10, 0),
                LocalTime.of(11, 0), Modalidad.VIRTUAL);
        ReflectionTestUtils.setField(d, "id", id);
        return d;
    }

    @Test
    void registrar_tutor_usaSuPerfilYResponde201() throws Exception {
        when(externalAcademicService.tutorIdDelUsuario(TUTOR_USUARIO_ID)).thenReturn(TUTOR_ID);
        when(commandService.handle(any(RegistrarDisponibilidadCommand.class))).thenReturn(bloque(11L));

        mvc.perform(post("/api/v1/disponibilidades").with(tutor()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fecha\":\"2026-12-10\",\"horaInicio\":\"10:00\",\"horaFin\":\"11:00\",\"modalidad\":\"VIRTUAL\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/v1/disponibilidades/11"))
                .andExpect(jsonPath("$.estado").value("LIBRE"));
        verify(commandService).handle(new RegistrarDisponibilidadCommand(TUTOR_ID, LocalDate.of(2026, 12, 10),
                LocalTime.of(10, 0), LocalTime.of(11, 0), Modalidad.VIRTUAL));
    }

    @Test
    void registrar_alumno_responde403() throws Exception {
        mvc.perform(post("/api/v1/disponibilidades").with(alumno()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fecha\":\"2026-12-10\",\"horaInicio\":\"10:00\",\"horaFin\":\"11:00\",\"modalidad\":\"VIRTUAL\"}"))
                .andExpect(status().isForbidden());
        verifyNoInteractions(commandService);
    }

    @Test
    void mias_devuelveLosBloquesDelTutorEnElRango() throws Exception {
        when(externalAcademicService.tutorIdDelUsuario(TUTOR_USUARIO_ID)).thenReturn(TUTOR_ID);
        when(queryService.findByTutor(TUTOR_ID, LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 14)))
                .thenReturn(List.of(bloque(11L), bloque(12L)));

        mvc.perform(get("/api/v1/disponibilidades/mias").param("desde", "2026-12-07").param("hasta", "2026-12-14")
                        .with(tutor()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    void eliminar_bloquePropio_responde204() throws Exception {
        when(externalAcademicService.tutorIdDelUsuario(TUTOR_USUARIO_ID)).thenReturn(TUTOR_ID);

        mvc.perform(delete("/api/v1/disponibilidades/11").with(tutor())).andExpect(status().isNoContent());
        verify(commandService).eliminar(TUTOR_ID, 11L);
    }

    @Test
    void eliminar_bloqueAjeno_responde403() throws Exception {
        when(externalAcademicService.tutorIdDelUsuario(TUTOR_USUARIO_ID)).thenReturn(TUTOR_ID);
        doThrow(new ForbiddenException("La disponibilidad no le pertenece")).when(commandService).eliminar(TUTOR_ID, 99L);

        mvc.perform(delete("/api/v1/disponibilidades/99").with(tutor()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("La disponibilidad no le pertenece"));
    }

    @Test
    void buscar_sinCursoId_responde400() throws Exception {
        mvc.perform(get("/api/v1/disponibilidades").with(alumno()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Falta el parámetro 'cursoId'"));
    }

    @Test
    void buscar_conFiltros_delegaEnElServicio() throws Exception {
        when(queryService.buscarLibres(5L, LocalDate.of(2026, 12, 10), Modalidad.PRESENCIAL, 3L)).thenReturn(List.of());

        mvc.perform(get("/api/v1/disponibilidades").param("cursoId", "5").param("fecha", "2026-12-10")
                        .param("modalidad", "PRESENCIAL").param("tutorId", "3").with(coordinador()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }
}
