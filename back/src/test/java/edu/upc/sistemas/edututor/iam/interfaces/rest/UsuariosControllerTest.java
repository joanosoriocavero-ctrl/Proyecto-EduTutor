package edu.upc.sistemas.edututor.iam.interfaces.rest;

import edu.upc.sistemas.edututor.academic.interfaces.acl.AlumnoInfo;
import edu.upc.sistemas.edututor.academic.interfaces.acl.TutorInfo;
import edu.upc.sistemas.edututor.iam.application.internal.commandservices.UsuarioCommandService;
import edu.upc.sistemas.edututor.iam.application.internal.queryservices.UsuarioQueryService;
import edu.upc.sistemas.edututor.iam.application.internal.queryservices.UsuarioQueryService.UsuarioDetalle;
import edu.upc.sistemas.edututor.iam.domain.model.aggregates.Usuario;
import edu.upc.sistemas.edututor.iam.domain.model.commands.CreateUsuarioCommand;
import edu.upc.sistemas.edututor.iam.domain.model.commands.DatosAlumno;
import edu.upc.sistemas.edututor.iam.domain.model.commands.DatosTutor;
import edu.upc.sistemas.edututor.iam.domain.model.commands.UpdateUsuarioCommand;
import edu.upc.sistemas.edututor.iam.domain.model.valueobjects.Rol;
import edu.upc.sistemas.edututor.shared.domain.exceptions.BusinessRuleException;
import edu.upc.sistemas.edututor.shared.infrastructure.security.SecurityConfig;
import edu.upc.sistemas.edututor.support.ControllerTestSupport;
import org.junit.jupiter.api.Test;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Set;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(UsuariosController.class)
@Import(SecurityConfig.class)
class UsuariosControllerTest extends ControllerTestSupport {

    @MockitoBean UsuarioCommandService usuarioCommandService;
    @MockitoBean UsuarioQueryService usuarioQueryService;

    private static Usuario usuario(long id, String nombres, Rol rol) {
        Usuario u = new Usuario(nombres, "Pérez", nombres.toLowerCase() + "@horizonte.edu.pe", "hash", rol);
        ReflectionTestUtils.setField(u, "id", id);
        return u;
    }

    private static UsuarioDetalle alumnoAna() {
        return new UsuarioDetalle(usuario(30L, "Ana", Rol.ALUMNO),
                new AlumnoInfo(4L, 30L, "A2026001", "Ana Pérez", "ana@horizonte.edu.pe", "Computación", 3, true), null);
    }

    private static UsuarioDetalle tutorLuis() {
        return new UsuarioDetalle(usuario(20L, "Luis", Rol.TUTOR), null,
                new TutorInfo(3L, 20L, "Luis Pérez", "luis@horizonte.edu.pe", "Matemática", 12, true, Set.of(5L)));
    }

