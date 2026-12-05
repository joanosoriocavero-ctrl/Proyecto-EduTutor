package edu.upc.sistemas.edututor.tracking.interfaces.rest;

import edu.upc.sistemas.edututor.tracking.application.internal.commandservices.AlertaRiesgoCommandService;
import edu.upc.sistemas.edututor.tracking.application.internal.queryservices.AlertaRiesgoQueryService;
import edu.upc.sistemas.edututor.tracking.domain.model.aggregates.AlertaRiesgo;
import edu.upc.sistemas.edututor.tracking.domain.model.valueobjects.EstadoAlerta;
import edu.upc.sistemas.edututor.tracking.interfaces.rest.resources.ActualizarEstadoAlertaRequest;
import edu.upc.sistemas.edututor.tracking.interfaces.rest.resources.AlertaRiesgoResource;
import edu.upc.sistemas.edututor.tracking.interfaces.rest.resources.CrearAlertaManualRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/alertas")
public class AlertaRiesgoController {

    private final AlertaRiesgoCommandService commandService;
    private final AlertaRiesgoQueryService queryService;

    public AlertaRiesgoController(
            AlertaRiesgoCommandService commandService,
            AlertaRiesgoQueryService queryService
    ) {
        this.commandService = commandService;
        this.queryService = queryService;
    }

    @PostMapping
    public ResponseEntity<AlertaRiesgoResource> crearManual(
            @Valid @RequestBody CrearAlertaManualRequest request
    ) {
        AlertaRiesgo creada = commandService.crearAlertaManual(
                request.alumnoId(),
                request.motivo(),
                request.descripcion()
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(AlertaRiesgoResource.fromEntity(creada));
    }

    @GetMapping
    public ResponseEntity<List<AlertaRiesgoResource>> listar(
            @RequestParam(required = false) EstadoAlerta estado,
            @RequestParam(required = false) Long alumnoId
    ) {
        List<AlertaRiesgo> alertas = (alumnoId != null)
                ? queryService.listarPorAlumno(alumnoId)
                : queryService.listar(estado);

        List<AlertaRiesgoResource> response = alertas.stream()
                .map(AlertaRiesgoResource::fromEntity)
                .toList();

        return ResponseEntity.ok(response);
    }

    @PatchMapping("/{id}/estado")
    public ResponseEntity<AlertaRiesgoResource> actualizarEstado(
            @PathVariable Long id,
            @Valid @RequestBody ActualizarEstadoAlertaRequest request
    ) {
        AlertaRiesgo actualizada = commandService.actualizarEstado(id, request.estado());
        return ResponseEntity.ok(AlertaRiesgoResource.fromEntity(actualizada));
    }
}