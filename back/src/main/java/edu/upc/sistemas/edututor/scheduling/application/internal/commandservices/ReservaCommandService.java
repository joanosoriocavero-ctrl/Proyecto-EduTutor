package edu.upc.sistemas.edututor.scheduling.application.internal.commandservices;

import edu.upc.sistemas.edututor.academic.interfaces.acl.CursoInfo;
import edu.upc.sistemas.edututor.academic.interfaces.acl.TutorInfo;
import edu.upc.sistemas.edututor.scheduling.application.internal.outboundservices.acl.ExternalAcademicService;
import edu.upc.sistemas.edututor.scheduling.domain.model.aggregates.Disponibilidad;
import edu.upc.sistemas.edututor.scheduling.domain.model.aggregates.SesionTutoria;
import edu.upc.sistemas.edututor.scheduling.domain.model.commands.ReservarSesionCommand;
import edu.upc.sistemas.edututor.scheduling.domain.model.valueobjects.EstadoSesion;
import edu.upc.sistemas.edututor.scheduling.infrastructure.persistence.jpa.repositories.DisponibilidadRepository;
import edu.upc.sistemas.edututor.scheduling.infrastructure.persistence.jpa.repositories.SesionTutoriaRepository;
import edu.upc.sistemas.edututor.shared.domain.exceptions.BusinessRuleException;
import edu.upc.sistemas.edututor.shared.domain.exceptions.ConflictException;
import edu.upc.sistemas.edututor.shared.domain.exceptions.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

/**
 * HU07 - Reservar sesión de tutoría.
 */
@Service
@Transactional
public class ReservaCommandService {

    private final SesionTutoriaRepository sesionRepository;
    private final DisponibilidadRepository disponibilidadRepository;
    private final ExternalAcademicService externalAcademicService;
    private final Clock clock;

    public ReservaCommandService(SesionTutoriaRepository sesionRepository,
                                 DisponibilidadRepository disponibilidadRepository,
                                 ExternalAcademicService externalAcademicService, Clock clock) {
        this.sesionRepository = sesionRepository;
        this.disponibilidadRepository = disponibilidadRepository;
        this.externalAcademicService = externalAcademicService;
        this.clock = clock;
    }

    public SesionTutoria handle(ReservarSesionCommand command) {
        Disponibilidad disponibilidad = disponibilidadRepository.findById(command.disponibilidadId())
                .orElseThrow(() -> new ResourceNotFoundException("Disponibilidad no encontrada"));
        if (!disponibilidad.esLibre()) {
            throw new ConflictException("El horario ya no está disponible");
        }
        if (disponibilidad.yaInicio(LocalDateTime.now(clock))) {
            throw new BusinessRuleException("No se puede reservar un horario que ya pasó");
        }

        CursoInfo curso = externalAcademicService.fetchCurso(command.cursoId())
                .orElseThrow(() -> new ResourceNotFoundException("Curso no encontrado"));
        if (!curso.activo()) {
            throw new BusinessRuleException("El curso no está activo");
        }
        TutorInfo tutor = externalAcademicService.fetchTutor(disponibilidad.getTutorId())
                .orElseThrow(() -> new ResourceNotFoundException("Tutor no encontrado"));
        if (!tutor.activo()) {
            throw new BusinessRuleException("El tutor no está activo");
        }
        if (!tutor.dictaCurso(curso.id())) {
            throw new BusinessRuleException("El tutor no dicta el curso " + curso.nombre());
        }

        if (sesionRepository.existeCruce(command.alumnoId(), EstadoSesion.RESERVADA, disponibilidad.getFecha(),
                disponibilidad.getHoraInicio(), disponibilidad.getHoraFin())) {
            throw new ConflictException("Ya tiene otra sesión reservada en ese horario");
        }

        disponibilidad.reservar();
        // flush inmediato: si otro alumno reservó el mismo bloque, la versión no coincide y falla aquí (409)
        disponibilidadRepository.saveAndFlush(disponibilidad);
        return sesionRepository.save(new SesionTutoria(disponibilidad.getId(), command.alumnoId(), curso.id(),
                command.tema()));
    }
}
