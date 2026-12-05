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
 * Flujo de Sprint 2 por la API: cancelar y reprogramar (HU08), observaciones (HU11), historial (HU12),
 * alerta automática por 3 inasistencias y alertas manuales (HU13), seguimiento de alertas (HU14),
 * dashboard (HU15) y evaluación de la sesión (HU16).
 */
@SpringBootTest
@AutoConfigureMockMvc
class SeguimientoFlowIntegrationTest {

    /** Lunes 14 de diciembre de 2026, 08:00 en Lima. */
    static final LocalDateTime LUNES = LocalDateTime.of(2026, 12, 14, 8, 0);

    @TestConfiguration
    static class ClockTestConfig {
        @Bean
        @Primary
        MutableClock testClock() {
            return new MutableClock(LUNES, ZoneId.of("America/Lima"));
        }
    }

    @Autowired MockMvc mvc;
    @Autowired MutableClock clock;

    @Test
    void flujoDeSeguimientoAcademico() throws Exception {
        clock.set(LUNES);
        String coord = login("coordinador@horizonte.edu.pe", "Test2026*");

        // datos base: tutor, dos alumnos y un curso asignado al tutor
        String tutorJson = postJson(coord, "/api/v1/usuarios", """
                {"nombres":"Rosa","apellidos":"Vega","email":"rosa.seg@horizonte.edu.pe","password":"Tutor2026",
                 "rol":"TUTOR","tutor":{"especialidad":"Física","maxHorasSemana":10}}""")
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        int tutorId = JsonPath.read(tutorJson, "$.tutor.id");
        String alumnoJson = postJson(coord, "/api/v1/usuarios", """
                {"nombres":"Carla","apellidos":"Soto","email":"carla.seg@horizonte.edu.pe","password":"Alumno2026",
                 "rol":"ALUMNO","alumno":{"codigo":"S2026001","carrera":"Electrónica","ciclo":1}}""")
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        int alumnoId = JsonPath.read(alumnoJson, "$.alumno.id");
        postJson(coord, "/api/v1/usuarios", """
                {"nombres":"Diego","apellidos":"Lara","email":"diego.seg@horizonte.edu.pe","password":"Alumno2026",
                 "rol":"ALUMNO","alumno":{"codigo":"S2026002","carrera":"Electrónica","ciclo":1}}""")
                .andExpect(status().isCreated());
        int cursoId = JsonPath.read(postJson(coord, "/api/v1/cursos", """
                {"codigo":"FIS-SEG","nombre":"Física I"}""")
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(), "$.id");
        mvc.perform(put("/api/v1/tutores/" + tutorId + "/cursos").header("Authorization", coord)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"cursoIds\":[" + cursoId + "]}"))
                .andExpect(status().isOk());

        // el tutor publica bloques de la semana (HU05: máx. 120 min y entre 07:00 y 22:00)
        String tutor = login("rosa.seg@horizonte.edu.pe", "Tutor2026");
        postJson(tutor, "/api/v1/disponibilidades", """
                {"fecha":"2026-12-15","horaInicio":"08:00","horaFin":"10:30","modalidad":"VIRTUAL"}""")
                .andExpect(status().isUnprocessableContent());
        int a = bloque(tutor, "2026-12-14", "10:00", "11:00");
        int b = bloque(tutor, "2026-12-14", "12:00", "13:00");
        int c = bloque(tutor, "2026-12-15", "10:00", "11:00");
        int d = bloque(tutor, "2026-12-16", "10:00", "11:00");
        int e = bloque(tutor, "2026-12-17", "15:00", "16:00");
        int f = bloque(tutor, "2026-12-18", "10:00", "11:00");

        // HU07: máximo 3 reservas activas por semana
        String carla = login("carla.seg@horizonte.edu.pe", "Alumno2026");
        int sesionA = idDe(reservar(carla, a, cursoId).andExpect(status().isCreated()));
        int sesionB = idDe(reservar(carla, b, cursoId).andExpect(status().isCreated()));
        int sesionC = idDe(reservar(carla, c, cursoId).andExpect(status().isCreated()));
        reservar(carla, d, cursoId).andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.message").value("Límite de 3 reservas semanales"));

