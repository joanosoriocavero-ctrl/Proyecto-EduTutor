package edu.upc.sistemas.edututor.sessions.application.internal.commandservices;

import edu.upc.sistemas.edututor.scheduling.interfaces.acl.SesionInfo;
import edu.upc.sistemas.edututor.sessions.application.internal.outboundservices.acl.ExternalSchedulingService;
import edu.upc.sistemas.edututor.sessions.domain.model.aggregates.Asistencia;
import edu.upc.sistemas.edututor.sessions.domain.model.commands.RegistrarAsistenciaCommand;
import edu.upc.sistemas.edututor.sessions.domain.model.valueobjects.EstadoAsistencia;
import edu.upc.sistemas.edututor.sessions.infrastructure.persistence.jpa.repositories.AsistenciaRepository;
import edu.upc.sistemas.edututor.shared.domain.exceptions.BusinessRuleException;
import edu.upc.sistemas.edututor.shared.domain.exceptions.ConflictException;
import edu.upc.sistemas.edututor.shared.domain.exceptions.ForbiddenException;
import edu.upc.sistemas.edututor.support.MutableClock;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import edu.upc.sistemas.edututor.sessions.domain.model.events.InasistenciaRegistradaEvent;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AsistenciaCommandServiceTest {

    @Mock AsistenciaRepository asistenciaRepository;
    @Mock ExternalSchedulingService externalSchedulingService;
    @Mock ApplicationEventPublisher eventPublisher;
    MutableClock clock;
    AsistenciaCommandService service;

    @BeforeEach
    void setUp() {
        clock = new MutableClock(LocalDateTime.of(2026, 12, 9, 10, 5), ZoneId.of("America/Lima"));
        service = new AsistenciaCommandService(asistenciaRepository, externalSchedulingService, eventPublisher, clock);
    }

    private SesionInfo sesion(Long tutorId, String estado) {
        return new SesionInfo(30L, 20L, tutorId, 5L, 3L, "Derivadas", estado, LocalDate.of(2026, 12, 9),
                LocalTime.of(10, 0), LocalTime.of(11, 0), "VIRTUAL");
    }

    @Test
    void registrarAsistio_guardaYMarcaSesionRealizada() {
        when(externalSchedulingService.getSesion(30L)).thenReturn(sesion(1L, "RESERVADA"));
        when(asistenciaRepository.save(any(Asistencia.class))).thenAnswer(inv -> inv.getArgument(0));

        Asistencia a = service.handle(new RegistrarAsistenciaCommand(1L, 30L, EstadoAsistencia.ASISTIO));

        assertThat(a.getEstado()).isEqualTo(EstadoAsistencia.ASISTIO);
        assertThat(a.getRegistradoEn()).isEqualTo(LocalDateTime.of(2026, 12, 9, 10, 5));
        verify(externalSchedulingService).marcarRealizada(30L);
    }

    @Test
    void registrarTardanza_cuentaComoRealizada() {
        when(externalSchedulingService.getSesion(30L)).thenReturn(sesion(1L, "RESERVADA"));
        when(asistenciaRepository.save(any(Asistencia.class))).thenAnswer(inv -> inv.getArgument(0));

        service.handle(new RegistrarAsistenciaCommand(1L, 30L, EstadoAsistencia.TARDANZA));

        verify(externalSchedulingService).marcarRealizada(30L);
    }

    @Test
    void registrarNoAsistio_marcaSesionNoAsistio() {
        when(externalSchedulingService.getSesion(30L)).thenReturn(sesion(1L, "RESERVADA"));
        when(asistenciaRepository.save(any(Asistencia.class))).thenAnswer(inv -> inv.getArgument(0));

        service.handle(new RegistrarAsistenciaCommand(1L, 30L, EstadoAsistencia.NO_ASISTIO));

        verify(externalSchedulingService).marcarNoAsistio(30L);
        verify(externalSchedulingService, never()).marcarRealizada(any());
        verify(eventPublisher).publishEvent(new InasistenciaRegistradaEvent(30L, 5L));
    }

    @Test
    void sesionDeOtroTutor_lanzaForbidden() {
        when(externalSchedulingService.getSesion(30L)).thenReturn(sesion(2L, "RESERVADA"));

        assertThatThrownBy(() -> service.handle(new RegistrarAsistenciaCommand(1L, 30L, EstadoAsistencia.ASISTIO)))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void asistenciaYaRegistrada_lanzaConflict() {
        when(externalSchedulingService.getSesion(30L)).thenReturn(sesion(1L, "RESERVADA"));
        when(asistenciaRepository.existsBySesionId(30L)).thenReturn(true);

        assertThatThrownBy(() -> service.handle(new RegistrarAsistenciaCommand(1L, 30L, EstadoAsistencia.ASISTIO)))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void antesDeLaHoraDeInicio_lanzaBusinessRule() {
        clock.set(LocalDateTime.of(2026, 12, 9, 9, 59));
        when(externalSchedulingService.getSesion(30L)).thenReturn(sesion(1L, "RESERVADA"));

        assertThatThrownBy(() -> service.handle(new RegistrarAsistenciaCommand(1L, 30L, EstadoAsistencia.ASISTIO)))
                .isInstanceOf(BusinessRuleException.class);
        verify(asistenciaRepository, never()).save(any());
    }

    @Test
    void sesionNoReservada_lanzaBusinessRule() {
        when(externalSchedulingService.getSesion(30L)).thenReturn(sesion(1L, "CANCELADA"));

        assertThatThrownBy(() -> service.handle(new RegistrarAsistenciaCommand(1L, 30L, EstadoAsistencia.ASISTIO)))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void masDe48HorasDespuesDelInicio_lanzaBusinessRule() {
        clock.set(LocalDateTime.of(2026, 12, 11, 10, 1));
        when(externalSchedulingService.getSesion(30L)).thenReturn(sesion(1L, "RESERVADA"));

        assertThatThrownBy(() -> service.handle(new RegistrarAsistenciaCommand(1L, 30L, EstadoAsistencia.ASISTIO)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("48 horas");
        verify(asistenciaRepository, never()).save(any());
    }

    @Test
    void asistio_noPublicaEventoDeInasistencia() {
        when(externalSchedulingService.getSesion(30L)).thenReturn(sesion(1L, "RESERVADA"));
        when(asistenciaRepository.save(any(Asistencia.class))).thenAnswer(inv -> inv.getArgument(0));

        service.handle(new RegistrarAsistenciaCommand(1L, 30L, EstadoAsistencia.ASISTIO));

        verifyNoInteractions(eventPublisher);
    }
}
