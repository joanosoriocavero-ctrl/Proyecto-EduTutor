package edu.upc.sistemas.edututor.iam.application.internal.commandservices;

import edu.upc.sistemas.edututor.iam.application.internal.outboundservices.HashingService;
import edu.upc.sistemas.edututor.iam.application.internal.outboundservices.acl.ExternalAcademicService;
import edu.upc.sistemas.edututor.iam.domain.model.aggregates.Usuario;
import edu.upc.sistemas.edututor.iam.domain.model.commands.CreateUsuarioCommand;
import edu.upc.sistemas.edututor.iam.domain.model.commands.UpdateUsuarioCommand;
import edu.upc.sistemas.edututor.iam.domain.model.valueobjects.Rol;
import edu.upc.sistemas.edututor.iam.infrastructure.persistence.jpa.repositories.UsuarioRepository;
import edu.upc.sistemas.edututor.shared.domain.exceptions.BusinessRuleException;
import edu.upc.sistemas.edututor.shared.domain.exceptions.ConflictException;
import edu.upc.sistemas.edututor.shared.domain.exceptions.ResourceNotFoundException;
import edu.upc.sistemas.edututor.iam.domain.model.events.UsuarioDesactivadoEvent;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * HU02 - Gestionar usuarios (registro, edición y activación por el coordinador).
 */
@Service
@Transactional
public class UsuarioCommandService {

    private final UsuarioRepository usuarioRepository;
    private final HashingService hashingService;
    private final ExternalAcademicService externalAcademicService;
    private final ApplicationEventPublisher eventPublisher;

    public UsuarioCommandService(UsuarioRepository usuarioRepository, HashingService hashingService,
                                 ExternalAcademicService externalAcademicService,
                                 ApplicationEventPublisher eventPublisher) {
        this.usuarioRepository = usuarioRepository;
        this.hashingService = hashingService;
        this.externalAcademicService = externalAcademicService;
        this.eventPublisher = eventPublisher;
    }

    public Usuario handle(CreateUsuarioCommand command) {
        if (command.rol() == Rol.ALUMNO && command.alumno() == null) {
            throw new BusinessRuleException("Debe indicar los datos del alumno (código, carrera y ciclo)");
        }
        if (command.rol() == Rol.TUTOR && command.tutor() == null) {
            throw new BusinessRuleException("Debe indicar los datos del tutor (especialidad)");
        }
        if (usuarioRepository.existsByEmailIgnoreCase(command.email().trim())) {
            throw new ConflictException("Ya existe un usuario con el correo " + command.email().trim().toLowerCase());
        }
        Usuario usuario = usuarioRepository.save(new Usuario(command.nombres(), command.apellidos(), command.email(),
                hashingService.encode(command.password()), command.rol()));
        switch (usuario.getRol()) {
            case ALUMNO -> externalAcademicService.crearAlumno(usuario.getId(), command.alumno());
            case TUTOR -> externalAcademicService.crearTutor(usuario.getId(), command.tutor());
            case COORDINADOR -> { }
        }
        return usuario;
    }

    public Usuario handle(UpdateUsuarioCommand command) {
        Usuario usuario = getUsuario(command.usuarioId());
        if (usuarioRepository.existsByEmailIgnoreCaseAndIdNot(command.email().trim(), usuario.getId())) {
            throw new ConflictException("Ya existe un usuario con el correo " + command.email().trim().toLowerCase());
        }
        usuario.actualizarDatos(command.nombres(), command.apellidos(), command.email());
        if (usuario.getRol() == Rol.ALUMNO && command.alumno() != null) {
            externalAcademicService.actualizarAlumno(usuario.getId(), command.alumno());
        }
        if (usuario.getRol() == Rol.TUTOR && command.tutor() != null) {
            externalAcademicService.actualizarTutor(usuario.getId(), command.tutor());
        }
        return usuario;
    }

    public Usuario cambiarEstado(Long usuarioId, boolean activo, Long solicitanteId) {
        Usuario usuario = getUsuario(usuarioId);
        if (!activo && usuario.getId().equals(solicitanteId)) {
            throw new BusinessRuleException("No puede desactivar su propia cuenta");
        }
        if (activo) {
            usuario.activar();
        } else if (usuario.isActivo()) {
            usuario.desactivar();
            // HU02 CA3: sus reservas futuras se cancelan
            eventPublisher.publishEvent(new UsuarioDesactivadoEvent(usuario.getId(), usuario.getRol().name()));
        }
        return usuario;
    }

    public void restablecerPassword(Long usuarioId, String nuevaPassword) {
        getUsuario(usuarioId).cambiarPassword(hashingService.encode(nuevaPassword));
    }

    private Usuario getUsuario(Long usuarioId) {
        return usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado"));
    }
}
