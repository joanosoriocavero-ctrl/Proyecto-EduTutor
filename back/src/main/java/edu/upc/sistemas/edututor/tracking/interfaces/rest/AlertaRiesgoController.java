package edu.upc.sistemas.edututor.tracking.interfaces.rest;

import edu.upc.sistemas.edututor.tracking.application.internal.commandservices.AlertaRiesgoCommandService;
import edu.upc.sistemas.edututor.tracking.application.internal.outboundservices.acl.ExternalAcademicService;
import edu.upc.sistemas.edututor.tracking.application.internal.queryservices.AlertaRiesgoQueryService;
import edu.upc.sistemas.edututor.tracking.domain.model.aggregates.AlertaRiesgo;
import edu.upc.sistemas.edututor.tracking.domain.model.commands.CrearAlertaManualCommand;
import edu.upc.sistemas.edututor.tracking.domain.model.valueobjects.EstadoAlerta;
import edu.upc.sistemas.edututor.tracking.interfaces.rest.resources.*;
import edu.upc.sistemas.edututor.tracking.interfaces.rest.transform.TrackingResourceAssembler;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping(value = "/api/v1/alertas", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Alertas de riesgo", description = "HU13 - Registrar alerta; HU14 - Consultar alumnos en riesgo")
public class AlertaRiesgoController {

    private final AlertaRiesgoCommandService commandService;
    private final AlertaRiesgoQueryService queryService;
    private final ExternalAcademicService externalAcademicService;

    public AlertaRiesgoController(AlertaRiesgoCommandService commandService, AlertaRiesgoQueryService queryService,
                                  ExternalAcademicService externalAcademicService) {
        this.commandService = commandService;
        this.queryService = queryService;
        this.externalAcademicService = externalAcademicService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('TUTOR','COORDINADOR')")
    @Operation(summary = "Registra una alerta manual (queda ABIERTA); 409 si ya hay una activa por el mismo motivo")
    public ResponseEntity<AlertaRiesgoResource> crear(@Valid @RequestBody CrearAlertaManualRequest r) {
        AlertaRiesgo alerta = commandService.handle(new CrearAlertaManualCommand(r.alumnoId(), r.motivo(),
                r.descripcion()));
        return ResponseEntity.created(URI.create("/api/v1/alertas/" + alerta.getId()))
                .body(conAlumno(alerta));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('TUTOR','COORDINADOR')")
    @Operation(summary = "Alertas paginadas con filtros opcionales por estado, motivo y alumno")
    public PaginaResource<AlertaRiesgoResource> listar(@RequestParam(required = false) EstadoAlerta estado,
                                                       @RequestParam(required = false) String motivo,
                                                       @RequestParam(required = false) Long alumnoId,
                                                       @RequestParam(defaultValue = "0") int page,
                                                       @RequestParam(defaultValue = "20") int size) {
        return TrackingResourceAssembler.toResource(queryService.buscar(estado, motivo, alumnoId, page, size));
    }

    @GetMapping("/alumnos-en-riesgo")
    @PreAuthorize("hasAnyRole('TUTOR','COORDINADOR')")
    @Operation(summary = "Alumnos con alertas ABIERTAS o EN_SEGUIMIENTO")
    public List<AlumnoEnRiesgoResource> alumnosEnRiesgo() {
        return queryService.alumnosEnRiesgo().stream().map(TrackingResourceAssembler::toResource).toList();
    }

    @PatchMapping("/{id}/estado")
    @PreAuthorize("hasRole('COORDINADOR')")
    @Operation(summary = "Pasa la alerta a EN_SEGUIMIENTO o CERRADA")
    public AlertaRiesgoResource cambiarEstado(@PathVariable Long id,
                                              @Valid @RequestBody ActualizarEstadoAlertaRequest r) {
        return conAlumno(commandService.cambiarEstado(id, r.estado()));
    }

    private AlertaRiesgoResource conAlumno(AlertaRiesgo alerta) {
        return TrackingResourceAssembler.toResource(alerta,
                externalAcademicService.fetchAlumno(alerta.getAlumnoId()).orElse(null));
    }
}
