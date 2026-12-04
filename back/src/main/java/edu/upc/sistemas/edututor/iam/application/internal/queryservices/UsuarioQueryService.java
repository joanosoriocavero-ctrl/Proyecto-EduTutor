package edu.upc.sistemas.edututor.iam.application.internal.queryservices;

import edu.upc.sistemas.edututor.academic.interfaces.acl.AlumnoInfo;
import edu.upc.sistemas.edututor.academic.interfaces.acl.TutorInfo;
import edu.upc.sistemas.edututor.iam.application.internal.outboundservices.acl.ExternalAcademicService;
import edu.upc.sistemas.edututor.iam.domain.model.aggregates.Usuario;
import edu.upc.sistemas.edututor.iam.domain.model.valueobjects.Rol;
import edu.upc.sistemas.edututor.iam.infrastructure.persistence.jpa.repositories.UsuarioRepository;
import edu.upc.sistemas.edututor.shared.domain.exceptions.ResourceNotFoundException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
@Transactional(readOnly = true)
public class UsuarioQueryService {

    /** Usuario con su perfil académico; alumno y tutor son null si no corresponden al rol. */
    public record UsuarioDetalle(Usuario usuario, AlumnoInfo alumno, TutorInfo tutor) {}

    private final UsuarioRepository usuarioRepository;
    private final ExternalAcademicService externalAcademicService;

    public UsuarioQueryService(UsuarioRepository usuarioRepository, ExternalAcademicService externalAcademicService) {
        this.usuarioRepository = usuarioRepository;
        this.externalAcademicService = externalAcademicService;
    }

    /**
     * @param rol    null no filtra
     * @param activo null no filtra
     * @param q      busca en nombres, apellidos y correo
     */
    public List<UsuarioDetalle> findAll(Rol rol, Boolean activo, String q) {
        String texto = q == null ? "" : q.trim().toLowerCase(Locale.ROOT);
        return usuarioRepository.findAll(Sort.by("apellidos", "nombres")).stream()
                .filter(u -> rol == null || u.getRol() == rol)
                .filter(u -> activo == null || u.isActivo() == activo)
                .filter(u -> texto.isEmpty()
                        || u.nombreCompleto().toLowerCase(Locale.ROOT).contains(texto)
                        || u.getEmail().contains(texto))
                .map(this::detalle)
                .toList();
    }

    public UsuarioDetalle findById(Long usuarioId) {
        return usuarioRepository.findById(usuarioId)
                .map(this::detalle)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado"));
    }

    private UsuarioDetalle detalle(Usuario u) {
        return switch (u.getRol()) {
            case ALUMNO -> new UsuarioDetalle(u, externalAcademicService.fetchAlumno(u.getId()).orElse(null), null);
            case TUTOR -> new UsuarioDetalle(u, null, externalAcademicService.fetchTutor(u.getId()).orElse(null));
            case COORDINADOR -> new UsuarioDetalle(u, null, null);
        };
    }
}
