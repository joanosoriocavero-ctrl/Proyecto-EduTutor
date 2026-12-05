package edu.upc.sistemas.edututor.sessions.application.internal.commandservices;

import edu.upc.sistemas.edututor.scheduling.interfaces.acl.SesionInfo;
import edu.upc.sistemas.edututor.sessions.application.internal.outboundservices.acl.ExternalSchedulingService;
import edu.upc.sistemas.edututor.sessions.domain.model.aggregates.Observacion;
import edu.upc.sistemas.edututor.sessions.domain.model.commands.RegistrarObservacionCommand;
import edu.upc.sistemas.edututor.sessions.infrastructure.persistence.jpa.repositories.ObservacionRepository;
import edu.upc.sistemas.edututor.shared.domain.exceptions.BusinessRuleException;
import edu.upc.sistemas.edututor.shared.domain.exceptions.ForbiddenException;
import edu.upc.sistemas.edututor.support.MutableClock;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * HU11 - Registrar observaciones.
 */
@ExtendWith(MockitoExtension.class)
class ObservacionCommandServiceTest {

    static final LocalDateTime AHORA = LocalDateTime.of(2026, 12, 9, 11, 10);

    @Mock ObservacionRepository observacionRepository;
    @Mock ExternalSchedulingService externalSchedulingService;
    ObservacionCommandService service;

    @BeforeEach
    void setUp() {
        service = new ObservacionCommandService(observacionRepository, externalSchedulingService,
                new MutableClock(AHORA, ZoneId.of("America/Lima")));
    }

    private SesionInfo sesion(String estado) {
        return new SesionInfo(30L, 20L, 1L, 5L, 3L, "Derivadas", estado, LocalDate.of(2026, 12, 9),
                LocalTime.of(10, 0), LocalTime.of(11, 0), "VIRTUAL");
    }

    @Test
    void sesionRealizada_guardaObservacionConRecomendacion() {
        when(externalSchedulingService.getSesion(30L)).thenReturn(sesion("REALIZADA"));
        when(observacionRepository.save(any(Observacion.class))).thenAnswer(inv -> inv.getArgument(0));

        Observacion o = service.handle(new RegistrarObservacionCommand(1L, 30L, "  Domina límites ", "Repasar regla de la cadena"));

        assertThat(o.getSesionId()).isEqualTo(30L);
        assertThat(o.getContenido()).isEqualTo("Domina límites");
        assertThat(o.getRecomendacion()).isEqualTo("Repasar regla de la cadena");
        assertThat(o.getCreatedAt()).isEqualTo(AHORA);
    }

    @Test
    void recomendacionVacia_seGuardaComoNull() {
        when(externalSchedulingService.getSesion(30L)).thenReturn(sesion("REALIZADA"));
        when(observacionRepository.save(any(Observacion.class))).thenAnswer(inv -> inv.getArgument(0));

        Observacion o = service.handle(new RegistrarObservacionCommand(1L, 30L, "Avanza bien", "  "));

        assertThat(o.getRecomendacion()).isNull();
    }

    @Test
    void sesionNoRealizada_lanzaBusinessRule() {
        when(externalSchedulingService.getSesion(30L)).thenReturn(sesion("NO_ASISTIO"));

        assertThatThrownBy(() -> service.handle(new RegistrarObservacionCommand(1L, 30L, "x", null)))
                .isInstanceOf(BusinessRuleException.class);
        verify(observacionRepository, never()).save(any());
    }

    @Test
    void sesionDeOtroTutor_lanzaForbidden() {
        when(externalSchedulingService.getSesion(30L)).thenReturn(sesion("REALIZADA"));

        assertThatThrownBy(() -> service.handle(new RegistrarObservacionCommand(2L, 30L, "x", null)))
                .isInstanceOf(ForbiddenException.class);
    }
}
