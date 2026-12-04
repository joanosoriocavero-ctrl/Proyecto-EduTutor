package edu.upc.sistemas.edututor.academic.interfaces.rest;

import edu.upc.sistemas.edututor.academic.application.internal.commandservices.CursoCommandService;
import edu.upc.sistemas.edututor.academic.application.internal.queryservices.CursoQueryService;
import edu.upc.sistemas.edututor.academic.application.internal.queryservices.TutorQueryService;
import edu.upc.sistemas.edututor.academic.domain.model.commands.CreateCursoCommand;
import edu.upc.sistemas.edututor.academic.domain.model.commands.UpdateCursoCommand;
import edu.upc.sistemas.edututor.academic.interfaces.rest.resources.CursoResource;
import edu.upc.sistemas.edututor.academic.interfaces.rest.resources.SaveCursoResource;
import edu.upc.sistemas.edututor.academic.interfaces.rest.resources.TutorResource;
import edu.upc.sistemas.edututor.academic.interfaces.rest.transform.CursoResourceAssembler;
import edu.upc.sistemas.edututor.academic.interfaces.rest.transform.TutorResourceAssembler;
import edu.upc.sistemas.edututor.shared.interfaces.rest.resources.CambiarEstadoResource;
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
@RequestMapping(value = "/api/v1/cursos", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Cursos", description = "HU04 - Gestión de cursos")
public class CursosController {

    private final CursoCommandService cursoCommandService;
    private final CursoQueryService cursoQueryService;
    private final TutorQueryService tutorQueryService;

    public CursosController(CursoCommandService cursoCommandService, CursoQueryService cursoQueryService,
                            TutorQueryService tutorQueryService) {
        this.cursoCommandService = cursoCommandService;
        this.cursoQueryService = cursoQueryService;
        this.tutorQueryService = tutorQueryService;
    }

    @GetMapping
    @Operation(summary = "Lista los cursos, con filtro opcional por estado y texto (código o nombre)")
    public List<CursoResource> getAll(@RequestParam(required = false) Boolean activo,
                                      @RequestParam(required = false) String q) {
        return cursoQueryService.findAll(activo, q).stream().map(CursoResourceAssembler::toResource).toList();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtiene un curso")
    public CursoResource getById(@PathVariable Long id) {
        return CursoResourceAssembler.toResource(cursoQueryService.findById(id));
    }

    @PostMapping
    @PreAuthorize("hasRole('COORDINADOR')")
    @Operation(summary = "Registra un curso (coordinador)")
    public ResponseEntity<CursoResource> create(@Valid @RequestBody SaveCursoResource r) {
        var curso = cursoCommandService.handle(new CreateCursoCommand(r.codigo(), r.nombre(), r.descripcion()));
        return ResponseEntity.created(URI.create("/api/v1/cursos/" + curso.getId()))
                .body(CursoResourceAssembler.toResource(curso));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('COORDINADOR')")
    @Operation(summary = "Edita un curso (coordinador)")
    public CursoResource update(@PathVariable Long id, @Valid @RequestBody SaveCursoResource r) {
        var curso = cursoCommandService.handle(new UpdateCursoCommand(id, r.codigo(), r.nombre(), r.descripcion()));
        return CursoResourceAssembler.toResource(curso);
    }

    @PatchMapping("/{id}/estado")
    @PreAuthorize("hasRole('COORDINADOR')")
    @Operation(summary = "Activa o desactiva un curso (coordinador)")
    public CursoResource cambiarEstado(@PathVariable Long id, @Valid @RequestBody CambiarEstadoResource r) {
        return CursoResourceAssembler.toResource(cursoCommandService.cambiarEstado(id, r.activo()));
    }

    @GetMapping("/{id}/tutores")
    @Operation(summary = "Lista los tutores activos que dictan el curso")
    public List<TutorResource> getTutores(@PathVariable Long id) {
        cursoQueryService.findById(id);
        var tutores = tutorQueryService.findAll(id, true);
        var cursos = cursoQueryService.findByIds(tutores.stream()
                .flatMap(t -> t.tutor().getCursoIds().stream()).distinct().toList());
        return tutores.stream().map(t -> TutorResourceAssembler.toResource(t, cursos)).toList();
    }
}
