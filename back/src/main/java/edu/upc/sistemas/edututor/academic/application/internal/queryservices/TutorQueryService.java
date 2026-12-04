package edu.upc.sistemas.edututor.academic.application.internal.queryservices;

import edu.upc.sistemas.edututor.academic.application.internal.outboundservices.acl.ExternalIamService;
import edu.upc.sistemas.edututor.academic.domain.model.aggregates.Tutor;
import edu.upc.sistemas.edututor.academic.infrastructure.persistence.jpa.repositories.TutorRepository;
import edu.upc.sistemas.edututor.iam.interfaces.acl.UsuarioInfo;
import edu.upc.sistemas.edututor.shared.domain.exceptions.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class TutorQueryService {

    /** Tutor junto con sus datos de usuario (nombre, correo, estado). */
    public record TutorConUsuario(Tutor tutor, UsuarioInfo usuario) {}

    private final TutorRepository tutorRepository;
    private final ExternalIamService externalIamService;

    public TutorQueryService(TutorRepository tutorRepository, ExternalIamService externalIamService) {
        this.tutorRepository = tutorRepository;
        this.externalIamService = externalIamService;
    }

    /**
     * @param cursoId      solo tutores que dictan ese curso; null devuelve todos
     * @param soloActivos  excluye tutores cuyo usuario está desactivado
     */
    public List<TutorConUsuario> findAll(Long cursoId, boolean soloActivos) {
        List<Tutor> tutores = cursoId == null ? tutorRepository.findAll() : tutorRepository.findByCursoId(cursoId);
        return withUsuario(tutores).stream()
                .filter(t -> !soloActivos || t.usuario().activo())
                .sorted(Comparator.comparing(t -> t.usuario().nombreCompleto()))
                .toList();
    }

    public TutorConUsuario findById(Long tutorId) {
        Tutor tutor = tutorRepository.findById(tutorId)
                .orElseThrow(() -> new ResourceNotFoundException("Tutor no encontrado"));
        return withUsuario(List.of(tutor)).get(0);
    }

    public List<TutorConUsuario> findByIds(Collection<Long> tutorIds) {
        return withUsuario(tutorRepository.findAllById(tutorIds));
    }

    private List<TutorConUsuario> withUsuario(List<Tutor> tutores) {
        var usuarios = externalIamService.fetchUsuarios(tutores.stream().map(Tutor::getUsuarioId).toList());
        return tutores.stream()
                .filter(t -> usuarios.containsKey(t.getUsuarioId()))
                .map(t -> new TutorConUsuario(t, usuarios.get(t.getUsuarioId())))
                .toList();
    }
}
