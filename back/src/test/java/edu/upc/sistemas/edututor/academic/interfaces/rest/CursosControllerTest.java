package edu.upc.sistemas.edututor.academic.interfaces.rest;

import edu.upc.sistemas.edututor.academic.application.internal.commandservices.CursoCommandService;
import edu.upc.sistemas.edututor.academic.application.internal.queryservices.CursoQueryService;
import edu.upc.sistemas.edututor.academic.application.internal.queryservices.TutorQueryService;
import edu.upc.sistemas.edututor.academic.application.internal.queryservices.TutorQueryService.TutorConUsuario;
import edu.upc.sistemas.edututor.academic.domain.model.aggregates.Curso;
import edu.upc.sistemas.edututor.academic.domain.model.aggregates.Tutor;
import edu.upc.sistemas.edututor.academic.domain.model.commands.CreateCursoCommand;
import edu.upc.sistemas.edututor.academic.domain.model.commands.UpdateCursoCommand;
import edu.upc.sistemas.edututor.iam.interfaces.acl.UsuarioInfo;
import edu.upc.sistemas.edututor.shared.domain.exceptions.ConflictException;
import edu.upc.sistemas.edututor.shared.domain.exceptions.ResourceNotFoundException;
import edu.upc.sistemas.edututor.shared.infrastructure.security.SecurityConfig;
import edu.upc.sistemas.edututor.support.ControllerTestSupport;
import org.junit.jupiter.api.Test;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(CursosController.class)
@Import(SecurityConfig.class)
class CursosControllerTest extends ControllerTestSupport {

    @MockitoBean CursoCommandService cursoCommandService;
    @MockitoBean CursoQueryService cursoQueryService;
    @MockitoBean TutorQueryService tutorQueryService;

    private static Curso curso(long id, String codigo, String nombre) {
        Curso c = new Curso(codigo, nombre, "Descripción");
        ReflectionTestUtils.setField(c, "id", id);
        return c;
    }

    @Test
    void getAll_aplicaFiltrosDeEstadoYTexto() throws Exception {
        when(cursoQueryService.findAll(true, "mat")).thenReturn(List.of(curso(5L, "MAT101", "Matemática")));

        mvc.perform(get("/api/v1/cursos").param("activo", "true").param("q", "mat").with(alumno()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].codigo").value("MAT101"))
                .andExpect(jsonPath("$[0].activo").value(true));
    }

    @Test
    void getAll_sinToken_responde401() throws Exception {
        mvc.perform(get("/api/v1/cursos")).andExpect(status().isUnauthorized());
        verifyNoInteractions(cursoQueryService);
    }

    @Test
    void getById_existente_devuelveCurso() throws Exception {
        when(cursoQueryService.findById(5L)).thenReturn(curso(5L, "MAT101", "Matemática"));

        mvc.perform(get("/api/v1/cursos/5").with(tutor()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(5))
                .andExpect(jsonPath("$.nombre").value("Matemática"));
    }

    @Test
    void getById_inexistente_responde404ConFormatoUniforme() throws Exception {
        when(cursoQueryService.findById(99L)).thenThrow(new ResourceNotFoundException("Curso no encontrado"));

        mvc.perform(get("/api/v1/cursos/99").with(alumno()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Curso no encontrado"))
                .andExpect(jsonPath("$.path").value("/api/v1/cursos/99"));
    }

    @Test
    void create_coordinador_responde201ConLocation() throws Exception {
        when(cursoCommandService.handle(any(CreateCursoCommand.class))).thenReturn(curso(7L, "FIS101", "Física"));

        mvc.perform(post("/api/v1/cursos").with(coordinador()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codigo\":\"fis101\",\"nombre\":\"Física\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/v1/cursos/7"))
                .andExpect(jsonPath("$.codigo").value("FIS101"));
        verify(cursoCommandService).handle(new CreateCursoCommand("fis101", "Física", null));
    }

    @Test
    void create_codigoInvalido_responde400() throws Exception {
        mvc.perform(post("/api/v1/cursos").with(coordinador()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codigo\":\"MAT 101\",\"nombre\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
        verifyNoInteractions(cursoCommandService);
    }

    @Test
    void create_alumno_responde403() throws Exception {
        mvc.perform(post("/api/v1/cursos").with(alumno()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codigo\":\"FIS101\",\"nombre\":\"Física\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
        verifyNoInteractions(cursoCommandService);
    }

    @Test
    void update_codigoDuplicado_responde409() throws Exception {
        when(cursoCommandService.handle(any(UpdateCursoCommand.class)))
                .thenThrow(new ConflictException("Ya existe un curso con el código FIS101"));

        mvc.perform(put("/api/v1/cursos/5").with(coordinador()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codigo\":\"FIS101\",\"nombre\":\"Física\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Ya existe un curso con el código FIS101"));
    }

    @Test
    void update_coordinador_devuelveCursoEditado() throws Exception {
        when(cursoCommandService.handle(any(UpdateCursoCommand.class))).thenReturn(curso(5L, "MAT102", "Mate II"));

        mvc.perform(put("/api/v1/cursos/5").with(coordinador()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codigo\":\"MAT102\",\"nombre\":\"Mate II\",\"descripcion\":\"x\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.codigo").value("MAT102"));
        verify(cursoCommandService).handle(new UpdateCursoCommand(5L, "MAT102", "Mate II", "x"));
    }

    @Test
    void cambiarEstado_desactivaCurso() throws Exception {
        Curso c = curso(5L, "MAT101", "Matemática");
        c.desactivar();
        when(cursoCommandService.cambiarEstado(5L, false)).thenReturn(c);

        mvc.perform(patch("/api/v1/cursos/5/estado").with(coordinador()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"activo\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activo").value(false));
    }

    @Test
    void cambiarEstado_sinCampoActivo_responde400() throws Exception {
        mvc.perform(patch("/api/v1/cursos/5/estado").with(coordinador()).contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getTutores_devuelveTutoresActivosConSusCursos() throws Exception {
        Curso mat = curso(5L, "MAT101", "Matemática");
        Tutor t = new Tutor(20L, "Matemática", 10);
        ReflectionTestUtils.setField(t, "id", 3L);
        t.asignarCurso(5L);
        when(cursoQueryService.findById(5L)).thenReturn(mat);
        when(tutorQueryService.findAll(5L, true)).thenReturn(List.of(
                new TutorConUsuario(t, new UsuarioInfo(20L, "Luis", "Ramos", "luis@horizonte.edu.pe", "TUTOR", true))));
        when(cursoQueryService.findByIds(List.of(5L))).thenReturn(Map.of(5L, mat));

        mvc.perform(get("/api/v1/cursos/5/tutores").with(alumno()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nombreCompleto").value("Luis Ramos"))
                .andExpect(jsonPath("$[0].cursos[0].codigo").value("MAT101"));
    }
}
