package edu.upc.sistemas.edututor.iam.interfaces.acl;

import edu.upc.sistemas.edututor.iam.domain.model.aggregates.Usuario;
import edu.upc.sistemas.edututor.iam.infrastructure.persistence.jpa.repositories.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Punto de entrada de IAM para otros bounded contexts (Anti-Corruption Layer).
 */
@Service
@Transactional(readOnly = true)
public class IamContextFacade {

    private final UsuarioRepository usuarioRepository;

    public IamContextFacade(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    public Optional<UsuarioInfo> fetchUsuarioById(Long usuarioId) {
        return usuarioRepository.findById(usuarioId).map(IamContextFacade::toInfo);
    }

    public Map<Long, UsuarioInfo> fetchUsuariosByIds(Collection<Long> usuarioIds) {
        return usuarioRepository.findAllById(usuarioIds).stream()
                .map(IamContextFacade::toInfo)
                .collect(Collectors.toMap(UsuarioInfo::id, Function.identity()));
    }

    private static UsuarioInfo toInfo(Usuario u) {
        return new UsuarioInfo(u.getId(), u.getNombres(), u.getApellidos(), u.getEmail(), u.getRol().name(), u.isActivo());
    }
}
