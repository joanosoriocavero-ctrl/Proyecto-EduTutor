package edu.upc.sistemas.edututor.iam.application.internal.commandservices;

import edu.upc.sistemas.edututor.iam.application.internal.outboundservices.HashingService;
import edu.upc.sistemas.edututor.iam.application.internal.outboundservices.TokenService;
import edu.upc.sistemas.edututor.iam.domain.model.aggregates.Usuario;
import edu.upc.sistemas.edututor.iam.infrastructure.persistence.jpa.repositories.UsuarioRepository;
import edu.upc.sistemas.edututor.shared.domain.exceptions.ForbiddenException;
import edu.upc.sistemas.edututor.shared.domain.exceptions.UnauthorizedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * HU01 - Iniciar sesión.
 */
@Service
public class AuthCommandService {

    public record SignInResult(Usuario usuario, String token) {}

    private final UsuarioRepository usuarioRepository;
    private final HashingService hashingService;
    private final TokenService tokenService;

    public AuthCommandService(UsuarioRepository usuarioRepository,
                              HashingService hashingService,
                              TokenService tokenService) {
        this.usuarioRepository = usuarioRepository;
        this.hashingService = hashingService;
        this.tokenService = tokenService;
    }

    @Transactional(readOnly = true)
    public SignInResult signIn(String email, String password) {
        // CA2: mismo mensaje si falla el correo o la contraseña
        Usuario usuario = usuarioRepository.findByEmailIgnoreCase(email.trim())
                .filter(u -> hashingService.matches(password, u.getPasswordHash()))
                .orElseThrow(() -> new UnauthorizedException("Credenciales inválidas"));
        // CA3: usuario desactivado
        if (!usuario.isActivo()) {
            throw new ForbiddenException("La cuenta se encuentra desactivada");
        }
        return new SignInResult(usuario, tokenService.generateToken(usuario));
    }
}
