package edu.upc.sistemas.edututor.sessions.interfaces.rest;

import edu.upc.sistemas.edututor.sessions.application.internal.commandservices.AsistenciaCommandService;
import edu.upc.sistemas.edututor.sessions.application.internal.outboundservices.acl.ExternalAcademicService;
import edu.upc.sistemas.edututor.sessions.application.internal.queryservices.AgendaQueryService;
import edu.upc.sistemas.edututor.sessions.domain.model.commands.RegistrarAsistenciaCommand;
import edu.upc.sistemas.edututor.sessions.interfaces.rest.resources.AsistenciaResource;
import edu.upc.sistemas.edututor.sessions.interfaces.rest.resources.RegistrarAsistenciaResource;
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

@RestController
@RequestMapping(value = "/api/v1/sesiones/{sesionId}/asistencia", produces = MediaType.APPLICATION_JSON_VALUE)
@PreAuthorize("hasRole('TUTOR')")
@Tag(name = "Asistencia", description = "HU10 - Registrar asistencia")
public class AsistenciaController {

    private final AsistenciaCommandService asistenciaCommandService;
    private final AgendaQueryService agendaQueryService;
    private final ExternalAcademicService externalAcademicService;

    public AsistenciaController(AsistenciaCommandService asistenciaCommandService,
                                AgendaQueryService agendaQueryService,
                                ExternalAcademicService externalAcademicService) {
        this.asistenciaCommandService = asistenciaCommandService;
        this.agendaQueryService = agendaQueryService;
        this.externalAcademicService = externalAcademicService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Registra la asistencia del alumno; la sesión pasa a REALIZADA o NO_ASISTIO")
    public AsistenciaResource registrar(@PathVariable Long sesionId,
                                        @Valid @RequestBody RegistrarAsistenciaResource r,
                                        @AuthenticationPrincipal AuthenticatedUser user) {
        Long tutorId = externalAcademicService.tutorIdDelUsuario(user.id());
        return SessionsResourceAssembler.toResource(
                asistenciaCommandService.handle(new RegistrarAsistenciaCommand(tutorId, sesionId, r.estado())));
    }

    @GetMapping
    @Operation(summary = "Consulta la asistencia registrada de la sesión")
    public AsistenciaResource get(@PathVariable Long sesionId, @AuthenticationPrincipal AuthenticatedUser user) {
        Long tutorId = externalAcademicService.tutorIdDelUsuario(user.id());
        return SessionsResourceAssembler.toResource(agendaQueryService.findAsistencia(sesionId, tutorId));
    }
}
