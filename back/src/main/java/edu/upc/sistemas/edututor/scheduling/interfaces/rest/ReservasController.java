package edu.upc.sistemas.edututor.scheduling.interfaces.rest;

import edu.upc.sistemas.edututor.scheduling.application.internal.commandservices.ReservaCommandService;
import edu.upc.sistemas.edututor.scheduling.application.internal.outboundservices.acl.ExternalAcademicService;
import edu.upc.sistemas.edututor.scheduling.application.internal.queryservices.ReservaQueryService;
import edu.upc.sistemas.edututor.scheduling.domain.model.commands.CancelarReservaCommand;
import edu.upc.sistemas.edututor.scheduling.domain.model.commands.ReprogramarReservaCommand;
import edu.upc.sistemas.edututor.scheduling.domain.model.commands.ReservarSesionCommand;
import edu.upc.sistemas.edututor.scheduling.domain.model.valueobjects.EstadoSesion;
import edu.upc.sistemas.edututor.scheduling.interfaces.rest.resources.ReprogramarReservaResource;
import edu.upc.sistemas.edututor.scheduling.interfaces.rest.resources.ReservaResource;
import edu.upc.sistemas.edututor.scheduling.interfaces.rest.resources.ReservarSesionResource;
import edu.upc.sistemas.edututor.scheduling.interfaces.rest.transform.SchedulingResourceAssembler;
import edu.upc.sistemas.edututor.shared.infrastructure.security.AuthenticatedUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping(value = "/api/v1/reservas", produces = MediaType.APPLICATION_JSON_VALUE)
@PreAuthorize("hasRole('ALUMNO')")
@Tag(name = "Reservas", description = "HU07 - Reservar sesión; HU08 - Cancelar o reprogramar")
public class ReservasController {

    private final ReservaCommandService commandService;
    private final ReservaQueryService queryService;
    private final ExternalAcademicService externalAcademicService;

    public ReservasController(ReservaCommandService commandService, ReservaQueryService queryService,
                              ExternalAcademicService externalAcademicService) {
        this.commandService = commandService;
        this.queryService = queryService;
        this.externalAcademicService = externalAcademicService;
    }

    @PostMapping
    @Operation(summary = "Reserva un horario libre para un curso")
    public ResponseEntity<ReservaResource> reservar(@Valid @RequestBody ReservarSesionResource r,
                                                    @AuthenticationPrincipal AuthenticatedUser user) {
        Long alumnoId = externalAcademicService.alumnoIdDelUsuario(user.id());
        var sesion = commandService.handle(new ReservarSesionCommand(alumnoId, r.disponibilidadId(), r.cursoId(),
                r.tema()));
        return ResponseEntity.created(URI.create("/api/v1/reservas/" + sesion.getId()))
                .body(SchedulingResourceAssembler.toResource(queryService.findByIdForAlumno(sesion.getId(), alumnoId)));
    }

    @GetMapping("/mias")
    @Operation(summary = "Reservas del alumno autenticado (estado opcional)")
    public List<ReservaResource> mias(@RequestParam(required = false) EstadoSesion estado,
                                      @AuthenticationPrincipal AuthenticatedUser user) {
        Long alumnoId = externalAcademicService.alumnoIdDelUsuario(user.id());
        return queryService.findByAlumno(alumnoId, estado).stream()
                .map(SchedulingResourceAssembler::toResource).toList();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Detalle de una reserva del alumno autenticado")
    public ReservaResource getById(@PathVariable Long id, @AuthenticationPrincipal AuthenticatedUser user) {
        Long alumnoId = externalAcademicService.alumnoIdDelUsuario(user.id());
        return SchedulingResourceAssembler.toResource(queryService.findByIdForAlumno(id, alumnoId));
    }

    @PatchMapping("/{id}/cancelar")
    @Operation(summary = "Cancela la reserva; con menos de 24 h queda como CANCELADA_TARDIA")
    public ReservaResource cancelar(@PathVariable Long id, @AuthenticationPrincipal AuthenticatedUser user) {
        Long alumnoId = externalAcademicService.alumnoIdDelUsuario(user.id());
        commandService.handle(new CancelarReservaCommand(alumnoId, id));
        return SchedulingResourceAssembler.toResource(queryService.findByIdForAlumno(id, alumnoId));
    }

    @PatchMapping("/{id}/reprogramar")
    @Operation(summary = "Mueve la reserva a otro horario libre del mismo tutor")
    public ReservaResource reprogramar(@PathVariable Long id, @Valid @RequestBody ReprogramarReservaResource r,
                                       @AuthenticationPrincipal AuthenticatedUser user) {
        Long alumnoId = externalAcademicService.alumnoIdDelUsuario(user.id());
        commandService.handle(new ReprogramarReservaCommand(alumnoId, id, r.disponibilidadId()));
        return SchedulingResourceAssembler.toResource(queryService.findByIdForAlumno(id, alumnoId));
    }
}
