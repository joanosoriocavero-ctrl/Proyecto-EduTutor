package edu.upc.sistemas.edututor.support;

import edu.upc.sistemas.edututor.iam.application.internal.outboundservices.TokenService;
import edu.upc.sistemas.edututor.iam.infrastructure.persistence.jpa.repositories.UsuarioRepository;
import edu.upc.sistemas.edututor.shared.infrastructure.security.AuthenticatedUser;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.List;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;

/**
 * Base de las pruebas {@code @WebMvcTest}: simula las dependencias del filtro JWT y arma el usuario autenticado
 * igual que lo hace {@code JwtAuthenticationFilter}. Cada prueba importa {@code SecurityConfig} para que
 * se apliquen las reglas reales (401 sin token, 403 por {@code @PreAuthorize}).
 */
public abstract class ControllerTestSupport {

    public static final long COORDINADOR_ID = 1L;
    public static final long TUTOR_USUARIO_ID = 20L;
    public static final long ALUMNO_USUARIO_ID = 30L;

    @Autowired protected MockMvc mvc;
    @MockitoBean protected TokenService tokenService;
    @MockitoBean protected UsuarioRepository usuarioRepository;

    protected static RequestPostProcessor como(String rol, long usuarioId) {
        var principal = new AuthenticatedUser(usuarioId, rol.toLowerCase() + "@horizonte.edu.pe", rol);
        return authentication(new UsernamePasswordAuthenticationToken(principal, null,
                List.of(new SimpleGrantedAuthority("ROLE_" + rol))));
    }

    protected static RequestPostProcessor coordinador() {
        return como("COORDINADOR", COORDINADOR_ID);
    }

    protected static RequestPostProcessor tutor() {
        return como("TUTOR", TUTOR_USUARIO_ID);
    }

    protected static RequestPostProcessor alumno() {
        return como("ALUMNO", ALUMNO_USUARIO_ID);
    }
}
