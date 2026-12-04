package edu.upc.sistemas.edututor.scheduling.application.internal.commandservices;

import edu.upc.sistemas.edututor.academic.interfaces.acl.TutorInfo;
import edu.upc.sistemas.edututor.scheduling.application.internal.outboundservices.acl.ExternalAcademicService;
import edu.upc.sistemas.edututor.scheduling.domain.model.aggregates.Disponibilidad;
import edu.upc.sistemas.edututor.scheduling.domain.model.commands.RegistrarDisponibilidadCommand;
import edu.upc.sistemas.edututor.scheduling.domain.model.valueobjects.EstadoDisponibilidad;
import edu.upc.sistemas.edututor.scheduling.infrastructure.persistence.jpa.repositories.DisponibilidadRepository;
import edu.upc.sistemas.edututor.shared.domain.exceptions.BusinessRuleException;
import edu.upc.sistemas.edututor.shared.domain.exceptions.ConflictException;
import edu.upc.sistemas.edututor.shared.domain.exceptions.ForbiddenException;
import edu.upc.sistemas.edututor.shared.domain.exceptions.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.*;
import java.time.temporal.TemporalAdjusters;
import java.util.List;

/**
 * HU05 - Registrar disponibilidad del tutor.
 */
@Service
@Transactional
public class DisponibilidadCommandService {

    private final DisponibilidadRepository disponibilidadRepository;
    private final ExternalAcademicService externalAcademicService;
    private final Clock clock;

    public DisponibilidadCommandService(DisponibilidadRepository disponibilidadRepository,
                                        ExternalAcademicService externalAcademicService, Clock clock) {
        this.disponibilidadRepository = disponibilidadRepository;
        this.externalAcademicService = externalAcademicService;
        this.clock = clock;
    }

    public Disponibilidad handle(RegistrarDisponibilidadCommand command) {
        TutorInfo tutor = externalAcademicService.fetchTutor(command.tutorId())
                .orElseThrow(() -> new ResourceNotFoundException("Tutor no encontrado"));
        // Valida rango y duración mínima
        Disponibilidad nueva = new Disponibilidad(tutor.id(), command.fecha(), command.horaInicio(),
                command.horaFin(), command.modalidad());

        if (nueva.yaInicio(LocalDateTime.now(clock))) {
            throw new BusinessRuleException("No se puede registrar disponibilidad en una fecha u hora pasada");
        }

        LocalDate lunes = command.fecha().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        List<Disponibilidad> semana = disponibilidadRepository.findByTutorIdAndFechaBetweenAndEstadoNot(
                tutor.id(), lunes, lunes.plusDays(6), EstadoDisponibilidad.BLOQUEADO);

        boolean traslape = semana.stream()
                .anyMatch(d -> d.seTraslapaCon(command.fecha(), command.horaInicio(), command.horaFin()));
        if (traslape) {
            throw new ConflictException("El horario se cruza con otra disponibilidad registrada");
        }

        long minutosSemana = semana.stream().mapToLong(Disponibilidad::duracionMinutos).sum()
                + nueva.duracionMinutos();
        if (minutosSemana > tutor.maxHorasSemana() * 60L) {
            throw new BusinessRuleException("Supera el máximo de " + tutor.maxHorasSemana()
                    + " horas semanales de tutoría");
        }
        return disponibilidadRepository.save(nueva);
    }

    /** Retira un bloque libre para que ya no se pueda reservar. */
    public void eliminar(Long tutorId, Long disponibilidadId) {
        Disponibilidad disponibilidad = disponibilidadRepository.findById(disponibilidadId)
                .orElseThrow(() -> new ResourceNotFoundException("Disponibilidad no encontrada"));
        if (!disponibilidad.getTutorId().equals(tutorId)) {
            throw new ForbiddenException("La disponibilidad no le pertenece");
        }
        disponibilidad.bloquear();
    }
}