        // HU08: cancelar con más de 24 h libera el bloque; reprogramar mueve la reserva
        mvc.perform(patch("/api/v1/reservas/" + sesionC + "/cancelar").header("Authorization", carla))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("CANCELADA"));
        mvc.perform(patch("/api/v1/reservas/" + sesionC + "/cancelar").header("Authorization", carla))
                .andExpect(status().isUnprocessableContent());
        int sesionD = idDe(reservar(carla, d, cursoId).andExpect(status().isCreated()));
        mvc.perform(patch("/api/v1/reservas/" + sesionD + "/reprogramar").header("Authorization", carla)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"disponibilidadId\":" + e + "}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fecha").value("2026-12-17"))
                .andExpect(jsonPath("$.horaInicio").value("15:00"));
        String diego = login("diego.seg@horizonte.edu.pe", "Alumno2026");
        mvc.perform(patch("/api/v1/reservas/" + sesionD + "/cancelar").header("Authorization", diego))
                .andExpect(status().isForbidden());

        // HU10 + HU13: dos inasistencias todavía no generan alerta
        clock.set(LUNES.withHour(10).withMinute(5));
        asistencia(tutor, sesionA, "NO_ASISTIO").andExpect(status().isCreated());
        clock.set(LUNES.withHour(12).withMinute(5));
        asistencia(tutor, sesionB, "NO_ASISTIO").andExpect(status().isCreated());
        mvc.perform(get("/api/v1/alertas").header("Authorization", coord).param("alumnoId", "" + alumnoId))
                .andExpect(jsonPath("$.totalElements").value(0));

        int sesionF = idDe(reservar(carla, f, cursoId).andExpect(status().isCreated()));

        // la tercera inasistencia crea la alerta AUTOMATICA
        clock.set(LocalDateTime.of(2026, 12, 17, 15, 5));
        asistencia(tutor, sesionD, "NO_ASISTIO").andExpect(status().isCreated());
        mvc.perform(get("/api/v1/alertas").header("Authorization", coord).param("alumnoId", "" + alumnoId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].origen").value("AUTOMATICA"))
                .andExpect(jsonPath("$.content[0].motivo").value("INASISTENCIA"))
                .andExpect(jsonPath("$.content[0].alumno.codigo").value("S2026001"));

        // HU13: manual del mismo motivo no se duplica; de otro motivo sí; un alumno no puede crear alertas
        postJson(tutor, "/api/v1/alertas", """
                {"alumnoId":%d,"motivo":"inasistencia"}""".formatted(alumnoId)).andExpect(status().isConflict());
        int alertaManual = JsonPath.read(postJson(tutor, "/api/v1/alertas", """
                {"alumnoId":%d,"motivo":"bajo rendimiento","descripcion":"Desaprobó la PC1"}""".formatted(alumnoId))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("ABIERTA"))
                .andExpect(jsonPath("$.motivo").value("BAJO_RENDIMIENTO"))
                .andReturn().getResponse().getContentAsString(), "$.id");
        postJson(carla, "/api/v1/alertas", "{\"alumnoId\":%d,\"motivo\":\"X\"}".formatted(alumnoId))
                .andExpect(status().isForbidden());
        postJson(coord, "/api/v1/alertas", "{\"alumnoId\":999999,\"motivo\":\"X\"}")
                .andExpect(status().isNotFound());

        // HU14: filtros, alumnos en riesgo y cambio de estado (solo coordinador)
        mvc.perform(get("/api/v1/alertas").header("Authorization", coord)
                        .param("motivo", "bajo rendimiento").param("estado", "ABIERTA"))
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].id").value(alertaManual));
        mvc.perform(get("/api/v1/alertas/alumnos-en-riesgo").header("Authorization", coord))
                .andExpect(jsonPath("$[?(@.alumno.codigo == 'S2026001')].totalAlertasActivas").value(2));
        String cambio = "{\"estado\":\"EN_SEGUIMIENTO\"}";
        mvc.perform(patch("/api/v1/alertas/" + alertaManual + "/estado").header("Authorization", tutor)
                        .contentType(MediaType.APPLICATION_JSON).content(cambio))
                .andExpect(status().isForbidden());
        mvc.perform(patch("/api/v1/alertas/" + alertaManual + "/estado").header("Authorization", coord)
                        .contentType(MediaType.APPLICATION_JSON).content(cambio))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("EN_SEGUIMIENTO"));

        // HU10 asistió -> HU11 observación solo en sesiones realizadas
        clock.set(LocalDateTime.of(2026, 12, 18, 10, 5));
        asistencia(tutor, sesionF, "ASISTIO").andExpect(status().isCreated());
        postJson(tutor, "/api/v1/sesiones/" + sesionF + "/observaciones", """
                {"contenido":"Comprende cinemática","recomendacion":"Practicar MRUV"}""")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.recomendacion").value("Practicar MRUV"));
        postJson(tutor, "/api/v1/sesiones/" + sesionA + "/observaciones", "{\"contenido\":\"x\"}")
                .andExpect(status().isUnprocessableContent());
        mvc.perform(get("/api/v1/sesiones/" + sesionF + "/observaciones").header("Authorization", tutor))
                .andExpect(jsonPath("$", hasSize(1)));

        // HU16: evaluar una vez, solo sesiones realizadas propias
        clock.set(LocalDateTime.of(2026, 12, 19, 9, 0));
        postJson(carla, "/api/v1/sesiones/" + sesionF + "/evaluacion", "{\"puntuacion\":5,\"comentario\":\"Excelente\"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.puntuacion").value(5));
        postJson(carla, "/api/v1/sesiones/" + sesionF + "/evaluacion", "{\"puntuacion\":4}")
                .andExpect(status().isConflict());
        postJson(carla, "/api/v1/sesiones/" + sesionA + "/evaluacion", "{\"puntuacion\":4}")
                .andExpect(status().isUnprocessableContent());
        postJson(diego, "/api/v1/sesiones/" + sesionF + "/evaluacion", "{\"puntuacion\":1}")
                .andExpect(status().isForbidden());
        postJson(carla, "/api/v1/sesiones/" + sesionF + "/evaluacion", "{\"puntuacion\":9}")
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/v1/sesiones/" + sesionF + "/evaluacion").header("Authorization", tutor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.comentario").value("Excelente"));

        // HU12: historial del alumno (más reciente primero); otro alumno no puede verlo
        mvc.perform(get("/api/v1/alumnos/me/historial").header("Authorization", carla))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalSesiones").value(5))
                .andExpect(jsonPath("$.sesiones[0].id").value(sesionF))
                .andExpect(jsonPath("$.sesiones[0].asistencia").value("ASISTIO"))
                .andExpect(jsonPath("$.sesiones[0].observaciones[0].contenido").value("Comprende cinemática"))
                .andExpect(jsonPath("$.sesiones[0].tutor.nombreCompleto").value("Rosa Vega"));
        mvc.perform(get("/api/v1/alumnos/" + alumnoId + "/historial").header("Authorization", diego))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/alumnos/" + alumnoId + "/historial").header("Authorization", tutor))
                .andExpect(status().isOk());

        // HU15: dashboard de la semana
        mvc.perform(get("/api/v1/reportes/dashboard").header("Authorization", coord)
                        .param("desde", "2026-12-14").param("hasta", "2026-12-20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sesiones.realizadas").value(1))
                .andExpect(jsonPath("$.sesiones.noAsistio").value(3))
                .andExpect(jsonPath("$.sesiones.canceladas").value(1))
                .andExpect(jsonPath("$.tasaAsistencia").value(25.0))
                .andExpect(jsonPath("$.satisfaccionPromedio").value(5.0))
                .andExpect(jsonPath("$.horasPorTutor[0].nombreCompleto").value("Rosa Vega"))
                .andExpect(jsonPath("$.horasPorTutor[0].horas").value(1.0));
        mvc.perform(get("/api/v1/reportes/dashboard").header("Authorization", carla))
                .andExpect(status().isForbidden());

        // HU14: al cerrar todas sus alertas, el alumno deja de estar en riesgo
        String cerrar = "{\"estado\":\"CERRADA\"}";
        mvc.perform(get("/api/v1/alertas").header("Authorization", coord).param("alumnoId", "" + alumnoId))
                .andExpect(jsonPath("$.totalElements").value(2));
        for (Object id : JsonPath.<java.util.List<Object>>read(mvc.perform(get("/api/v1/alertas")
                        .header("Authorization", coord).param("alumnoId", "" + alumnoId))
                .andReturn().getResponse().getContentAsString(), "$.content[*].id")) {
            mvc.perform(patch("/api/v1/alertas/" + id + "/estado").header("Authorization", coord)
                            .contentType(MediaType.APPLICATION_JSON).content(cerrar))
                    .andExpect(status().isOk());
        }
        mvc.perform(get("/api/v1/alertas/alumnos-en-riesgo").header("Authorization", coord))
                .andExpect(jsonPath("$[?(@.alumno.codigo == 'S2026001')]", hasSize(0)));
    }

    private int bloque(String tutor, String fecha, String inicio, String fin) throws Exception {
        return idDe(postJson(tutor, "/api/v1/disponibilidades", """
                {"fecha":"%s","horaInicio":"%s","horaFin":"%s","modalidad":"VIRTUAL"}""".formatted(fecha, inicio, fin))
                .andExpect(status().isCreated()));
    }

    private ResultActions reservar(String alumno, int bloqueId, int cursoId) throws Exception {
        return postJson(alumno, "/api/v1/reservas", """
                {"disponibilidadId":%d,"cursoId":%d,"tema":"Cinemática"}""".formatted(bloqueId, cursoId));
    }

    private ResultActions asistencia(String tutor, int sesionId, String estado) throws Exception {
        return postJson(tutor, "/api/v1/sesiones/" + sesionId + "/asistencia", "{\"estado\":\"" + estado + "\"}");
    }

    private static int idDe(ResultActions r) throws Exception {
        return JsonPath.read(r.andReturn().getResponse().getContentAsString(), "$.id");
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
