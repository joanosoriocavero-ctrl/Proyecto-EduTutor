package edu.upc.sistemas.edututor.shared.interfaces.rest;

import edu.upc.sistemas.edututor.shared.domain.exceptions.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.sql.SQLException;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Verifica que cada excepción se traduzca al código HTTP documentado en el README y con el formato
 * uniforme {timestamp, status, error, message, path}.
 */
class GlobalExceptionHandlerTest {

    record Cuerpo(@NotBlank String nombre) {}

    @RestController
    @RequestMapping("/prueba")
    static class PruebaController {
        @GetMapping("/no-encontrado") void noEncontrado() { throw new ResourceNotFoundException("Curso no encontrado"); }
        @GetMapping("/conflicto") void conflicto() { throw new ConflictException("El horario ya no está disponible"); }
        @GetMapping("/regla") void regla() { throw new BusinessRuleException("El ciclo debe estar entre 1 y 10"); }
        @GetMapping("/no-autorizado") void noAutorizado() { throw new UnauthorizedException("Credenciales inválidas"); }
        @GetMapping("/prohibido") void prohibido() { throw new ForbiddenException("La sesión no le pertenece"); }
        @GetMapping("/acceso-denegado") void accesoDenegado() { throw new AccessDeniedException("denied"); }
        @GetMapping("/optimista") void optimista() { throw new OptimisticLockingFailureException("version"); }
        @GetMapping("/integridad") void integridad() {
            throw new DataIntegrityViolationException("dup", new SQLException("unique violation"));
        }
        @GetMapping("/argumento") void argumento() { throw new IllegalArgumentException("x"); }
        @GetMapping("/recurso") void recurso() throws NoResourceFoundException {
            throw new NoResourceFoundException(HttpMethod.GET, "/prueba/recurso", "recurso");
        }
        @GetMapping("/inesperado") void inesperado() { throw new IllegalStateException("boom"); }
        @GetMapping("/numero") int numero(@RequestParam int n) { return n; }
        @GetMapping("/minimo") int minimo(@RequestParam @Min(value = 1, message = "n debe ser al menos 1") int n) { return n; }
        @PostMapping("/cuerpo") String cuerpo(@Valid @RequestBody Cuerpo c) { return c.nombre(); }
    }

    MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.standaloneSetup(new PruebaController())
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    private ResultActions error(String url, int status, String message) throws Exception {
        return mvc.perform(get(url))
                .andExpect(status().is(status))
                .andExpect(jsonPath("$.status").value(status))
                .andExpect(jsonPath("$.error", notNullValue()))
                .andExpect(jsonPath("$.timestamp", notNullValue()))
                .andExpect(jsonPath("$.path").value(url.split("\\?")[0]))
                .andExpect(jsonPath("$.message").value(message));
    }

    @Test
    void validacionDelCuerpo_responde400ConElCampo() throws Exception {
        mvc.perform(post("/prueba/cuerpo").contentType(MediaType.APPLICATION_JSON).content("{\"nombre\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message", containsString("nombre: ")));
    }

    @Test
    void validacionDeParametro_responde400() throws Exception {
        error("/prueba/minimo?n=0", 400, "n debe ser al menos 1");
    }

    @Test
    void parametroFaltante_responde400() throws Exception {
        error("/prueba/numero", 400, "Falta el parámetro 'n'");
    }

    @Test
    void parametroConTipoInvalido_responde400() throws Exception {
        error("/prueba/numero?n=abc", 400, "Valor inválido para 'n'");
    }

    @Test
    void cuerpoIlegible_responde400() throws Exception {
        mvc.perform(post("/prueba/cuerpo").contentType(MediaType.APPLICATION_JSON).content("{nombre"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Solicitud inválida"));
    }

    @Test
    void argumentoIlegal_responde400() throws Exception {
        error("/prueba/argumento", 400, "Solicitud inválida");
    }

    @Test
    void noAutorizado_responde401() throws Exception {
        error("/prueba/no-autorizado", 401, "Credenciales inválidas");
    }

    @Test
    void prohibido_responde403() throws Exception {
        error("/prueba/prohibido", 403, "La sesión no le pertenece");
    }

    @Test
    void accesoDenegadoPorRol_responde403() throws Exception {
        error("/prueba/acceso-denegado", 403, "No tiene permisos para realizar esta acción");
    }

    @Test
    void noEncontrado_responde404() throws Exception {
        error("/prueba/no-encontrado", 404, "Curso no encontrado");
    }

    @Test
    void recursoEstaticoInexistente_responde404() throws Exception {
        error("/prueba/recurso", 404, "Recurso no encontrado");
    }

    @Test
    void metodoNoPermitido_responde405() throws Exception {
        mvc.perform(post("/prueba/conflicto"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.message").value("Método no permitido"));
    }

    @Test
    void conflicto_responde409() throws Exception {
        error("/prueba/conflicto", 409, "El horario ya no está disponible");
    }

    @Test
    void bloqueoOptimista_responde409() throws Exception {
        error("/prueba/optimista", 409, "El registro fue modificado por otro usuario, vuelva a intentarlo");
    }

    @Test
    void integridadDeDatos_responde409() throws Exception {
        error("/prueba/integridad", 409, "La operación entra en conflicto con datos existentes");
    }

    @Test
    void reglaDeNegocio_responde422() throws Exception {
        error("/prueba/regla", 422, "El ciclo debe estar entre 1 y 10");
    }

    @Test
    void errorInesperado_responde500SinDetallesInternos() throws Exception {
        error("/prueba/inesperado", 500, "Ocurrió un error inesperado");
    }
}
