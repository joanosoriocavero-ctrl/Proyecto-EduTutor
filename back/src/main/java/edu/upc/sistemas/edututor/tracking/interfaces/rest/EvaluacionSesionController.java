package edu.upc.sistemas.edututor.tracking.interfaces.rest;

import edu.upc.sistemas.edututor.shared.infrastructure.security.AuthenticatedUser;
import edu.upc.sistemas.edututor.tracking.application.internal.commandservices.EvaluacionSesionCommandService;
import edu.upc.sistemas.edututor.tracking.application.internal.outboundservices.acl.ExternalAcademicService;
import edu.upc.sistemas.edututor.tracking.application.internal.queryservices.EvaluacionSesionQueryService;
import edu.upc.sistemas.edututor.tracking.domain.model.commands.RegistrarEvaluacionCommand;
import edu.upc.sistemas.edututor.tracking.interfaces.rest.resources.EvaluacionSesionResource;
import edu.upc.sistemas.edututor.tracking.interfaces.rest.resources.RegistrarEvaluacionRequest;
import edu.upc.sistemas.edututor.tracking.interfaces.rest.transform.TrackingResourceAssembler;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(value = "/api/v1/sesiones/{sesionId}/evaluacion", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Evaluaciones", description = "HU16 - Evaluar sesión de tutoría")
public class EvaluacionSesionController {

    private final EvaluacionSesionCommandService commandService;
    private final EvaluacionSesionQueryService queryService;
    private final ExternalAcademicService externalAcademicService;

    public EvaluacionSesionController(EvaluacionSesionCommandService commandService,
                                      EvaluacionSesionQueryService queryService,
                                      ExternalAcademicService externalAcademicService) {
        this.commandService = commandService;
        this.queryService = queryService;
        this.externalAcademicService = externalAcademicService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ALUMNO')")
    @Operation(summary = "Califica de 1 a 5 una sesión REALIZADA, dentro de los 7 días siguientes")
    public EvaluacionSesionResource evaluar(@PathVariable Long sesionId,
                                            @Valid @RequestBody RegistrarEvaluacionRequest r,
                                            @AuthenticationPrincipal AuthenticatedUser user) {
        Long alumnoId = externalAcademicService.alumnoIdDelUsuario(user.id());
        return TrackingResourceAssembler.toResource(commandService.handle(
                new RegistrarEvaluacionCommand(alumnoId, sesionId, r.puntuacion(), r.comentario())));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ALUMNO','TUTOR','COORDINADOR')")
    @Operation(summary = "Evaluación de la sesión (404 si aún no se evalúa)")
    public EvaluacionSesionResource get(@PathVariable Long sesionId, @AuthenticationPrincipal AuthenticatedUser user) {
        Long alumnoId = "ALUMNO".equals(user.rol()) ? externalAcademicService.alumnoIdDelUsuario(user.id()) : null;
        Long tutorId = "TUTOR".equals(user.rol()) ? externalAcademicService.tutorIdDelUsuario(user.id()) : null;
        return TrackingResourceAssembler.toResource(queryService.findBySesion(sesionId, alumnoId, tutorId));
    }
}
