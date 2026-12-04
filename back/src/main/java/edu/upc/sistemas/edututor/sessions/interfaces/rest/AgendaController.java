package edu.upc.sistemas.edututor.sessions.interfaces.rest;

import edu.upc.sistemas.edututor.sessions.application.internal.outboundservices.acl.ExternalAcademicService;
import edu.upc.sistemas.edututor.sessions.application.internal.queryservices.AgendaQueryService;
import edu.upc.sistemas.edututor.sessions.interfaces.rest.resources.SesionAgendaResource;
import edu.upc.sistemas.edututor.sessions.interfaces.rest.transform.SessionsResourceAssembler;
import edu.upc.sistemas.edututor.shared.infrastructure.security.AuthenticatedUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping(value = "/api/v1/agenda", produces = MediaType.APPLICATION_JSON_VALUE)
@PreAuthorize("hasRole('TUTOR')")
@Tag(name = "Agenda", description = "HU09 - Agenda de sesiones del tutor")
public class AgendaController {

    private final AgendaQueryService agendaQueryService;
    private final ExternalAcademicService externalAcademicService;

    public AgendaController(AgendaQueryService agendaQueryService, ExternalAcademicService externalAcademicService) {
        this.agendaQueryService = agendaQueryService;
        this.externalAcademicService = externalAcademicService;
    }

    @GetMapping
    @Operation(summary = "Sesiones del tutor autenticado (por defecto, desde hoy y 7 días); estado opcional")
    public List<SesionAgendaResource> getAgenda(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @RequestParam(required = false) String estado,
            @AuthenticationPrincipal AuthenticatedUser user) {
        Long tutorId = externalAcademicService.tutorIdDelUsuario(user.id());
        return agendaQueryService.findByTutor(tutorId, desde, hasta, estado).stream()
                .map(SessionsResourceAssembler::toResource).toList();
    }

    @GetMapping("/{sesionId}")
    @Operation(summary = "Detalle de una sesión de la agenda")
    public SesionAgendaResource getSesion(@PathVariable Long sesionId, @AuthenticationPrincipal AuthenticatedUser user) {
        Long tutorId = externalAcademicService.tutorIdDelUsuario(user.id());
        return SessionsResourceAssembler.toResource(agendaQueryService.findByIdForTutor(sesionId, tutorId));
    }
}
