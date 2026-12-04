package edu.upc.sistemas.edututor.iam.interfaces.rest;

import edu.upc.sistemas.edututor.iam.application.internal.commandservices.UsuarioCommandService;
import edu.upc.sistemas.edututor.iam.application.internal.queryservices.UsuarioQueryService;
import edu.upc.sistemas.edututor.iam.domain.model.commands.CreateUsuarioCommand;
import edu.upc.sistemas.edututor.iam.domain.model.commands.UpdateUsuarioCommand;
import edu.upc.sistemas.edututor.iam.domain.model.valueobjects.Rol;
import edu.upc.sistemas.edututor.iam.interfaces.rest.resources.CreateUsuarioResource;
import edu.upc.sistemas.edututor.iam.interfaces.rest.resources.RestablecerPasswordResource;
import edu.upc.sistemas.edututor.iam.interfaces.rest.resources.UpdateUsuarioResource;
import edu.upc.sistemas.edututor.iam.interfaces.rest.resources.UsuarioResource;
import edu.upc.sistemas.edututor.iam.interfaces.rest.transform.UsuarioResourceAssembler;
import edu.upc.sistemas.edututor.shared.infrastructure.security.AuthenticatedUser;
import edu.upc.sistemas.edututor.shared.interfaces.rest.resources.CambiarEstadoResource;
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
@RequestMapping(value = "/api/v1/usuarios", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Usuarios", description = "HU02 - Gestión de usuarios")
public class UsuariosController {

    private final UsuarioCommandService usuarioCommandService;
    private final UsuarioQueryService usuarioQueryService;

    public UsuariosController(UsuarioCommandService usuarioCommandService, UsuarioQueryService usuarioQueryService) {
        this.usuarioCommandService = usuarioCommandService;
        this.usuarioQueryService = usuarioQueryService;
    }

    @GetMapping("/me")
    @Operation(summary = "Datos y perfil del usuario autenticado")
    public UsuarioResource me(@AuthenticationPrincipal AuthenticatedUser user) {
        return UsuarioResourceAssembler.toResource(usuarioQueryService.findById(user.id()));
    }

    @GetMapping
    @PreAuthorize("hasRole('COORDINADOR')")
    @Operation(summary = "Lista usuarios con filtros por rol, estado y texto (coordinador)")
    public List<UsuarioResource> getAll(@RequestParam(required = false) Rol rol,
                                        @RequestParam(required = false) Boolean activo,
                                        @RequestParam(required = false) String q) {
        return usuarioQueryService.findAll(rol, activo, q).stream()
                .map(UsuarioResourceAssembler::toResource).toList();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('COORDINADOR')")
    @Operation(summary = "Obtiene un usuario (coordinador)")
    public UsuarioResource getById(@PathVariable Long id) {
        return UsuarioResourceAssembler.toResource(usuarioQueryService.findById(id));
    }

    @PostMapping
    @PreAuthorize("hasRole('COORDINADOR')")
    @Operation(summary = "Registra un alumno, tutor o coordinador (coordinador)")
    public ResponseEntity<UsuarioResource> create(@Valid @RequestBody CreateUsuarioResource r) {
        var usuario = usuarioCommandService.handle(new CreateUsuarioCommand(r.nombres(), r.apellidos(), r.email(),
                r.password(), r.rol(), UsuarioResourceAssembler.toDatos(r.alumno()),
                UsuarioResourceAssembler.toDatos(r.tutor())));
        return ResponseEntity.created(URI.create("/api/v1/usuarios/" + usuario.getId()))
                .body(UsuarioResourceAssembler.toResource(usuarioQueryService.findById(usuario.getId())));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('COORDINADOR')")
    @Operation(summary = "Edita los datos de un usuario y su perfil (coordinador)")
    public UsuarioResource update(@PathVariable Long id, @Valid @RequestBody UpdateUsuarioResource r) {
        usuarioCommandService.handle(new UpdateUsuarioCommand(id, r.nombres(), r.apellidos(), r.email(),
                UsuarioResourceAssembler.toDatos(r.alumno()), UsuarioResourceAssembler.toDatos(r.tutor())));
        return UsuarioResourceAssembler.toResource(usuarioQueryService.findById(id));
    }

    @PatchMapping("/{id}/estado")
    @PreAuthorize("hasRole('COORDINADOR')")
    @Operation(summary = "Activa o desactiva un usuario (coordinador)")
    public UsuarioResource cambiarEstado(@PathVariable Long id, @Valid @RequestBody CambiarEstadoResource r,
                                         @AuthenticationPrincipal AuthenticatedUser user) {
        usuarioCommandService.cambiarEstado(id, r.activo(), user.id());
        return UsuarioResourceAssembler.toResource(usuarioQueryService.findById(id));
    }

    @PatchMapping("/{id}/password")
    @PreAuthorize("hasRole('COORDINADOR')")
    @Operation(summary = "Restablece la contraseña de un usuario (coordinador)")
    public ResponseEntity<Void> restablecerPassword(@PathVariable Long id,
                                                    @Valid @RequestBody RestablecerPasswordResource r) {
        usuarioCommandService.restablecerPassword(id, r.password());
        return ResponseEntity.noContent().build();
    }
}