    @Test
    void me_devuelveElPerfilDelUsuarioAutenticado() throws Exception {
        when(usuarioQueryService.findById(ALUMNO_USUARIO_ID)).thenReturn(alumnoAna());

        mvc.perform(get("/api/v1/usuarios/me").with(alumno()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rol").value("ALUMNO"))
                .andExpect(jsonPath("$.alumno.codigo").value("A2026001"))
                .andExpect(jsonPath("$.tutor").doesNotExist());
    }

    @Test
    void getAll_coordinador_pasaLosFiltros() throws Exception {
        when(usuarioQueryService.findAll(Rol.TUTOR, true, "luis")).thenReturn(List.of(tutorLuis()));

        mvc.perform(get("/api/v1/usuarios").param("rol", "TUTOR").param("activo", "true").param("q", "luis")
                        .with(coordinador()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].tutor.especialidad").value("Matemática"))
                .andExpect(jsonPath("$[0].tutor.maxHorasSemana").value(12));
    }

    @Test
    void getAll_rolInvalido_responde400() throws Exception {
        mvc.perform(get("/api/v1/usuarios").param("rol", "ADMIN").with(coordinador()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Valor inválido para 'rol'"));
    }

    @Test
    void getAll_tutor_responde403() throws Exception {
        mvc.perform(get("/api/v1/usuarios").with(tutor())).andExpect(status().isForbidden());
        verifyNoInteractions(usuarioQueryService);
    }

    @Test
    void getById_coordinador_devuelveUsuario() throws Exception {
        when(usuarioQueryService.findById(30L)).thenReturn(alumnoAna());

        mvc.perform(get("/api/v1/usuarios/30").with(coordinador()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombreCompleto").value("Ana Pérez"));
    }

    @Test
    void create_alumno_responde201YEnviaLosDatosDelPerfil() throws Exception {
        when(usuarioCommandService.handle(any(CreateUsuarioCommand.class))).thenReturn(usuario(30L, "Ana", Rol.ALUMNO));
        when(usuarioQueryService.findById(30L)).thenReturn(alumnoAna());

        mvc.perform(post("/api/v1/usuarios").with(coordinador()).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombres":"Ana","apellidos":"Pérez","email":"ana@horizonte.edu.pe","password":"Alumno2026",
                                 "rol":"ALUMNO","alumno":{"codigo":"A2026001","carrera":"Computación","ciclo":3}}"""))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/v1/usuarios/30"))
                .andExpect(jsonPath("$.alumno.ciclo").value(3));
        verify(usuarioCommandService).handle(new CreateUsuarioCommand("Ana", "Pérez", "ana@horizonte.edu.pe",
                "Alumno2026", Rol.ALUMNO, new DatosAlumno("A2026001", "Computación", 3), null));
    }

    @Test
    void create_passwordSinNumero_responde400ConElCampo() throws Exception {
        mvc.perform(post("/api/v1/usuarios").with(coordinador()).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombres":"Ana","apellidos":"Pérez","email":"ana@horizonte.edu.pe","password":"SoloLetras",
                                 "rol":"COORDINADOR"}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("password: debe tener al menos una letra y un número"));
        verifyNoInteractions(usuarioCommandService);
    }

    @Test
    void update_tutor_actualizaDatosYPerfil() throws Exception {
        when(usuarioQueryService.findById(20L)).thenReturn(tutorLuis());

        mvc.perform(put("/api/v1/usuarios/20").with(coordinador()).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombres":"Luis","apellidos":"Pérez","email":"luis@horizonte.edu.pe",
                                 "tutor":{"especialidad":"Matemática","maxHorasSemana":12}}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(20));
        verify(usuarioCommandService).handle(new UpdateUsuarioCommand(20L, "Luis", "Pérez", "luis@horizonte.edu.pe",
                null, new DatosTutor("Matemática", 12)));
    }

    @Test
    void cambiarEstado_enviaAlCoordinadorComoSolicitante() throws Exception {
        when(usuarioQueryService.findById(30L)).thenReturn(alumnoAna());

        mvc.perform(patch("/api/v1/usuarios/30/estado").with(coordinador()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"activo\":false}"))
                .andExpect(status().isOk());
        verify(usuarioCommandService).cambiarEstado(30L, false, COORDINADOR_ID);
    }

    @Test
    void cambiarEstado_propiaCuenta_responde422() throws Exception {
        when(usuarioCommandService.cambiarEstado(COORDINADOR_ID, false, COORDINADOR_ID))
                .thenThrow(new BusinessRuleException("No puede desactivar su propia cuenta"));

        mvc.perform(patch("/api/v1/usuarios/1/estado").with(coordinador()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"activo\":false}"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.message").value("No puede desactivar su propia cuenta"));
    }

    @Test
    void restablecerPassword_responde204() throws Exception {
        mvc.perform(patch("/api/v1/usuarios/30/password").with(coordinador()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"password\":\"Nueva2026\"}"))
                .andExpect(status().isNoContent());
        verify(usuarioCommandService).restablecerPassword(30L, "Nueva2026");
    }

    @Test
    void restablecerPassword_cuerpoIlegible_responde400() throws Exception {
        mvc.perform(patch("/api/v1/usuarios/30/password").with(coordinador()).contentType(MediaType.APPLICATION_JSON)
                        .content("{password"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Solicitud inválida"));
        verifyNoInteractions(usuarioCommandService);
    }
}
