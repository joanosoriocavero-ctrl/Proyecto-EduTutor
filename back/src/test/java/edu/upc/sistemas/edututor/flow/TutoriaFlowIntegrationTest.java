package edu.upc.sistemas.edututor.flow;

import com.jayway.jsonpath.JsonPath;
import edu.upc.sistemas.edututor.support.MutableClock;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.LocalDateTime;
import java.time.ZoneId;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Flujo completo por la API: el coordinador registra usuarios y cursos y los asigna (HU02, HU03, HU04), el tutor publica
 * disponibilidad (HU05), el alumno busca y reserva (HU06, HU07) y el tutor consulta su agenda y
 * registra la asistencia (HU09, HU10).
 */
@SpringBootTest
@AutoConfigureMockMvc
class TutoriaFlowIntegrationTest {

    /** Lunes 7 de diciembre de 2026, 08:00 en Lima. */
    static final LocalDateTime INICIO = LocalDateTime.of(2026, 12, 7, 8, 0);

    @TestConfiguration
    static class ClockTestConfig {
        @Bean
        @Primary
        MutableClock testClock() {
            return new MutableClock(INICIO, ZoneId.of("America/Lima"));
        }
    }

    @Autowired MockMvc mvc;
    @Autowired MutableClock clock;

    @Test
    void flujoCompletoDeTutoria() throws Exception {
        clock.set(INICIO);
        String coord = login("coordinador@horizonte.edu.pe", "Test2026*");

        // HU02 - registrar tutor y alumnos
        String tutorJson = postJson(coord, "/api/v1/usuarios", """
                {"nombres":"Luis","apellidos":"Ramos","email":"luis.flujo@horizonte.edu.pe","password":"Tutor2026",
                 "rol":"TUTOR","tutor":{"especialidad":"Matemática","maxHorasSemana":8}}""")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rol").value("TUTOR"))
                .andExpect(jsonPath("$.tutor.maxHorasSemana").value(8))
                .andReturn().getResponse().getContentAsString();
        int tutorId = JsonPath.read(tutorJson, "$.tutor.id");

        postJson(coord, "/api/v1/usuarios", """
                {"nombres":"Ana","apellidos":"Pérez","email":"ana.flujo@horizonte.edu.pe","password":"Alumno2026",
                 "rol":"ALUMNO","alumno":{"codigo":"F2026001","carrera":"Computación","ciclo":3}}""")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.alumno.codigo").value("F2026001"));
        postJson(coord, "/api/v1/usuarios", """
                {"nombres":"Bruno","apellidos":"Díaz","email":"bruno.flujo@horizonte.edu.pe","password":"Alumno2026",
                 "rol":"ALUMNO","alumno":{"codigo":"F2026002","carrera":"Computación","ciclo":2}}""")
                .andExpect(status().isCreated());

        // correo duplicado -> 409; alumno sin datos -> 422; contraseña débil -> 400
        postJson(coord, "/api/v1/usuarios", """
                {"nombres":"X","apellidos":"Y","email":"ANA.flujo@horizonte.edu.pe","password":"Alumno2026",
                 "rol":"ALUMNO","alumno":{"codigo":"F2026999","carrera":"C","ciclo":1}}""")
                .andExpect(status().isConflict());
        postJson(coord, "/api/v1/usuarios", """
                {"nombres":"X","apellidos":"Y","email":"x.flujo@horizonte.edu.pe","password":"Alumno2026","rol":"ALUMNO"}""")
                .andExpect(status().isUnprocessableContent());
        postJson(coord, "/api/v1/usuarios", """
                {"nombres":"X","apellidos":"Y","email":"x.flujo@horizonte.edu.pe","password":"corta","rol":"COORDINADOR"}""")
                .andExpect(status().isBadRequest());

        // HU04 - curso y asignación al tutor
        String cursoJson = postJson(coord, "/api/v1/cursos", """
                {"codigo":"mat-flujo","nombre":"Matemática Básica","descripcion":"Álgebra y funciones"}""")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.codigo").value("MAT-FLUJO"))
                .andReturn().getResponse().getContentAsString();
        int cursoId = JsonPath.read(cursoJson, "$.id");
        postJson(coord, "/api/v1/cursos", """
                {"codigo":"MAT-FLUJO","nombre":"Otro"}""").andExpect(status().isConflict());

        // HU03 - asignar el curso al tutor (individual y masivo)
        String asignacion = "/api/v1/tutores/" + tutorId + "/cursos/" + cursoId;
        mvc.perform(post(asignacion).header("Authorization", coord))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.cursos[0].codigo").value("MAT-FLUJO"));
        mvc.perform(post(asignacion).header("Authorization", coord)).andExpect(status().isConflict());
        mvc.perform(delete(asignacion).header("Authorization", coord))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cursos", hasSize(0)));
        mvc.perform(delete(asignacion).header("Authorization", coord)).andExpect(status().isNotFound());

        mvc.perform(put("/api/v1/tutores/" + tutorId + "/cursos").header("Authorization", coord)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"cursoIds\":[" + cursoId + "]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cursos[0].codigo").value("MAT-FLUJO"));

