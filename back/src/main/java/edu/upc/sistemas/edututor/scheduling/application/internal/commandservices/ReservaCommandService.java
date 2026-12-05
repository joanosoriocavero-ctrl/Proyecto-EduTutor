package edu.upc.sistemas.edututor.scheduling.application.internal.commandservices;

import edu.upc.sistemas.edututor.academic.interfaces.acl.CursoInfo;
import edu.upc.sistemas.edututor.academic.interfaces.acl.TutorInfo;
import edu.upc.sistemas.edututor.scheduling.application.internal.outboundservices.acl.ExternalAcademicService;
import edu.upc.sistemas.edututor.scheduling.domain.model.aggregates.Disponibilidad;
import edu.upc.sistemas.edututor.scheduling.domain.model.aggregates.SesionTutoria;
import edu.upc.sistemas.edututor.scheduling.domain.model.commands.CancelarReservaCommand;
import edu.upc.sistemas.edututor.scheduling.domain.model.commands.ReprogramarReservaCommand;
import edu.upc.sistemas.edututor.scheduling.domain.model.commands.ReservarSesionCommand;
import edu.upc.sistemas.edututor.scheduling.domain.model.valueobjects.EstadoSesion;
import edu.upc.sistemas.edututor.scheduling.infrastructure.persistence.jpa.repositories.DisponibilidadRepository;
import edu.upc.sistemas.edututor.scheduling.infrastructure.persistence.jpa.repositories.SesionTutoriaRepository;
import edu.upc.sistemas.edututor.shared.domain.exceptions.BusinessRuleException;
import edu.upc.sistemas.edututor.shared.domain.exceptions.ConflictException;
import edu.upc.sistemas.edututor.shared.domain.exceptions.ForbiddenException;
import edu.upc.sistemas.edututor.shared.domain.exceptions.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.List;

/**
 * HU07 - Reservar sesión de tutoría. HU08 - Cancelar o reprogramar reserva.
 */
@Service
@Transactional
public class ReservaCommandService {

    /** Anticipación mínima para reservar un bloque. */
    public static final int HORAS_ANTICIPACION_RESERVA = 2;
    /** Reservas activas permitidas por alumno en una misma semana. */
    public static final int MAX_RESERVAS_SEMANALES = 3;
    /** Con menos horas que estas, la cancelación es tardía. */
    public static final int HORAS_CANCELACION_A_TIEMPO = 24;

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
        Disponibilidad disponibilidad = getDisponibilidad(command.disponibilidadId());
        validarBloqueReservable(disponibilidad);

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

        validarCruceDelAlumno(command.alumnoId(), disponibilidad);
        LocalDate lunes = disponibilidad.getFecha().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        long reservasSemana = sesionRepository.contarEnSemana(command.alumnoId(), EstadoSesion.RESERVADA, lunes,
                lunes.plusDays(6));
        if (reservasSemana >= MAX_RESERVAS_SEMANALES) {
            throw new BusinessRuleException("Límite de " + MAX_RESERVAS_SEMANALES + " reservas semanales");
        }

