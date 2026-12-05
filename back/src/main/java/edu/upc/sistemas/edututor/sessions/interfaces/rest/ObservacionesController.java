package edu.upc.sistemas.edututor.sessions.interfaces.rest;

import edu.upc.sistemas.edututor.sessions.application.internal.commandservices.ObservacionCommandService;
import edu.upc.sistemas.edututor.sessions.application.internal.outboundservices.acl.ExternalAcademicService;
import edu.upc.sistemas.edututor.sessions.application.internal.queryservices.HistorialQueryService;
import edu.upc.sistemas.edututor.sessions.domain.model.commands.RegistrarObservacionCommand;
import edu.upc.sistemas.edututor.sessions.interfaces.rest.resources.ObservacionResource;
import edu.upc.sistemas.edututor.sessions.interfaces.rest.resources.RegistrarObservacionResource;
import edu.upc.sistemas.edututor.sessions.interfaces.rest.transform.SessionsResourceAssembler;
import edu.upc.sistemas.edututor.shared.infrastructure.security.AuthenticatedUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping(value = "/api/v1/sesiones/{sesionId}/observaciones", produces = MediaType.APPLICATION_JSON_VALUE)
@PreAuthorize("hasRole('TUTOR')")
@Tag(name = "Observaciones", description = "HU11 - Registrar observaciones de la sesión")
public class ObservacionesController {

    private final ObservacionCommandService commandService;
    private final HistorialQueryService historialQueryService;
    private final ExternalAcademicService externalAcademicService;

    public ObservacionesController(ObservacionCommandService commandService,
                                   HistorialQueryService historialQueryService,
                                   ExternalAcademicService externalAcademicService) {
        this.commandService = commandService;
        this.historialQueryService = historialQueryService;
        this.externalAcademicService = externalAcademicService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Registra una observación y recomendación en una sesión REALIZADA")
    public ObservacionResource registrar(@PathVariable Long sesionId,
                                         @Valid @RequestBody RegistrarObservacionResource r,
                                         @AuthenticationPrincipal AuthenticatedUser user) {
        Long tutorId = externalAcademicService.tutorIdDelUsuario(user.id());
        return SessionsResourceAssembler.toResource(commandService.handle(
                new RegistrarObservacionCommand(tutorId, sesionId, r.contenido(), r.recomendacion())));
    }

    @GetMapping
    @Operation(summary = "Observaciones registradas en la sesión")
    public List<ObservacionResource> listar(@PathVariable Long sesionId,
                                            @AuthenticationPrincipal AuthenticatedUser user) {
        Long tutorId = externalAcademicService.tutorIdDelUsuario(user.id());
        return historialQueryService.findObservaciones(sesionId, tutorId).stream()
                .map(SessionsResourceAssembler::toResource).toList();
    }
}
