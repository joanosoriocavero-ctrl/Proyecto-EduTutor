package edu.upc.sistemas.edututor.sessions.interfaces.rest;

import edu.upc.sistemas.edututor.sessions.application.internal.outboundservices.acl.ExternalAcademicService;
import edu.upc.sistemas.edututor.sessions.application.internal.queryservices.HistorialQueryService;
import edu.upc.sistemas.edututor.sessions.application.internal.queryservices.HistorialQueryService.Solicitante;
import edu.upc.sistemas.edututor.sessions.interfaces.rest.resources.HistorialResource;
import edu.upc.sistemas.edututor.sessions.interfaces.rest.transform.SessionsResourceAssembler;
import edu.upc.sistemas.edututor.shared.infrastructure.security.AuthenticatedUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(value = "/api/v1/alumnos", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Historial", description = "HU12 - Historial de tutorías del alumno")
public class HistorialController {

    private final HistorialQueryService historialQueryService;
    private final ExternalAcademicService externalAcademicService;

    public HistorialController(HistorialQueryService historialQueryService,
                               ExternalAcademicService externalAcademicService) {
        this.historialQueryService = historialQueryService;
        this.externalAcademicService = externalAcademicService;
    }

    @GetMapping("/me/historial")
    @PreAuthorize("hasRole('ALUMNO')")
    @Operation(summary = "Historial del alumno autenticado")
    public HistorialResource miHistorial(@AuthenticationPrincipal AuthenticatedUser user) {
        Long alumnoId = externalAcademicService.alumnoIdDelUsuario(user.id());
        return SessionsResourceAssembler.toResource(
                historialQueryService.findByAlumno(alumnoId, Solicitante.alumno(alumnoId)));
    }

    @GetMapping("/{alumnoId}/historial")
    @PreAuthorize("hasAnyRole('ALUMNO','TUTOR','COORDINADOR')")
    @Operation(summary = "Historial de un alumno (alumno: solo el suyo; tutor: alumnos que atendió)")
    public HistorialResource historial(@PathVariable Long alumnoId, @AuthenticationPrincipal AuthenticatedUser user) {
        return SessionsResourceAssembler.toResource(historialQueryService.findByAlumno(alumnoId, solicitante(user)));
    }

    private Solicitante solicitante(AuthenticatedUser user) {
        return switch (user.rol()) {
            case "ALUMNO" -> Solicitante.alumno(externalAcademicService.alumnoIdDelUsuario(user.id()));
            case "TUTOR" -> Solicitante.tutor(externalAcademicService.tutorIdDelUsuario(user.id()));
            default -> Solicitante.coordinador();
        };
    }
}