        disponibilidad.reservar();
        // flush inmediato: si otro alumno reservó el mismo bloque, la versión no coincide y falla aquí (409)
        disponibilidadRepository.saveAndFlush(disponibilidad);
        return sesionRepository.save(new SesionTutoria(disponibilidad.getId(), command.alumnoId(), curso.id(),
                command.tema()));
    }

    /** HU08 CA1/CA2: libera el bloque; si faltan menos de 24 h queda como CANCELADA_TARDIA. */
    public SesionTutoria handle(CancelarReservaCommand command) {
        SesionTutoria sesion = getSesionDelAlumno(command.sesionId(), command.alumnoId());
        Disponibilidad bloque = getDisponibilidad(sesion.getDisponibilidadId());
        LocalDateTime ahora = LocalDateTime.now(clock);
        if (bloque.yaInicio(ahora)) {
            throw new BusinessRuleException("No se puede cancelar una sesión que ya empezó");
        }
        boolean tardia = ahora.plusHours(HORAS_CANCELACION_A_TIEMPO).isAfter(bloque.inicio());
        sesion.cancelar(tardia);
        bloque.liberar();
        disponibilidadRepository.save(bloque);
        return sesionRepository.save(sesion);
    }

    /** HU08 CA3: ocupa el nuevo bloque del mismo tutor y libera el anterior en una sola transacción. */
    public SesionTutoria handle(ReprogramarReservaCommand command) {
        SesionTutoria sesion = getSesionDelAlumno(command.sesionId(), command.alumnoId());
        if (!sesion.estaReservada()) {
            throw new BusinessRuleException("Solo se reprograman sesiones reservadas (estado actual: "
                    + sesion.getEstado() + ")");
        }
        Disponibilidad anterior = getDisponibilidad(sesion.getDisponibilidadId());
        if (anterior.yaInicio(LocalDateTime.now(clock))) {
            throw new BusinessRuleException("No se puede reprogramar una sesión que ya empezó");
        }
        Disponibilidad nueva = getDisponibilidad(command.nuevaDisponibilidadId());
        if (!nueva.getTutorId().equals(anterior.getTutorId())) {
            throw new BusinessRuleException("Solo puede reprogramar a otro horario del mismo tutor");
        }
        validarBloqueReservable(nueva);
        // los bloques de un mismo tutor no se traslapan, así que la sesión actual nunca choca con el nuevo
        validarCruceDelAlumno(command.alumnoId(), nueva);

        sesion.reprogramar(nueva.getId());
        anterior.liberar();
        disponibilidadRepository.save(anterior);
        nueva.reservar();
        disponibilidadRepository.saveAndFlush(nueva);
        return sesionRepository.save(sesion);
    }

    /** HU02 CA3: al desactivar al alumno se cancelan sus reservas que aún no empiezan. */
    public int cancelarReservasFuturasDelAlumno(Long alumnoId) {
        LocalDateTime ahora = LocalDateTime.now(clock);
        int canceladas = 0;
        for (SesionTutoria sesion : sesionRepository.findByAlumnoIdAndEstado(alumnoId, EstadoSesion.RESERVADA)) {
            Disponibilidad bloque = getDisponibilidad(sesion.getDisponibilidadId());
            if (!bloque.yaInicio(ahora)) {
                sesion.cancelar(false);
                bloque.liberar();
                canceladas++;
            }
        }
        return canceladas;
    }

    /** HU02 CA3: al desactivar al tutor se cancelan las sesiones de sus bloques futuros y se bloquean los bloques. */
    public int cancelarAgendaFuturaDelTutor(Long tutorId) {
        LocalDateTime ahora = LocalDateTime.now(clock);
        List<Disponibilidad> futuros = disponibilidadRepository
                .findByTutorIdAndFechaGreaterThanEqual(tutorId, ahora.toLocalDate()).stream()
                .filter(d -> !d.yaInicio(ahora))
                .toList();
        if (futuros.isEmpty()) {
            return 0;
        }
        List<SesionTutoria> sesiones = sesionRepository.findByDisponibilidadIdInAndEstado(
                futuros.stream().map(Disponibilidad::getId).toList(), EstadoSesion.RESERVADA);
        sesiones.forEach(s -> s.cancelar(false));
        futuros.forEach(d -> {
            d.liberar();
            d.bloquear();
        });
        return sesiones.size();
    }

    private void validarBloqueReservable(Disponibilidad disponibilidad) {
        if (!disponibilidad.esLibre()) {
            throw new ConflictException("El horario ya no está disponible");
        }
        LocalDateTime ahora = LocalDateTime.now(clock);
        if (disponibilidad.yaInicio(ahora)) {
            throw new BusinessRuleException("No se puede reservar un horario que ya pasó");
        }
        if (ahora.plusHours(HORAS_ANTICIPACION_RESERVA).isAfter(disponibilidad.inicio())) {
            throw new BusinessRuleException("La reserva debe hacerse con al menos " + HORAS_ANTICIPACION_RESERVA
                    + " horas de anticipación");
        }
    }

    private void validarCruceDelAlumno(Long alumnoId, Disponibilidad disponibilidad) {
        if (sesionRepository.existeCruce(alumnoId, EstadoSesion.RESERVADA, disponibilidad.getFecha(),
                disponibilidad.getHoraInicio(), disponibilidad.getHoraFin())) {
            throw new ConflictException("Ya tiene otra sesión reservada en ese horario");
        }
    }

    private SesionTutoria getSesionDelAlumno(Long sesionId, Long alumnoId) {
        SesionTutoria sesion = sesionRepository.findById(sesionId)
                .orElseThrow(() -> new ResourceNotFoundException("Reserva no encontrada"));
        if (!sesion.getAlumnoId().equals(alumnoId)) {
            throw new ForbiddenException("La reserva no le pertenece");
        }
        return sesion;
    }

    private Disponibilidad getDisponibilidad(Long id) {
        return disponibilidadRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Disponibilidad no encontrada"));
    }
}
