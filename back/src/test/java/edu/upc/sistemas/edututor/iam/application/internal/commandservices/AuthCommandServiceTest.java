package edu.upc.sistemas.edututor.iam.application.internal.commandservices;

import edu.upc.sistemas.edututor.iam.application.internal.outboundservices.HashingService;
import edu.upc.sistemas.edututor.iam.application.internal.outboundservices.TokenService;
import edu.upc.sistemas.edututor.iam.domain.model.aggregates.Usuario;
import edu.upc.sistemas.edututor.iam.domain.model.valueobjects.Rol;
import edu.upc.sistemas.edututor.iam.infrastructure.persistence.jpa.repositories.UsuarioRepository;
import edu.upc.sistemas.edututor.shared.domain.exceptions.ForbiddenException;
import edu.upc.sistemas.edututor.shared.domain.exceptions.UnauthorizedException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthCommandServiceTest {

    @Mock UsuarioRepository usuarioRepository;
    @Mock HashingService hashingService;
    @Mock TokenService tokenService;
    @InjectMocks AuthCommandService service;

    private Usuario alumno() {
        return new Usuario("Ana", "Pérez", "ana@horizonte.edu.pe", "hash", Rol.ALUMNO);
    }

    @Test
    void signIn_credencialesValidas_devuelveToken() {   // HU01-CA1
        Usuario u = alumno();
        when(usuarioRepository.findByEmailIgnoreCase("ana@horizonte.edu.pe")).thenReturn(Optional.of(u));
        when(hashingService.matches("secreto", "hash")).thenReturn(true);
        when(tokenService.generateToken(u)).thenReturn("jwt");

        var result = service.signIn("ana@horizonte.edu.pe", "secreto");

        assertThat(result.token()).isEqualTo("jwt");
        assertThat(result.usuario().getRol()).isEqualTo(Rol.ALUMNO);
    }

    @Test
    void signIn_passwordIncorrecta_lanzaUnauthorized() {   // HU01-CA2
        when(usuarioRepository.findByEmailIgnoreCase("ana@horizonte.edu.pe")).thenReturn(Optional.of(alumno()));
        when(hashingService.matches("mala", "hash")).thenReturn(false);

        assertThatThrownBy(() -> service.signIn("ana@horizonte.edu.pe", "mala"))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessage("Credenciales inválidas");
    }

    @Test
    void signIn_correoInexistente_lanzaUnauthorized() {   // HU01-CA2
        when(usuarioRepository.findByEmailIgnoreCase("x@horizonte.edu.pe")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.signIn("x@horizonte.edu.pe", "secreto"))
                .isInstanceOf(UnauthorizedException.class);
    }

    @Test
    void signIn_usuarioInactivo_lanzaForbidden() {   // HU01-CA3
        Usuario u = alumno();
        u.desactivar();
        when(usuarioRepository.findByEmailIgnoreCase("ana@horizonte.edu.pe")).thenReturn(Optional.of(u));
        when(hashingService.matches("secreto", "hash")).thenReturn(true);

        assertThatThrownBy(() -> service.signIn("ana@horizonte.edu.pe", "secreto"))
                .isInstanceOf(ForbiddenException.class);
    }
}
