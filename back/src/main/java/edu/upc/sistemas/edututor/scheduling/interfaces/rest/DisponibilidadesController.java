package edu.upc.sistemas.edututor.scheduling.interfaces.rest;

import edu.upc.sistemas.edututor.scheduling.application.internal.commandservices.DisponibilidadCommandService;
import edu.upc.sistemas.edututor.scheduling.application.internal.outboundservices.acl.ExternalAcademicService;
import edu.upc.sistemas.edututor.scheduling.application.internal.queryservices.DisponibilidadQueryService;
import edu.upc.sistemas.edututor.scheduling.domain.model.commands.RegistrarDisponibilidadCommand;
import edu.upc.sistemas.edututor.scheduling.domain.model.valueobjects.Modalidad;
import edu.upc.sistemas.edututor.scheduling.interfaces.rest.resources.DisponibilidadLibreResource;
import edu.upc.sistemas.edututor.scheduling.interfaces.rest.resources.DisponibilidadResource;
import edu.upc.sistemas.edututor.scheduling.interfaces.rest.resources.RegistrarDisponibilidadResource;
import edu.upc.sistemas.edututor.scheduling.interfaces.rest.transform.SchedulingResourceAssembler;
import edu.upc.sistemas.edututor.shared.infrastructure.security.AuthenticatedUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping(value = "/api/v1/disponibilidades", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Disponibilidad", description = "HU05 - Registrar disponibilidad · HU06 - Buscar horarios libres")
public class DisponibilidadesController {

    private final DisponibilidadCommandService commandService;
    private final DisponibilidadQueryService queryService;
    private final ExternalAcademicService externalAcademicService;

    public DisponibilidadesController(DisponibilidadCommandService commandService,
                                      DisponibilidadQueryService queryService,
                                      ExternalAcademicService externalAcademicService) {
        this.commandService = commandService;
        this.queryService = queryService;
        this.externalAcademicService = externalAcademicService;
    }

    @PostMapping
    @PreAuthorize("hasRole('TUTOR')")
    @Operation(summary = "Registra un bloque de disponibilidad del tutor autenticado")
    public ResponseEntity<DisponibilidadResource> registrar(@Valid @RequestBody RegistrarDisponibilidadResource r,
                                                            @AuthenticationPrincipal AuthenticatedUser user) {
        Long tutorId = externalAcademicService.tutorIdDelUsuario(user.id());
        var d = commandService.handle(new RegistrarDisponibilidadCommand(tutorId, r.fecha(), r.horaInicio(),
                r.horaFin(), r.modalidad()));
        return ResponseEntity.created(URI.create("/api/v1/disponibilidades/" + d.getId()))
                .body(SchedulingResourceAssembler.toResource(d));
    }

    @GetMapping("/mias")
    @PreAuthorize("hasRole('TUTOR')")
    @Operation(summary = "Disponibilidad del tutor autenticado (por defecto, desde hoy y 30 días)")
    public List<DisponibilidadResource> mias(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @AuthenticationPrincipal AuthenticatedUser user) {
        Long tutorId = externalAcademicService.tutorIdDelUsuario(user.id());
        return queryService.findByTutor(tutorId, desde, hasta).stream()
                .map(SchedulingResourceAssembler::toResource).toList();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('TUTOR')")
    @Operation(summary = "Retira un bloque libre (no aplica a bloques ya reservados)")
    public ResponseEntity<Void> eliminar(@PathVariable Long id, @AuthenticationPrincipal AuthenticatedUser user) {
        commandService.eliminar(externalAcademicService.tutorIdDelUsuario(user.id()), id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ALUMNO', 'COORDINADOR')")
    @Operation(summary = "Busca horarios libres de tutores para un curso (fecha, modalidad y tutor opcionales)")
    public List<DisponibilidadLibreResource> buscar(
            @RequestParam Long cursoId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @RequestParam(required = false) Modalidad modalidad,
            @RequestParam(required = false) Long tutorId) {
        return queryService.buscarLibres(cursoId, fecha, modalidad, tutorId).stream()
                .map(SchedulingResourceAssembler::toResource).toList();
    }
}
