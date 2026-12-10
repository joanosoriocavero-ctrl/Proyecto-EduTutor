package edu.upc.sistemas.edututor.academic.interfaces.rest;

import edu.upc.sistemas.edututor.academic.application.internal.commandservices.TutorCommandService;
import edu.upc.sistemas.edututor.academic.application.internal.queryservices.CursoQueryService;
import edu.upc.sistemas.edututor.academic.application.internal.queryservices.TutorQueryService;
import edu.upc.sistemas.edututor.academic.application.internal.queryservices.TutorQueryService.TutorConUsuario;
import edu.upc.sistemas.edututor.academic.domain.model.aggregates.Tutor;
import edu.upc.sistemas.edututor.iam.interfaces.acl.UsuarioInfo;
import edu.upc.sistemas.edututor.shared.infrastructure.security.SecurityConfig;
import edu.upc.sistemas.edututor.support.ControllerTestSupport;
import org.junit.jupiter.api.Test;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TutoresController.class)
@Import(SecurityConfig.class)
class TutoresControllerTest extends ControllerTestSupport {

    @MockitoBean TutorQueryService tutorQueryService;
    @MockitoBean TutorCommandService tutorCommandService;
    @MockitoBean CursoQueryService cursoQueryService;

    private static TutorConUsuario luis(boolean activo) {
        Tutor t = new Tutor(20L, "Matemática", 10);
        ReflectionTestUtils.setField(t, "id", 3L);
        return new TutorConUsuario(t, new UsuarioInfo(20L, "Luis", "Ramos", "luis@horizonte.edu.pe", "TUTOR", activo));
    }

    @Test
    void getAll_coordinadorPuedeVerDesactivados() throws Exception {
        when(tutorQueryService.findAll(5L, false)).thenReturn(List.of(luis(false)));
        when(cursoQueryService.findByIds(anyCollection())).thenReturn(Map.of());

        mvc.perform(get("/api/v1/tutores").param("cursoId", "5").param("soloActivos", "false").with(coordinador()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].activo").value(false));
        verify(tutorQueryService).findAll(5L, false);
    }

    @Test
    void getAll_alumnoSoloVeActivosAunquePidaLoContrario() throws Exception {
        when(tutorQueryService.findAll(null, true)).thenReturn(List.of(luis(true)));
        when(cursoQueryService.findByIds(anyCollection())).thenReturn(Map.of());

        mvc.perform(get("/api/v1/tutores").param("soloActivos", "false").with(alumno()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].activo").value(true));
        verify(tutorQueryService).findAll(null, true);
    }

    @Test
    void getAll_porDefectoSoloActivos() throws Exception {
        when(tutorQueryService.findAll(null, true)).thenReturn(List.of());
        when(cursoQueryService.findByIds(anyCollection())).thenReturn(Map.of());

        mvc.perform(get("/api/v1/tutores").with(coordinador())).andExpect(status().isOk());
        verify(tutorQueryService).findAll(null, true);
    }
}
