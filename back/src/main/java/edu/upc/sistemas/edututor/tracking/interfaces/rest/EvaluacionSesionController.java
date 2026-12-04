package edu.upc.sistemas.edututor.tracking.interfaces.rest;

import edu.upc.sistemas.edututor.tracking.application.internal.commandservices.EvaluacionSesionCommandService;
import edu.upc.sistemas.edututor.tracking.domain.model.aggregates.EvaluacionSesion;
import edu.upc.sistemas.edututor.tracking.interfaces.rest.resources.EvaluacionSesionResource;
import edu.upc.sistemas.edututor.tracking.interfaces.rest.resources.RegistrarEvaluacionRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/evaluaciones-sesion")
public class EvaluacionSesionController {

    private final EvaluacionSesionCommandService commandService;

    public EvaluacionSesionController(EvaluacionSesionCommandService commandService) {
        this.commandService = commandService;
    }

    @PostMapping
    public ResponseEntity<EvaluacionSesionResource> registrar(
            @Valid @RequestBody RegistrarEvaluacionRequest request
    ) {
        EvaluacionSesion creada = commandService.registrarEvaluacion(
                request.sesionId(),
                request.puntuacion(),
                request.comentario()
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(EvaluacionSesionResource.fromEntity(creada));
    }

    @GetMapping("/sesion/{sesionId}")
    public ResponseEntity<EvaluacionSesionResource> obtenerPorSesion(@PathVariable Long sesionId) {
        EvaluacionSesion evaluacion = commandService.obtenerPorSesionId(sesionId);
        return ResponseEntity.ok(EvaluacionSesionResource.fromEntity(evaluacion));
    }
}