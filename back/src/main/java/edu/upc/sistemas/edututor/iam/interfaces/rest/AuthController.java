package edu.upc.sistemas.edututor.iam.interfaces.rest;

import edu.upc.sistemas.edututor.iam.application.internal.commandservices.AuthCommandService;
import edu.upc.sistemas.edututor.iam.interfaces.rest.resources.AuthenticatedUserResource;
import edu.upc.sistemas.edututor.iam.interfaces.rest.resources.SignInResource;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(value = "/api/v1/auth", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Autenticación", description = "HU01 - Inicio de sesión")
public class AuthController {

    private final AuthCommandService authCommandService;

    public AuthController(AuthCommandService authCommandService) {
        this.authCommandService = authCommandService;
    }

    @PostMapping("/sign-in")
    @Operation(summary = "Inicia sesión y devuelve un token JWT")
    public ResponseEntity<AuthenticatedUserResource> signIn(@Valid @RequestBody SignInResource resource) {
        var result = authCommandService.signIn(resource.email(), resource.password());
        var u = result.usuario();
        return ResponseEntity.ok(new AuthenticatedUserResource(
                u.getId(), u.nombreCompleto(), u.getEmail(), u.getRol().name(), result.token()));
    }
}
