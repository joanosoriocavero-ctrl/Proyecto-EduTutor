package edu.upc.sistemas.edututor.academic.interfaces.rest;

import edu.upc.sistemas.edututor.academic.application.internal.commandservices.TutorCommandService;
import edu.upc.sistemas.edututor.academic.application.internal.queryservices.CursoQueryService;
import edu.upc.sistemas.edututor.academic.application.internal.queryservices.TutorQueryService;
import edu.upc.sistemas.edututor.academic.application.internal.queryservices.TutorQueryService.TutorConUsuario;
import edu.upc.sistemas.edututor.academic.interfaces.rest.resources.AsignarCursosResource;
import edu.upc.sistemas.edututor.academic.interfaces.rest.resources.TutorResource;
import edu.upc.sistemas.edututor.academic.interfaces.rest.transform.TutorResourceAssembler;
import edu.upc.sistemas.edututor.shared.infrastructure.security.AuthenticatedUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping(value = "/api/v1/tutores", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Tutores", description = "HU04 - Tutores y cursos que dictan")
public class TutoresController {

    private final TutorQueryService tutorQueryService;
    private final TutorCommandService tutorCommandService;
    private final CursoQueryService cursoQueryService;

    public TutoresController(TutorQueryService tutorQueryService, TutorCommandService tutorCommandService,
                             CursoQueryService cursoQueryService) {
        this.tutorQueryService = tutorQueryService;
        this.tutorCommandService = tutorCommandService;
        this.cursoQueryService = cursoQueryService;
    }

    @GetMapping
    @Operation(summary = "Lista tutores; filtra por curso. Solo el coordinador ve también los desactivados")
    public List<TutorResource> getAll(@RequestParam(required = false) Long cursoId,
                                      @RequestParam(defaultValue = "true") boolean soloActivos,
                                      @AuthenticationPrincipal AuthenticatedUser user) {
        boolean esCoordinador = "COORDINADOR".equals(user.rol());
        return toResources(tutorQueryService.findAll(cursoId, soloActivos || !esCoordinador));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtiene un tutor con sus cursos")
    public TutorResource getById(@PathVariable Long id) {
        return toResources(List.of(tutorQueryService.findById(id))).get(0);
    }

    @PutMapping("/{id}/cursos")
    @PreAuthorize("hasRole('COORDINADOR')")
    @Operation(summary = "Define los cursos que dicta el tutor (coordinador)")
    public TutorResource asignarCursos(@PathVariable Long id, @Valid @RequestBody AsignarCursosResource r) {
        tutorCommandService.asignarCursos(id, r.cursoIds());
        return getById(id);
    }

    private List<TutorResource> toResources(List<TutorConUsuario> tutores) {
        var cursos = cursoQueryService.findByIds(tutores.stream()
                .flatMap(t -> t.tutor().getCursoIds().stream()).distinct().toList());
        return tutores.stream().map(t -> TutorResourceAssembler.toResource(t, cursos)).toList();
    }
}