        // HU05 - el tutor publica disponibilidad
        String tutor = login("luis.flujo@horizonte.edu.pe", "Tutor2026");
        String bloqueJson = postJson(tutor, "/api/v1/disponibilidades", """
                {"fecha":"2026-12-07","horaInicio":"10:00","horaFin":"11:00","modalidad":"VIRTUAL"}""")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("LIBRE"))
                .andExpect(jsonPath("$.horaInicio").value("10:00"))
                .andReturn().getResponse().getContentAsString();
        int bloqueId = JsonPath.read(bloqueJson, "$.id");

        postJson(tutor, "/api/v1/disponibilidades", """
                {"fecha":"2026-12-07","horaInicio":"10:30","horaFin":"11:30","modalidad":"VIRTUAL"}""")
                .andExpect(status().isConflict());
        postJson(tutor, "/api/v1/disponibilidades", """
                {"fecha":"2026-12-07","horaInicio":"07:00","horaFin":"07:45","modalidad":"VIRTUAL"}""")
                .andExpect(status().isUnprocessableContent());
        postJson(tutor, "/api/v1/disponibilidades", """
                {"fecha":"2026-12-08","horaInicio":"08:00","horaFin":"16:00","modalidad":"PRESENCIAL"}""")
                .andExpect(status().isUnprocessableContent());   // 1 h + 8 h > 8 h semanales

        // un alumno no puede registrar cursos ni disponibilidad
        String ana = login("ana.flujo@horizonte.edu.pe", "Alumno2026");
        postJson(ana, "/api/v1/cursos", "{\"codigo\":\"X1\",\"nombre\":\"X\"}").andExpect(status().isForbidden());
        postJson(ana, "/api/v1/disponibilidades", """
                {"fecha":"2026-12-07","horaInicio":"12:00","horaFin":"13:00","modalidad":"VIRTUAL"}""")
                .andExpect(status().isForbidden());

        // HU06 - el alumno busca horarios del curso
        mvc.perform(get("/api/v1/disponibilidades").param("cursoId", String.valueOf(cursoId))
                        .header("Authorization", ana))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].tutor.nombreCompleto").value("Luis Ramos"));

        // HU07 - reserva; el segundo alumno ya no puede tomar el mismo bloque
        String reserva = """
                {"disponibilidadId":%d,"cursoId":%d,"tema":"Funciones cuadráticas"}""".formatted(bloqueId, cursoId);
        String reservaJson = postJson(ana, "/api/v1/reservas", reserva)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("RESERVADA"))
                .andExpect(jsonPath("$.tutor.nombreCompleto").value("Luis Ramos"))
                .andReturn().getResponse().getContentAsString();
        int sesionId = JsonPath.read(reservaJson, "$.id");

        String bruno = login("bruno.flujo@horizonte.edu.pe", "Alumno2026");
        postJson(bruno, "/api/v1/reservas", reserva).andExpect(status().isConflict());

        mvc.perform(get("/api/v1/disponibilidades").param("cursoId", String.valueOf(cursoId))
                        .header("Authorization", ana))
                .andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(get("/api/v1/reservas/mias").header("Authorization", ana))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].curso.codigo").value("MAT-FLUJO"));
        mvc.perform(get("/api/v1/reservas/" + sesionId).header("Authorization", bruno))
                .andExpect(status().isForbidden());

        // HU09 - agenda del tutor; HU10 - asistencia solo desde la hora de inicio
        mvc.perform(get("/api/v1/agenda").header("Authorization", tutor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].alumno.codigo").value("F2026001"))
                .andExpect(jsonPath("$[0].puedeRegistrarAsistencia").value(false));

        String asistencia = "{\"estado\":\"ASISTIO\"}";
        postJson(tutor, "/api/v1/sesiones/" + sesionId + "/asistencia", asistencia)
                .andExpect(status().isUnprocessableContent());

        clock.set(INICIO.withHour(10).withMinute(5));
        mvc.perform(get("/api/v1/agenda/" + sesionId).header("Authorization", tutor))
                .andExpect(jsonPath("$.puedeRegistrarAsistencia").value(true));
        postJson(tutor, "/api/v1/sesiones/" + sesionId + "/asistencia", asistencia)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("ASISTIO"));
        postJson(tutor, "/api/v1/sesiones/" + sesionId + "/asistencia", asistencia)
                .andExpect(status().isConflict());

        mvc.perform(get("/api/v1/agenda").header("Authorization", tutor))
                .andExpect(jsonPath("$[0].estado").value("REALIZADA"))
                .andExpect(jsonPath("$[0].asistencia.estado").value("ASISTIO"))
                .andExpect(jsonPath("$[0].puedeRegistrarAsistencia").value(false));
        mvc.perform(get("/api/v1/reservas/mias").header("Authorization", ana))
                .andExpect(jsonPath("$[0].estado").value("REALIZADA"));
    }

    @Test
    void sinToken_responde401() throws Exception {
        mvc.perform(get("/api/v1/cursos")).andExpect(status().isUnauthorized());
    }

    @Test
    void me_devuelvePerfilDelUsuarioAutenticado() throws Exception {
        String coord = login("coordinador@horizonte.edu.pe", "Test2026*");
        mvc.perform(get("/api/v1/usuarios/me").header("Authorization", coord))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rol").value("COORDINADOR"))
                .andExpect(jsonPath("$.email").value("coordinador@horizonte.edu.pe"));
    }

    private String login(String email, String password) throws Exception {
        String body = mvc.perform(post("/api/v1/auth/sign-in").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, password)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return "Bearer " + JsonPath.read(body, "$.token");
    }

    private ResultActions postJson(String token, String url, String json) throws Exception {
        return mvc.perform(post(url)
                .header("Authorization", token).contentType(MediaType.APPLICATION_JSON).content(json));
    }
}
