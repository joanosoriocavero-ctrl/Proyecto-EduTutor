package edu.upc.sistemas.edututor.flow;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * HU02 de punta a punta: el coordinador edita usuarios y su perfil académico, restablece contraseñas y
 * desactiva cuentas (un usuario desactivado ya no puede usar su token).
 */
@SpringBootTest
@AutoConfigureMockMvc
class UsuariosFlowIntegrationTest {

    @Autowired MockMvc mvc;

    @Test
    void gestionDeUsuarios() throws Exception {
        String coord = login("coordinador@horizonte.edu.pe", "Test2026*");

        String alumnoJson = send(coord, post("/api/v1/usuarios"), """
                {"nombres":"Eva","apellidos":"Lima","email":"eva.usuarios@horizonte.edu.pe","password":"Alumno2026",
                 "rol":"ALUMNO","alumno":{"codigo":"U2026001","carrera":"Computación","ciclo":2}}""")
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        int alumnoId = JsonPath.read(alumnoJson, "$.id");
        String tutorJson = send(coord, post("/api/v1/usuarios"), """
                {"nombres":"Raúl","apellidos":"Soto","email":"raul.usuarios@horizonte.edu.pe","password":"Tutor2026",
                 "rol":"TUTOR","tutor":{"especialidad":"Física"}}""")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tutor.maxHorasSemana").value(10))
                .andReturn().getResponse().getContentAsString();
        int tutorId = JsonPath.read(tutorJson, "$.id");

        // edición con perfil académico
        send(coord, put("/api/v1/usuarios/" + alumnoId), """
                {"nombres":"Eva María","apellidos":"Lima","email":"eva.usuarios@horizonte.edu.pe",
                 "alumno":{"codigo":"u2026009","carrera":"Industrial","ciclo":5}}""")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombreCompleto").value("Eva María Lima"))
                .andExpect(jsonPath("$.alumno.codigo").value("U2026009"))
                .andExpect(jsonPath("$.alumno.ciclo").value(5));
        send(coord, put("/api/v1/usuarios/" + tutorId), """
                {"nombres":"Raúl","apellidos":"Soto","email":"raul.usuarios@horizonte.edu.pe",
                 "tutor":{"especialidad":"Química","maxHorasSemana":6}}""")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tutor.especialidad").value("Química"))
                .andExpect(jsonPath("$.tutor.maxHorasSemana").value(6));
        send(coord, put("/api/v1/usuarios/" + tutorId), """
                {"nombres":"Raúl","apellidos":"Soto","email":"raul.usuarios@horizonte.edu.pe",
                 "tutor":{"especialidad":"Química","maxHorasSemana":50}}""")
                .andExpect(status().isBadRequest());
        send(coord, put("/api/v1/usuarios/" + alumnoId), """
                {"nombres":"Eva","apellidos":"Lima","email":"RAUL.usuarios@horizonte.edu.pe"}""")
                .andExpect(status().isConflict());
        send(coord, put("/api/v1/usuarios/999999"), """
                {"nombres":"X","apellidos":"Y","email":"x.usuarios@horizonte.edu.pe"}""")
                .andExpect(status().isNotFound());

        // listado con filtros
        mvc.perform(get("/api/v1/usuarios").param("rol", "TUTOR").param("q", "raúl soto").header("Authorization", coord))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].tutor.especialidad").value("Química"));

        // restablecer contraseña: la nueva funciona y la anterior no
        send(coord, patch("/api/v1/usuarios/" + alumnoId + "/password"), "{\"password\":\"Nueva2026\"}")
                .andExpect(status().isNoContent());
        mvc.perform(post("/api/v1/auth/sign-in").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"eva.usuarios@horizonte.edu.pe\",\"password\":\"Alumno2026\"}"))
                .andExpect(status().isUnauthorized());
        String eva = login("eva.usuarios@horizonte.edu.pe", "Nueva2026");
        mvc.perform(get("/api/v1/usuarios/me").header("Authorization", eva))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.alumno.codigo").value("U2026009"));

        // desactivar: el token deja de servir; reactivar lo devuelve
        send(coord, patch("/api/v1/usuarios/" + alumnoId + "/estado"), "{\"activo\":false}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activo").value(false));
        mvc.perform(get("/api/v1/usuarios/me").header("Authorization", eva)).andExpect(status().isUnauthorized());
        send(coord, patch("/api/v1/usuarios/" + alumnoId + "/estado"), "{\"activo\":true}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activo").value(true));
        mvc.perform(get("/api/v1/usuarios/me").header("Authorization", eva)).andExpect(status().isOk());

        // token inválido -> 401
        mvc.perform(get("/api/v1/usuarios/me").header("Authorization", "Bearer no-es-un-jwt"))
                .andExpect(status().isUnauthorized());
    }

    private String login(String email, String password) throws Exception {
        String body = mvc.perform(post("/api/v1/auth/sign-in").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, password)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return "Bearer " + JsonPath.read(body, "$.token");
    }

    private ResultActions send(String token, org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder req,
                               String json) throws Exception {
        return mvc.perform(req.header("Authorization", token).contentType(MediaType.APPLICATION_JSON).content(json));
    }
}
