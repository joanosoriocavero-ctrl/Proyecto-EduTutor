package edu.upc.sistemas.edututor.iam.application.internal.eventhandlers;

import edu.upc.sistemas.edututor.iam.application.internal.outboundservices.HashingService;
import edu.upc.sistemas.edututor.iam.domain.model.aggregates.Usuario;
import edu.upc.sistemas.edututor.iam.domain.model.valueobjects.Rol;
import edu.upc.sistemas.edututor.iam.infrastructure.persistence.jpa.repositories.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Crea el primer coordinador para poder ingresar al sistema y registrar al resto de usuarios.
 */
@Component
public class CoordinadorSeeder {

    private static final Logger log = LoggerFactory.getLogger(CoordinadorSeeder.class);

    private final UsuarioRepository usuarioRepository;
    private final HashingService hashingService;
    private final String email;
    private final String password;

    public CoordinadorSeeder(UsuarioRepository usuarioRepository, HashingService hashingService,
                             @Value("${edututor.seed.coordinador.email}") String email,
                             @Value("${edututor.seed.coordinador.password}") String password) {
        this.usuarioRepository = usuarioRepository;
        this.hashingService = hashingService;
        this.email = email;
        this.password = password;
    }

    @Transactional
    @EventListener(ApplicationReadyEvent.class)
    public void seed() {
        if (usuarioRepository.count() > 0) {
            return;
        }
        usuarioRepository.save(new Usuario("Coordinadora", "de Tutoría", email,
                hashingService.encode(password), Rol.COORDINADOR));
        log.info("Coordinador inicial creado: {}", email);
    }
}
